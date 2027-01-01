package com.videograbber.app.ui.navigation

import com.videograbber.app.ui.screens.SettingsCategory
import com.videograbber.app.ui.screens.SettingsDetail
import com.videograbber.app.ui.screens.SettingsRouteState

enum class MainTab {
    HOME,
    DOWNLOADS,
    HISTORY,
    SETTINGS,
}

data class AppNavState(
    val tab: MainTab = MainTab.HOME,
    val showSniffer: Boolean = false,
    val settingsRoute: SettingsRouteState = SettingsRouteState.Home,
) {
    val canHandleBack: Boolean
        get() = showSniffer || (tab == MainTab.SETTINGS && settingsRoute.isFullScreen)

    fun selectTab(tab: MainTab): AppNavState = AppNavState(
        tab = tab,
        showSniffer = false,
        settingsRoute = SettingsRouteState.Home,
    )

    fun openSniffer(): AppNavState = AppNavState(
        tab = MainTab.HOME,
        showSniffer = true,
        settingsRoute = SettingsRouteState.Home,
    )

    fun closeSniffer(): AppNavState = copy(showSniffer = false)

    fun openSettingsCategory(category: SettingsCategory): AppNavState = AppNavState(
        tab = MainTab.SETTINGS,
        showSniffer = false,
        settingsRoute = SettingsRouteState(category = category),
    )

    fun openSettingsDetail(detail: SettingsDetail): AppNavState = copy(
        tab = MainTab.SETTINGS,
        showSniffer = false,
        settingsRoute = SettingsRouteState(
            category = detail.category,
            detail = detail,
        ),
    )

    fun settingsBack(): AppNavState = copy(settingsRoute = settingsRoute.back())

    fun back(): AppNavState = when {
        showSniffer -> copy(showSniffer = false)
        tab == MainTab.SETTINGS && settingsRoute.isFullScreen -> settingsBack()
        else -> this
    }
}
