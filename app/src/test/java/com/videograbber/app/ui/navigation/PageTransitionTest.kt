package com.videograbber.app.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class PageTransitionTest {

    @Test
    fun pageContentBlendsOnlyTheTwoAdjacentTabs() {
        assertEquals(0.5f, pageCrossfadeAlpha(0.5f, 0), 0.001f)
        assertEquals(0.5f, pageCrossfadeAlpha(0.5f, 1), 0.001f)
        assertEquals(0f, pageCrossfadeAlpha(0.5f, 2), 0.001f)
        assertEquals(0f, pageCrossfadeAlpha(0.5f, 3), 0.001f)
    }

    @Test
    fun pageContentRemainsFullyVisibleAtSettledTabs() {
        assertEquals(1f, pageCrossfadeAlpha(1f, 1), 0.001f)
        assertEquals(0f, pageCrossfadeAlpha(1f, 0), 0.001f)
        assertEquals(0.8f, pageCrossfadeAlpha(1.2f, 1), 0.001f)
        assertEquals(0.2f, pageCrossfadeAlpha(1.2f, 2), 0.001f)
    }

    @Test
    fun largeTitlesDoNotOverlapAtTheMidpoint() {
        assertEquals(0f, titleCrossfadeAlpha(0.5f, 0), 0.001f)
        assertEquals(0f, titleCrossfadeAlpha(0.5f, 1), 0.001f)
        assertEquals(0.5f, titleCrossfadeAlpha(0.25f, 0), 0.001f)
        assertEquals(0f, titleCrossfadeAlpha(0.25f, 1), 0.001f)
        assertEquals(0.5f, titleCrossfadeAlpha(0.75f, 1), 0.001f)
    }
}
