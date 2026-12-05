package com.xbrutal.kirmada.data.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.xbrutal.core.Manga.Sources
import com.xbrutal.core.Utils.DNSOptions
import com.xbrutal.kirmada.ui.state.ContentMode

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("kirmada_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_INCOGNITO = "key_incognito"
        private const val KEY_NSFW = "key_nsfw"
        private const val KEY_CONTENT_MODE = "key_content_mode"
        private const val KEY_SOURCE = "key_source"
        private const val KEY_DNS_OPTION = "key_dns_option"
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
}
