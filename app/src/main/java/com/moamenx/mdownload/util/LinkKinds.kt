package com.moamenx.mdownload.util

import com.moamenx.mdownload.data.DownloadKind

/**
 * Guesses what a link is from its host and path. This decides the mode the app opens in
 * when a link arrives from the clipboard, before the engine has said anything.
 */
object LinkKinds {

    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "avif", "heic", "svg")
    private val audioExtensions = setOf("mp3", "m4a", "aac", "opus", "flac", "wav", "ogg", "oga", "wma")
    private val videoExtensions = setOf("mp4", "mkv", "webm", "mov", "m4v", "avi", "ts", "flv", "3gp")

    private val imageHosts = listOf("pinterest.", "pinimg.", "imgur.", "unsplash.", "flickr.", "500px.", "deviantart.", "artstation.", "pexels.")
    private val audioHosts = listOf("soundcloud.", "spotify.", "bandcamp.", "audiomack.", "mixcloud.", "music.apple.", "deezer.")
    private val videoHosts = listOf(
        "youtube.", "youtu.be", "instagram.", "tiktok.", "vimeo.", "dailymotion.",
        "twitch.", "facebook.", "fb.watch", "twitter.", "x.com", "snapchat.", "reddit.",
        "streamable.", "rumble."
    )

    fun detect(url: String): DownloadKind {
        val clean = url.trim().lowercase()
        if (clean.isEmpty()) return DownloadKind.FILE
        val host = runCatching { java.net.URI(clean).host.orEmpty() }.getOrDefault("")
        val path = clean.substringAfter("://", clean).substringAfter('/', "")
        val extension = path.substringAfterLast('/').substringBefore('?').substringAfterLast('.', "")

        if (extension in imageExtensions) return DownloadKind.IMAGE
        if (extension in audioExtensions) return DownloadKind.AUDIO
        if (extension in videoExtensions) return DownloadKind.VIDEO

        if (imageHosts.any { host.contains(it) }) return DownloadKind.IMAGE
        if (audioHosts.any { host.contains(it) }) return DownloadKind.AUDIO
        if (videoHosts.any { host == it || host.contains(it) }) return DownloadKind.VIDEO

        return DownloadKind.FILE
    }

    /**
     * True when the link looks like something worth downloading without asking. A random
     * article should not start a download just because it was on the clipboard.
     */
    fun worthTaking(url: String): Boolean {
        val kind = detect(url)
        if (kind != DownloadKind.FILE) return true
        val path = url.substringAfter("://", url).substringAfter('/', "")
        val extension = path.substringAfterLast('/').substringBefore('?').substringAfterLast('.', "")
        return extension.isNotEmpty() && extension.length <= 5 && extension.all { it.isLetterOrDigit() }
    }
}
