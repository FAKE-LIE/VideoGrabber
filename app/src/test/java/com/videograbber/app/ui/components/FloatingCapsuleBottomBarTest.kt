package com.videograbber.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class FloatingCapsuleBottomBarTest {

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
