package com.xbrutal.kirmada.ui.state

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.xbrutal.core.Manga.MangaGenre
import com.xbrutal.core.Manga.MangaSources
import com.xbrutal.core.Utils.DNSOptions
import com.xbrutal.kirmada.data.preferences.AppColorTheme
import com.xbrutal.kirmada.data.preferences.AppPreferences
import com.xbrutal.kirmada.data.preferences.AppThemeMode
import com.xbrutal.kirmada.data.preferences.StartupTab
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

    var selectedSource by mutableStateOf(preferences?.selectedSource ?: MangaSources.ATSU)
        private set

    var dnsOption by mutableStateOf(preferences?.dnsOption ?: DNSOptions.SYSTEM)
        private set

    var isPrivacyModeEnabled by mutableStateOf(preferences?.isPrivacyModeEnabled ?: false)
        private set

    var themeMode by mutableStateOf(preferences?.themeMode ?: AppThemeMode.SYSTEM)
        private set

    var appColorTheme by mutableStateOf(preferences?.appColorTheme ?: AppColorTheme.DYNAMIC)
        private set

    var isDynamicColorEnabled by mutableStateOf(preferences?.isDynamicColorEnabled ?: true)
        private set

    var isOledPureBlackEnabled by mutableStateOf(preferences?.isOledPureBlackEnabled ?: false)
        private set

    var startupTab by mutableStateOf(preferences?.startupTab ?: StartupTab.HOME)
        private set

    var isKeepScreenOnEnabled by mutableStateOf(preferences?.isKeepScreenOnEnabled ?: true)
        private set

    var isAutoCheckUpdatesEnabled by mutableStateOf(preferences?.isAutoCheckUpdatesEnabled ?: true)
        private set

    var isKirmadaThemeUnlocked by mutableStateOf(preferences?.isKirmadaThemeUnlocked ?: false)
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

    fun updateSelectedSource(source: MangaSources) {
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

    fun togglePrivacyMode() {
        val newValue = !isPrivacyModeEnabled
        isPrivacyModeEnabled = newValue
        preferences?.isPrivacyModeEnabled = newValue
    }

    fun updateThemeMode(mode: AppThemeMode) {
        themeMode = mode
        preferences?.themeMode = mode
    }

    fun updateAppColorTheme(theme: AppColorTheme) {
        appColorTheme = theme
        preferences?.appColorTheme = theme
    }

    fun toggleDynamicColor() {
        val newValue = !isDynamicColorEnabled
        isDynamicColorEnabled = newValue
        preferences?.isDynamicColorEnabled = newValue
    }

    fun toggleOledPureBlack() {
        val newValue = !isOledPureBlackEnabled
        isOledPureBlackEnabled = newValue
        preferences?.isOledPureBlackEnabled = newValue
    }

    fun updateStartupTab(tab: StartupTab) {
        startupTab = tab
        preferences?.startupTab = tab
    }

    fun toggleKeepScreenOn() {
        val newValue = !isKeepScreenOnEnabled
        isKeepScreenOnEnabled = newValue
        preferences?.isKeepScreenOnEnabled = newValue
    }

    fun toggleAutoCheckUpdates() {
        val newValue = !isAutoCheckUpdatesEnabled
        isAutoCheckUpdatesEnabled = newValue
        preferences?.isAutoCheckUpdatesEnabled = newValue
    }

    /** Unlocks the secret Kirmada Ember theme. Returns true the first time it is unlocked. */
    fun unlockKirmadaTheme(): Boolean {
        if (isKirmadaThemeUnlocked) return false
        isKirmadaThemeUnlocked = true
        preferences?.isKirmadaThemeUnlocked = true
        return true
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

        if (!newValue && (selectedSource == MangaSources.MANHWA18 || selectedSource == MangaSources.HENTAI20)) {
            updateSelectedSource(MangaSources.ATSU)
        }
    }
}

@Composable
fun rememberAppState(
    context: Context = LocalContext.current
): AppState {
    val preferences = remember(context) { AppPreferences(context) }
    return remember(preferences) { AppState(preferences) }
}

