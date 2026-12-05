package com.xbrutal.kirmada.ui.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xbrutal.core.Manga.Sources
import com.xbrutal.kirmada.ui.state.AppState

data class ShortcutItem(
    val label: String,
    val icon: ImageVector,
    val filterKey: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrowseSidebar(
    appState: AppState,
    onShortcutSelect: (String) -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shortcuts = listOf(
        ShortcutItem("Top 10", Icons.Default.FormatListNumbered, "Top 10"),
        ShortcutItem("Trending Now", Icons.AutoMirrored.Filled.TrendingUp, "Trending"),
        ShortcutItem("Most Viewed", Icons.Default.Star, "Most Viewed"),
        ShortcutItem("Favorites", Icons.Default.Favorite, "Favorites")
    )

    val genres = listOf(
        "Action", "Fantasy", "Romance", "Manhwa", "Manga", "Sci-Fi",
        "Slice of Life", "Isekai", "Comedy", "Drama", "Supernatural"
    )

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
                val selected = appState.activeFilter == shortcut.filterKey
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
                        appState.activeFilter = shortcut.filterKey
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

            Sources.entries.forEach { source ->
                val selected = appState.selectedSource == source
                NavigationDrawerItem(
                    label = { Text(text = source.name, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                    selected = selected,
                    onClick = {
                        appState.selectedSource = source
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

            // Genre Tags Matrix
            Text(
                text = "GENRES & TAGS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                genres.forEach { genre ->
                    val selected = appState.selectedGenre == genre
                    FilterChip(
                        selected = selected,
                        onClick = {
                            appState.selectedGenre = if (selected) null else genre
                            onCloseDrawer()
                        },
                        label = { Text(text = genre, fontSize = 12.sp) }
                    )
                }
            }
        }
    }
}
