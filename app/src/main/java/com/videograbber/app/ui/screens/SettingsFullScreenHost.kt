package com.videograbber.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.videograbber.app.R
import com.videograbber.app.domain.model.AppSettings
import com.videograbber.app.domain.model.PlatformCookieSite
import com.videograbber.app.ui.AppUpdateUiState
import com.videograbber.app.ui.MainUiState
import com.videograbber.app.ui.components.AuroraPageHeader

@Composable
fun SettingsFullScreenHost(
    route: SettingsRouteState,
    state: MainUiState,
    onBack: () -> Unit,
    onUpdateSettings: (AppSettings) -> Unit,
    onSaveToken: (String) -> Unit,
    onDeleteToken: () -> Unit,
    onTestCookieConnection: () -> Unit,
    onUpdateCookies: () -> Unit,
    onDeleteCookies: () -> Unit,
    onSavePlatformCookie: (PlatformCookieSite, String) -> Unit,
    onDeletePlatformCookie: (PlatformCookieSite) -> Unit,
    onUpdateYtDlp: () -> Unit,
    updateState: AppUpdateUiState,
    onCheckUpdate: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallUpdate: () -> Unit,
) {
    val settings = state.settings
    val detail = route.detail
    val title = detail?.let { stringResource(it.titleRes) }
        ?: stringResource(R.string.settings_title)

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AuroraPageHeader(
                title = title,
                onBack = onBack,
                modifier = Modifier.statusBarsPadding(),
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (detail) {
                SettingsDetail.LANGUAGE -> LanguageSettingsPage(
                    currentLanguage = settings.language,
                    onSelect = { language ->
                        onUpdateSettings(settings.copy(language = language))
                    }
                )

                SettingsDetail.THEME -> ThemeSettingsPage(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                )

                SettingsDetail.DOWNLOAD -> DownloadSettingsPage(
                    initial = settings,
                    onSave = {
                        onUpdateSettings(it)
                        onBack()
                    }
                )

                SettingsDetail.EXTRACTION -> ExtractionSettingsPage(
                    initial = settings,
                    ytDlpStatus = state.ytDlpStatus,
                    onSave = {
                        onUpdateSettings(it)
                        onBack()
                    },
                    onUpdateYtDlp = onUpdateYtDlp
                )

                SettingsDetail.COOKIE -> CookieSettingsPage(
                    tokenSaved = state.cookieTokenSaved,
                    cookiesSaved = state.cookieSaved,
                    busy = state.cookieBusy,
                    connectionMessage = state.cookieConnectionMessage,
                    lastUpdatedAt = state.cookieLastUpdatedAt,
                    onSaveToken = onSaveToken,
                    onDeleteToken = onDeleteToken,
                    onTestConnection = onTestCookieConnection,
                    onUpdateCookies = onUpdateCookies,
                    onDeleteCookies = onDeleteCookies
                )

                SettingsDetail.PLATFORM_COOKIES -> PlatformCookieSettingsPage(
                    xhsSaved = state.xhsCookieSaved,
                    douyinSaved = state.douyinCookieSaved,
                    busy = state.platformCookieBusy,
                    onSave = onSavePlatformCookie,
                    onDelete = onDeletePlatformCookie,
                )

                SettingsDetail.LOGS -> RuntimeLogContent()

                SettingsDetail.DONATE -> DonateScreen()

                SettingsDetail.UPDATE -> UpdateSettingsPage(
                    state = updateState,
                    language = settings.language,
                    onCheck = onCheckUpdate,
                    onDownload = onDownloadUpdate,
                    onCancelDownload = onCancelDownload,
                    onInstall = onInstallUpdate
                )

                SettingsDetail.ABOUT -> AboutSettingsPage()

                null -> Unit
            }
        }
    }
}
