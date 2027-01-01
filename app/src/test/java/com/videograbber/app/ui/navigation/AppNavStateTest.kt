package com.videograbber.app.ui.navigation

import com.videograbber.app.ui.screens.SettingsDetail
import com.videograbber.app.ui.screens.SettingsRouteState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppNavStateTest {

    @Test
    fun selectingTabResetsSnifferAndSettingsStack() {
        val state = AppNavState(
            tab = MainTab.SETTINGS,
            showSniffer = true,
            settingsRoute = SettingsRouteState(detail = SettingsDetail.DOWNLOAD)
        )

        val result = state.selectTab(MainTab.DOWNLOADS)

        assertEquals(MainTab.DOWNLOADS, result.tab)
        assertFalse(result.showSniffer)
        assertEquals(SettingsRouteState.Home, result.settingsRoute)
    }

    @Test
    fun openingSnifferUsesHomeAndCanBeClosedByBack() {
        val opened = AppNavState(tab = MainTab.HISTORY).openSniffer()

        assertEquals(MainTab.HOME, opened.tab)
        assertTrue(opened.showSniffer)
        assertTrue(opened.canHandleBack)

        val closed = opened.back()

        assertFalse(closed.showSniffer)
        assertEquals(MainTab.HOME, closed.tab)
        assertFalse(closed.canHandleBack)
    }

    @Test
    fun settingsBackPopsDetailThenHome() {
        val detail = AppNavState().openSettingsDetail(SettingsDetail.DOWNLOAD)
        assertTrue(detail.canHandleBack)
        assertEquals(SettingsDetail.DOWNLOAD, detail.settingsRoute.detail)

        val home = detail.back()
        assertEquals(SettingsRouteState.Home, home.settingsRoute)
        assertFalse(home.canHandleBack)
    }

    @Test
    fun openingDonateUsesSettingsDetailAndBackPops() {
        val opened = AppNavState().openSettingsDetail(SettingsDetail.DONATE)

        assertTrue(opened.canHandleBack)
        assertEquals(SettingsDetail.DONATE, opened.settingsRoute.detail)

        val home = opened.back()
        assertEquals(SettingsRouteState.Home, home.settingsRoute)
        assertFalse(home.canHandleBack)
    }
}
