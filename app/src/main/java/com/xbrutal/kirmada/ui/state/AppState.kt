package com.xbrutal.kirmada.ui.state

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.xbrutal.core.Manga.MangaGenre
import com.xbrutal.core.Manga.Sources
import com.xbrutal.core.Utils.DNSOptions
import com.xbrutal.kirmada.data.preferences.AppPreferences
import com.xbrutal.kirmada.utils.GenreProvider

enum class ContentMode(val label: String) {
    READING("Reading"),
    ANIME_MOVIES("Anime & Movies")
}

class AppState(private val preferences: AppPreferences? = null) {
    var contentMode by mutableStateOf(preferences?.contentMode ?: ContentMode.READING)
        private set

    var isIncognito by mutableStateOf(preferences?.isIncognito ?: false)
        private set

    var isNsfwEnabled by mutableStateOf(preferences?.isNsfwEnabled ?: false)
        private set

    var selectedSource by mutableStateOf(preferences?.selectedSource ?: Sources.ATSU)
        private set

    var dnsOption by mutableStateOf(preferences?.dnsOption ?: DNSOptions.SYSTEM)
        private set

    var activeFilter by mutableStateOf("Trending")
        private set

    var selectedGenre by mutableStateOf<String?>(null)

    var selectedGenresSet by mutableStateOf<Set<MangaGenre>>(emptySet())
        private set

    fun updateContentMode(mode: ContentMode) {
        contentMode = mode
        preferences?.contentMode = mode
    }

    fun updateSelectedSource(source: Sources) {
        if (selectedSource != source) {
            selectedGenresSet = emptySet()
            selectedGenre = null
        }
        selectedSource = source
        preferences?.selectedSource = source
    }

    fun updateDnsOption(dns: DNSOptions) {
        dnsOption = dns
        preferences?.dnsOption = dns
    }

    fun updateActiveFilter(filter: String) {
        activeFilter = filter
    }

    fun updateSelectedGenre(genre: String?) {
        selectedGenre = genre
    }

    fun updateSelectedGenresSet(genres: Set<MangaGenre>) {
        selectedGenresSet = genres
    }

    fun selectGenreByName(genreName: String) {
        val matchedGenre = GenreProvider.getGenresForSource(selectedSource).find {
            it.name.equals(genreName, ignoreCase = true) || it.tag.equals(genreName, ignoreCase = true)
        }
        if (matchedGenre != null) {
            updateSelectedGenresSet(setOf(matchedGenre))
        } else {
            updateSelectedGenresSet(emptySet())
        }
    }

    fun toggleIncognito() {
        val newValue = !isIncognito
        isIncognito = newValue
        preferences?.isIncognito = newValue
    }

    fun toggleNsfw() {
        val newValue = !isNsfwEnabled
        isNsfwEnabled = newValue
        preferences?.isNsfwEnabled = newValue
    }
}

@Composable
fun rememberAppState(
    context: Context = LocalContext.current
): AppState {
    val preferences = remember(context) { AppPreferences(context) }
    return remember(preferences) { AppState(preferences) }
}
