package com.videograbber.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class FloatingCapsuleBottomBarTest {

    @Test
    fun fingerPositionMapsToTheBarPositionUnderTheFinger() {
        assertEquals(0f, navDragPositionForX(50f, 100f, 3), 0.001f)
        assertEquals(1f, navDragPositionForX(150f, 100f, 3), 0.001f)
        assertEquals(2f, navDragPositionForX(250f, 100f, 3), 0.001f)
        assertEquals(3f, navDragPositionForX(350f, 100f, 3), 0.001f)
    }

    @Test
    fun fingerPositionIsClampedToBarEnds() {
        assertEquals(0f, navDragPositionForX(-40f, 100f, 3), 0.001f)
        assertEquals(3f, navDragPositionForX(900f, 100f, 3), 0.001f)
        assertEquals(0f, navDragPositionForX(50f, 100f, 0), 0.001f)
    }

    @Test
    fun withoutFlingSnapsToNearestTab() {
        assertEquals(2, resolveNavDragTarget(2.4f, 0f, 3, 1000f))
        assertEquals(2, resolveNavDragTarget(1.6f, 0f, 3, 1000f))
    }

    @Test
    fun fastRightFlingAdvancesOneTabFromCurrentPosition() {
        assertEquals(1, resolveNavDragTarget(0.2f, 2000f, 3, 1000f))
        assertEquals(2, resolveNavDragTarget(1.0f, 2000f, 3, 1000f))
        assertEquals(3, resolveNavDragTarget(2.2f, 2000f, 3, 1000f))
    }

    @Test
    fun fastLeftFlingMovesBackOneTabFromCurrentPosition() {
        assertEquals(0, resolveNavDragTarget(0.8f, -2000f, 3, 1000f))
        assertEquals(0, resolveNavDragTarget(1.0f, -2000f, 3, 1000f))
        assertEquals(2, resolveNavDragTarget(2.2f, -2000f, 3, 1000f))
    }

    @Test
    fun dragAndFlingAreClampedToBarEnds() {
        assertEquals(0, resolveNavDragTarget(-2f, 0f, 3, 1000f))
        assertEquals(3, resolveNavDragTarget(9f, 0f, 3, 1000f))
        assertEquals(0, resolveNavDragTarget(0f, -2000f, 3, 1000f))
        assertEquals(3, resolveNavDragTarget(3f, 2000f, 3, 1000f))
    }

    @Test
    fun singleTabBarAlwaysResolvesToZero() {
        assertEquals(0, resolveNavDragTarget(0f, 2000f, 0, 1000f))
    }
}
