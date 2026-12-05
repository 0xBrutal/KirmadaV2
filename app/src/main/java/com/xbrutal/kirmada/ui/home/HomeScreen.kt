package com.xbrutal.kirmada.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.xbrutal.kirmada.ui.components.FeaturedHistoryCard
import com.xbrutal.kirmada.ui.components.HistoryItem
import com.xbrutal.kirmada.ui.components.KotatsuMangaCard
import com.xbrutal.kirmada.ui.components.ModeSwitcherHeader
import com.xbrutal.kirmada.ui.state.AppState

@Composable
fun HomeScreen(
    appState: AppState,
    onOpenSidebar: () -> Unit,
    onItemClick: (HistoryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    // Sample History Data (Filtered by NSFW settings)
    val allHistoryItems = remember {
        listOf(
            HistoryItem(
                id = "1",
                title = "Solo Leveling",
                coverUrl = "",
                source = "ATSU",
                currentChapter = "Ch. 179",
                progress = 0.85f,
                lastReadTime = "10 mins ago",
                isNSFW = false,
                dateCategory = "Today"
            ),
            HistoryItem(
                id = "2",
                title = "Jujutsu Kaisen",
                coverUrl = "",
                source = "ATSU",
                currentChapter = "Ch. 250",
                progress = 0.60f,
                lastReadTime = "2 hours ago",
                isNSFW = false,
                dateCategory = "Today"
            ),
            HistoryItem(
                id = "3",
                title = "Chainsaw Man",
                coverUrl = "",
                source = "ATSU",
                currentChapter = "Ch. 145",
                progress = 0.90f,
                lastReadTime = "Yesterday",
                isNSFW = true,
                dateCategory = "Yesterday"
            ),
            HistoryItem(
                id = "4",
                title = "Tower of God",
                coverUrl = "",
                source = "ATSU",
                currentChapter = "Ch. 580",
                progress = 0.45f,
                lastReadTime = "Yesterday",
                isNSFW = false,
                dateCategory = "Yesterday"
            ),
            HistoryItem(
                id = "5",
                title = "Demon Slayer",
                coverUrl = "",
                source = "ATSU",
                currentChapter = "Ch. 205",
                progress = 1.0f,
                lastReadTime = "3 days ago",
                isNSFW = false,
                dateCategory = "This Week"
            )
        )
    }

    // Apply NSFW Filter globally to Home items
    val filteredItems = remember(appState.isNsfwEnabled) {
        if (appState.isNsfwEnabled) {
            allHistoryItems
        } else {
            allHistoryItems.filter { !it.isNSFW }
        }
    }

    val mostRecentItem = filteredItems.firstOrNull()
    val otherItems = filteredItems.drop(1)
    val groupedByDate = otherItems.groupBy { it.dateCategory }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Mode Switcher Bar at Top with Sidebar Button
        ModeSwitcherHeader(appState = appState, onOpenSidebar = onOpenSidebar)

        // Incognito Active Banner
        if (appState.isIncognito) {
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

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 150.dp),
            contentPadding = PaddingValues(bottom = 80.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp)
        ) {
            // Hero Full-Width Featured Item
            if (mostRecentItem != null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    FeaturedHistoryCard(
                        item = mostRecentItem,
                        onContinueClick = { onItemClick(it) }
                    )
                }
            }

            // Section Header: History
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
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
            groupedByDate.forEach { (dateCategory, items) ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = dateCategory,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }

                items(items, key = { it.id }) { item ->
                    KotatsuMangaCard(
                        title = item.title,
                        coverUrl = item.coverUrl,
                        currentChapter = item.currentChapter,
                        progress = item.progress,
                        source = item.source,
                        isNSFW = item.isNSFW,
                        onClick = { onItemClick(item) }
                    )
                }
            }
        }
    }
}
