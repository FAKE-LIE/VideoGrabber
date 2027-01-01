package com.videograbber.app.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.videograbber.app.BuildConfig
import com.videograbber.app.R
import com.videograbber.app.i18n.resolve
import com.videograbber.app.ui.components.AuroraBottomBarDefaults
import com.videograbber.app.ui.components.AuroraNavTab
import com.videograbber.app.ui.components.FloatingCapsuleBottomBar
import com.videograbber.app.ui.components.rememberBackdropBlurAvailable
import com.videograbber.app.ui.designsystem.AuroraMotion
import com.videograbber.app.ui.designsystem.VideoGrabberTheme
import com.videograbber.app.ui.navigation.MainTab
import com.videograbber.app.ui.screens.DownloadsScreen
import com.videograbber.app.ui.screens.HistoryScreen
import com.videograbber.app.ui.screens.HomeScreen
import com.videograbber.app.ui.screens.SettingsDetail
import com.videograbber.app.ui.screens.SettingsFullScreenHost
import com.videograbber.app.ui.screens.SettingsRouteState
import com.videograbber.app.ui.screens.SettingsScreen
import com.videograbber.app.ui.screens.SettingsTransitionDirection
import com.videograbber.app.ui.screens.SnifferScreen
import com.videograbber.app.ui.screens.depth
import com.videograbber.app.ui.screens.settingsTransitionDirection
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.CancellationException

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell() {
    val vm: MainViewModel = viewModel()
    val updateVm: AppUpdateViewModel = viewModel()
    val appViewModel: AppViewModel = viewModel()
    val state by vm.uiState.collectAsState()
    val updateState by updateVm.uiState.collectAsState()
    val navState by appViewModel.navState.collectAsState()
    val sharedText by appViewModel.sharedText.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val hazeState = remember { HazeState() }
    val useBackdropBlur = rememberBackdropBlurAvailable()
    val settingsStateHolder = rememberSaveableStateHolder()
    val sourceContext = LocalContext.current
    val activity = sourceContext.findActivity()
    var appliedLanguage by remember { mutableStateOf(state.settings.language) }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val navigationBarBottom = with(density) {
        WindowInsets.navigationBars.getBottom(this).toDp()
    }
    val bottomContentPadding =
        navigationBarBottom + AuroraBottomBarDefaults.ContentClearance

    var backProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(state.settings.language) {
        if (state.settings.language != appliedLanguage) {
            appliedLanguage = state.settings.language
            activity?.recreate()
        }
    }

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
            snackbarHostState.showSnackbar(msg.resolve(sourceContext))
        }
    }

    LaunchedEffect(Unit) {
        updateVm.uiState.collect { update ->
            val prompt = update.pendingPrompt ?: return@collect
            updateVm.consumePrompt()
            val result = snackbarHostState.showSnackbar(
                message = sourceContext.getString(
                    R.string.update_snackbar_available,
                    prompt.versionName
                ),
                actionLabel = sourceContext.getString(R.string.update_action_view)
            )
            if (result == SnackbarResult.ActionPerformed) {
                appViewModel.openSettingsDetail(SettingsDetail.UPDATE)
            }
        }
    }

    LaunchedEffect(sharedText) {
        val text = sharedText
        if (!text.isNullOrBlank()) {
            vm.updateInput(text)
            vm.parseCurrentInput()
            appViewModel.consumeSharedText()
        }
    }

    PredictiveBackHandler(enabled = navState.canHandleBack) { progress ->
        try {
            progress.collect { event ->
                backProgress = event.progress
            }
        } catch (error: CancellationException) {
            backProgress = 0f
            throw error
        }
        backProgress = 0f
        appViewModel.back()
    }

    val tabs = listOf(
        AuroraNavTab(stringResource(R.string.nav_home), Icons.Rounded.Home),
        AuroraNavTab(stringResource(R.string.nav_download), Icons.Rounded.Download),
        AuroraNavTab(stringResource(R.string.nav_history), Icons.Rounded.History),
        AuroraNavTab(stringResource(R.string.nav_settings), Icons.Rounded.Settings),
    )
    val settingsRoute = navState.settingsRoute
    val showSniffer = navState.showSniffer
    val settingsScene = if (
        navState.tab == MainTab.SETTINGS &&
        !showSniffer &&
        settingsRoute.isFullScreen
    ) {
        SettingsScene.Full(settingsRoute)
    } else {
        SettingsScene.Main
    }

    VideoGrabberTheme(themeMode = state.settings.themeMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = settingsScene,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = 1f - 0.03f * backProgress
                        scaleX = scale
                        scaleY = scale
                        alpha = 1f - 0.12f * backProgress
                    },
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
                                    durationMillis = AuroraMotion.EmphasizedMs,
                                    easing = AuroraMotion.StandardEasing,
                                )
                            ) { it } + fadeIn(
                                tween(
                                    durationMillis = AuroraMotion.EmphasizedMs,
                                    easing = AuroraMotion.StandardEasing,
                                )
                            )
                            ) togetherWith (
                            slideOutHorizontally(
                                animationSpec = tween(
                                    durationMillis = AuroraMotion.EmphasizedMs,
                                    easing = AuroraMotion.StandardEasing,
                                )
                            ) { -it / 4 } + fadeOut(
                                tween(
                                    durationMillis = AuroraMotion.EmphasizedMs,
                                    easing = AuroraMotion.StandardEasing,
                                )
                            )
                            )

                        SettingsTransitionDirection.BACKWARD -> (
                            slideInHorizontally(
                                animationSpec = tween(
                                    durationMillis = AuroraMotion.EmphasizedMs,
                                    easing = AuroraMotion.StandardEasing,
                                )
                            ) { -it } + fadeIn(
                                tween(
                                    durationMillis = AuroraMotion.EmphasizedMs,
                                    easing = AuroraMotion.StandardEasing,
                                )
                            )
                            ) togetherWith (
                            slideOutHorizontally(
                                animationSpec = tween(
                                    durationMillis = AuroraMotion.EmphasizedMs,
                                    easing = AuroraMotion.StandardEasing,
                                )
                            ) { it / 4 } + fadeOut(
                                tween(
                                    durationMillis = AuroraMotion.EmphasizedMs,
                                    easing = AuroraMotion.StandardEasing,
                                )
                            )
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
                            onBack = appViewModel::settingsBack,
                            onOpenDetail = appViewModel::openSettingsDetail,
                            onUpdateSettings = vm::updateSettings,
                            onSaveToken = vm::saveGitHubToken,
                            onDeleteToken = vm::deleteGitHubToken,
                            onTestCookieConnection = vm::testGitHubCookieConnection,
                            onUpdateCookies = vm::updateGitHubCookies,
                            onDeleteCookies = vm::deleteGitHubCookies,
                            onUpdateYtDlp = vm::updateYtDlpEngine,
                            onOpenSniffer = appViewModel::openSniffer,
                            updateState = updateState,
                            onCheckUpdate = updateVm::checkForUpdates,
                            onDownloadUpdate = updateVm::startDownload,
                            onCancelDownload = updateVm::cancelDownload,
                            onInstallUpdate = updateVm::installDownloaded,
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
                                            IconButton(onClick = appViewModel::closeSniffer) {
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
                                                onClick = appViewModel::openSniffer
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
                                FloatingCapsuleBottomBar(
                                    tabs = tabs,
                                    selectedIndex = navState.tab.ordinal,
                                    onSelect = { index ->
                                        appViewModel.selectTab(MainTab.entries[index])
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
                                    when (navState.tab) {
                                        MainTab.HOME -> HomeScreen(
                                            state = state,
                                            onInputChange = vm::updateInput,
                                            onClear = vm::clearInput,
                                            onParse = vm::parseCurrentInput,
                                            onDownload = vm::startDownload,
                                            onDownloadAll = vm::downloadAll,
                                            onOpenSniffer = { url ->
                                                vm.openInSniffer(url)
                                                appViewModel.openSniffer()
                                            },
                                            onClearHistory = vm::clearHistory,
                                            bottomContentPadding = bottomContentPadding,
                                        )

                                        MainTab.DOWNLOADS -> DownloadsScreen(
                                            state = state,
                                            onCancel = vm::cancelDownload,
                                            onRetry = vm::retryDownload,
                                            onDeleteCompleted = vm::deleteCompleted,
                                            onShowToast = vm::showToast,
                                            bottomContentPadding = bottomContentPadding,
                                        )

                                        MainTab.HISTORY -> HistoryScreen(
                                            state = state,
                                            onParseHistory = { url ->
                                                vm.updateInput(url)
                                                vm.parseCurrentInput()
                                                appViewModel.selectTab(MainTab.HOME)
                                            },
                                            onClearHistory = vm::clearHistory,
                                            bottomContentPadding = bottomContentPadding,
                                        )

                                        MainTab.SETTINGS -> SettingsScreen(
                                            onOpenCategory = appViewModel::openSettingsCategory,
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
                    .padding(bottom = AuroraBottomBarDefaults.ContentClearance)
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
