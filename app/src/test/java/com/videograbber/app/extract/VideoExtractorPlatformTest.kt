package com.videograbber.app.extract

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoExtractorPlatformTest {
    @Test
    fun xiaohongshuShareLinkIsDetected() {
        assertEquals(
            "小红书",
            VideoExtractor.detectPlatform("https://xhslink.com/o/16zeITi6Zli"),
        )
    }

    @Test
    fun xiaohongshuExploreLinkIsDetected() {
        assertEquals(
            "小红书",
            VideoExtractor.detectPlatform("https://www.xiaohongshu.com/explore/abc"),
        )
    }
}
