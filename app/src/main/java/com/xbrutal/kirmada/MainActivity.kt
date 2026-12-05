package com.xbrutal.kirmada

import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import com.xbrutal.kirmada.ui.browse.BrowseScreen
import com.xbrutal.kirmada.ui.browse.BrowseSidebar
import com.xbrutal.kirmada.ui.components.FloatingNavigationDock
import com.xbrutal.kirmada.ui.downloads.DownloadsScreen
import com.xbrutal.kirmada.ui.home.HomeScreen
import com.xbrutal.kirmada.ui.more.MoreScreen
import com.xbrutal.kirmada.ui.navigation.MainDestination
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
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    val openSidebar: () -> Unit = {
        coroutineScope.launch { drawerState.open() }
    }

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
                        onItemClick = {},
                        modifier = contentModifier
                    )
                }
                MainDestination.BROWSE -> {
                    BrowseScreen(
                        appState = appState,
                        onOpenSidebar = openSidebar,
                        onMangaSelect = {},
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
