package com.xbrutal.kirmada.ui.downloads

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.xbrutal.core.Download.DownloadState
import com.xbrutal.core.Manga.Manga
import com.xbrutal.kirmada.data.db.DownloadChapterEntity
import com.xbrutal.kirmada.data.db.DownloadedMangaEntity
import com.xbrutal.kirmada.data.download.DownloadCoordinator
import com.xbrutal.kirmada.data.download.DownloadProgress
import com.xbrutal.kirmada.data.download.QueueProgress
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class DownloadedTitle(
    val mangaKey: String,
    val manga: Manga,
    val completedChapters: Int,
    val totalChapters: Int,
    val sizeBytes: Long
)

data class DownloadsUiState(
    val titles: List<DownloadedTitle> = emptyList(),
    val queue: QueueProgress = QueueProgress(null, emptyList(), 0f, 0, 0, 0, 0, 0, 0, 0, null),
    val totalBytes: Long = 0L
)

class DownloadsViewModel(application: Application) : AndroidViewModel(application) {
    private val coordinator = DownloadCoordinator.get(application)
    private val repository = coordinator.repository

    val uiState: StateFlow<DownloadsUiState> = combine(
        repository.allManga,
        repository.allChapters
    ) { mangaEntities, chapters ->
        buildState(mangaEntities, chapters)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        DownloadsUiState()
    )

    private fun buildState(
        mangaEntities: List<DownloadedMangaEntity>,
        chapters: List<DownloadChapterEntity>
    ): DownloadsUiState {
        val byManga = chapters.groupBy { it.mangaKey }
        val titles = mangaEntities.mapNotNull { entity ->
            val all = byManga[entity.mangaKey].orEmpty()
            val completed = all.filter { it.state == DownloadState.COMPLETED.name }
            if (completed.isEmpty()) return@mapNotNull null
            DownloadedTitle(
                mangaKey = entity.mangaKey,
                manga = entity.toManga(repository.gson, offline = true, completedChapters = completed),
                completedChapters = completed.size,
                totalChapters = all.size,
                sizeBytes = completed.sumOf { it.bytes }
            )
        }
        return DownloadsUiState(
            titles = titles,
            queue = DownloadProgress.compute(chapters),
            totalBytes = titles.sumOf { it.sizeBytes }
        )
    }

    fun pauseAll() = coordinator.pauseAll()
    fun resumeAll() = coordinator.resumeAll()
    fun pauseJob(id: String) = coordinator.pauseJob(id)
    fun resumeJob(id: String) = coordinator.resumeJob(id)
    fun retryJob(id: String) = coordinator.retryJob(id)
    fun cancelJob(id: String) = coordinator.cancelJob(id)
    fun deleteManga(mangaKey: String) = coordinator.deleteManga(mangaKey)
}
