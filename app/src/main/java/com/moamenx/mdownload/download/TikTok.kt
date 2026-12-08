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
        val isVideo: Boolean,
        val videoId: String = ""
    )

    /** What the page gave us and what the file request answered, for the failure message. */
    var lastTrace: String = ""
        private set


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
        val page = runCatching { fetch(url) }.getOrNull()
        val html = page?.html
        if (html.isNullOrBlank()) {
            lastTrace = "The page did not load."
            return null
        }

        val play = playAddr.find(html)?.groupValues?.get(1)?.let(::unescape)
        val download = downloadAddr.find(html)?.groupValues?.get(1)?.let(::unescape)

        val title = ogTitle.find(html)?.groupValues?.get(1)?.let(::unescape)?.trim().orEmpty()
            .ifBlank { desc.find(html)?.groupValues?.get(1)?.let(::unescape)?.trim().orEmpty() }
        // The handle in the address is the post's own author; the page also mentions others.
        val who = handleInUrl.find(url)?.groupValues?.get(1)
            ?: author.find(html)?.groupValues?.get(1).orEmpty()
        val art = cover.find(html)?.groupValues?.get(1)?.let(::unescape).orEmpty()

        // The bigger file first: downloadAddr is the full quality version, playAddr the player one.
        val candidates = listOfNotNull(download, play).filter { it.startsWith("http") }
        if (candidates.isNotEmpty()) {
            val live = firstThatAnswers(candidates, url)
            val id = Regex("/video/(\\d+)").find(page?.url.orEmpty())?.groupValues?.get(1)
                ?: Regex("/video/(\\d+)").find(url)?.groupValues?.get(1).orEmpty()
            if (live != null) return Media(live, title, who, art, isVideo = true, videoId = id)
            return null
        }

        // A photo post: the page lists its images instead of a play address.
        val photo = imageUrl.find(html)?.groupValues?.get(1)?.let(::unescape)
        if (photo != null && photo.startsWith("http")) {
            return Media(photo, title, who, photo, isVideo = false)
        }
        return null
    }

    /**
     * Asks each candidate for its first kilobyte, with the page's cookies and a TikTok referer.
     * A refused file is caught here, before a task is created, and the status code is kept.
     * Cookies expire fast, so one refused round refreshes the page and tries again.
     */
    private fun firstThatAnswers(candidates: List<String>, pageUrl: String): String? {
        val trace = StringBuilder()
        repeat(2) { round ->
            for (candidate in candidates) {
                val code = probe(candidate)
                if (code in 200..299) {
                    lastTrace = "media request answered HTTP $code"
                    return candidate
                }
                trace.append("media request HTTP $code; ")
            }
            if (round == 0) {
                runCatching { fetch(pageUrl) }
                trace.append("refreshed page cookies; ")
            }
        }
        lastTrace = trace.toString().trim().trimEnd(';')
        return null
    }

    /** A ranged GET: enough to know whether the CDN will hand the file over. */
    private fun probe(url: String): Int = runCatching {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", ShortLinks.MOBILE_USER_AGENT)
            .header("Accept-Language", ShortLinks.ACCEPT_LANGUAGE)
            .header("Referer", "https://www.tiktok.com/")
            .header("Range", "bytes=0-1023")
            .build()
        WebSession.client.newCall(request).execute().use { it.code }
    }.getOrDefault(-1)

    private data class Page(val html: String, val url: String)

    private fun fetch(url: String): Page {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", ShortLinks.MOBILE_USER_AGENT)
            .header("Accept-Language", ShortLinks.ACCEPT_LANGUAGE)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .build()
        return WebSession.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw java.io.IOException("TikTok answered HTTP ${response.code}")
            Page(response.body?.string().orEmpty(), response.request.url.toString())
        }
    }

    /** The page escapes its JSON slashes as \\u002F, so they are put back before use. */
    private fun unescape(value: String): String = value
        .replace("\\u002F", "/")
        .replace("\\u0026", "&")
        .replace("\\/", "/")
        .replace("\\\\", "\\")
}
