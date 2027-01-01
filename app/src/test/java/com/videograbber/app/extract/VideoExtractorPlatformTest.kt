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

    @Test
    fun officialDomainOnlyInQueryDoesNotDetectPlatform() {
        assertEquals(
            "通用网页",
            VideoExtractor.detectPlatform(
                "https://example.com/?next=https://www.xiaohongshu.com/explore/abc",
            ),
        )
        assertEquals(
            "通用网页",
            VideoExtractor.detectPlatform(
                "https://example.com/?next=https://www.douyin.com/video/123",
            ),
        )
    }

    @Test
    fun spoofedHostsAreNotDetectedAsPlatforms() {
        assertEquals(
            "通用网页",
            VideoExtractor.detectPlatform("https://xiaohongshu.com.evil.example/explore/abc"),
        )
        assertEquals(
            "通用网页",
            VideoExtractor.detectPlatform("https://douyin.com.evil.example/video/123"),
        )
    }
}
