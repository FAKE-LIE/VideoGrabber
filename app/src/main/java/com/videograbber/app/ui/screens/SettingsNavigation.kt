package com.videograbber.app.ui.screens

import androidx.annotation.StringRes
import com.videograbber.app.R
import java.io.Serializable

enum class SettingsCategory(
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int
) {
    APPEARANCE(
        R.string.settings_category_appearance,
        R.string.settings_category_appearance_summary
    ),
    DOWNLOAD_EXTRACTION(
        R.string.settings_category_download,
        R.string.settings_category_download_summary
    ),
    COOKIE(
        R.string.settings_category_cookie,
        R.string.settings_category_cookie_summary
    ),
    LOGS(
        R.string.settings_category_logs,
        R.string.settings_category_logs_summary
    ),
    ABOUT_UPDATE(
        R.string.settings_category_about,
        R.string.settings_category_about_summary
    )
}

enum class SettingsDetail(
    @StringRes val titleRes: Int,
    val category: SettingsCategory
) {
    THEME(R.string.settings_theme_entry, SettingsCategory.APPEARANCE),
    LANGUAGE(R.string.settings_language_entry, SettingsCategory.APPEARANCE),
    DOWNLOAD(R.string.settings_download_settings_title, SettingsCategory.DOWNLOAD_EXTRACTION),
    EXTRACTION(R.string.settings_extraction_settings_title, SettingsCategory.DOWNLOAD_EXTRACTION),
    COOKIE(R.string.settings_cookie_title, SettingsCategory.COOKIE),
    LOGS(R.string.settings_logs_entry, SettingsCategory.LOGS),
    UPDATE(R.string.settings_update_title, SettingsCategory.ABOUT_UPDATE),
    ABOUT(R.string.settings_about_detail_title, SettingsCategory.ABOUT_UPDATE)
}

data class SettingsRouteState(
    val category: SettingsCategory? = null,
    val detail: SettingsDetail? = null
) : Serializable {
    val isFullScreen: Boolean
        get() = category != null

    fun back(): SettingsRouteState = when {
        detail != null -> copy(detail = null)
        category != null -> SettingsRouteState()
        else -> this
    }

    companion object {
        val Home = SettingsRouteState()
    }
}

val SettingsRouteState.depth: Int
    get() = when {
        detail != null -> 2
        category != null -> 1
        else -> 0
    }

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
