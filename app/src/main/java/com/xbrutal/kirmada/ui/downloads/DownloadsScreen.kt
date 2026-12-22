package com.xbrutal.kirmada.ui.downloads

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xbrutal.core.Download.DownloadState
import com.xbrutal.core.Manga.Manga
import com.xbrutal.kirmada.data.db.DownloadChapterEntity
import com.xbrutal.kirmada.data.download.QueueProgress
import com.xbrutal.kirmada.ui.components.MangaCard
import com.xbrutal.kirmada.ui.components.MangaCardVariant
import com.xbrutal.kirmada.ui.components.ModeSwitcherHeader
import com.xbrutal.kirmada.ui.state.AppState

@Composable
fun DownloadsScreen(
    appState: AppState,
    onOpenSidebar: () -> Unit,
    onMangaSelect: (Manga) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: DownloadsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val queue = uiState.queue
    val queueVisible = queue.chapters.any { it.state != DownloadState.COMPLETED.name }

    Column(modifier = modifier.fillMaxSize()) {
        ModeSwitcherHeader(appState = appState, onOpenSidebar = onOpenSidebar)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (queueVisible) {
                item {
                    QueueCard(
                        progress = queue,
                        onPauseAll = viewModel::pauseAll,
                        onResumeAll = viewModel::resumeAll,
                        onPauseJob = viewModel::pauseJob,
                        onResumeJob = viewModel::resumeJob,
                        onRetryJob = viewModel::retryJob,
                        onCancelJob = viewModel::cancelJob
                    )
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Downloaded Storage: ${formatBytes(uiState.totalBytes)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${uiState.titles.size} ${if (uiState.titles.size == 1) "Title" else "Titles"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                Text(
                    text = "DOWNLOADED TITLES",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (uiState.titles.isEmpty() && !queueVisible) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.DownloadForOffline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text("No downloads yet", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Download a chapter or a batch from a manga's details page. Completed chapters will be readable without a connection.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            itemsIndexed(
                uiState.titles,
                key = { _, item -> item.mangaKey }
            ) { _, item ->
                Column {
                    MangaCard(
                        manga = item.manga,
                        variant = MangaCardVariant.COMPACT,
                        downloadedChapterCount = item.completedChapters,
                        downloadedSizeMB = item.sizeBytes / (1024f * 1024f),
                        onClick = { onMangaSelect(item.manga) }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { viewModel.deleteManga(item.mangaKey) }) {
                            Text("Remove download", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueCard(
    progress: QueueProgress,
    onPauseAll: () -> Unit,
    onResumeAll: () -> Unit,
    onPauseJob: (String) -> Unit,
    onResumeJob: (String) -> Unit,
    onRetryJob: (String) -> Unit,
    onCancelJob: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DownloadForOffline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = queueTitle(progress),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                IconButton(onClick = { if (progress.hasRunnable) onPauseAll() else onResumeAll() }) {
                    Icon(
                        imageVector = if (progress.hasRunnable) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (progress.hasRunnable) "Pause all" else "Resume all",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Text(
                text = "${(progress.overall * 100).toInt()}% • " +
                    "${progress.completedCount}/${progress.totalChapters} chapters • " +
                    "${progress.donePages}/${progress.totalPages} pages",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress.overall },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
                strokeCap = StrokeCap.Round
            )

            val unfinished = progress.chapters
                .filter { it.state != DownloadState.COMPLETED.name }
                .sortedWith(compareBy<DownloadChapterEntity> { queueSortRank(it.state) }.thenBy { it.createdAt })

            unfinished.forEach { chapter ->
                Spacer(Modifier.height(12.dp))
                QueueRow(
                    chapter = chapter,
                    onPause = { onPauseJob(chapter.id) },
                    onResume = { if (chapter.state == DownloadState.PAUSED.name) onResumeJob(chapter.id) else onRetryJob(chapter.id) },
                    onCancel = { onCancelJob(chapter.id) }
                )
            }
        }
    }
}

@Composable
private fun QueueRow(
    chapter: DownloadChapterEntity,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit
) {
    val fraction = if (chapter.pagesTotal > 0) {
        (chapter.pagesDone.toFloat() / chapter.pagesTotal).coerceIn(0f, 1f)
    } else 0f
    val active = chapter.state == DownloadState.RESOLVING.name ||
        chapter.state == DownloadState.DOWNLOADING.name
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = chapter.mangaTitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${chapter.chapterTitle} • ${chapter.providerName} • ${statusLabel(chapter)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!chapter.error.isNullOrBlank()) {
                    Text(
                        text = chapter.error,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (chapter.state == DownloadState.QUEUED.name ||
                chapter.state == DownloadState.RESOLVING.name ||
                chapter.state == DownloadState.DOWNLOADING.name
            ) {
                IconButton(onClick = onPause, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.Pause,
                        contentDescription = "Pause chapter",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            } else {
                IconButton(onClick = onResume, modifier = Modifier.size(36.dp)) {
                    Icon(
                        if (chapter.state == DownloadState.PAUSED.name) Icons.Default.PlayArrow else Icons.Default.Refresh,
                        contentDescription = if (chapter.state == DownloadState.PAUSED.name) "Resume chapter" else "Retry chapter",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            IconButton(onClick = onCancel, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Remove chapter download",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
            strokeCap = StrokeCap.Round
        )
    }
}

private fun queueTitle(progress: QueueProgress): String = when {
    progress.hasRunnable -> "Downloading Queue"
    progress.pausedCount > 0 -> "Downloads Paused"
    progress.failedCount > 0 -> "Needs Attention"
    else -> "Download Queue"
}

private fun queueSortRank(state: String): Int = when (state) {
    DownloadState.DOWNLOADING.name, DownloadState.RESOLVING.name -> 0
    DownloadState.QUEUED.name -> 1
    DownloadState.PAUSED.name -> 2
    else -> 3
}

private fun statusLabel(chapter: DownloadChapterEntity): String = when (chapter.state) {
    DownloadState.QUEUED.name -> "queued"
    DownloadState.RESOLVING.name -> "preparing"
    DownloadState.DOWNLOADING.name -> if (chapter.pagesTotal > 0) {
        "${chapter.pagesDone}/${chapter.pagesTotal} pages"
    } else "preparing"
    DownloadState.PAUSED.name -> if (chapter.pagesTotal > 0) {
        "paused at ${chapter.pagesDone}/${chapter.pagesTotal}"
    } else "paused"
    DownloadState.NEEDS_VERIFICATION.name -> "verification required"
    DownloadState.FAILED.name -> "failed"
    DownloadState.COMPLETED.name -> "complete"
    else -> chapter.state.lowercase()
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) "%.2f GB".format(mb / 1024.0) else "%.1f MB".format(mb)
}
