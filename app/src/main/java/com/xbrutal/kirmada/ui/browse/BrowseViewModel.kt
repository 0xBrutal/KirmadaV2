package com.xbrutal.kirmada.ui.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xbrutal.core.Manga.Listener.ResultListener
import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Manga.MangaGenre
import com.xbrutal.core.Manga.MangaSources
import com.xbrutal.core.Utils.CloudflareChallengeException
import com.xbrutal.kirmada.data.db.toManga
import com.xbrutal.kirmada.data.repository.MangaRepository
import com.xbrutal.kirmada.utils.ScrapperFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BrowseUiState(
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val cfChallengeUrl: String? = null,
    val mangas: List<Manga> = emptyList()
)

class BrowseViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(BrowseUiState())
    val uiState: StateFlow<BrowseUiState> = _uiState.asStateFlow()

    private var favoritesJob: Job? = null
    private var searchJob: Job? = null

    private var cachedFilter: String? = null
    private var cachedNsfw: Boolean? = null
    private var cachedSource: MangaSources? = null
    private var cachedQuery: String? = null
    private var cachedGenres: Set<MangaGenre>? = null

    fun updateSearchQuery(
        query: String,
        activeFilter: String,
        isNsfwEnabled: Boolean,
        source: MangaSources,
        selectedGenres: Set<MangaGenre> = emptySet(),
        repository: MangaRepository? = null,
        debounceMs: Long = 500L
    ) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        searchJob?.cancel()

        if (query.isBlank()) {
            fetchScrapperData(
                activeFilter = activeFilter,
                isNsfwEnabled = isNsfwEnabled,
                source = source,
                query = query,
                selectedGenres = selectedGenres,
                forceRefresh = true,
                repository = repository
            )
        } else {
            searchJob = viewModelScope.launch {
                delay(debounceMs)
                fetchScrapperData(
                    activeFilter = activeFilter,
                    isNsfwEnabled = isNsfwEnabled,
                    source = source,
                    query = query,
                    selectedGenres = selectedGenres,
                    forceRefresh = true,
                    repository = repository
                )
            }
        }
    }

    fun clearCfChallenge() {
        _uiState.value = _uiState.value.copy(cfChallengeUrl = null, isLoading = false)
    }

    fun fetchScrapperData(
        activeFilter: String,
        isNsfwEnabled: Boolean,
        source: MangaSources,
        query: String = _uiState.value.searchQuery,
        selectedGenres: Set<MangaGenre> = emptySet(),
        forceRefresh: Boolean = false,
        repository: MangaRepository? = null
    ) {
        searchJob?.cancel()
        val isFavoritesFilter = activeFilter.equals("Favourites", ignoreCase = true) ||
                activeFilter.equals("Favorites", ignoreCase = true)

        if (isFavoritesFilter) {
            if (repository != null) {
                favoritesJob?.cancel()
                cachedFilter = activeFilter
                cachedNsfw = isNsfwEnabled
                cachedSource = source
                cachedQuery = query
                cachedGenres = selectedGenres

                _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, cfChallengeUrl = null)
                favoritesJob = viewModelScope.launch {
                    repository.allFavorites.collect { favoritesList ->
                        val mangaList = favoritesList.map { it.toManga() }
                        _uiState.value = _uiState.value.copy(
                            mangas = mangaList,
                            isLoading = false,
                            errorMessage = if (mangaList.isEmpty()) "No saved favorites yet" else null
                        )
                    }
                }
            }
            return
        }

        // Active filter is NOT favorites -> cancel active favorites collection job
        favoritesJob?.cancel()
        favoritesJob = null

        // Smart Caching: Skip refetching if parameters haven't changed and cached data is available
        if (!forceRefresh &&
            _uiState.value.mangas.isNotEmpty() &&
            _uiState.value.errorMessage == null &&
            cachedFilter == activeFilter &&
            cachedNsfw == isNsfwEnabled &&
            cachedSource == source &&
            cachedQuery == query &&
            cachedGenres == selectedGenres
        ) {
            return
        }

        val isSourceOrFilterChanged = cachedSource != source || cachedFilter != activeFilter || forceRefresh

        cachedFilter = activeFilter
        cachedNsfw = isNsfwEnabled
        cachedSource = source
        cachedQuery = query
        cachedGenres = selectedGenres

        _uiState.value = _uiState.value.copy(
            mangas = if (isSourceOrFilterChanged) emptyList() else _uiState.value.mangas,
            isLoading = true,
            errorMessage = null,
            cfChallengeUrl = null
        )
        val scrapper = ScrapperFactory.getScrapper(source)
        val listener = object : ResultListener {
            override fun onMangas(mangas: MutableList<Manga>?) {
                if (!mangas.isNullOrEmpty()) {
                    _uiState.value = _uiState.value.copy(
                        mangas = mangas,
                        isLoading = false,
                        errorMessage = null,
                        cfChallengeUrl = null
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "No items returned from ${source.name}"
                    )
                }
            }

            override fun onCloudflareChallenge(challenge: CloudflareChallengeException, src: MangaSources?) {
                if (src != null) {
                    cachedSource = src
                }
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = null,
                    cfChallengeUrl = challenge.url
                )
            }

            override fun onError(errorMsg: String?, src: MangaSources?) {
                if (src != null) {
                    cachedSource = src
                }
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = errorMsg ?: "Failed to connect to ${src?.name ?: source.name}"
                )
            }
        }

        if (query.isNotBlank()) {
            scrapper.onSearchResult(query.trim(), isNsfwEnabled, listener)
        } else if (selectedGenres.isNotEmpty()) {
            scrapper.onHomePage(selectedGenres.toList(), isNsfwEnabled, listener)
        } else {
            val isUpdates = activeFilter == "Hot Updates"
            scrapper.onHomePage(isUpdates, isNsfwEnabled, listener)
        }
    }

    fun retry(repository: MangaRepository? = null) {
        val s = cachedSource ?: return
        _uiState.value = _uiState.value.copy(cfChallengeUrl = null, errorMessage = null)
        val f = cachedFilter ?: "Trending"
        val n = cachedNsfw ?: false
        val q = cachedQuery ?: ""
        val g = cachedGenres ?: emptySet()
        fetchScrapperData(f, n, s, q, g, forceRefresh = true, repository = repository)
    }
}
