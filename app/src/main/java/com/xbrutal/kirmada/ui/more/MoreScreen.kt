package com.xbrutal.kirmada.ui.more

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.xbrutal.core.Utils.DNSOptions
import com.xbrutal.kirmada.data.db.AppDatabase
import com.xbrutal.kirmada.data.db.HistoryEntity
import com.xbrutal.kirmada.data.preferences.AppPreferences
import com.xbrutal.kirmada.data.preferences.AppThemeMode
import com.xbrutal.kirmada.data.preferences.ReaderOrientation
import com.xbrutal.kirmada.data.preferences.StartupTab
import com.xbrutal.kirmada.data.repository.MangaRepository
import com.xbrutal.kirmada.ui.components.ModeSwitcherHeader
import com.xbrutal.kirmada.ui.reader.ReaderMode
import com.xbrutal.kirmada.ui.state.AppState
import com.xbrutal.kirmada.utils.UpdateCheckResult
import com.xbrutal.kirmada.utils.UpdateInfo
import com.xbrutal.kirmada.utils.UpdateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun getFormattedCacheSize(context: Context): String {
    val dir = context.cacheDir.resolve("image_cache")
    if (!dir.exists()) return "0 B"
    var size = 0L
    dir.walkTopDown().forEach { file ->
        if (file.isFile) size += file.length()
    }
    return when {
        size >= 1024 * 1024 * 1024 -> "%.1f GB".format(size / (1024f * 1024f * 1024f))
        size >= 1024 * 1024 -> "%.1f MB".format(size / (1024f * 1024f))
        size >= 1024 -> "%.1f KB".format(size / 1024f)
        else -> "$size B"
    }
}

private fun clearDiskImageCache(context: Context) {
    val dir = context.cacheDir.resolve("image_cache")
    if (dir.exists()) {
        dir.deleteRecursively()
    }
}

@Composable
fun MoreScreen(
    appState: AppState,
    onOpenSidebar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appPreferences = remember(context) { AppPreferences(context) }
    val repository = remember(context) { MangaRepository(AppDatabase.getInstance(context)) }
    val coroutineScope = rememberCoroutineScope()

    var showDnsDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showStartupTabDialog by remember { mutableStateOf(false) }
    var showOrientationDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var showClearCloudflareDialog by remember { mutableStateOf(false) }
    var showReaderModeDialog by remember { mutableStateOf(false) }
    var currentReaderMode by remember { mutableStateOf(appPreferences.defaultReaderMode) }
    var cacheSizeStr by remember { mutableStateOf(getFormattedCacheSize(context)) }
    var downloadConcurrency by remember { mutableIntStateOf(appPreferences.downloadConcurrency) }

    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showGitHubRedirectDialog by remember { mutableStateOf(false) }
    var isDownloadingApk by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var downloadedBytesStr by remember { mutableStateOf("") }

    val exportHistoryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val cursor = context.contentResolver.query(
                        uri,
                        arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                        null,
                        null,
                        null
                    )
                    var displayName: String? = null
                    cursor?.use {
                        if (it.moveToFirst()) {
                            displayName = it.getString(0)
                        }
                    }
                    if (displayName != null && !displayName.endsWith(".json", ignoreCase = true)) {
                        try {
                            android.provider.DocumentsContract.renameDocument(
                                context.contentResolver,
                                uri,
                                "$displayName.json"
                            )
                        } catch (_: Exception) {}
                    }

                    val historyList = repository.exportHistorySnapshot()
                    val jsonString = Gson().toJson(historyList)
                    context.contentResolver.openOutputStream(uri, "rwt")?.use { outputStream ->
                        outputStream.write(jsonString.toByteArray(Charsets.UTF_8))
                    }
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Exported ${historyList.size} history records!", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Failed to export history: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    val importHistoryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val jsonText = context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        inputStream.bufferedReader(Charsets.UTF_8).readText()
                    }
                    if (!jsonText.isNullOrBlank()) {
                        val type = object : TypeToken<List<HistoryEntity>>() {}.type
                        val restoredList: List<HistoryEntity> = Gson().fromJson(jsonText, type)
                        repository.restoreHistoryList(restoredList)
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Restored ${restoredList.size} history records!", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Failed to import history: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        ModeSwitcherHeader(appState = appState, onOpenSidebar = onOpenSidebar)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
        ) {
            item {
                Text(
                    text = "SAFETY & NETWORK",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                SettingToggleItem(
                    title = "Incognito Mode",
                    subtitle = "Pause saving reading history and progress",
                    icon = Icons.Default.VisibilityOff,
                    checked = appState.isIncognito,
                    onCheckedChange = { appState.toggleIncognito() }
                )

                SettingToggleItem(
                    title = "Privacy Mode (Secure Screen)",
                    subtitle = "Block screenshots, screen recording, and recents preview",
                    icon = Icons.Default.Lock,
                    checked = appState.isPrivacyModeEnabled,
                    onCheckedChange = { appState.togglePrivacyMode() }
                )

                SettingToggleItem(
                    title = "18+ / NSFW Content Filter",
                    subtitle = "Filter mature content across Home & Browse",
                    icon = Icons.Default.Shield,
                    checked = appState.isNsfwEnabled,
                    onCheckedChange = { appState.toggleNsfw() }
                )

                val dnsSubtitle = when (appState.dnsOption) {
                    DNSOptions.SYSTEM -> "System Default DNS"
                    DNSOptions.GOOGLE -> "Google DNS over HTTPS (8.8.8.8)"
                    DNSOptions.CLOUDFLARE -> "Cloudflare DNS over HTTPS (1.1.1.1)"
                }

                SettingSimpleItem(
                    title = "DNS over HTTPS / Resolver",
                    subtitle = dnsSubtitle,
                    icon = Icons.Default.Dns,
                    onClick = { showDnsDialog = true }
                )

                SettingSimpleItem(
                    title = "Reset Cloudflare Clearance & Tokens",
                    subtitle = "Clears saved cf_clearance cookies & session tokens across all sources. Use if network/IP changed.",
                    icon = Icons.Default.VpnKey,
                    onClick = { showClearCloudflareDialog = true }
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
            }

            item {
                Text(
                    text = "APPEARANCE & READER",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                val themeSummary = buildString {
                    append(appState.themeMode.name.lowercase().replaceFirstChar { it.uppercase() })
                    if (appState.isDynamicColorEnabled) append(" • Dynamic Color")
                    if (appState.isOledPureBlackEnabled) append(" • OLED Pure Black")
                }

                SettingSimpleItem(
                    title = "App Theme Engine",
                    subtitle = themeSummary,
                    icon = Icons.Default.Palette,
                    onClick = { showThemeDialog = true }
                )

                val startupTabSummary = "Default launch tab: ${appState.startupTab.name.lowercase().replaceFirstChar { it.uppercase() }}"
                SettingSimpleItem(
                    title = "Default Startup Screen",
                    subtitle = startupTabSummary,
                    icon = Icons.Default.Home,
                    onClick = { showStartupTabDialog = true }
                )

                val readerModeSubtitle = when (currentReaderMode) {
                    ReaderMode.HORIZONTAL_PAGER -> "Horizontal Pager / Single Page Swipe Mode"
                    ReaderMode.WEBTOON_VERTICAL -> "Vertical Scroll / Webtoon Continuous Mode"
                    ReaderMode.NOVEL_TEXT -> "Novel / Clean Text Mode"
                }

                SettingSimpleItem(
                    title = "Reader Reading Mode",
                    subtitle = readerModeSubtitle,
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    onClick = { showReaderModeDialog = true }
                )

                val orientationSummary = "Lock orientation: ${appState.readerOrientation.name.lowercase().replaceFirstChar { it.uppercase() }}"
                SettingSimpleItem(
                    title = "Reader Screen Orientation",
                    subtitle = orientationSummary,
                    icon = Icons.Default.ScreenRotation,
                    onClick = { showOrientationDialog = true }
                )

                SettingToggleItem(
                    title = "Keep Screen On",
                    subtitle = "Prevent screen timeout while reading manga or webtoons",
                    icon = Icons.Default.DisplaySettings,
                    checked = appState.isKeepScreenOnEnabled,
                    onCheckedChange = { appState.toggleKeepScreenOn() }
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
            }

            item {
                Text(
                    text = "STORAGE & ABOUT",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                SettingSimpleItem(
                    title = "Clear Image Cache",
                    subtitle = "$cacheSizeStr cached image files • Tap to clean disk space",
                    icon = Icons.Default.Delete,
                    onClick = { showClearCacheDialog = true }
                )

                val concurrencyOptions = remember { listOf(2, 5, 10, 20) }
                val currentIndex = concurrencyOptions.indexOf(downloadConcurrency).let { if (it >= 0) it else 1 }

                SettingSliderItem(
                    title = "Page Download Concurrency",
                    subtitle = "$downloadConcurrency parallel page request(s)",
                    icon = Icons.Default.CloudDownload,
                    value = currentIndex.toFloat(),
                    valueRange = 0f..3f,
                    steps = 2,
                    onValueChange = { newValue ->
                        val index = kotlin.math.round(newValue).toInt().coerceIn(0, 3)
                        val selectedVal = concurrencyOptions[index]
                        downloadConcurrency = selectedVal
                        appPreferences.downloadConcurrency = selectedVal
                    }
                )

                SettingSimpleItem(
                    title = "Export History (.json)",
                    subtitle = "Save history backup to a JSON file using SAF",
                    icon = Icons.Default.FileDownload,
                    onClick = { exportHistoryLauncher.launch("kirmada_history.json") }
                )

                SettingSimpleItem(
                    title = "Import History (.json)",
                    subtitle = "Restore history from a JSON backup file using SAF",
                    icon = Icons.Default.FileUpload,
                    onClick = { importHistoryLauncher.launch(arrayOf("application/json", "text/*", "*/*")) }
                )

                SettingSimpleItem(
                    title = "Clear Database History",
                    subtitle = "Delete saved reading progress from local database",
                    icon = Icons.Default.CleaningServices,
                    onClick = { showClearHistoryDialog = true }
                )

                val currentVersionStr = "Version ${UpdateManager.getAppVersionName(context)}"

                SettingSimpleItem(
                    title = "Check for Updates",
                    subtitle = if (isCheckingUpdate) "Checking GitHub Releases..." else "$currentVersionStr • Tap to check for updates",
                    icon = Icons.Default.SystemUpdate,
                    onClick = {
                        if (isCheckingUpdate) return@SettingSimpleItem
                        isCheckingUpdate = true
                        coroutineScope.launch {
                            val result = UpdateManager.checkForUpdates(context)
                            isCheckingUpdate = false
                            when (result) {
                                is UpdateCheckResult.UpdateAvailable -> {
                                    updateInfo = result.updateInfo
                                    showUpdateDialog = true
                                }
                                is UpdateCheckResult.UpToDate -> {
                                    Toast.makeText(context, "Kirmada is up to date! (v${result.currentVersion})", Toast.LENGTH_SHORT).show()
                                }
                                is UpdateCheckResult.Error -> {
                                    Toast.makeText(context, result.userMessage, Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                )

                SettingToggleItem(
                    title = "Auto-Check Updates on Launch",
                    subtitle = "Automatically check for new GitHub releases on app startup",
                    icon = Icons.Default.CloudDownload,
                    checked = appState.isAutoCheckUpdatesEnabled,
                    onCheckedChange = { appState.toggleAutoCheckUpdates() }
                )

                SettingSimpleItem(
                    title = "About Kirmada",
                    subtitle = "$currentVersionStr • Built with Material 3 & Jetpack Compose",
                    icon = Icons.Default.Info,
                    onClick = { showGitHubRedirectDialog = true }
                )
            }
        }
    }

    // GitHub Redirection Dialog
    if (showGitHubRedirectDialog) {
        AlertDialog(
            onDismissRequest = { showGitHubRedirectDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Visit Kirmada on GitHub?", fontWeight = FontWeight.Bold) },
            text = { Text("Would you like to open https://github.com/0xBrutal/KirmadaV2 in your web browser?") },
            confirmButton = {
                Button(
                    onClick = {
                        showGitHubRedirectDialog = false
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/0xBrutal/KirmadaV2")).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }
                ) {
                    Text("Open GitHub")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGitHubRedirectDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Update Available Dialog
    if (showUpdateDialog && updateInfo != null) {
        val release = updateInfo!!
        AlertDialog(
            onDismissRequest = {
                if (!isDownloadingApk) showUpdateDialog = false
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
                    if (isDownloadingApk) {
                        Spacer(modifier = Modifier.height(16.dp))
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Downloading update... ${(downloadProgress * 100).toInt()}% ($downloadedBytesStr)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isDownloadingApk,
                    onClick = {
                        isDownloadingApk = true
                        coroutineScope.launch {
                            val apkFile = UpdateManager.downloadApk(
                                context,
                                release.downloadUrl,
                                release.versionName,
                                release.fileSize
                            ) { progress, downloadedBytes, totalBytes ->
                                downloadProgress = progress
                                val downMb = "%.1f".format(downloadedBytes / (1024f * 1024f))
                                val totalMb = "%.1f".format(totalBytes / (1024f * 1024f))
                                downloadedBytesStr = "$downMb MB / $totalMb MB"
                            }
                            isDownloadingApk = false
                            if (apkFile != null) {
                                showUpdateDialog = false
                                UpdateManager.installApk(context, apkFile)
                            } else {
                                Toast.makeText(context, "Failed to download update APK", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                ) {
                    Text(if (isDownloadingApk) "Downloading..." else "Update Now")
                }
            },
            dismissButton = {
                if (!isDownloadingApk) {
                    TextButton(onClick = { showUpdateDialog = false }) {
                        Text("Later")
                    }
                }
            }
        )
    }

    // App Theme Dialog
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text("App Theme Settings", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "THEME MODE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    AppThemeMode.entries.forEach { mode ->
                        val label = when (mode) {
                            AppThemeMode.SYSTEM -> "System Default"
                            AppThemeMode.DARK -> "Force Dark Theme"
                            AppThemeMode.LIGHT -> "Force Light Theme"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .selectable(
                                    selected = appState.themeMode == mode,
                                    onClick = { appState.updateThemeMode(mode) },
                                    role = Role.RadioButton
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = appState.themeMode == mode, onClick = null)
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(start = 10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { appState.toggleDynamicColor() },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dynamic Color (Material You)", fontWeight = FontWeight.SemiBold)
                            Text("Use Monet wallpapers palette on Android 12+", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = appState.isDynamicColorEnabled, onCheckedChange = { appState.toggleDynamicColor() })
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { appState.toggleOledPureBlack() },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("OLED Pure Black Mode", fontWeight = FontWeight.SemiBold)
                            Text("Use true black (#000000) for AMOLED screens in dark mode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = appState.isOledPureBlackEnabled, onCheckedChange = { appState.toggleOledPureBlack() })
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Done")
                }
            }
        )
    }

    // Startup Tab Dialog
    if (showStartupTabDialog) {
        AlertDialog(
            onDismissRequest = { showStartupTabDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Default Startup Screen", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth().selectableGroup()) {
                    StartupTab.entries.forEach { tab ->
                        val label = when (tab) {
                            StartupTab.HOME -> "Home Tab"
                            StartupTab.BROWSE -> "Browse Tab"
                            StartupTab.DOWNLOADS -> "Downloads Tab"
                        }
                        val isSelected = appState.startupTab == tab
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .selectable(
                                    selected = isSelected,
                                    onClick = {
                                        appState.updateStartupTab(tab)
                                        showStartupTabDialog = false
                                    },
                                    role = Role.RadioButton
                                )
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = isSelected, onClick = null)
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStartupTabDialog = false }) { Text("Close") }
            }
        )
    }

    // Reader Orientation Dialog
    if (showOrientationDialog) {
        AlertDialog(
            onDismissRequest = { showOrientationDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.ScreenRotation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Reader Screen Orientation", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth().selectableGroup()) {
                    ReaderOrientation.entries.forEach { orientation ->
                        val label = when (orientation) {
                            ReaderOrientation.SYSTEM -> "System Sensor (Auto-rotate)"
                            ReaderOrientation.PORTRAIT -> "Force Portrait"
                            ReaderOrientation.LANDSCAPE -> "Force Landscape"
                        }
                        val isSelected = appState.readerOrientation == orientation
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .selectable(
                                    selected = isSelected,
                                    onClick = {
                                        appState.updateReaderOrientation(orientation)
                                        showOrientationDialog = false
                                    },
                                    role = Role.RadioButton
                                )
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = isSelected, onClick = null)
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOrientationDialog = false }) { Text("Close") }
            }
        )
    }

    // Clear Cache Dialog
    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Clear Image Disk Cache?", fontWeight = FontWeight.Bold) },
            text = { Text("This will delete $cacheSizeStr of cached image files from disk. Your reading progress and history will not be affected.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        coroutineScope.launch(Dispatchers.IO) {
                            clearDiskImageCache(context)
                            val newSize = getFormattedCacheSize(context)
                            withContext(Dispatchers.Main) {
                                cacheSizeStr = newSize
                                Toast.makeText(context, "Image cache cleared!", Toast.LENGTH_SHORT).show()
                            }
                        }
                        showClearCacheDialog = false
                    }
                ) {
                    Text("Clear Cache", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Clear History Dialog
    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.CleaningServices,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text("Clear Reading History?", fontWeight = FontWeight.Bold)
            },
            text = {
                Text("This will delete all saved reading history records from your local database.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        coroutineScope.launch {
                            repository.clearHistory()
                        }
                        showClearHistoryDialog = false
                    }
                ) {
                    Text("Clear All", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // DNS Selection Dialog
    if (showDnsDialog) {
        AlertDialog(
            onDismissRequest = { showDnsDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Dns,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Select DNS Resolver",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup()
                ) {
                    DNSOptions.entries.forEach { option ->
                        val optionText = when (option) {
                            DNSOptions.SYSTEM -> "System Default"
                            DNSOptions.GOOGLE -> "Google DoH (8.8.8.8)"
                            DNSOptions.CLOUDFLARE -> "Cloudflare DoH (1.1.1.1)"
                        }

                        val isSelected = appState.dnsOption == option

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .selectable(
                                    selected = isSelected,
                                    onClick = {
                                        appState.updateDnsOption(option)
                                        showDnsDialog = false
                                    },
                                    role = Role.RadioButton
                                )
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = null
                            )
                            Text(
                                text = optionText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDnsDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // Reader Mode Selection Dialog
    if (showReaderModeDialog) {
        AlertDialog(
            onDismissRequest = { showReaderModeDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Select Default Reading Mode",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup()
                ) {
                    ReaderMode.entries.forEach { mode ->
                        val optionText = when (mode) {
                            ReaderMode.HORIZONTAL_PAGER -> "Manga (Horizontal Pager)"
                            ReaderMode.WEBTOON_VERTICAL -> "Webtoon (Vertical Scroll)"
                            ReaderMode.NOVEL_TEXT -> "Novel (Clean Text)"
                        }

                        val isSelected = currentReaderMode == mode

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .selectable(
                                    selected = isSelected,
                                    onClick = {
                                        appPreferences.defaultReaderMode = mode
                                        currentReaderMode = mode
                                        showReaderModeDialog = false
                                    },
                                    role = Role.RadioButton
                                )
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = null
                            )
                            Text(
                                text = optionText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReaderModeDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // Clear Cloudflare Clearance & Tokens Dialog
    if (showClearCloudflareDialog) {
        AlertDialog(
            onDismissRequest = { showClearCloudflareDialog = false },
            icon = { Icon(Icons.Default.VpnKey, contentDescription = "Reset Cloudflare") },
            title = { Text("Reset Cloudflare Clearance & Tokens?", fontWeight = FontWeight.Bold) },
            text = { Text("This will clear all stored cf_clearance cookies across all sources. Use this if you changed networks (Wi-Fi/Cellular/VPN) and a source is failing to load.") },
            confirmButton = {
                Button(
                    onClick = {
                        val cookieManager = CookieManager.getInstance()
                        cookieManager.removeAllCookies(null)
                        cookieManager.flush()
                        Toast.makeText(context, "Cloudflare clearance reset!", Toast.LENGTH_SHORT).show()
                        showClearCloudflareDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Reset All", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCloudflareDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun SettingToggleItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
fun SettingSimpleItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit = {}
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SettingSliderItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                steps = steps,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            )
        }
    }
}


