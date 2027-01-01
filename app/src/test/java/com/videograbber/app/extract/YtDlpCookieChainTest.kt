package com.videograbber.app.extract

import com.videograbber.app.data.PlatformCookieHeader
import com.videograbber.app.domain.model.PlatformCookieSite
import com.yausername.youtubedl_android.YoutubeDLRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class YtDlpCookieChainTest {

    @Test
    fun youtubeCookieIsWrittenToScopedFileAndPassedToYtDlpRequest() {
        val site = PlatformCookieSite.fromPlatformName("YouTube")
        assertEquals(PlatformCookieSite.YOUTUBE, site)

        val bytes = PlatformCookieHeader.mergeNetscape(
            globalCookieFile = null,
            site = site,
            platformCookieHeader = "SID=video-secret; HSID=second",
        )
        val file = File.createTempFile("ytdlp-youtube-", ".txt")
        try {
            file.writeBytes(bytes!!)
            val request = YoutubeDLRequest("https://www.youtube.com/watch?v=test")
            YtDlpEngine.applyCookieOption(request, file)

            assertEquals(file.absolutePath, request.getOption("--cookies"))
            assertTrue(
                String(file.readBytes(), Charsets.UTF_8).contains(
                    ".youtube.com\tTRUE\t/\tTRUE\t0\tSID\tvideo-secret\n",
                ),
            )
        } finally {
            file.delete()
        }
    }

    @Test
    fun noPlatformCookieStillUsesExistingGlobalCookieFile() {
        val global = "# Netscape HTTP Cookie File\n.example.com\tTRUE\t/\tTRUE\t0\tglobal\tvalue\n"
            .toByteArray(Charsets.UTF_8)
        val bytes = PlatformCookieHeader.mergeNetscape(
            globalCookieFile = global,
            site = PlatformCookieSite.YOUTUBE,
            platformCookieHeader = "",
        )

        assertEquals(String(global, Charsets.UTF_8), String(bytes!!, Charsets.UTF_8))
    }

    @Test
    fun absentCookieFileDoesNotAddYtDlpCookieOption() {
        val request = YoutubeDLRequest("https://www.youtube.com/watch?v=test")
        YtDlpEngine.applyCookieOption(request, null)

        assertNull(request.getOption("--cookies"))
    }
}
