package com.xbrutal.kirmada.data.repository

import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Manga.MangaChapter
import com.xbrutal.kirmada.data.db.AppDatabase
import com.xbrutal.kirmada.data.db.FavoriteEntity
import com.xbrutal.kirmada.data.db.HistoryEntity
import com.xbrutal.kirmada.data.db.toFavoriteEntity
import com.xbrutal.kirmada.data.download.DownloadIds
import com.xbrutal.kirmada.utils.HistoryProgressCalculator
import kotlinx.coroutines.flow.Flow

class MangaRepository(database: AppDatabase) {

    private val favoriteDao = database.favoriteDao()
    private val historyDao = database.historyDao()

    val allFavorites: Flow<List<FavoriteEntity>> = favoriteDao.getAllFavorites()

    fun isFavorite(mangaId: String): Flow<Boolean> = favoriteDao.isFavorite(mangaId)

    suspend fun toggleFavorite(manga: Manga) {
        val existing = favoriteDao.getFavoriteById(manga.id)
        if (existing != null) {
            favoriteDao.deleteFavoriteById(manga.id)
        } else {
            favoriteDao.insertFavorite(manga.toFavoriteEntity())
        }
    }

    suspend fun removeFavorite(mangaId: String) {
        favoriteDao.deleteFavoriteById(mangaId)
    }

    val allHistory: Flow<List<HistoryEntity>> = historyDao.getAllHistory()

    fun getHistoryRecord(mangaId: String): Flow<HistoryEntity?> = historyDao.getHistoryFlowById(mangaId)

    suspend fun getHistoryById(mangaId: String): HistoryEntity? = historyDao.getHistoryById(mangaId)

    suspend fun recordHistory(
        manga: Manga,
        chapterTitle: String,
        chapterUrl: String,
        progress: Float = 0f,
        totalChapters: Int = 0,
        isIncognito: Boolean = false
    ) {
        if (isIncognito) return

        val now = System.currentTimeMillis()
        val targetMangaId = historyIdForManga(manga)
        val existing = historyDao.getHistoryById(targetMangaId)

        val chaptersList = manga.chapters
        val lastReadNumber = HistoryProgressCalculator.parseLastReadNumber(
            chaptersList,
            chapterTitle,
            chapterUrl
        )
        val freshSnapshot = if (!chaptersList.isNullOrEmpty()) {
            HistoryProgressCalculator.fromChapters(chaptersList, chapterTitle, chapterUrl)
        } else {
            null
        }

        var latestNumber = existing?.latestChapterNumber
        var latestTitle = existing?.latestChapterTitle.orEmpty()
        var chaptersLeft = existing?.chaptersLeft
        var syncStatus = existing?.syncStatus ?: HistoryEntity.SYNC_UNSYNCED
        var lastSyncedAt = existing?.lastSyncedAt

        if (freshSnapshot != null) {
            val freshNumber = freshSnapshot.latestChapterNumber
            val existingNumber = existing?.latestChapterNumber
            val useFresh = existing == null ||
                existingNumber == null ||
                (freshNumber != null && freshNumber >= existingNumber)

            if (useFresh) {
                latestNumber = freshSnapshot.latestChapterNumber
                latestTitle = freshSnapshot.latestChapterTitle
                chaptersLeft = freshSnapshot.chaptersLeft
                syncStatus = HistoryEntity.SYNC_SYNCED
                lastSyncedAt = now
            } else {
                // Never regress a newer latest snapshot with an older cached list.
                chaptersLeft = HistoryProgressCalculator.computeLeftFromLatest(
                    latestNumber,
                    chapterTitle,
                    chapterUrl
                ) ?: chaptersLeft
                syncStatus = HistoryEntity.SYNC_SYNCED
                lastSyncedAt = now
            }
        } else if (existing != null && syncStatus != HistoryEntity.SYNC_UNSYNCED) {
            // No chapter list in memory: derive chapters left from the stored latest snapshot.
            HistoryProgressCalculator.computeLeftFromLatest(
                latestNumber,
                chapterTitle,
                chapterUrl
            )?.let { chaptersLeft = it }
        }

        val finalTotalChapters = chaptersList?.size?.takeIf { it > 0 }
            ?: totalChapters.takeIf { it > 0 }
            ?: existing?.lastTotalChapters
            ?: 0

        val historyEntity = HistoryEntity(
            mangaId = targetMangaId,
            title = if (manga.isOFFLINE) "${manga.title} (Offline)" else manga.title,
            url = manga.url,
            coverUrl = manga.coverUrl,
            src = manga.src.name,
            isNSFW = manga.isNSFW,
            isOFFLINE = manga.isOFFLINE,
            type = manga.type?.name,
            rating = if (manga.rating > 0f) manga.rating else null,
            lastReadTime = now,
            lastTotalChapters = finalTotalChapters,
            lastReadChapterTitle = chapterTitle,
            lastReadChapterUrl = chapterUrl,
            progress = existing?.progress ?: progress.coerceIn(0f, 1f),
            lastReadChapterNumber = lastReadNumber,
            latestChapterNumber = latestNumber,
            latestChapterTitle = latestTitle,
            chaptersLeft = chaptersLeft,
            syncStatus = syncStatus,
            lastSyncedAt = lastSyncedAt
        )
        historyDao.upsertHistory(historyEntity)
    }

    /**
     * Called after the details page loads the current chapter list. This keeps
     * the history card fresh without issuing an extra network request.
     */
    suspend fun updateChaptersFromDetails(manga: Manga, chapters: List<MangaChapter>) {
        if (chapters.isEmpty()) return
        val targetMangaId = historyIdForManga(manga)
        val existing = historyDao.getHistoryById(targetMangaId) ?: return
        val snapshot = HistoryProgressCalculator.fromChapters(
            chapters,
            existing.lastReadChapterTitle,
            existing.lastReadChapterUrl
        )
        val now = System.currentTimeMillis()
        val existingNumber = existing.latestChapterNumber
        val freshNumber = snapshot.latestChapterNumber
        val keepExistingLatest = existingNumber != null &&
            (freshNumber == null || freshNumber < existingNumber)

        if (keepExistingLatest) {
            val left = HistoryProgressCalculator.computeLeftFromLatest(
                existingNumber,
                existing.lastReadChapterTitle,
                existing.lastReadChapterUrl
            ) ?: existing.chaptersLeft
            historyDao.updateSyncResult(
                mangaId = targetMangaId,
                latestNumber = existingNumber,
                latestTitle = existing.latestChapterTitle,
                chaptersLeft = left,
                syncStatus = HistoryEntity.SYNC_SYNCED,
                syncedAt = now
            )
        } else {
            historyDao.updateSyncResult(
                mangaId = targetMangaId,
                latestNumber = freshNumber,
                latestTitle = snapshot.latestChapterTitle,
                chaptersLeft = snapshot.chaptersLeft,
                syncStatus = HistoryEntity.SYNC_SYNCED,
                syncedAt = now
            )
        }
    }

    suspend fun applyHistorySyncSuccess(
        mangaId: String,
        snapshot: com.xbrutal.kirmada.utils.ChapterSnapshot,
        syncedAt: Long
    ) {
        val existing = historyDao.getHistoryById(mangaId) ?: return
        val existingNumber = existing.latestChapterNumber
        val freshNumber = snapshot.latestChapterNumber
        if (existingNumber != null && (freshNumber == null || freshNumber < existingNumber)) {
            val left = HistoryProgressCalculator.computeLeftFromLatest(
                existingNumber,
                existing.lastReadChapterTitle,
                existing.lastReadChapterUrl
            ) ?: existing.chaptersLeft
            historyDao.updateSyncResult(
                mangaId = mangaId,
                latestNumber = existingNumber,
                latestTitle = existing.latestChapterTitle,
                chaptersLeft = left,
                syncStatus = HistoryEntity.SYNC_SYNCED,
                syncedAt = syncedAt
            )
        } else {
            historyDao.updateSyncResult(
                mangaId = mangaId,
                latestNumber = freshNumber,
                latestTitle = snapshot.latestChapterTitle,
                chaptersLeft = snapshot.chaptersLeft,
                syncStatus = HistoryEntity.SYNC_SYNCED,
                syncedAt = syncedAt
            )
        }
    }

    suspend fun applyHistorySyncError(mangaId: String, attemptedAt: Long) {
        historyDao.updateSyncStatus(mangaId, HistoryEntity.SYNC_ERROR, attemptedAt)
    }

    suspend fun updateTotalChapters(mangaId: String, totalChapters: Int) {
        if (totalChapters <= 0) return
        historyDao.updateTotalChapters(mangaId, totalChapters)
    }

    suspend fun deleteHistoryRecord(mangaId: String) {
        historyDao.deleteHistoryById(mangaId)
    }

    suspend fun clearHistory() {
        historyDao.clearAllHistory()
    }

    suspend fun exportHistorySnapshot(): List<HistoryEntity> = historyDao.getAllHistorySnapshot()

    suspend fun restoreHistoryList(records: List<HistoryEntity>) {
        if (records.isEmpty()) return
        val sanitized = records.map { record ->
            val status: String? = record.syncStatus
            val latestTitle: String? = record.latestChapterTitle
            record.copy(
                latestChapterTitle = latestTitle.orEmpty(),
                syncStatus = status ?: HistoryEntity.SYNC_UNSYNCED
            )
        }
        historyDao.restoreHistoryList(sanitized)
    }

    private fun historyIdForManga(manga: Manga): String {
        return if (manga.isOFFLINE) {
            DownloadIds.offlineMangaId(manga.src.name, manga.id)
        } else {
            DownloadIds.rawMangaId(manga.id)
        }
    }
}
