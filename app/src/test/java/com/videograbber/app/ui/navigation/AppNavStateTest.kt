package com.videograbber.app.ui.navigation

import com.videograbber.app.ui.screens.SettingsCategory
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
            settingsRoute = SettingsRouteState(
                category = SettingsCategory.APPEARANCE,
                detail = SettingsDetail.THEME
            )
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
    fun settingsBackPopsDetailThenCategoryThenHome() {
        val detail = AppNavState().openSettingsDetail(SettingsDetail.THEME)
        assertTrue(detail.canHandleBack)
        assertEquals(SettingsDetail.THEME, detail.settingsRoute.detail)

        val category = detail.back()
        assertEquals(SettingsCategory.APPEARANCE, category.settingsRoute.category)
        assertEquals(null, category.settingsRoute.detail)

        val home = category.back()
        assertEquals(SettingsRouteState.Home, home.settingsRoute)
        assertFalse(home.canHandleBack)
    }
}
