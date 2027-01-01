package com.videograbber.app.extract

import com.videograbber.app.domain.model.PlatformCookieSite
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Fetches public platform pages without following redirects automatically.
 * Every hop rebuilds the request, so Cookie is added only for HTTPS URLs on
 * the official host whitelist for that platform.
 */
internal object PlatformWebClient {
    internal const val MAX_REDIRECTS = 8
    private val redirectCodes = setOf(300, 301, 302, 303, 307, 308)

    internal val defaultClient: OkHttpClient by lazy {
        VideoExtractor.httpClient.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    data class Page(
        val finalUrl: String,
        val html: String,
    )

    fun fetch(
        rawUrl: String,
        site: PlatformCookieSite,
        cookieHeader: String,
        headers: Map<String, String> = emptyMap(),
        client: OkHttpClient = defaultClient,
        maxRedirects: Int = MAX_REDIRECTS,
    ): Page? {
        if (maxRedirects < 0) return null
        val effectiveClient = if (client.followRedirects || client.followSslRedirects) {
            client.newBuilder()
                .followRedirects(false)
                .followSslRedirects(false)
                .build()
        } else {
            client
        }
        var current = rawUrl.toHttpUrlOrNull() ?: return null
        var redirects = 0

        while (true) {
            val request = buildRequest(
                url = current,
                site = site,
                cookieHeader = cookieHeader,
                headers = headers,
            )
            var nextUrl: HttpUrl? = null
            var page: Page? = null
            var failed = false

            effectiveClient.newCall(request).execute().use { response ->
                when {
                    response.code in redirectCodes -> {
                        val location = response.header("Location")
                        val resolved = location?.let { current.resolve(it) }
                        if (resolved == null || (resolved.scheme != "http" && resolved.scheme != "https")) {
                            failed = true
                        } else {
                            nextUrl = resolved
                        }
                    }

                    !response.isSuccessful -> failed = true
                    else -> {
                        page = Page(
                            finalUrl = current.toString(),
                            html = response.body?.string().orEmpty(),
                        )
                    }
                }
            }

            if (failed) return null
            page?.let { return it }
            val redirectTarget = nextUrl ?: return null
            if (redirects >= maxRedirects) return null
            redirects++
            current = redirectTarget
        }
    }

    internal fun buildRequest(
        url: HttpUrl,
        site: PlatformCookieSite,
        cookieHeader: String,
        headers: Map<String, String>,
    ): Request {
        val builder = Request.Builder().url(url)
        headers.forEach { (name, value) ->
            // Callers cannot inject an unchecked Cookie header through the map.
            if (!name.equals("Cookie", ignoreCase = true)) {
                builder.header(name, value)
            }
        }
        if (
            cookieHeader.isNotBlank() &&
            PlatformCookiePolicy.canSendCookie(url, site)
        ) {
            builder.header("Cookie", cookieHeader)
        }
        return builder.build()
    }
}
