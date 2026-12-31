package com.videograbber.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.videograbber.app.data.AppSettings
import com.videograbber.app.data.EngineMode
import com.videograbber.app.data.PreferredQuality
import com.videograbber.app.data.XGifMode
import com.videograbber.app.data.YtDlpStatus
import com.videograbber.app.ui.MainViewModel
import com.videograbber.app.ui.screens.DownloadsScreen
import com.videograbber.app.ui.screens.HomeScreen
import com.videograbber.app.ui.screens.SnifferScreen
import com.videograbber.app.ui.theme.VideoGrabberTheme

private data class BottomTab(val label: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {
    private var incomingSharedText by mutableStateOf<String?>(null)

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        readShareIntent(intent)

        setContent {
            val vm: MainViewModel = viewModel()
            val state by vm.uiState.collectAsState()
            val snackbarHostState = remember { SnackbarHostState() }
            var currentTab by remember { mutableIntStateOf(0) }
            var showSettings by remember { mutableStateOf(false) }
            var showRuntimeLogs by remember { mutableStateOf(false) }

            val notifLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    notifLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
                vm.toast.collect { msg ->
                    snackbarHostState.showSnackbar(msg)
                }
            }

            LaunchedEffect(incomingSharedText) {
                val text = incomingSharedText
                if (!text.isNullOrBlank()) {
                    vm.updateInput(text)
                    currentTab = 0
                    vm.parseCurrentInput()
                    incomingSharedText = null
                }
            }

            val tabs = remember {
                listOf(
                    BottomTab("解析下载", Icons.Rounded.Link),
                    BottomTab("网页嗅探", Icons.Rounded.TravelExplore),
                    BottomTab("下载管理", Icons.Rounded.Download)
                )
            }

            VideoGrabberTheme {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = {
                        SnackbarHost(snackbarHostState)
                    },
                    topBar = {
                        TopAppBar(
                            title = {
                                Column {
                                    Text(
                                        "原视频助手",
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "v${BuildConfig.VERSION_NAME} · 全中文多平台版",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            actions = {
                                IconButton(
                                    onClick = { showSettings = true }
                                ) {
                                    Icon(
                                        Icons.Rounded.Settings,
                                        contentDescription = "设置"
                                    )
                                }
                            }
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            tabs.forEachIndexed { idx, tab ->
                                NavigationBarItem(
                                    selected = currentTab == idx,
                                    onClick = { currentTab = idx },
                                    icon = {
                                        if (idx == 2 && state.activeTasks.isNotEmpty()) {
                                            BadgedBox(
                                                badge = {
                                                    Badge {
                                                        Text("${state.activeTasks.size}")
                                                    }
                                                }
                                            ) {
                                                Icon(tab.icon, contentDescription = tab.label)
                                            }
                                        } else if (idx == 1 && state.sniffedVideos.isNotEmpty()) {
                                            BadgedBox(
                                                badge = {
                                                    Badge {
                                                        Text("${state.sniffedVideos.size}")
                                                    }
                                                }
                                            ) {
                                                Icon(tab.icon, contentDescription = tab.label)
                                            }
                                        } else {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (currentTab) {
                            0 -> HomeScreen(
                                state = state,
                                onInputChange = vm::updateInput,
                                onClear = vm::clearInput,
                                onParse = vm::parseCurrentInput,
                                onDownload = vm::startDownload,
                                onDownloadAll = vm::downloadAll,
                                onOpenSniffer = { url ->
                                    vm.openInSniffer(url)
                                    currentTab = 1
                                },
                                onClearHistory = vm::clearHistory
                            )

                            1 -> SnifferScreen(
                                state = state,
                                onVideoDetected = vm::addSniffedVideo,
                                onClearDetected = vm::clearSniffedVideos,
                                onDownload = vm::startDownload
                            )

                            else -> DownloadsScreen(
                                state = state,
                                onCancel = vm::cancelDownload,
                                onRetry = vm::retryDownload,
                                onDeleteCompleted = vm::deleteCompleted,
                                onShowToast = vm::showToast
                            )
                        }
                    }
                }

                if (showSettings) {
                    SettingsDialog(
                        settings = state.settings,
                        ytDlpStatus = state.ytDlpStatus,
                        cookieTokenSaved = state.cookieTokenSaved,
                        cookieSaved = state.cookieSaved,
                        cookieBusy = state.cookieBusy,
                        cookieConnectionMessage = state.cookieConnectionMessage,
                        cookieLastUpdatedAt = state.cookieLastUpdatedAt,
                        onSaveToken = vm::saveGitHubToken,
                        onDeleteToken = vm::deleteGitHubToken,
                        onTestCookieConnection = vm::testGitHubCookieConnection,
                        onUpdateCookies = vm::updateGitHubCookies,
                        onDeleteCookies = vm::deleteGitHubCookies,
                        onUpdateYtDlp = vm::updateYtDlpEngine,
                        onOpenLogs = {
                            showSettings = false
                            showRuntimeLogs = true
                        },
                        onDismiss = {
                            showSettings = false
                        },
                        onSave = {
                            vm.updateSettings(it)
                            showSettings = false
                            vm.showToast("设置已保存 / Settings saved")
                        }
                    )
                }

                if (showRuntimeLogs) {
                    RuntimeLogDialog(
                        onDismiss = {
                            showRuntimeLogs = false
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readShareIntent(intent)
    }

    private fun readShareIntent(intent: Intent?) {
        if (
            intent?.action == Intent.ACTION_SEND &&
            intent.type?.startsWith("text/") == true
        ) {
            incomingSharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
        }
    }
}

@Composable
private fun SettingsDialog(
    settings: AppSettings,
    ytDlpStatus: YtDlpStatus,
    cookieTokenSaved: Boolean,
    cookieSaved: Boolean,
    cookieBusy: Boolean,
    cookieConnectionMessage: String,
    cookieLastUpdatedAt: Long?,
    onSaveToken: (String) -> Unit,
    onDeleteToken: () -> Unit,
    onTestCookieConnection: () -> Unit,
    onUpdateCookies: () -> Unit,
    onDeleteCookies: () -> Unit,
    onUpdateYtDlp: () -> Unit,
    onOpenLogs: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (AppSettings) -> Unit
) {
    var concurrency by remember { mutableIntStateOf(settings.hlsConcurrency) }
    var desktopUa by remember { mutableStateOf(settings.useDesktopUserAgent) }
    var wifiOnly by remember { mutableStateOf(settings.wifiOnly) }
    var engineMode by remember { mutableStateOf(settings.engineMode) }
    var preferredQuality by remember { mutableStateOf(settings.preferredQuality) }
    var xGifMode by remember { mutableStateOf(settings.xGifMode) }
    var githubToken by remember { mutableStateOf("") }
    val uriHandler = LocalUriHandler.current

    val formattedCookieTime = cookieLastUpdatedAt?.let {
        java.text.SimpleDateFormat(
            "yyyy-MM-dd HH:mm:ss",
            java.util.Locale.getDefault()
        ).format(java.util.Date(it))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("下载与解析设置 / Download & Extraction Settings", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text("解析引擎策略 / Extraction Engine", style = MaterialTheme.typography.labelLarge)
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
                        engineMode.desc,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column {
                    Text("默认优先画质（yt-dlp）/ Preferred Quality", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PreferredQuality.entries.forEach { q ->
                            FilterChip(
                                selected = preferredQuality == q,
                                onClick = { preferredQuality = q },
                                label = { Text(q.label, fontSize = 12.sp) }
                            )
                        }
                    }
                }

                Column {
                    Text("X 平台 GIF 动图保存方式 / X GIF Mode", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        XGifMode.entries.forEach { g ->
                            FilterChip(
                                selected = xGifMode == g,
                                onClick = { xGifMode = g },
                                label = { Text(g.label, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                Column {
                    Text("M3U8 分片并发数 / HLS Concurrency", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 4, 6).forEach { n ->
                            FilterChip(
                                selected = concurrency == n,
                                onClick = { concurrency = n },
                                label = { Text("${n} 线程") }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("使用桌面浏览器标识 / Desktop User-Agent", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "部分站点桌面端会返回更高画质 / Some sites offer better quality on desktop",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = desktopUa, onCheckedChange = { desktopUa = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("仅在 Wi-Fi 下下载 / Wi-Fi Only", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "防止消耗移动流量 / Avoid mobile data usage",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = wifiOnly, onCheckedChange = { wifiOnly = it })
                }

                HorizontalDivider()

                // GitHub Cookie 管理 / GitHub Cookie Management
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "GitHub Cookie 管理 / GitHub Cookie Management",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    TextButton(
                        onClick = {
                            uriHandler.openUri("https://github.com/FAKE-LIE/cookie-converter")
                        }
                    ) {
                        Text("不知道怎么提取？点这里！")
                    }

                    Text(
                        if (cookieTokenSaved) {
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
                        enabled = !cookieBusy
                    )

                    Button(
                        onClick = {
                            onSaveToken(githubToken)
                            githubToken = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !cookieBusy && githubToken.isNotBlank()
                    ) {
                        Text("安全保存 Token / Save Token Securely")
                    }

                    OutlinedButton(
                        onClick = onDeleteToken,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !cookieBusy && cookieTokenSaved
                    ) {
                        Text("删除已保存 Token / Delete Saved Token")
                    }

                    HorizontalDivider()

                    Text(
                        "连接状态：$cookieConnectionMessage",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = onTestCookieConnection,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !cookieBusy && cookieTokenSaved
                    ) {
                        Text("测试 GitHub 连接 / Test GitHub Connection")
                    }

                    HorizontalDivider()

                    Text(
                        if (cookieSaved) {
                            "本地 Cookie：已加密保存 / Local Cookies: Saved securely"
                        } else {
                            "本地 Cookie：尚未保存 / Local Cookies: Not saved"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (formattedCookieTime != null) {
                        Text(
                            "本次更新成功时间：$formattedCookieTime / Last successful update: $formattedCookieTime",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = onUpdateCookies,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !cookieBusy && cookieTokenSaved
                    ) {
                        if (cookieBusy) {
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
                        enabled = !cookieBusy && cookieSaved
                    ) {
                        Text("删除本地 Cookie / Delete Local Cookies")
                    }

                    Text(
                        "Token 和 Cookie 会在本机加密保存。请勿将 Token 或 cookies.txt 分享给他人。/ Token and cookies are encrypted locally. Never share your Token or cookies.txt.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider()

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("yt-dlp 核心引擎 / yt-dlp Engine", style = MaterialTheme.typography.labelLarge)
                    Text(
                        ytDlpStatus.message,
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

                HorizontalDivider()

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("故障排查 / Troubleshooting", style = MaterialTheme.typography.labelLarge)
                    Text(
                        "查看解析、下载和引擎更新的运行记录。/ View extraction, download and engine update logs.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onOpenLogs,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("运行日志 / Runtime Logs")
                    }
                }

                Text(
                    "开源仓库：github.com/FAKE-LIE/VideoGrabber\n" +
                        "开源协议：GPL-3.0（集成 yt-dlp + FFmpeg）\n" +
                        "免责声明：仅用于保存公开可访问、已获授权的非加密媒体；严禁用于侵权、绕过 DRM 或破解加密内容。\n\n" +
                        "Open-source license: GPL-3.0 (yt-dlp + FFmpeg)\n" +
                        "Disclaimer: Only use for authorized, publicly accessible, non-encrypted media.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        settings.copy(
                            hlsConcurrency = concurrency,
                            useDesktopUserAgent = desktopUa,
                            wifiOnly = wifiOnly,
                            engineMode = engineMode,
                            preferredQuality = preferredQuality,
                            xGifMode = xGifMode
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