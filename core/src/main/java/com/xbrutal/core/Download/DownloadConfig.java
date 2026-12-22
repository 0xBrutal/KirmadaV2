package com.xbrutal.core.Download;

/**
 * Concurrency and timeout limits. Chapter concurrency is limited separately
 * from the shared transfer pool, so one chapter can still use several threads
 * while a large batch does not open a connection per chapter.
 */
public final class DownloadConfig {
    private final int maxActiveChapters;
    private final int maxTransfers;
    private final int maxTransfersPerHost;
    private final int maxRetries;
    private final long retryBaseDelayMs;
    private final long resolveTimeoutMs;

    public DownloadConfig(
            int maxActiveChapters,
            int maxTransfers,
            int maxTransfersPerHost,
            int maxRetries,
            long retryBaseDelayMs,
            long resolveTimeoutMs
    ) {
        this.maxActiveChapters = Math.max(1, maxActiveChapters);
        this.maxTransfers = Math.max(1, maxTransfers);
        this.maxTransfersPerHost = Math.max(1, maxTransfersPerHost);
        this.maxRetries = Math.max(0, maxRetries);
        this.retryBaseDelayMs = Math.max(0L, retryBaseDelayMs);
        this.resolveTimeoutMs = Math.max(1000L, resolveTimeoutMs);
    }

    public static DownloadConfig defaults() {
        return new DownloadConfig(2, 4, 2, 2, 600L, 60_000L);
    }

    public int getMaxActiveChapters() {
        return maxActiveChapters;
    }

    public int getMaxTransfers() {
        return maxTransfers;
    }

    public int getMaxTransfersPerHost() {
        return maxTransfersPerHost;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public long getRetryBaseDelayMs() {
        return retryBaseDelayMs;
    }

    public long getResolveTimeoutMs() {
        return resolveTimeoutMs;
    }
}
