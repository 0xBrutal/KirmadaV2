package com.xbrutal.kirmada.ui.home

import androidx.lifecycle.ViewModel
import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Manga.Sources
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class HomeViewModel : ViewModel() {
    private val _historyRecords = MutableStateFlow<List<HistoryMangaRecord>>(emptyList())
    val historyRecords: StateFlow<List<HistoryMangaRecord>> = _historyRecords.asStateFlow()

    init {
        loadHistoryRecords()
    }

    private fun loadHistoryRecords() {
        _historyRecords.value = listOf(
            HistoryMangaRecord(
                manga = Manga("1", "Solo Leveling", "", "", Sources.ATSU).apply {
                    setRating(4.9f)
                    setNSFW(false)
                },
                currentChapter = "Ch. 179",
                progress = 0.85f,
                lastReadTime = "10 mins ago",
                dateCategory = "Today"
            ),
            HistoryMangaRecord(
                manga = Manga("2", "Jujutsu Kaisen", "", "", Sources.ATSU).apply {
                    setRating(4.8f)
                    setNSFW(false)
                },
                currentChapter = "Ch. 250",
                progress = 0.60f,
                lastReadTime = "2 hours ago",
                dateCategory = "Today"
            ),
            HistoryMangaRecord(
                manga = Manga("3", "Chainsaw Man", "", "", Sources.ATSU).apply {
                    setRating(4.7f)
                    setNSFW(true)
                },
                currentChapter = "Ch. 145",
                progress = 0.90f,
                lastReadTime = "Yesterday",
                dateCategory = "Yesterday"
            ),
            HistoryMangaRecord(
                manga = Manga("4", "Tower of God", "", "", Sources.ATSU).apply {
                    setRating(4.8f)
                    setNSFW(false)
                },
                currentChapter = "Ch. 580",
                progress = 0.45f,
                lastReadTime = "Yesterday",
                dateCategory = "Yesterday"
            ),
            HistoryMangaRecord(
                manga = Manga("5", "Demon Slayer", "", "", Sources.ATSU).apply {
                    setRating(4.7f)
                    setNSFW(false)
                },
                currentChapter = "Ch. 205",
                progress = 1.0f,
                lastReadTime = "3 days ago",
                dateCategory = "This Week"
            )
        )
    }
}
