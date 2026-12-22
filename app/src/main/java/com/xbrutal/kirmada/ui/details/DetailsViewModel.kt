package com.xbrutal.kirmada.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xbrutal.core.Download.DownloadState
import com.xbrutal.core.Manga.Listener.DetailsListener
import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Utils.CloudflareChallengeException
import com.xbrutal.kirmada.data.download.DownloadIds
import com.xbrutal.kirmada.data.download.DownloadRepository
import com.xbrutal.kirmada.data.repository.MangaRepository
import com.xbrutal.kirmada.utils.ScrapperFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetailsUiState(
    val isDetailsLoading: Boolean = false,
    val detailsError: String? = null,
    val cfChallengeUrl: String? = null,
    val detailsVersion: Int = 0,
    val isFavorite: Boolean = false,
    val isDescriptionExpanded: Boolean = false,
    val chapterSearchQuery: String = "",
    val isSortAscending: Boolean = false,
    val isSingleScanMode: Boolean = false,
    val isDownloadedOnly: Boolean = false,
    val showBatchDialog: Boolean = false,
    val lastReadChapterTitle: String? = null,
    val lastReadChapterUrl: String? = null
)

class DetailsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DetailsUiState())
    val uiState: StateFlow<DetailsUiState> = _uiState.asStateFlow()

    private var loadedMangaId: String? = null
    private var favoriteJob: Job? = null
    private var historyJob: Job? = null

    fun resetStateIfNewManga(mangaId: String) {
        if (loadedMangaId != mangaId) {
            loadedMangaId = mangaId
            favoriteJob?.cancel()
            historyJob?.cancel()
            favoriteJob = null
            historyJob = null
            _uiState.value = DetailsUiState()
        }
    }

    fun clearCfChallenge() {
        _uiState.update { it.copy(cfChallengeUrl = null, isDetailsLoading = false) }
    }

    fun observeFavoriteStatus(repository: MangaRepository, mangaId: String) {
        if (favoriteJob?.isActive == true && loadedMangaId == mangaId) return
        favoriteJob?.cancel()
        favoriteJob = viewModelScope.launch {
            repository.isFavorite(mangaId).collect { isFav ->
                _uiState.update { it.copy(isFavorite = isFav) }
            }
        }
    }

    fun observeHistoryStatus(repository: MangaRepository, mangaId: String) {
        if (historyJob?.isActive == true && loadedMangaId == mangaId) return
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            repository.getHistoryRecord(mangaId).collect { history ->
                _uiState.update {
                    it.copy(
                        lastReadChapterTitle = history?.lastReadChapterTitle?.takeIf { t -> t.isNotBlank() },
                        lastReadChapterUrl = history?.lastReadChapterUrl?.takeIf { u -> u.isNotBlank() }
                    )
                }
            }
        }
    }

    fun loadMangaDetails(
        manga: Manga,
        repository: MangaRepository? = null,
        downloadRepository: DownloadRepository? = null
    ) {
        resetStateIfNewManga(manga.id)

        manga.setChangeListener { _ ->
            _uiState.update {
                it.copy(
                    isDetailsLoading = false,
                    detailsVersion = it.detailsVersion + 1
                )
            }
            manga.chapters?.let { chs ->
                if (chs.isNotEmpty() && repository != null) {
                    viewModelScope.launch {
                        repository.updateTotalChapters(manga.id, chs.size)
                    }
                }
            }
        }

        viewModelScope.launch {
            if (manga.isOFFLINE) {
                if (downloadRepository != null) {
                    val rawId = DownloadIds.rawMangaId(manga.id)
                    val key = DownloadIds.mangaKey(manga.src.name, rawId)
                    val downloadedEntity = downloadRepository.getMangaEntity(key)
                    if (downloadedEntity != null) {
                        val completedChapters = downloadRepository.dao.getChaptersSnapshot(key)
                            .filter { it.state == DownloadState.COMPLETED.name }
                        val loadedManga = downloadedEntity.toManga(
                            downloadRepository.gson,
                            offline = true,
                            completedChapters = completedChapters
                        )
                        if (manga.description.isNullOrEmpty()) manga.description = loadedManga.description
                        if (manga.author.isNullOrEmpty()) manga.author = loadedManga.author
                        if (manga.genres.isNullOrEmpty()) manga.genres = loadedManga.genres
                        if (manga.scanlators.isNullOrEmpty()) manga.scanlators = loadedManga.scanlators
                        manga.chapters = loadedManga.chapters
                    }
                }
                _uiState.update {
                    it.copy(
                        isDetailsLoading = false,
                        detailsVersion = it.detailsVersion + 1,
                        detailsError = if (manga.chapters.isNullOrEmpty()) {
                            "No saved chapter list for this download"
                        } else null
                    )
                }
                return@launch
            }

            if (!manga.description.isNullOrEmpty() && !manga.chapters.isNullOrEmpty()) {
                _uiState.update { it.copy(isDetailsLoading = false) }
                return@launch
            }

            _uiState.update { it.copy(isDetailsLoading = true, detailsError = null, cfChallengeUrl = null) }

            val scrapper = ScrapperFactory.getScrapper(manga.src)
            scrapper.onMangaDetails(manga, object : DetailsListener {
                override fun onCloudflareChallenge(challenge: CloudflareChallengeException) {
                    _uiState.update {
                        it.copy(
                            isDetailsLoading = false,
                            detailsError = null,
                            cfChallengeUrl = challenge.url
                        )
                    }
                }

                override fun onError(errorMessage: String?) {
                    _uiState.update {
                        it.copy(
                            isDetailsLoading = false,
                            detailsError = if (!manga.chapters.isNullOrEmpty()) null else (errorMessage ?: "Failed to load details")
                        )
                    }
                }
            })
        }
    }

    fun toggleFavorite(repository: MangaRepository, manga: Manga) {
        viewModelScope.launch {
            repository.toggleFavorite(manga)
        }
    }

    fun toggleDescriptionExpanded() {
        _uiState.update { it.copy(isDescriptionExpanded = !it.isDescriptionExpanded) }
    }

    fun updateChapterSearchQuery(query: String) {
        _uiState.update { it.copy(chapterSearchQuery = query) }
    }

    fun toggleSortOrder() {
        _uiState.update { it.copy(isSortAscending = !it.isSortAscending) }
    }

    fun toggleSingleScanMode() {
        _uiState.update { it.copy(isSingleScanMode = !it.isSingleScanMode) }
    }

    fun toggleDownloadedOnly() {
        _uiState.update { it.copy(isDownloadedOnly = !it.isDownloadedOnly) }
    }

    fun setBatchDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showBatchDialog = visible) }
    }
}
