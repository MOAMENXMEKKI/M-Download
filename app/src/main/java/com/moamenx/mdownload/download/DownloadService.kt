package com.moamenx.mdownload.download

import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.moamenx.mdownload.util.Notifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Foreground service of type dataSync. Android 15+ caps dataSync services at six hours
 * per day, so onTimeout stops the service and leaves the queue intact for the next run.
 */
class DownloadService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(
            Notifications.NOTIFICATION_ID,
            Notifications.progress(this, "M Download", "Preparing the queue", 0, indeterminate = true)
        )
        if (job?.isActive != true) {
            job = scope.launch {
                DownloadQueue.drain { task -> Notifications.show(this@DownloadService, task) }
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
