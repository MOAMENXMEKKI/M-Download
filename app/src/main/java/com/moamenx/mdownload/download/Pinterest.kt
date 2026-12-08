package com.moamenx.mdownload.download

import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Pinterest hands out a preview thumbnail in the share card, so the generic extractor grabs
 * the wrong picture. A pin page carries the original file, so this reads the page and picks
 * the full-resolution image or the video stream, then proves the URL really serves media
 * before the app offers it.
 */
object Pinterest {

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"

    private val client: OkHttpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    /** A verified direct file: what the app will download and what it shows before the tap. */
    data class Media(
        val pageUrl: String,
        val mediaUrl: String,
        val title: String,
        val isVideo: Boolean
    )

    @Volatile
    var lastError: String? = null
        private set

    private val imagePattern = Regex("https://i\\.pinimg\\.com/originals/[A-Za-z0-9/._-]+")
    private val videoPattern = Regex("https://v1\\.pinimg\\.com/videos/[A-Za-z0-9/._-]+\\.mp4")
    private val titlePattern = Regex("<title>([^<]{1,300})</title>")

    fun isPinterest(url: String): Boolean {
        val host = runCatching { java.net.URI(url.trim()).host.orEmpty().lowercase() }.getOrDefault("")
        if (host.isEmpty()) return false
        if (host == "pin.it") return true
        if (host == "pinterest.com" || host.endsWith(".pinterest.com")) return true
        return Regex("^pinterest\\.[a-z]{2,3}(\\.[a-z]{2})?$").matches(host)
    }

    /**
     * Follows a pin.it short link to the pin page, reads the page, and returns the first
     * original image or video URL that answers with a media content type. Returns null and
     * sets [lastError] when there is nothing to download.
     */
    fun resolve(url: String, preferVideo: Boolean): Media? {
        lastError = null
        return try {
            val pageUrl = finalUrl(url)
            if (!pageUrl.contains("/pin/")) {
                lastError = "That link is not a pin"
                return null
            }
            val html = fetch(pageUrl)
            if (html.isEmpty()) {
                lastError = "Pinterest did not return the pin page"
                return null
            }
            val video = videoPattern.find(html)?.value
            val image = imagePattern.find(html)?.value
            val candidates = when {
                preferVideo && video != null -> listOfNotNull(video, image)
                video != null && image == null -> listOf(video)
                else -> listOfNotNull(image, video)
            }
            if (candidates.isEmpty()) {
                lastError = "This pin has no downloadable file"
                return null
            }
            val title = titlePattern.find(html)?.groupValues?.get(1)
                ?.substringBefore(" | Pinterest")
                ?.trim()
                .orEmpty()
                .ifBlank { "Pinterest pin" }
            for (candidate in candidates) {
                val check = verify(candidate)
                if (check != null) {
                    return Media(pageUrl = pageUrl, mediaUrl = candidate, title = title, isVideo = check == "video")
                }
            }
            lastError = "Pinterest served a preview but no downloadable file"
            null
        } catch (e: IOException) {
            lastError = "Pinterest did not answer: ${e.message ?: "network error"}"
            null
        } catch (e: Exception) {
            lastError = "Could not read that pin: ${e.message ?: e.javaClass.simpleName}"
            null
        }
    }

    /** Final URL after redirects, so pin.it/<code> lands on the real pin page. */
    private fun finalUrl(url: String): String {
        val request = Request.Builder().url(url.trim()).header("User-Agent", USER_AGENT).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            return response.request.url.toString()
        }
    }

    private fun fetch(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "text/html,application/xhtml+xml")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            return response.body?.string().orEmpty()
        }
    }

    /** "image", "video", or null when the URL does not serve media. Follows redirects. */
    private fun verify(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Range", "bytes=0-1023")
            .build()
        client.newCall(request).execute().use { response ->
            if (response.code != 200 && response.code != 206) return null
            val type = response.header("Content-Type").orEmpty().lowercase()
            return when {
                type.startsWith("image/") -> "image"
                type.startsWith("video/") -> "video"
                else -> null
            }
        }
    }
}
