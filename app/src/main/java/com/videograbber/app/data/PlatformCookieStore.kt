package com.videograbber.app.data

import android.content.Context
import com.videograbber.app.domain.model.PlatformCookieSite

/**
 * Stores the user-provided Cookie request headers for Xiaohongshu and Douyin.
 * Values are encrypted with Android Keystore and are never written to logs.
 */
class PlatformCookieStore(context: Context) {

    private val appContext = context.applicationContext

    private val xhsStorage = TokenSecureStorage(
        context = appContext,
        keyAlias = "videograbber_xhs_cookie_key",
        tokenFileName = "xhs_cookie.enc",
        tempFileName = "xhs_cookie.tmp",
        backupFileName = "xhs_cookie.bak",
    )

    private val douyinStorage = TokenSecureStorage(
        context = appContext,
        keyAlias = "videograbber_douyin_cookie_key",
        tokenFileName = "douyin_cookie.enc",
        tempFileName = "douyin_cookie.tmp",
        backupFileName = "douyin_cookie.bak",
    )

    fun hasCookie(site: PlatformCookieSite): Boolean =
        storage(site).hasToken()

    fun readCookie(site: PlatformCookieSite): String? =
        storage(site).readToken()

    fun saveCookie(site: PlatformCookieSite, raw: String) {
        val value = normalize(raw)
        require(value.isNotBlank()) {
            "Cookie cannot be empty"
        }
        storage(site).saveToken(value)
    }

    fun deleteCookie(site: PlatformCookieSite) {
        storage(site).deleteToken()
    }

    private fun storage(site: PlatformCookieSite): TokenSecureStorage = when (site) {
        PlatformCookieSite.XHS -> xhsStorage
        PlatformCookieSite.DOUYIN -> douyinStorage
    }

    private fun normalize(raw: String): String {
        val compact = raw
            .replace("\r", "")
            .replace("\n", " ")
            .trim()
        return if (compact.startsWith("Cookie:", ignoreCase = true)) {
            compact.substringAfter(':').trim()
        } else {
            compact
        }
    }
}
