package com.videograbber.app.ui.screens

import androidx.annotation.StringRes
import com.videograbber.app.R
import java.io.Serializable

enum class SettingsDetail(
    @StringRes val titleRes: Int
) {
    LANGUAGE(R.string.settings_language_entry),
    THEME(R.string.settings_theme_center_title),
    DOWNLOAD(R.string.settings_download_settings_title),
    EXTRACTION(R.string.settings_extraction_settings_title),
    COOKIE(R.string.settings_cookie_title),
    PLATFORM_COOKIES(R.string.platform_cookie_title),
    LOGS(R.string.settings_logs_entry),
    DONATE(R.string.settings_support_entry),
    UPDATE(R.string.settings_update_title),
    ABOUT(R.string.settings_about_detail_title)
}

data class SettingsRouteState(
    val detail: SettingsDetail? = null
) : Serializable {
    val isFullScreen: Boolean
        get() = detail != null

    fun back(): SettingsRouteState = if (detail != null) Home else this

    companion object {
        val Home = SettingsRouteState()
    }
}
