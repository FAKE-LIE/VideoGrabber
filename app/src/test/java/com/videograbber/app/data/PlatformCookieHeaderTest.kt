package com.videograbber.app.data

import com.videograbber.app.domain.model.PlatformCookieSite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformCookieHeaderTest {

    @Test
    fun parsesSingleLineAndMultiLineCookieHeaders() {
        assertEquals(
            listOf("SID" to "one", "HSID" to "two", "token" to "a=b"),
            PlatformCookieHeader.parse("Cookie: SID=one;\nHSID=two; token=a=b"),
        )
        assertEquals(
            listOf("a" to "1", "b" to "2"),
            PlatformCookieHeader.parse("a=1; b=2;"),
        )
        assertNull(PlatformCookieHeader.parse("SID"))
        assertNull(PlatformCookieHeader.parse(""))
        assertFalse(PlatformCookieHeader.isValidCookie("a=b; broken"))
    }

    @Test
    fun fingerprintIgnoresPrefixWhitespaceAndLineBreaksButDetectsChanges() {
        val a = PlatformCookieHeader.fingerprint("Cookie: SID=one;\n HSID=two")
        val b = PlatformCookieHeader.fingerprint("SID=one; HSID=two")
        val c = PlatformCookieHeader.fingerprint("SID=one; HSID=changed")

        assertNotNull(a)
        assertEquals(a, b)
        assertTrue(a != c)
        assertNull(PlatformCookieHeader.fingerprint("invalid"))
    }

    @Test
    fun netscapeFileOnlyContainsOfficialDomainsForEachPlatform() {
        val raw = "SID=secret_value; token=a=b"
        for (site in PlatformCookieSite.entries) {
            val text = PlatformCookieHeader.toNetscape(site, raw)
            assertNotNull(text)
            text!!
            for (domain in site.cookieDomains) {
                assertTrue(
                    "$site missing $domain: $text",
                    text.contains(".${domain}\tTRUE\t/\tTRUE\t0\tSID\tsecret_value\n"),
                )
                assertTrue(
                    "$site missing second cookie for $domain",
                    text.contains(".${domain}\tTRUE\t/\tTRUE\t0\ttoken\ta=b\n"),
                )
            }
            for (other in PlatformCookieSite.entries.filter { it != site }) {
                for (domain in other.cookieDomains) {
                    if (domain !in site.cookieDomains) {
                        assertFalse(
                            "$site leaked $domain",
                            text.contains("\t$domain\t") || text.contains(".$domain\t"),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun youtubeCookieFileIsScopedToYoutubeAndNotCdnOrFakeHosts() {
        val text = PlatformCookieHeader.toNetscape(
            PlatformCookieSite.YOUTUBE,
            "SID=secret",
        )!!
        assertTrue(text.contains(".youtube.com\tTRUE\t/\tTRUE\t0\tSID\tsecret\n"))
        assertFalse(text.contains("googlevideo.com"))
        assertFalse(text.contains("youtube.com.evil"))
        assertFalse(text.contains("youtu.be"))
    }

    @Test
    fun globalCookieFileIsPreservedWhenPlatformCookieIsAppended() {
        val global = "# Netscape HTTP Cookie File\n.example.com\tTRUE\t/\tTRUE\t0\tglobal\tvalue\n"
            .toByteArray(Charsets.UTF_8)
        val merged = PlatformCookieHeader.mergeNetscape(
            globalCookieFile = global,
            site = PlatformCookieSite.YOUTUBE,
            platformCookieHeader = "SID=platform",
        )
        assertNotNull(merged)

        val text = String(merged!!, Charsets.UTF_8)
        assertTrue(text.contains(".example.com\tTRUE\t/\tTRUE\t0\tglobal\tvalue\n"))
        assertTrue(text.contains(".youtube.com\tTRUE\t/\tTRUE\t0\tSID\tplatform\n"))
    }

    @Test
    fun platformNameMappingCoversEverySupportedSite() {
        for (site in PlatformCookieSite.entries) {
            assertEquals(site, PlatformCookieSite.fromPlatformName(site.platformName))
        }
        assertNull(PlatformCookieSite.fromPlatformName("微信视频号（不支持）"))
    }
}
