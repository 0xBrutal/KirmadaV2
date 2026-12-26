package com.xbrutal.kirmada.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(history: HistoryEntity)

    @Query("DELETE FROM history WHERE mangaId = :mangaId")
    suspend fun deleteHistoryById(mangaId: String)

    @Query("SELECT * FROM history WHERE mangaId = :mangaId")
    suspend fun getHistoryById(mangaId: String): HistoryEntity?

    @Query("SELECT * FROM history WHERE mangaId = :mangaId")
    fun getHistoryFlowById(mangaId: String): Flow<HistoryEntity?>

    @Query("SELECT * FROM history ORDER BY lastReadTime DESC")
    fun getAllHistory(): Flow<List<HistoryEntity>>

    @Query("UPDATE history SET lastTotalChapters = :totalChapters WHERE mangaId = :mangaId")
    suspend fun updateTotalChapters(mangaId: String, totalChapters: Int)

    @Query(
        "UPDATE history SET latestChapterNumber = :latestNumber, " +
            "latestChapterTitle = :latestTitle, chaptersLeft = :chaptersLeft, " +
            "syncStatus = :syncStatus, lastSyncedAt = :syncedAt WHERE mangaId = :mangaId"
    )
    suspend fun updateSyncResult(
        mangaId: String,
        latestNumber: Double?,
        latestTitle: String,
        chaptersLeft: Int?,
        syncStatus: String,
        syncedAt: Long
    )

    @Query("UPDATE history SET syncStatus = :syncStatus, lastSyncedAt = :syncedAt WHERE mangaId = :mangaId")
    suspend fun updateSyncStatus(mangaId: String, syncStatus: String, syncedAt: Long)

    @Query("DELETE FROM history")
    suspend fun clearAllHistory()

    @Query("SELECT * FROM history ORDER BY lastReadTime DESC")
    suspend fun getAllHistorySnapshot(): List<HistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreHistoryList(records: List<HistoryEntity>)
}
