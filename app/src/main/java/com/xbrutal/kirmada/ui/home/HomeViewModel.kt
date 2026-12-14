package com.xbrutal.kirmada.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xbrutal.core.Manga.Manga
import com.xbrutal.kirmada.data.db.toManga
import com.xbrutal.kirmada.data.repository.MangaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class HistoryMangaRecord(
    val manga: Manga,
    val currentChapter: String,
    val lastReadChapterUrl: String,
    val progress: Float, // 0.0 to 1.0
    val lastReadTime: String,
    val dateCategory: String
)

class HomeViewModel : ViewModel() {
    private val _historyRecords = MutableStateFlow<List<HistoryMangaRecord>>(emptyList())
    val historyRecords: StateFlow<List<HistoryMangaRecord>> = _historyRecords.asStateFlow()

    fun observeHistory(repository: MangaRepository) {
        viewModelScope.launch {
            repository.allHistory.collect { historyEntities ->
                val records = historyEntities.map { entity ->
                    val manga = entity.toManga()
                    val (timeStr, category) = formatTimeAndCategory(entity.lastReadTime)
                    HistoryMangaRecord(
                        manga = manga,
                        currentChapter = entity.lastReadChapterTitle.ifEmpty { "Ch. 1" },
                        lastReadChapterUrl = entity.lastReadChapterUrl,
                        progress = entity.progress,
                        lastReadTime = timeStr,
                        dateCategory = category
                    )
                }
                _historyRecords.value = records
            }
        }
    }

    fun deleteHistoryRecord(repository: MangaRepository, mangaId: String) {
        viewModelScope.launch {
            repository.deleteHistoryRecord(mangaId)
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
