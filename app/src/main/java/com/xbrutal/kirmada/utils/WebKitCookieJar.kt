package com.xbrutal.kirmada.utils

import android.webkit.CookieManager
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

class WebKitCookieJar : CookieJar {
    private val cookieManager: CookieManager
        get() = CookieManager.getInstance()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val urlString = url.toString()
        for (cookie in cookies) {
            cookieManager.setCookie(urlString, cookie.toString())
            if (cookie.name == "cf_clearance") {
                CloudflareTokenManager.onTokenAcquired(url.host)
            }
        }
        cookieManager.flush()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val host = url.host
        if (CloudflareTokenManager.isTokenExpired(host)) {
            CloudflareTokenManager.clearTokenForHost(host)
        }

        val urlString = url.toString()
        val cookieString = cookieManager.getCookie(urlString) ?: return emptyList()

        if (cookieString.isBlank()) return emptyList()

        val cookiePairs = cookieString.split(";")
        val result = mutableListOf<Cookie>()
        for (pair in cookiePairs) {
            val trimmed = pair.trim()
            if (trimmed.isEmpty()) continue
            Cookie.parse(url, trimmed)?.let { result.add(it) }
        }
        return result
    }
}
