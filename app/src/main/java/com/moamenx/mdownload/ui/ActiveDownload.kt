package com.moamenx.mdownload.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moamenx.mdownload.data.DownloadKind
import com.moamenx.mdownload.data.DownloadTask
import com.moamenx.mdownload.data.TaskState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private val thumbClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
}

/**
 * The download in flight, drawn where the details are: what the file is, how far along it
 * is, how big it is, how fast it is going, and the way to stop it.
 */
@Composable
fun ActiveDownload(vm: HomeViewModel, tasks: List<DownloadTask>) {
    val active = tasks.firstOrNull { it.state.isActive } ?: return
    FrostedCard {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Thumb(active)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = active.fileName.ifBlank { active.title.ifBlank { "Download" } },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = liveStatus(active),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { vm.cancel(active.id) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "CANCEL",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            ProgressBar(active)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = livePercent(active),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.weight(1f))
                val speed = liveSpeed(active.speedBps)
                if (speed.isNotBlank()) {
                    Text(
                        text = speed,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressBar(task: DownloadTask) {
    val fraction = when {
        task.bytesTotal > 0 -> (task.bytesDone.toFloat() / task.bytesTotal).coerceIn(0f, 1f)
        else -> (task.progress / 100f).coerceIn(0f, 1f)
    }
    val accent = LocalAccentBrush.current
    Box(
        Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceAtLeast(0.02f))
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(accent)
        )
    }
}

@Composable
private fun Thumb(task: DownloadTask) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, task.thumbUrl) {
        value = if (task.thumbUrl.isBlank()) null else withContext(Dispatchers.IO) {
            loadBitmap(task.thumbUrl)
        }
    }
    Box(
        Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        val picture = bitmap
        if (picture != null) {
            Image(
                bitmap = picture,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = kindGlyph(task.kind),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private suspend fun loadBitmap(url: String): ImageBitmap? = runCatching {
    val request = Request.Builder()
        .url(url)
        .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36")
        .build()
    thumbClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return@use null
        val bytes = response.body?.bytes() ?: return@use null
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }
}.getOrNull()

private fun kindGlyph(kind: DownloadKind) = when (kind) {
    DownloadKind.AUDIO -> Glyphs.music
    DownloadKind.IMAGE -> Glyphs.image
    DownloadKind.FILE -> Glyphs.file
    else -> Glyphs.play
}

private fun liveStatus(task: DownloadTask): String = when (task.state) {
    TaskState.QUEUED -> "Waiting to start"
    TaskState.RESOLVING -> "Reading the link"
    TaskState.PROCESSING -> "Finishing the file"
    TaskState.DOWNLOADING -> {
        val size = when {
            task.bytesTotal > 0 -> "${liveBytes(task.bytesDone)} of ${liveBytes(task.bytesTotal)}"
            task.bytesDone > 0 -> liveBytes(task.bytesDone)
            else -> ""
        }
        if (size.isBlank()) "Downloading" else size
    }
    TaskState.COMPLETED -> "Done"
    TaskState.FAILED -> task.error.ifBlank { "Failed" }
    TaskState.CANCELED -> "Canceled"
}

private fun livePercent(task: DownloadTask): String = when (task.state) {
    TaskState.RESOLVING -> "READING LINK"
    TaskState.PROCESSING -> "FINISHING"
    else -> "${task.progress.coerceIn(0, 100)}%"
}

private fun liveBytes(bytes: Long): String {
    if (bytes <= 0) return ""
    val units = listOf("B", "KB", "MB", "GB")
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024
        unit++
    }
    return if (unit == 0) "${value.toInt()} ${units[unit]}" else String.format("%.1f %s", value, units[unit])
}

private fun liveSpeed(bytesPerSecond: Long): String {
    if (bytesPerSecond <= 0) return ""
    return liveBytes(bytesPerSecond) + "/s"
}
