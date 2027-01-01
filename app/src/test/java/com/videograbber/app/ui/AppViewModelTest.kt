package com.videograbber.app.ui

import androidx.lifecycle.SavedStateHandle
import com.videograbber.app.ui.navigation.MainTab
import com.videograbber.app.ui.screens.SettingsCategory
import com.videograbber.app.ui.screens.SettingsDetail
import com.videograbber.app.ui.screens.SettingsRouteState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class AppViewModelTest {

    @Test
    fun navigationMutationsAreExposedAsStateFlow() {
        val viewModel = AppViewModel(SavedStateHandle())

        viewModel.selectTab(MainTab.DOWNLOADS)
        assertEquals(MainTab.DOWNLOADS, viewModel.navState.value.tab)

        viewModel.openSniffer()
        assertTrue(viewModel.navState.value.showSniffer)
        assertEquals(MainTab.HOME, viewModel.navState.value.tab)

        viewModel.back()
        assertFalse(viewModel.navState.value.showSniffer)

        viewModel.openSettingsDetail(SettingsDetail.THEME)
        assertEquals(SettingsDetail.THEME, viewModel.navState.value.settingsRoute.detail)

        viewModel.back()
        assertEquals(
            SettingsRouteState(category = SettingsCategory.APPEARANCE),
            viewModel.navState.value.settingsRoute
        )

        viewModel.back()
        assertEquals(SettingsRouteState.Home, viewModel.navState.value.settingsRoute)
    }

    @Test
    fun navigationStateIsRestoredFromSavedState() {
        val viewModel = AppViewModel(
            SavedStateHandle(
                mapOf(
                    "app_nav_tab" to "SETTINGS",
                    "app_nav_show_sniffer" to false,
                    "app_nav_settings_category" to "APPEARANCE",
                    "app_nav_settings_detail" to "THEME",
                )
            )
        )

        assertEquals(MainTab.SETTINGS, viewModel.navState.value.tab)
        assertEquals(
            SettingsDetail.THEME,
            viewModel.navState.value.settingsRoute.detail
        )
    }

    @Test
    fun sharedTextRoutesHomeAndCanBeConsumed() {
        val viewModel = AppViewModel(SavedStateHandle())
        viewModel.selectTab(MainTab.HISTORY)

        viewModel.onShareText("https://example.com/video")

        assertEquals(MainTab.HOME, viewModel.navState.value.tab)
        assertFalse(viewModel.navState.value.showSniffer)
        assertEquals(
            "https://example.com/video",
            viewModel.sharedText.value
        )

        viewModel.consumeSharedText()
        assertNull(viewModel.sharedText.value)
    }
}
