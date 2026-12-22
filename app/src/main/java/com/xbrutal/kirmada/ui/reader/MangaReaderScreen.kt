package com.xbrutal.kirmada.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import android.view.KeyEvent
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.xbrutal.core.Manga.Manga
import com.xbrutal.kirmada.data.db.AppDatabase
import com.xbrutal.kirmada.data.download.DownloadRepository
import com.xbrutal.kirmada.data.preferences.AppPreferences
import com.xbrutal.kirmada.data.preferences.ReaderOrientation
import com.xbrutal.kirmada.data.preferences.ReadingDirection
import com.xbrutal.kirmada.data.repository.MangaRepository
import com.xbrutal.kirmada.ui.components.CloudflareResolverDialog
import com.xbrutal.kirmada.utils.ChapterUtils
import kotlinx.coroutines.launch

enum class ReaderMode {
    HORIZONTAL_PAGER,
    WEBTOON_VERTICAL,
    NOVEL_TEXT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MangaReaderScreen(
    modifier: Modifier = Modifier,
    manga: Manga,
    chapterTitle: String,
    chapterUrl: String = "",
    isIncognito: Boolean = false,
    onBackClick: () -> Unit,
    viewModel: ReaderViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val view = LocalView.current
    val appPreferences = remember(context) { AppPreferences(context) }
    val repository = remember(context) { MangaRepository(AppDatabase.getInstance(context)) }
    val downloadRepository = remember(context) { DownloadRepository.get(context) }

    uiState.cfChallengeUrl?.let { targetUrl ->
        CloudflareResolverDialog(
            targetUrl = targetUrl,
            onDismiss = { viewModel.clearCfChallenge() },
            onSolved = {
                viewModel.clearCfChallenge()
                viewModel.retry(manga)
            }
        )
    }

    // Keep Screen On (Wake Lock) preference
    DisposableEffect(appPreferences.isKeepScreenOnEnabled) {
        view.keepScreenOn = appPreferences.isKeepScreenOnEnabled
        onDispose {
            view.keepScreenOn = false
        }
    }

    // Reader Screen Orientation Lock preference
    DisposableEffect(appPreferences.readerOrientation) {
        val activity = context as? Activity
        val originalOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        if (activity != null) {
            activity.requestedOrientation = when (appPreferences.readerOrientation) {
                ReaderOrientation.SYSTEM -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                ReaderOrientation.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                ReaderOrientation.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            }
        }
        onDispose {
            activity?.requestedOrientation = originalOrientation
        }
    }

    DisposableEffect(uiState.showControls) {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            val insetsController = WindowCompat.getInsetsController(window, view)
            if (uiState.showControls) {
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            } else {
                insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadPreferences(appPreferences)
    }

    LaunchedEffect(manga.id, chapterUrl) {
        viewModel.initReader(
            manga,
            chapterUrl,
            defaultMode = appPreferences.defaultReaderMode,
            chapterTitle = chapterTitle,
            downloadRepository = downloadRepository
        )
    }

    val chapters = manga.chapters

    // Active chapter URL from ViewModel state (falls back to initial parameter)
    val activeChapterUrl = uiState.currentChapterUrl ?: chapterUrl

    // Active chapter title derived synchronously from activeChapterUrl
    val activeChapterTitle = remember(chapters, activeChapterUrl, chapterTitle) {
        val idx = chapters?.indexOfFirst { it.url == activeChapterUrl } ?: -1
        if (idx >= 0 && !chapters.isNullOrEmpty()) {
            chapters[idx].title
        } else {
            chapterTitle
        }
    }

    // Format chapter display to show number only (Requirement #7)
    val activeChapterDisplay = remember(activeChapterTitle) {
        val num = ChapterUtils.parseChapterNumber(activeChapterTitle)
        if (num != null) {
            "Ch. ${if (num % 1.0 == 0.0) num.toInt() else num}"
        } else {
            activeChapterTitle
        }
    }

    // Pure chapter navigation callbacks using current active chapter state
    val onPreviousChapter: () -> Unit = {
        val prevChapter = ChapterUtils.findPreviousChapter(chapters, activeChapterUrl, activeChapterTitle)
        if (prevChapter != null) {
            viewModel.initReader(
                manga,
                prevChapter.url,
                chapterTitle = prevChapter.title,
                downloadRepository = downloadRepository
            )
        }
    }

    val onNextChapter: () -> Unit = {
        val nextChapter = ChapterUtils.findNextChapter(chapters, activeChapterUrl, activeChapterTitle)
        if (nextChapter != null) {
            viewModel.initReader(
                manga,
                nextChapter.url,
                chapterTitle = nextChapter.title,
                downloadRepository = downloadRepository
            )
        }
    }

    val pagesList = remember(uiState.pagesMap) {
        uiState.pagesMap.toSortedMap().values.toList()
    }
    val pageCount = pagesList.size.coerceAtLeast(1)
    val pagerState = key(activeChapterUrl) { rememberPagerState(initialPage = 0, pageCount = { pageCount }) }
    val webtoonListState = key(activeChapterUrl) { rememberLazyListState() }
    val novelScrollState = key(activeChapterUrl) { rememberScrollState() }

    // Reset ALL scroll positions to 0 when chapter URL or pages change
    LaunchedEffect(uiState.currentChapterUrl) {
        if (uiState.currentChapterUrl != null) {
            pagerState.scrollToPage(0)
            webtoonListState.scrollToItem(0)
            novelScrollState.scrollTo(0)
        }
    }

    LaunchedEffect(uiState.pagesMap) {
        if (uiState.pagesMap.isNotEmpty()) {
            pagerState.scrollToPage(0)
            webtoonListState.scrollToItem(0)
            novelScrollState.scrollTo(0)
        }
    }

    // Sync Webtoon scroll to pager state for unified progress tracking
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
                    val visibleItems = layoutInfo.visibleItemsInfo
                    val avgItemSize = if (visibleItems.isNotEmpty()) {
                        visibleItems.sumOf { it.size }.toFloat() / visibleItems.size
                    } else 1f
                    val estimatedTotalHeight = avgItemSize * totalItems
                    val viewportHeight = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).coerceAtLeast(1)
                    val currentScrollPx = webtoonListState.firstVisibleItemIndex * avgItemSize +
                            webtoonListState.firstVisibleItemScrollOffset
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

    // Current discrete page index to prevent continuous sub-pixel DB write triggers during scroll
    val currentDiscretePage by remember(pagerState, webtoonListState, uiState.readerMode) {
        derivedStateOf {
            if (uiState.readerMode == ReaderMode.WEBTOON_VERTICAL) {
                webtoonListState.firstVisibleItemIndex
            } else {
                pagerState.currentPage
            }
        }
    }

    // Auto-record history in Room database on discrete page changes (skips continuous sub-pixel scroll floats and Incognito mode)
    LaunchedEffect(activeChapterTitle, activeChapterUrl, currentDiscretePage, isIncognito, uiState.isLoadingPages) {
        if (activeChapterTitle.isNotBlank() && activeChapterUrl.isNotBlank() && !uiState.isLoadingPages) {
            viewModel.recordHistory(
                repository = repository,
                manga = manga,
                chapterTitle = activeChapterTitle,
                chapterUrl = activeChapterUrl,
                progress = progress,
                isIncognito = isIncognito
            )
        }
    }

    // Zone-based tap gesture accounting for Reading Direction (RTL vs LTR)
    val zoneTapModifier = Modifier.pointerInput(pageCount, pagerState, uiState.readerMode, uiState.readingDirection) {
        detectTapGestures(
            onTap = { offset ->
                val xRatio = offset.x / size.width
                val isRtl = uiState.readingDirection == ReadingDirection.RIGHT_TO_LEFT
                val isPrevTap = if (isRtl) xRatio > 0.7f else xRatio < 0.3f
                val isNextTap = if (isRtl) xRatio < 0.3f else xRatio > 0.7f
                when {
                    isPrevTap && pageCount > 1 -> {
                        coroutineScope.launch {
                            val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
                            pagerState.animateScrollToPage(prev)
                        }
                    }
                    isNextTap && pageCount > 1 -> {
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

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    val keyCode = keyEvent.nativeKeyEvent.keyCode
                    if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                        coroutineScope.launch {
                            val next = (pagerState.currentPage + 1).coerceAtMost(pageCount - 1)
                            pagerState.animateScrollToPage(next)
                            if (uiState.readerMode == ReaderMode.WEBTOON_VERTICAL) {
                                webtoonListState.animateScrollToItem(next)
                            }
                        }
                        true
                    } else if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                        coroutineScope.launch {
                            val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
                            pagerState.animateScrollToPage(prev)
                            if (uiState.readerMode == ReaderMode.WEBTOON_VERTICAL) {
                                webtoonListState.animateScrollToItem(prev)
                            }
                        }
                        true
                    } else false
                } else false
            }
    ) {
        when {
            uiState.isLoadingPages -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Loading $activeChapterDisplay...",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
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
                            Text(
                                uiState.pagesError ?: "Error",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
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
                        val layoutDir = if (uiState.readingDirection == ReadingDirection.RIGHT_TO_LEFT) {
                            LayoutDirection.Rtl
                        } else {
                            LayoutDirection.Ltr
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                            HorizontalPager(
                                state = pagerState,
                                beyondViewportPageCount = 2,
                                modifier = Modifier.fillMaxSize().then(zoneTapModifier)
                            ) { page ->
                                SubsamplingImageView(
                                    imageUrl = pagesList.getOrNull(page),
                                    pageNumber = page + 1,
                                    sharedScale = uiState.sharedSessionScale,
                                    onScaleChange = { viewModel.updateSessionScale(it) },
                                    onTap = { viewModel.toggleControls() }
                                )
                            }
                        }
                    }
                    ReaderMode.WEBTOON_VERTICAL -> {
                        LazyColumn(
                            state = webtoonListState,
                            modifier = Modifier.fillMaxSize().then(zoneTapModifier),
                            contentPadding = PaddingValues(vertical = 20.dp)
                        ) {
                            itemsIndexed(pagesList, key = { i, _ -> i }) { pageIdx, pageUrl ->
                                var isPageLoaded by remember(pageUrl) { mutableStateOf(false) }
                                var isPageError by remember(pageUrl) { mutableStateOf(false) }
                                var retryKey by remember(pageUrl) { mutableIntStateOf(0) }
                                var intrinsicAspectRatio by remember(pageUrl) { mutableFloatStateOf(0f) }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (isPageLoaded && !isPageError) {
                                                Modifier.wrapContentHeight()
                                            } else if (intrinsicAspectRatio > 0f) {
                                                Modifier.aspectRatio(intrinsicAspectRatio)
                                            } else {
                                                Modifier.aspectRatio(2f / 3f)
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val context = LocalContext.current
                                    val requestModel = remember(context, pageUrl, retryKey) {
                                        ImageRequest.Builder(context)
                                            .data(pageUrl)
                                            .setParameter("retry_key", retryKey)
                                            .size(Size.ORIGINAL)
                                            .build()
                                    }

                                    AsyncImage(
                                        model = requestModel,
                                        contentDescription = "Page ${pageIdx + 1}",
                                        contentScale = ContentScale.FillWidth,
                                        onLoading = {
                                            isPageLoaded = false
                                            isPageError = false
                                        },
                                        onSuccess = { result ->
                                            isPageLoaded = true
                                            isPageError = false
                                            val drawable = result.result.drawable
                                            if (drawable.intrinsicWidth > 0 && drawable.intrinsicHeight > 0) {
                                                intrinsicAspectRatio = drawable.intrinsicWidth.toFloat() / drawable.intrinsicHeight.toFloat()
                                            }
                                        },
                                        onError = {
                                            isPageLoaded = true
                                            isPageError = true
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    if (!isPageLoaded) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(24.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                color = MaterialTheme.colorScheme.primary,
                                                strokeWidth = 3.dp
                                            )
                                            Spacer(Modifier.height(10.dp))
                                            Text(
                                                text = "Loading Page ${pageIdx + 1}...",
                                                color = Color.White.copy(alpha = 0.8f),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    } else if (isPageError) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .clickable { retryKey++ }
                                                .padding(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.BrokenImage,
                                                contentDescription = "Failed to load page",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(40.dp)
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                text = "Failed to load Page ${pageIdx + 1}",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "Tap to retry",
                                                color = MaterialTheme.colorScheme.primary,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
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
                            scrollState = novelScrollState,
                            onTap = { viewModel.toggleControls() }
                        )
                    }
                }
            }
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .align(Alignment.TopCenter),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )

        FloatingReaderControls(
            visible = uiState.showControls,
            title = manga.title,
            currentChapter = activeChapterDisplay,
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
            ModalBottomSheet(
                onDismissRequest = { viewModel.setSettingsSheetVisible(false) },
                sheetState = rememberModalBottomSheetState()
            ) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text("Reader Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(16.dp))

                    Text("Reading Mode", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        ReaderMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = uiState.readerMode == mode,
                                onClick = { viewModel.updateReaderMode(mode, appPreferences) },
                                shape = SegmentedButtonDefaults.itemShape(index, ReaderMode.entries.size)
                            ) {
                                Text(
                                    when (mode) {
                                        ReaderMode.HORIZONTAL_PAGER -> "Manga"
                                        ReaderMode.WEBTOON_VERTICAL -> "Webtoon"
                                        ReaderMode.NOVEL_TEXT -> "Novel"
                                    },
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    if (uiState.readerMode == ReaderMode.HORIZONTAL_PAGER) {
                        Spacer(Modifier.height(16.dp))
                        Text("Reading Direction", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            ReadingDirection.entries.forEachIndexed { index, direction ->
                                SegmentedButton(
                                    selected = uiState.readingDirection == direction,
                                    onClick = { viewModel.updateReadingDirection(direction, appPreferences) },
                                    shape = SegmentedButtonDefaults.itemShape(index, ReadingDirection.entries.size)
                                ) {
                                    Text(
                                        when (direction) {
                                            ReadingDirection.LEFT_TO_RIGHT -> "LHS (Left to Right)"
                                            ReadingDirection.RIGHT_TO_LEFT -> "RHS (Right to Left)"
                                        },
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.readerMode == ReaderMode.NOVEL_TEXT) {
                        Spacer(Modifier.height(16.dp))
                        Text("Novel Theme", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        androidx.compose.foundation.layout.Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            NovelThemePreset.entries.forEach { preset ->
                                Surface(
                                    Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .pointerInput(preset) {
                                            detectTapGestures(onTap = { viewModel.updateNovelTheme(preset) })
                                        },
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
                        Text(
                            "Font Size: ${uiState.novelFontSize.toInt()} sp",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = uiState.novelFontSize,
                            onValueChange = { viewModel.updateNovelFontSize(it) },
                            valueRange = 12f..28f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}