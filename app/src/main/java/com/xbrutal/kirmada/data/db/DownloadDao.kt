package com.xbrutal.kirmada.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {

    // ----- Library metadata -----

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertManga(manga: DownloadedMangaEntity)

    @Query("SELECT * FROM downloaded_manga WHERE mangaKey = :mangaKey")
    suspend fun getManga(mangaKey: String): DownloadedMangaEntity?

    @Query("SELECT * FROM downloaded_manga WHERE mangaKey = :mangaKey")
    fun observeManga(mangaKey: String): Flow<DownloadedMangaEntity?>

    @Query("SELECT * FROM downloaded_manga ORDER BY updatedAt DESC")
    fun observeAllManga(): Flow<List<DownloadedMangaEntity>>

    @Query("UPDATE downloaded_manga SET coverPath = :coverPath, updatedAt = :updatedAt WHERE mangaKey = :mangaKey")
    suspend fun updateCover(mangaKey: String, coverPath: String?, updatedAt: Long)

    @Query("DELETE FROM downloaded_manga WHERE mangaKey = :mangaKey")
    suspend fun deleteManga(mangaKey: String)

    // ----- Chapter jobs and completed chapters -----

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapter(chapter: DownloadChapterEntity)

    @Query("SELECT * FROM download_chapters WHERE id = :id")
    suspend fun getChapter(id: String): DownloadChapterEntity?

    @Query("SELECT * FROM download_chapters WHERE id = :id")
    fun observeChapter(id: String): Flow<DownloadChapterEntity?>

    @Query("SELECT * FROM download_chapters WHERE mangaKey = :mangaKey")
    fun observeChaptersForManga(mangaKey: String): Flow<List<DownloadChapterEntity>>

    @Query("SELECT * FROM download_chapters ORDER BY updatedAt DESC")
    fun observeAllChapters(): Flow<List<DownloadChapterEntity>>

    @Query("SELECT * FROM download_chapters ORDER BY updatedAt DESC")
    suspend fun getAllChapters(): List<DownloadChapterEntity>

    @Query("SELECT * FROM download_chapters WHERE mangaKey = :mangaKey")
    suspend fun getChaptersSnapshot(mangaKey: String): List<DownloadChapterEntity>

    @Query(
        "SELECT * FROM download_chapters WHERE mangaKey = :mangaKey " +
            "AND chapterUrl = :chapterUrl AND state = 'COMPLETED' LIMIT 1"
    )
    suspend fun getCompletedChapterByUrl(mangaKey: String, chapterUrl: String): DownloadChapterEntity?

    @Query("SELECT * FROM download_chapters WHERE state IN ('QUEUED','RESOLVING','DOWNLOADING')")
    suspend fun getRunnableChapters(): List<DownloadChapterEntity>

    @Query("SELECT * FROM download_chapters WHERE state = 'QUEUED'")
    suspend fun getQueuedChapters(): List<DownloadChapterEntity>

    @Query("SELECT state FROM download_chapters")
    suspend fun getAllStates(): List<String>

    @Query("DELETE FROM download_chapters WHERE id = :id")
    suspend fun deleteChapter(id: String)

    @Query("DELETE FROM download_chapters WHERE mangaKey = :mangaKey")
    suspend fun deleteChaptersForManga(mangaKey: String)

    @Query(
        "UPDATE download_chapters SET state = 'QUEUED', updatedAt = :updatedAt " +
            "WHERE state IN ('RESOLVING','DOWNLOADING')"
    )
    suspend fun normalizeInterrupted(updatedAt: Long)

    @Query(
        "UPDATE download_chapters SET state = 'PAUSED', updatedAt = :updatedAt " +
            "WHERE state IN ('QUEUED','RESOLVING','DOWNLOADING')"
    )
    suspend fun pauseAllRunnable(updatedAt: Long)

    @Query(
        "UPDATE download_chapters SET state = 'QUEUED', error = NULL, challengeUrl = NULL, updatedAt = :updatedAt " +
            "WHERE state = 'PAUSED'"
    )
    suspend fun resumeAllPaused(updatedAt: Long)

    @Query(
        "UPDATE download_chapters SET state = :state, updatedAt = :updatedAt " +
            "WHERE state IN ('QUEUED','RESOLVING','DOWNLOADING')"
    )
    suspend fun markRunnableState(state: String, updatedAt: Long)

    @Query("SELECT MAX(sessionId) FROM download_chapters WHERE state IN ('QUEUED','RESOLVING','DOWNLOADING','PAUSED')")
    suspend fun currentRunnableSession(): Long?

    @Query("SELECT MAX(sessionId) FROM download_chapters")
    suspend fun latestSession(): Long?

    @Query(
        "UPDATE download_chapters SET sessionId = :sessionId, state = 'QUEUED', error = NULL, " +
            "challengeUrl = NULL, updatedAt = :updatedAt WHERE id = :id"
    )
    suspend fun requeueChapter(id: String, sessionId: Long, updatedAt: Long)
}
