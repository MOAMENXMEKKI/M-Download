package com.moamenx.mdownload.download

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Instagram serves nothing to a plain logged-out request, so a post is chased through the
 * three routes a web client uses, in order:
 *
 * 1. the public media info endpoint, addressed by the post's numeric id (the shortcode in
 *    the link is that id written in Instagram's own alphabet);
 * 2. the embed page, which carries the media address in its JSON for posts that allow it;
 * 3. the page's own og:video / og:image tags.
 *
 * When all three come back empty the post really does need an account, and the caller says so.
 */
object Instagram {

    data class Media(
        val mediaUrl: String,
        val title: String,
        val author: String,
        val coverUrl: String,
        val isVideo: Boolean,
        val route: String,
        val code: String = ""
    )

    /** What each route answered, so a failure can be explained instead of guessed at. */
    var lastTrace: String = ""
        private set

    private const val APP_ID = "936619743392459"
    private const val ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val shortcode = Regex("instagram\\.com/(?:[^/]+/)?(?:reel|reels|p|tv)/([A-Za-z0-9_-]+)")
    private val ogVideo = Regex("<meta property=\"og:video\" content=\"([^\"]+)\"")
    private val ogImage = Regex("<meta property=\"og:image\" content=\"([^\"]+)\"")
    private val ogTitle = Regex("<meta property=\"og:title\" content=\"([^\"]*)\"")
    private val ogDescription = Regex("<meta property=\"og:description\" content=\"([^\"]*)\"")
    private val embedVideo = Regex("\"video_url\":\"([^\"]+)\"")
    private val embedImage = Regex("\"display_url\":\"([^\"]+)\"")

    fun isInstagram(url: String): Boolean {
        val host = runCatching { java.net.URI(url.trim()).host.orEmpty().lowercase() }.getOrDefault("")
        return host.contains("instagram.com") || host.contains("instagr.am")
    }

    fun resolve(url: String): Media? {
        val code = shortcode.find(url)?.groupValues?.get(1) ?: run {
            lastTrace = "The link has no post code in it."
            return null
        }
        val trace = StringBuilder()
        val id = mediaId(code)

        fromApi(id)?.let {
            lastTrace = "read from the media info endpoint"
            return it.copy(route = "api", code = code)
        } ?: trace.append("media info: no media; ")

        fromEmbed(code)?.let {
            lastTrace = "read from the embed page"
            return it.copy(route = "embed", code = code)
        } ?: trace.append("embed page: no media; ")

        fromPage(code)?.let {
            lastTrace = "read from the page tags"
            return it.copy(route = "tags", code = code)
        } ?: trace.append("page tags: no media")

        lastTrace = trace.toString()
        return null
    }

    /** Route 1: the same JSON the web client asks for, keyed by the post's numeric id. */
    private fun fromApi(id: String): Media? = runCatching {
        if (id.isBlank()) return null
        val body = get(
            "https://i.instagram.com/api/v1/media/$id/info/",
            mapOf("X-IG-App-ID" to APP_ID, "Accept" to "*/*")
        )
        val item = JSONObject(body).getJSONArray("items").getJSONObject(0)
        val user = item.optJSONObject("user")
        val caption = item.optJSONObject("caption")?.optString("text").orEmpty()
        val author = user?.optString("username").orEmpty()
        val cover = item.optJSONObject("image_versions2")
            ?.optJSONArray("candidates")?.optJSONObject(0)?.optString("url").orEmpty()

        val videos = item.optJSONArray("video_versions")
        if (videos != null && videos.length() > 0) {
            var best = videos.getJSONObject(0).optString("url")
            var bestWidth = videos.getJSONObject(0).optInt("width")
            for (n in 1 until videos.length()) {
                val v = videos.getJSONObject(n)
                if (v.optInt("width") > bestWidth) {
                    best = v.optString("url")
                    bestWidth = v.optInt("width")
                }
            }
            if (best.isNotBlank()) return Media(best, caption, author, cover, true, "api")
        }
        val carousel = item.optJSONArray("carousel_media")
        if (carousel != null && carousel.length() > 0) {
            val first = carousel.getJSONObject(0)
            val v = first.optJSONArray("video_versions")
            if (v != null && v.length() > 0) {
                return Media(v.getJSONObject(0).optString("url"), caption, author, cover, true, "api")
            }
            val img = first.optJSONObject("image_versions2")
                ?.optJSONArray("candidates")?.optJSONObject(0)?.optString("url").orEmpty()
            if (img.isNotBlank()) return Media(img, caption, author, img, false, "api")
        }
        null
    }.getOrNull()

    /** Route 2: the embed page, which some posts still render for anyone. */
    private fun fromEmbed(code: String): Media? = runCatching {
        val html = get(
            "https://www.instagram.com/p/$code/embed/captioned/",
            mapOf("Accept" to "text/html,application/xhtml+xml")
        )
        val title = ogTitle.find(html)?.groupValues?.get(1)?.let(::unescape).orEmpty()
            .ifBlank { ogDescription.find(html)?.groupValues?.get(1)?.let(::unescape).orEmpty() }
        val video = embedVideo.find(html)?.groupValues?.get(1)?.let(::unescape)
        if (video != null && video.startsWith("http")) {
            val cover = embedImage.find(html)?.groupValues?.get(1)?.let(::unescape).orEmpty()
            return Media(video, title, "", cover, true, "embed")
        }
        val image = embedImage.find(html)?.groupValues?.get(1)?.let(::unescape)
        if (image != null && image.startsWith("http")) {
            return Media(image, title, "", image, false, "embed")
        }
        null
    }.getOrNull()

    /** Route 3: the last resort, the tags a link preview uses. */
    private fun fromPage(code: String): Media? = runCatching {
        val html = get("https://www.instagram.com/p/$code/", mapOf("Accept" to "text/html,application/xhtml+xml"))
        val title = ogTitle.find(html)?.groupValues?.get(1)?.let(::unescape).orEmpty()
        val video = ogVideo.find(html)?.groupValues?.get(1)?.let(::unescape)
        if (video != null && video.startsWith("http")) {
            return Media(video, title, "", "", true, "tags")
        }
        val image = ogImage.find(html)?.groupValues?.get(1)?.let(::unescape)
        if (image != null && image.startsWith("http")) {
            return Media(image, title, "", image, false, "tags")
        }
        null
    }.getOrNull()

    private fun get(url: String, headers: Map<String, String>): String {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", ShortLinks.MOBILE_USER_AGENT)
            .header("Accept-Language", ShortLinks.ACCEPT_LANGUAGE)
        headers.forEach { (k, v) -> builder.header(k, v) }
        return client.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) throw java.io.IOException("HTTP ${response.code}")
            response.body?.string().orEmpty()
        }
    }

    /** The shortcode is the media id in base64 with Instagram's own alphabet. */
    fun mediaId(code: String): String {
        var id = 0L
        for (c in code) {
            val index = ALPHABET.indexOf(c)
            if (index < 0) return ""
            id = id * 64 + index
        }
        return id.toString()
    }

    private fun unescape(value: String): String = value
        .replace("\\u0026", "&")
        .replace("\\/", "/")
        .replace("&amp;", "&")
}
