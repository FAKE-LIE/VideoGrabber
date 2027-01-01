package com.videograbber.app.data

import com.videograbber.app.domain.model.PlatformCookieSite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformCookieStoreTest {

    private class Backend {
        val values = mutableMapOf<PlatformCookieSite, String>()
    }

    private fun store(backend: Backend): PlatformCookieStore =
        PlatformCookieStore { site ->
            object : TokenStore {
                override fun hasToken(): Boolean = backend.values.containsKey(site)

                override fun readToken(): String? = backend.values[site]

                override fun saveToken(token: String) {
                    backend.values[site] = token
                }

                override fun deleteToken() {
                    backend.values.remove(site)
                }
            }
        }

    @Test
    fun allSupportedPlatformsArePresentInUiOrder() {
        assertEquals(
            listOf(
                PlatformCookieSite.YOUTUBE,
                PlatformCookieSite.X,
                PlatformCookieSite.TIKTOK,
                PlatformCookieSite.DOUYIN,
                PlatformCookieSite.BILIBILI,
                PlatformCookieSite.INSTAGRAM,
                PlatformCookieSite.REDDIT,
                PlatformCookieSite.VIMEO,
                PlatformCookieSite.XHS,
            ),
            PlatformCookieSite.entries,
        )
    }

    @Test
    fun everyPlatformIsSavedIndependentlyAndSurvivesRestart() {
        val backend = Backend()
        val first = store(backend)

        for (site in PlatformCookieSite.entries) {
            first.saveCookie(site, "session_${site.name}=value_${site.name}")
            assertTrue(first.hasCookie(site))
        }
        assertEquals(PlatformCookieSite.entries.size, backend.values.size)

        val afterRestart = store(backend)
        for (site in PlatformCookieSite.entries) {
            assertEquals(
                "session_${site.name}=value_${site.name}",
                afterRestart.readCookie(site),
            )
            assertTrue(afterRestart.hasCookie(site))
        }
    }

    @Test
    fun modifyingOrDeletingOnePlatformDoesNotAffectAnother() {
        val store = store(Backend())
        store.saveCookie(PlatformCookieSite.YOUTUBE, "SID=old")
        store.saveCookie(PlatformCookieSite.X, "auth_token=x-value")
        store.saveCookie(PlatformCookieSite.XHS, "web_session=xhs-value")

        store.saveCookie(PlatformCookieSite.YOUTUBE, "SID=new")
        store.deleteCookie(PlatformCookieSite.X)

        assertEquals("SID=new", store.readCookie(PlatformCookieSite.YOUTUBE))
        assertNull(store.readCookie(PlatformCookieSite.X))
        assertFalse(store.hasCookie(PlatformCookieSite.X))
        assertEquals("web_session=xhs-value", store.readCookie(PlatformCookieSite.XHS))
    }

    @Test
    fun invalidCookieHeadersAreRejected() {
        val store = store(Backend())
        for (invalid in listOf("", "invalid", "a=b; broken", "Cookie:")) {
            assertThrows(IllegalArgumentException::class.java) {
                store.saveCookie(PlatformCookieSite.YOUTUBE, invalid)
            }
        }
    }

    @Test
    fun cookieHeaderCanBePastedMultiLineAndWithPrefix() {
        val store = store(Backend())
        store.saveCookie(
            PlatformCookieSite.YOUTUBE,
            "Cookie: SID=one;\nHSID=two;\n  SSID=three",
        )

        assertEquals("SID=one; HSID=two;   SSID=three", store.readCookie(PlatformCookieSite.YOUTUBE))
        assertTrue(store.savedFingerprint(PlatformCookieSite.YOUTUBE) != null)
    }
}
