package com.videograbber.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.videograbber.app.R
import com.videograbber.app.domain.model.AppSettings
import com.videograbber.app.ui.AppUpdateUiState
import com.videograbber.app.ui.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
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
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                title = {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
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

                SettingsDetail.LOGS -> RuntimeLogContent()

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
