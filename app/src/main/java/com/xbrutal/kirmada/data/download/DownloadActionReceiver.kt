package com.xbrutal.kirmada.data.download

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DownloadActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val coordinator = DownloadCoordinator.get(context)
        when (intent.action) {
            DownloadNotifications.ACTION_PAUSE_ALL -> coordinator.pauseAll()
            DownloadNotifications.ACTION_RESUME_ALL -> coordinator.resumeAll()
        }
    }
}
