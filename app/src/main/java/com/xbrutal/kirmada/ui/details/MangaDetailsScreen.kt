package com.xbrutal.kirmada.ui.details

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Manga.MangaStatus
import com.xbrutal.core.Manga.MangaType
import kotlinx.coroutines.launch

data class ChapterDetails(
    val title: String,
    val url: String,
    val translator: String,
    val number: Double? = parseChapterNumber(title)
)

fun parseChapterNumber(title: String): Double? {
    val regex = Regex("""(?i)(?:chapter|ch|c)\.?:?\s*(\d+(?:\.\d+)?)""")
    val match = regex.find(title)
    if (match != null) {
        return match.groupValues[1].toDoubleOrNull()
    }
    val loneNumRegex = Regex("""\b(\d+(?:\.\d+)?)\b""")
    return loneNumRegex.find(title)?.groupValues?.get(1)?.toDoubleOrNull()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MangaDetailsScreen(
    manga: Manga,
    onBackClick: () -> Unit,
    onChapterClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.activity.compose.BackHandler {
        onBackClick()
    }

    var isFavorite by remember { mutableStateOf(false) }
    var isDescriptionExpanded by remember { mutableStateOf(false) }
    var chapterSearchQuery by remember { mutableStateOf("") }
    var isSortAscending by remember { mutableStateOf(false) }
    var showBatchDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // Sample chapters list with translators & messy title formats
    val chaptersList = remember(manga) {
        val chMap = manga.chapters
        if (chMap != null && chMap.isNotEmpty()) {
            chMap.entries.map { (title, url) ->
                ChapterDetails(title = title, url = url, translator = "Asura Scans")
            }
        } else {
            val list = mutableListOf<ChapterDetails>()
            val translators = listOf("Asura Scans", "Reaper Scans", "Flame Scans")

            // Add varied messy chapter title formats & multiple translators for testing
            for (chNum in 179 downTo 1) {
                val primaryTranslator = translators[chNum % translators.size]
                val formattedTitle = when {
                    chNum % 7 == 0 -> "chapter: $chNum - Rising Power"
                    chNum % 5 == 0 -> "ch $chNum - The Gate"
                    chNum % 3 == 0 -> "c $chNum : CH $chNum"
                    else -> "Chapter $chNum"
                }
                list.add(ChapterDetails(title = formattedTitle, url = "https://ch/$chNum", translator = primaryTranslator))

                // Add announcement decimal chapter
                if (chNum == 177 || chNum == 14) {
                    list.add(ChapterDetails(title = "c $chNum.5 : Announcement", url = "https://ch/$chNum.5", translator = "Asura Scans"))
                }

                // Duplicate translator variant
                if (chNum % 10 == 0) {
                    list.add(ChapterDetails(title = "Ch. $chNum", url = "https://alt/$chNum", translator = "Reaper Scans"))
                }
            }
            list
        }
    }

    val filteredChapters = remember(chapterSearchQuery, isSortAscending, chaptersList) {
        val filtered = chaptersList.filter { ch ->
            chapterSearchQuery.isEmpty() || ch.title.contains(chapterSearchQuery, ignoreCase = true) || ch.translator.contains(chapterSearchQuery, ignoreCase = true)
        }
        if (isSortAscending) filtered.reversed() else filtered
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = manga.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Header Section: Cover image (left) + Title, History, Favorite, Play Button (right)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(115.dp, 160.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = manga.title.take(2).uppercase(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 32.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(160.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = manga.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Last read: Ch. 179 • 10 mins ago",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Favorite Toggle Button
                        Surface(
                            shape = CircleShape,
                            color = if (isFavorite) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { isFavorite = !isFavorite }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isFavorite) "Favorited" else "Favorite",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                        }

                        // Start / Continue Reading Button
                        Button(
                            onClick = { onChapterClick("Ch. 179") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Continue Ch. 179",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Details Info Card (Below Cover)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "DETAILS & SYNOPSIS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            DetailItem(label = "Author", value = manga.author ?: "Chugong")
                            DetailItem(label = "Status", value = (manga.status ?: MangaStatus.ONGOING).name)
                            DetailItem(label = "Type", value = (manga.type ?: MangaType.MANHWA).name)
                            DetailItem(label = "Rating", value = "★ %.1f".format(if (manga.rating > 0f) manga.rating else 4.9f))
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val genres = manga.genres ?: listOf("Action", "Fantasy", "Manhwa", "Supernatural")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            genres.forEach { genre ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = genre,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(12.dp))

                        val synopsis = manga.description ?: "10 years ago, after 'the Gate' that connected the real world with the monster world opened, some of the ordinary, everyday people received the power to hunt monsters within the Gate. They're known as 'Hunters'. Sung Jin-Woo is an E-rank hunter known as the Weakest Hunter."
                        Text(
                            text = synopsis,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = if (isDescriptionExpanded) Int.MAX_VALUE else 3,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = if (isDescriptionExpanded) "Show Less ▴" else "Read More ▾",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clickable { isDescriptionExpanded = !isDescriptionExpanded }
                                .padding(top = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            // Chapters Header, Batch Download & Search / Sort Controls
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Chapters (${chaptersList.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Batch Download Action Button
                        IconButton(onClick = { showBatchDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.DownloadForOffline,
                                contentDescription = "Batch Download",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Sort Button
                        IconButton(onClick = { isSortAscending = !isSortAscending }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Sort,
                                contentDescription = "Sort Order",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = chapterSearchQuery,
                    onValueChange = { chapterSearchQuery = it },
                    placeholder = { Text("Search chapter or translator...", fontSize = 13.sp) },
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (chapterSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { chapterSearchQuery = "" }) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = null)
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))
            }

            // Chapter List Items displaying normalized title & translator badge
            itemsIndexed(filteredChapters, key = { index, ch -> "${ch.title}_${ch.translator}_$index" }) { _, ch ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onChapterClick(ch.title) },
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ch.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Text(
                                    text = ch.translator,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .background(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                                if (ch.number != null) {
                                    Text(
                                        text = " • Ch. ${if (ch.number % 1.0 == 0.0) ch.number.toInt() else ch.number}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(start = 6.dp)
                                    )
                                }
                            }
                        }

                        IconButton(onClick = {}) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "Download Chapter",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Batch Download Dialog with Range Input
    if (showBatchDialog) {
        var startChapterInput by remember { mutableStateOf("1") }
        var endChapterInput by remember { mutableStateOf("50") }

        AlertDialog(
            onDismissRequest = { showBatchDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DownloadForOffline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text("Batch Download Range", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    Text(
                        text = "Enter the chapter range to download. Automatically selects the primary translation available for each chapter number.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = startChapterInput,
                            onValueChange = { startChapterInput = it },
                            label = { Text("From Ch.") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = endChapterInput,
                            onValueChange = { endChapterInput = it },
                            label = { Text("To Ch.") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val startNum = startChapterInput.toDoubleOrNull() ?: 1.0
                        val endNum = endChapterInput.toDoubleOrNull() ?: 50.0

                        // Group chapters by chapter number in range and pick first translator
                        val selectedBatch = chaptersList
                            .filter { ch -> ch.number != null && ch.number in startNum..endNum }
                            .groupBy { it.number }
                            .mapValues { (_, chList) -> chList.first() } // Pick first available translation

                        showBatchDialog = false
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                "Queued ${selectedBatch.size} chapters (Ch. ${startNum.toInt()} to ${endNum.toInt()}) for batch download!"
                            )
                        }
                    }
                ) {
                    Text("Download Range")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DetailItem(
    label: String,
    value: String
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
fun MangaDetailsScreenPreview() {
    val sampleManga = Manga("1", "Solo Leveling", "", "", com.xbrutal.core.Manga.Sources.ATSU).apply {
        author = "Chugong"
        status = MangaStatus.ONGOING
        type = MangaType.MANHWA
        rating = 4.9f
        setGenres(listOf("Action", "Fantasy", "Manhwa", "Supernatural"))
        description = "10 years ago, after 'the Gate' opened, Sung Jin-Woo became an E-rank hunter. Soon he gains the ability to level up infinitely."
    }
    com.xbrutal.kirmada.ui.theme.KirmadaTheme {
        MangaDetailsScreen(
            manga = sampleManga,
            onBackClick = {},
            onChapterClick = {}
        )
    }
}
