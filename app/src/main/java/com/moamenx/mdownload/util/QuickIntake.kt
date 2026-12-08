package com.moamenx.mdownload.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.moamenx.mdownload.MainActivity
import com.moamenx.mdownload.R

/**
 * A quiet ongoing notification whose action opens the app on whatever link is on the
 * clipboard. Android never lets an app read the clipboard from the background, so the
 * notification is the only honest way to offer it from outside the app.
 */
object QuickIntake {

    const val EXTRA_INTAKE = "intake_from_clipboard"
    private const val CHANNEL_ID = "intake"
    private const val NOTIFICATION_ID = 1002

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(CHANNEL_ID, "Clipboard intake", NotificationManager.IMPORTANCE_LOW).apply {
            description = "A shortcut that opens the app on the link on your clipboard"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun openIntent(context: Context): Intent = Intent(context, MainActivity::class.java).apply {
        putExtra(EXTRA_INTAKE, true)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }

    fun post(context: Context) {
        ensureChannel(context)
        val pending = PendingIntent.getActivity(
            context,
            11,
            openIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle("M Download")
            .setContentText("Tap to take the link on your clipboard")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setContentIntent(pending)
            .addAction(0, "Take copied link", pending)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification) }
    }
}
