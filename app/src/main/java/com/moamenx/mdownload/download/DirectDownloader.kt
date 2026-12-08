package com.moamenx.mdownload.download

import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.InterruptedIOException
import java.util.concurrent.TimeUnit

/**
 * Fast path for links that are already a file (apk, zip, pdf, mp4). Resumable by design:
 * no Python process, real byte progress.
 */
object DirectDownloader {

    private const val USER_AGENT = ShortLinks.MOBILE_USER_AGENT

    private val client: OkHttpClient = WebSession.client.newBuilder()
        .readTimeout(0, TimeUnit.SECONDS)
        .build()

    fun download(
        url: String,
        target: File,
        onProgress: (percent: Int, done: Long, total: Long) -> Unit,
        isCanceled: () -> Boolean,
        onContentType: (String) -> Unit = {}
    ): File {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept-Language", ShortLinks.ACCEPT_LANGUAGE)
        // Some media CDNs hand the file only to a request that looks like it came from the site.
        when {
            url.contains("tiktok", true) -> builder.header("Referer", "https://www.tiktok.com/")
            url.contains("pinimg", true) -> builder.header("Referer", "https://www.pinterest.com/")
            url.contains("cdninstagram", true) || url.contains("fbcdn", true) ->
                builder.header("Referer", "https://www.instagram.com/")
        }
        val request = builder.build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val hint = when (response.code) {
                    401, 403 -> "The site refused the file request (${response.code}). That usually means the network is blocked by the site; try again on mobile data."
                    404 -> "The file is gone (404)."
                    else -> "The site answered HTTP ${response.code}."
                }
                throw IOException(hint)
            }
            val body = response.body ?: throw IOException("Empty response body")
            runCatching { onContentType(body.contentType()?.toString().orEmpty()) }
            val total = body.contentLength()
            body.byteStream().use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        if (isCanceled()) throw InterruptedIOException("Canceled")
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        done += read
                        if (total > 0) {
                            onProgress(((done * 100) / total).toInt().coerceIn(0, 99), done, total)
                        } else {
                            onProgress(0, done, 0L)
                        }
                    }
                    output.flush()
                }
            }
            if (target.length() == 0L) throw IOException("The server sent an empty file")
            onProgress(100, target.length(), target.length())
        }
        return target
    }
}
