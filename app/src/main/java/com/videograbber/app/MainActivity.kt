package com.videograbber.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.videograbber.app.data.AppSettings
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

            val notifLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                vm.toast.collect { msg -> snackbarHostState.showSnackbar(msg) }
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
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            title = { Text("原视频助手", fontWeight = FontWeight.Bold) },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            actions = {
                                IconButton(onClick = { showSettings = true }) {
                                    Icon(Icons.Rounded.Settings, contentDescription = "设置")
                                }
                            }
                        )
                    },
                    bottomBar = {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            tabs.forEachIndexed { idx, tab ->
                                NavigationBarItem(
                                    selected = currentTab == idx,
                                    onClick = { currentTab = idx },
                                    icon = {
                                        if (idx == 2 && state.activeTasks.isNotEmpty()) {
                                            BadgedBox(badge = { Badge { Text("${state.activeTasks.size}") } }) {
                                                Icon(tab.icon, contentDescription = tab.label)
                                            }
                                        } else if (idx == 1 && state.sniffedVideos.isNotEmpty()) {
                                            BadgedBox(badge = { Badge { Text("${state.sniffedVideos.size}") } }) {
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
                        onDismiss = { showSettings = false },
                        onSave = {
                            vm.updateSettings(it)
                            showSettings = false
                            vm.showToast("设置已保存")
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
        if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            incomingSharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
        }
    }
}

@Composable
private fun SettingsDialog(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (AppSettings) -> Unit
) {
    var concurrency by remember { mutableIntStateOf(settings.hlsConcurrency) }
    var desktopUa by remember { mutableStateOf(settings.useDesktopUserAgent) }
    var wifiOnly by remember { mutableStateOf(settings.wifiOnly) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("下载与解析设置", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column {
                    Text("M3U8 分片并发数", style = MaterialTheme.typography.labelLarge)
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
                        Text("使用桌面浏览器标识", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "部分站点桌面端会返回更高画质",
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
                        Text("仅在 Wi-Fi 下下载", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "防止消耗移动流量",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = wifiOnly, onCheckedChange = { wifiOnly = it })
                }
                Text(
                    "开源仓库：github.com/FAKE-LIE/VideoGrabber\n免责声明：仅用于保存公开可访问、已获授权的非加密视频，严禁用于侵权或绕过 DRM。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    settings.copy(
                        hlsConcurrency = concurrency,
                        useDesktopUserAgent = desktopUa,
                        wifiOnly = wifiOnly
                    )
                )
            }) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
