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
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import com.videograbber.app.R
import com.videograbber.app.i18n.resolve
import com.videograbber.app.ui.components.AuroraBottomBarDefaults
import com.videograbber.app.ui.components.AuroraNavTab
import com.videograbber.app.ui.components.AuroraPageHeader
import com.videograbber.app.ui.components.FloatingCapsuleBottomBar
import com.videograbber.app.ui.components.GlassHost
import com.videograbber.app.ui.components.LocalGlassHost
import com.videograbber.app.ui.components.LocalPagePreviewMode
import com.videograbber.app.ui.components.LaunchSplashOverlay
import com.videograbber.app.ui.components.ThemeBackdrop
import com.videograbber.app.ui.components.rememberEffectiveGlassMode
import com.videograbber.app.ui.designsystem.AuroraMotion
import com.videograbber.app.ui.designsystem.AuroraTypography
import com.videograbber.app.ui.designsystem.VideoGrabberTheme
import com.videograbber.app.ui.designsystem.neutralSplashColor
import com.videograbber.app.ui.navigation.MainTab
import com.videograbber.app.ui.navigation.pageCrossfadeAlpha
import com.videograbber.app.ui.navigation.titleCrossfadeAlpha
import com.videograbber.app.ui.screens.DownloadsScreen
import com.videograbber.app.ui.screens.HistoryScreen
import com.videograbber.app.ui.screens.HomeScreen
import com.videograbber.app.ui.screens.SettingsDetail
import com.videograbber.app.ui.screens.SettingsFullScreenHost
import com.videograbber.app.ui.screens.SettingsRouteState
import com.videograbber.app.ui.screens.SettingsScreen
import com.videograbber.app.ui.screens.SnifferScreen
import com.videograbber.app.domain.model.GlassEffectMode
import com.videograbber.app.domain.model.SplashImage
import com.videograbber.app.domain.model.ThemeMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.CancellationException

private sealed interface SettingsScene {
    data object Main : SettingsScene
    data class Full(val route: SettingsRouteState) : SettingsScene
}

private fun SettingsScene.stateKey(): String = when (this) {
    SettingsScene.Main -> "settings-main"
    is SettingsScene.Full ->
        "settings-${route.detail?.name ?: "home"}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell(showLaunchSplash: Boolean = false) {
    val vm: MainViewModel = viewModel()
    val updateVm: AppUpdateViewModel = viewModel()
    val appViewModel: AppViewModel = viewModel()
    // 外壳不订阅下载进度，避免进度变化带动整页重组。
    val shellFlow = remember(vm) { vm.uiState.map { it.withoutProgress() }.distinctUntilChanged() }
    val state by shellFlow.collectAsState(initial = remember(vm) { vm.uiState.value.withoutProgress() })
    val updateState by updateVm.uiState.collectAsState()
    val navState by appViewModel.navState.collectAsState()
    val sharedText by appViewModel.sharedText.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val hazeState = remember { HazeState() }
    val effectiveGlassMode = rememberEffectiveGlassMode(state.settings.glassEffect)
    val useBackdropBlur = effectiveGlassMode != GlassEffectMode.OFF
    val darkTheme = when (state.settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val neutralSplashBackground = neutralSplashColor(darkTheme)
    val glassHost = remember(effectiveGlassMode, hazeState) {
        GlassHost(
            effectiveMode = effectiveGlassMode,
            hazeState = hazeState,
        )
    }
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
        appViewModel.back()
        backProgress = 0f
    }

    val tabs = listOf(
        AuroraNavTab(stringResource(R.string.nav_home), Icons.Rounded.Home),
        AuroraNavTab(stringResource(R.string.nav_download), Icons.Rounded.Download),
        AuroraNavTab(stringResource(R.string.nav_history), Icons.Rounded.History),
        AuroraNavTab(stringResource(R.string.nav_settings), Icons.Rounded.Settings),
    )
    val tabTitles = tabs.map { it.label }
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
    val isSettingsFull = settingsScene is SettingsScene.Full
    val isGestureRevealingBar = isSettingsFull && backProgress > 0f
    val barVisibility = remember {
        Animatable(if (isSettingsFull) 0f else 1f)
    }
    val barRevealDistance = with(density) {
        (
            AuroraBottomBarDefaults.Height +
                AuroraBottomBarDefaults.BottomMargin +
                navigationBarBottom
            ).toPx()
    }

    LaunchedEffect(isSettingsFull, isGestureRevealingBar) {
        if (!isGestureRevealingBar) {
            barVisibility.animateTo(
                targetValue = if (isSettingsFull) 0f else 1f,
                animationSpec = tween(
                    durationMillis = AuroraMotion.PageTransitionMs,
                    easing = AuroraMotion.StandardEasing,
                ),
            )
        }
    }

    LaunchedEffect(backProgress, isSettingsFull) {
        if (isSettingsFull && backProgress > 0f) {
            barVisibility.snapTo(backProgress.coerceIn(0f, 1f))
        }
    }

    val tabPosition = remember {
        Animatable(navState.tab.ordinal.toFloat())
    }
    val tabPositionState = tabPosition.asState()

    LaunchedEffect(navState.tab) {
        tabPosition.animateTo(
            targetValue = navState.tab.ordinal.toFloat(),
            animationSpec = AuroraMotion.PageTransition,
        )
    }

    val snifferProgress = remember {
        Animatable(if (showSniffer) 1f else 0f)
    }
    var snifferComposed by remember { mutableStateOf(showSniffer) }

    LaunchedEffect(showSniffer) {
        if (showSniffer) {
            snifferComposed = true
            snifferProgress.animateTo(
                targetValue = 1f,
                animationSpec = AuroraMotion.PageTransition,
            )
        } else {
            snifferProgress.animateTo(
                targetValue = 0f,
                animationSpec = AuroraMotion.PageTransition,
            )
            snifferComposed = false
        }
    }

    val normalHeaderActive by remember {
        derivedStateOf { snifferProgress.value < 0.5f }
    }
    val snifferHeaderActive by remember {
        derivedStateOf { snifferProgress.value >= 0.5f }
    }

    VideoGrabberTheme(settings = state.settings) {
        CompositionLocalProvider(LocalGlassHost provides glassHost) {
            Box(modifier = Modifier.fillMaxSize()) {
            ThemeBackdrop(wallpaper = state.settings.wallpaper)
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
                    (
                        fadeIn(AuroraMotion.PageTransition) togetherWith
                            fadeOut(AuroraMotion.PageTransition)
                        ).using(SizeTransform(clip = false))
                },
                label = "settings-scene"
            ) { scene ->
                settingsStateHolder.SaveableStateProvider(scene.stateKey()) {
                    if (scene is SettingsScene.Full) {
                        SettingsFullScreenHost(
                            route = scene.route,
                            state = state,
                            onBack = appViewModel::settingsBack,
                            onUpdateSettings = vm::updateSettings,
                            onSaveToken = vm::saveGitHubToken,
                            onDeleteToken = vm::deleteGitHubToken,
                            onTestCookieConnection = vm::testGitHubCookieConnection,
                            onUpdateCookies = vm::updateGitHubCookies,
                            onDeleteCookies = vm::deleteGitHubCookies,
                            onSavePlatformCookie = vm::savePlatformCookie,
                            onDeletePlatformCookie = vm::deletePlatformCookie,
                            onUpdateYtDlp = vm::updateYtDlpEngine,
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
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    AuroraPageHeader(
                                        title = "",
                                        titleContent = {
                                            TabTitleStack(
                                                titles = tabTitles,
                                                positionState = tabPositionState,
                                            )
                                        },
                                        modifier = Modifier
                                            .statusBarsPadding()
                                            .graphicsLayer {
                                                alpha = (
                                                    1f - 2f * snifferProgress.value
                                                    ).coerceIn(0f, 1f)
                                            },
                                        actions = {
                                            IconButton(
                                                onClick = appViewModel::openSniffer,
                                                enabled = normalHeaderActive,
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
                                    )
                                    if (snifferComposed) {
                                        AuroraPageHeader(
                                            title = stringResource(R.string.web_sniffer_title),
                                            subtitle = stringResource(
                                                R.string.web_sniffer_subtitle
                                            ),
                                            onBack = appViewModel::closeSniffer,
                                            backEnabled = snifferHeaderActive,
                                            modifier = Modifier
                                                .statusBarsPadding()
                                                .graphicsLayer {
                                                    alpha = (
                                                        2f * snifferProgress.value - 1f
                                                        ).coerceIn(0f, 1f)
                                                }
                                        )
                                    }
                                }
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
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            alpha = (
                                                1f - snifferProgress.value
                                                ).coerceIn(0f, 1f)
                                        }
                                ) {
                                    MainTab.entries.forEach { tab ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    alpha = pageCrossfadeAlpha(
                                                        position = tabPositionState.value,
                                                        index = tab.ordinal,
                                                    )
                                                }
                                                .zIndex(if (navState.tab == tab) 1f else 0f)
                                                .layout { measurable, constraints ->
                                                    val p = measurable.measure(constraints)
                                                    layout(p.width, p.height) {
                                                        if (navState.tab == tab ||
                                                            pageCrossfadeAlpha(
                                                                tabPositionState.value,
                                                                tab.ordinal,
                                                            ) > 0f
                                                        ) {
                                                            p.place(0, 0)
                                                        }
                                                    }
                                                }
                                        ) {
                                            CompositionLocalProvider(
                                                LocalPagePreviewMode provides (
                                                    tab.ordinal != navState.tab.ordinal ||
                                                        showSniffer
                                                    )
                                            ) {
                                                when (tab) {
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
                                                        state = vm.uiState.collectAsState().value,
                                                        onCancel = vm::cancelDownload,
                                                        onRetry = vm::retryDownload,
                                                        onDeleteCompleted = vm::deleteCompleted,
                                                        onShowToast = vm::showToast,
                                                        onGoHome = {
                                                            appViewModel.selectTab(MainTab.HOME)
                                                        },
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
                                                        onGoHome = {
                                                            appViewModel.selectTab(MainTab.HOME)
                                                        },
                                                        bottomContentPadding = bottomContentPadding,
                                                    )

                                                    MainTab.SETTINGS -> SettingsScreen(
                                                        themeMode = state.settings.themeMode,
                                                        onSelectTheme = { mode ->
                                                            vm.updateSettings(
                                                                state.settings.copy(themeMode = mode)
                                                            )
                                                        },
                                                        glassEffect = state.settings.glassEffect,
                                                        effectiveGlassEffect = effectiveGlassMode,
                                                        onSelectGlassEffect = { mode ->
                                                            vm.updateSettings(
                                                                state.settings.copy(glassEffect = mode)
                                                            )
                                                        },
                                                        appIconStyle = state.settings.appIconStyle,
                                                        onOpenDetail = appViewModel::openSettingsDetail,
                                                        onOpenSniffer = appViewModel::openSniffer,
                                                        bottomContentPadding = bottomContentPadding,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (snifferComposed) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .zIndex(2f)
                                            .graphicsLayer {
                                                alpha = snifferProgress.value.coerceIn(0f, 1f)
                                            }
                                    ) {
                                        SnifferScreen(
                                            state = state,
                                            onVideoDetected = vm::addSniffedVideo,
                                            onClearDetected = vm::clearSniffedVideos,
                                            onDownload = vm::startDownload,
                                            bottomContentPadding = bottomContentPadding,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (barVisibility.value > 0.001f) {
                FloatingCapsuleBottomBar(
                    tabs = tabs,
                    selectedIndex = navState.tab.ordinal,
                    position = tabPosition,
                    onSelect = { index ->
                        appViewModel.selectTab(MainTab.entries[index])
                    },
                    activeDownloadCount = state.activeTasks.size,
                    hazeState = hazeState,
                    blurEnabled = useBackdropBlur,
                    glassMode = effectiveGlassMode,
                    enabled = !isSettingsFull,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .graphicsLayer {
                            alpha = barVisibility.value.coerceIn(0f, 1f)
                            translationY =
                                (1f - barVisibility.value) * barRevealDistance
                        },
                )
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
            var launchSplashConsumed by remember { mutableStateOf(false) }
            LaunchedEffect(showLaunchSplash, state.settings.splashImage) {
                if (!showLaunchSplash ||
                    state.settings.splashImage == SplashImage.NONE
                ) {
                    launchSplashConsumed = true
                }
            }
            if (
                !launchSplashConsumed &&
                showLaunchSplash &&
                state.settings.splashImage != SplashImage.NONE
            ) {
                LaunchSplashOverlay(
                    image = state.settings.splashImage,
                    iconStyle = state.settings.appIconStyle,
                    backgroundColor = neutralSplashBackground,
                    onFinished = { launchSplashConsumed = true },
                )
            }
            }
        }
    }
}

@Composable
private fun TabTitleStack(
    titles: List<String>,
    positionState: State<Float>,
) {
    Box {
        titles.forEachIndexed { index, title ->
            Text(
                text = title,
                style = AuroraTypography.headlineLarge,
                modifier = Modifier.graphicsLayer {
                    alpha = titleCrossfadeAlpha(
                        position = positionState.value,
                        index = index,
                    )
                },
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
