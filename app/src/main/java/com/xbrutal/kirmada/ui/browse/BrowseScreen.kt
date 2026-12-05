package com.xbrutal.kirmada.ui.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Manga.Sources
import com.xbrutal.kirmada.ui.components.MangaCard
import com.xbrutal.kirmada.ui.components.MangaCardVariant
import com.xbrutal.kirmada.ui.components.ModeSwitcherHeader
import com.xbrutal.kirmada.ui.state.AppState

@Composable
fun BrowseScreen(
    appState: AppState,
    onOpenSidebar: () -> Unit,
    onMangaSelect: (Manga) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    val selectedSourceTab by remember(appState.selectedSource) { mutableStateOf(appState.selectedSource) }

    val sampleMangaList = remember {
        listOf(
            Manga("Solo Leveling", "", "", Sources.ATSU).apply { rating = "4.9"; setGenres(listOf("Action", "Fantasy", "Manhwa")); isNSFW =
                false },
            Manga("Jujutsu Kaisen", "", "", Sources.ATSU).apply { rating = "4.8"; setGenres(listOf("Action", "Supernatural")); isNSFW =
                false },
            Manga("Chainsaw Man", "", "", Sources.ATSU).apply { rating = "4.7"; setGenres(listOf("Action", "Horror")); isNSFW =
                true },
            Manga("Tower of God", "", "", Sources.ATSU).apply { rating = "4.8"; setGenres(listOf("Action", "Manhwa")); isNSFW =
                false },
            Manga("One Piece", "", "", Sources.ATSU).apply { rating = "4.9"; setGenres(listOf("Action", "Adventure", "Manga")); isNSFW =
                false },
            Manga("Berserk", "", "", Sources.ATSU).apply { rating = "4.9"; setGenres(listOf("Dark Fantasy", "Action")); isNSFW =
                true },
            Manga("Spy x Family", "", "", Sources.ATSU).apply { rating = "4.8"; setGenres(listOf("Comedy", "Slice of Life")); isNSFW =
                false },
            Manga("Demon Slayer", "", "", Sources.ATSU).apply { rating = "4.7"; setGenres(listOf("Action", "Manga")); isNSFW =
                false }
        )
    }

    val filteredList = remember(searchQuery, appState.isNsfwEnabled, appState.selectedGenre) {
        sampleMangaList.filter { item ->
            val matchesSearch = searchQuery.isEmpty() || item.title.contains(searchQuery, ignoreCase = true)
            val matchesNsfw = appState.isNsfwEnabled || !item.isNSFW
            val matchesGenre = appState.selectedGenre == null || (item.genres != null && item.genres.contains(appState.selectedGenre))
            matchesSearch && matchesNsfw && matchesGenre
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 140.dp),
        contentPadding = PaddingValues(bottom = 80.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Mode Switcher Header as Top Scrollable Item
        item(span = { GridItemSpan(maxLineSpan) }) {
            ModeSwitcherHeader(appState = appState, onOpenSidebar = onOpenSidebar)
        }

        // Top Search Bar
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search title, author, genre...", fontSize = 14.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search"
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Multi-Source Selection Tabs
        item(span = { GridItemSpan(maxLineSpan) }) {
            val sourcesList = Sources.entries.toTypedArray()
            PrimaryScrollableTabRow(
                selectedTabIndex = sourcesList.indexOf(selectedSourceTab).coerceAtLeast(0),
                edgePadding = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                sourcesList.forEach { source ->
                    Tab(
                        selected = appState.selectedSource == source,
                        onClick = { appState.updateSelectedSource(source) },
                        text = {
                            Text(
                                text = source.name,
                                fontWeight = if (appState.selectedSource == source) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }
        }

        // Results Grid Items
        items(filteredList, key = { it.title }) { item ->
            MangaCard(
                manga = item,
                variant = MangaCardVariant.GRID,
                onClick = { onMangaSelect(item) },
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}
