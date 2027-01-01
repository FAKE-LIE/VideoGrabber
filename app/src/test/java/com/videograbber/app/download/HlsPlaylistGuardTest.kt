package com.videograbber.app.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HlsPlaylistGuardTest {

    @Test
    fun rejectsSelfReference() {
        val url = "https://example.com/master.m3u8"

        assertEquals(
            HlsGuardError.CYCLE,
            HlsPlaylistGuard.validate(url, url, emptySet(), 0)
        )
    }

    @Test
    fun rejectsReferenceToAnAncestorPlaylist() {
        val first = "https://example.com/first.m3u8"
        val second = "https://example.com/second.m3u8"

        assertEquals(
            HlsGuardError.CYCLE,
            HlsPlaylistGuard.validate(second, first, setOf(first), 1)
        )
    }

    @Test
    fun rejectsPlaylistAtDepthLimit() {
        assertEquals(
            HlsGuardError.TOO_DEEP,
            HlsPlaylistGuard.validate(
                "https://example.com/current.m3u8",
                "https://example.com/next.m3u8",
                emptySet(),
                HlsPlaylistGuard.MAX_MASTER_DEPTH
            )
        )
    }

    @Test
    fun allowsNextPlaylistBelowDepthLimit() {
        assertNull(
            HlsPlaylistGuard.validate(
                "https://example.com/current.m3u8",
                "https://example.com/next.m3u8",
                emptySet(),
                HlsPlaylistGuard.MAX_MASTER_DEPTH - 1
            )
        )
    }
}
