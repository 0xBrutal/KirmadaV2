package com.xbrutal.kirmada.ui.more

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.xbrutal.core.Utils.DNSOptions
import com.xbrutal.kirmada.data.db.AppDatabase
import com.xbrutal.kirmada.data.db.HistoryEntity
import com.xbrutal.kirmada.data.preferences.AppColorTheme
import com.xbrutal.kirmada.data.preferences.AppPreferences
import com.xbrutal.kirmada.data.preferences.AppThemeMode
import com.xbrutal.kirmada.data.preferences.StartupTab
import com.xbrutal.kirmada.data.repository.MangaRepository
import com.xbrutal.kirmada.ui.components.KirmadaAnimatedLogo
import com.xbrutal.kirmada.ui.components.ModeSwitcherHeader
import com.xbrutal.kirmada.ui.state.AppState
import com.xbrutal.kirmada.ui.theme.getThemeSeedColor
import com.xbrutal.kirmada.utils.CloudflareTokenManager
import com.xbrutal.kirmada.utils.UpdateCheckResult
import com.xbrutal.kirmada.utils.UpdateInfo
import com.xbrutal.kirmada.utils.UpdateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The four compact groups on the More hub. Each one opens in a bottom sheet. */
private enum class MoreSheet(val title: String, val subtitle: String) {
    SAFETY("Safety & Network", "Privacy switches, DNS and Cloudflare clearance"),
    APPEARANCE("Appearance & Reader", "Theme, startup screen and screen timeout"),
    STORAGE("Storage & Backup", "Cache, download threads and history backup"),
    UPDATES("Updates & About", "App updates, credits and the Kirmada story")
}

private val MoreSheet.icon: ImageVector
    get() = when (this) {
        MoreSheet.SAFETY -> Icons.Default.Shield
        MoreSheet.APPEARANCE -> Icons.Default.Palette
        MoreSheet.STORAGE -> Icons.Default.Folder
        MoreSheet.UPDATES -> Icons.Default.Info
    }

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

@OptIn(ExperimentalMaterial3Api::class)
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
    val haptic = LocalHapticFeedback.current

    var activeSheet by remember { mutableStateOf<MoreSheet?>(null) }

    var showDnsDialog by remember { mutableStateOf(false) }
    var showNsfwConfirmDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showStartupTabDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var showClearCloudflareDialog by remember { mutableStateOf(false) }
    var cacheSizeStr by remember { mutableStateOf(getFormattedCacheSize(context)) }
    var downloadConcurrency by remember { mutableIntStateOf(appPreferences.downloadConcurrency) }
    var versionTapCount by remember { mutableIntStateOf(0) }

    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showGitHubRedirectDialog by remember { mutableStateOf(false) }
    var isDownloadingApk by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var downloadedBytesStr by remember { mutableStateOf("") }

    val currentVersionStr = "Version ${UpdateManager.getAppVersionName(context)}"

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

    val checkForUpdates: () -> Unit = {
        if (!isCheckingUpdate) {
            isCheckingUpdate = true
            coroutineScope.launch {
                val result = UpdateManager.checkForUpdates(context)
                isCheckingUpdate = false
                when (result) {
                    is UpdateCheckResult.UpdateAvailable -> {
                        activeSheet = null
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
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        ModeSwitcherHeader(appState = appState, onOpenSidebar = onOpenSidebar)

        // Compact hub: three quick toggles + a 2x2 menu of grouped controls.
        // Everything else lives in a bottom sheet, so the page never becomes a long list.
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Quick toggles
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickToggleTile(
                        label = "Incognito",
                        icon = Icons.Default.VisibilityOff,
                        checked = appState.isIncognito,
                        modifier = Modifier.weight(1f),
                        onClick = { appState.toggleIncognito() }
                    )
                    QuickToggleTile(
                        label = "Privacy",
                        icon = Icons.Default.Lock,
                        checked = appState.isPrivacyModeEnabled,
                        modifier = Modifier.weight(1f),
                        onClick = { appState.togglePrivacyMode() }
                    )
                    QuickToggleTile(
                        label = "18+ NSFW",
                        icon = Icons.Default.Shield,
                        checked = appState.isNsfwEnabled,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (appState.isNsfwEnabled) {
                                appState.toggleNsfw()
                            } else {
                                showNsfwConfirmDialog = true
                            }
                        }
                    )
                }
            }

            // Menu row 1
            item {
                val dnsShort = when (appState.dnsOption) {
                    DNSOptions.SYSTEM -> "System"
                    DNSOptions.GOOGLE -> "Google"
                    DNSOptions.CLOUDFLARE -> "Cloudflare"
                }
                val themeShort = when (appState.appColorTheme) {
                    AppColorTheme.DYNAMIC -> "Monet"
                    else -> appState.appColorTheme.label
                }
                val modeShort = when (appState.themeMode) {
                    AppThemeMode.SYSTEM -> "System"
                    AppThemeMode.DARK -> "Dark"
                    AppThemeMode.LIGHT -> "Light"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MoreMenuTile(
                        title = "Safety & Network",
                        subtitle = "$dnsShort · 18+ ${if (appState.isNsfwEnabled) "on" else "off"}",
                        icon = Icons.Default.Shield,
                        modifier = Modifier.weight(1f),
                        onClick = { activeSheet = MoreSheet.SAFETY }
                    )
                    MoreMenuTile(
                        title = "Appearance",
                        subtitle = "$modeShort · $themeShort",
                        icon = Icons.Default.Palette,
                        modifier = Modifier.weight(1f),
                        onClick = { activeSheet = MoreSheet.APPEARANCE }
                    )
                }
            }

            // Menu row 2
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MoreMenuTile(
                        title = "Storage & Backup",
                        subtitle = "$cacheSizeStr · ${downloadConcurrency} threads",
                        icon = Icons.Default.Folder,
                        modifier = Modifier.weight(1f),
                        onClick = { activeSheet = MoreSheet.STORAGE }
                    )
                    MoreMenuTile(
                        title = "Updates & About",
                        subtitle = "v${UpdateManager.getAppVersionName(context)} · 0xBrutal",
                        icon = Icons.Default.Info,
                        modifier = Modifier.weight(1f),
                        onClick = { activeSheet = MoreSheet.UPDATES }
                    )
                }
            }
        }
    }

    // ----- Grouped controls, one bottom sheet per tile -----
    activeSheet?.let { sheet ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeSheet = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp)
            ) {
                SheetHeader(icon = sheet.icon, title = sheet.title, subtitle = sheet.subtitle)
                Spacer(modifier = Modifier.height(14.dp))

                SettingSectionCard {
                    when (sheet) {
                        MoreSheet.SAFETY -> {
                            SettingToggleItem(
                                title = "Incognito Mode",
                                subtitle = "Pause saving reading history & progress",
                                icon = Icons.Default.VisibilityOff,
                                checked = appState.isIncognito,
                                onCheckedChange = { appState.toggleIncognito() }
                            )
                            CompactDivider()
                            SettingToggleItem(
                                title = "Privacy Screen Mode",
                                subtitle = "Block screenshots & recents preview",
                                icon = Icons.Default.Lock,
                                checked = appState.isPrivacyModeEnabled,
                                onCheckedChange = { appState.togglePrivacyMode() }
                            )
                            CompactDivider()
                            SettingToggleItem(
                                title = "18+ / NSFW Filter",
                                subtitle = "Show mature content across Home & Browse",
                                icon = Icons.Default.Shield,
                                checked = appState.isNsfwEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) {
                                        activeSheet = null
                                        showNsfwConfirmDialog = true
                                    } else {
                                        appState.toggleNsfw()
                                    }
                                }
                            )
                            CompactDivider()
                            val dnsSubtitle = when (appState.dnsOption) {
                                DNSOptions.SYSTEM -> "System Default DNS"
                                DNSOptions.GOOGLE -> "Google DoH (8.8.8.8)"
                                DNSOptions.CLOUDFLARE -> "Cloudflare DoH (1.1.1.1)"
                            }
                            SettingSimpleItem(
                                title = "DNS over HTTPS / Resolver",
                                subtitle = dnsSubtitle,
                                icon = Icons.Default.Dns,
                                showChevron = true,
                                onClick = {
                                    activeSheet = null
                                    showDnsDialog = true
                                }
                            )
                            CompactDivider()
                            SettingSimpleItem(
                                title = "Reset Cloudflare Clearance",
                                subtitle = "Clear saved cf_clearance & tokens if IP/network changed",
                                icon = Icons.Default.VpnKey,
                                showChevron = true,
                                onClick = {
                                    activeSheet = null
                                    showClearCloudflareDialog = true
                                }
                            )
                        }

                        MoreSheet.APPEARANCE -> {
                            val themeSummary = buildString {
                                append(appState.themeMode.name.lowercase().replaceFirstChar { it.uppercase() })
                                append(" • ")
                                append(appState.appColorTheme.label)
                                if (appState.isOledPureBlackEnabled) append(" • OLED Black")
                            }
                            SettingSimpleItem(
                                title = "App Theme Engine",
                                subtitle = themeSummary,
                                icon = Icons.Default.Palette,
                                showChevron = true,
                                onClick = {
                                    activeSheet = null
                                    showThemeDialog = true
                                }
                            )
                            CompactDivider()
                            val startupTabSummary = "Default launch tab: ${appState.startupTab.name.lowercase().replaceFirstChar { it.uppercase() }}"
                            SettingSimpleItem(
                                title = "Default Startup Screen",
                                subtitle = startupTabSummary,
                                icon = Icons.Default.Home,
                                showChevron = true,
                                onClick = {
                                    activeSheet = null
                                    showStartupTabDialog = true
                                }
                            )
                            CompactDivider()
                            SettingToggleItem(
                                title = "Keep Screen On",
                                subtitle = "Prevent screen timeout while reading manga or webtoons",
                                icon = Icons.Default.DisplaySettings,
                                checked = appState.isKeepScreenOnEnabled,
                                onCheckedChange = { appState.toggleKeepScreenOn() }
                            )
                        }

                        MoreSheet.STORAGE -> {
                            SettingSimpleItem(
                                title = "Clear Image Cache",
                                subtitle = "$cacheSizeStr cached image files • Tap to clean disk space",
                                icon = Icons.Default.Delete,
                                showChevron = true,
                                onClick = {
                                    activeSheet = null
                                    showClearCacheDialog = true
                                }
                            )
                            CompactDivider()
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
                            CompactDivider()
                            SettingSimpleItem(
                                title = "Export History (.json)",
                                subtitle = "Save history backup to a JSON file using SAF",
                                icon = Icons.Default.FileDownload,
                                showChevron = true,
                                onClick = { exportHistoryLauncher.launch("kirmada_history.json") }
                            )
                            CompactDivider()
                            SettingSimpleItem(
                                title = "Import History (.json)",
                                subtitle = "Restore history from a JSON backup file using SAF",
                                icon = Icons.Default.FileUpload,
                                showChevron = true,
                                onClick = { importHistoryLauncher.launch(arrayOf("application/json", "text/*", "*/*")) }
                            )
                            CompactDivider()
                            SettingSimpleItem(
                                title = "Clear Database History",
                                subtitle = "Delete saved reading progress from local database",
                                icon = Icons.Default.CleaningServices,
                                showChevron = true,
                                onClick = {
                                    activeSheet = null
                                    showClearHistoryDialog = true
                                }
                            )
                        }

                        MoreSheet.UPDATES -> {
                            SettingSimpleItem(
                                title = "Check for Updates",
                                subtitle = if (isCheckingUpdate) "Checking GitHub Releases..." else "$currentVersionStr • Tap to check for updates",
                                icon = Icons.Default.SystemUpdate,
                                showChevron = !isCheckingUpdate,
                                onClick = checkForUpdates
                            )
                            CompactDivider()
                            SettingToggleItem(
                                title = "Auto-Check Updates on Launch",
                                subtitle = "Automatically check for new GitHub releases on app startup",
                                icon = Icons.Default.CloudDownload,
                                checked = appState.isAutoCheckUpdatesEnabled,
                                onCheckedChange = { appState.toggleAutoCheckUpdates() }
                            )
                            CompactDivider()
                            SettingSimpleItem(
                                title = "About Kirmada V2",
                                subtitle = "$currentVersionStr • Developed by 0xBrutal",
                                icon = Icons.Default.Info,
                                showChevron = true,
                                onClick = {
                                    activeSheet = null
                                    showGitHubRedirectDialog = true
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // 18+ / NSFW enable confirmation
    if (showNsfwConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showNsfwConfirmDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Enable 18+ / NSFW Content?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Sources with mature content will now appear in Home, Browse and Search. Continue only if you are 18 or older.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNsfwConfirmDialog = false
                        appState.toggleNsfw()
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("I'm 18+ — Unlock", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNsfwConfirmDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Rich About Kirmada & Developer Dialog
    if (showGitHubRedirectDialog) {
        AlertDialog(
            onDismissRequest = { showGitHubRedirectDialog = false },
            title = { Text("About Kirmada V2", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        KirmadaAnimatedLogo(
                            logoSize = 104.dp,
                            onLongPress = { }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Kirmada V2",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "One experience. Multiple possibilities. Built for Android.",
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Developer: ",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "0xBrutal",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "GitHub: https://github.com/0xBrutal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "A high-performance open-source Android reader designed for smooth manga discovery, reading, offline downloads, custom base color themes, and DNS-over-HTTPS privacy.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Open Source (GNU GPL-3.0 License)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    // Easter egg: 7 taps on the version line unlock the hidden Kirmada Ember theme.
                    Text(
                        text = "Version ${UpdateManager.getAppVersionName(context)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                if (appState.isKirmadaThemeUnlocked) {
                                    Toast.makeText(
                                        context,
                                        "Kirmada Ember is already unlocked.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    versionTapCount++
                                    if (versionTapCount >= 7) {
                                        versionTapCount = 0
                                        appState.unlockKirmadaTheme()
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        Toast.makeText(
                                            context,
                                            "Kirmada Ember unlocked — pick it in App Theme Engine.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            },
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
                    Text("Visit GitHub (0xBrutal)")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGitHubRedirectDialog = false }) {
                    Text("Close")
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

    // App Theme & Base Color Dialog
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
                Text("App Theme Engine", fontWeight = FontWeight.Bold)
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
                                .height(40.dp)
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
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "BASE COLOR PALETTE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // The secret Kirmada Ember palette only shows up once unlocked.
                    val visibleColorThemes = AppColorTheme.entries.filter {
                        it != AppColorTheme.KIRMADA || appState.isKirmadaThemeUnlocked
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        visibleColorThemes.take(5).forEach { colorTheme ->
                            ColorSwatchItem(
                                colorTheme = colorTheme,
                                isSelected = appState.appColorTheme == colorTheme,
                                onClick = { appState.updateAppColorTheme(colorTheme) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        visibleColorThemes.drop(5).forEach { colorTheme ->
                            ColorSwatchItem(
                                colorTheme = colorTheme,
                                isSelected = appState.appColorTheme == colorTheme,
                                onClick = { appState.updateAppColorTheme(colorTheme) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = appState.appColorTheme.label,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { appState.toggleDynamicColor() },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dynamic Color (Monet)", fontWeight = FontWeight.SemiBold)
                            Text("Use system wallpaper colors on Android 12+", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = appState.isDynamicColorEnabled, onCheckedChange = { appState.toggleDynamicColor() })
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { appState.toggleOledPureBlack() },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("OLED Pure Black Mode", fontWeight = FontWeight.SemiBold)
                            Text("True black (#000000) for AMOLED dark mode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        CloudflareTokenManager.clearAllTokens()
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


// ---------------------------------------------------------------------------
// Hub building blocks (compact, tile-based)
// ---------------------------------------------------------------------------

@Composable
private fun QuickToggleTile(
    label: String,
    icon: ImageVector,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val container = if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
    val content = if (checked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val badge = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest
    val badgeTint = if (checked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier
            .height(96.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = container,
        contentColor = content
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(badge),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeTint,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Text(
                text = if (checked) "On" else "Off",
                style = MaterialTheme.typography.labelSmall,
                color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MoreMenuTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(124.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SheetHeader(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ColorSwatchItem(
    colorTheme: AppColorTheme,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val color = getThemeSeedColor(colorTheme)
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(color)
            .clickable { onClick() }
            .then(
                if (isSelected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = colorTheme.label,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun SettingSectionCard(
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            content()
        }
    }
}

@Composable
fun CompactDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 14.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
    )
}

@Composable
fun SettingToggleItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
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

@Composable
fun SettingSimpleItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    showChevron: Boolean = false,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp)
            )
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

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
