package com.moamenx.mdownload.download

import android.content.Context
import com.moamenx.mdownload.data.DownloadKind
import com.moamenx.mdownload.data.Prefs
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

    /**
     * What a desktop Chrome sends. Facebook serves the video to this identity and refuses
     * the phone one, so the two are kept apart and chosen per link.
     */
    private const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/126.0.0.0 Safari/537.36"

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
            addBrowserIdentity(request, url)
            val info = YoutubeDL.getInstance().getInfo(request)
            if (info == null) {
                lastError = "The engine returned nothing for this link."
                null
            } else {
                lastError = null
                LinkInfo(
                    title = info.title.orEmpty(),
                    durationSeconds = info.duration,
                    uploader = info.uploader.orEmpty()
                )
            }
        } catch (t: Throwable) {
            lastError = friendlyError(t.message)
            null
        }
    }

    /**
     * These sites hand different HTML to different clients, so the engine goes out looking
     * like a real browser rather than like a script. Which browser depends on the site:
     * Facebook answers a phone identity with an error page and no video data, while a
     * desktop identity still gets the video, so Facebook is asked as a desktop.
     */
    private fun addBrowserIdentity(request: YoutubeDLRequest, url: String) {
        request.addOption("--user-agent", identityFor(url))
        request.addOption("--add-header", "Accept-Language:${ShortLinks.ACCEPT_LANGUAGE}")
    }

    private fun identityFor(url: String): String {
        val host = runCatching { java.net.URI(url).host.orEmpty().lowercase() }.getOrDefault("")
        val facebook = host == "fb.watch" || host == "fb.com" ||
            host.endsWith(".fb.watch") || host.endsWith(".fb.com") || host.contains("facebook.")
        return if (facebook) DESKTOP_USER_AGENT else ShortLinks.MOBILE_USER_AGENT
    }

    /**
     * Turns yt-dlp's raw error into something a person can act on. "No media file here" was
     * wrong for a post that simply needs an account.
     */
    fun friendlyError(message: String?): String {
        val raw = message.orEmpty().trim()
        val lower = raw.lowercase()
        val first = raw.lineSequence().firstOrNull { it.startsWith("ERROR", true) }
            ?: raw.lineSequence().firstOrNull().orEmpty()
        return when {
            raw.isBlank() -> ""
            lower.contains("cookies") || lower.contains("log in") || lower.contains("login") ||
                lower.contains("sign in") || lower.contains("empty media response") ->
                "This post needs a signed-in account. The site only serves the file to a logged-in browser, so the app cannot fetch it without cookies."
            lower.contains("cannot parse data") ->
                "The site did not send the video data for this post. On Facebook that usually means the post is friends-only, or the site is asking for a login."
            lower.contains("private") -> "This post is private, so there is no file to download."
            lower.contains("not available") || lower.contains("unavailable") || lower.contains("removed") ->
                "This post is no longer available on the site."
            lower.contains("unsupported url") -> "The engine does not recognise this site."
            lower.contains("http error 404") -> "That page is gone; the site answered 404."
            else -> "The engine could not read this link: " + first.take(180)
        }
    }

    /**
     * yt-dlp has to keep up with the sites, so a fresh build is pulled in the background at
     * start up. Without this an old engine simply stops reading TikTok and Instagram.
     */
    fun ensureEngineFresh(context: Context) {
        if (!ready) return
        val age = System.currentTimeMillis() - Prefs.engineUpdatedAt
        if (age in 0 until FRESH_MS) return
        runCatching {
            YoutubeDL.getInstance().updateYoutubeDL(context)
            ready = false
            init(context)
            Prefs.engineUpdatedAt = System.currentTimeMillis()
        }
    }

    private const val FRESH_MS = 3L * 24 * 60 * 60 * 1000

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
        addBrowserIdentity(request, url)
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
