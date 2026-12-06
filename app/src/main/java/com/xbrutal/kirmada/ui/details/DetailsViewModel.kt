package com.xbrutal.kirmada.ui.details

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DetailsUiState(
    val isFavorite: Boolean = false,
    val isDescriptionExpanded: Boolean = false,
    val chapterSearchQuery: String = "",
    val isSortAscending: Boolean = false,
    val showBatchDialog: Boolean = false
)

class DetailsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DetailsUiState())
    val uiState: StateFlow<DetailsUiState> = _uiState.asStateFlow()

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

    fun setBatchDialogVisible(visible: Boolean) {
        _uiState.value = _uiState.value.copy(showBatchDialog = visible)
    }
}
