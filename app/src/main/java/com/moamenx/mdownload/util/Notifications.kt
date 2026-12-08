package com.moamenx.mdownload.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.moamenx.mdownload.R
import com.moamenx.mdownload.data.DownloadTask
import com.moamenx.mdownload.data.TaskState

object Notifications {

    const val CHANNEL_ID = "downloads"
    const val NOTIFICATION_ID = 1001
    const val PERMISSION_REQUEST_CODE = 42

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(CHANNEL_ID, "Downloads", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Progress of downloads running in the background"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun progress(
        context: Context,
        title: String,
        text: String,
        percent: Int,
        indeterminate: Boolean = false
    ): Notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_stat_download)
        .setContentTitle(title)
        .setContentText(text)
        .setProgress(100, percent, indeterminate)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setDefaults(0)
        .build()

    fun show(context: Context, task: DownloadTask) {
        val title = task.title.ifBlank { task.fileName }.ifBlank { "Download" }
        val notification = when (task.state) {
            TaskState.RESOLVING -> progress(context, title, "Reading the link", 0, indeterminate = true)
            TaskState.DOWNLOADING -> progress(context, title, "${task.progress}%", task.progress)
            TaskState.PROCESSING -> progress(context, title, "Saving to Download/M Download", 100, indeterminate = true)
            TaskState.COMPLETED -> progress(context, title, "Saved to Download/M Download", 100)
            TaskState.FAILED -> progress(context, title, task.error.ifBlank { "Failed" }, 0)
            TaskState.CANCELED -> progress(context, title, "Canceled", 0)
            TaskState.QUEUED -> progress(context, title, "Queued", 0)
        }
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }
}
