package com.xbrutal.kirmada.ui.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.xbrutal.core.Manga.Sources

enum class ContentMode(val label: String) {
    READING("Reading"),
    ANIME_MOVIES("Anime & Movies")
}

class AppState {
    var contentMode by mutableStateOf(ContentMode.READING)
    var isIncognito by mutableStateOf(false)
    var isNsfwEnabled by mutableStateOf(false)
    var selectedSource by mutableStateOf(Sources.ATSU)
    var activeFilter by mutableStateOf("Trending")
    var selectedGenre by mutableStateOf<String?>(null)

    fun toggleIncognito() {
        isIncognito = !isIncognito
    }

    fun toggleNsfw() {
        isNsfwEnabled = !isNsfwEnabled
    }
}

@Composable
fun rememberAppState(): AppState {
    return remember { AppState() }
}
