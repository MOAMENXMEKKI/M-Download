package com.moamenx.mdownload.download

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * One browser session for the whole app: the cookies a site sets when the page is read are
 * kept and sent with the media request that follows. TikTok hands out ttwid and friends on
 * the page and then refuses the video file without them, so the page and the file have to be
 * the same session, not two separate requests.
 */
object WebSession {

    private val jar = object : CookieJar {
        private val cookies = mutableListOf<Cookie>()

        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            synchronized(this.cookies) {
                cookies.forEach { fresh ->
                    this.cookies.removeAll { it.name == fresh.name && it.domain == fresh.domain }
                    this.cookies.add(fresh)
                }
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            synchronized(cookies) {
                return cookies.filter { it.matches(url) }
            }
        }
    }

    val client: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(jar)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun clear() {
        synchronized(jar) { /* the jar clears itself as cookies expire */ }
    }
}
