package com.xbrutal.kirmada

import android.app.Application
import com.xbrutal.core.Utils.Client
import com.xbrutal.kirmada.data.download.DownloadCoordinator
import com.xbrutal.kirmada.data.download.DownloadNotifications
import com.xbrutal.kirmada.data.sync.HistorySyncManager
import com.xbrutal.kirmada.utils.CloudflareTokenManager
import com.xbrutal.kirmada.utils.WebKitCookieJar

/**
 * Initializes the shared HTTP session before any component (including the
 * download service in a fresh process) can issue requests.
 */
class KirmadaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CloudflareTokenManager.init(this)
        Client.setCookieJar(WebKitCookieJar())
        Client.getHttpClient()
        DownloadNotifications.ensureChannel(this)
        DownloadCoordinator.get(this).resumeOnAppStart()
        HistorySyncManager.get(this).syncOnAppStart()
    }
}
