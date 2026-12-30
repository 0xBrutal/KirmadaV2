package com.xbrutal.kirmada.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.xbrutal.kirmada.data.preferences.AppColorTheme
import com.xbrutal.kirmada.data.preferences.AppThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = primaryDark,
    onPrimary = onPrimaryDark,
    primaryContainer = primaryContainerDark,
    onPrimaryContainer = onPrimaryContainerDark,
    secondary = secondaryDark,
    onSecondary = onSecondaryDark,
    secondaryContainer = secondaryContainerDark,
    onSecondaryContainer = onSecondaryContainerDark,
    tertiary = tertiaryDark,
    onTertiary = onTertiaryDark,
    tertiaryContainer = tertiaryContainerDark,
    onTertiaryContainer = onTertiaryContainerDark,
    error = errorDark,
    onError = onErrorDark,
    errorContainer = errorContainerDark,
    onErrorContainer = onErrorContainerDark,
    background = backgroundDark,
    onBackground = onBackgroundDark,
    surface = surfaceDark,
    onSurface = onSurfaceDark,
    surfaceVariant = surfaceVariantDark,
    onSurfaceVariant = onSurfaceVariantDark,
    outline = outlineDark,
    outlineVariant = outlineVariantDark,
    scrim = scrimDark,
    inverseSurface = inverseSurfaceDark,
    inverseOnSurface = inverseOnSurfaceDark,
    inversePrimary = inversePrimaryDark,
    surfaceContainer = surfaceContainerDark,
    surfaceContainerHigh = surfaceContainerHighDark,
    surfaceContainerHighest = surfaceContainerHighestDark,
    surfaceContainerLow = surfaceContainerLowDark,
    surfaceContainerLowest = surfaceContainerLowestDark
)

private val LightColorScheme = lightColorScheme(
    primary = primaryLight,
    onPrimary = onPrimaryLight,
    primaryContainer = primaryContainerLight,
    onPrimaryContainer = onPrimaryContainerLight,
    secondary = secondaryLight,
    onSecondary = onSecondaryLight,
    secondaryContainer = secondaryContainerLight,
    onSecondaryContainer = onSecondaryContainerLight,
    tertiary = tertiaryLight,
    onTertiary = onTertiaryLight,
    tertiaryContainer = tertiaryContainerLight,
    onTertiaryContainer = onTertiaryContainerLight,
    error = errorLight,
    onError = onErrorLight,
    errorContainer = errorContainerLight,
    onErrorContainer = onErrorContainerLight,
    background = backgroundLight,
    onBackground = onBackgroundLight,
    surface = surfaceLight,
    onSurface = onSurfaceLight,
    surfaceVariant = surfaceVariantLight,
    onSurfaceVariant = onSurfaceVariantLight,
    outline = outlineLight,
    outlineVariant = outlineVariantLight,
    scrim = scrimLight,
    inverseSurface = inverseSurfaceLight,
    inverseOnSurface = inverseOnSurfaceLight,
    inversePrimary = inversePrimaryLight,
    surfaceContainer = surfaceContainerLight,
    surfaceContainerHigh = surfaceContainerHighLight,
    surfaceContainerHighest = surfaceContainerHighestLight,
    surfaceContainerLow = surfaceContainerLowLight,
    surfaceContainerLowest = surfaceContainerLowestLight
)

fun getThemeSeedColor(theme: AppColorTheme): Color {
    return when (theme) {
        AppColorTheme.DYNAMIC -> Color(0xFF6750A4)
        AppColorTheme.PURPLE -> Color(0xFF6750A4)
        AppColorTheme.BLUE -> Color(0xFF0061A4)
        AppColorTheme.GREEN -> Color(0xFF2E6B38)
        AppColorTheme.RED -> Color(0xFFB3261E)
        AppColorTheme.ORANGE -> Color(0xFF924B00)
        AppColorTheme.TEAL -> Color(0xFF006A6A)
        AppColorTheme.PINK -> Color(0xFF9B2562)
        AppColorTheme.AMBER -> Color(0xFF7B5800)
        AppColorTheme.KIRMADA -> Color(0xFFFF5A1F)
    }
}

@Composable
fun KirmadaTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    colorTheme: AppColorTheme = AppColorTheme.DYNAMIC,
    dynamicColor: Boolean = true,
    oledPureBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
    }

    val context = LocalContext.current
    val baseColorScheme = when {
        colorTheme == AppColorTheme.DYNAMIC && dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> {
            val isDark = darkTheme
            when (colorTheme) {
                AppColorTheme.DYNAMIC, AppColorTheme.PURPLE -> if (isDark) DarkColorScheme else LightColorScheme
                AppColorTheme.BLUE -> if (isDark) {
                    DarkColorScheme.copy(
                        primary = Color(0xFF9ECAFF),
                        onPrimary = Color(0xFF003258),
                        primaryContainer = Color(0xFF00497D),
                        onPrimaryContainer = Color(0xFFD1E4FF),
                        inversePrimary = Color(0xFF0061A4)
                    )
                } else {
                    LightColorScheme.copy(
                        primary = Color(0xFF0061A4),
                        primaryContainer = Color(0xFFD1E4FF),
                        onPrimaryContainer = Color(0xFF001D36),
                        inversePrimary = Color(0xFF9ECAFF)
                    )
                }
                AppColorTheme.GREEN -> if (isDark) {
                    DarkColorScheme.copy(
                        primary = Color(0xFF95D698),
                        onPrimary = Color(0xFF003913),
                        primaryContainer = Color(0xFF135323),
                        onPrimaryContainer = Color(0xFFB6F3B2),
                        inversePrimary = Color(0xFF2E6B38)
                    )
                } else {
                    LightColorScheme.copy(
                        primary = Color(0xFF2E6B38),
                        primaryContainer = Color(0xFFB6F3B2),
                        onPrimaryContainer = Color(0xFF002209),
                        inversePrimary = Color(0xFF95D698)
                    )
                }
                AppColorTheme.RED -> if (isDark) {
                    DarkColorScheme.copy(
                        primary = Color(0xFFF2B8B5),
                        onPrimary = Color(0xFF601410),
                        primaryContainer = Color(0xFF8C1D18),
                        onPrimaryContainer = Color(0xFFF9DEDC),
                        inversePrimary = Color(0xFFB3261E)
                    )
                } else {
                    LightColorScheme.copy(
                        primary = Color(0xFFB3261E),
                        primaryContainer = Color(0xFFF9DEDC),
                        onPrimaryContainer = Color(0xFF410E0B),
                        inversePrimary = Color(0xFFF2B8B5)
                    )
                }
                AppColorTheme.ORANGE -> if (isDark) {
                    DarkColorScheme.copy(
                        primary = Color(0xFFFFB584),
                        onPrimary = Color(0xFF4E2600),
                        primaryContainer = Color(0xFF723600),
                        onPrimaryContainer = Color(0xFFFFDCC9),
                        inversePrimary = Color(0xFF924B00)
                    )
                } else {
                    LightColorScheme.copy(
                        primary = Color(0xFF924B00),
                        primaryContainer = Color(0xFFFFDCC9),
                        onPrimaryContainer = Color(0xFF301400),
                        inversePrimary = Color(0xFFFFB584)
                    )
                }
                AppColorTheme.TEAL -> if (isDark) {
                    DarkColorScheme.copy(
                        primary = Color(0xFF80D5D4),
                        onPrimary = Color(0xFF003737),
                        primaryContainer = Color(0xFF004F4F),
                        onPrimaryContainer = Color(0xFF9CF1F0),
                        inversePrimary = Color(0xFF006A6A)
                    )
                } else {
                    LightColorScheme.copy(
                        primary = Color(0xFF006A6A),
                        primaryContainer = Color(0xFF9CF1F0),
                        onPrimaryContainer = Color(0xFF002020),
                        inversePrimary = Color(0xFF80D5D4)
                    )
                }
                AppColorTheme.PINK -> if (isDark) {
                    DarkColorScheme.copy(
                        primary = Color(0xFFFFB0CD),
                        onPrimary = Color(0xFF5E0038),
                        primaryContainer = Color(0xFF7D064A),
                        onPrimaryContainer = Color(0xFFFFD8E4),
                        inversePrimary = Color(0xFF9B2562)
                    )
                } else {
                    LightColorScheme.copy(
                        primary = Color(0xFF9B2562),
                        primaryContainer = Color(0xFFFFD8E4),
                        onPrimaryContainer = Color(0xFF3E0023),
                        inversePrimary = Color(0xFFFFB0CD)
                    )
                }
                AppColorTheme.AMBER -> if (isDark) {
                    DarkColorScheme.copy(
                        primary = Color(0xFFF8BD3C),
                        onPrimary = Color(0xFF412D00),
                        primaryContainer = Color(0xFF5D4200),
                        onPrimaryContainer = Color(0xFFFFDF9E),
                        inversePrimary = Color(0xFF7B5800)
                    )
                } else {
                    LightColorScheme.copy(
                        primary = Color(0xFF7B5800),
                        primaryContainer = Color(0xFFFFDF9E),
                        onPrimaryContainer = Color(0xFF271900),
                        inversePrimary = Color(0xFFF8BD3C)
                    )
                }
                // Secret theme: ink + ember, matching the Kirmada icon.
                AppColorTheme.KIRMADA -> if (isDark) {
                    DarkColorScheme.copy(
                        primary = Color(0xFFFF9B4D),
                        onPrimary = Color(0xFF3A1400),
                        primaryContainer = Color(0xFF5C2500),
                        onPrimaryContainer = Color(0xFFFFDCC4),
                        secondary = Color(0xFFD9C2E8),
                        onSecondary = Color(0xFF3B2846),
                        secondaryContainer = Color(0xFF533C62),
                        onSecondaryContainer = Color(0xFFF2DAFF),
                        tertiary = Color(0xFFFFB4A8),
                        onTertiary = Color(0xFF62110A),
                        tertiaryContainer = Color(0xFF8A2A1E),
                        onTertiaryContainer = Color(0xFFFFDAD4),
                        inversePrimary = Color(0xFFB5450A)
                    )
                } else {
                    LightColorScheme.copy(
                        primary = Color(0xFFA83A0C),
                        onPrimary = Color(0xFFFFFFFF),
                        primaryContainer = Color(0xFFFFDBC8),
                        onPrimaryContainer = Color(0xFF3A1200),
                        secondary = Color(0xFF6E5773),
                        onSecondary = Color(0xFFFFFFFF),
                        secondaryContainer = Color(0xFFF6DDF8),
                        onSecondaryContainer = Color(0xFF28132D),
                        tertiary = Color(0xFF8F4A3C),
                        onTertiary = Color(0xFFFFFFFF),
                        tertiaryContainer = Color(0xFFFFDAD2),
                        onTertiaryContainer = Color(0xFF3B0A02),
                        inversePrimary = Color(0xFFFFB68F)
                    )
                }
            }
        }
    }

    val finalColorScheme = if (darkTheme && oledPureBlack) {
        baseColorScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainer = Color(0xFF0F0F0F),
            surfaceContainerLow = Color(0xFF080808),
            surfaceContainerLowest = Color.Black,
            surfaceContainerHigh = Color(0xFF181818),
            surfaceContainerHighest = Color(0xFF222222)
        )
    } else {
        baseColorScheme
    }

    MaterialTheme(
        colorScheme = finalColorScheme,
        typography = Typography,
        content = content
    )
}

