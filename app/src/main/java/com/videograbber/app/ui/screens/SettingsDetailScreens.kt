package com.videograbber.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.videograbber.app.BuildConfig
import com.videograbber.app.R
import com.videograbber.app.data.update.AppUpdateDownloadState
import com.videograbber.app.data.update.AppUpdateRelease
import com.videograbber.app.domain.model.AppLanguage
import com.videograbber.app.domain.model.AppSettings
import com.videograbber.app.domain.model.EngineMode
import com.videograbber.app.domain.model.PreferredQuality
import com.videograbber.app.domain.model.XGifMode
import com.videograbber.app.domain.model.YtDlpStatus
import com.videograbber.app.i18n.UiText
import com.videograbber.app.i18n.asString
import com.videograbber.app.ui.AppUpdateUiState
import com.videograbber.app.ui.components.AuroraAppIcon
import com.videograbber.app.ui.components.AuroraButtonStyle
import com.videograbber.app.ui.components.AuroraCard
import com.videograbber.app.ui.components.AuroraConfirmDialog
import com.videograbber.app.ui.components.AuroraFilterPill
import com.videograbber.app.ui.components.AuroraFilterRow
import com.videograbber.app.ui.components.AuroraListGroup
import com.videograbber.app.ui.components.AuroraListRow
import com.videograbber.app.ui.components.AuroraPillButton
import com.videograbber.app.ui.components.AuroraSectionLabel
import com.videograbber.app.ui.designsystem.AuroraInnerShape
import com.videograbber.app.ui.designsystem.AuroraSpacing
import com.videograbber.app.ui.designsystem.AuroraTypography
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun LanguageSettingsPage(
    currentLanguage: AppLanguage,
    onSelect: (AppLanguage) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = AuroraSpacing.Large,
                vertical = AuroraSpacing.Small,
            ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        AuroraSectionLabel(stringResource(R.string.settings_language_dialog_desc))
        AuroraListGroup {
            AppLanguage.entries.forEachIndexed { index, language ->
                AuroraListRow(
                    title = stringResource(language.labelRes),
                    icon = Icons.Rounded.Language,
                    onClick = { onSelect(language) },
                    trailing = {
                        RadioButton(
                            selected = currentLanguage == language,
                            onClick = null,
                        )
                    },
                    showDivider = index != AppLanguage.entries.lastIndex,
                )
            }
        }
    }
}

@Composable
internal fun DownloadSettingsPage(
    initial: AppSettings,
    onSave: (AppSettings) -> Unit
) {
    var wifiOnly by remember(initial) { mutableStateOf(initial.wifiOnly) }
    var concurrency by remember(initial) { mutableIntStateOf(initial.hlsConcurrency) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = AuroraSpacing.Large,
                vertical = AuroraSpacing.Small,
            ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        AuroraSectionLabel(stringResource(R.string.settings_download_options))
        AuroraListGroup {
            AuroraListRow(
                title = stringResource(R.string.settings_wifi_only),
                summary = stringResource(R.string.settings_wifi_only_desc),
                icon = Icons.Rounded.Tune,
                trailing = {
                    Switch(
                        checked = wifiOnly,
                        onCheckedChange = { wifiOnly = it },
                    )
                },
            )
        }

        AuroraSectionLabel(stringResource(R.string.settings_hls_concurrency))
        AuroraCard {
            AuroraFilterRow {
                listOf(2, 4, 6).forEach { n ->
                    AuroraFilterPill(
                        text = pluralStringResource(R.plurals.settings_threads, n, n),
                        selected = concurrency == n,
                        onClick = { concurrency = n },
                    )
                }
            }
        }

        AuroraPillButton(
            text = stringResource(R.string.action_save),
            onClick = {
                onSave(
                    initial.copy(
                        wifiOnly = wifiOnly,
                        hlsConcurrency = concurrency,
                    )
                )
            },
            style = AuroraButtonStyle.Primary,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun ExtractionSettingsPage(
    initial: AppSettings,
    ytDlpStatus: YtDlpStatus,
    onSave: (AppSettings) -> Unit,
    onUpdateYtDlp: () -> Unit
) {
    var engineMode by remember(initial) { mutableStateOf(initial.engineMode) }
    var preferredQuality by remember(initial) { mutableStateOf(initial.preferredQuality) }
    var xGifMode by remember(initial) { mutableStateOf(initial.xGifMode) }
    var desktopUa by remember(initial) { mutableStateOf(initial.useDesktopUserAgent) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = AuroraSpacing.Large,
                vertical = AuroraSpacing.Small,
            ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        AuroraSectionLabel(stringResource(R.string.settings_extraction_engine))
        AuroraCard {
            Column(verticalArrangement = Arrangement.spacedBy(AuroraSpacing.Small)) {
                AuroraFilterRow {
                    EngineMode.entries.forEach { mode ->
                        AuroraFilterPill(
                            text = stringResource(mode.labelRes),
                            selected = engineMode == mode,
                            onClick = { engineMode = mode },
                        )
                    }
                }
                Text(
                    text = stringResource(engineMode.descRes),
                    style = AuroraTypography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        AuroraSectionLabel(stringResource(R.string.settings_preferred_quality))
        AuroraCard {
            AuroraFilterRow {
                PreferredQuality.entries.forEach { quality ->
                    AuroraFilterPill(
                        text = stringResource(quality.labelRes),
                        selected = preferredQuality == quality,
                        onClick = { preferredQuality = quality },
                    )
                }
            }
        }

        AuroraSectionLabel(stringResource(R.string.settings_xgif_mode))
        AuroraCard {
            AuroraFilterRow {
                XGifMode.entries.forEach { mode ->
                    AuroraFilterPill(
                        text = stringResource(mode.labelRes),
                        selected = xGifMode == mode,
                        onClick = { xGifMode = mode },
                    )
                }
            }
        }

        AuroraListGroup {
            AuroraListRow(
                title = stringResource(R.string.settings_desktop_ua),
                summary = stringResource(R.string.settings_desktop_ua_desc),
                icon = Icons.Rounded.Language,
                trailing = {
                    Switch(
                        checked = desktopUa,
                        onCheckedChange = { desktopUa = it },
                    )
                },
            )
        }

        AuroraSectionLabel(stringResource(R.string.settings_ytdlp_engine))
        AuroraCard {
            Column(verticalArrangement = Arrangement.spacedBy(AuroraSpacing.Small)) {
                Text(
                    text = ytDlpStatus.message.asString(),
                    style = AuroraTypography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AuroraPillButton(
                    text = if (ytDlpStatus.updating) {
                        stringResource(R.string.settings_ytdlp_updating)
                    } else {
                        stringResource(R.string.settings_ytdlp_update)
                    },
                    onClick = onUpdateYtDlp,
                    enabled = !ytDlpStatus.updating,
                    loading = ytDlpStatus.updating,
                    style = AuroraButtonStyle.Secondary,
                    icon = if (ytDlpStatus.updating) null else Icons.Rounded.SystemUpdate,
                    minHeight = 44.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        AuroraPillButton(
            text = stringResource(R.string.action_save),
            onClick = {
                onSave(
                    initial.copy(
                        engineMode = engineMode,
                        preferredQuality = preferredQuality,
                        xGifMode = xGifMode,
                        useDesktopUserAgent = desktopUa,
                    )
                )
            },
            style = AuroraButtonStyle.Primary,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun CookieSettingsPage(
    tokenSaved: Boolean,
    cookiesSaved: Boolean,
    busy: Boolean,
    connectionMessage: UiText,
    lastUpdatedAt: Long?,
    onSaveToken: (String) -> Unit,
    onDeleteToken: () -> Unit,
    onTestConnection: () -> Unit,
    onUpdateCookies: () -> Unit,
    onDeleteCookies: () -> Unit,
) {
    var githubToken by remember { mutableStateOf("") }
    var confirmDeleteCookies by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    val formattedCookieTime = lastUpdatedAt?.let {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(it))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = AuroraSpacing.Large,
                vertical = AuroraSpacing.Small,
            ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        AuroraSectionLabel(stringResource(R.string.settings_token_section))
        AuroraCard {
            Column(verticalArrangement = Arrangement.spacedBy(AuroraSpacing.Medium)) {
                Text(
                    text = if (tokenSaved) {
                        stringResource(R.string.settings_token_saved)
                    } else {
                        stringResource(R.string.settings_token_not_saved)
                    },
                    style = AuroraTypography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = githubToken,
                    onValueChange = { githubToken = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = AuroraInnerShape,
                    label = { Text(stringResource(R.string.settings_token_field_label)) },
                    placeholder = { Text(stringResource(R.string.settings_token_placeholder)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    enabled = !busy,
                )
                AuroraPillButton(
                    text = stringResource(R.string.settings_token_save),
                    onClick = {
                        onSaveToken(githubToken)
                        githubToken = ""
                    },
                    enabled = !busy && githubToken.isNotBlank(),
                    style = AuroraButtonStyle.Primary,
                    modifier = Modifier.fillMaxWidth(),
                )
                AuroraPillButton(
                    text = stringResource(R.string.settings_token_delete),
                    onClick = onDeleteToken,
                    enabled = !busy && tokenSaved,
                    style = AuroraButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(
                        R.string.settings_connection_status,
                        connectionMessage.asString(),
                    ),
                    style = AuroraTypography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AuroraPillButton(
                    text = stringResource(R.string.settings_test_connection),
                    onClick = onTestConnection,
                    enabled = !busy && tokenSaved,
                    style = AuroraButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        AuroraListGroup {
            AuroraListRow(
                title = stringResource(R.string.settings_cookie_help),
                icon = Icons.Rounded.Info,
                onClick = {
                    uriHandler.openUri("https://github.com/FAKE-LIE/cookie-converter")
                },
            )
        }

        AuroraSectionLabel(stringResource(R.string.settings_cookie_section))
        AuroraCard {
            Column(verticalArrangement = Arrangement.spacedBy(AuroraSpacing.Medium)) {
                Text(
                    text = if (cookiesSaved) {
                        stringResource(R.string.settings_local_cookie_saved)
                    } else {
                        stringResource(R.string.settings_local_cookie_not_saved)
                    },
                    style = AuroraTypography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (formattedCookieTime != null) {
                    Text(
                        text = stringResource(
                            R.string.settings_cookie_updated_at,
                            formattedCookieTime,
                        ),
                        style = AuroraTypography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AuroraPillButton(
                    text = stringResource(R.string.settings_update_cookie),
                    onClick = onUpdateCookies,
                    enabled = !busy && tokenSaved,
                    loading = busy,
                    style = AuroraButtonStyle.Primary,
                    modifier = Modifier.fillMaxWidth(),
                )
                AuroraPillButton(
                    text = stringResource(R.string.settings_delete_cookie),
                    onClick = { confirmDeleteCookies = true },
                    enabled = !busy && cookiesSaved,
                    style = AuroraButtonStyle.Destructive,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        AuroraCard(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentPadding = PaddingValues(14.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_cookie_security),
                style = AuroraTypography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (confirmDeleteCookies) {
        AuroraConfirmDialog(
            title = stringResource(R.string.confirm_delete_cookie_title),
            message = stringResource(R.string.confirm_delete_cookie_message),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                confirmDeleteCookies = false
                onDeleteCookies()
            },
            onDismiss = { confirmDeleteCookies = false },
        )
    }
}

@Composable
internal fun AboutSettingsPage() {
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = AuroraSpacing.Large,
                vertical = AuroraSpacing.Small,
            ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        AuroraSectionLabel(stringResource(R.string.settings_group_version))
        AuroraCard {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                AuroraAppIcon()
                Spacer(Modifier.width(AuroraSpacing.Medium))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = AuroraTypography.titleMedium,
                    )
                    Text(
                        text = stringResource(
                            R.string.settings_about_version,
                            BuildConfig.VERSION_NAME,
                            BuildConfig.VERSION_CODE,
                        ),
                        style = AuroraTypography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        AuroraSectionLabel(stringResource(R.string.settings_about_license_section))
        AuroraCard {
            Column(verticalArrangement = Arrangement.spacedBy(AuroraSpacing.Small)) {
                Text(
                    text = stringResource(R.string.settings_about_repo),
                    style = AuroraTypography.bodySmall,
                )
                Text(
                    text = stringResource(R.string.settings_about_license),
                    style = AuroraTypography.bodySmall,
                )
                Text(
                    text = stringResource(R.string.settings_about_disclaimer),
                    style = AuroraTypography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AuroraPillButton(
                    text = stringResource(R.string.settings_about_open_repo),
                    onClick = {
                        uriHandler.openUri("https://github.com/FAKE-LIE/VideoGrabber")
                    },
                    style = AuroraButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
internal fun UpdateSettingsPage(
    state: AppUpdateUiState,
    language: AppLanguage,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
) {
    val dateFormat = remember {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    }
    val latest = state.latest
    val download = state.download

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = AuroraSpacing.Large,
                vertical = AuroraSpacing.Small,
            ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        AuroraSectionLabel(
            stringResource(
                R.string.update_current_version,
                BuildConfig.VERSION_NAME,
                state.currentVersionCode,
            )
        )
        AuroraCard {
            Column(verticalArrangement = Arrangement.spacedBy(AuroraSpacing.Medium)) {
                Text(
                    text = state.lastSuccessAt?.let {
                        stringResource(
                            R.string.update_last_success,
                            dateFormat.format(Date(it))
                        )
                    } ?: stringResource(R.string.update_no_check_yet),
                    style = AuroraTypography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.lastMetadataMissingAt?.let {
                    Text(
                        text = stringResource(
                            R.string.update_last_metadata_missing,
                            dateFormat.format(Date(it))
                        ),
                        style = AuroraTypography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (BuildConfig.DEBUG && BuildConfig.UPDATE_TEST_SOURCE_URL.isNotBlank()) {
                    Text(
                        text = stringResource(
                            R.string.update_debug_source,
                            BuildConfig.UPDATE_TEST_SOURCE_URL
                        ),
                        style = AuroraTypography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AuroraPillButton(
                    text = if (state.isChecking) {
                        stringResource(R.string.update_checking)
                    } else {
                        stringResource(R.string.update_check)
                    },
                    onClick = onCheck,
                    enabled = !state.isChecking &&
                        download !is AppUpdateDownloadState.Downloading,
                    loading = state.isChecking,
                    style = AuroraButtonStyle.Primary,
                    icon = if (state.isChecking) null else Icons.Rounded.SystemUpdate,
                    modifier = Modifier.fillMaxWidth(),
                )
                state.statusMessage?.let {
                    Text(
                        text = it.asString(),
                        style = AuroraTypography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (latest != null && state.updateAvailable) {
            AuroraSectionLabel(
                stringResource(
                    R.string.update_available,
                    latest.versionName,
                    latest.versionCode,
                )
            )
            AuroraCard {
                Column(verticalArrangement = Arrangement.spacedBy(AuroraSpacing.Medium)) {
                    Text(
                        text = stringResource(R.string.update_release_notes),
                        style = AuroraTypography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = releaseNotes(latest, language),
                        style = AuroraTypography.bodySmall,
                    )
                    when (download) {
                        AppUpdateDownloadState.Idle -> {
                            AuroraPillButton(
                                text = stringResource(R.string.update_download),
                                onClick = onDownload,
                                style = AuroraButtonStyle.Primary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        is AppUpdateDownloadState.Downloading -> {
                            val fraction = if (download.total > 0L) {
                                (download.downloaded.toFloat() / download.total.toFloat())
                                    .coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            val percent = (fraction * 100f).toInt()
                            Text(
                                text = stringResource(
                                    R.string.update_downloading,
                                    percent,
                                    download.downloaded,
                                    download.total,
                                ),
                                style = AuroraTypography.bodySmall,
                            )
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            AuroraPillButton(
                                text = stringResource(R.string.update_cancel_download),
                                onClick = onCancelDownload,
                                style = AuroraButtonStyle.Secondary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        is AppUpdateDownloadState.Ready -> {
                            Text(
                                text = stringResource(R.string.update_ready_install),
                                style = AuroraTypography.bodySmall,
                            )
                            AuroraPillButton(
                                text = stringResource(R.string.update_install),
                                onClick = onInstall,
                                style = AuroraButtonStyle.Primary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        is AppUpdateDownloadState.Failed -> {
                            Text(
                                text = download.message.asString(),
                                style = AuroraTypography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                            AuroraPillButton(
                                text = stringResource(R.string.update_retry_download),
                                onClick = onDownload,
                                style = AuroraButtonStyle.Primary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun releaseNotes(release: AppUpdateRelease, language: AppLanguage): String =
    when (language) {
        AppLanguage.ZH_CN -> release.releaseNotesZh
        else -> release.releaseNotesEn
    }
