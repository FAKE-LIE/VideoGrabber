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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videograbber.app.BuildConfig
import com.videograbber.app.RuntimeLogDialog
import com.videograbber.app.data.AppSettings
import com.videograbber.app.data.EngineMode
import com.videograbber.app.data.PreferredQuality
import com.videograbber.app.data.ThemeMode
import com.videograbber.app.data.XGifMode
import com.videograbber.app.data.YtDlpStatus
import com.videograbber.app.ui.MainUiState
import com.videograbber.app.ui.components.VideoGrabberAlertDialog

private enum class SettingsDialogType {
    NONE,
    THEME,
    DOWNLOAD,
    EXTRACTION,
    COOKIE,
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
                        text = "设置 / Settings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "按功能分类管理应用设置 / Manage app settings by category",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            SettingsSection(title = "外观设置 / Appearance") {
                SettingsEntryRow(
                    icon = Icons.Rounded.Palette,
                    title = "主题模式 / Theme Mode",
                    summary = settings.themeMode.label,
                    onClick = { openDialog = SettingsDialogType.THEME }
                )
            }
        }

        item {
            SettingsSection(title = "下载设置 / Download") {
                SettingsEntryRow(
                    icon = Icons.Rounded.Download,
                    title = "下载相关配置 / Download Preferences",
                    summary = "Wi-Fi 下载限制与 M3U8 并发数 / Wi-Fi limit & M3U8 concurrency",
                    onClick = { openDialog = SettingsDialogType.DOWNLOAD }
                )
            }
        }

        item {
            SettingsSection(title = "解析设置 / Extraction") {
                SettingsEntryRow(
                    icon = Icons.Rounded.Tune,
                    title = "解析引擎与画质 / Engine & Quality",
                    summary = "解析策略、画质、GIF 与 yt-dlp 更新 / Engine, quality, GIF & yt-dlp",
                    onClick = { openDialog = SettingsDialogType.EXTRACTION }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )
                SettingsEntryRow(
                    icon = Icons.Rounded.TravelExplore,
                    title = "网页嗅探 / Web Sniffer",
                    summary = "打开内置网页嗅探器 / Open the built-in web sniffer",
                    onClick = onOpenSniffer
                )
            }
        }

        item {
            SettingsSection(title = "Cookie 设置 / Cookie") {
                SettingsEntryRow(
                    icon = Icons.Rounded.Cookie,
                    title = "Cookie 管理与同步 / Cookie Management & Sync",
                    summary = "GitHub Token、Cookie 加密保存与同步 / GitHub token, encrypted cookies & sync",
                    onClick = { openDialog = SettingsDialogType.COOKIE }
                )
            }
        }

        item {
            SettingsSection(title = "日志管理 / Logs") {
                SettingsEntryRow(
                    icon = Icons.AutoMirrored.Rounded.Article,
                    title = "运行日志 / Runtime Logs",
                    summary = "查看解析、下载与引擎更新记录 / View extraction, download & engine update logs",
                    onClick = { openDialog = SettingsDialogType.LOGS }
                )
            }
        }

        item {
            SettingsSection(title = "关于应用 / About") {
                SettingsEntryRow(
                    icon = Icons.Rounded.Info,
                    title = "版本信息与声明 / Version & License",
                    summary = "版本 ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · 仓库、协议与免责声明 / Repository, license & disclaimer",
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
                text = "主题模式 / Theme Mode",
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
                                text = mode.label,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = mode.desc,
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
                Text("关闭 / Close")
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
                text = "下载设置 / Download Settings",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SettingsSwitchRow(
                    title = "仅在 Wi-Fi 下下载 / Wi-Fi Only",
                    description = "防止消耗移动流量 / Avoid mobile data usage",
                    checked = wifiOnly,
                    onCheckedChange = { wifiOnly = it }
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "M3U8 分片并发数 / HLS Concurrency",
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
                                label = { Text("$n 线程 / threads") }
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
                Text("保存 / Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消 / Cancel")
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
                text = "解析设置 / Extraction Settings",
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
                        text = "解析引擎策略 / Extraction Engine",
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
                                label = { Text(mode.label, fontSize = 12.sp) }
                            )
                        }
                    }
                    Text(
                        text = engineMode.desc,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column {
                    Text(
                        text = "默认优先画质（yt-dlp）/ Preferred Quality",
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
                                label = { Text(quality.label, fontSize = 12.sp) }
                            )
                        }
                    }
                }

                Column {
                    Text(
                        text = "X 平台 GIF 动图保存方式 / X GIF Mode",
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
                                label = { Text(mode.label, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                SettingsSwitchRow(
                    title = "使用桌面浏览器标识 / Desktop User-Agent",
                    description = "部分站点桌面端会返回更高画质 / Some sites offer better quality on desktop",
                    checked = desktopUa,
                    onCheckedChange = { desktopUa = it }
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "yt-dlp 核心引擎 / yt-dlp Engine",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = ytDlpStatus.message,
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
                            Text("正在更新 yt-dlp... / Updating yt-dlp...")
                        } else {
                            Icon(
                                Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("在线检查并更新 yt-dlp / Check & Update")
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
                Text("保存 / Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消 / Cancel")
            }
        }
    )
}

@Composable
private fun CookieSettingsDialog(
    tokenSaved: Boolean,
    cookiesSaved: Boolean,
    busy: Boolean,
    connectionMessage: String,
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
                text = "GitHub Cookie 管理 / GitHub Cookie Management",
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
                    Text("不知道怎么提取？点这里！ / Need help extracting? Click here!")
                }

                Text(
                    text = if (tokenSaved) {
                        "Token 状态：已加密保存 / Token: Saved securely"
                    } else {
                        "Token 状态：尚未保存 / Token: Not saved"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = githubToken,
                    onValueChange = { githubToken = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("GitHub Fine-grained Token") },
                    placeholder = { Text("粘贴只读 Token / Paste read-only Token") },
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
                    Text("安全保存 Token / Save Token Securely")
                }

                OutlinedButton(
                    onClick = onDeleteToken,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy && tokenSaved
                ) {
                    Text("删除已保存 Token / Delete Saved Token")
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )

                Text(
                    text = "连接状态：$connectionMessage",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = onTestConnection,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy && tokenSaved
                ) {
                    Text("测试 GitHub 连接 / Test GitHub Connection")
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )

                Text(
                    text = if (cookiesSaved) {
                        "本地 Cookie：已加密保存 / Local Cookies: Saved securely"
                    } else {
                        "本地 Cookie：尚未保存 / Local Cookies: Not saved"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (formattedCookieTime != null) {
                    Text(
                        text = "本次更新成功时间：$formattedCookieTime / Last successful update: $formattedCookieTime",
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
                    Text("从 GitHub 更新 Cookie / Update Cookies")
                }

                OutlinedButton(
                    onClick = onDeleteCookies,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy && cookiesSaved
                ) {
                    Text("删除本地 Cookie / Delete Local Cookies")
                }

                Text(
                    text = "Token 和 Cookie 会在本机加密保存。请勿将 Token 或 cookies.txt 分享给他人。/ Token and cookies are encrypted locally. Never share your Token or cookies.txt.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭 / Close")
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
                text = "关于应用 / About",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "原视频助手 / VideoGrabber",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "版本 / Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "开源仓库 / Repository: github.com/FAKE-LIE/VideoGrabber",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "开源协议 / License: GPL-3.0（集成 yt-dlp + FFmpeg）",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "免责声明：仅用于保存公开可访问、已获授权的非加密媒体；严禁用于侵权、绕过 DRM 或破解加密内容。\n\nDisclaimer: Only use for authorized, publicly accessible, non-encrypted media. Never use for infringement, DRM circumvention or encrypted content.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = {
                        uriHandler.openUri("https://github.com/FAKE-LIE/VideoGrabber")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("打开 GitHub 仓库 / Open GitHub Repository")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭 / Close")
            }
        }
    )
}
