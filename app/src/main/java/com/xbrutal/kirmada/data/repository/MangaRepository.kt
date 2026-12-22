package com.xbrutal.kirmada.data.repository

import com.xbrutal.core.Manga.Manga
import com.xbrutal.kirmada.data.db.AppDatabase
import com.xbrutal.kirmada.data.db.FavoriteEntity
import com.xbrutal.kirmada.data.db.HistoryEntity
import com.xbrutal.kirmada.data.db.toFavoriteEntity
import com.xbrutal.kirmada.utils.ChapterUtils
import kotlinx.coroutines.flow.Flow

class MangaRepository(private val database: AppDatabase) {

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

    suspend fun recordHistory(
        manga: Manga,
        chapterTitle: String,
        chapterUrl: String,
        progress: Float = 0f,
        totalChapters: Int = 0,
        isIncognito: Boolean = false
    ) {
        if (isIncognito) return

        val targetMangaId = if (manga.isOFFLINE) {
            com.xbrutal.kirmada.data.download.DownloadIds.offlineMangaId(manga.src.name, manga.id)
        } else {
            com.xbrutal.kirmada.data.download.DownloadIds.rawMangaId(manga.id)
        }

        val existing = historyDao.getHistoryById(targetMangaId)
        val finalTotalChapters = if (totalChapters > 0) {
            totalChapters
        } else {
            existing?.lastTotalChapters ?: 0
        }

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
            lastReadTime = System.currentTimeMillis(),
            lastTotalChapters = finalTotalChapters,
            lastReadChapterTitle = chapterTitle,
            lastReadChapterUrl = chapterUrl,
            progress = run {
                val chaptersList = manga.chapters
                if (!manga.isOFFLINE && !chaptersList.isNullOrEmpty()) {
                    // Requirement #6: For online manga, calculate progress using current chapter number / latest chapter number
                    val currentNum = ChapterUtils.parseChapterNumber(chapterTitle)
                    val maxNum = chaptersList.mapNotNull { ChapterUtils.parseChapterNumber(it.title) }.maxOrNull()
                    if (currentNum != null && maxNum != null && maxNum > 0.0) {
                        (currentNum.toFloat() / maxNum.toFloat()).coerceIn(0f, 1f)
                    } else if (finalTotalChapters > 0) {
                        val rawIndex = chaptersList.indexOfFirst { it.url == chapterUrl || it.title == chapterTitle }
                        if (rawIndex >= 0) {
                            ((rawIndex + 1f) / finalTotalChapters.toFloat()).coerceIn(0f, 1f)
                        } else progress.coerceIn(0f, 1f)
                    } else {
                        progress.coerceIn(0f, 1f)
                    }
                } else if (finalTotalChapters > 0 && !chaptersList.isNullOrEmpty()) {
                    // For offline/downloaded manga, calculate progress using chapter index position
                    val rawIndex = chaptersList.indexOfFirst { it.url == chapterUrl || it.title == chapterTitle }
                    if (rawIndex >= 0) {
                        val isDescending = if (chaptersList.size > 1) {
                            val firstNum = ChapterUtils.parseChapterNumber(chaptersList.first().title) ?: 0.0
                            val lastNum = ChapterUtils.parseChapterNumber(chaptersList.last().title) ?: 0.0
                            firstNum > lastNum
                        } else false

                        val effectiveIndex = if (isDescending) {
                            (chaptersList.size - 1 - rawIndex)
                        } else {
                            rawIndex
                        }

                        ((effectiveIndex + 1f) / finalTotalChapters.toFloat()).coerceIn(0f, 1f)
                    } else {
                        val parsedNum = ChapterUtils.parseChapterNumber(chapterTitle)
                        if (parsedNum != null) {
                            (parsedNum.toFloat() / finalTotalChapters.toFloat()).coerceIn(0f, 1f)
                        } else {
                            progress.coerceIn(0f, 1f)
                        }
                    }
                } else {
                    progress.coerceIn(0f, 1f)
                }
            }
        )
        historyDao.upsertHistory(historyEntity)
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
        if (records.isNotEmpty()) {
            historyDao.restoreHistoryList(records)
        }
    }
}
