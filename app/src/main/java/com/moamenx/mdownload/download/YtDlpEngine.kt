package com.moamenx.mdownload.download

import android.content.Context
import com.moamenx.mdownload.data.DownloadKind
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File

/** What a link resolves to before we download it. */
data class LinkInfo(
    val title: String,
    val durationSeconds: Int,
    val uploader: String
)

/**
 * Thin wrapper over youtubedl-android: the embedded yt-dlp binary is the engine for
 * every site that serves media through a player.
 */
object YtDlpEngine {

    @Volatile
    private var ready = false

    @Volatile
    var lastError: String? = null
        private set

    fun init(context: Context) {
        if (ready) return
        try {
            YoutubeDL.getInstance().init(context)
            FFmpeg.getInstance().init(context)
            ready = true
            lastError = null
        } catch (t: Throwable) {
            ready = false
            lastError = t.message ?: t.javaClass.simpleName
        }
    }

    fun isReady(): Boolean = ready

    /** Reads a link without downloading it. Null when the site is not supported. */
    fun resolveInfo(url: String): LinkInfo? {
        return try {
            val request = YoutubeDLRequest(url)
            request.addOption("--no-playlist")
            request.addOption("--no-warnings")
            val info = YoutubeDL.getInstance().getInfo(request)
            if (info == null) {
                null
            } else {
                LinkInfo(
                    title = info.title.orEmpty(),
                    durationSeconds = info.duration,
                    uploader = info.uploader.orEmpty()
                )
            }
        } catch (t: Throwable) {
            null
        }
    }

    /**
     * Downloads one link into [targetDir]. Progress arrives as 0..100.
     * Throws when yt-dlp fails; the caller turns that into a failed task.
     */
    fun download(
        url: String,
        kind: DownloadKind,
        quality: String,
        targetDir: File,
        processId: String,
        onProgress: (percent: Int, done: Long, total: Long, speed: Long) -> Unit
    ) {
        if (!ready) throw IllegalStateException("Download engine is not ready: ${lastError ?: "init failed"}")

        val request = YoutubeDLRequest(url)
        request.addOption("--no-playlist")
        request.addOption("--no-mtime")
        request.addOption("-o", File(targetDir, "%(title).100B.%(ext)s").absolutePath)

        when (kind) {
            DownloadKind.AUDIO -> {
                request.addOption("-x")
                request.addOption("--audio-format", "mp3")
                request.addOption("--audio-quality", "0")
            }
            DownloadKind.VIDEO -> {
                request.addOption("-f", formatSelector(quality))
                request.addOption("--merge-output-format", "mp4")
            }
            DownloadKind.IMAGE -> request.addOption("-f", "b")
            DownloadKind.FILE -> Unit
        }

        YoutubeDL.getInstance().execute(request, processId) { progress, _, line ->
            val live = parseLive(line)
            onProgress(progress.toInt(), live.done, live.total, live.speed)
        }
    }

    private data class Live(val done: Long, val total: Long, val speed: Long)

    private val sizePattern = Regex("of\\s+([0-9.]+)\\s*([KMGT])iB")
    private val speedPattern = Regex("at\\s+([0-9.]+)\\s*([KMGT])iB/s")
    private val percentPattern = Regex("^\\[download\\]\\s+([0-9.]+)%")

    /**
     * yt-dlp prints lines like "[download]  45.3% of  12.34MiB at  1.20MiB/s ETA 00:06",
     * so the total size and the current speed can be read straight off the line.
     */
    private fun parseLive(line: String): Live {
        val total = sizePattern.find(line)?.let { multiply(it.groupValues[1], it.groupValues[2]) } ?: 0L
        val speed = speedPattern.find(line)?.let { multiply(it.groupValues[1], it.groupValues[2]) } ?: 0L
        val percent = percentPattern.find(line)?.groupValues?.get(1)?.toFloatOrNull() ?: 0f
        val done = if (total > 0) ((total * percent) / 100f).toLong() else 0L
        return Live(done, total, speed)
    }

    private fun multiply(value: String, unit: String): Long {
        val number = value.toDoubleOrNull() ?: return 0L
        val factor = when (unit) {
            "K" -> 1024.0
            "M" -> 1024.0 * 1024
            "G" -> 1024.0 * 1024 * 1024
            "T" -> 1024.0 * 1024 * 1024 * 1024
            else -> 1.0
        }
        return (number * factor).toLong()
    }

    fun cancel(processId: String) {
        runCatching { YoutubeDL.getInstance().destroyProcessById(processId) }
    }

    /** Pulls a fresh yt-dlp build from GitHub. Sites change; this is how the app keeps up. */
    fun updateEngine(context: Context): String = runCatching {
        val status = YoutubeDL.getInstance().updateYoutubeDL(context)
        if (status == null) "Engine is already up to date" else "Engine updated (${status.name})"
    }.getOrElse { "Engine update failed: ${it.message ?: it.javaClass.simpleName}" }

    private fun formatSelector(quality: String): String = when (quality) {
        "1080" -> "bv*[height<=1080]+ba/b[height<=1080]/b"
        "720" -> "bv*[height<=720]+ba/b[height<=720]/b"
        "480" -> "bv*[height<=480]+ba/b[height<=480]/b"
        else -> "bv*+ba/b"
    }
}
