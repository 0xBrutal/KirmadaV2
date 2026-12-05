package com.xbrutal.kirmada.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class MainDestination(
    val label: String,
    val icon: ImageVector
) {
    HOME("Home", Icons.Default.History),
    BROWSE("Browse", Icons.Default.Explore),
    DOWNLOADS("Downloads", Icons.Default.Download),
    MORE("More", Icons.Default.Settings)
}
