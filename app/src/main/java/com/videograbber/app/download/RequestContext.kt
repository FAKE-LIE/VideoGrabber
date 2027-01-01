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
            val raw = runCatching { CookieManager.getInstance().getCookie(url.toString()) }
                .getOrNull() ?: return emptyList()
            return raw.split(";").mapNotNull { Cookie.parse(url, it.trim()) }
        }

        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            runCatching {
                val manager = CookieManager.getInstance()
                cookies.forEach { manager.setCookie(url.toString(), it.toString()) }
            }
        }
    }

    private val cookieClient: OkHttpClient by lazy {
        VideoExtractor.httpClient.newBuilder().cookieJar(WebCookieJar).build()
    }

    fun client(candidate: VideoCandidate): OkHttpClient =
        if (candidate.useWebCookies) cookieClient else VideoExtractor.httpClient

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
