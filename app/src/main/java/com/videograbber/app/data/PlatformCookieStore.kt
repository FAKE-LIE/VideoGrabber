package com.videograbber.app.data

import android.content.Context
import com.videograbber.app.domain.model.PlatformCookieSite
import java.util.Locale

/**
 * Stores one independently encrypted Cookie request header per supported
 * platform. Production uses the existing Android Keystore-backed
 * [TokenSecureStorage]; the internal constructor permits storage logic tests.
 */
class PlatformCookieStore internal constructor(
    private val storageFactory: (PlatformCookieSite) -> TokenStore,
) {

    constructor(context: Context) : this({ site ->
        createStorage(context.applicationContext, site)
    })

    private val storages: Map<PlatformCookieSite, TokenStore> by lazy {
        PlatformCookieSite.entries.associateWith(storageFactory)
    }

    fun hasCookie(site: PlatformCookieSite): Boolean =
        storage(site).hasToken()

    fun readCookie(site: PlatformCookieSite): String? =
        storage(site).readToken()

    fun saveCookie(site: PlatformCookieSite, raw: String) {
        val value = PlatformCookieHeader.normalize(raw)
        require(PlatformCookieHeader.isValidCookie(value)) {
            "Invalid Cookie header"
        }
        storage(site).saveToken(value)
    }

    fun deleteCookie(site: PlatformCookieSite) {
        storage(site).deleteToken()
    }

    fun savedFingerprint(site: PlatformCookieSite): String? =
        readCookie(site)?.let(PlatformCookieHeader::fingerprint)

    private fun storage(site: PlatformCookieSite): TokenStore =
        storages.getValue(site)

    companion object {
        private fun createStorage(
            context: Context,
            site: PlatformCookieSite,
        ): TokenStore {
            val prefix = site.name.lowercase(Locale.ROOT)
            return TokenSecureStorage(
                context = context,
                keyAlias = "videograbber_${prefix}_cookie_key",
                tokenFileName = "${prefix}_cookie.enc",
                tempFileName = "${prefix}_cookie.tmp",
                backupFileName = "${prefix}_cookie.bak",
            )
        }
    }
}
