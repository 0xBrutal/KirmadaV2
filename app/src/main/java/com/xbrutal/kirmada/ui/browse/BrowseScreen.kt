package com.xbrutal.kirmada.ui.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Manga.MangaSources
import com.xbrutal.kirmada.data.db.AppDatabase
import com.xbrutal.kirmada.data.repository.MangaRepository
import com.xbrutal.kirmada.ui.components.CloudflareResolverDialog
import com.xbrutal.kirmada.ui.components.KirmadaEyes
import com.xbrutal.kirmada.ui.components.MangaCard
import com.xbrutal.kirmada.ui.components.MangaCardVariant
import com.xbrutal.kirmada.ui.components.ModeSwitcherHeader
import com.xbrutal.kirmada.ui.state.AppState

@Composable
fun BrowseScreen(
    appState: AppState,
    onOpenSidebar: () -> Unit,
    onMangaSelect: (Manga) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BrowseViewModel = viewModel()
) {
    val context = LocalContext.current
    val repository = remember(context) { MangaRepository(AppDatabase.getInstance(context)) }

    val uiState by viewModel.uiState.collectAsState()
    val selectedSourceTab by remember(appState.selectedSource) { mutableStateOf(appState.selectedSource) }

    // Fetch data via ViewModel when parameters change
    LaunchedEffect(appState.activeFilter, appState.isNsfwEnabled, appState.selectedSource, appState.selectedGenresSet) {
        viewModel.fetchScrapperData(
            activeFilter = appState.activeFilter,
            isNsfwEnabled = appState.isNsfwEnabled,
            source = appState.selectedSource,
            selectedGenres = appState.selectedGenresSet,
            repository = repository
        )
    }

    val filteredList = remember(uiState.mangas, appState.isNsfwEnabled) {
        uiState.mangas.filter { item ->
            appState.isNsfwEnabled || !item.isNSFW
        }.distinctBy { item ->
            item.id.takeIf { !it.isNullOrBlank() }
                ?: item.url.takeIf { !it.isNullOrBlank() }
                ?: item.title
        }
    }

    uiState.cfChallengeUrl?.let { targetUrl ->
        CloudflareResolverDialog(
            targetUrl = targetUrl,
            onDismiss = { viewModel.clearCfChallenge() },
            onSolved = {
                viewModel.clearCfChallenge()
                viewModel.retry(repository)
            }
        )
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
                    value = uiState.searchQuery,
                    onValueChange = {
                        viewModel.updateSearchQuery(
                            query = it,
                            activeFilter = appState.activeFilter,
                            isNsfwEnabled = appState.isNsfwEnabled,
                            source = appState.selectedSource,
                            selectedGenres = appState.selectedGenresSet,
                            repository = repository
                        )
                    },
                    placeholder = { Text("Search title, author, genre...", fontSize = 14.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search"
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = {
                                viewModel.updateSearchQuery(
                                    query = "",
                                    activeFilter = appState.activeFilter,
                                    isNsfwEnabled = appState.isNsfwEnabled,
                                    source = appState.selectedSource,
                                    selectedGenres = appState.selectedGenresSet,
                                    repository = repository
                                )
                            }) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            viewModel.fetchScrapperData(
                                activeFilter = appState.activeFilter,
                                isNsfwEnabled = appState.isNsfwEnabled,
                                source = appState.selectedSource,
                                query = uiState.searchQuery,
                                selectedGenres = appState.selectedGenresSet,
                                forceRefresh = true,
                                repository = repository
                            )
                        }
                    ),
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Multi-Source Selection Tabs (Only show if not viewing local Favourites)
        if (!appState.activeFilter.equals("Favourites", ignoreCase = true) && !appState.activeFilter.equals("Favorites", ignoreCase = true)) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                val mangaSourcesLists = remember(appState.isNsfwEnabled) {
                    if (appState.isNsfwEnabled) {
                        MangaSources.entries.toTypedArray()
                    } else {
                        MangaSources.entries.filter { it != MangaSources.MANHWA18 && it != MangaSources.HENTAI20 }.toTypedArray()
                    }
                }
                PrimaryScrollableTabRow(
                    selectedTabIndex = mangaSourcesLists.indexOf(selectedSourceTab).coerceAtLeast(0),
                    edgePadding = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    mangaSourcesLists.forEach { source ->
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
        }

        // Active Mode Header Banner
        item(span = { GridItemSpan(maxLineSpan) }) {
            val bannerTitle = when {
                uiState.searchQuery.isNotBlank() -> "Search: \"${uiState.searchQuery}\""
                appState.selectedGenresSet.isNotEmpty() -> "Genres: ${appState.selectedGenresSet.joinToString(", ") { it.name }}"
                else -> appState.activeFilter
            }

            val bannerIcon = when {
                uiState.searchQuery.isNotBlank() -> Icons.Default.Search
                appState.selectedGenresSet.isNotEmpty() -> Icons.Default.FilterList
                appState.activeFilter == "Hot Updates" -> Icons.Default.Whatshot
                appState.activeFilter.equals("Favourites", ignoreCase = true) -> Icons.Default.Favorite
                else -> Icons.AutoMirrored.Filled.TrendingUp
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = bannerIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = bannerTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }

        // Loading Indicator
        if (uiState.isLoading) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        } else if (uiState.errorMessage != null) {
            // Error Card with Retry / Empty Favorites Banner
            item(span = { GridItemSpan(maxLineSpan) }) {
                val isFavFilter = appState.activeFilter.equals("Favourites", ignoreCase = true) || appState.activeFilter.equals("Favorites", ignoreCase = true)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 24.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isFavFilter) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (isFavFilter) {
                            // Easter egg: Kirmada peeks out of an empty favourites shelf
                            KirmadaEyes(modifier = Modifier.width(132.dp).height(56.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Default.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(40.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = if (isFavFilter) "No saved favorites yet.\nHeart a manga on its details page to save it here!" else (uiState.errorMessage ?: "Failed to connect to source"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isFavFilter) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center
                        )

                        if (isFavFilter) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Even Kirmada found nothing here… for now.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (!isFavFilter) {
                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = { viewModel.retry(repository) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Retry",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "Retry Request", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else if (filteredList.isEmpty()) {
            // Easter egg: eyes in the dark when a search / filter returns nothing
            item(span = { GridItemSpan(maxLineSpan) }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 24.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        KirmadaEyes(modifier = Modifier.width(148.dp).height(62.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (uiState.searchQuery.isNotBlank()) {
                                "Even Kirmada found nothing for \"${uiState.searchQuery.trim()}\"."
                            } else {
                                "The shadows are empty… for now."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Try another source, clear the filters, or search a different title.",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            // Results Grid Items
            itemsIndexed(filteredList, key = { index, item ->
                val baseKey = item.id.takeIf { !it.isNullOrBlank() }
                    ?: item.url.takeIf { !it.isNullOrBlank() }
                    ?: item.title
                "${baseKey}_$index"
            }) { _, item ->
                MangaCard(
                    manga = item,
                    variant = MangaCardVariant.GRID,
                    onClick = { onMangaSelect(item) },
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}
