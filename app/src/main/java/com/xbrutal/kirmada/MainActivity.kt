package com.xbrutal.kirmada

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import com.xbrutal.core.Manga.Manga
import com.xbrutal.kirmada.ui.browse.BrowseScreen
import com.xbrutal.kirmada.ui.browse.BrowseSidebar
import com.xbrutal.kirmada.ui.components.FloatingNavigationDock
import com.xbrutal.kirmada.ui.details.MangaDetailsScreen
import com.xbrutal.kirmada.ui.downloads.DownloadsScreen
import com.xbrutal.kirmada.ui.home.HomeScreen
import com.xbrutal.kirmada.ui.more.MoreScreen
import com.xbrutal.kirmada.ui.navigation.MainDestination
import com.xbrutal.kirmada.ui.reader.MangaReaderScreen
import com.xbrutal.kirmada.ui.state.rememberAppState
import com.xbrutal.kirmada.ui.theme.KirmadaTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KirmadaTheme {
                KirmadaApp()
            }
        }
    }
}

@PreviewScreenSizes
@Composable
fun KirmadaApp() {
    val appState = rememberAppState()
    var currentDestination by rememberSaveable { mutableStateOf(MainDestination.HOME) }
    var selectedManga by remember { mutableStateOf<Manga?>(null) }
    var selectedChapterTitle by remember { mutableStateOf<String?>(null) }
    var selectedChapterUrl by remember { mutableStateOf<String?>(null) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    val openSidebar: () -> Unit = {
        coroutineScope.launch { drawerState.open() }
    }

    // System Back Handler logic: Handles Reader, Details, Drawer, and non-Home tabs
    val shouldHandleBack = selectedChapterTitle != null || selectedManga != null || drawerState.isOpen || currentDestination != MainDestination.HOME

    BackHandler(enabled = shouldHandleBack) {
        when {
            selectedChapterTitle != null -> {
                selectedChapterTitle = null
                selectedChapterUrl = null
            }
            selectedManga != null -> {
                selectedManga = null
            }
            drawerState.isOpen -> {
                coroutineScope.launch { drawerState.close() }
            }
            currentDestination != MainDestination.HOME -> {
                currentDestination = MainDestination.HOME
            }
        }
    }

    if (selectedChapterTitle != null && selectedManga != null) {
        MangaReaderScreen(
            manga = selectedManga!!,
            chapterTitle = selectedChapterTitle!!,
            chapterUrl = selectedChapterUrl ?: "",
            isIncognito = appState.isIncognito,
            onBackClick = {
                selectedChapterTitle = null
                selectedChapterUrl = null
            }
        )
    } else if (selectedManga != null) {
        MangaDetailsScreen(
            manga = selectedManga!!,
            onBackClick = { selectedManga = null },
            onChapterClick = { title, url ->
                selectedChapterTitle = title
                selectedChapterUrl = url
            },
            onGenreClick = { genreName ->
                appState.selectGenreByName(genreName)
                appState.updateActiveFilter("Genres")
                selectedManga = null
                currentDestination = MainDestination.BROWSE
            }
        )
    } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = true,
            drawerContent = {
                BrowseSidebar(
                    appState = appState,
                    onShortcutSelect = { _ ->
                        currentDestination = MainDestination.BROWSE
                    },
                    onCloseDrawer = {
                        coroutineScope.launch { drawerState.close() }
                    }
                )
            }
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                bottomBar = {
                    FloatingNavigationDock(
                        currentDestination = currentDestination,
                        onDestinationSelect = { currentDestination = it }
                    )
                }
            ) { innerPadding ->
                val contentModifier = Modifier.padding(innerPadding)

                when (currentDestination) {
                    MainDestination.HOME -> {
                        HomeScreen(
                            appState = appState,
                            onOpenSidebar = openSidebar,
                            onMangaSelect = { manga -> selectedManga = manga },
                            onContinueReading = { manga, title, url ->
                                selectedManga = manga
                                selectedChapterTitle = title
                                selectedChapterUrl = url
                            },
                            modifier = contentModifier
                        )
                    }
                    MainDestination.BROWSE -> {
                        BrowseScreen(
                            appState = appState,
                            onOpenSidebar = openSidebar,
                            onMangaSelect = { manga -> selectedManga = manga },
                            modifier = contentModifier
                        )
                    }
                    MainDestination.DOWNLOADS -> {
                        DownloadsScreen(
                            appState = appState,
                            onOpenSidebar = openSidebar,
                            modifier = contentModifier
                        )
                    }
                    MainDestination.MORE -> {
                        MoreScreen(
                            appState = appState,
                            onOpenSidebar = openSidebar,
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }
}
