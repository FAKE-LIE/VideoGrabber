package com.videograbber.app.download

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedCookieTest {

    @Test
    fun filtersNetscapeCookiesByDomainPathSecurityAndExpiry() {
        val future = 4_102_444_800L
        val cookies = NetscapeCookieParser.parse(
            listOf(
                "example.test\tFALSE\t/\tFALSE\t$future\thostOnly\thost",
                ".example.test\tTRUE\t/\tFALSE\t$future\tparent\tparent",
                "example.test\tFALSE\t/media\tFALSE\t$future\tpathOnly\tpath",
                "example.test\tFALSE\t/\tTRUE\t$future\tsecureOnly\tsecure",
                "example.test\tFALSE\t/\tFALSE\t1\texpired\texpired",
                "#HttpOnly_.example.test\tTRUE\t/\tFALSE\t$future\thttpOnly\tyes",
            ).joinToString("\n").toByteArray()
        )
        val byName = cookies.associateBy { it.name }

        assertTrue(byName.getValue("hostOnly").matches("https://example.test/a".toHttpUrl()))
        assertFalse(byName.getValue("hostOnly").matches("https://sub.example.test/a".toHttpUrl()))
        assertTrue(byName.getValue("parent").matches("https://sub.example.test/a".toHttpUrl()))

        assertTrue(byName.getValue("pathOnly").matches("https://example.test/media/a.mp4".toHttpUrl()))
        assertFalse(byName.getValue("pathOnly").matches("https://example.test/media2/a.mp4".toHttpUrl()))
        assertFalse(byName.getValue("pathOnly").matches("https://example.test/other.mp4".toHttpUrl()))

        assertFalse(byName.getValue("secureOnly").matches("http://example.test/a".toHttpUrl()))
        assertTrue(byName.getValue("secureOnly").matches("https://example.test/a".toHttpUrl()))
        assertFalse(byName.getValue("expired").matches("https://example.test/a".toHttpUrl()))

        assertTrue(byName.getValue("httpOnly").matches("https://example.test/a".toHttpUrl()))
    }
}
