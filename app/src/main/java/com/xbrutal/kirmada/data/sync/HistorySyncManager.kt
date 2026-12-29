package com.xbrutal.kirmada.data.sync

import android.content.Context
import com.xbrutal.core.Manga.Listener.DetailsListener
import com.xbrutal.core.Manga.MangaChapter
import com.xbrutal.core.Utils.CloudflareChallengeException
import com.xbrutal.kirmada.data.db.AppDatabase
import com.xbrutal.kirmada.data.db.HistoryEntity
import com.xbrutal.kirmada.data.db.toManga
import com.xbrutal.kirmada.data.repository.MangaRepository
import com.xbrutal.kirmada.utils.HistoryProgressCalculator
import com.xbrutal.kirmada.utils.ScrapperFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume

data class HistorySyncProgress(
    val isSyncing: Boolean = false,
    val syncedCount: Int = 0,
    val totalCount: Int = 0
) {
    val progressFraction: Float
        get() = if (totalCount > 0) (syncedCount.toFloat() / totalCount).coerceIn(0f, 1f) else 0f
}

/**
 * Process-wide history chapter checker. It only syncs online entries that are
 * caught up (0 chapters left) or have no known baseline yet, with at most
 * three concurrent source requests.
 */
class HistorySyncManager private constructor(context: Context) {

    private val repository = MangaRepository(AppDatabase.getInstance(context.applicationContext))
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val semaphore = Semaphore(3)
    private val activeIds = ConcurrentHashMap.newKeySet<String>()

    private val _syncingIds = MutableStateFlow<Set<String>>(emptySet())
    val syncingIds: StateFlow<Set<String>> = _syncingIds.asStateFlow()

    private val _syncProgress = MutableStateFlow(HistorySyncProgress())
    val syncProgress: StateFlow<HistorySyncProgress> = _syncProgress.asStateFlow()

    private val sessionTotalCount = AtomicInteger(0)
    private val sessionSyncedCount = AtomicInteger(0)

    fun syncOnAppStart() {
        scope.launch {
            scheduleEligible(repository.exportHistorySnapshot())
        }
    }

    fun forceSyncAll(entities: List<HistoryEntity>) {
        scope.launch {
            entities.forEach { entity ->
                if (!entity.isOFFLINE) {
                    enqueue(entity.mangaId)
                }
            }
        }
    }

    fun scheduleEligible(entities: List<HistoryEntity>) {
        val now = System.currentTimeMillis()
        entities.forEach { entity ->
            if (entity.isOFFLINE) return@forEach
            val chaptersLeft = entity.chaptersLeft
            val needsSync = chaptersLeft == null || chaptersLeft <= 0
            if (!needsSync) return@forEach

            val cooldown = if (entity.syncStatus == HistoryEntity.SYNC_ERROR) {
                ERROR_COOLDOWN_MS
            } else {
                SYNC_COOLDOWN_MS
            }
            val lastAttempt = entity.lastSyncedAt
            if (lastAttempt != null) {
                val elapsed = now - lastAttempt
                if (elapsed in 0 until cooldown) return@forEach
            }
            enqueue(entity.mangaId)
        }
    }

    private fun enqueue(mangaId: String) {
        val isFirstInBatch = activeIds.isEmpty()
        if (!activeIds.add(mangaId)) return

        if (isFirstInBatch) {
            sessionSyncedCount.set(0)
            sessionTotalCount.set(1)
        } else {
            sessionTotalCount.incrementAndGet()
        }

        _syncProgress.update {
            HistorySyncProgress(
                isSyncing = true,
                syncedCount = sessionSyncedCount.get(),
                totalCount = sessionTotalCount.get()
            )
        }

        scope.launch {
            try {
                semaphore.withPermit {
                    _syncingIds.update { it + mangaId }
                    try {
                        syncItem(mangaId)
                    } finally {
                        _syncingIds.update { it - mangaId }
                    }
                }
            } finally {
                activeIds.remove(mangaId)
                val synced = sessionSyncedCount.incrementAndGet()
                val isStillSyncing = activeIds.isNotEmpty()
                _syncProgress.update {
                    HistorySyncProgress(
                        isSyncing = isStillSyncing,
                        syncedCount = synced,
                        totalCount = sessionTotalCount.get()
                    )
                }
            }
        }
    }

    private suspend fun syncItem(mangaId: String) {
        val entity = repository.getHistoryById(mangaId) ?: return
        if (entity.isOFFLINE) return

        val result = fetchChapters(entity)
        val now = System.currentTimeMillis()
        when (result) {
            is SyncResult.Success -> {
                val current = repository.getHistoryById(mangaId) ?: return
                val snapshot = HistoryProgressCalculator.fromChapters(
                    result.chapters,
                    current.lastReadChapterTitle,
                    current.lastReadChapterUrl
                )
                repository.applyHistorySyncSuccess(mangaId, snapshot, now)
            }
            is SyncResult.Error -> {
                repository.applyHistorySyncError(mangaId, now)
            }
        }
    }

    private suspend fun fetchChapters(entity: HistoryEntity): SyncResult {
        val manga = entity.toManga()
        return withTimeoutOrNull(SYNC_TIMEOUT_MS) {
            suspendCancellableCoroutine { cont ->
                val finished = AtomicBoolean(false)
                fun finish(result: SyncResult) {
                    if (finished.compareAndSet(false, true) && cont.isActive) {
                        cont.resume(result)
                    }
                }

                manga.setChangeListener { changed ->
                    val chapters = changed.chapters
                    if (chapters != null) {
                        if (chapters.isEmpty()) {
                            finish(SyncResult.Error("No chapters found"))
                        } else {
                            finish(SyncResult.Success(chapters))
                        }
                    }
                }

                val listener = object : DetailsListener {
                    override fun onError(errorMessage: String?) {
                        finish(SyncResult.Error(errorMessage ?: "Source returned an error"))
                    }

                    override fun onCloudflareChallenge(challenge: CloudflareChallengeException) {
                        finish(SyncResult.Error("Cloudflare challenge required"))
                    }
                }

                cont.invokeOnCancellation { finished.set(true) }

                try {
                    ScrapperFactory.getScrapper(manga.src).onMangaDetails(manga, listener)
                } catch (error: Exception) {
                    finish(SyncResult.Error(error.message ?: "Failed to sync"))
                }
            }
        } ?: SyncResult.Error("Sync timed out")
    }

    private sealed class SyncResult {
        data class Success(val chapters: List<MangaChapter>) : SyncResult()
        data class Error(val message: String) : SyncResult()
    }

    companion object {
        private const val SYNC_COOLDOWN_MS = 15 * 60 * 1000L
        private const val ERROR_COOLDOWN_MS = 5 * 60 * 1000L
        private const val SYNC_TIMEOUT_MS = 45_000L

        @Volatile
        private var INSTANCE: HistorySyncManager? = null

        fun get(context: Context): HistorySyncManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: HistorySyncManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
