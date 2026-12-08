package com.moamenx.mdownload.util

/**
 * What a downloaded file is called and what it is. A media CDN address has no file name in
 * it, so the name has to come from the post itself: the site, the author and the id, with
 * the extension taken from the response content type or the address.
 */
object Names {

    private val shortHosts = mapOf(
        "vt.tiktok.com" to "TikTok", "vm.tiktok.com" to "TikTok",
        "youtu.be" to "YouTube", "pin.it" to "Pinterest"
    )

    /** The site a link belongs to, in the words a person would use. */
    fun site(url: String): String {
        val host = runCatching { java.net.URI(url.trim()).host.orEmpty().lowercase() }.getOrDefault("")
        if (host.isBlank()) return ""
        shortHosts[host]?.let { return it }
        val cleaned = host.removePrefix("www.").removePrefix("m.").removePrefix("vt.")
        return when {
            cleaned.contains("tiktok") -> "TikTok"
            cleaned.contains("instagram") || cleaned.contains("instagr.am") -> "Instagram"
            cleaned.contains("pinterest") || cleaned.contains("pinimg") -> "Pinterest"
            cleaned.contains("youtube") -> "YouTube"
            cleaned.contains("facebook") || cleaned.contains("fb.watch") -> "Facebook"
            cleaned.contains("twitter") || cleaned == "x.com" -> "X"
            cleaned.contains("reddit") -> "Reddit"
            cleaned.contains("vimeo") -> "Vimeo"
            cleaned.contains("soundcloud") -> "SoundCloud"
            else -> cleaned.substringBefore('.').replaceFirstChar { it.uppercase() }
        }
    }

    /** The extension to save under: the response type first, then the address, then mp4. */
    fun extensionFor(contentType: String?, url: String, isVideo: Boolean = true): String {
        val type = contentType.orEmpty().substringBefore(';').trim().lowercase()
        when {
            type.contains("video/mp4") -> return "mp4"
            type.contains("video/webm") -> return "webm"
            type.contains("video/quicktime") -> return "mov"
            type.contains("video/x-matroska") -> return "mkv"
            type.contains("audio/mpeg") -> return "mp3"
            type.contains("audio/mp4") || type.contains("audio/m4a") -> return "m4a"
            type.contains("image/jpeg") -> return "jpg"
            type.contains("image/png") -> return "png"
            type.contains("image/webp") -> return "webp"
        }
        val fromUrl = url.substringBefore('?').substringAfterLast('/').substringAfterLast('.', "")
        if (fromUrl.length in 2..5 && fromUrl.all { it.isLetterOrDigit() }) return fromUrl.lowercase()
        return if (isVideo) "mp4" else "jpg"
    }

    /** author-id.ext, or site-id.ext when the page gave no author. Never empty, never unsafe. */
    fun mediaFileName(author: String, id: String, site: String, extension: String): String {
        val who = clean(author)
        val tail = clean(id).ifBlank { "download" }
        val head = who.ifBlank { clean(site).ifBlank { "file" } }
        return "$head-$tail.$extension"
    }

    private fun clean(value: String): String = value.trim()
        .replace(Regex("[^A-Za-z0-9._-]+"), "_")
        .trim('_', '-', '.')
        .take(60)
}
