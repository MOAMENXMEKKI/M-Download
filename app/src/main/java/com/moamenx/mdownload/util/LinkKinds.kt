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

    private val imageHosts = listOf(
        "pinterest.", "pinimg.", "pin.it", "imgur.", "unsplash.", "flickr.", "500px.",
        "deviantart.", "artstation.", "pexels."
    )
    private val audioHosts = listOf("soundcloud.", "spotify.", "bandcamp.", "audiomack.", "mixcloud.", "music.apple.", "deezer.")
    private val videoHosts = listOf(
        "youtube.", "youtu.be", "instagram.", "tiktok.", "vimeo.", "dailymotion.",
        "twitch.", "facebook.", "fb.watch", "twitter.", "x.com", "snapchat.", "reddit.",
        "streamable.", "rumble."
    )

    /** True when the host is a site the engine knows how to read, whatever the path looks like. */
    fun isKnownSite(url: String): Boolean {
        val host = runCatching { java.net.URI(url.trim().lowercase()).host.orEmpty() }.getOrDefault("")
        if (host.isBlank()) return false
        return imageHosts.any { host == it || host.contains(it) } ||
            audioHosts.any { host == it || host.contains(it) } ||
            videoHosts.any { host == it || host.contains(it) }
    }

    fun detect(url: String): DownloadKind {
        val clean = url.trim().lowercase()
        if (clean.isEmpty()) return DownloadKind.FILE
        val host = runCatching { java.net.URI(clean).host.orEmpty() }.getOrDefault("")
        val path = clean.substringAfter("://", clean).substringAfter('/', "")
        val extension = path.substringAfterLast('/').substringBefore('?').substringAfterLast('.', "")

        // A known site decides the mode, even when the path happens to end in something that
        // looks like a file name. A TikTok or Instagram link must reach the video extractor,
        // never the plain file fetcher.
        if (imageHosts.any { host == it || host.contains(it) }) return DownloadKind.IMAGE
        if (audioHosts.any { host == it || host.contains(it) }) return DownloadKind.AUDIO
        if (videoHosts.any { host == it || host.contains(it) }) {
            // TikTok photo posts and Instagram carousels are image sets, not video.
            if (path.contains("/photo/")) return DownloadKind.IMAGE
            return DownloadKind.VIDEO
        }

        if (extension in imageExtensions) return DownloadKind.IMAGE
        if (extension in audioExtensions) return DownloadKind.AUDIO
        if (extension in videoExtensions) return DownloadKind.VIDEO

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
