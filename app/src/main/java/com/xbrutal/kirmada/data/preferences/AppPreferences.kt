package com.xbrutal.kirmada.data.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.xbrutal.core.Manga.Sources
import com.xbrutal.core.Utils.DNSOptions
import com.xbrutal.kirmada.ui.state.ContentMode

import com.xbrutal.kirmada.ui.reader.ReaderMode

enum class ReadingDirection {
    LEFT_TO_RIGHT, // LHS
    RIGHT_TO_LEFT  // RHS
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
        private const val KEY_DEFAULT_READER_MODE = "key_default_reader_mode"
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

    var selectedSource: Sources
        get() {
            val name = prefs.getString(KEY_SOURCE, Sources.ATSU.name)
            return try {
                Sources.valueOf(name ?: Sources.ATSU.name)
            } catch (_: Exception) {
                Sources.ATSU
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

    var defaultReaderMode: ReaderMode
        get() {
            val name = prefs.getString(KEY_DEFAULT_READER_MODE, ReaderMode.HORIZONTAL_PAGER.name)
            return try {
                ReaderMode.valueOf(name ?: ReaderMode.HORIZONTAL_PAGER.name)
            } catch (_: Exception) {
                ReaderMode.HORIZONTAL_PAGER
            }
        }
        set(value) = prefs.edit { putString(KEY_DEFAULT_READER_MODE, value.name) }
}
