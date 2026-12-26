package com.xbrutal.kirmada.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.xbrutal.core.Manga.Manga

enum class MangaCardVariant {
    GRID,
    HERO,
    COMPACT
}

enum class HistoryCardStatus {
    NOT_SYNCED,
    SYNCING,
    UP_TO_DATE,
    NEW_CHAPTERS,
    ERROR,
    OFFLINE,
    SYNCED
}

private val HistoryBlue = Color(0xFF3278E6)
private val HistoryGreen = Color(0xFF2E9E5B)
private val HistoryRed = Color(0xFFE5484D)
private val HistoryGrey = Color(0xFF9AA0A6)

private fun historyStatusColor(status: HistoryCardStatus): Color = when (status) {
    HistoryCardStatus.NEW_CHAPTERS -> HistoryBlue
    HistoryCardStatus.UP_TO_DATE -> HistoryGreen
    HistoryCardStatus.ERROR -> HistoryRed
    HistoryCardStatus.NOT_SYNCED,
    HistoryCardStatus.SYNCING,
    HistoryCardStatus.OFFLINE,
    HistoryCardStatus.SYNCED -> HistoryGrey
}

private fun historyStatusLabel(status: HistoryCardStatus, chaptersLeft: Int?): String = when (status) {
    HistoryCardStatus.NEW_CHAPTERS -> {
        val count = chaptersLeft ?: 0
        if (count == 1) "1 chapter left" else "$count chapters left"
    }
    HistoryCardStatus.UP_TO_DATE -> "Up to date"
    HistoryCardStatus.SYNCING -> "Checking for new chapters…"
    HistoryCardStatus.ERROR -> "Sync failed"
    HistoryCardStatus.OFFLINE -> "Offline"
    HistoryCardStatus.NOT_SYNCED -> "Not synced yet"
    HistoryCardStatus.SYNCED -> "Synced"
}

private fun historyStatusIcon(status: HistoryCardStatus): ImageVector = when (status) {
    HistoryCardStatus.NEW_CHAPTERS -> Icons.Default.PlayArrow
    HistoryCardStatus.UP_TO_DATE -> Icons.Default.Check
    HistoryCardStatus.ERROR -> Icons.Default.Warning
    HistoryCardStatus.OFFLINE -> Icons.Default.DownloadForOffline
    HistoryCardStatus.NOT_SYNCED,
    HistoryCardStatus.SYNCING,
    HistoryCardStatus.SYNCED -> Icons.Default.Sync
}

@Composable
fun MangaCard(
    modifier: Modifier = Modifier,
    manga: Manga,
    variant: MangaCardVariant = MangaCardVariant.GRID,
    currentChapter: String = "",
    lastReadTime: String = "",
    downloadedChapterCount: Int = 0,
    downloadedSizeMB: Float = 0f,
    historyStatus: HistoryCardStatus? = null,
    chaptersLeft: Int? = null,
    latestChapterTitle: String = "",
    onClick: () -> Unit,
    onContinueClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    when (variant) {
        MangaCardVariant.HERO -> {
            HeroMangaCard(
                manga = manga,
                currentChapter = currentChapter,
                lastReadTime = lastReadTime,
                historyStatus = historyStatus,
                chaptersLeft = chaptersLeft,
                latestChapterTitle = latestChapterTitle,
                onClick = onClick,
                onContinueClick = onContinueClick,
                onLongClick = onLongClick,
                modifier = modifier
            )
        }
        MangaCardVariant.GRID -> {
            GridMangaCard(
                manga = manga,
                currentChapter = currentChapter,
                historyStatus = historyStatus,
                chaptersLeft = chaptersLeft,
                onClick = onClick,
                onLongClick = onLongClick,
                modifier = modifier
            )
        }
        MangaCardVariant.COMPACT -> {
            CompactMangaCard(
                manga = manga,
                downloadedChapterCount = downloadedChapterCount,
                downloadedSizeMB = downloadedSizeMB,
                onClick = onClick,
                onLongClick = onLongClick,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun HeroMangaCard(
    modifier: Modifier = Modifier,
    manga: Manga,
    currentChapter: String,
    lastReadTime: String,
    historyStatus: HistoryCardStatus?,
    chaptersLeft: Int?,
    latestChapterTitle: String,
    onClick: () -> Unit,
    onContinueClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val cardModifier = if (onLongClick != null) {
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    } else {
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    }
    val shape = RoundedCornerShape(20.dp)
    val statusColor = historyStatus?.let { historyStatusColor(it) }
    val borderedModifier = if (statusColor != null) {
        cardModifier.border(2.dp, statusColor, shape)
    } else {
        cardModifier
    }

    Card(
        modifier = borderedModifier,
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp, 124.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (!manga.coverUrl.isNullOrEmpty()) {
                        AsyncImage(
                            model = manga.coverUrl,
                            contentDescription = manga.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = manga.title.take(2).uppercase(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(124.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "RECENTLY READ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            SuggestionChip(
                                onClick = {},
                                label = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (manga.isOFFLINE) Icons.Default.DownloadForOffline else Icons.Default.Public,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (manga.isOFFLINE) "Offline" else (manga.src?.name ?: "ATSU"),
                                            fontSize = 10.sp
                                        )
                                    }
                                },
                                modifier = Modifier.height(24.dp)
                            )
                        }

                        Text(
                            text = manga.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (currentChapter.isNotEmpty()) {
                            Text(
                                text = if (lastReadTime.isNotEmpty()) "$currentChapter • $lastReadTime" else currentChapter,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (historyStatus != null) {
                        val color = historyStatusColor(historyStatus)
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (historyStatus == HistoryCardStatus.SYNCING) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(15.dp),
                                        color = color,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = historyStatusIcon(historyStatus),
                                        contentDescription = historyStatusLabel(historyStatus, chaptersLeft),
                                        tint = color,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = historyStatusLabel(historyStatus, chaptersLeft),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = color,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (historyStatus == HistoryCardStatus.NEW_CHAPTERS && latestChapterTitle.isNotBlank()) {
                                Text(
                                    text = "Latest: $latestChapterTitle",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 22.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = { onContinueClick?.invoke() ?: onClick() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (currentChapter.isNotEmpty()) "Continue $currentChapter" else "Read Now",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun GridMangaCard(
    modifier: Modifier = Modifier,
    manga: Manga,
    currentChapter: String,
    historyStatus: HistoryCardStatus?,
    chaptersLeft: Int?,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val cardModifier = if (onLongClick != null) {
        modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    } else {
        modifier
            .fillMaxWidth()
            .clickable { onClick() }
    }
    val shape = RoundedCornerShape(16.dp)
    val statusColor = historyStatus?.let { historyStatusColor(it) }
    val borderedModifier = if (statusColor != null) {
        cardModifier.border(2.dp, statusColor, shape)
    } else {
        cardModifier
    }

    Card(
        modifier = borderedModifier,
        shape = shape,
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
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                if (!manga.coverUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = manga.coverUrl,
                        contentDescription = manga.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = manga.title.take(2).uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }

                // Sync status badge for history cards
                if (historyStatus != null) {
                    val color = historyStatusColor(historyStatus)
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = color,
                        contentColor = Color.White,
                        shadowElevation = 2.dp
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (historyStatus == HistoryCardStatus.SYNCING) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(13.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = historyStatusIcon(historyStatus),
                                    contentDescription = historyStatusLabel(historyStatus, chaptersLeft),
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                } else if (manga.rating > 0f) {
                    // Rating Badge
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                    ) {
                        Text(
                            text = "★ %.1f".format(manga.rating),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }

                // NSFW Tag
                if (manga.isNSFW) {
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

                // Offline / Online Tag Badge
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = if (manga.isOFFLINE) {
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.95f)
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                    },
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (manga.isOFFLINE) Icons.Default.DownloadForOffline else Icons.Default.Public,
                            contentDescription = if (manga.isOFFLINE) "Offline" else "Online",
                            tint = if (manga.isOFFLINE) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (manga.isOFFLINE) "Offline" else "Online",
                            color = if (manga.isOFFLINE) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.primary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = manga.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (historyStatus != null) {
                val color = historyStatusColor(historyStatus)
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (historyStatus == HistoryCardStatus.SYNCING) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(11.dp),
                            color = color,
                            strokeWidth = 1.5.dp
                        )
                    } else {
                        Icon(
                            imageVector = historyStatusIcon(historyStatus),
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = historyStatusLabel(historyStatus, chaptersLeft),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = currentChapter.ifEmpty { manga.src?.name ?: "ATSU" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = manga.src?.name ?: "ATSU",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactMangaCard(
    modifier: Modifier = Modifier,
    manga: Manga,
    downloadedChapterCount: Int,
    downloadedSizeMB: Float,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val cardModifier = if (onLongClick != null) {
        modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    } else {
        modifier
            .fillMaxWidth()
            .clickable { onClick() }
    }

    Card(
        modifier = cardModifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp, 65.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                if (!manga.coverUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = manga.coverUrl,
                        contentDescription = manga.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = manga.title.take(2).uppercase(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = manga.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$downloadedChapterCount chapters • $downloadedSizeMB MB",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.Default.DownloadDone,
                contentDescription = "Downloaded",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
