package com.xbrutal.kirmada.data.download

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.xbrutal.core.Download.DownloadConfig
import com.xbrutal.core.Download.DownloadEngine
import com.xbrutal.core.Download.DownloadListener
import com.xbrutal.core.Download.DownloadSnapshot
import com.xbrutal.core.Download.DownloadState
import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Manga.MangaChapter
import com.xbrutal.kirmada.data.db.DownloadChapterEntity
import com.xbrutal.kirmada.data.preferences.AppPreferences
import com.xbrutal.kirmada.utils.ChapterUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

data class EnqueueOutcome(
    val queued: Int,
    val skipped: Int
)

/**
 * Process-wide download host. It owns the single core engine instance, mirrors
 * engine snapshots into Room and decides when the foreground service should
 * run. All durable state lives in Room; the core engine is recreated from it
 * after process death or a service restart.
 */
class DownloadCoordinator private constructor(context: Context) {
    private val appContext = context.applicationContext
    val repository = DownloadRepository.get(appContext)
    private val dao = repository.dao
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val startMutex = Mutex()
    private val events = Channel<DownloadSnapshot>(Channel.UNLIMITED)

    private val engineLock = Any()
    private var engine: DownloadEngine? = null
    private val serviceLock = Any()
    private val knownStates = ConcurrentHashMap<String, DownloadState>()

    private val engineListener = DownloadListener { snapshot ->
        events.trySend(snapshot)
    }

    init {
        scope.launch {
            for (snapshot in events) {
                handleSnapshot(snapshot)
            }
        }
    }

    // ----- Service lifecycle / engine restoration -----

    fun onServiceStart() {
        scope.launch {
            startMutex.withLock { restoreAndStart() }
        }
    }

    fun onServiceStopped() {
        scope.launch {
            startMutex.withLock {
                val old = synchronized(engineLock) {
                    val current = engine
                    engine = null
                    current
                }
                old?.shutdown()
            }
        }
    }

    /**
     * Called when the app process comes back. If a sticky service was not
     * restarted by the system, queued work is picked up here.
     */
    fun resumeOnAppStart() {
        scope.launch {
            startMutex.withLock {
                val runnable = repository.dao.getRunnableChapters()
                if (runnable.isNotEmpty()) {
                    synchronized(serviceLock) {
                        runnable.forEach { knownStates[it.id] = DownloadState.QUEUED }
                        startServiceLocked()
                    }
                }
            }
        }
    }

    private suspend fun restoreAndStart() {
        var created = false
        val activeEngine = synchronized(engineLock) {
            val existing = engine
            if (existing != null) {
                existing
            } else {
                created = true
                val concurrency = AppPreferences(appContext).downloadConcurrency
                val config = DownloadConfig(
                    1,
                    concurrency,
                    concurrency,
                    2,
                    600L,
                    60_000L
                )
                DownloadEngine(
                    MangaDownloadResolver(repository),
                    repository.store,
                    engineListener,
                    config
                ).also { engine = it }
            }
        }

        if (created) {
            // A killed process leaves rows in an active state. They are safe to
            // restart because completed page files were committed atomically.
            dao.normalizeInterrupted(System.currentTimeMillis())
        }

        val queued = dao.getQueuedChapters()
        if (queued.isNotEmpty()) {
            synchronized(serviceLock) {
                queued.forEach { knownStates[it.id] = DownloadState.QUEUED }
            }
            queued.forEach { activeEngine.submit(repository.toCoreJob(it)) }
        }
        activeEngine.start()

        synchronized(serviceLock) {
            stopIfIdleLocked()
        }
    }

    // ----- Enqueue -----

    suspend fun enqueueChapters(manga: Manga, chapters: List<MangaChapter>): EnqueueOutcome =
        startMutex.withLock {
        if (chapters.isEmpty()) return@withLock EnqueueOutcome(0, 0)
        repository.ensureMangaSnapshot(manga)
        val mangaKey = DownloadIds.mangaKey(manga.src.name, manga.id)
        val sessionId = repository.nextSessionId()
        val now = System.currentTimeMillis()
        var queued = 0
        var skipped = 0

        for (chapter in chapters) {
            val number = ChapterUtils.parseChapterNumber(chapter.title)
            val id = DownloadIds.chapterId(mangaKey, number, chapter.title, chapter.url)
            val existing = dao.getChapter(id)
            if (existing?.state == DownloadState.COMPLETED.name) {
                skipped++
                continue
            }
            val providerName = manga.scanlators?.get(chapter.provider) ?: "Primary Scan"
            val sameSelection = existing != null &&
                existing.chapterUrl == chapter.url &&
                existing.provider == chapter.provider

            if (existing != null && sameSelection &&
                existing.state in setOf(
                    DownloadState.QUEUED.name,
                    DownloadState.RESOLVING.name,
                    DownloadState.DOWNLOADING.name
                )
            ) {
                skipped++
                continue
            }

            if (existing != null && !sameSelection) {
                synchronized(engineLock) { engine?.cancelJob(id) }
                repository.store.deleteJob(id)
            }

            val baseline = if (sameSelection) existing else null
            val entity = DownloadChapterEntity(
                id = id,
                mangaKey = mangaKey,
                mangaId = manga.id,
                src = manga.src.name,
                mangaTitle = manga.title,
                chapterTitle = chapter.title,
                chapterUrl = chapter.url,
                provider = chapter.provider,
                providerName = providerName,
                state = DownloadState.QUEUED.name,
                pagesTotal = baseline?.pagesTotal ?: 0,
                pagesDone = baseline?.pagesDone ?: 0,
                bytes = baseline?.bytes ?: 0L,
                error = null,
                challengeUrl = null,
                sessionId = sessionId,
                createdAt = baseline?.createdAt ?: now,
                updatedAt = now
            )
            dao.upsertChapter(entity)
            synchronized(serviceLock) {
                knownStates[id] = DownloadState.QUEUED
            }
            queued++
        }

        if (queued > 0) {
            synchronized(serviceLock) { startServiceLocked() }
        }

        scope.launch {
            repository.downloadCoverIfNeeded(mangaKey, manga.coverUrl)
        }
        EnqueueOutcome(queued, skipped)
    }

    // ----- Pause / resume / cancel -----

    fun pauseAll() {
        scope.launch {
            startMutex.withLock {
                val now = System.currentTimeMillis()
                dao.pauseAllRunnable(now)
                synchronized(serviceLock) {
                    knownStates.keys.forEach { id ->
                        val state = knownStates[id]
                        if (state != null && DownloadProgress.isRunnable(state.name)) {
                            knownStates[id] = DownloadState.PAUSED
                        }
                    }
                }
                synchronized(engineLock) { engine?.pauseAll() }
                synchronized(serviceLock) { stopIfIdleLocked() }
            }
        }
    }

    fun resumeAll() {
        scope.launch {
            startMutex.withLock {
                val now = System.currentTimeMillis()
                dao.resumeAllPaused(now)
                synchronized(serviceLock) {
                    knownStates.keys.forEach { id ->
                        if (knownStates[id] == DownloadState.PAUSED) {
                            knownStates[id] = DownloadState.QUEUED
                        }
                    }
                }
                synchronized(engineLock) { engine?.resumeAll() }
                synchronized(serviceLock) { startServiceLocked() }
            }
        }
    }

    fun pauseJob(id: String) {
        scope.launch {
            startMutex.withLock {
                val entity = dao.getChapter(id) ?: return@withLock
                if (!DownloadProgress.isRunnable(entity.state)) return@withLock
                dao.upsertChapter(entity.copy(
                    state = DownloadState.PAUSED.name,
                    updatedAt = System.currentTimeMillis()
                ))
                synchronized(serviceLock) { knownStates[id] = DownloadState.PAUSED }
                synchronized(engineLock) { engine?.pauseJob(id) }
                synchronized(serviceLock) { stopIfIdleLocked() }
            }
        }
    }

    fun resumeJob(id: String) {
        scope.launch {
            startMutex.withLock {
                val entity = dao.getChapter(id) ?: return@withLock
                if (entity.state != DownloadState.PAUSED.name &&
                    entity.state != DownloadState.FAILED.name &&
                    entity.state != DownloadState.NEEDS_VERIFICATION.name
                ) return@withLock
                val sessionId = repository.nextSessionId()
                // Persist the requeue before waking the engine so an immediate
                // RESOLVING/DOWNLOADING snapshot cannot be overwritten by the
                // stale PAUSED/FAILED row.
                dao.requeueChapter(id, sessionId, System.currentTimeMillis())
                synchronized(serviceLock) {
                    knownStates[id] = DownloadState.QUEUED
                }
                if (entity.state == DownloadState.PAUSED.name) {
                    synchronized(engineLock) { engine?.resumeJob(id) }
                }
                synchronized(serviceLock) { startServiceLocked() }
            }
        }
    }

    fun retryJob(id: String) = resumeJob(id)

    fun cancelJob(id: String) {
        scope.launch {
            startMutex.withLock {
                val entity = dao.getChapter(id) ?: return@withLock
                synchronized(serviceLock) { knownStates.remove(id) }
                synchronized(engineLock) { engine?.cancelJob(id) }
                repository.store.deleteJob(id)
                dao.deleteChapter(id)
                cleanupMangaIfEmpty(entity.mangaKey)
                synchronized(serviceLock) { stopIfIdleLocked() }
            }
        }
    }

    fun deleteManga(mangaKey: String) {
        scope.launch {
            startMutex.withLock {
                val entity = dao.getManga(mangaKey) ?: return@withLock
                val chapters = dao.getChaptersSnapshot(mangaKey)
                for (chapter in chapters) {
                    synchronized(serviceLock) { knownStates.remove(chapter.id) }
                    synchronized(engineLock) { engine?.cancelJob(chapter.id) }
                    repository.store.deleteJob(chapter.id)
                }
                dao.deleteChaptersForManga(mangaKey)
                dao.deleteManga(mangaKey)
                repository.deleteCover(entity.coverPath)
                synchronized(serviceLock) { stopIfIdleLocked() }
            }
        }
    }

    private suspend fun cleanupMangaIfEmpty(mangaKey: String) {
        if (dao.getChaptersSnapshot(mangaKey).isNotEmpty()) return
        val entity = dao.getManga(mangaKey)
        dao.deleteManga(mangaKey)
        repository.deleteCover(entity?.coverPath)
    }

    // ----- Engine snapshot handling -----

    private suspend fun handleSnapshot(snapshot: DownloadSnapshot) = startMutex.withLock {
        val wasRunnable = synchronized(serviceLock) {
            knownStates.values.any { DownloadProgress.isRunnable(it.name) }
        }
        repository.applySnapshot(snapshot)

        var transitionedToIdle = false
        var shouldStop = false
        synchronized(serviceLock) {
            knownStates[snapshot.id] = snapshot.state
            val runnableNow = knownStates.values.any { DownloadProgress.isRunnable(it.name) }
            if (wasRunnable && !runnableNow) {
                transitionedToIdle = snapshot.state != DownloadState.QUEUED
                shouldStop = true
            } else if (!runnableNow) {
                shouldStop = true
            }
        }

        if (transitionedToIdle) {
            val all = dao.getAllChapters()
            val progress = DownloadProgress.compute(all)
            val anyPaused = all.any { it.state == DownloadState.PAUSED.name }
            if (!anyPaused) {
                if (progress.failedCount > 0) {
                    val verification = progress.chapters.any { it.state == DownloadState.NEEDS_VERIFICATION.name }
                    DownloadNotifications.postFinished(
                        appContext,
                        if (verification) "Verification needed" else "Downloads need attention",
                        "${progress.completedCount} complete, ${progress.failedCount} need attention"
                    )
                } else {
                    DownloadNotifications.postFinished(
                        appContext,
                        "Downloads complete",
                        "${progress.completedCount} chapter(s) are available offline"
                    )
                }
            }
        }
        if (shouldStop) {
            synchronized(serviceLock) { stopIfIdleLocked() }
        }
    }

    private fun hasRunnableLocked(): Boolean =
        knownStates.values.any { DownloadProgress.isRunnable(it.name) }

    private fun startServiceLocked() {
        try {
            ContextCompat.startForegroundService(
                appContext,
                Intent(appContext, DownloadService::class.java)
            )
        } catch (_: Exception) {
            // Background-start restrictions can reject a start when the process
            // was recreated without a visible activity. The durable queue stays
            // queued and is started on the next foreground/service opportunity.
        }
    }

    private fun stopIfIdleLocked() {
        if (!hasRunnableLocked()) {
            appContext.stopService(Intent(appContext, DownloadService::class.java))
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: DownloadCoordinator? = null

        fun get(context: Context): DownloadCoordinator {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: DownloadCoordinator(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
