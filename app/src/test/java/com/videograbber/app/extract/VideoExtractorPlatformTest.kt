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
    fun allSupportedPlatformsAreDetectedFromParsedHost() {
        assertEquals("YouTube", VideoExtractor.detectPlatform("https://www.youtube.com/watch?v=abc"))
        assertEquals("YouTube", VideoExtractor.detectPlatform("https://youtu.be/abc"))
        assertEquals("X / Twitter", VideoExtractor.detectPlatform("https://x.com/status/1"))
        assertEquals("X / Twitter", VideoExtractor.detectPlatform("https://twitter.com/status/1"))
        assertEquals("TikTok", VideoExtractor.detectPlatform("https://www.tiktok.com/@a/video/1"))
        assertEquals("抖音", VideoExtractor.detectPlatform("https://v.douyin.com/abc/"))
        assertEquals("B站", VideoExtractor.detectPlatform("https://www.bilibili.com/video/BV1234567890/"))
        assertEquals("B站", VideoExtractor.detectPlatform("https://b23.tv/abc"))
        assertEquals("Instagram", VideoExtractor.detectPlatform("https://www.instagram.com/p/abc/"))
        assertEquals("Reddit", VideoExtractor.detectPlatform("https://www.reddit.com/r/a/comments/1/"))
        assertEquals("Reddit", VideoExtractor.detectPlatform("https://v.redd.it/abc"))
        assertEquals("Vimeo", VideoExtractor.detectPlatform("https://vimeo.com/123"))
        assertEquals("小红书", VideoExtractor.detectPlatform("https://www.xiaohongshu.com/explore/abc"))
    }

    @Test
    fun officialDomainOnlyInQueryDoesNotDetectAnyPlatform() {
        for (url in listOf(
            "https://example.com/?next=https://www.youtube.com/watch?v=abc",
            "https://example.com/?next=https://x.com/status/1",
            "https://example.com/?next=https://www.tiktok.com/@a/video/1",
            "https://example.com/?next=https://www.bilibili.com/video/BV1234567890/",
            "https://example.com/?next=https://www.instagram.com/p/abc/",
            "https://example.com/?next=https://www.reddit.com/r/a/comments/1/",
            "https://example.com/?next=https://vimeo.com/123",
        )) {
            assertEquals("通用网页", VideoExtractor.detectPlatform(url))
        }
    }

    @Test
    fun spoofedHostsAreNotDetectedAsAnyPlatform() {
        for (url in listOf(
            "https://youtube.com.evil.example/watch?v=abc",
            "https://x.com.evil.example/status/1",
            "https://www.tiktok.com.evil.example/@a/video/1",
            "https://www.bilibili.com.evil.example/video/BV1234567890/",
            "https://www.instagram.com.evil.example/p/abc/",
            "https://www.reddit.com.evil.example/r/a/comments/1/",
            "https://vimeo.com.evil.example/123",
        )) {
            assertEquals("通用网页", VideoExtractor.detectPlatform(url))
        }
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
