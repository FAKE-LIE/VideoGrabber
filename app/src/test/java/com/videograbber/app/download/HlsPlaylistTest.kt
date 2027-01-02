package com.videograbber.app.download

import org.junit.Assert.assertEquals
import org.junit.Test

class HlsPlaylistTest {
    private val base = "https://example.com/v/index.m3u8"

    @Test
    fun byteRangesFollowPreviousSegment() {
        val segments = HlsPlaylist.segments(
            listOf(
                "#EXTM3U",
                "#EXT-X-MAP:URI=\"all.mp4\",BYTERANGE=\"100@0\"",
                "#EXT-X-BYTERANGE:50@100",
                "all.mp4",
                "#EXT-X-BYTERANGE:70",
                "all.mp4",
            ),
            base,
        )
        assertEquals(listOf(0L, 100L, 150L), segments.map { it.offset })
        assertEquals(listOf(100L, 50L, 70L), segments.map { it.length })
    }

    @Test
    fun findsDefaultAudioTrack() {
        val lines = listOf(
            "#EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID=\"a\",NAME=\"x\",URI=\"x.m3u8\"",
            "#EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID=\"a\",NAME=\"y\",DEFAULT=YES,URI=\"y.m3u8\"",
        )
        assertEquals(
            "https://example.com/v/y.m3u8",
            HlsPlaylist.audioUrl(lines, "#EXT-X-STREAM-INF:BANDWIDTH=1,AUDIO=\"a\"", base),
        )
        assertEquals("", HlsPlaylist.audioUrl(lines, "#EXT-X-STREAM-INF:BANDWIDTH=1", base))
    }
}
