package com.xbrutal.kirmada.data.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.xbrutal.core.Manga.MangaSources
import com.xbrutal.core.Utils.DNSOptions
import com.xbrutal.kirmada.ui.state.ContentMode

enum class ReadingDirection {
    LEFT_TO_RIGHT, // LHS
    RIGHT_TO_LEFT  // RHS
}

enum class AppThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

enum class AppColorTheme(val label: String) {
    DYNAMIC("Dynamic (Monet)"),
    PURPLE("Kirmada Purple"),
    BLUE("Ocean Sapphire"),
    GREEN("Forest Emerald"),
    RED("Crimson Rose"),
    ORANGE("Sunset Amber"),
    TEAL("Midnight Cyan"),
    PINK("Sakura Pink"),
    AMBER("Golden Sun"),
    KIRMADA("Kirmada Ember") // secret: unlocked by tapping the version 7 times in About
}

enum class ReaderOrientation {
    SYSTEM,
    PORTRAIT,
    LANDSCAPE
}

enum class StartupTab {
    HOME,
    BROWSE,
    DOWNLOADS
}

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("kirmada_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_INCOGNITO = "key_incognito"
        private const val KEY_NSFW = "key_nsfw"
        private const val KEY_CONTENT_MODE = "key_content_mode"
        private const val KEY_SOURCE = "key_source"
        private const val KEY_DNS_OPTION = "key_dns_option"
        private const val KEY_READING_DIRECTION = "key_reading_direction"
        private const val KEY_PRIVACY_MODE = "key_privacy_mode"
        private const val KEY_THEME_MODE = "key_theme_mode"
        private const val KEY_COLOR_THEME = "key_color_theme"
        private const val KEY_DYNAMIC_COLOR = "key_dynamic_color"
        private const val KEY_OLED_PURE_BLACK = "key_oled_pure_black"
        private const val KEY_READER_ORIENTATION = "key_reader_orientation"
        private const val KEY_STARTUP_TAB = "key_startup_tab"
        private const val KEY_KEEP_SCREEN_ON = "key_keep_screen_on"
        private const val KEY_AUTO_CHECK_UPDATES = "key_auto_check_updates"
        private const val KEY_DOWNLOAD_CONCURRENCY = "key_download_concurrency"
        private const val KEY_KIRMADA_THEME_UNLOCKED = "key_kirmada_theme_unlocked"
    }

    var isIncognito: Boolean
        get() = prefs.getBoolean(KEY_INCOGNITO, false)
        set(value) = prefs.edit { putBoolean(KEY_INCOGNITO, value) }

    var isNsfwEnabled: Boolean
        get() = prefs.getBoolean(KEY_NSFW, false)
        set(value) = prefs.edit { putBoolean(KEY_NSFW, value) }

    var contentMode: ContentMode
        get() {
            val name = prefs.getString(KEY_CONTENT_MODE, ContentMode.READING.name)
            return try {
                ContentMode.valueOf(name ?: ContentMode.READING.name)
            } catch (_: Exception) {
                ContentMode.READING
            }
        }
        set(value) = prefs.edit { putString(KEY_CONTENT_MODE, value.name) }

    var selectedSource: MangaSources
        get() {
            val name = prefs.getString(KEY_SOURCE, MangaSources.ATSU.name)
            return try {
                MangaSources.valueOf(name ?: MangaSources.ATSU.name)
            } catch (_: Exception) {
                MangaSources.ATSU
            }
        }
        set(value) = prefs.edit { putString(KEY_SOURCE, value.name) }

    var dnsOption: DNSOptions
        get() {
            val name = prefs.getString(KEY_DNS_OPTION, DNSOptions.SYSTEM.name)
            return try {
                DNSOptions.valueOf(name ?: DNSOptions.SYSTEM.name)
            } catch (_: Exception) {
                DNSOptions.SYSTEM
            }
        }
        set(value) = prefs.edit { putString(KEY_DNS_OPTION, value.name) }

    var readingDirection: ReadingDirection
        get() {
            val name = prefs.getString(KEY_READING_DIRECTION, ReadingDirection.LEFT_TO_RIGHT.name)
            return try {
                ReadingDirection.valueOf(name ?: ReadingDirection.LEFT_TO_RIGHT.name)
            } catch (_: Exception) {
                ReadingDirection.LEFT_TO_RIGHT
            }
        }
        set(value) = prefs.edit { putString(KEY_READING_DIRECTION, value.name) }

    var isPrivacyModeEnabled: Boolean
        get() = prefs.getBoolean(KEY_PRIVACY_MODE, false)
        set(value) = prefs.edit { putBoolean(KEY_PRIVACY_MODE, value) }

    var themeMode: AppThemeMode
        get() {
            val name = prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
            return try {
                AppThemeMode.valueOf(name ?: AppThemeMode.SYSTEM.name)
            } catch (_: Exception) {
                AppThemeMode.SYSTEM
            }
        }
        set(value) = prefs.edit { putString(KEY_THEME_MODE, value.name) }

    var appColorTheme: AppColorTheme
        get() {
            val name = prefs.getString(KEY_COLOR_THEME, AppColorTheme.DYNAMIC.name)
            return try {
                AppColorTheme.valueOf(name ?: AppColorTheme.DYNAMIC.name)
            } catch (_: Exception) {
                AppColorTheme.DYNAMIC
            }
        }
        set(value) = prefs.edit { putString(KEY_COLOR_THEME, value.name) }

    var isDynamicColorEnabled: Boolean
        get() = prefs.getBoolean(KEY_DYNAMIC_COLOR, true)
        set(value) = prefs.edit { putBoolean(KEY_DYNAMIC_COLOR, value) }

    var isOledPureBlackEnabled: Boolean
        get() = prefs.getBoolean(KEY_OLED_PURE_BLACK, false)
        set(value) = prefs.edit { putBoolean(KEY_OLED_PURE_BLACK, value) }

    var readerOrientation: ReaderOrientation
        get() {
            val name = prefs.getString(KEY_READER_ORIENTATION, ReaderOrientation.SYSTEM.name)
            return try {
                ReaderOrientation.valueOf(name ?: ReaderOrientation.SYSTEM.name)
            } catch (_: Exception) {
                ReaderOrientation.SYSTEM
            }
        }
        set(value) = prefs.edit { putString(KEY_READER_ORIENTATION, value.name) }

    var startupTab: StartupTab
        get() {
            val name = prefs.getString(KEY_STARTUP_TAB, StartupTab.HOME.name)
            return try {
                StartupTab.valueOf(name ?: StartupTab.HOME.name)
            } catch (_: Exception) {
                StartupTab.HOME
            }
        }
        set(value) = prefs.edit { putString(KEY_STARTUP_TAB, value.name) }

    var isKeepScreenOnEnabled: Boolean
        get() = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)
        set(value) = prefs.edit { putBoolean(KEY_KEEP_SCREEN_ON, value) }

    var isAutoCheckUpdatesEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_CHECK_UPDATES, true)
        set(value) = prefs.edit { putBoolean(KEY_AUTO_CHECK_UPDATES, value) }

    var downloadConcurrency: Int
        get() = prefs.getInt(KEY_DOWNLOAD_CONCURRENCY, 5)
        set(value) = prefs.edit { putInt(KEY_DOWNLOAD_CONCURRENCY, value.coerceIn(1, 20)) }

    /** Whether the secret "Kirmada Ember" color theme has been unlocked (7 taps on the version). */
    var isKirmadaThemeUnlocked: Boolean
        get() = prefs.getBoolean(KEY_KIRMADA_THEME_UNLOCKED, false)
        set(value) = prefs.edit { putBoolean(KEY_KIRMADA_THEME_UNLOCKED, value) }
}

