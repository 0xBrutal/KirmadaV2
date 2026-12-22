package com.xbrutal.kirmada.data.download

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * A single foreground service hosts the download engine. The service does not
 * own scheduling state: if Android stops it, Room plus committed page files
 * allow the queue to continue on the next start.
 */
class DownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val coordinator by lazy { DownloadCoordinator.get(this) }
    private var progressJob: kotlinx.coroutines.Job? = null

    override fun onCreate() {
        super.onCreate()
        DownloadNotifications.ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val placeholder = DownloadProgress.compute(emptyList())
        ServiceCompat.startForeground(
            this,
            DownloadNotifications.ONGOING_ID,
            DownloadNotifications.buildOngoing(this, placeholder),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
        coordinator.onServiceStart()

        if (progressJob?.isActive != true) {
            progressJob = scope.launch {
                coordinator.repository.allChapters.collect { chapters ->
                    val progress = DownloadProgress.compute(chapters)
                    if (progress.isEmpty) return@collect
                    try {
                        val manager = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
                        manager.notify(
                            DownloadNotifications.ONGOING_ID,
                            DownloadNotifications.buildOngoing(this@DownloadService, progress)
                        )
                    } catch (_: SecurityException) {
                        // The task still runs; Android hides the notification.
                    }
                }
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        DownloadNotifications.cancelOngoing(this)
        coordinator.onServiceStopped()
        super.onDestroy()
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        // Android 15+ bounds dataSync foreground services. State is already
        // durable, so stop cleanly and let the user resume later.
        stopSelf()
    }
}
