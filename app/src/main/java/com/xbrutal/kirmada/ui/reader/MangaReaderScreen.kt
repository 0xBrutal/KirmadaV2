package com.xbrutal.kirmada.ui.reader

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Manga.MangaType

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
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showControls by remember { mutableStateOf(true) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var sharedSessionScale by remember { mutableFloatStateOf(1.0f) }
    var novelTheme by remember { mutableStateOf(NovelThemePreset.SEPIA) }
    var novelFontSize by remember { mutableFloatStateOf(16f) }

    var readerMode by remember(manga) {
        mutableStateOf(
            when (manga.type) {
                MangaType.NOVEL -> ReaderMode.NOVEL_TEXT
                MangaType.MANHWA -> ReaderMode.WEBTOON_VERTICAL
                else -> ReaderMode.HORIZONTAL_PAGER
            }
        )
    }

    // Demo chapter page URLs / placeholders
    val pageCount = 45
    val demoPages = remember { (1..pageCount).toList() }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Content Reader View based on active ReaderMode
        when (readerMode) {
            ReaderMode.HORIZONTAL_PAGER -> {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    SubsamplingImageView(
                        imageUri = null,
                        imageResId = null,
                        sharedScale = sharedSessionScale,
                        onScaleChange = { newScale -> sharedSessionScale = newScale },
                        onTap = { showControls = !showControls }
                    )
                }
            }
            ReaderMode.WEBTOON_VERTICAL -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 40.dp)
                ) {
                    itemsIndexed(demoPages) { index, _ ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(600.dp)
                        ) {
                            SubsamplingImageView(
                                imageUri = null,
                                imageResId = null,
                                sharedScale = sharedSessionScale,
                                onScaleChange = { newScale -> sharedSessionScale = newScale },
                                onTap = { showControls = !showControls }
                            )
                        }
                    }
                }
            }
            ReaderMode.NOVEL_TEXT -> {
                val demoNovelText = remember {
                    """
                    Chapter 179: The Final Threshold
                    
                    The dark aura surrounding Sung Jin-Woo expanded, covering the entire horizon in a deep, surging tide of shadow energy.
                    
                    "Is this... the Monarch's true power?"
                    
                    The E-rank hunter who once bled in the lowest dungeons now stood at the pinnacle of existence. Thousands of shadow soldiers emerged silently behind him, their dark armor gleaming under the blood-red sky.
                    
                    "Exchange."
                    
                    In a fraction of a second, Jin-Woo crossed the battlefield. The air shattered around his daggers as the final clash began.
                    """.trimIndent()
                }

                NovelReaderView(
                    novelText = demoNovelText,
                    fontSizeSp = novelFontSize,
                    themePreset = novelTheme,
                    onTap = { showControls = !showControls }
                )
            }
        }

        // Floating Overlay Controls Dock
        FloatingReaderControls(
            visible = showControls,
            title = manga.title,
            currentChapter = chapterTitle,
            currentPage = pagerState.currentPage + 1,
            totalPages = pageCount,
            onPageChange = { targetPage -> },
            onPreviousChapter = {},
            onNextChapter = {},
            onBackClick = onBackClick,
            onSettingsClick = { showSettingsSheet = true }
        )

        // Reader Settings Bottom Sheet
        if (showSettingsSheet) {
            ModalBottomSheet(
                onDismissRequest = { showSettingsSheet = false },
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
                                selected = readerMode == mode,
                                onClick = { readerMode = mode },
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

                    if (readerMode == ReaderMode.NOVEL_TEXT) {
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
                                        .clickable { novelTheme = preset },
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
                            text = "Font Size: ${novelFontSize.toInt()} sp",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )

                        Slider(
                            value = novelFontSize,
                            onValueChange = { novelFontSize = it },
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
        type = MangaType.MANHWA
    }
    com.xbrutal.kirmada.ui.theme.KirmadaTheme {
        MangaReaderScreen(
            manga = sampleManga,
            chapterTitle = "Chapter 179",
            onBackClick = {}
        )
    }
}
