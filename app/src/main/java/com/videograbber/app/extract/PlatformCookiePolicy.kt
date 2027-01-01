package com.videograbber.app.extract

import com.videograbber.app.domain.model.PlatformCookieSite
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.Locale

/**
 * Cookie host policy for the two optional platform Cookie headers.
 * Hosts are checked from the parsed URL, never with string contains().
 */
internal object PlatformCookiePolicy {
    private val officialDomains = mapOf(
        PlatformCookieSite.XHS to listOf("xiaohongshu.com"),
        PlatformCookieSite.DOUYIN to listOf("douyin.com", "iesdouyin.com"),
    )

    fun isOfficialHost(host: String, site: PlatformCookieSite): Boolean {
        val normalized = host.trim().lowercase(Locale.ROOT)
        return officialDomains[site].orEmpty().any { domain ->
            normalized == domain || normalized.endsWith(".$domain")
        }
    }

    fun canSendCookie(url: HttpUrl, site: PlatformCookieSite): Boolean =
        url.isHttps && isOfficialHost(url.host, site)

    fun canSendCookie(url: String, site: PlatformCookieSite): Boolean =
        url.toHttpUrlOrNull()?.let { canSendCookie(it, site) } ?: false
}
