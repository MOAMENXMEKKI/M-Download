package com.moamenx.mdownload.download

import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * TikTok's own web page carries the playable file address in the page source, and it hands
 * that page to a normal phone browser. The embedded engine's API route is the part TikTok
 * keeps closing, so TikTok is read here directly: real page, real file address, then the
 * plain downloader fetches it. The engine stays as the fallback.
 */
object TikTok {

    data class Media(
        val mediaUrl: String,
        val title: String,
        val author: String,
        val coverUrl: String,
        val isVideo: Boolean
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val playAddr = Regex("\"playAddr\":\"([^\"]+)\"")
    private val downloadAddr = Regex("\"downloadAddr\":\"([^\"]+)\"")
    private val desc = Regex("\"desc\":\"([^\"]{0,300})\"")
    private val author = Regex("\"uniqueId\":\"([^\"]+)\"")
    private val cover = Regex("\"originCover\":\"([^\"]+)\"")
    private val ogTitle = Regex("<meta property=\"og:title\" content=\"([^\"]*)\"")
    private val imageUrl = Regex("\"url\":\"(https:[^\"]+?)\"")
    private val handleInUrl = Regex("tiktok\\.com/@([A-Za-z0-9_.]+)")

    fun isTikTok(url: String): Boolean {
        val host = runCatching { java.net.URI(url.trim()).host.orEmpty().lowercase() }.getOrDefault("")
        return host.contains("tiktok.com")
    }

    /** Reads the page and returns the media behind it, or null when the page gives nothing. */
    fun resolve(url: String): Media? {
        val html = runCatching { fetch(url) }.getOrNull() ?: return null
        if (html.isBlank()) return null

        val video = playAddr.find(html)?.groupValues?.get(1)?.let(::unescape)
            ?: downloadAddr.find(html)?.groupValues?.get(1)?.let(::unescape)

        val title = ogTitle.find(html)?.groupValues?.get(1)?.let(::unescape)?.trim().orEmpty()
            .ifBlank { desc.find(html)?.groupValues?.get(1)?.let(::unescape)?.trim().orEmpty() }
        // The handle in the address is the post's own author; the page also mentions others.
        val who = handleInUrl.find(url)?.groupValues?.get(1)
            ?: author.find(html)?.groupValues?.get(1).orEmpty()
        val art = cover.find(html)?.groupValues?.get(1)?.let(::unescape).orEmpty()

        if (video != null && video.startsWith("http")) {
            return Media(video, title, who, art, isVideo = true)
        }

        // A photo post: the page lists its images instead of a play address.
        val photo = imageUrl.find(html)?.groupValues?.get(1)?.let(::unescape)
        if (photo != null && photo.startsWith("http")) {
            return Media(photo, title, who, photo, isVideo = false)
        }
        return null
    }

    private fun fetch(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", ShortLinks.MOBILE_USER_AGENT)
            .header("Accept-Language", ShortLinks.ACCEPT_LANGUAGE)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw java.io.IOException("TikTok answered HTTP ${response.code}")
            response.body?.string().orEmpty()
        }
    }

    /** The page escapes its JSON slashes as \\u002F, so they are put back before use. */
    private fun unescape(value: String): String = value
        .replace("\\u002F", "/")
        .replace("\\u0026", "&")
        .replace("\\/", "/")
        .replace("\\\\", "\\")
}
