package com.videograbber.app.extract

import com.videograbber.app.domain.model.PlatformCookieSite
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.Locale

/**
 * Cookie host policy for every optional platform Cookie header.
 * Hosts are checked from the parsed URL, never with string contains().
 */
internal object PlatformCookiePolicy {
    fun isOfficialHost(host: String, site: PlatformCookieSite): Boolean {
        val normalized = host.trim().lowercase(Locale.ROOT)
        return site.cookieDomains.any { domain ->
            normalized == domain || normalized.endsWith(".$domain")
        }
    }

    fun canSendCookie(url: HttpUrl, site: PlatformCookieSite): Boolean =
        url.isHttps && isOfficialHost(url.host, site)

    fun canSendCookie(url: String, site: PlatformCookieSite): Boolean =
        url.toHttpUrlOrNull()?.let { canSendCookie(it, site) } ?: false
}
