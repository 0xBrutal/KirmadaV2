package com.xbrutal.kirmada.ui.downloads

import androidx.lifecycle.ViewModel
import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Manga.MangaSources
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DownloadsViewModel : ViewModel() {
    private val _downloadedRecords = MutableStateFlow<List<DownloadRecord>>(emptyList())
    val downloadedRecords: StateFlow<List<DownloadRecord>> = _downloadedRecords.asStateFlow()

    init {
        loadDownloads()
    }

    private fun loadDownloads() {
        _downloadedRecords.value = listOf(
            DownloadRecord(Manga("1", "Solo Leveling", "", "", MangaSources.ATSU), 179, 1240.5f),
            DownloadRecord(Manga("2", "Jujutsu Kaisen", "", "", MangaSources.ATSU), 50, 420.0f),
            DownloadRecord(Manga("3", "Tower of God", "", "", MangaSources.ATSU), 120, 980.2f)
        )
    }
}
