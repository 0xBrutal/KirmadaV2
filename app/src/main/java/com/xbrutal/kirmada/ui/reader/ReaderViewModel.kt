package com.xbrutal.kirmada.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xbrutal.core.Manga.Listener.PageListener
import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Manga.MangaType
import com.xbrutal.core.Utils.CloudflareChallengeException
import com.xbrutal.kirmada.data.download.DownloadIds
import com.xbrutal.kirmada.data.download.DownloadRepository
import com.xbrutal.kirmada.data.preferences.AppPreferences
import com.xbrutal.kirmada.data.preferences.ReadingDirection
import com.xbrutal.kirmada.data.repository.MangaRepository
import com.xbrutal.kirmada.utils.ScrapperFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReaderUiState(
    val isLoadingPages: Boolean = false,
    val pagesError: String? = null,
    val cfChallengeUrl: String? = null,
    val pagesMap: Map<Int, String> = emptyMap(),
    val showControls: Boolean = true,
    val showSettingsSheet: Boolean = false,
    val sharedSessionScale: Float = 1.0f,
    val novelTheme: NovelThemePreset = NovelThemePreset.SEPIA,
    val novelFontSize: Float = 16f,
    val readerMode: ReaderMode = ReaderMode.HORIZONTAL_PAGER,
    val readingDirection: ReadingDirection = ReadingDirection.LEFT_TO_RIGHT,
    val initialPage: Int = 0,
    val currentChapterUrl: String? = null
)

class ReaderViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    private var loadGeneration = 0
    private var lastChapterTitle: String = ""
    private var lastRepository: DownloadRepository? = null

    fun loadPreferences(appPreferences: AppPreferences) {
        _uiState.update {
            it.copy(
                readingDirection = appPreferences.readingDirection,
                readerMode = appPreferences.defaultReaderMode
            )
        }
    }

    fun clearCfChallenge() {
        _uiState.update { it.copy(cfChallengeUrl = null, isLoadingPages = false) }
    }

    fun initReader(
        manga: Manga,
        chapterUrl: String,
        savedPage: Int = 0,
        defaultMode: ReaderMode? = null,
        chapterTitle: String = "",
        downloadRepository: DownloadRepository? = null
    ) {
        val initialMode = when (manga.type) {
            MangaType.NOVEL -> ReaderMode.NOVEL_TEXT
            MangaType.MANHWA -> ReaderMode.WEBTOON_VERTICAL
            else -> defaultMode ?: _uiState.value.readerMode
        }
        lastChapterTitle = chapterTitle
        lastRepository = downloadRepository ?: lastRepository
        val generation = ++loadGeneration

        _uiState.update {
            it.copy(
                readerMode = initialMode,
                isLoadingPages = true,
                pagesError = null,
                cfChallengeUrl = null,
                pagesMap = emptyMap(),
                currentChapterUrl = chapterUrl,
                initialPage = savedPage,
                showControls = true
            )
        }

        val repo = lastRepository
        if (repo != null) {
            viewModelScope.launch {
                val mangaKey = DownloadIds.mangaKey(manga.src.name, manga.id)
                val local = repo.getCompletedChapter(mangaKey, chapterTitle, chapterUrl)
                val localPages = local?.let { repo.loadLocalPages(it, manga.type == MangaType.NOVEL) }
                if (generation != loadGeneration) return@launch
                if (localPages != null && localPages.pages.isNotEmpty()) {
                    _uiState.update {
                        it.copy(
                            pagesMap = localPages.pages,
                            isLoadingPages = false,
                            pagesError = null,
                            cfChallengeUrl = null
                        )
                    }
                    return@launch
                }
                if (manga.isOFFLINE) {
                    _uiState.update {
                        it.copy(
                            isLoadingPages = false,
                            pagesError = "This chapter is not downloaded"
                        )
                    }
                    return@launch
                }
                loadOnline(manga, chapterUrl, generation)
            }
        } else {
            loadOnline(manga, chapterUrl, generation)
        }
    }

    private fun loadOnline(manga: Manga, chapterUrl: String, generation: Int) {
        try {
            val scrapper = ScrapperFactory.getScrapper(manga.src)
            scrapper.onPages(manga, chapterUrl, object : PageListener {
                override fun onPages(pages: MutableMap<Int, String>?) {
                    if (generation != loadGeneration) return
                    if (!pages.isNullOrEmpty()) {
                        _uiState.update {
                            it.copy(
                                pagesMap = pages,
                                isLoadingPages = false,
                                pagesError = null,
                                cfChallengeUrl = null
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoadingPages = false,
                                pagesError = "No pages returned for this chapter"
                            )
                        }
                    }
                }

                override fun onCloudflareChallenge(challenge: CloudflareChallengeException) {
                    if (generation != loadGeneration) return
                    _uiState.update {
                        it.copy(
                            isLoadingPages = false,
                            pagesError = null,
                            cfChallengeUrl = challenge.url
                        )
                    }
                }

                override fun onError(errorMessage: String?) {
                    if (generation != loadGeneration) return
                    _uiState.update {
                        it.copy(
                            isLoadingPages = false,
                            pagesError = errorMessage ?: "Failed to load chapter pages"
                        )
                    }
                }
            })
        } catch (error: Exception) {
            if (generation == loadGeneration) {
                _uiState.update {
                    it.copy(
                        isLoadingPages = false,
                        pagesError = error.message ?: "Failed to load chapter pages"
                    )
                }
            }
        }
    }

    fun recordHistory(
        repository: MangaRepository,
        manga: Manga,
        chapterTitle: String,
        chapterUrl: String,
        progress: Float,
        isIncognito: Boolean
    ) {
        if (isIncognito) return
        viewModelScope.launch {
            repository.recordHistory(
                manga = manga,
                chapterTitle = chapterTitle,
                chapterUrl = chapterUrl,
                progress = progress,
                totalChapters = manga.chapters?.size ?: 0,
                isIncognito = isIncognito
            )
        }
    }

    fun retry(manga: Manga) {
        val url = _uiState.value.currentChapterUrl ?: return
        _uiState.update { it.copy(cfChallengeUrl = null, pagesError = null) }
        initReader(manga, url, chapterTitle = lastChapterTitle, downloadRepository = lastRepository)
    }

    fun toggleControls() {
        _uiState.update { it.copy(showControls = !it.showControls) }
    }

    fun setSettingsSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showSettingsSheet = visible) }
    }

    fun updateSessionScale(scale: Float) {
        _uiState.update { it.copy(sharedSessionScale = scale) }
    }

    fun updateNovelTheme(theme: NovelThemePreset) {
        _uiState.update { it.copy(novelTheme = theme) }
    }

    fun updateNovelFontSize(fontSize: Float) {
        _uiState.update { it.copy(novelFontSize = fontSize) }
    }

    fun updateReaderMode(mode: ReaderMode, appPreferences: AppPreferences? = null) {
        appPreferences?.defaultReaderMode = mode
        _uiState.update { it.copy(readerMode = mode) }
    }

    fun updateReadingDirection(direction: ReadingDirection, appPreferences: AppPreferences? = null) {
        appPreferences?.readingDirection = direction
        _uiState.update { it.copy(readingDirection = direction) }
    }
}
