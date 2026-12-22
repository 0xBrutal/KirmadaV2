package com.xbrutal.kirmada.data.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.xbrutal.kirmada.MainActivity
import com.xbrutal.kirmada.R

object DownloadNotifications {
    const val CHANNEL_ID = "downloads"
    const val ONGOING_ID = 1001
    const val FINISHED_ID = 1002
    const val ACTION_PAUSE_ALL = "com.xbrutal.kirmada.downloads.PAUSE_ALL"
    const val ACTION_RESUME_ALL = "com.xbrutal.kirmada.downloads.RESUME_ALL"

    private fun manager(context: Context) =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Downloads",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Chapter download progress and controls"
            setShowBadge(false)
        }
        manager(context).createNotificationChannel(channel)
    }

    fun buildOngoing(context: Context, progress: QueueProgress): Notification {
        ensureChannel(context)
        val percent = (progress.overall * 100).toInt().coerceIn(0, 100)
        val title = when {
            progress.hasRunnable -> "Downloading $percent%"
            progress.activeCount == 0 && progress.pausedCount > 0 -> "Downloads paused"
            progress.failedCount > 0 && progress.completedCount == 0 -> "Download needs attention"
            else -> "Downloads"
        }
        val active = progress.activeChapter
        val detail = when {
            active != null -> {
                val pages = if (active.pagesTotal > 0) {
                    " (${active.pagesDone}/${active.pagesTotal} pages)"
                } else " (preparing)"
                "${active.chapterTitle} • ${active.mangaTitle}$pages"
            }
            progress.queuedCount > 0 -> "${progress.queuedCount} chapter(s) waiting"
            progress.pausedCount > 0 -> "${progress.pausedCount} chapter(s) paused"
            else -> "${progress.completedCount}/${progress.totalChapters} chapters complete"
        }

        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val controlAction = if (progress.hasRunnable) ACTION_PAUSE_ALL else ACTION_RESUME_ALL
        val controlIcon = if (progress.hasRunnable) R.drawable.ic_download_pause else R.drawable.ic_download_play
        val controlLabel = if (progress.hasRunnable) "Pause" else "Resume"
        val controlIntent = PendingIntent.getBroadcast(
            context,
            if (progress.hasRunnable) 1 else 2,
            Intent(context, DownloadActionReceiver::class.java).setAction(controlAction),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_download_notification)
            .setContentTitle(title)
            .setContentText(detail)
            .setContentIntent(openIntent)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setProgress(100, percent, active?.pagesTotal == 0 && active != null)
            .addAction(controlIcon, controlLabel, controlIntent)
            .build()
    }

    fun cancelOngoing(context: Context) {
        try {
            manager(context).cancel(ONGOING_ID)
        } catch (_: Exception) {
        }
    }

    fun postFinished(context: Context, title: String, text: String) {
        ensureChannel(context)
        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_download_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
        try {
            manager(context).notify(FINISHED_ID, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS was denied; the downloads screen still has the state.
        }
    }
}
