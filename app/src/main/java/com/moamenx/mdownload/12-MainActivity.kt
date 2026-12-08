package com.moamenx.mdownload

import android.Manifest
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.moamenx.mdownload.data.DownloadTask
import com.moamenx.mdownload.download.MediaPublisher
import com.moamenx.mdownload.ui.AppShell
import com.moamenx.mdownload.ui.HomeViewModel
import com.moamenx.mdownload.ui.MDownloadTheme
import com.moamenx.mdownload.util.Notifications

class MainActivity : ComponentActivity() {

    private val viewModel: HomeViewModel by viewModels()

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Notifications.ensureChannel(this)
        askForNotificationPermission()
        handleIncomingIntent(intent)
        setContent {
            MDownloadTheme(darkTheme = false) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppShell(
                        vm = viewModel,
                        onOpen = { task -> openTask(task) },
                        onOpenExternal = { link -> openExternal(link) }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        offerClipboardLink()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action != Intent.ACTION_SEND) return
        val shared = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
        val link = Regex("https?://\\S+").find(shared)?.value ?: return
        viewModel.openFor(link)
    }

    /**
     * Android only hands the clipboard to an app that is in the foreground (API 29+), so this
     * runs on resume and never from a background service. The prompt is an offer, not a read.
     */
    private fun offerClipboardLink() {
        val manager = getSystemService(ClipboardManager::class.java) ?: return
        val clip = manager.primaryClip ?: return
        if (clip.itemCount == 0) return
        val text = clip.getItemAt(0).coerceToText(this)?.toString().orEmpty()
        val link = Regex("https?://\\S+").find(text)?.value ?: return
        viewModel.offerClipboard(link)
    }

    private fun askForNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun openTask(task: DownloadTask) {
        val uri = task.outputUri
        if (!uri.startsWith("content://")) return
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(uri), MediaPublisher.mimeFor(task.fileName))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(intent) }
    }

    private fun openExternal(link: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link))
        runCatching { startActivity(intent) }
    }
}
