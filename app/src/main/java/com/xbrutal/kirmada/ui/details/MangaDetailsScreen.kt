package com.xbrutal.kirmada.ui.details

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.xbrutal.core.Download.DownloadState
import com.xbrutal.core.Download.SourceCandidate
import com.xbrutal.core.Download.SourceSelector
import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Manga.MangaChapter
import com.xbrutal.core.Manga.MangaSources
import com.xbrutal.core.Manga.MangaStatus
import com.xbrutal.core.Manga.MangaType
import com.xbrutal.kirmada.data.db.AppDatabase
import com.xbrutal.kirmada.data.download.DownloadCoordinator
import com.xbrutal.kirmada.data.download.DownloadIds
import com.xbrutal.kirmada.data.repository.MangaRepository
import com.xbrutal.kirmada.ui.components.CloudflareResolverDialog
import com.xbrutal.kirmada.utils.ChapterUtils
import kotlinx.coroutines.launch

data class ChapterDetails(
    val title: String,
    val url: String,
    val translator: String,
    val number: Double? = parseChapterNumber(title),
    val providerId: String = "",
    val chapter: MangaChapter? = null
)

fun parseChapterNumber(title: String): Double? {
    return ChapterUtils.parseChapterNumber(title)
}

@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MangaDetailsScreen(
    modifier: Modifier = Modifier,
    manga: Manga,
    onBackClick: () -> Unit,
    onChapterClick: (title: String, url: String) -> Unit,
    onGenreClick: ((String) -> Unit)? = null,
    viewModel: DetailsViewModel = viewModel()
) {
    androidx.activity.compose.BackHandler {
        onBackClick()
    }

    val context = LocalContext.current
    val repository = remember(context) { MangaRepository(AppDatabase.getInstance(context)) }
    val downloadCoordinator = remember(context) { DownloadCoordinator.get(context) }
    val mangaKey = remember(manga.src, manga.id) { DownloadIds.mangaKey(manga.src.name, manga.id) }
    val downloadedChapters by downloadCoordinator.repository
        .observeChaptersForManga(mangaKey)
        .collectAsState(initial = emptyList())

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    val askForNotificationPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            runCatching { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
    }

    val uiState by viewModel.uiState.collectAsState()

    uiState.cfChallengeUrl?.let { targetUrl ->
        CloudflareResolverDialog(
            targetUrl = targetUrl,
            onDismiss = { viewModel.clearCfChallenge() },
            onSolved = {
                viewModel.clearCfChallenge()
                viewModel.loadMangaDetails(manga, repository)
            }
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()

    // Trigger async details fetching, favorite & history observing on launch
    LaunchedEffect(manga.id) {
        viewModel.resetStateIfNewManga(manga.id)
        viewModel.observeFavoriteStatus(repository, manga.id)
        viewModel.observeHistoryStatus(repository, manga.id)
        viewModel.loadMangaDetails(manga, repository, downloadCoordinator.repository)
    }

    // Chapters list derived from loaded manga chapters & scanlators map (filters out unnumbered chapters)
    val chaptersList = remember(manga, uiState.detailsVersion) {
        val chapters = manga.chapters
        if (!chapters.isNullOrEmpty()) {
            val scanlators = manga.scanlators
            chapters.mapNotNull { chapter ->
                val scanlatorName = if (scanlators != null && scanlators.containsKey(chapter.provider)) {
                    scanlators[chapter.provider] ?: "Primary Scan"
                } else {
                    "Primary Scan"
                }
                val details = ChapterDetails(
                    title = chapter.title,
                    url = chapter.url,
                    translator = scanlatorName,
                    providerId = chapter.provider,
                    chapter = chapter
                )
                if (details.number != null) details else null
            }
        } else {
            emptyList()
        }
    }

    val lastReadChapterNum = remember(uiState.lastReadChapterTitle) {
        uiState.lastReadChapterTitle?.let { ChapterUtils.parseChapterNumber(it) }
    }

    val completedUrls = remember(downloadedChapters) {
        downloadedChapters.filter { it.state == DownloadState.COMPLETED.name }.map { it.chapterUrl }.toSet()
    }
    val completedKeys = remember(downloadedChapters) {
        downloadedChapters.filter { it.state == DownloadState.COMPLETED.name }
            .map { DownloadIds.chapterKeyFromTitle(it.chapterTitle, it.chapterUrl) }.toSet()
    }
    val queuedUrls = remember(downloadedChapters) {
        downloadedChapters.filter {
            it.state == DownloadState.QUEUED.name ||
                it.state == DownloadState.RESOLVING.name ||
                it.state == DownloadState.DOWNLOADING.name ||
                it.state == DownloadState.PAUSED.name ||
                it.state == DownloadState.FAILED.name ||
                it.state == DownloadState.NEEDS_VERIFICATION.name
        }.map { it.chapterUrl }.toSet()
    }
    val isChapterDownloaded: (ChapterDetails) -> Boolean = { chapter ->
        chapter.url in completedUrls ||
            DownloadIds.chapterKeyFromTitle(chapter.title, chapter.url) in completedKeys
    }
    val isChapterQueued: (ChapterDetails) -> Boolean = { chapter ->
        chapter.url in queuedUrls || isChapterDownloaded(chapter)
    }

    val filteredChapters = remember(
        uiState.chapterSearchQuery,
        uiState.isSortAscending,
        uiState.isSingleScanMode,
        uiState.isDownloadedOnly,
        completedUrls,
        completedKeys,
        chaptersList
    ) {
        val searchFiltered = chaptersList.filter { ch ->
            uiState.chapterSearchQuery.isEmpty() || ch.title.contains(uiState.chapterSearchQuery, ignoreCase = true) || ch.translator.contains(uiState.chapterSearchQuery, ignoreCase = true)
        }
        val downloadedFiltered = if (uiState.isDownloadedOnly) {
            searchFiltered.filter { isChapterDownloaded(it) }
        } else {
            searchFiltered
        }
        val deduplicated = if (uiState.isSingleScanMode) {
            downloadedFiltered.groupBy { it.number ?: it.title }.map { (_, chList) -> chList.first() }
        } else {
            downloadedFiltered
        }
        val sorted = deduplicated.sortedWith(
            compareBy<ChapterDetails> { it.number ?: Double.MAX_VALUE }
                .thenBy { it.translator }
        )
        if (uiState.isSortAscending) sorted else sorted.reversed()
    }

    val queueChapters: (List<ChapterDetails>) -> Unit = { selected ->
        if (selected.isNotEmpty()) {
            askForNotificationPermission()
            coroutineScope.launch {
                val outcome = downloadCoordinator.enqueueChapters(
                    manga,
                    selected.mapNotNull { it.chapter }
                )
                val message = when {
                    outcome.queued > 0 && outcome.skipped > 0 ->
                        "Queued ${outcome.queued} chapter(s); ${outcome.skipped} already downloaded or queued"
                    outcome.queued > 0 -> "Queued ${outcome.queued} chapter(s) for download"
                    outcome.skipped > 0 -> "Those chapters are already downloaded or queued"
                    else -> "Nothing was queued"
                }
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = manga.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            velocity = 30.dp,
                            repeatDelayMillis = 1500,
                            initialDelayMillis = 1500
                        )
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Header Section: Cover image (left) + Title, History, Favorite, Play Button (right)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        if (!manga.coverUrl.isNullOrEmpty()) {
                            AsyncImage(
                                model = manga.coverUrl,
                                contentDescription = manga.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(115.dp, 160.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                            )
                        } else {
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
                                    text = "Source: ${manga.src.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            // Favorite Toggle Button
                            Surface(
                                shape = CircleShape,
                                color = if (uiState.isFavorite) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { viewModel.toggleFavorite(repository, manga) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (uiState.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        tint = if (uiState.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (uiState.isFavorite) "Favorited" else "Favorite",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (uiState.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 6.dp)
                                    )
                                }
                            }

                            // Start / Resume Reading Button
                            val hasHistory = !uiState.lastReadChapterTitle.isNullOrBlank() && !uiState.lastReadChapterUrl.isNullOrBlank()
                            val isChaptersLoading = uiState.isDetailsLoading && chaptersList.isEmpty()
                            val hasChapters = filteredChapters.isNotEmpty()

                            val isButtonEnabled = hasHistory || (!isChaptersLoading && hasChapters)

                            val buttonText = when {
                                isChaptersLoading -> "Loading Chapters..."
                                hasHistory -> "Resume Reading"
                                hasChapters -> "Start Reading"
                                else -> "No Chapters Available"
                            }

                            Button(
                                onClick = {
                                    if (hasHistory) {
                                        onChapterClick(uiState.lastReadChapterTitle!!, uiState.lastReadChapterUrl!!)
                                    } else {
                                        val firstCh = if (uiState.isSortAscending) {
                                            filteredChapters.firstOrNull()
                                        } else {
                                            filteredChapters.lastOrNull()
                                        }

                                        if (firstCh != null && firstCh.url.isNotBlank()) {
                                            onChapterClick(firstCh.title, firstCh.url)
                                        }
                                    }
                                },
                                enabled = isButtonEnabled,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (isChaptersLoading) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = buttonText,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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

                            // Status, Type & Rating Grid Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                DetailItem(label = "Status", value = (manga.status ?: MangaStatus.ONGOING).name)
                                DetailItem(label = "Type", value = (manga.type ?: MangaType.MANHWA).name)
                                DetailItem(label = "Rating", value = "★ %.1f".format(if (manga.rating > 0f) manga.rating else 4.9f))
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            val maxChapterNum = remember(chaptersList) {
                                chaptersList.mapNotNull { it.number }.maxOrNull()
                            }
                            val latestChapterDisplay = remember(chaptersList, maxChapterNum) {
                                if (chaptersList.isEmpty()) {
                                    "Loading..."
                                } else if (maxChapterNum != null) {
                                    "Ch. ${if (maxChapterNum % 1.0 == 0.0) maxChapterNum.toInt().toString() else maxChapterNum.toString()}"
                                } else {
                                    chaptersList.firstOrNull()?.title ?: "Unknown"
                                }
                            }

                            // Chapter Reading Stats Row (Last Read & Latest Chapter)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                DetailItem(
                                    label = "Last Read",
                                    value = uiState.lastReadChapterTitle ?: "Not Started"
                                )
                                DetailItem(
                                    label = "Latest Chapter",
                                    value = latestChapterDisplay
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Full Authors Row (supports List<String>)
                            val authorsList = remember(manga, uiState.detailsVersion) { manga.author }
                            if (!authorsList.isNullOrEmpty()) {
                                Column {
                                    Text(
                                        text = if (authorsList.size > 1) "Authors" else "Author",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = authorsList.joinToString(", "),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            } else {
                                Column {
                                    Text(
                                        text = "Author",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.5f).height(16.dp))
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            val genres = remember(manga, uiState.detailsVersion) { manga.genres }
                            if (!genres.isNullOrEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    genres.forEach { genre ->
                                        val genreName = genre.name ?: genre.tag ?: ""
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable(enabled = onGenreClick != null) {
                                                    onGenreClick?.invoke(genreName)
                                                }
                                        ) {
                                            Text(
                                                text = genreName,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                // Genres Skeleton Loading
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SkeletonBox(modifier = Modifier.size(70.dp, 24.dp))
                                    SkeletonBox(modifier = Modifier.size(85.dp, 24.dp))
                                    SkeletonBox(modifier = Modifier.size(60.dp, 24.dp))
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider()
                            Spacer(modifier = Modifier.height(12.dp))

                            val synopsis = remember(manga, uiState.detailsVersion) { manga.description }
                            if (!synopsis.isNullOrEmpty()) {
                                Text(
                                    text = synopsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = if (uiState.isDescriptionExpanded) Int.MAX_VALUE else 3,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Text(
                                    text = if (uiState.isDescriptionExpanded) "Show Less ▴" else "Read More ▾",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .clickable { viewModel.toggleDescriptionExpanded() }
                                        .padding(top = 4.dp)
                                )
                            } else {
                                // Synopsis Skeleton Loading
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SkeletonBox(modifier = Modifier.fillMaxWidth().height(14.dp))
                                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.9f).height(14.dp))
                                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.6f).height(14.dp))
                                }
                            }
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
                            text = "Chapters (${filteredChapters.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Downloaded Only Filter Button
                            IconButton(onClick = { viewModel.toggleDownloadedOnly() }) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Downloaded Only Filter",
                                    tint = if (uiState.isDownloadedOnly) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Deduplicate Scans Toggle Button
                            IconButton(onClick = { viewModel.toggleSingleScanMode() }) {
                                Icon(
                                    imageVector = Icons.Default.FilterAlt,
                                    contentDescription = "Single Scan Mode",
                                    tint = if (uiState.isSingleScanMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Batch Download Action Button
                            IconButton(onClick = { viewModel.setBatchDialogVisible(true) }) {
                                Icon(
                                    imageVector = Icons.Default.DownloadForOffline,
                                    contentDescription = "Batch Download",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            // Sort Button
                            IconButton(onClick = { viewModel.toggleSortOrder() }) {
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
                        value = uiState.chapterSearchQuery,
                        onValueChange = { viewModel.updateChapterSearchQuery(it) },
                        placeholder = { Text("Search chapter or translator...", fontSize = 13.sp) },
                        leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (uiState.chapterSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.updateChapterSearchQuery("") }) {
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

                if (filteredChapters.isNotEmpty()) {
                    // Chapter List Items displaying normalized title & translator badge
                    itemsIndexed(filteredChapters, key = { index, ch -> "${ch.title}_${ch.translator}_$index" }) { _, ch ->
                        val isLastRead = uiState.lastReadChapterUrl == ch.url || uiState.lastReadChapterTitle == ch.title
                        val isRead = isLastRead || (lastReadChapterNum != null && ch.number != null && ch.number <= lastReadChapterNum)
                        val isDownloaded = isChapterDownloaded(ch)
                        val isQueued = isChapterQueued(ch)
                        val canOpen = !manga.isOFFLINE || isDownloaded

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = canOpen) { onChapterClick(ch.title, ch.url) },
                            color = if (isLastRead) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = ch.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isLastRead) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isRead && !isLastRead) {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isRead) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Read",
                                                tint = MaterialTheme.colorScheme.primary.copy(alpha = if (isLastRead) 1f else 0.6f),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 4.dp)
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
                                        if (isLastRead) {
                                            Text(
                                                text = " • Last Read",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(start = 6.dp)
                                            )
                                        }
                                        if (isDownloaded) {
                                            Text(
                                                text = " • Offline",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(start = 6.dp)
                                            )
                                        } else if (isQueued) {
                                            Text(
                                                text = " • Downloading",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 11.sp,
                                                modifier = Modifier.padding(start = 6.dp)
                                            )
                                        }
                                    }
                                }

                                // Chapter number side badge (Requirement #2)
                                if (ch.number != null) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    ) {
                                        Text(
                                            text = "Ch. ${if (ch.number % 1.0 == 0.0) ch.number.toInt() else ch.number}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        if (!isDownloaded) queueChapters(listOf(ch))
                                    },
                                    enabled = !isDownloaded
                                ) {
                                    Icon(
                                        imageVector = if (isDownloaded) Icons.Default.CheckCircle else Icons.Default.Download,
                                        contentDescription = if (isDownloaded) "Downloaded" else "Download Chapter",
                                        tint = if (isDownloaded) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Chapters List Skeleton Loading Rows
                    items(5) {
                        SkeletonBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }

    // Batch Download Dialog: smart newest-per-chapter selection with a preview
    // and per-chapter scan overrides before anything is queued.
    if (uiState.showBatchDialog) {
        var startChapterInput by remember { mutableStateOf("1") }
        var endChapterInput by remember { mutableStateOf("50") }
        var overrides by remember { mutableStateOf<Map<String, ChapterDetails>>(emptyMap()) }

        val startNum = startChapterInput.toDoubleOrNull() ?: 1.0
        val endNum = endChapterInput.toDoubleOrNull() ?: 50.0
        val rangeChapters = chaptersList.filter { ch -> ch.number != null && ch.number in startNum..endNum }
        val rangeKeys = rangeChapters.mapNotNull { ch ->
            ch.number?.let { DownloadIds.normalizeNumber(it) }
        }.distinct().sortedBy { it.toDoubleOrNull() ?: Double.MAX_VALUE }
        val candidates = chaptersList.mapIndexedNotNull { index, ch ->
            ch.number?.let { number ->
                SourceCandidate(
                    ch,
                    DownloadIds.normalizeNumber(number),
                    ch.providerId,
                    ch.translator,
                    ch.chapter?.uploadedAt,
                    ch.chapter?.scanPriority ?: 0,
                    index
                )
            }
        }.filter { it.chapterKey in rangeKeys }
        val smartSelection = SourceSelector.selectNewestPerChapter(candidates)
        val chosen = rangeKeys.mapNotNull { key ->
            val pick = overrides[key] ?: (smartSelection[key]?.payload as? ChapterDetails)
            pick?.let { key to it }
        }
        val uniqueScans = chosen.map { it.second.translator }.distinct()

        AlertDialog(
            onDismissRequest = { viewModel.setBatchDialogVisible(false) },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DownloadForOffline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text("Batch Download", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    Text(
                        text = "The newest available scan is chosen for each chapter. Tap a chapter below to switch its scan before downloading.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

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

                    Spacer(modifier = Modifier.height(10.dp))

                    if (chosen.isEmpty()) {
                        Text(
                            text = "No chapters with numbers in this range.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text(
                            text = "${chosen.size} chapter(s) • ${uniqueScans.size} scan(s): ${uniqueScans.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(chosen, key = { it.first }) { (key, chapter) ->
                                val options = SourceSelector.candidatesForChapter(candidates, key)
                                    .mapNotNull { it.payload as? ChapterDetails }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = options.size > 1) {
                                            if (options.size > 1) {
                                                val index = options.indexOfFirst { it.url == chapter.url }
                                                val next = options[(index + 1).mod(options.size)]
                                                overrides = overrides + (key to next)
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = chapter.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = chapter.translator,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (options.size > 1) {
                                            Text(
                                                text = "${options.size} scans • tap",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(start = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = chosen.isNotEmpty(),
                    onClick = {
                        viewModel.setBatchDialogVisible(false)
                        queueChapters(chosen.map { it.second })
                    }
                ) {
                    Text(if (chosen.isEmpty()) "Download" else "Download ${chosen.size}")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setBatchDialogVisible(false) }) {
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
    val sampleManga = Manga("1", "Solo Leveling", "", "", MangaSources.ATSU).apply {
        author = listOf("Chugong")
        status = MangaStatus.ONGOING
        type = MangaType.MANHWA
        rating = 4.9f
        setGenres(listOf(
            com.xbrutal.core.Manga.MangaGenre("1", "Action", "action"),
            com.xbrutal.core.Manga.MangaGenre("2", "Fantasy", "fantasy"),
            com.xbrutal.core.Manga.MangaGenre("3", "Manhwa", "manhwa"),
            com.xbrutal.core.Manga.MangaGenre("4", "Supernatural", "supernatural")
        ))
        description = "10 years ago, after 'the Gate' opened, Sung Jin-Woo became an E-rank hunter. Soon he gains the ability to level up infinitely."
    }
    com.xbrutal.kirmada.ui.theme.KirmadaTheme {
        MangaDetailsScreen(
            manga = sampleManga,
            onBackClick = {},
            onChapterClick = { _, _ -> }
        )
    }
}
