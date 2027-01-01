package com.videograbber.app.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.videograbber.app.ui.navigation.AppNavState
import com.videograbber.app.ui.navigation.MainTab
import com.videograbber.app.ui.screens.SettingsCategory
import com.videograbber.app.ui.screens.SettingsDetail
import com.videograbber.app.ui.screens.SettingsRouteState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppViewModel(
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val _navState = MutableStateFlow(loadNavState())
    val navState: StateFlow<AppNavState> = _navState.asStateFlow()

    private val _sharedText = MutableStateFlow<String?>(null)
    val sharedText: StateFlow<String?> = _sharedText.asStateFlow()

    fun selectTab(tab: MainTab) {
        updateNav(_navState.value.selectTab(tab))
    }

    fun openSniffer() {
        updateNav(_navState.value.openSniffer())
    }

    fun closeSniffer() {
        updateNav(_navState.value.closeSniffer())
    }

    fun openSettingsCategory(category: SettingsCategory) {
        updateNav(_navState.value.openSettingsCategory(category))
    }

    fun openSettingsDetail(detail: SettingsDetail) {
        updateNav(_navState.value.openSettingsDetail(detail))
    }

    fun settingsBack() {
        updateNav(_navState.value.settingsBack())
    }

    fun back() {
        updateNav(_navState.value.back())
    }

    fun onShareText(text: String?) {
        if (text.isNullOrBlank()) return
        _sharedText.value = text
        updateNav(_navState.value.selectTab(MainTab.HOME))
    }

    fun consumeSharedText() {
        _sharedText.value = null
    }

    private fun updateNav(state: AppNavState) {
        _navState.value = state
        savedStateHandle[KEY_TAB] = state.tab.name
        savedStateHandle[KEY_SHOW_SNIFFER] = state.showSniffer

        val category = state.settingsRoute.category
        val detail = state.settingsRoute.detail
        if (category == null) {
            savedStateHandle.remove<String>(KEY_SETTINGS_CATEGORY)
        } else {
            savedStateHandle[KEY_SETTINGS_CATEGORY] = category.name
        }
        if (detail == null) {
            savedStateHandle.remove<String>(KEY_SETTINGS_DETAIL)
        } else {
            savedStateHandle[KEY_SETTINGS_DETAIL] = detail.name
        }
    }

    private fun loadNavState(): AppNavState {
        val tab = savedStateHandle.get<String>(KEY_TAB)
            ?.let { runCatching { MainTab.valueOf(it) }.getOrNull() }
            ?: MainTab.HOME
        val showSniffer = savedStateHandle.get<Boolean>(KEY_SHOW_SNIFFER) ?: false
        val category = savedStateHandle.get<String>(KEY_SETTINGS_CATEGORY)
            ?.let { runCatching { SettingsCategory.valueOf(it) }.getOrNull() }
        val detail = savedStateHandle.get<String>(KEY_SETTINGS_DETAIL)
            ?.let { runCatching { SettingsDetail.valueOf(it) }.getOrNull() }
        val route = when {
            detail != null -> SettingsRouteState(
                category = detail.category,
                detail = detail,
            )

            category != null -> SettingsRouteState(category = category)
            else -> SettingsRouteState.Home
        }
        return AppNavState(
            tab = tab,
            showSniffer = showSniffer,
            settingsRoute = route,
        )
    }

    private companion object {
        const val KEY_TAB = "app_nav_tab"
        const val KEY_SHOW_SNIFFER = "app_nav_show_sniffer"
        const val KEY_SETTINGS_CATEGORY = "app_nav_settings_category"
        const val KEY_SETTINGS_DETAIL = "app_nav_settings_detail"
    }
}
