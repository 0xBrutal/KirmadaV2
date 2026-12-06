package com.xbrutal.kirmada.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class NovelThemePreset(
    val backgroundColor: androidx.compose.ui.graphics.Color,
    val textColor: androidx.compose.ui.graphics.Color
) {
    LIGHT(androidx.compose.ui.graphics.Color(0xFFFFFFFF), androidx.compose.ui.graphics.Color(0xFF1C1B20)),
    SEPIA(androidx.compose.ui.graphics.Color(0xFFF4ECD8), androidx.compose.ui.graphics.Color(0xFF5F4B32)),
    DARK(androidx.compose.ui.graphics.Color(0xFF1E1E1E), androidx.compose.ui.graphics.Color(0xFFE0E0E0)),
    NIGHT(androidx.compose.ui.graphics.Color(0xFF000000), androidx.compose.ui.graphics.Color(0xFFD4D4D4))
}

@Composable
fun NovelReaderView(
    modifier: Modifier = Modifier,
    novelText: String,
    fontSizeSp: Float = 16f,
    lineHeightSp: Float = 24f,
    themePreset: NovelThemePreset = NovelThemePreset.SEPIA,
    onTap: () -> Unit
) {
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(themePreset.backgroundColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onTap() }
    ) {
        SelectionContainer {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp, vertical = 80.dp)
            ) {
                Text(
                    text = novelText,
                    fontSize = fontSizeSp.sp,
                    lineHeight = lineHeightSp.sp,
                    color = themePreset.textColor,
                    fontFamily = FontFamily.Serif
                )
            }
        }
    }
}