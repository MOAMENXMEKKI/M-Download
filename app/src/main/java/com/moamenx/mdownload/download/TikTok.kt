package com.moamenx.mdownload.download

import okhttp3.Request
import org.json.JSONObject

/**
 * TikTok's own page carries the item as JSON: the post id, the author, and the file
 * addresses. The page the app reads with a phone browser identity gives the play stream,
 * which is the clean file. The download stream is the copy TikTok stamps with its logo and
 * the author's handle, so it is only used when nothing else answers. The bitrate list on the
 * desktop page names the same streams with their bitrates; the highest bitrate entry is the
 * one to take.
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

    private const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36"

    private val playAddr = Regex("\"playAddr\":\"([^\"]+)\"")
    private val downloadAddr = Regex("\"downloadAddr\":\"([^\"]+)\"")
    private val desc = Regex("\"desc\":\"([^\"]{0,300})\"")
    private val author = Regex("\"uniqueId\":\"([^\"]+)\"")
    private val cover = Regex("\"originCover\":\"([^\"]+)\"")
    private val ogTitle = Regex("<meta property=\"og:title\" content=\"([^\"]*)\"")
    private val imageUrl = Regex("\"url\":\"(https:[^\"]+?)\"")
    private val handleInUrl = Regex("tiktok\\.com/@([A-Za-z0-9_.]+)")
    private val idInUrl = Regex("/video/(\\d+)")

    /** One post, as the page describes it. */
    private data class Item(
        val id: String,
        val author: String,
        val title: String,
        val cover: String,
        /** File addresses in the order they should be tried: clean first, stamped last. */
        val candidates: List<String>,
        val hasBitrates: Boolean
    )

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

        var item = parseItem(html, page.url)
        // The phone page carries the play stream but not the bitrate list. One extra read of
        // the same post on the desktop page, which does carry it, so the highest bitrate
        // entry is known rather than assumed.
        if (item != null && !item.hasBitrates && item.id.isNotBlank() && item.author.isNotBlank()) {
            val canonical = "https://www.tiktok.com/@${item.author}/video/${item.id}"
            val desk = runCatching { fetch(canonical, DESKTOP_USER_AGENT) }.getOrNull()
            val richer = desk?.let { parseItem(it.html, it.url) }
            if (richer != null && richer.hasBitrates && richer.candidates.isNotEmpty()) item = richer
        }

        if (item != null && item.candidates.isNotEmpty()) {
            val live = firstThatAnswers(item.candidates, page.url)
            if (live == null) return null
            return Media(
                mediaUrl = live,
                title = item.title.ifBlank {
                    ogTitle.find(html)?.groupValues?.get(1)?.let(::unescape)?.trim().orEmpty()
                },
                author = item.author,
                coverUrl = item.cover,
                isVideo = true,
                videoId = item.id
            )
        }

        // The page's JSON was not where it usually is: read the addresses as plain text,
        // clean stream first, and keep going rather than fail.
        val loose = listOfNotNull(
            playAddr.find(html)?.groupValues?.get(1)?.let(::unescape),
            downloadAddr.find(html)?.groupValues?.get(1)?.let(::unescape)
        ).filter { it.startsWith("http") }
        if (loose.isNotEmpty()) {
            val live = firstThatAnswers(loose, page.url) ?: return null
            val who = handleInUrl.find(url)?.groupValues?.get(1)
                ?: author.find(html)?.groupValues?.get(1).orEmpty()
            val id = idInUrl.find(page.url)?.groupValues?.get(1)
                ?: idInUrl.find(url)?.groupValues?.get(1).orEmpty()
            val title = ogTitle.find(html)?.groupValues?.get(1)?.let(::unescape)?.trim().orEmpty()
                .ifBlank { desc.find(html)?.groupValues?.get(1)?.let(::unescape)?.trim().orEmpty() }
            return Media(live, title, who, cover.find(html)?.groupValues?.get(1)?.let(::unescape).orEmpty(), true, id)
        }

        // A photo post: the page lists its images instead of a play address.
        val photo = imageUrl.find(html)?.groupValues?.get(1)?.let(::unescape)
        if (photo != null && photo.startsWith("http")) {
            return Media(photo, "", handleInUrl.find(url)?.groupValues?.get(1).orEmpty(), photo, isVideo = false)
        }
        return null
    }

    /** The post object out of the page's rehydration JSON, or the first itemStruct it holds. */
    private fun parseItem(html: String, pageUrl: String): Item? {
        val obj = itemObject(html) ?: return null
        return runCatching {
            val id = obj.optString("id").ifBlank {
                idInUrl.find(pageUrl)?.groupValues?.get(1).orEmpty()
            }
            val who = obj.optJSONObject("author")?.optString("uniqueId").orEmpty()
            val video = obj.optJSONObject("video")
            val candidates = mutableListOf<String>()
            val bits = video?.optJSONArray("bitrateInfo")
            if (bits != null) {
                // Highest bitrate first. This is the clean stream, not the stamped download.
                (0 until bits.length())
                    .mapNotNull { bits.optJSONObject(it) }
                    .sortedByDescending { it.optInt("Bitrate") }
                    .forEach { entry ->
                        entry.optJSONObject("PlayAddr")?.optJSONArray("UrlList")?.let { list ->
                            if (list.length() > 0) candidates.add(list.optString(0))
                        }
                    }
            }
            listOf("playAddr", "downloadAddr").forEach { key ->
                val value = video?.optString(key).orEmpty()
                if (value.isNotBlank()) candidates.add(value)
            }
            Item(
                id = id,
                author = who,
                title = obj.optString("desc"),
                cover = video?.optString("originCover").orEmpty(),
                candidates = candidates.filter { it.startsWith("http") }.distinct(),
                hasBitrates = bits != null && bits.length() > 0
            )
        }.getOrNull()
    }

    /** Digs the post object out of whichever page shape TikTok served. */
    private fun itemObject(html: String): JSONObject? {
        val scope = findObject(html, "__DEFAULT_SCOPE__")?.let {
            runCatching { JSONObject(it) }.getOrNull()
        }
        if (scope != null) {
            val holders = listOf("webapp.reflow.video.detail", "webapp.video-detail")
            for (key in holders) {
                val item = scope.optJSONObject(key)
                    ?.optJSONObject("itemInfo")
                    ?.optJSONObject("itemStruct")
                if (item != null) return item
            }
        }
        val direct = findObject(html, "itemStruct")?.let { runCatching { JSONObject(it) }.getOrNull() }
        return direct
    }

    /** The raw JSON object that follows `"key":` in the page source, braces balanced. */
    private fun findObject(html: String, key: String): String? {
        val at = html.indexOf("\"$key\"")
        if (at < 0) return null
        val colon = html.indexOf(':', at)
        if (colon < 0) return null
        var start = colon + 1
        while (start < html.length && html[start].isWhitespace()) start++
        if (start >= html.length || html[start] != '{') return null
        var depth = 0
        var inString = false
        var escaped = false
        for (i in start until html.length) {
            val c = html[i]
            if (inString) {
                when {
                    escaped -> escaped = false
                    c == '\\' -> escaped = true
                    c == '"' -> inString = false
                }
            } else {
                when (c) {
                    '"' -> inString = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) return html.substring(start, i + 1)
                    }
                }
            }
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

    private fun fetch(url: String, userAgent: String = ShortLinks.MOBILE_USER_AGENT): Page {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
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
