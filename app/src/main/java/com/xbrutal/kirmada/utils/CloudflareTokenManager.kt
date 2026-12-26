package com.xbrutal.kirmada.utils

import android.content.Context
import android.content.SharedPreferences
import android.webkit.CookieManager
import androidx.core.content.edit
import java.net.URL

object CloudflareTokenManager {
    private const val PREFS_NAME = "cf_clearance_tokens_prefs"
    private const val TOKEN_EXPIRY_MS = 10 * 60 * 1000L // 10 minutes

    @Volatile
    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs == null) {
            synchronized(this) {
                if (prefs == null) {
                    prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                }
            }
        }
    }

    private fun getHostKey(host: String): String {
        return host.lowercase().removePrefix("www.")
    }

    fun onTokenAcquired(hostOrUrl: String) {
        val host = extractHost(hostOrUrl) ?: return
        val key = getHostKey(host)
        prefs?.edit { putLong(key, System.currentTimeMillis()) }
    }

    fun isTokenExpired(hostOrUrl: String): Boolean {
        val host = extractHost(hostOrUrl) ?: return false
        val key = getHostKey(host)
        val acquiredTime = prefs?.getLong(key, 0L) ?: 0L
        if (acquiredTime <= 0L) return false
        return (System.currentTimeMillis() - acquiredTime) >= TOKEN_EXPIRY_MS
    }

    fun clearTokenForHost(hostOrUrl: String) {
        val host = extractHost(hostOrUrl) ?: return
        val key = getHostKey(host)
        prefs?.edit { remove(key) }

        val cookieManager = CookieManager.getInstance()
        val domainsToClear = listOf(
            host,
            ".$host",
            "www.$host",
            "https://$host/",
            "http://$host/"
        )
        for (domain in domainsToClear) {
            cookieManager.setCookie(domain, "cf_clearance=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT")
        }
        cookieManager.flush()
    }

    fun clearAllTokens() {
        prefs?.edit { clear() }
        val cookieManager = CookieManager.getInstance()
        cookieManager.removeAllCookies(null)
        cookieManager.flush()
    }

    private fun extractHost(hostOrUrl: String): String? {
        if (hostOrUrl.isBlank()) return null
        return if (hostOrUrl.startsWith("http://") || hostOrUrl.startsWith("https://")) {
            try {
                URL(hostOrUrl).host
            } catch (_: Exception) {
                hostOrUrl
            }
        } else {
            hostOrUrl
        }
    }
}
