package com.xbrutal.kirmada.ui.reader

import android.graphics.drawable.BitmapDrawable
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import coil.Coil
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.davemorrissey.labs.subscaleview.ImageSource
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView
import com.xbrutal.core.Manga.Manga
import kotlinx.coroutines.launch

enum class ReaderMode {
    HORIZONTAL_PAGER,   // Manga LTR/RTL paging
    WEBTOON_VERTICAL,   // Continuous vertical list
    NOVEL_TEXT          // Rich text reader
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

    // Trigger async pages fetching & auto reader mode initialization on launch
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
            val prevCh = chapters[currentChIdx - 1]
            viewModel.initReader(manga, prevCh.url)
        }
    }

    val onNextChapter: () -> Unit = {
        if (!chapters.isNullOrEmpty() && currentChIdx >= 0 && currentChIdx + 1 < chapters.size) {
            val nextCh = chapters[currentChIdx + 1]
            viewModel.initReader(manga, nextCh.url)
        }
    }

    val pagesList = remember(uiState.pagesMap) {
        uiState.pagesMap.values.toList()
    }

    val pageCount = pagesList.size.coerceAtLeast(1)
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })
    val webtoonListState = rememberLazyListState()

    // Sync Webtoon vertical scroll position to pagerState live
    LaunchedEffect(webtoonListState, pagesList) {
        snapshotFlow { webtoonListState.firstVisibleItemIndex }
            .collect { index ->
                if (index in pagesList.indices && pagerState.currentPage != index) {
                    pagerState.scrollToPage(index)
                }
            }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (uiState.isLoadingPages) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Loading $activeChapterTitle...",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        } else if (uiState.pagesError != null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = uiState.pagesError ?: "Error loading chapter pages",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.retry(manga) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            // Content Reader View based on active ReaderMode
            when (uiState.readerMode) {
                ReaderMode.HORIZONTAL_PAGER -> {
                    MangaViewPager(
                        pagesList = pagesList,
                        currentPage = pagerState.currentPage,
                        onPageSelected = { pos ->
                            coroutineScope.launch {
                                pagerState.scrollToPage(pos)
                            }
                        },
                        onTap = { viewModel.toggleControls() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                ReaderMode.WEBTOON_VERTICAL -> {
                    LazyColumn(
                        state = webtoonListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 20.dp)
                    ) {
                        itemsIndexed(pagesList) { _, pageUrl ->
                            AsyncImage(
                                model = pageUrl,
                                contentDescription = null,
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.toggleControls() }
                            )
                        }
                    }
                }
                ReaderMode.NOVEL_TEXT -> {
                    val novelText = remember(pagesList) {
                        if (pagesList.isNotEmpty()) {
                            pagesList.joinToString("\n\n")
                        } else {
                            "No paragraph content found for this novel chapter."
                        }
                    }

                    NovelReaderView(
                        novelText = novelText,
                        fontSizeSp = uiState.novelFontSize,
                        themePreset = uiState.novelTheme,
                        onTap = { viewModel.toggleControls() }
                    )
                }
            }
        }

        // Thin Top Progress Pipe
        val topProgress = if (pageCount > 0) {
            ((pagerState.currentPage + 1).toFloat() / pageCount.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

        LinearProgressIndicator(
            progress = { topProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .align(Alignment.TopCenter),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )

        // Floating Overlay Controls Dock
        FloatingReaderControls(
            visible = uiState.showControls,
            title = manga.title,
            currentChapter = activeChapterTitle,
            currentPage = pagerState.currentPage + 1,
            totalPages = pageCount,
            onPageChange = { targetPage ->
                val targetIndex = (targetPage - 1).coerceIn(0, pageCount - 1)
                coroutineScope.launch {
                    pagerState.scrollToPage(targetIndex)
                    if (uiState.readerMode == ReaderMode.WEBTOON_VERTICAL) {
                        webtoonListState.scrollToItem(targetIndex)
                    }
                }
            },
            onPreviousChapter = onPreviousChapter,
            onNextChapter = onNextChapter,
            onBackClick = onBackClick,
            onSettingsClick = { viewModel.setSettingsSheetVisible(true) },
            onToggleVisibility = { viewModel.toggleControls() }
        )

        // Reader Settings Bottom Sheet
        if (uiState.showSettingsSheet) {
            ModalBottomSheet(
                onDismissRequest = { viewModel.setSettingsSheetVisible(false) },
                sheetState = rememberModalBottomSheetState()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Text(
                        text = "Reader Settings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Reading Mode",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ReaderMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = uiState.readerMode == mode,
                                onClick = { viewModel.updateReaderMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = ReaderMode.entries.size)
                            ) {
                                Text(
                                    text = when (mode) {
                                        ReaderMode.HORIZONTAL_PAGER -> "Manga"
                                        ReaderMode.WEBTOON_VERTICAL -> "Webtoon"
                                        ReaderMode.NOVEL_TEXT -> "Novel"
                                    },
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    if (uiState.readerMode == ReaderMode.NOVEL_TEXT) {
                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Novel Theme",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            NovelThemePreset.entries.forEach { preset ->
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clickable { viewModel.updateNovelTheme(preset) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = preset.backgroundColor,
                                    tonalElevation = 2.dp
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Text(
                                            text = preset.name,
                                            color = preset.textColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Font Size: ${uiState.novelFontSize.toInt()} sp",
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

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
fun MangaReaderScreenPreview() {
    val sampleManga = Manga("1", "Solo Leveling", "", "", com.xbrutal.core.Manga.Sources.ATSU).apply {
        type = com.xbrutal.core.Manga.MangaType.MANHWA
    }
    com.xbrutal.kirmada.ui.theme.KirmadaTheme {
        MangaReaderScreen(
            manga = sampleManga,
            chapterTitle = "Chapter 179",
            chapterUrl = "179",
            onBackClick = {}
        )
    }
}

@Composable
fun MangaViewPager(
    pagesList: List<String>,
    currentPage: Int,
    onPageSelected: (Int) -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val viewPager = remember {
        ViewPager2(context).apply {
            orientation = ViewPager2.ORIENTATION_HORIZONTAL
            offscreenPageLimit = 2
        }
    }

    val adapter = remember {
        MangaPagerAdapter(pagesList, onTap)
    }

    LaunchedEffect(pagesList, onTap) {
        adapter.updateData(pagesList, onTap)
    }

    LaunchedEffect(currentPage) {
        if (viewPager.currentItem != currentPage && currentPage in pagesList.indices) {
            viewPager.setCurrentItem(currentPage, false)
        }
    }

    DisposableEffect(viewPager) {
        val callback = object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                onPageSelected(position)
            }
        }
        viewPager.registerOnPageChangeCallback(callback)
        onDispose {
            viewPager.unregisterOnPageChangeCallback(callback)
        }
    }

    AndroidView(
        factory = {
            viewPager.adapter = adapter
            viewPager
        },
        modifier = modifier.fillMaxSize()
    )
}

class MangaScaleImageView @JvmOverloads constructor(
    context: android.content.Context,
    attrs: android.util.AttributeSet? = null
) : SubsamplingScaleImageView(context, attrs) {

    private var startX = 0f
    private var startY = 0f

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onTouchEvent(event: android.view.MotionEvent): Boolean {
        when (event.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                startX = event.x
                startY = event.y
            }
            android.view.MotionEvent.ACTION_UP -> {
                performClick()
            }
            android.view.MotionEvent.ACTION_MOVE -> {
                val dx = event.x - startX
                val dy = event.y - startY
                val isHorizontalDrag = kotlin.math.abs(dx) > kotlin.math.abs(dy)

                val isUnzoomed = scale <= minScale * 1.02f
                if (isUnzoomed && isHorizontalDrag) {
                    parent?.requestDisallowInterceptTouchEvent(false)
                }
            }
        }

        val result = super.onTouchEvent(event)

        val isUnzoomed = scale <= minScale * 1.02f
        if (isUnzoomed) {
            parent?.requestDisallowInterceptTouchEvent(false)
        }

        return result
    }
}

class MangaPagerAdapter(
    private var pages: List<String>,
    private var onTap: () -> Unit
) : RecyclerView.Adapter<MangaPagerAdapter.PageViewHolder>() {

    fun updateData(newPages: List<String>, newOnTap: () -> Unit) {
        var changed = false
        if (pages != newPages) {
            pages = newPages
            changed = true
        }
        onTap = newOnTap
        if (changed) {
            notifyDataSetChanged()
        }
    }

    override fun getItemCount(): Int = pages.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageViewHolder {
        val frameLayout = FrameLayout(parent.context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(android.graphics.Color.BLACK)
        }

        val imageView = MangaScaleImageView(parent.context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setMinimumTileDpi(160)
            setMinimumScaleType(SubsamplingScaleImageView.SCALE_TYPE_CENTER_INSIDE)
            setDoubleTapZoomStyle(SubsamplingScaleImageView.ZOOM_FOCUS_CENTER)
        }

        frameLayout.addView(imageView)
        return PageViewHolder(frameLayout, imageView)
    }

    override fun onBindViewHolder(holder: PageViewHolder, position: Int) {
        val pageUrl = pages.getOrNull(position) ?: return
        val imageView = holder.imageView
        val context = holder.itemView.context

        imageView.recycle()

        holder.container.setOnClickListener { onTap() }
        imageView.setOnClickListener { onTap() }

        val imageLoader = Coil.imageLoader(context)
        val request = ImageRequest.Builder(context)
            .data(pageUrl)
            .allowHardware(false)
            .target(
                onSuccess = { result ->
                    val bitmap = (result as BitmapDrawable).bitmap
                    imageView.setImage(ImageSource.bitmap(bitmap))
                },
                onError = {
                    // Optional fallback
                }
            )
            .build()

        imageLoader.enqueue(request)
    }

    class PageViewHolder(
        val container: FrameLayout,
        val imageView: MangaScaleImageView
    ) : RecyclerView.ViewHolder(container)
}
