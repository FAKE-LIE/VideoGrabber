package com.videograbber.app.download

import android.webkit.CookieManager
import com.videograbber.app.domain.model.VideoCandidate
import com.videograbber.app.extract.VideoExtractor
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

/** 下载请求的统一构造。Cookie 按目标网址即时读取，不保存、不写日志。 */
object RequestContext {

    private object WebCookieJar : CookieJar {
        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            return webCookies(url)
        }

        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            runCatching {
                val manager = CookieManager.getInstance()
                cookies.forEach { manager.setCookie(url.toString(), it.toString()) }
            }
        }
    }

    /**
     * Fallback attempt: merge WebView cookies with settings cookies by name.
     * Same-name settings cookies win. It deliberately does not write response
     * cookies back to WebView.
     */
    private class FallbackCookieJar(
        private val includeWebCookies: Boolean,
        private val savedCookies: List<SavedCookie>,
    ) : CookieJar {
        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val now = System.currentTimeMillis()
            val merged = linkedMapOf<String, Cookie>()
            if (includeWebCookies) {
                webCookies(url).forEach { merged[it.name] = it }
            }

            // Broad matches are applied first; more specific matches win.
            savedCookies
                .filter { it.matches(url, now) }
                .sortedWith(
                    compareBy<SavedCookie> { if (it.includeSubdomains) 0 else 1 }
                        .thenBy { it.domain.trimStart('.').length }
                        .thenBy { it.path.length }
                )
                .forEach { saved ->
                    saved.toCookie(url)?.let { merged[it.name] = it }
                }
            return merged.values.toList()
        }

        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            // The fallback uses the saved file and must not mutate WebView.
        }
    }

    private val cookieClient: OkHttpClient by lazy {
        VideoExtractor.httpClient.newBuilder().cookieJar(WebCookieJar).build()
    }

    fun client(candidate: VideoCandidate): OkHttpClient =
        if (candidate.useWebCookies) cookieClient else VideoExtractor.httpClient

    internal fun client(
        candidate: VideoCandidate,
        savedCookies: List<SavedCookie>,
    ): OkHttpClient {
        val jar = FallbackCookieJar(
            includeWebCookies = candidate.useWebCookies,
            savedCookies = savedCookies,
        )
        return VideoExtractor.httpClient.newBuilder()
            .cookieJar(jar)
            .build()
    }

    private fun webCookies(url: HttpUrl): List<Cookie> {
        val raw = runCatching { CookieManager.getInstance().getCookie(url.toString()) }
            .getOrNull() ?: return emptyList()
        return raw.split(";").mapNotNull { Cookie.parse(url, it.trim()) }
    }

    fun request(url: String, candidate: VideoCandidate, defaultUa: String): Request {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", candidate.userAgent.ifBlank { defaultUa })
        // toHttpUrlOrNull 会转义中文，避免请求头非法
        candidate.referer.toHttpUrlOrNull()?.let { builder.header("Referer", it.toString()) }
        if (candidate.origin.startsWith("http")) {
            candidate.origin.toHttpUrlOrNull()?.let {
                builder.header("Origin", it.toString().trimEnd('/'))
            }
        }
        return builder.build()
    }
}
