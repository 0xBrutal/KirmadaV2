package com.xbrutal.kirmada.ui.more

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.xbrutal.kirmada.data.repository.MangaRepository
import com.xbrutal.kirmada.ui.components.ModeSwitcherHeader
import com.xbrutal.kirmada.ui.reader.ReaderMode
import com.xbrutal.kirmada.ui.state.AppState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showReaderModeDialog by remember { mutableStateOf(false) }
    var currentReaderMode by remember { mutableStateOf(appPreferences.defaultReaderMode) }

    val exportHistoryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val historyList = repository.exportHistorySnapshot()
                    val jsonString = Gson().toJson(historyList)
                    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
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

                SettingSimpleItem(
                    title = "App Theme",
                    subtitle = "Strictly Material 3 (System Dynamic Color)",
                    icon = Icons.Default.Palette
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
                    title = "Clear Cache & History",
                    subtitle = "Free memory and delete cached reading history",
                    icon = Icons.Default.CleaningServices,
                    onClick = { showClearHistoryDialog = true }
                )

                SettingSimpleItem(
                    title = "About Kirmada",
                    subtitle = "Version 1.0 • Built with Material 3 & Jetpack Compose",
                    icon = Icons.Default.Info
                )
            }
        }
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
