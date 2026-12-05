package com.xbrutal.kirmada.ui.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xbrutal.core.Manga.Sources
import com.xbrutal.kirmada.ui.components.ModeSwitcherHeader
import com.xbrutal.kirmada.ui.state.AppState

data class BrowseMangaItem(
    val id: String,
    val title: String,
    val coverUrl: String,
    val source: String,
    val rating: String,
    val isNSFW: Boolean = false,
    val genres: List<String> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(
    appState: AppState,
    onOpenSidebar: () -> Unit,
    onMangaSelect: (BrowseMangaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    val selectedSourceTab by remember(appState.selectedSource) { mutableStateOf(appState.selectedSource) }

    val sampleMangaList = remember {
        listOf(
            BrowseMangaItem("1", "Solo Leveling", "", "ATSU", "4.9", isNSFW = false, genres = listOf("Action", "Fantasy", "Manhwa")),
            BrowseMangaItem("2", "Jujutsu Kaisen", "", "ATSU", "4.8", isNSFW = false, genres = listOf("Action", "Supernatural")),
            BrowseMangaItem("3", "Chainsaw Man", "", "ATSU", "4.7", isNSFW = true, genres = listOf("Action", "Horror")),
            BrowseMangaItem("4", "Tower of God", "", "ATSU", "4.8", isNSFW = false, genres = listOf("Action", "Manhwa")),
            BrowseMangaItem("5", "One Piece", "", "ATSU", "4.9", isNSFW = false, genres = listOf("Action", "Adventure", "Manga")),
            BrowseMangaItem("6", "Berserk", "", "ATSU", "4.9", isNSFW = true, genres = listOf("Dark Fantasy", "Action")),
            BrowseMangaItem("7", "Spy x Family", "", "ATSU", "4.8", isNSFW = false, genres = listOf("Comedy", "Slice of Life")),
            BrowseMangaItem("8", "Demon Slayer", "", "ATSU", "4.7", isNSFW = false, genres = listOf("Action", "Manga"))
        )
    }

    // Filter list based on search, selected genre, and NSFW settings
    val filteredList = remember(searchQuery, appState.isNsfwEnabled, appState.selectedGenre, appState.activeFilter) {
        sampleMangaList.filter { item ->
            val matchesSearch = searchQuery.isEmpty() || item.title.contains(searchQuery, ignoreCase = true)
            val matchesNsfw = appState.isNsfwEnabled || !item.isNSFW
            val matchesGenre = appState.selectedGenre == null || item.genres.contains(appState.selectedGenre)
            matchesSearch && matchesNsfw && matchesGenre
        }
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Mode Switcher Header with Sidebar Button
        ModeSwitcherHeader(appState = appState, onOpenSidebar = onOpenSidebar)

        // Top Search Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            )
        }

        // Multi-Source Selection Tabs
        val sourcesList = Sources.entries.toTypedArray()
        PrimaryScrollableTabRow(
            selectedTabIndex = sourcesList.indexOf(selectedSourceTab).coerceAtLeast(0),
            edgePadding = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            sourcesList.forEach { source ->
                Tab(
                    selected = appState.selectedSource == source,
                    onClick = { appState.selectedSource = source },
                    text = {
                        Text(
                            text = "Source: ${source.name}",
                            fontWeight = if (appState.selectedSource == source) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }
        }

        // Results Grid
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 140.dp),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 80.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filteredList, key = { it.id }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onMangaSelect(item) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.7f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item.title.take(2).uppercase(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )

                            // Rating Badge
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp),
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                            ) {
                                Text(
                                    text = "★ ${item.rating}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }

                            // NSFW Tag
                            if (item.isNSFW) {
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp),
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0xFFE53935)
                                ) {
                                    Text(
                                        text = "18+",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = item.source,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}
