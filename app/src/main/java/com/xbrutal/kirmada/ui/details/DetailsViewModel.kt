package com.xbrutal.kirmada.ui.details

import androidx.lifecycle.ViewModel
import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Manga.Scrapper.Atsu
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DetailsUiState(
    val isDetailsLoading: Boolean = false,
    val detailsError: String? = null,
    val detailsVersion: Int = 0,
    val isFavorite: Boolean = false,
    val isDescriptionExpanded: Boolean = false,
    val chapterSearchQuery: String = "",
    val isSortAscending: Boolean = false,
    val isSingleScanMode: Boolean = false,
    val showBatchDialog: Boolean = false
)

class DetailsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DetailsUiState())
    val uiState: StateFlow<DetailsUiState> = _uiState.asStateFlow()

    private var loadedMangaId: String? = null

    fun loadMangaDetails(manga: Manga) {
        // Attach listener so ANY property mutation on manga triggers a live UI state update
        manga.setChangeListener { _ ->
            _uiState.value = _uiState.value.copy(
                isDetailsLoading = false,
                detailsVersion = _uiState.value.detailsVersion + 1
            )
        }

        if (loadedMangaId == manga.id && !manga.description.isNullOrEmpty()) {
            return
        }

        loadedMangaId = manga.id
        _uiState.value = _uiState.value.copy(isDetailsLoading = true, detailsError = null)

        val atsu = Atsu()
        atsu.onMangaDetails(manga) { errorMessage ->
            _uiState.value = _uiState.value.copy(
                isDetailsLoading = false,
                detailsError = errorMessage ?: "Failed to load details"
            )
        }
    }

    fun toggleFavorite() {
        _uiState.value = _uiState.value.copy(isFavorite = !_uiState.value.isFavorite)
    }

    fun toggleDescriptionExpanded() {
        _uiState.value = _uiState.value.copy(isDescriptionExpanded = !_uiState.value.isDescriptionExpanded)
    }

    fun updateChapterSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(chapterSearchQuery = query)
    }

    fun toggleSortOrder() {
        _uiState.value = _uiState.value.copy(isSortAscending = !_uiState.value.isSortAscending)
    }

    fun toggleSingleScanMode() {
        _uiState.value = _uiState.value.copy(isSingleScanMode = !_uiState.value.isSingleScanMode)
    }

    fun setBatchDialogVisible(visible: Boolean) {
        _uiState.value = _uiState.value.copy(showBatchDialog = visible)
    }
}
