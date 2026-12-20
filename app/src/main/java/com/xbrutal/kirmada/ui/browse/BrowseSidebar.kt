package com.xbrutal.kirmada.ui.browse

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xbrutal.core.Manga.MangaSources
import com.xbrutal.kirmada.ui.state.AppState
import com.xbrutal.kirmada.utils.GenreProvider

data class ShortcutItem(
    val label: String,
    val icon: ImageVector,
    val filterKey: String
)

@Composable
fun BrowseSidebar(
    appState: AppState,
    onShortcutSelect: (String) -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shortcuts = listOf(
        ShortcutItem("Trending", Icons.AutoMirrored.Filled.TrendingUp, "Trending"),
        ShortcutItem("Hot Updates", Icons.Default.Whatshot, "Hot Updates"),
        ShortcutItem("Favourites", Icons.Default.Favorite, "Favourites")
    )

    val availableGenres = remember(appState.selectedSource) {
        GenreProvider.getGenresForSource(appState.selectedSource)
    }

    var isGenresExpanded by remember(appState.selectedSource) { mutableStateOf(false) }

    val visibleGenres = remember(availableGenres, isGenresExpanded) {
        if (isGenresExpanded || availableGenres.size <= 12) {
            availableGenres
        } else {
            availableGenres.take(12)
        }
    }

    var localSelectedGenres by remember(appState.selectedGenresSet, appState.selectedSource) {
        mutableStateOf(appState.selectedGenresSet)
    }

    LaunchedEffect(appState.selectedSource) {
        localSelectedGenres = appState.selectedGenresSet
    }

    ModalDrawerSheet(
        modifier = modifier.width(310.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "Browse Shortcuts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            HorizontalDivider(modifier = Modifier.padding(bottom = 16.dp))

            // Quick Shortcuts Section
            Text(
                text = "QUICK SHORTCUTS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            shortcuts.forEach { shortcut ->
                val selected = appState.activeFilter == shortcut.filterKey && appState.selectedGenresSet.isEmpty()
                NavigationDrawerItem(
                    icon = {
                        Icon(
                            imageVector = shortcut.icon,
                            contentDescription = shortcut.label,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    label = {
                        Text(
                            text = shortcut.label,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    selected = selected,
                    onClick = {
                        appState.updateSelectedGenresSet(emptySet())
                        appState.updateActiveFilter(shortcut.filterKey)
                        onShortcutSelect(shortcut.filterKey)
                        onCloseDrawer()
                    },
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

            // Sources Selection
            Text(
                text = "SOURCE SELECTOR",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            val availableSources = remember(appState.isNsfwEnabled) {
                if (appState.isNsfwEnabled) {
                    MangaSources.entries
                } else {
                    MangaSources.entries.filter { it != MangaSources.MANHWA18 && it != MangaSources.HENTAI20 }
                }
            }

            availableSources.forEach { source ->
                val selected = appState.selectedSource == source
                NavigationDrawerItem(
                    label = { Text(text = source.name, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                    selected = selected,
                    onClick = {
                        appState.updateSelectedSource(source)
                        onCloseDrawer()
                    },
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

            // Safety & Privacy Controls
            Text(
                text = "SAFETY & PRIVACY",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Incognito Mode Switch
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.VisibilityOff,
                            contentDescription = "Incognito",
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Incognito Mode",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                    Switch(
                        checked = appState.isIncognito,
                        onCheckedChange = { appState.toggleIncognito() }
                    )
                }
            }

            // NSFW Content Switch
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "NSFW Content",
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "18+ / NSFW Content",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                    Switch(
                        checked = appState.isNsfwEnabled,
                        onCheckedChange = { appState.toggleNsfw() }
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

            // Multi-Select Genre Tags Matrix
            Text(
                text = "${appState.selectedSource.name} GENRES (MULTI-SELECT)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            if (availableGenres.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    visibleGenres.forEach { genre ->
                        val selected = localSelectedGenres.contains(genre)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                localSelectedGenres = if (selected) {
                                    localSelectedGenres - genre
                                } else {
                                    localSelectedGenres + genre
                                }
                            },
                            label = { Text(text = genre.name, fontSize = 12.sp) }
                        )
                    }
                }

                if (availableGenres.size > 12) {
                    Text(
                        text = if (isGenresExpanded) "Show Less ▴" else "Show More ▾ (${availableGenres.size - 12} more)",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clickable { isGenresExpanded = !isGenresExpanded }
                            .padding(top = 8.dp, bottom = 4.dp)
                    )
                }
            } else {
                Text(
                    text = "No genre filters available for ${appState.selectedSource.name}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = {
                    appState.updateSelectedGenresSet(localSelectedGenres)
                    if (localSelectedGenres.isNotEmpty()) {
                        appState.updateActiveFilter("Genres")
                    }
                    onShortcutSelect(if (localSelectedGenres.isNotEmpty()) "Genres" else "Trending")
                    onCloseDrawer()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (localSelectedGenres.isEmpty()) "Search All Genres" else "Search ${localSelectedGenres.size} Selected Genres",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
