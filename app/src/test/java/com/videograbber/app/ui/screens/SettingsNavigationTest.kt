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
    fun categoryBackReturnsHome() {
        val route = SettingsRouteState(category = SettingsCategory.APPEARANCE)
        assertTrue(route.isFullScreen)
        assertEquals(SettingsRouteState.Home, route.back())
    }

    @Test
    fun detailBackReturnsToItsCategory() {
        val route = SettingsRouteState(
            category = SettingsCategory.APPEARANCE,
            detail = SettingsDetail.THEME
        )
        assertEquals(
            SettingsRouteState(category = SettingsCategory.APPEARANCE),
            route.back()
        )
    }

    @Test
    fun categoryWithoutDetailIsFullScreen() {
        assertTrue(
            SettingsRouteState(category = SettingsCategory.DOWNLOAD_EXTRACTION).isFullScreen
        )
    }

    @Test
    fun routeDepthMatchesNavigationLevel() {
        assertEquals(0, SettingsRouteState.Home.depth)
        assertEquals(1, SettingsRouteState(category = SettingsCategory.APPEARANCE).depth)
        assertEquals(
            2,
            SettingsRouteState(
                category = SettingsCategory.APPEARANCE,
                detail = SettingsDetail.THEME
            ).depth
        )
    }

    @Test
    fun transitionDirectionFollowsDepthChanges() {
        assertEquals(
            SettingsTransitionDirection.FORWARD,
            settingsTransitionDirection(0, 1)
        )
        assertEquals(
            SettingsTransitionDirection.BACKWARD,
            settingsTransitionDirection(2, 1)
        )
        assertEquals(
            SettingsTransitionDirection.NONE,
            settingsTransitionDirection(1, 1)
        )
    }
}
