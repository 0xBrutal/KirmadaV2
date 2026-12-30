package com.xbrutal.kirmada.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xbrutal.core.Manga.Manga
import com.xbrutal.kirmada.data.db.AppDatabase
import com.xbrutal.kirmada.data.db.HistoryEntity
import com.xbrutal.kirmada.data.repository.MangaRepository
import com.xbrutal.kirmada.data.sync.HistorySyncManager
import com.xbrutal.kirmada.ui.components.HistoryCardStatus
import com.xbrutal.kirmada.ui.components.KirmadaEyes
import com.xbrutal.kirmada.ui.components.MangaCard
import com.xbrutal.kirmada.ui.components.MangaCardVariant
import com.xbrutal.kirmada.ui.components.ModeSwitcherHeader
import com.xbrutal.kirmada.ui.state.AppState

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    appState: AppState,
    onOpenSidebar: () -> Unit,
    onMangaSelect: (Manga) -> Unit,
    onContinueReading: ((Manga, String, String) -> Unit)? = null,
    viewModel: HomeViewModel = viewModel()
) {
    val context = LocalContext.current
    val repository = remember(context) { MangaRepository(AppDatabase.getInstance(context)) }
    val syncManager = remember(context) { HistorySyncManager.get(context) }

    LaunchedEffect(repository, syncManager) {
        viewModel.observeHistory(repository, syncManager)
    }

    val allHistoryRecords by viewModel.historyRecords.collectAsState()
    val syncingIds by syncManager.syncingIds.collectAsState()
    val syncProgress by syncManager.syncProgress.collectAsState()
    var recordToDelete by remember { mutableStateOf<HistoryMangaRecord?>(null) }

    val filteredRecords = remember(allHistoryRecords, appState.isNsfwEnabled) {
        if (appState.isNsfwEnabled) {
            allHistoryRecords
        } else {
            allHistoryRecords.filter { !it.manga.isNSFW }
        }
    }

    val totalSyncableCount = filteredRecords.count { !it.manga.isOFFLINE }
    val syncedRecordsCount = filteredRecords.count { !it.manga.isOFFLINE && it.syncStatus == HistoryEntity.SYNC_SYNCED && it.historyId !in syncingIds }
    val isSyncing = syncProgress.isSyncing || syncingIds.isNotEmpty()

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
                    currentChapter = mostRecentRecord.currentChapter,
                    lastReadTime = mostRecentRecord.lastReadTime,
                    historyStatus = historyCardStatus(
                        mostRecentRecord,
                        mostRecentRecord.historyId in syncingIds
                    ),
                    chaptersLeft = mostRecentRecord.chaptersLeft,
                    latestChapterTitle = mostRecentRecord.latestChapterTitle,
                    onClick = { onMangaSelect(mostRecentRecord.manga) },
                    onContinueClick = {
                        if (onContinueReading != null) {
                            onContinueReading(
                                mostRecentRecord.manga,
                                mostRecentRecord.currentChapter,
                                mostRecentRecord.lastReadChapterUrl
                            )
                        } else {
                            onMangaSelect(mostRecentRecord.manga)
                        }
                    },
                    onLongClick = { recordToDelete = mostRecentRecord }
                )
            }
        }

        // Section Header: Reading History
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

        // History Sync Progress Bar Card
        if (totalSyncableCount > 0) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                HistorySyncCard(
                    isSyncing = isSyncing,
                    syncedCount = if (isSyncing && syncProgress.totalCount > 0) syncProgress.syncedCount else syncedRecordsCount,
                    totalCount = if (isSyncing && syncProgress.totalCount > 0) syncProgress.totalCount else totalSyncableCount,
                    progressFraction = if (isSyncing && syncProgress.totalCount > 0) {
                        syncProgress.progressFraction
                    } else if (totalSyncableCount > 0) {
                        (syncedRecordsCount.toFloat() / totalSyncableCount).coerceIn(0f, 1f)
                    } else 1f,
                    onForceSync = { viewModel.forceSync(repository, syncManager) }
                )
            }
        }

        // Empty History State
        if (filteredRecords.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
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
                        // Easter egg: eyes in the dark instead of a plain icon
                        KirmadaEyes(modifier = Modifier.fillMaxWidth(0.5f).height(60.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No reading history yet.\nStart reading any manga to track your progress!",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Even Kirmada has nothing on you yet.",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        // Date Grouped Grid Cards
        groupedByDate.forEach { [dateCategory, records] ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = dateCategory,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp)
                )
            }

            itemsIndexed(records, key = { index, record ->
                val baseKey = record.manga.id.takeIf { !it.isNullOrBlank() }
                    ?: record.manga.url.takeIf { !it.isNullOrBlank() }
                    ?: record.manga.title
                "${baseKey}_$index"
            }) { _, record ->
                MangaCard(
                    manga = record.manga,
                    variant = MangaCardVariant.GRID,
                    currentChapter = record.currentChapter,
                    historyStatus = historyCardStatus(record, record.historyId in syncingIds),
                    chaptersLeft = record.chaptersLeft,
                    latestChapterTitle = record.latestChapterTitle,
                    onClick = { onMangaSelect(record.manga) },
                    onLongClick = { recordToDelete = record },
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }

    // Individual Item Delete Dialog
    if (recordToDelete != null) {
        AlertDialog(
            onDismissRequest = { recordToDelete = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text("Remove from History?", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Are you sure you want to remove '${recordToDelete?.manga?.title}' from your reading history?",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val mangaId = recordToDelete?.historyId
                        if (mangaId != null) {
                            viewModel.deleteHistoryRecord(repository, mangaId)
                        }
                        recordToDelete = null
                    }
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { recordToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun historyCardStatus(
    record: HistoryMangaRecord,
    isSyncing: Boolean
): HistoryCardStatus {
    if (record.manga.isOFFLINE) return HistoryCardStatus.OFFLINE
    if (isSyncing) return HistoryCardStatus.SYNCING
    return when {
        record.syncStatus == HistoryEntity.SYNC_ERROR -> HistoryCardStatus.ERROR
        record.syncStatus != HistoryEntity.SYNC_SYNCED -> HistoryCardStatus.NOT_SYNCED
        record.chaptersLeft == null -> HistoryCardStatus.SYNCED
        record.chaptersLeft > 0 -> HistoryCardStatus.NEW_CHAPTERS
        else -> HistoryCardStatus.UP_TO_DATE
    }
}

@Composable
private fun HistorySyncCard(
    isSyncing: Boolean,
    syncedCount: Int,
    totalCount: Int,
    progressFraction: Float,
    onForceSync: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = "Sync",
                            tint = if (syncedCount == totalCount && totalCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = if (isSyncing) "Syncing History..." else if (syncedCount == totalCount && totalCount > 0) "History Synced" else "Sync Progress",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "$syncedCount / $totalCount synced",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = onForceSync,
                        enabled = !isSyncing,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Sync Now",
                            tint = if (!isSyncing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (isSyncing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
        }
    }
}
