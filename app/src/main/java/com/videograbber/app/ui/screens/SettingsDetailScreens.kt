package com.videograbber.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videograbber.app.BuildConfig
import com.videograbber.app.R
import com.videograbber.app.domain.model.AppLanguage
import com.videograbber.app.domain.model.AppSettings
import com.videograbber.app.domain.model.EngineMode
import com.videograbber.app.domain.model.PreferredQuality
import com.videograbber.app.domain.model.ThemeMode
import com.videograbber.app.domain.model.XGifMode
import com.videograbber.app.domain.model.YtDlpStatus
import com.videograbber.app.data.update.AppUpdateDownloadState
import com.videograbber.app.data.update.AppUpdateRelease
import com.videograbber.app.ui.AppUpdateUiState
import com.videograbber.app.i18n.UiText
import com.videograbber.app.i18n.asString
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun ThemeSettingsPage(
    currentMode: ThemeMode,
    onSelect: (ThemeMode) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        ThemeMode.entries.forEach { mode ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(mode) }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = currentMode == mode,
                    onClick = null
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = stringResource(mode.labelRes),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = stringResource(mode.descRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun LanguageSettingsPage(
    currentLanguage: AppLanguage,
    onSelect: (AppLanguage) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_language_dialog_desc),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        AppLanguage.entries.forEach { language ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(language) }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = currentLanguage == language,
                    onClick = null
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(language.labelRes),
                    style = MaterialTheme.typography.bodyLarge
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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_wifi_only),
            description = stringResource(R.string.settings_wifi_only_desc),
            checked = wifiOnly,
            onCheckedChange = { wifiOnly = it }
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.settings_hls_concurrency),
                style = MaterialTheme.typography.labelLarge
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(2, 4, 6).forEach { n ->
                    FilterChip(
                        selected = concurrency == n,
                        onClick = { concurrency = n },
                        label = {
                            Text(
                                pluralStringResource(
                                    R.plurals.settings_threads,
                                    n,
                                    n
                                )
                            )
                        }
                    )
                }
            }
        }
        Button(
            onClick = {
                onSave(
                    initial.copy(
                        wifiOnly = wifiOnly,
                        hlsConcurrency = concurrency
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.action_save))
        }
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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column {
            Text(
                text = stringResource(R.string.settings_extraction_engine),
                style = MaterialTheme.typography.labelLarge
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EngineMode.entries.forEach { mode ->
                    FilterChip(
                        selected = engineMode == mode,
                        onClick = { engineMode = mode },
                        label = {
                            Text(
                                text = stringResource(mode.labelRes),
                                fontSize = 12.sp
                            )
                        }
                    )
                }
            }
            Text(
                text = stringResource(engineMode.descRes),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Column {
            Text(
                text = stringResource(R.string.settings_preferred_quality),
                style = MaterialTheme.typography.labelLarge
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PreferredQuality.entries.forEach { quality ->
                    FilterChip(
                        selected = preferredQuality == quality,
                        onClick = { preferredQuality = quality },
                        label = {
                            Text(
                                text = stringResource(quality.labelRes),
                                fontSize = 12.sp
                            )
                        }
                    )
                }
            }
        }

        Column {
            Text(
                text = stringResource(R.string.settings_xgif_mode),
                style = MaterialTheme.typography.labelLarge
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                XGifMode.entries.forEach { mode ->
                    FilterChip(
                        selected = xGifMode == mode,
                        onClick = { xGifMode = mode },
                        label = {
                            Text(
                                text = stringResource(mode.labelRes),
                                fontSize = 11.sp
                            )
                        }
                    )
                }
            }
        }

        SettingsSwitchRow(
            title = stringResource(R.string.settings_desktop_ua),
            description = stringResource(R.string.settings_desktop_ua_desc),
            checked = desktopUa,
            onCheckedChange = { desktopUa = it }
        )

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.settings_ytdlp_engine),
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                text = ytDlpStatus.message.asString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onUpdateYtDlp,
                enabled = !ytDlpStatus.updating,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (ytDlpStatus.updating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_ytdlp_updating))
                } else {
                    Icon(
                        Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_ytdlp_update))
                }
            }
        }

        Button(
            onClick = {
                onSave(
                    initial.copy(
                        engineMode = engineMode,
                        preferredQuality = preferredQuality,
                        xGifMode = xGifMode,
                        useDesktopUserAgent = desktopUa
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.action_save))
        }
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
    onDeleteCookies: () -> Unit
) {
    var githubToken by remember { mutableStateOf("") }
    val uriHandler = LocalUriHandler.current

    val formattedCookieTime = lastUpdatedAt?.let {
        java.text.SimpleDateFormat(
            "yyyy-MM-dd HH:mm:ss",
            java.util.Locale.getDefault()
        ).format(java.util.Date(it))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TextButton(
            onClick = {
                uriHandler.openUri("https://github.com/FAKE-LIE/cookie-converter")
            }
        ) {
            Text(stringResource(R.string.settings_cookie_help))
        }

        Text(
            text = if (tokenSaved) {
                stringResource(R.string.settings_token_saved)
            } else {
                stringResource(R.string.settings_token_not_saved)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = githubToken,
            onValueChange = { githubToken = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.settings_token_field_label)) },
            placeholder = { Text(stringResource(R.string.settings_token_placeholder)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            enabled = !busy
        )

        Button(
            onClick = {
                onSaveToken(githubToken)
                githubToken = ""
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy && githubToken.isNotBlank()
        ) {
            Text(stringResource(R.string.settings_token_save))
        }

        OutlinedButton(
            onClick = onDeleteToken,
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy && tokenSaved
        ) {
            Text(stringResource(R.string.settings_token_delete))
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        )

        Text(
            text = stringResource(
                R.string.settings_connection_status,
                connectionMessage.asString()
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedButton(
            onClick = onTestConnection,
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy && tokenSaved
        ) {
            Text(stringResource(R.string.settings_test_connection))
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        )

        Text(
            text = if (cookiesSaved) {
                stringResource(R.string.settings_local_cookie_saved)
            } else {
                stringResource(R.string.settings_local_cookie_not_saved)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (formattedCookieTime != null) {
            Text(
                text = stringResource(
                    R.string.settings_cookie_updated_at,
                    formattedCookieTime
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Button(
            onClick = onUpdateCookies,
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy && tokenSaved
        ) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(stringResource(R.string.settings_update_cookie))
        }

        OutlinedButton(
            onClick = onDeleteCookies,
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy && cookiesSaved
        ) {
            Text(stringResource(R.string.settings_delete_cookie))
        }

        Text(
            text = stringResource(R.string.settings_cookie_security),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = stringResource(
                R.string.settings_about_version,
                BuildConfig.VERSION_NAME,
                BuildConfig.VERSION_CODE
            ),
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            text = stringResource(R.string.settings_about_repo),
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            text = stringResource(R.string.settings_about_license),
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            text = stringResource(R.string.settings_about_disclaimer),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(
            onClick = {
                uriHandler.openUri("https://github.com/FAKE-LIE/VideoGrabber")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.settings_about_open_repo))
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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(
                R.string.update_current_version,
                BuildConfig.VERSION_NAME,
                state.currentVersionCode
            ),
            style = MaterialTheme.typography.bodyLarge
        )

        Text(
            text = state.lastSuccessAt?.let {
                stringResource(
                    R.string.update_last_success,
                    dateFormat.format(Date(it))
                )
            } ?: stringResource(R.string.update_no_check_yet),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        state.lastMetadataMissingAt?.let {
            Text(
                text = stringResource(
                    R.string.update_last_metadata_missing,
                    dateFormat.format(Date(it))
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (BuildConfig.DEBUG && BuildConfig.UPDATE_TEST_SOURCE_URL.isNotBlank()) {
            Text(
                text = stringResource(
                    R.string.update_debug_source,
                    BuildConfig.UPDATE_TEST_SOURCE_URL
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary
            )
        }

        Button(
            onClick = onCheck,
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isChecking &&
                download !is AppUpdateDownloadState.Downloading
        ) {
            if (state.isChecking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.update_checking))
            } else {
                Text(stringResource(R.string.update_check))
            }
        }

        state.statusMessage?.let {
            Text(
                text = it.asString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (latest != null && state.updateAvailable) {
            Text(
                text = stringResource(
                    R.string.update_available,
                    latest.versionName,
                    latest.versionCode
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.update_release_notes),
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                text = releaseNotes(latest, language),
                style = MaterialTheme.typography.bodySmall
            )
            when (download) {
                AppUpdateDownloadState.Idle -> {
                    Button(
                        onClick = onDownload,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.update_download))
                    }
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
                            download.total
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = onCancelDownload,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.update_cancel_download))
                    }
                }

                is AppUpdateDownloadState.Ready -> {
                    Text(
                        text = stringResource(R.string.update_ready_install),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = onInstall,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.update_install))
                    }
                }

                is AppUpdateDownloadState.Failed -> {
                    Text(
                        text = download.message.asString(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Button(
                        onClick = onDownload,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.update_retry_download))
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
