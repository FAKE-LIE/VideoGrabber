package com.videograbber.app.ui.screens

import androidx.annotation.StringRes
import com.videograbber.app.R
import java.io.Serializable

enum class SettingsDetail(
    @StringRes val titleRes: Int
) {
    LANGUAGE(R.string.settings_language_entry),
    DOWNLOAD(R.string.settings_download_settings_title),
    EXTRACTION(R.string.settings_extraction_settings_title),
    COOKIE(R.string.settings_cookie_title),
    LOGS(R.string.settings_logs_entry),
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

val SettingsRouteState.depth: Int
    get() = if (detail != null) 1 else 0

enum class SettingsTransitionDirection {
    FORWARD,
    BACKWARD,
    NONE
}

fun settingsTransitionDirection(
    initialDepth: Int,
    targetDepth: Int
): SettingsTransitionDirection = when {
    targetDepth > initialDepth -> SettingsTransitionDirection.FORWARD
    targetDepth < initialDepth -> SettingsTransitionDirection.BACKWARD
    else -> SettingsTransitionDirection.NONE
}
