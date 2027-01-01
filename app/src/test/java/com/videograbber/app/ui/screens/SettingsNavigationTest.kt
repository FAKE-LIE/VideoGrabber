package com.videograbber.app.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsNavigationTest {

    @Test
    fun homeBackStaysHome() {
        assertEquals(SettingsRouteState.Home, SettingsRouteState.Home.back())
    }

    @Test
    fun detailBackReturnsHome() {
        val route = SettingsRouteState(detail = SettingsDetail.DOWNLOAD)
        assertTrue(route.isFullScreen)
        assertEquals(SettingsRouteState.Home, route.back())
    }

    @Test
    fun routeDepthMatchesNavigationLevel() {
        assertEquals(0, SettingsRouteState.Home.depth)
        assertEquals(1, SettingsRouteState(detail = SettingsDetail.DOWNLOAD).depth)
    }

    @Test
    fun transitionDirectionFollowsDepthChanges() {
        assertEquals(
            SettingsTransitionDirection.FORWARD,
            settingsTransitionDirection(0, 1)
        )
        assertEquals(
            SettingsTransitionDirection.BACKWARD,
            settingsTransitionDirection(1, 0)
        )
        assertEquals(
            SettingsTransitionDirection.NONE,
            settingsTransitionDirection(1, 1)
        )
    }
}
