package com.videograbber.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.videograbber.app.R
import com.videograbber.app.domain.model.ThemeMode
import com.videograbber.app.download.DownloadEngine
import com.videograbber.app.ui.MainViewModel
import com.videograbber.app.ui.AppUpdateViewModel
import com.videograbber.app.ui.components.FloatingGlassBottomBar
import com.videograbber.app.ui.components.FloatingGlassBottomBarDefaults
import com.videograbber.app.ui.components.FloatingGlassTab
import com.videograbber.app.ui.components.rememberBackdropBlurAvailable
import com.videograbber.app.ui.screens.DownloadsScreen
import com.videograbber.app.ui.screens.HistoryScreen
import com.videograbber.app.ui.screens.HomeScreen
import com.videograbber.app.ui.screens.SettingsScreen
import com.videograbber.app.ui.screens.SettingsFullScreenHost
import com.videograbber.app.ui.screens.SettingsCategory
import com.videograbber.app.ui.screens.SettingsDetail
import com.videograbber.app.ui.screens.SettingsRouteState
import com.videograbber.app.ui.screens.SettingsTransitionDirection
import com.videograbber.app.ui.screens.depth
import com.videograbber.app.ui.screens.settingsTransitionDirection
import com.videograbber.app.ui.screens.SnifferScreen
import com.videograbber.app.ui.designsystem.VideoGrabberTheme
import com.videograbber.app.i18n.AppLanguageManager
import com.videograbber.app.i18n.resolve
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze

private sealed interface SettingsScene {
    data object Main : SettingsScene
    data class Full(val route: SettingsRouteState) : SettingsScene
}

private val SettingsScene.depth: Int
    get() = when (this) {
        SettingsScene.Main -> 0
        is SettingsScene.Full -> route.depth
    }

private fun SettingsScene.stateKey(): String = when (this) {
    SettingsScene.Main -> "settings-main"
    is SettingsScene.Full ->
        "settings-${route.category?.name}-${route.detail?.name ?: "list"}"
}

class MainActivity : ComponentActivity() {
    private var incomingSharedText by mutableStateOf<String?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(
            AppLanguageManager.applyLanguage(newBase, AppLanguageManager.currentLanguage())
        )
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        applyStartupTheme()
        super.onCreate(savedInstanceState)
        DownloadEngine.ensureNotificationChannel(applicationContext)
        enableEdgeToEdge()
        readShareIntent(intent)

        setContent {
            val vm: MainViewModel = viewModel()
            val updateVm: AppUpdateViewModel = viewModel()
            val state by vm.uiState.collectAsState()
            val updateState by updateVm.uiState.collectAsState()
            val snackbarHostState = remember { SnackbarHostState() }
            val hazeState = remember { HazeState() }
            val useBackdropBlur = rememberBackdropBlurAvailable()
            var currentTab by rememberSaveable { mutableIntStateOf(0) }
            var showSniffer by rememberSaveable { mutableStateOf(false) }
            var settingsRoute by rememberSaveable { mutableStateOf(SettingsRouteState.Home) }
            val settingsStateHolder = rememberSaveableStateHolder()
            var appliedLanguage by remember { mutableStateOf(state.settings.language) }
            val density = LocalDensity.current
            val layoutDirection = LocalLayoutDirection.current
            val navigationBarBottom = with(density) {
                WindowInsets.navigationBars.getBottom(this).toDp()
            }
            val bottomContentPadding =
                navigationBarBottom + FloatingGlassBottomBarDefaults.ContentClearance

            LaunchedEffect(state.settings.language) {
                if (state.settings.language != appliedLanguage) {
                    appliedLanguage = state.settings.language
                    recreate()
                }
            }

            val notifLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { }
            val toastContext = LocalContext.current

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    notifLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
                vm.toast.collect { msg ->
                    snackbarHostState.showSnackbar(msg.resolve(toastContext))
                }
            }

            LaunchedEffect(Unit) {
                updateVm.uiState.collect { update ->
                    val prompt = update.pendingPrompt ?: return@collect
                    updateVm.consumePrompt()
                    val result = snackbarHostState.showSnackbar(
                        message = toastContext.getString(
                            R.string.update_snackbar_available,
                            prompt.versionName
                        ),
                        actionLabel = toastContext.getString(R.string.update_action_view)
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        currentTab = 3
                        settingsRoute = SettingsRouteState(
                            category = SettingsCategory.ABOUT_UPDATE,
                            detail = SettingsDetail.UPDATE
                        )
                    }
                }
            }

            LaunchedEffect(incomingSharedText) {
                val text = incomingSharedText
                if (!text.isNullOrBlank()) {
                    vm.updateInput(text)
                    currentTab = 0
                    showSniffer = false
                    settingsRoute = SettingsRouteState.Home
                    vm.parseCurrentInput()
                    incomingSharedText = null
                }
            }

            BackHandler(enabled = showSniffer) {
                showSniffer = false
            }
            BackHandler(
                enabled = currentTab == 3 && !showSniffer && settingsRoute.isFullScreen
            ) {
                settingsRoute = settingsRoute.back()
            }

            val tabs = listOf(
                FloatingGlassTab(stringResource(R.string.nav_home), Icons.Rounded.Home),
                FloatingGlassTab(stringResource(R.string.nav_download), Icons.Rounded.Download),
                FloatingGlassTab(stringResource(R.string.nav_history), Icons.Rounded.History),
                FloatingGlassTab(stringResource(R.string.nav_settings), Icons.Rounded.Settings)
            )
            val settingsScene = if (
                currentTab == 3 && !showSniffer && settingsRoute.isFullScreen
            ) {
                SettingsScene.Full(settingsRoute)
            } else {
                SettingsScene.Main
            }

            VideoGrabberTheme(themeMode = state.settings.themeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = settingsScene,
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            val transform = when (
                                settingsTransitionDirection(
                                    initialState.depth,
                                    targetState.depth
                                )
                            ) {
                                SettingsTransitionDirection.FORWARD -> (
                                    slideInHorizontally(
                                        animationSpec = tween(
                                            durationMillis = 300,
                                            easing = FastOutSlowInEasing
                                        )
                                    ) { it } + fadeIn(tween(300))
                                    ) togetherWith (
                                    slideOutHorizontally(
                                        animationSpec = tween(
                                            durationMillis = 300,
                                            easing = FastOutSlowInEasing
                                        )
                                    ) { -it / 4 } + fadeOut(tween(300))
                                    )

                                SettingsTransitionDirection.BACKWARD -> (
                                    slideInHorizontally(
                                        animationSpec = tween(
                                            durationMillis = 300,
                                            easing = FastOutSlowInEasing
                                        )
                                    ) { -it } + fadeIn(tween(300))
                                    ) togetherWith (
                                    slideOutHorizontally(
                                        animationSpec = tween(
                                            durationMillis = 300,
                                            easing = FastOutSlowInEasing
                                        )
                                    ) { it / 4 } + fadeOut(tween(300))
                                    )

                                SettingsTransitionDirection.NONE ->
                                    EnterTransition.None togetherWith ExitTransition.None
                            }
                            transform.using(SizeTransform(clip = false))
                        },
                        label = "settings-scene"
                    ) { scene ->
                        settingsStateHolder.SaveableStateProvider(scene.stateKey()) {
                            if (scene is SettingsScene.Full) {
                                SettingsFullScreenHost(
                                    route = scene.route,
                                    state = state,
                                    onBack = {
                                        if (settingsRoute.isFullScreen) {
                                            settingsRoute = settingsRoute.back()
                                        }
                                    },
                                    onOpenDetail = { detail ->
                                        if (settingsRoute.isFullScreen) {
                                            settingsRoute = settingsRoute.copy(detail = detail)
                                        }
                                    },
                                    onUpdateSettings = vm::updateSettings,
                                    onSaveToken = vm::saveGitHubToken,
                                    onDeleteToken = vm::deleteGitHubToken,
                                    onTestCookieConnection = vm::testGitHubCookieConnection,
                                    onUpdateCookies = vm::updateGitHubCookies,
                                    onDeleteCookies = vm::deleteGitHubCookies,
                                    onUpdateYtDlp = vm::updateYtDlpEngine,
                                    onOpenSniffer = {
                                        settingsRoute = SettingsRouteState.Home
                                        currentTab = 0
                                        showSniffer = true
                                    },
                                    updateState = updateState,
                                    onCheckUpdate = updateVm::checkForUpdates,
                                    onDownloadUpdate = updateVm::startDownload,
                                    onCancelDownload = updateVm::cancelDownload,
                                    onInstallUpdate = updateVm::installDownloaded
                                )
                            } else {
                                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding(),
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        TopAppBar(
                            navigationIcon = {
                                if (showSniffer) {
                                    IconButton(onClick = { showSniffer = false }) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = stringResource(R.string.action_back)
                                        )
                                    }
                                }
                            },
                            title = {
                                if (showSniffer) {
                                    Column {
                                        Text(
                                            stringResource(R.string.web_sniffer_title),
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            stringResource(R.string.web_sniffer_subtitle),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    Column {
                                        Text(
                                            stringResource(R.string.app_name),
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            stringResource(
                                                R.string.app_subtitle,
                                                BuildConfig.VERSION_NAME
                                            ),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            actions = {
                                if (!showSniffer) {
                                    IconButton(
                                        onClick = {
                                            settingsRoute = SettingsRouteState.Home
                                            currentTab = 0
                                            showSniffer = true
                                        }
                                    ) {
                                        if (state.sniffedVideos.isNotEmpty()) {
                                            BadgedBox(
                                                badge = {
                                                    Badge {
                                                        Text("${state.sniffedVideos.size}")
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Rounded.TravelExplore,
                                                    contentDescription = stringResource(
                                                        R.string.web_sniffer_title
                                                    )
                                                )
                                            }
                                        } else {
                                            Icon(
                                                Icons.Rounded.TravelExplore,
                                                contentDescription = stringResource(
                                                    R.string.web_sniffer_title
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    },
                    bottomBar = {
                        FloatingGlassBottomBar(
                            tabs = tabs,
                            selectedIndex = currentTab,
                            onSelect = { idx ->
                                settingsRoute = SettingsRouteState.Home
                                currentTab = idx
                                showSniffer = false
                            },
                            activeDownloadCount = state.activeTasks.size,
                            hazeState = hazeState,
                            blurEnabled = useBackdropBlur,
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = innerPadding.calculateTopPadding(),
                                start = innerPadding.calculateStartPadding(layoutDirection),
                                end = innerPadding.calculateEndPadding(layoutDirection),
                            )
                            .then(if (useBackdropBlur) Modifier.haze(hazeState) else Modifier)
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        if (showSniffer) {
                            SnifferScreen(
                                state = state,
                                onVideoDetected = vm::addSniffedVideo,
                                onClearDetected = vm::clearSniffedVideos,
                                onDownload = vm::startDownload,
                                bottomContentPadding = bottomContentPadding,
                            )
                        } else {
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
                                        currentTab = 0
                                        showSniffer = true
                                    },
                                    onClearHistory = vm::clearHistory,
                                    bottomContentPadding = bottomContentPadding,
                                )

                                1 -> DownloadsScreen(
                                    state = state,
                                    onCancel = vm::cancelDownload,
                                    onRetry = vm::retryDownload,
                                    onDeleteCompleted = vm::deleteCompleted,
                                    onShowToast = vm::showToast,
                                    bottomContentPadding = bottomContentPadding,
                                )

                                2 -> HistoryScreen(
                                    state = state,
                                    onParseHistory = { url ->
                                        vm.updateInput(url)
                                        vm.parseCurrentInput()
                                        currentTab = 0
                                    },
                                    onClearHistory = vm::clearHistory,
                                    bottomContentPadding = bottomContentPadding,
                                )

                                else -> SettingsScreen(
                                    onOpenCategory = { category ->
                                        settingsRoute = SettingsRouteState(category = category)
                                    },
                                    bottomContentPadding = bottomContentPadding,
                                )
                            }
                        }
                    }
                }
            }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = FloatingGlassBottomBarDefaults.ContentClearance)
        )
    }
    }
    }
    }

    private fun applyStartupTheme() {
        val themeMode = (application as VideoGrabberApp)
            .container
            .settingsRepository
            .loadSettings()
            .themeMode
        setTheme(
            when (themeMode) {
                ThemeMode.LIGHT -> R.style.Theme_VideoGrabber_Light
                ThemeMode.DARK -> R.style.Theme_VideoGrabber_Dark
                ThemeMode.SYSTEM -> R.style.Theme_VideoGrabber
            }
        )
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
