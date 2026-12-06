package com.xbrutal.kirmada.ui.reader

import androidx.lifecycle.ViewModel
import com.xbrutal.core.Manga.Listener.PageListener
import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Manga.MangaType
import com.xbrutal.core.Manga.Scrapper.Atsu
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ReaderUiState(
    val isLoadingPages: Boolean = false,
    val pagesError: String? = null,
    val pagesMap: Map<Int, String> = emptyMap(),
    val showControls: Boolean = true,
    val showSettingsSheet: Boolean = false,
    val sharedSessionScale: Float = 1.0f,
    val novelTheme: NovelThemePreset = NovelThemePreset.SEPIA,
    val novelFontSize: Float = 16f,
    val readerMode: ReaderMode = ReaderMode.HORIZONTAL_PAGER
)

class ReaderViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    private var currentChapterUrl: String? = null

    fun initReader(manga: Manga, chapterUrl: String) {
        val initialMode = when (manga.type) {
            MangaType.NOVEL -> ReaderMode.NOVEL_TEXT
            MangaType.MANHWA -> ReaderMode.WEBTOON_VERTICAL
            else -> ReaderMode.HORIZONTAL_PAGER
        }

        currentChapterUrl = chapterUrl
        _uiState.value = _uiState.value.copy(
            readerMode = initialMode,
            isLoadingPages = true,
            pagesError = null
        )

        val atsu = Atsu()
        atsu.onPages(manga, chapterUrl, object : PageListener {
            override fun onPages(pages: MutableMap<Int, String>?) {
                if (!pages.isNullOrEmpty()) {
                    _uiState.value = _uiState.value.copy(
                        pagesMap = pages,
                        isLoadingPages = false,
                        pagesError = null
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoadingPages = false,
                        pagesError = "No pages returned for this chapter"
                    )
                }
            }

            override fun onError(errorMessage: String?) {
                _uiState.value = _uiState.value.copy(
                    isLoadingPages = false,
                    pagesError = errorMessage ?: "Failed to load chapter pages"
                )
            }
        })
    }

    fun retry(manga: Manga) {
        val url = currentChapterUrl ?: return
        initReader(manga, url)
    }

    fun toggleControls() {
        _uiState.value = _uiState.value.copy(showControls = !_uiState.value.showControls)
    }

    fun setSettingsSheetVisible(visible: Boolean) {
        _uiState.value = _uiState.value.copy(showSettingsSheet = visible)
    }

    fun updateSessionScale(scale: Float) {
        _uiState.value = _uiState.value.copy(sharedSessionScale = scale)
    }

    fun updateNovelTheme(theme: NovelThemePreset) {
        _uiState.value = _uiState.value.copy(novelTheme = theme)
    }

    fun updateNovelFontSize(fontSize: Float) {
        _uiState.value = _uiState.value.copy(novelFontSize = fontSize)
    }

    fun updateReaderMode(mode: ReaderMode) {
        _uiState.value = _uiState.value.copy(readerMode = mode)
    }
}
