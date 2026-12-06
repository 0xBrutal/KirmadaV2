package com.xbrutal.kirmada.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.xbrutal.core.Manga.Manga
import kotlinx.coroutines.launch

enum class ReaderMode {
    HORIZONTAL_PAGER,
    WEBTOON_VERTICAL,
    NOVEL_TEXT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MangaReaderScreen(
    manga: Manga,
    chapterTitle: String,
    chapterUrl: String = "",
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReaderViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(manga.id, chapterUrl) {
        viewModel.initReader(manga, chapterUrl)
    }

    val chapters = manga.chapters
    val currentChIdx = remember(chapters, chapterUrl, chapterTitle) {
        chapters?.indexOfFirst { it.url == chapterUrl || it.title == chapterTitle } ?: -1
    }

    val activeChapterTitle = if (!chapters.isNullOrEmpty() && currentChIdx in chapters.indices) {
        chapters[currentChIdx].title
    } else {
        chapterTitle
    }

    val onPreviousChapter: () -> Unit = {
        if (!chapters.isNullOrEmpty() && currentChIdx > 0) {
            viewModel.initReader(manga, chapters[currentChIdx - 1].url)
        }
    }

    val onNextChapter: () -> Unit = {
        if (!chapters.isNullOrEmpty() && currentChIdx >= 0 && currentChIdx + 1 < chapters.size) {
            viewModel.initReader(manga, chapters[currentChIdx + 1].url)
        }
    }

    val pagesList = remember(uiState.pagesMap) {
        uiState.pagesMap.toSortedMap().values.toList()
    }
    val pageCount = pagesList.size.coerceAtLeast(1)

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })
    val webtoonListState = rememberLazyListState()
    val novelScrollState = rememberScrollState()

    // Sync Webtoon scroll to pager state for unified navigation logic
    LaunchedEffect(webtoonListState, pagesList) {
        snapshotFlow { webtoonListState.firstVisibleItemIndex }
            .collect { index ->
                if (uiState.readerMode == ReaderMode.WEBTOON_VERTICAL &&
                    index in pagesList.indices &&
                    pagerState.currentPage != index
                ) {
                    pagerState.scrollToPage(index)
                }
            }
    }

    // Unified Progress Calculation
    // Unified Progress Calculation
    val progress by remember(pagerState, webtoonListState, novelScrollState, uiState.readerMode, pageCount) {
        derivedStateOf {
            when (uiState.readerMode) {
                ReaderMode.HORIZONTAL_PAGER -> {
                    if (pageCount > 0) {
                        ((pagerState.currentPage + pagerState.currentPageOffsetFraction + 1f) / pageCount).coerceIn(0f, 1f)
                    } else 0f
                }
                ReaderMode.WEBTOON_VERTICAL -> {
                    val layoutInfo = webtoonListState.layoutInfo
                    val totalItems = layoutInfo.totalItemsCount
                    if (totalItems == 0) return@derivedStateOf 0f

                    // Estimate average item size from visible items
                    val visibleItems = layoutInfo.visibleItemsInfo
                    val avgItemSize = if (visibleItems.isNotEmpty()) {
                        visibleItems.sumOf { it.size }.toFloat() / visibleItems.size
                    } else 1f

                    // Total estimated content height
                    val estimatedTotalHeight = avgItemSize * totalItems
                    val viewportHeight = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).coerceAtLeast(1)

                    // Current scroll position in pixels
                    val currentScrollPx = webtoonListState.firstVisibleItemIndex * avgItemSize +
                            webtoonListState.firstVisibleItemScrollOffset

                    // Max scrollable distance
                    val maxScrollPx = (estimatedTotalHeight - viewportHeight).coerceAtLeast(1f)

                    (currentScrollPx / maxScrollPx).coerceIn(0f, 1f)
                }
                ReaderMode.NOVEL_TEXT -> {
                    val max = novelScrollState.maxValue.coerceAtLeast(1)
                    (novelScrollState.value.toFloat() / max).coerceIn(0f, 1f)
                }
            }
        }
    }

    // Zone-based tap gesture
    val zoneTapModifier = Modifier.pointerInput(pageCount, pagerState, uiState.readerMode) {
        detectTapGestures(
            onTap = { offset ->
                val xRatio = offset.x / size.width
                when {
                    xRatio < 0.3f && pageCount > 1 -> {
                        coroutineScope.launch {
                            val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
                            pagerState.animateScrollToPage(prev)
                        }
                    }
                    xRatio > 0.7f && pageCount > 1 -> {
                        coroutineScope.launch {
                            val next = (pagerState.currentPage + 1).coerceAtMost(pageCount - 1)
                            pagerState.animateScrollToPage(next)
                        }
                    }
                    else -> viewModel.toggleControls()
                }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        when {
            uiState.isLoadingPages -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(16.dp))
                        Text("Loading $activeChapterTitle...", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
            uiState.pagesError != null -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.CloudOff, null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(40.dp))
                            Spacer(Modifier.height(12.dp))
                            Text(uiState.pagesError ?: "Error", color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = { viewModel.retry(manga) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Refresh, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Retry", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            else -> {
                when (uiState.readerMode) {
                    ReaderMode.HORIZONTAL_PAGER -> {
                        HorizontalPager(
                            state = pagerState,
                            beyondViewportPageCount = 2,
                            modifier = Modifier.fillMaxSize().then(zoneTapModifier)
                        ) { page ->
                            SubsamplingImageView(
                                imageUrl = pagesList.getOrNull(page),
                                sharedScale = uiState.sharedSessionScale,
                                onScaleChange = { viewModel.updateSessionScale(it) },
                                onTap = { viewModel.toggleControls() }
                            )
                        }
                    }
                    ReaderMode.WEBTOON_VERTICAL -> {
                        LazyColumn(
                            state = webtoonListState,
                            modifier = Modifier.fillMaxSize().then(zoneTapModifier),
                            contentPadding = PaddingValues(vertical = 20.dp)
                        ) {
                            itemsIndexed(pagesList, key = { i, _ -> i }) { _, pageUrl ->
                                AsyncImage(
                                    model = pageUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    ReaderMode.NOVEL_TEXT -> {
                        val novelText = remember(pagesList) {
                            pagesList.joinToString("\n\n").ifEmpty { "No content found." }
                        }
                        NovelReaderView(
                            novelText = novelText,
                            fontSizeSp = uiState.novelFontSize,
                            themePreset = uiState.novelTheme,
                            scrollState = novelScrollState, // Pass scroll state for progress tracking
                            onTap = { viewModel.toggleControls() }
                        )
                    }
                }
            }
        }

        // RESTORED: Top Progress Bar (Smooth for all modes)
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(3.dp).align(Alignment.TopCenter),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )

        FloatingReaderControls(
            visible = uiState.showControls,
            title = manga.title,
            currentChapter = activeChapterTitle,
            currentPage = pagerState.currentPage + 1,
            totalPages = pageCount,
            readerMode = uiState.readerMode,
            onPageChange = { targetPage ->
                val idx = (targetPage - 1).coerceIn(0, pageCount - 1)
                coroutineScope.launch {
                    pagerState.animateScrollToPage(idx)
                    if (uiState.readerMode == ReaderMode.WEBTOON_VERTICAL) {
                        webtoonListState.animateScrollToItem(idx)
                    }
                }
            },
            onPreviousChapter = onPreviousChapter,
            onNextChapter = onNextChapter,
            onBackClick = onBackClick,
            onSettingsClick = { viewModel.setSettingsSheetVisible(true) },
            onDismissControls = { viewModel.toggleControls() }
        )

        if (uiState.showSettingsSheet) {
            ModalBottomSheet(onDismissRequest = { viewModel.setSettingsSheetVisible(false) }, sheetState = rememberModalBottomSheetState()) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text("Reader Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(16.dp))
                    Text("Reading Mode", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        ReaderMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(selected = uiState.readerMode == mode, onClick = { viewModel.updateReaderMode(mode) }, shape = SegmentedButtonDefaults.itemShape(index, ReaderMode.entries.size)) {
                                Text(when (mode) { ReaderMode.HORIZONTAL_PAGER -> "Manga"; ReaderMode.WEBTOON_VERTICAL -> "Webtoon"; ReaderMode.NOVEL_TEXT -> "Novel" }, fontSize = 12.sp)
                            }
                        }
                    }
                    if (uiState.readerMode == ReaderMode.NOVEL_TEXT) {
                        Spacer(Modifier.height(16.dp))
                        Text("Novel Theme", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            NovelThemePreset.entries.forEach { preset ->
                                Surface(
                                    Modifier.weight(1f).height(40.dp).pointerInput(preset) { detectTapGestures(onTap = { viewModel.updateNovelTheme(preset) }) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = preset.backgroundColor,
                                    tonalElevation = 2.dp
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Text(preset.name, color = preset.textColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("Font Size: ${uiState.novelFontSize.toInt()} sp", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Slider(value = uiState.novelFontSize, onValueChange = { viewModel.updateNovelFontSize(it) }, valueRange = 12f..28f, modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}