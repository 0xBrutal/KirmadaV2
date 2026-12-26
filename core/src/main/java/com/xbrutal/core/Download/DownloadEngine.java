package com.xbrutal.core.Download;

import com.xbrutal.core.Utils.Client;
import com.xbrutal.core.Utils.CloudflareChallengeException;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import okhttp3.Call;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * In-process queue and transfer engine. It is media agnostic: a resolver turns
 * an item into files, and the engine handles ordering, concurrency, retries,
 * pause/resume, atomic page commits and progress events.
 *
 * The host app owns durable state. After a process restart it restores queued
 * jobs with {@link #submit(DownloadJob)}; already downloaded pages are detected
 * from the file store and skipped.
 */
public final class DownloadEngine {
    private static final int BUFFER_SIZE = 16 * 1024;

    private final DownloadResolver resolver;
    private final DownloadFileStore store;
    private final DownloadListener listener;
    private final DownloadConfig config;
    private final OkHttpClient httpClient;

    private final Object lock = new Object();
    private final LinkedHashMap<String, Entry> jobs = new LinkedHashMap<>();
    private final Map<String, Set<Call>> activeCalls = new ConcurrentHashMap<>();
    private final Map<String, Semaphore> hostPermits = new ConcurrentHashMap<>();
    private final Semaphore pageDownloadSemaphore;
    private final ExecutorService chapterPool;
    private final ExecutorService pagePool;
    private final ExecutorService notifier;
    private boolean shutdown;

    private static final class Entry {
        final DownloadJob job;
        boolean active;
        volatile int generation;

        Entry(DownloadJob job) {
            this.job = job;
        }
    }

    private static final class PageRun {
        final AtomicReference<DownloadException> failure = new AtomicReference<>();
    }

    public DownloadEngine(
            DownloadResolver resolver,
            DownloadFileStore store,
            DownloadListener listener,
            DownloadConfig config
    ) {
        this.resolver = resolver;
        this.store = store;
        this.listener = listener;
        this.config = config == null ? DownloadConfig.defaults() : config;
        this.httpClient = Client.getHttpClient();
        this.pageDownloadSemaphore = new Semaphore(1);
        this.chapterPool = Executors.newFixedThreadPool(
                Math.max(2, this.config.getMaxActiveChapters()), namedThreads("download-chapter"));
        this.pagePool = Executors.newFixedThreadPool(
                this.config.getMaxTransfers(), namedThreads("download-page"));
        this.notifier = Executors.newSingleThreadExecutor(namedThreads("download-events"));
    }

    /**
     * Adds or replaces a non-active job. Existing pages on disk are reused if
     * the resolver returns the same page count.
     */
    public void submit(DownloadJob source) {
        boolean changed = false;
        synchronized (lock) {
            if (shutdown) return;
            Entry existing = jobs.get(source.getId());
            if (existing != null && existing.active) {
                // A running task already owns this id. A queued DB state for it
                // is just stale state waiting to be persisted.
                return;
            }
            if (existing != null && existing.job.getState() == DownloadState.QUEUED) {
                // Already waiting in this engine; keep its queue position
                // instead of resetting it on every service start.
                return;
            }
            DownloadJob job = new DownloadJob(
                    source.getId(), source.getGroupId(), source.getTitle(),
                    source.getChapterTitle(), source.getChapterUrl(),
                    source.getProvider(), source.getProviderName(),
                    DownloadState.QUEUED, source.getCreatedAt());
            Entry entry = new Entry(job);
            jobs.put(job.getId(), entry);
            changed = true;
        }
        if (changed) dispatch();
    }

    public void start() {
        dispatch();
    }

    public void pauseAll() {
        List<DownloadJob> changed = new ArrayList<>();
        List<String> cancelIds = new ArrayList<>();
        synchronized (lock) {
            if (shutdown) return;
            for (Entry entry : jobs.values()) {
                DownloadState state = entry.job.getState();
                if (isTerminal(state) || state == DownloadState.PAUSED) continue;
                entry.generation++;
                entry.job.setState(DownloadState.PAUSED);
                changed.add(entry.job);
                if (entry.active) cancelIds.add(entry.job.getId());
            }
        }
        for (String id : cancelIds) cancelCalls(id);
        for (DownloadJob job : changed) notifyJob(job);
    }

    public void resumeAll() {
        List<DownloadJob> changed = new ArrayList<>();
        synchronized (lock) {
            if (shutdown) return;
            for (Entry entry : jobs.values()) {
                if (entry.job.getState() != DownloadState.PAUSED) continue;
                entry.generation++;
                entry.job.setError(null);
                entry.job.setChallengeUrl(null);
                entry.job.setState(DownloadState.QUEUED);
                changed.add(entry.job);
            }
        }
        for (DownloadJob job : changed) notifyJob(job);
        dispatch();
    }

    public void pauseJob(String id) {
        DownloadJob changed = null;
        boolean cancel = false;
        synchronized (lock) {
            Entry entry = jobs.get(id);
            if (entry == null || shutdown) return;
            DownloadState state = entry.job.getState();
            if (isTerminal(state) || state == DownloadState.PAUSED) return;
            entry.generation++;
            entry.job.setState(DownloadState.PAUSED);
            changed = entry.job;
            cancel = entry.active;
        }
        if (cancel) cancelCalls(id);
        if (changed != null) notifyJob(changed);
    }

    public void resumeJob(String id) {
        DownloadJob changed = null;
        synchronized (lock) {
            Entry entry = jobs.get(id);
            if (entry == null || shutdown) return;
            if (entry.job.getState() != DownloadState.PAUSED) return;
            entry.generation++;
            entry.job.setError(null);
            entry.job.setChallengeUrl(null);
            entry.job.setState(DownloadState.QUEUED);
            changed = entry.job;
        }
        if (changed != null) notifyJob(changed);
        dispatch();
    }

    /**
     * Cancels a job and removes its partial pages. Completed library entries
     * are deleted by the host app separately.
     */
    public void cancelJob(String id) {
        synchronized (lock) {
            Entry entry = jobs.remove(id);
            if (entry != null) entry.generation++;
        }
        cancelCalls(id);
        store.deleteJob(id);
        dispatch();
    }

    /**
     * Stops the engine without changing user intent. Running jobs go back to
     * QUEUED so the next service start can restore them; PAUSED jobs stay
     * paused. Terminal jobs remain terminal.
     */
    public void shutdown() {
        List<DownloadJob> changed = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        synchronized (lock) {
            if (shutdown) return;
            shutdown = true;
            for (Entry entry : jobs.values()) {
                DownloadState state = entry.job.getState();
                if (state == DownloadState.QUEUED
                        || state == DownloadState.RESOLVING
                        || state == DownloadState.DOWNLOADING) {
                    entry.generation++;
                    entry.job.setState(DownloadState.QUEUED);
                    changed.add(entry.job);
                    ids.add(entry.job.getId());
                }
            }
        }
        for (String id : ids) cancelCalls(id);
        // Service shutdown is rare; notify synchronously so the host persists
        // the normalized QEUEUD state before the process goes away.
        for (DownloadJob job : changed) {
            try {
                listener.onJobChanged(job.snapshot());
            } catch (RuntimeException ignored) {}
        }
        chapterPool.shutdownNow();
        pagePool.shutdownNow();
        notifier.shutdown();
        try {
            notifier.awaitTermination(1, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    public boolean isIdle() {
        synchronized (lock) {
            for (Entry entry : jobs.values()) {
                DownloadState state = entry.job.getState();
                if (!isTerminal(state) && state != DownloadState.PAUSED) return false;
            }
            return true;
        }
    }

    private void dispatch() {
        List<DownloadJob> started = new ArrayList<>();
        synchronized (lock) {
            if (shutdown) return;
            int active = 0;
            for (Entry entry : jobs.values()) if (entry.active) active++;
            int maxAllowedActive = Math.max(2, config.getMaxActiveChapters());
            for (Entry entry : jobs.values()) {
                if (active >= maxAllowedActive) break;
                if (entry.active || entry.job.getState() != DownloadState.QUEUED) continue;
                entry.active = true;
                int generation = ++entry.generation;
                entry.job.setState(DownloadState.RESOLVING);
                started.add(entry.job);
                chapterPool.execute(() -> runJob(entry, generation));
                active++;
            }
        }
        for (DownloadJob job : started) notifyJob(job);
    }

    private void runJob(Entry entry, int generation) {
        DownloadJob job = entry.job;
        String jobId = job.getId();
        try {
            List<DownloadUnit> units = resolve(job);
            if (!isCurrent(entry, generation)) return;
            if (units == null || units.isEmpty()) {
                throw new DownloadException(DownloadException.Type.SOURCE, "No content was returned by the source");
            }
            units = new ArrayList<>(units);
            units.sort(Comparator.comparingInt(DownloadUnit::getIndex));

            int previousCount = store.readPageCount(jobId);
            if (previousCount > 0 && previousCount != units.size()) {
                // The source replaced the chapter. Old pages do not belong to
                // the new version, so restart this chapter from page one.
                store.deletePages(jobId);
            }
            store.writePageCount(jobId, units.size());

            int existing = Math.min(store.countPages(jobId), units.size());
            synchronized (lock) {
                if (!isCurrentLocked(entry, generation)) return;
                job.setPagesTotal(units.size());
                job.setPagesDone(existing);
                job.setBytes(directoryBytes(store.getJobDir(jobId)));
                job.setError(null);
                job.setChallengeUrl(null);
            }
            notifyJob(job);
            dispatch();

            boolean acquired = false;
            while (!shutdown && isCurrent(entry, generation)) {
                try {
                    if (pageDownloadSemaphore.tryAcquire(200, TimeUnit.MILLISECONDS)) {
                        acquired = true;
                        break;
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            if (!acquired || !isCurrent(entry, generation)) {
                if (acquired) pageDownloadSemaphore.release();
                return;
            }

            try {
                synchronized (lock) {
                    if (!isCurrentLocked(entry, generation)) return;
                    job.setState(DownloadState.DOWNLOADING);
                }
                notifyJob(job);

                PageRun run = new PageRun();
                List<Future<?>> futures = new ArrayList<>();
                for (int position = 0; position < units.size(); position++) {
                    final int pageNumber = position + 1;
                    final DownloadUnit unit = units.get(position);
                    if (store.hasPage(jobId, pageNumber)) continue;
                    futures.add(pagePool.submit(() -> {
                        if (run.failure.get() != null || !isCurrent(entry, generation)) return;
                        try {
                            downloadPage(entry, generation, job, unit, pageNumber, run);
                        } catch (DownloadException error) {
                            if (isCurrent(entry, generation)) {
                                if (run.failure.compareAndSet(null, error)) {
                                    cancelCalls(jobId);
                                }
                            }
                        } catch (Throwable error) {
                            if (isCurrent(entry, generation)) {
                                DownloadException wrapped = new DownloadException(
                                        DownloadException.Type.UNKNOWN,
                                        error.getMessage() == null ? "Page download failed" : error.getMessage(),
                                        error);
                                if (run.failure.compareAndSet(null, wrapped)) cancelCalls(jobId);
                            }
                        }
                    }));
                }

                for (Future<?> future : futures) {
                    try {
                        future.get();
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        if (isCurrent(entry, generation)) {
                            throw new DownloadException(DownloadException.Type.UNKNOWN, "Download interrupted", interrupted);
                        }
                        return;
                    } catch (ExecutionException execution) {
                        if (isCurrent(entry, generation) && run.failure.get() == null) {
                            Throwable cause = execution.getCause() == null ? execution : execution.getCause();
                            throw new DownloadException(DownloadException.Type.UNKNOWN,
                                    cause.getMessage() == null ? "Page download failed" : cause.getMessage(), cause);
                        }
                    }
                }

                if (!isCurrent(entry, generation)) return;
                if (run.failure.get() != null) throw run.failure.get();

                int complete = store.countPages(jobId);
                if (complete < units.size()) {
                    throw new DownloadException(DownloadException.Type.STORAGE,
                            "Only " + complete + " of " + units.size() + " pages were saved");
                }
                synchronized (lock) {
                    if (!isCurrentLocked(entry, generation)) return;
                    job.setPagesDone(units.size());
                    job.setBytes(directoryBytes(store.getJobDir(jobId)));
                    job.setState(DownloadState.COMPLETED);
                }
                notifyJob(job);
            } finally {
                pageDownloadSemaphore.release();
            }
        } catch (DownloadException error) {
            failIfCurrent(entry, generation, error);
        } catch (Throwable error) {
            failIfCurrent(entry, generation, new DownloadException(
                    DownloadException.Type.UNKNOWN,
                    error.getMessage() == null ? "Download failed" : error.getMessage(), error));
        } finally {
            synchronized (lock) {
                if (jobs.get(jobId) == entry) entry.active = false;
            }
            dispatch();
        }
    }

    private void failIfCurrent(Entry entry, int generation, DownloadException error) {
        DownloadJob job = entry.job;
        synchronized (lock) {
            if (!isCurrentLocked(entry, generation)) return;
            job.setError(error.getMessage());
            job.setChallengeUrl(error.getChallengeUrl());
            job.setState(error.getType() == DownloadException.Type.VERIFICATION
                    ? DownloadState.NEEDS_VERIFICATION
                    : DownloadState.FAILED);
            // Keep the page count of the current attempt for diagnostics and
            // resume; the file marker remains authoritative across restarts.
            job.setPagesDone(store.countPages(job.getId()));
        }
        notifyJob(job);
    }

    private List<DownloadUnit> resolve(DownloadJob job) throws DownloadException {
        CompletableFuture<List<DownloadUnit>> future = new CompletableFuture<>();
        resolver.resolve(job, new DownloadResolver.Callback() {
            private final AtomicInteger calls = new AtomicInteger();

            @Override
            public void onResolved(List<DownloadUnit> units) {
                if (calls.compareAndSet(0, 1)) future.complete(units);
            }

            @Override
            public void onError(DownloadException error) {
                if (calls.compareAndSet(0, 1)) future.completeExceptionally(error);
            }
        });
        try {
            return future.get(config.getResolveTimeoutMs(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException timeout) {
            throw new DownloadException(DownloadException.Type.NETWORK, "The source took too long to list content");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new DownloadException(DownloadException.Type.UNKNOWN, "Download interrupted", interrupted);
        } catch (ExecutionException execution) {
            Throwable cause = execution.getCause();
            if (cause instanceof DownloadException) throw (DownloadException) cause;
            throw new DownloadException(DownloadException.Type.UNKNOWN,
                    cause == null || cause.getMessage() == null ? "Could not list content" : cause.getMessage(), cause);
        }
    }

    private void downloadPage(
            Entry entry,
            int generation,
            DownloadJob job,
            DownloadUnit unit,
            int pageNumber,
            PageRun run
    ) throws DownloadException {
        if (unit.isInline()) {
            if (!isCurrent(entry, generation)) return;
            try {
                store.writeTextPage(job.getId(), pageNumber, unit.getInlineText());
            } catch (IOException error) {
                throw new DownloadException(DownloadException.Type.STORAGE,
                        "Could not save chapter text: " + error.getMessage(), error);
            }
            markPageDone(entry, generation, job);
            return;
        }

        Exception lastError = null;
        for (int attempt = 0; attempt <= config.getMaxRetries(); attempt++) {
            if (!isCurrent(entry, generation) || run.failure.get() != null) return;
            try {
                long bytes = downloadRemote(job, unit, pageNumber, entry, generation, run);
                markPageDone(entry, generation, job);
                return;
            } catch (AbortedDownload aborted) {
                return;
            } catch (DownloadException error) {
                if (!isCurrent(entry, generation) || run.failure.get() != null) return;
                if (!error.isRetryable() || attempt == config.getMaxRetries()) throw error;
                lastError = error;
                try {
                    Thread.sleep(config.getRetryBaseDelayMs() * (1L << attempt));
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
        if (lastError instanceof DownloadException) throw (DownloadException) lastError;
        if (lastError != null) {
            throw new DownloadException(DownloadException.Type.NETWORK,
                    lastError.getMessage() == null ? "Page download failed" : lastError.getMessage(), lastError);
        }
    }

    private void markPageDone(Entry entry, int generation, DownloadJob job) {
        synchronized (lock) {
            if (!isCurrentLocked(entry, generation)) return;
            job.setPagesDone(Math.min(job.getPagesTotal(), store.countPages(job.getId())));
            job.setBytes(directoryBytes(store.getJobDir(job.getId())));
        }
        notifyJob(job);
    }

    private long downloadRemote(
            DownloadJob job,
            DownloadUnit unit,
            int pageNumber,
            Entry entry,
            int generation,
            PageRun run
    ) throws DownloadException, AbortedDownload {
        HttpUrl httpUrl;
        try {
            httpUrl = HttpUrl.get(unit.getUrl());
        } catch (IllegalArgumentException invalid) {
            throw new DownloadException(DownloadException.Type.SOURCE, "Invalid content URL");
        }
        Semaphore host = hostPermits.computeIfAbsent(
                httpUrl.host(), ignored -> new Semaphore(config.getMaxTransfersPerHost()));
        try {
            host.acquire();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new DownloadException(DownloadException.Type.UNKNOWN, "Download interrupted", interrupted);
        }
        Call call = null;
        File temp = null;
        try {
            if (!isCurrent(entry, generation) || run.failure.get() != null) throw new AbortedDownload();
            Request request = new Request.Builder().url(httpUrl).build();
            call = httpClient.newCall(request);
            registerCall(job.getId(), call);
            if (!isCurrent(entry, generation) || run.failure.get() != null) {
                call.cancel();
                throw new AbortedDownload();
            }

            try (Response response = call.execute()) {
                int code = response.code();
                if (!response.isSuccessful()) {
                    if (code == 404 || code == 410) {
                        throw new DownloadException(DownloadException.Type.NOT_FOUND,
                                "Content was not found (HTTP " + code + ")");
                    }
                    throw new DownloadException(DownloadException.Type.NETWORK,
                            "Source returned HTTP " + code);
                }
                ResponseBody body = response.body();
                if (body == null) throw new DownloadException(DownloadException.Type.NETWORK, "Empty response");
                if (body.contentLength() == 0) {
                    throw new DownloadException(DownloadException.Type.NETWORK, "Empty response");
                }
                validateContentType(response.header("Content-Type"), unit.getKind());

                temp = store.tempFile(job.getId(), pageNumber);
                long written = 0;
                try (InputStream input = new BufferedInputStream(body.byteStream());
                     FileOutputStream output = new FileOutputStream(temp)) {
                    byte[] buffer = new byte[BUFFER_SIZE];
                    int read;
                    while ((read = input.read(buffer)) != -1) {
                        if (!isCurrent(entry, generation) || run.failure.get() != null) {
                            throw new AbortedDownload();
                        }
                        output.write(buffer, 0, read);
                        written += read;
                    }
                    output.getFD().sync();
                }
                if (written <= 0) {
                    throw new DownloadException(DownloadException.Type.NETWORK, "Empty content");
                }
                if (!isCurrent(entry, generation) || run.failure.get() != null) {
                    throw new AbortedDownload();
                }
                try {
                    store.commit(temp, job.getId(), pageNumber, unit.getKind());
                    temp = null;
                } catch (IOException error) {
                    throw new DownloadException(DownloadException.Type.STORAGE,
                            "Could not store page: " + error.getMessage(), error);
                }
                return written;
            }
        } catch (CloudflareChallengeException challenge) {
            if (!isCurrent(entry, generation)) throw new AbortedDownload();
            throw new DownloadException(DownloadException.Type.VERIFICATION,
                    "Verification is required for " + httpUrl.host(),
                    challenge.getUrl(), challenge);
        } catch (DownloadException | AbortedDownload error) {
            throw error;
        } catch (IOException error) {
            if (!isCurrent(entry, generation) || run.failure.get() != null) throw new AbortedDownload();
            String message = error instanceof SocketTimeoutException
                    ? "The source timed out"
                    : (error.getMessage() == null ? "Network error" : error.getMessage());
            throw new DownloadException(DownloadException.Type.NETWORK, message, error);
        } finally {
            if (call != null) unregisterCall(job.getId(), call);
            if (temp != null && temp.exists()) {
                //noinspection ResultOfMethodCallIgnored
                temp.delete();
            }
            host.release();
        }
    }

    private void validateContentType(String contentType, DownloadUnit.Kind kind) throws DownloadException {
        if (contentType == null) return;
        String lower = contentType.toLowerCase();
        if (kind == DownloadUnit.Kind.IMAGE || kind == DownloadUnit.Kind.VIDEO) {
            // CDNs commonly serve media as octet-stream, so only reject types
            // that are clearly an error/challenge page rather than media.
            if (lower.startsWith("text/") || lower.contains("application/json")
                    || lower.contains("application/xhtml")) {
                throw new DownloadException(DownloadException.Type.SOURCE,
                        "The source returned a page instead of media");
            }
        }
    }

    private boolean isCurrent(Entry entry, int generation) {
        synchronized (lock) {
            return isCurrentLocked(entry, generation);
        }
    }

    private boolean isCurrentLocked(Entry entry, int generation) {
        if (shutdown) return false;
        if (jobs.get(entry.job.getId()) != entry) return false;
        if (entry.generation != generation) return false;
        DownloadState state = entry.job.getState();
        return state == DownloadState.RESOLVING || state == DownloadState.DOWNLOADING;
    }

    private void registerCall(String jobId, Call call) {
        activeCalls.computeIfAbsent(jobId, ignored -> ConcurrentHashMap.newKeySet()).add(call);
    }

    private void unregisterCall(String jobId, Call call) {
        Set<Call> calls = activeCalls.get(jobId);
        if (calls == null) return;
        calls.remove(call);
        if (calls.isEmpty()) activeCalls.remove(jobId, calls);
    }

    private void cancelCalls(String jobId) {
        Set<Call> calls = activeCalls.get(jobId);
        if (calls == null) return;
        for (Call call : calls) call.cancel();
    }

    private void notifyJob(DownloadJob job) {
        synchronized (lock) {
            if (shutdown) return;
        }
        try {
            notifier.execute(() -> {
                try {
                    listener.onJobChanged(job.snapshot());
                } catch (RuntimeException ignored) {}
            });
        } catch (RuntimeException ignored) {
            // Executor is shutting down.
        }
    }

    private static boolean isTerminal(DownloadState state) {
        return state == DownloadState.COMPLETED
                || state == DownloadState.FAILED
                || state == DownloadState.NEEDS_VERIFICATION;
    }

    private static long directoryBytes(File dir) {
        if (dir == null || !dir.exists()) return 0L;
        File[] files = dir.listFiles();
        if (files == null) return 0L;
        long total = 0L;
        for (File file : files) {
            if (file.isFile()) total += file.length();
        }
        return total;
    }

    private static ThreadFactory namedThreads(String prefix) {
        AtomicInteger counter = new AtomicInteger();
        return runnable -> {
            Thread thread = new Thread(runnable, prefix + "-" + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
    }

    /** Internal signal: the page was cancelled, not failed. */
    private static final class AbortedDownload extends Exception {
        AbortedDownload() {
            super("aborted");
        }
    }
}
