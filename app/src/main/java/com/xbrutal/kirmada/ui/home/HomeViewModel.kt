package com.xbrutal.kirmada.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xbrutal.core.Manga.Manga
import com.xbrutal.kirmada.data.db.HistoryEntity
import com.xbrutal.kirmada.data.db.toManga
import com.xbrutal.kirmada.data.repository.MangaRepository
import com.xbrutal.kirmada.data.sync.HistorySyncManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class HistoryMangaRecord(
    val historyId: String,
    val manga: Manga,
    val currentChapter: String,
    val lastReadChapterUrl: String,
    val chaptersLeft: Int?,
    val latestChapterTitle: String,
    val syncStatus: String,
    val lastReadTime: String,
    val dateCategory: String
)

class HomeViewModel : ViewModel() {
    private val _historyRecords = MutableStateFlow<List<HistoryMangaRecord>>(emptyList())
    val historyRecords: StateFlow<List<HistoryMangaRecord>> = _historyRecords.asStateFlow()

    private var historyJob: Job? = null

    fun observeHistory(repository: MangaRepository, syncManager: HistorySyncManager? = null) {
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            repository.allHistory.collect { historyEntities ->
                val records = historyEntities.map { entity ->
                    val manga = entity.toManga()
                    val (timeStr, category) = formatTimeAndCategory(entity.lastReadTime)
                    HistoryMangaRecord(
                        historyId = entity.mangaId,
                        manga = manga,
                        currentChapter = entity.lastReadChapterTitle.ifEmpty { "Ch. 1" },
                        lastReadChapterUrl = entity.lastReadChapterUrl,
                        chaptersLeft = entity.chaptersLeft,
                        latestChapterTitle = entity.latestChapterTitle,
                        syncStatus = entity.syncStatus,
                        lastReadTime = timeStr,
                        dateCategory = category
                    )
                }
                _historyRecords.value = records
                syncManager?.scheduleEligible(historyEntities)
            }
        }
    }

    fun deleteHistoryRecord(repository: MangaRepository, mangaId: String) {
        viewModelScope.launch {
            repository.deleteHistoryRecord(mangaId)
        }
    }

    fun forceSync(repository: MangaRepository, syncManager: HistorySyncManager) {
        viewModelScope.launch {
            val entities = repository.exportHistorySnapshot()
            syncManager.forceSyncAll(entities)
        }
    }

    private fun formatTimeAndCategory(timestamp: Long): Pair<String, String> {
        val now = System.currentTimeMillis()
        val diffMs = now - timestamp
        val diffMins = diffMs / (1000 * 60)
        val diffHours = diffMins / 60

        val timeString = when {
            diffMins < 1 -> "Just now"
            diffMins < 60 -> "$diffMins mins ago"
            diffHours < 24 -> "$diffHours hours ago"
            else -> {
                val sdf = SimpleDateFormat("MMM d", Locale.getDefault())
                sdf.format(Date(timestamp))
            }
        }

        val calNow = Calendar.getInstance()
        val calRead = Calendar.getInstance().apply { timeInMillis = timestamp }

        val isToday = calNow.get(Calendar.YEAR) == calRead.get(Calendar.YEAR) &&
                calNow.get(Calendar.DAY_OF_YEAR) == calRead.get(Calendar.DAY_OF_YEAR)

        calNow.add(Calendar.DAY_OF_YEAR, -1)
        val isYesterday = calNow.get(Calendar.YEAR) == calRead.get(Calendar.YEAR) &&
                calNow.get(Calendar.DAY_OF_YEAR) == calRead.get(Calendar.DAY_OF_YEAR)

        val dateCategory = when {
            isToday -> "Today"
            isYesterday -> "Yesterday"
            diffMs < 7 * 24 * 60 * 60 * 1000L -> "This Week"
            else -> "Earlier"
        }

        return Pair(timeString, dateCategory)
    }
}
