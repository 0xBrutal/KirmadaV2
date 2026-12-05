package com.xbrutal.kirmada.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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

data class HistoryMangaRecord(
    val manga: Manga,
    val currentChapter: String,
    val progress: Float, // 0.0 to 1.0
    val lastReadTime: String,
    val dateCategory: String
)

@Composable
fun HomeScreen(
    appState: AppState,
    onOpenSidebar: () -> Unit,
    onMangaSelect: (Manga) -> Unit,
    modifier: Modifier = Modifier
) {
    val allHistoryRecords = remember {
        listOf(
            HistoryMangaRecord(
                manga = Manga("Solo Leveling", "", "", Sources.ATSU).apply {
                    rating = "4.9"
                    isNSFW = false
                },
                currentChapter = "Ch. 179",
                progress = 0.85f,
                lastReadTime = "10 mins ago",
                dateCategory = "Today"
            ),
            HistoryMangaRecord(
                manga = Manga("Jujutsu Kaisen", "", "", Sources.ATSU).apply {
                    rating = "4.8"
                    isNSFW = false
                },
                currentChapter = "Ch. 250",
                progress = 0.60f,
                lastReadTime = "2 hours ago",
                dateCategory = "Today"
            ),
            HistoryMangaRecord(
                manga = Manga("Chainsaw Man", "", "", Sources.ATSU).apply {
                    rating = "4.7"
                    isNSFW = true
                },
                currentChapter = "Ch. 145",
                progress = 0.90f,
                lastReadTime = "Yesterday",
                dateCategory = "Yesterday"
            ),
            HistoryMangaRecord(
                manga = Manga("Tower of God", "", "", Sources.ATSU).apply {
                    rating = "4.8"
                    isNSFW = false
                },
                currentChapter = "Ch. 580",
                progress = 0.45f,
                lastReadTime = "Yesterday",
                dateCategory = "Yesterday"
            ),
            HistoryMangaRecord(
                manga = Manga("Demon Slayer", "", "", Sources.ATSU).apply {
                    rating = "4.7"
                    isNSFW = false
                },
                currentChapter = "Ch. 205",
                progress = 1.0f,
                lastReadTime = "3 days ago",
                dateCategory = "This Week"
            )
        )
    }

    val filteredRecords = remember(appState.isNsfwEnabled) {
        if (appState.isNsfwEnabled) {
            allHistoryRecords
        } else {
            allHistoryRecords.filter { !it.manga.isNSFW }
        }
    }

    val mostRecentRecord = filteredRecords.firstOrNull()
    val otherRecords = filteredRecords.drop(1)
    val groupedByDate = otherRecords.groupBy { it.dateCategory }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        contentPadding = PaddingValues(bottom = 80.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Mode Switcher Header as Top Scrollable Item
        item(span = { GridItemSpan(maxLineSpan) }) {
            ModeSwitcherHeader(appState = appState, onOpenSidebar = onOpenSidebar)
        }

        // Incognito Active Banner (Scrollable)
        if (appState.isIncognito) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.VisibilityOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Incognito Active • History recording paused",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        }

        // Hero Featured Item
        if (mostRecentRecord != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                MangaCard(
                    manga = mostRecentRecord.manga,
                    variant = MangaCardVariant.HERO,
                    progress = mostRecentRecord.progress,
                    currentChapter = mostRecentRecord.currentChapter,
                    lastReadTime = mostRecentRecord.lastReadTime,
                    onClick = { onMangaSelect(mostRecentRecord.manga) }
                )
            }
        }

        // Section Header: History
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Reading History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }

        // Date Grouped Grid Cards
        groupedByDate.forEach { (dateCategory, records) ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = dateCategory,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp)
                )
            }

            items(records, key = { it.manga.title }) { record ->
                MangaCard(
                    manga = record.manga,
                    variant = MangaCardVariant.GRID,
                    progress = record.progress,
                    currentChapter = record.currentChapter,
                    onClick = { onMangaSelect(record.manga) },
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}
