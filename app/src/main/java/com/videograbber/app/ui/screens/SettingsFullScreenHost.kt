package com.videograbber.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.videograbber.app.BuildConfig
import com.videograbber.app.R
import com.videograbber.app.data.AppSettings
import com.videograbber.app.data.update.AppUpdateDownloadState
import com.videograbber.app.ui.AppUpdateUiState
import com.videograbber.app.ui.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsFullScreenHost(
    route: SettingsRouteState,
    state: MainUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onOpenDetail: (SettingsDetail) -> Unit,
    onUpdateSettings: (AppSettings) -> Unit,
    onSaveToken: (String) -> Unit,
    onDeleteToken: () -> Unit,
    onTestCookieConnection: () -> Unit,
    onUpdateCookies: () -> Unit,
    onDeleteCookies: () -> Unit,
    onUpdateYtDlp: () -> Unit,
    onOpenSniffer: () -> Unit,
    updateState: AppUpdateUiState,
    onCheckUpdate: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallUpdate: () -> Unit,
) {
    BackHandler(enabled = true) {
        onBack()
    }

    val settings = state.settings
    val detail = route.detail
    val category = route.category
    val title = when {
        detail != null -> stringResource(detail.titleRes)
        category != null -> stringResource(category.titleRes)
        else -> stringResource(R.string.settings_title)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(snackbarHostState)
        },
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
            if (detail != null) {
                when (detail) {
                    SettingsDetail.THEME -> ThemeSettingsPage(
                        currentMode = settings.themeMode,
                        onSelect = { mode ->
                            onUpdateSettings(settings.copy(themeMode = mode))
                            onBack()
                        }
                    )

                    SettingsDetail.LANGUAGE -> LanguageSettingsPage(
                        currentLanguage = settings.language,
                        onSelect = { language ->
                            onUpdateSettings(settings.copy(language = language))
                            onBack()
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
                }
            } else if (category != null) {
                SettingsCategoryPage(
                    category = category,
                    state = state,
                    onOpenDetail = onOpenDetail,
                    onOpenSniffer = onOpenSniffer
                )
            }
        }
    }
}

@Composable
private fun SettingsCategoryPage(
    category: SettingsCategory,
    state: MainUiState,
    onOpenDetail: (SettingsDetail) -> Unit,
    onOpenSniffer: () -> Unit
) {
    val settings = state.settings
    val details = SettingsDetail.entries.filter { it.category == category }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                androidx.compose.foundation.layout.Column {
                    details.forEachIndexed { index, detail ->
                        SettingsEntryRow(
                            icon = detail.icon(),
                            title = detailRowTitle(detail),
                            summary = detailSummary(detail, state),
                            onClick = { onOpenDetail(detail) }
                        )
                        if (index != details.lastIndex || category == SettingsCategory.DOWNLOAD_EXTRACTION) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            )
                        }
                    }
                    if (category == SettingsCategory.DOWNLOAD_EXTRACTION) {
                        SettingsEntryRow(
                            icon = Icons.Rounded.TravelExplore,
                            title = stringResource(R.string.settings_web_sniffer_entry),
                            summary = stringResource(R.string.settings_web_sniffer_summary),
                            onClick = onOpenSniffer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun detailRowTitle(detail: SettingsDetail): String = when (detail) {
    SettingsDetail.COOKIE -> stringResource(R.string.settings_cookie_entry)
    else -> stringResource(detail.titleRes)
}

@Composable
private fun detailSummary(detail: SettingsDetail, state: MainUiState): String = when (detail) {
    SettingsDetail.THEME -> stringResource(state.settings.themeMode.labelRes)
    SettingsDetail.LANGUAGE -> stringResource(state.settings.language.labelRes)
    SettingsDetail.DOWNLOAD -> stringResource(R.string.settings_download_summary)
    SettingsDetail.EXTRACTION -> stringResource(R.string.settings_extraction_summary)
    SettingsDetail.COOKIE -> stringResource(R.string.settings_cookie_summary)
    SettingsDetail.LOGS -> stringResource(R.string.settings_logs_summary)
    SettingsDetail.UPDATE -> stringResource(R.string.settings_update_summary)
    SettingsDetail.ABOUT -> stringResource(
        R.string.settings_about_summary,
        BuildConfig.VERSION_NAME,
        BuildConfig.VERSION_CODE
    )
}

private fun SettingsDetail.icon(): ImageVector = when (this) {
    SettingsDetail.THEME -> Icons.Rounded.Palette
    SettingsDetail.LANGUAGE -> Icons.Rounded.Language
    SettingsDetail.DOWNLOAD -> Icons.Rounded.Download
    SettingsDetail.EXTRACTION -> Icons.Rounded.Tune
    SettingsDetail.COOKIE -> Icons.Rounded.Cookie
    SettingsDetail.LOGS -> Icons.AutoMirrored.Rounded.Article
    SettingsDetail.UPDATE -> Icons.Rounded.SystemUpdate
    SettingsDetail.ABOUT -> Icons.Rounded.Info
}
