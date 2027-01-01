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
    fun donateDetailIsFullScreenAndBackReturnsHome() {
        val route = SettingsRouteState(detail = SettingsDetail.DONATE)
        assertTrue(route.isFullScreen)
        assertEquals(SettingsRouteState.Home, route.back())
    }
}
