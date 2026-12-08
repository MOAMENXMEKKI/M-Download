package com.moamenx.mdownload.download

import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Short share links hide the real address: vt.tiktok.com, youtu.be, pin.it, bit.ly and
 * friends. The engine can follow most of them, but the app needs the real URL to pick the
 * right extractor, to know what kind of file it is, and to show where it came from. So the
 * redirect is followed here first, with a mobile browser identity, before anything else runs.
 */
object ShortLinks {

    /** The identity a phone browser sends. These sites serve different HTML to anything else. */
    const val MOBILE_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/126.0.0.0 Mobile Safari/537.36"

    const val ACCEPT_LANGUAGE = "en-US,en;q=0.9"

    private val hosts = setOf(
        "vt.tiktok.com", "vm.tiktok.com", "youtu.be", "pin.it", "t.co", "bit.ly", "tinyurl.com",
        "fb.watch", "redd.it", "instagr.am", "l.instagram.com", "dai.ly", "spoti.fi", "is.gd",
        "cutt.ly", "rebrand.ly", "t.ly", "shorturl.at", "goo.gl", "ow.ly", "buff.ly", "rb.gy"
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun isShort(url: String): Boolean {
        val host = hostOf(url)
        if (host.isBlank()) return false
        return hosts.any { host == it || host.endsWith(".$it") }
    }

    /** Follows the redirects and returns the final address, or the original when that fails. */
    fun expand(url: String): String {
        if (!isShort(url)) return url
        return runCatching {
            val request = Request.Builder()
                .url(url.trim())
                .header("User-Agent", MOBILE_USER_AGENT)
                .header("Accept-Language", ACCEPT_LANGUAGE)
                .build()
            client.newCall(request).execute().use { response ->
                response.request.url.toString()
            }
        }.getOrDefault(url)
    }

    private fun hostOf(url: String): String =
        runCatching { java.net.URI(url.trim()).host.orEmpty().lowercase() }.getOrDefault("")
}
