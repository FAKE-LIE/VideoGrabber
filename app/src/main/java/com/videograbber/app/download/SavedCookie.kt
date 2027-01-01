package com.videograbber.app.download

import android.content.Context
import com.videograbber.app.data.CookieSecureStorage
import okhttp3.Cookie
import okhttp3.HttpUrl

/**
 * A cookie from a Netscape cookies.txt file.
 *
 * Values are kept in memory only. Callers must filter by target URL before
 * creating an OkHttp Cookie; this class never writes values to storage or logs.
 */
internal data class SavedCookie(
    val name: String,
    val value: String,
    val domain: String,
    val includeSubdomains: Boolean,
    val path: String,
    val secure: Boolean,
    val expiresAtSeconds: Long,
) {
    fun matches(
        url: HttpUrl,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        if (name.isBlank()) return false
        if (expiresAtSeconds > 0L && expiresAtSeconds <= nowMillis / 1000L) {
            return false
        }
        if (secure && !url.isHttps) return false

        val host = url.host.lowercase()
        val cookieDomain = domain.trimStart('.').lowercase()
        if (cookieDomain.isBlank()) return false
        val domainMatches = if (includeSubdomains || domain.startsWith('.')) {
            host == cookieDomain || host.endsWith(".$cookieDomain")
        } else {
            host == cookieDomain
        }
        if (!domainMatches) return false

        val requestPath = url.encodedPath.ifEmpty { "/" }
        val cookiePath = path.ifEmpty { "/" }
        if (requestPath == cookiePath) return true
        if (!requestPath.startsWith(cookiePath)) return false
        return cookiePath.endsWith('/') ||
            requestPath.getOrNull(cookiePath.length) == '/'
    }

    fun toCookie(url: HttpUrl): Cookie? =
        Cookie.parse(url, "$name=$value")
}

internal object NetscapeCookieParser {
    private const val HTTP_ONLY_PREFIX = "#HttpOnly_"

    fun parse(bytes: ByteArray): List<SavedCookie> {
        val text = bytes.toString(Charsets.UTF_8)
        val cookies = ArrayList<SavedCookie>()
        for (rawLine in text.lineSequence()) {
            var line = rawLine.removeSuffix("\r")
            if (line.isBlank()) continue

            if (line.startsWith(HTTP_ONLY_PREFIX)) {
                line = line.removePrefix(HTTP_ONLY_PREFIX)
            } else if (line.startsWith('#')) {
                continue
            }

            val fields = line.split('\t', limit = 7)
            if (fields.size != 7) continue

            val domain = fields[0].trim()
            val includeSubdomains = fields[1].equals("TRUE", ignoreCase = true)
            val path = fields[2]
            val secure = fields[3].equals("TRUE", ignoreCase = true)
            val expiresAtSeconds = fields[4].toLongOrNull() ?: continue
            val name = fields[5]
            val value = fields[6]
            if (domain.isBlank() || name.isBlank() || !path.startsWith('/')) {
                continue
            }

            cookies += SavedCookie(
                name = name,
                value = value,
                domain = domain,
                includeSubdomains = includeSubdomains,
                path = path,
                secure = secure,
                expiresAtSeconds = expiresAtSeconds,
            )
        }
        return cookies
    }
}

/**
 * Lazily loads the encrypted settings cookie file once per download.
 */
internal class CookieFallbackSession(
    context: Context,
    private val cookieBytesReader: () -> ByteArray? = {
        runCatching {
            CookieSecureStorage(context.applicationContext).readCookies()
        }.getOrNull()
    },
) {
    @Volatile
    private var loaded = false

    @Volatile
    private var cookies: List<SavedCookie> = emptyList()

    @Volatile
    var active: Boolean = false
        private set

    fun all(): List<SavedCookie> {
        if (!loaded) {
            synchronized(this) {
                if (!loaded) {
                    cookies = cookieBytesReader()
                        ?.let(NetscapeCookieParser::parse)
                        .orEmpty()
                    loaded = true
                }
            }
        }
        return cookies
    }

    fun activate() {
        active = true
    }
}
