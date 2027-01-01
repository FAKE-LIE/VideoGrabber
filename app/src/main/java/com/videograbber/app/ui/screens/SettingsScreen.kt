package com.videograbber.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videograbber.app.BuildConfig
import com.videograbber.app.R
import com.videograbber.app.RuntimeLogDialog
import com.videograbber.app.data.AppLanguage
import com.videograbber.app.data.AppSettings
import com.videograbber.app.data.EngineMode
import com.videograbber.app.data.PreferredQuality
import com.videograbber.app.data.ThemeMode
import com.videograbber.app.data.XGifMode
import com.videograbber.app.data.YtDlpStatus
import com.videograbber.app.i18n.UiText
import com.videograbber.app.i18n.asString
import com.videograbber.app.ui.MainUiState
import com.videograbber.app.ui.components.VideoGrabberAlertDialog

private enum class SettingsDialogType {
    NONE,
    THEME,
    DOWNLOAD,
    EXTRACTION,
    COOKIE,
    LANGUAGE,
    LOGS,
    ABOUT
}

@Composable
fun SettingsScreen(
    state: MainUiState,
    onUpdateSettings: (AppSettings) -> Unit,
    onSaveToken: (String) -> Unit,
    onDeleteToken: () -> Unit,
    onTestCookieConnection: () -> Unit,
    onUpdateCookies: () -> Unit,
    onDeleteCookies: () -> Unit,
    onUpdateYtDlp: () -> Unit,
    onOpenSniffer: () -> Unit,
    snackbarHostState: SnackbarHostState,
    onSettingsDialogVisibilityChanged: (Boolean) -> Unit,
    bottomContentPadding: Dp,
) {
    val settings = state.settings
    var openDialog by remember { mutableStateOf(SettingsDialogType.NONE) }

    DisposableEffect(openDialog) {
        val dialogVisible = openDialog != SettingsDialogType.NONE
        onSettingsDialogVisibilityChanged(dialogVisible)
        onDispose {
            if (dialogVisible) {
                onSettingsDialogVisibilityChanged(false)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = 16.dp,
            end = 16.dp,
            bottom = bottomContentPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            SettingsSection(title = stringResource(R.string.settings_appearance)) {
                SettingsEntryRow(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.settings_theme_entry),
                    summary = stringResource(settings.themeMode.labelRes),
                    onClick = { openDialog = SettingsDialogType.THEME }
                )
                SettingsEntryRow(
                    icon = Icons.Rounded.Language,
                    title = stringResource(R.string.settings_language_entry),
                    summary = stringResource(settings.language.labelRes),
                    onClick = { openDialog = SettingsDialogType.LANGUAGE }
                )
            }
        }

        item {
            SettingsSection(title = stringResource(R.string.settings_download_section)) {
                SettingsEntryRow(
                    icon = Icons.Rounded.Download,
                    title = stringResource(R.string.settings_download_entry),
                    summary = stringResource(R.string.settings_download_summary),
                    onClick = { openDialog = SettingsDialogType.DOWNLOAD }
                )
            }
        }

        item {
            SettingsSection(title = stringResource(R.string.settings_extraction_section)) {
                SettingsEntryRow(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.settings_extraction_entry),
                    summary = stringResource(R.string.settings_extraction_summary),
                    onClick = { openDialog = SettingsDialogType.EXTRACTION }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )
                SettingsEntryRow(
                    icon = Icons.Rounded.TravelExplore,
                    title = stringResource(R.string.settings_web_sniffer_entry),
                    summary = stringResource(R.string.settings_web_sniffer_summary),
                    onClick = onOpenSniffer
                )
            }
        }

        item {
            SettingsSection(title = stringResource(R.string.settings_cookie_section)) {
                SettingsEntryRow(
                    icon = Icons.Rounded.Cookie,
                    title = stringResource(R.string.settings_cookie_entry),
                    summary = stringResource(R.string.settings_cookie_summary),
                    onClick = { openDialog = SettingsDialogType.COOKIE }
                )
            }
        }

        item {
            SettingsSection(title = stringResource(R.string.settings_logs_section)) {
                SettingsEntryRow(
                    icon = Icons.AutoMirrored.Rounded.Article,
                    title = stringResource(R.string.settings_logs_entry),
                    summary = stringResource(R.string.settings_logs_summary),
                    onClick = { openDialog = SettingsDialogType.LOGS }
                )
            }
        }

        item {
            SettingsSection(title = stringResource(R.string.settings_about_section)) {
                SettingsEntryRow(
                    icon = Icons.Rounded.Info,
                    title = stringResource(R.string.settings_about_entry),
                    summary = stringResource(
                        R.string.settings_about_summary,
                        BuildConfig.VERSION_NAME,
                        BuildConfig.VERSION_CODE
                    ),
                    onClick = { openDialog = SettingsDialogType.ABOUT }
                )
            }
        }
    }

    when (openDialog) {
        SettingsDialogType.NONE -> Unit

        SettingsDialogType.THEME -> ThemeModeDialog(
            currentMode = settings.themeMode,
            snackbarHostState = snackbarHostState,
            onSelect = { mode ->
                onUpdateSettings(settings.copy(themeMode = mode))
            },
            onDismiss = { openDialog = SettingsDialogType.NONE }
        )

        SettingsDialogType.LANGUAGE -> LanguageDialog(
            currentLanguage = settings.language,
            snackbarHostState = snackbarHostState,
            onSelect = { language ->
                onUpdateSettings(settings.copy(language = language))
            },
            onDismiss = { openDialog = SettingsDialogType.NONE }
        )

        SettingsDialogType.DOWNLOAD -> DownloadSettingsDialog(
            initial = settings,
            snackbarHostState = snackbarHostState,
            onSave = { updated ->
                onUpdateSettings(updated)
                openDialog = SettingsDialogType.NONE
            },
            onDismiss = { openDialog = SettingsDialogType.NONE }
        )

        SettingsDialogType.EXTRACTION -> ExtractionSettingsDialog(
            initial = settings,
            ytDlpStatus = state.ytDlpStatus,
            snackbarHostState = snackbarHostState,
            onSave = { updated ->
                onUpdateSettings(updated)
                openDialog = SettingsDialogType.NONE
            },
            onUpdateYtDlp = onUpdateYtDlp,
            onDismiss = { openDialog = SettingsDialogType.NONE }
        )

        SettingsDialogType.COOKIE -> CookieSettingsDialog(
            tokenSaved = state.cookieTokenSaved,
            cookiesSaved = state.cookieSaved,
            busy = state.cookieBusy,
            connectionMessage = state.cookieConnectionMessage,
            lastUpdatedAt = state.cookieLastUpdatedAt,
            snackbarHostState = snackbarHostState,
            onSaveToken = onSaveToken,
            onDeleteToken = onDeleteToken,
            onTestConnection = onTestCookieConnection,
            onUpdateCookies = onUpdateCookies,
            onDeleteCookies = onDeleteCookies,
            onDismiss = { openDialog = SettingsDialogType.NONE }
        )

        SettingsDialogType.LOGS -> RuntimeLogDialog(
            snackbarHostState = snackbarHostState,
            onDismiss = { openDialog = SettingsDialogType.NONE }
        )

        SettingsDialogType.ABOUT -> AboutDialog(
            snackbarHostState = snackbarHostState,
            onDismiss = { openDialog = SettingsDialogType.NONE }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsEntryRow(
    icon: ImageVector,
    title: String,
    summary: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = summary,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ThemeModeDialog(
    currentMode: ThemeMode,
    snackbarHostState: SnackbarHostState,
    onSelect: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    VideoGrabberAlertDialog(
        onDismissRequest = onDismiss,
        snackbarHostState = snackbarHostState,
        title = {
            Text(
                text = stringResource(R.string.settings_theme_entry),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ThemeMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelect(mode)
                                onDismiss()
                            }
                            .padding(vertical = 8.dp),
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
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

@Composable
private fun LanguageDialog(
    currentLanguage: AppLanguage,
    snackbarHostState: SnackbarHostState,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    VideoGrabberAlertDialog(
        onDismissRequest = onDismiss,
        snackbarHostState = snackbarHostState,
        title = {
            Text(
                text = stringResource(R.string.settings_language_entry),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.settings_language_dialog_desc),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AppLanguage.entries.forEach { language ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelect(language)
                                onDismiss()
                            }
                            .padding(vertical = 8.dp),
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
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

@Composable
private fun DownloadSettingsDialog(
    initial: AppSettings,
    snackbarHostState: SnackbarHostState,
    onSave: (AppSettings) -> Unit,
    onDismiss: () -> Unit
) {
    var wifiOnly by remember(initial) { mutableStateOf(initial.wifiOnly) }
    var concurrency by remember(initial) { mutableIntStateOf(initial.hlsConcurrency) }

    VideoGrabberAlertDialog(
        onDismissRequest = onDismiss,
        snackbarHostState = snackbarHostState,
        title = {
            Text(
                text = stringResource(R.string.settings_download_settings_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            wifiOnly = wifiOnly,
                            hlsConcurrency = concurrency
                        )
                    )
                }
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun ExtractionSettingsDialog(
    initial: AppSettings,
    ytDlpStatus: YtDlpStatus,
    snackbarHostState: SnackbarHostState,
    onSave: (AppSettings) -> Unit,
    onUpdateYtDlp: () -> Unit,
    onDismiss: () -> Unit
) {
    var engineMode by remember(initial) { mutableStateOf(initial.engineMode) }
    var preferredQuality by remember(initial) { mutableStateOf(initial.preferredQuality) }
    var xGifMode by remember(initial) { mutableStateOf(initial.xGifMode) }
    var desktopUa by remember(initial) { mutableStateOf(initial.useDesktopUserAgent) }

    VideoGrabberAlertDialog(
        onDismissRequest = onDismiss,
        snackbarHostState = snackbarHostState,
        title = {
            Text(
                text = stringResource(R.string.settings_extraction_settings_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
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
            }
        },
        confirmButton = {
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
                }
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun CookieSettingsDialog(
    tokenSaved: Boolean,
    cookiesSaved: Boolean,
    busy: Boolean,
    connectionMessage: UiText,
    lastUpdatedAt: Long?,
    snackbarHostState: SnackbarHostState,
    onSaveToken: (String) -> Unit,
    onDeleteToken: () -> Unit,
    onTestConnection: () -> Unit,
    onUpdateCookies: () -> Unit,
    onDeleteCookies: () -> Unit,
    onDismiss: () -> Unit
) {
    var githubToken by remember { mutableStateOf("") }
    val uriHandler = LocalUriHandler.current

    val formattedCookieTime = lastUpdatedAt?.let {
        java.text.SimpleDateFormat(
            "yyyy-MM-dd HH:mm:ss",
            java.util.Locale.getDefault()
        ).format(java.util.Date(it))
    }

    VideoGrabberAlertDialog(
        onDismissRequest = onDismiss,
        snackbarHostState = snackbarHostState,
        title = {
            Text(
                text = stringResource(R.string.settings_cookie_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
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
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun AboutDialog(
    snackbarHostState: SnackbarHostState,
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current

    VideoGrabberAlertDialog(
        onDismissRequest = onDismiss,
        snackbarHostState = snackbarHostState,
        title = {
            Text(
                text = stringResource(R.string.settings_about_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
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
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}
