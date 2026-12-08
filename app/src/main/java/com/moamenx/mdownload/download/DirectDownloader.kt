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

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .build()

    fun download(
        url: String,
        target: File,
        onProgress: (percent: Int, done: Long, total: Long) -> Unit,
        isCanceled: () -> Boolean
    ): File {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Server answered HTTP ${response.code}")
            val body = response.body ?: throw IOException("Empty response body")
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
