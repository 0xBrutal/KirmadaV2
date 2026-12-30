package com.xbrutal.kirmada

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import coil.Coil
import coil.ImageLoader
import android.net.ConnectivityManager
import android.net.Network
import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Utils.Client
import com.xbrutal.kirmada.data.download.DownloadCoordinator
import com.xbrutal.kirmada.data.preferences.StartupTab
import com.xbrutal.kirmada.ui.browse.BrowseScreen
import com.xbrutal.kirmada.ui.browse.BrowseSidebar
import com.xbrutal.kirmada.ui.components.FloatingNavigationDock
import com.xbrutal.kirmada.ui.details.MangaDetailsScreen
import com.xbrutal.kirmada.ui.downloads.DownloadsScreen
import com.xbrutal.kirmada.ui.home.HomeScreen
import com.xbrutal.kirmada.ui.more.MoreScreen
import com.xbrutal.kirmada.ui.navigation.MainDestination
import com.xbrutal.kirmada.ui.reader.MangaReaderScreen
import com.xbrutal.kirmada.ui.state.AppState
import com.xbrutal.kirmada.ui.state.rememberAppState
import com.xbrutal.kirmada.ui.theme.KirmadaTheme
import com.xbrutal.kirmada.utils.UpdateCheckResult
import com.xbrutal.kirmada.utils.UpdateInfo
import com.xbrutal.kirmada.utils.UpdateManager
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val imageLoader = ImageLoader.Builder(this)
            .okHttpClient { Client.getHttpClient() }
            .crossfade(true)
            .build()
        Coil.setImageLoader(imageLoader)

        val connectivityManager = getSystemService(ConnectivityManager::class.java)
        networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
            }
        }
        connectivityManager?.registerDefaultNetworkCallback(networkCallback!!)

        enableEdgeToEdge()
        setContent {
            val appState = rememberAppState()
            KirmadaTheme(
                themeMode = appState.themeMode,
                colorTheme = appState.appColorTheme,
                dynamicColor = appState.isDynamicColorEnabled,
                oledPureBlack = appState.isOledPureBlackEnabled
            ) {
                KirmadaApp(appState = appState)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Pick up queued work if a foreground-service timeout or process
        // restart left runnable jobs behind while the UI was away.
        DownloadCoordinator.get(this).resumeOnAppStart()
    }

    override fun onDestroy() {
        super.onDestroy()
        networkCallback?.let { cb ->
            try {
                val connectivityManager = getSystemService(ConnectivityManager::class.java)
                connectivityManager?.unregisterNetworkCallback(cb)
            } catch (_: Exception) {}
        }
    }
}

@PreviewScreenSizes
@Composable
fun KirmadaApp(
    appState: AppState = rememberAppState()
) {
    val context = LocalContext.current

    // Dynamically apply/clear FLAG_SECURE on window based on Privacy Mode setting
    DisposableEffect(appState.isPrivacyModeEnabled) {
        val activity = context as? Activity
        if (activity != null) {
            if (appState.isPrivacyModeEnabled) {
                activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            } else {
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
        onDispose { }
    }

    // Background check for updates on app startup if enabled
    var autoUpdateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var showAutoUpdateDialog by remember { mutableStateOf(false) }
    var isDownloadingAutoApk by remember { mutableStateOf(false) }
    var autoDownloadProgress by remember { mutableFloatStateOf(0f) }
    var autoDownloadedBytesStr by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (appState.isAutoCheckUpdatesEnabled) {
            val result = UpdateManager.checkForUpdates(context)
            if (result is UpdateCheckResult.UpdateAvailable) {
                autoUpdateInfo = result.updateInfo
                showAutoUpdateDialog = true
            }
        }
    }

    val initialDestination = remember {
        when (appState.startupTab) {
            StartupTab.HOME -> MainDestination.HOME
            StartupTab.BROWSE -> MainDestination.BROWSE
            StartupTab.DOWNLOADS -> MainDestination.DOWNLOADS
        }
    }

    var currentDestination by rememberSaveable { mutableStateOf(initialDestination) }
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
                            onMangaSelect = { manga -> selectedManga = manga },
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

    // Startup Auto-Update Dialog
    if (showAutoUpdateDialog && autoUpdateInfo != null) {
        val release = autoUpdateInfo!!
        AlertDialog(
            onDismissRequest = {
                if (!isDownloadingAutoApk) showAutoUpdateDialog = false
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(text = "New Update Available (${release.tagName})", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = release.releaseTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = release.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    if (isDownloadingAutoApk) {
                        Spacer(modifier = Modifier.height(16.dp))
                        LinearProgressIndicator(
                            progress = { autoDownloadProgress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Downloading update... ${(autoDownloadProgress * 100).toInt()}% ($autoDownloadedBytesStr)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isDownloadingAutoApk,
                    onClick = {
                        isDownloadingAutoApk = true
                        coroutineScope.launch {
                            val apkFile = UpdateManager.downloadApk(
                                context,
                                release.downloadUrl,
                                release.versionName,
                                release.fileSize
                            ) { progress, downloadedBytes, totalBytes ->
                                autoDownloadProgress = progress
                                val downMb = "%.1f".format(downloadedBytes / (1024f * 1024f))
                                val totalMb = "%.1f".format(totalBytes / (1024f * 1024f))
                                autoDownloadedBytesStr = "$downMb MB / $totalMb MB"
                            }
                            isDownloadingAutoApk = false
                            if (apkFile != null) {
                                showAutoUpdateDialog = false
                                UpdateManager.installApk(context, apkFile)
                            } else {
                                Toast.makeText(context, "Failed to download update APK", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                ) {
                    Text(if (isDownloadingAutoApk) "Downloading..." else "Update Now")
                }
            },
            dismissButton = {
                if (!isDownloadingAutoApk) {
                    TextButton(onClick = { showAutoUpdateDialog = false }) {
                        Text("Later")
                    }
                }
            }
        )
    }
}

