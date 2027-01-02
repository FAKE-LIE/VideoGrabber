package com.videograbber.app.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.videograbber.app.BuildConfig
import com.videograbber.app.R
import com.videograbber.app.domain.model.MediaKind
import com.videograbber.app.domain.model.VideoCandidate
import com.videograbber.app.domain.model.VideoStreamType
import com.videograbber.app.extract.VideoExtractor
import com.videograbber.app.extract.XMediaExtractor
import com.videograbber.app.ui.MainUiState
import com.videograbber.app.ui.components.AuroraButtonStyle
import com.videograbber.app.ui.components.AuroraCard
import com.videograbber.app.ui.components.AuroraEmptyState
import com.videograbber.app.ui.components.AuroraFilterPill
import com.videograbber.app.ui.components.AuroraFilterRow
import com.videograbber.app.ui.components.AuroraPillButton
import com.videograbber.app.ui.designsystem.AuroraInnerShape
import com.videograbber.app.ui.designsystem.AuroraSpacing
import com.videograbber.app.ui.designsystem.AuroraTypography
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.concurrent.atomic.AtomicBoolean

private fun isDouyinVideoCdnRequest(url: String): Boolean {
    val host = url.toHttpUrlOrNull()?.host ?: return false
    return host == "douyinvod.com" ||
        host.endsWith(".douyinvod.com") ||
        url.contains("mime_type=video_mp4", ignoreCase = true) ||
        (url.contains("/aweme/v1/play", ignoreCase = true) &&
            !url.contains(".mp3", ignoreCase = true))
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SnifferScreen(
    state: MainUiState,
    onVideoDetected: (VideoCandidate) -> Unit,
    onClearDetected: () -> Unit,
    onDownload: (VideoCandidate) -> Unit,
    bottomContentPadding: Dp,
) {
    var addressText by remember { mutableStateOf(state.snifferUrl) }
    // 只有真正“前往”后才创建网页视图；正在输入的文字不算
    var pageUrl by remember { mutableStateOf(state.snifferUrl) }
    val initialPageTitle = stringResource(R.string.web_sniffer_title)
    var pageTitle by remember { mutableStateOf(initialPageTitle) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val webViewActive = remember { AtomicBoolean(true) }
    var showSheet by remember { mutableStateOf(false) }
    var filterTab by remember { mutableIntStateOf(0) } // 0=全部, 1=视频, 2=GIF与图片
    var douyinVideoProbe by remember { mutableStateOf(false) }

    LaunchedEffect(state.snifferUrl) {
        if (state.snifferUrl.isNotBlank() && state.snifferUrl != addressText) {
            addressText = state.snifferUrl
            pageUrl = state.snifferUrl
            douyinVideoProbe = false
            webViewRef?.loadUrl(state.snifferUrl)
        }
    }

    fun navigate(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return
        val finalUrl = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        addressText = finalUrl
        pageUrl = finalUrl
        douyinVideoProbe = false
        onClearDetected()
        webViewRef?.loadUrl(finalUrl)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = bottomContentPadding)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AuroraCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = AuroraSpacing.Large,
                        end = AuroraSpacing.Large,
                        top = AuroraSpacing.Small,
                    ),
                contentPadding = PaddingValues(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { webViewRef?.goBack() }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.sniffer_back),
                        )
                    }
                    IconButton(onClick = { webViewRef?.goForward() }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = stringResource(R.string.sniffer_forward),
                        )
                    }
                    OutlinedTextField(
                        value = addressText,
                        onValueChange = { addressText = it },
                        placeholder = {
                            Text(
                                stringResource(R.string.sniffer_address_hint),
                                maxLines = 1,
                            )
                        },
                        singleLine = true,
                        shape = AuroraInnerShape,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { navigate(addressText) }),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                    )
                    IconButton(onClick = {
                        val wv = webViewRef
                        if (wv?.url.isNullOrBlank()) navigate(addressText) else wv?.reload()
                    }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                        )
                    }
                }
            }

            // 快捷平台入口
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(
                        horizontal = AuroraSpacing.Large,
                        vertical = AuroraSpacing.Small,
                    ),
                horizontalArrangement = Arrangement.spacedBy(AuroraSpacing.Small),
            ) {
                listOf(
                    stringResource(R.string.platform_x_twitter) to "https://x.com",
                    stringResource(R.string.home_platform_youtube) to "https://m.youtube.com",
                    stringResource(R.string.home_platform_tiktok) to "https://www.tiktok.com",
                    stringResource(R.string.home_platform_douyin) to "https://www.douyin.com",
                    stringResource(R.string.home_platform_bilibili) to "https://m.bilibili.com"
                ).forEach { (label, siteUrl) ->
                    AuroraPillButton(
                        text = label,
                        onClick = { navigate(siteUrl) },
                        style = AuroraButtonStyle.Secondary,
                        minHeight = 36.dp,
                    )
                }
            }

            if (BuildConfig.DEBUG && douyinVideoProbe) {
                Text(
                    text = "调试探针：检测到抖音视频 CDN 请求（完整地址已隐藏）",
                    style = AuroraTypography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = AuroraSpacing.Large),
                )
            }

            if (loadProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { loadProgress / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (pageUrl.isBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(AuroraSpacing.XLarge),
                    contentAlignment = Alignment.Center,
                ) {
                    AuroraCard {
                        AuroraEmptyState(
                            title = stringResource(R.string.sniffer_intro_title),
                            description = stringResource(R.string.sniffer_intro_desc),
                            icon = Icons.Rounded.TravelExplore,
                        )
                    }
                }
            } else {
                AndroidView(
                    // 限制绘制范围，避免网页盖住地址栏
                    modifier = Modifier.fillMaxSize().clipToBounds(),
                    factory = { ctx ->
                        webViewActive.set(true)
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = true
                            settings.userAgentString = if (state.settings.useDesktopUserAgent) {
                                VideoExtractor.DESKTOP_UA
                            } else VideoExtractor.MOBILE_UA

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    if (!webViewActive.get()) return
                                    loadProgress = newProgress
                                }

                                override fun onReceivedTitle(view: WebView?, title: String?) {
                                    if (!webViewActive.get()) return
                                    if (!title.isNullOrBlank()) pageTitle = title
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    if (!webViewActive.get()) return
                                    if (!url.isNullOrBlank()) addressText = url
                                }

                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    if (!webViewActive.get()) {
                                        return super.shouldInterceptRequest(view, request)
                                    }
                                    val reqUrl = request?.url?.toString().orEmpty()
                                    if (reqUrl.startsWith("http")) {
                                        if (BuildConfig.DEBUG && isDouyinVideoCdnRequest(reqUrl)) {
                                            view?.post {
                                                if (webViewActive.get()) douyinVideoProbe = true
                                            }
                                        }
                                        val isVideo = VideoExtractor.isMediaUrl(reqUrl)
                                        val isImgOrGif = VideoExtractor.isSniffableImageOrGif(reqUrl)
                                        if (isVideo || isImgOrGif) {
                                            val upgradedUrl = if (reqUrl.contains("pbs.twimg.com/media/", true)) {
                                                XMediaExtractor.upgradeTwitterImageToOrig(reqUrl)
                                            } else reqUrl
                                            val ref = request?.requestHeaders?.get("Referer").orEmpty()
                                                .ifBlank { addressText }
                                            val origin = request?.requestHeaders?.get("Origin").orEmpty()
                                            val agent = request?.requestHeaders?.get("User-Agent").orEmpty()
                                            val streamType = VideoExtractor.detectStreamType(upgradedUrl)
                                            val title = pageTitle.ifBlank { VideoExtractor.guessNameFromUrl(upgradedUrl) }
                                            val quality = when (streamType) {
                                                VideoStreamType.GIF_MP4 -> "嗅探动图 MP4"
                                                VideoStreamType.GIF_IMAGE -> "嗅探 GIF 动图"
                                                VideoStreamType.IMAGE_JPG, VideoStreamType.IMAGE_PNG, VideoStreamType.IMAGE_WEBP -> "X 高清原图 (orig)"
                                                else -> "嗅探原流"
                                            }
                                            view?.post {
                                                if (webViewActive.get()) {
                                                    onVideoDetected(
                                                        VideoCandidate(
                                                            url = upgradedUrl,
                                                            title = title,
                                                            qualityLabel = quality,
                                                            streamType = streamType,
                                                            referer = ref,
                                                            origin = origin,
                                                            userAgent = agent,
                                                            useWebCookies = true,
                                                            coverUrl = if (isImgOrGif) upgradedUrl else "",
                                                            sourceTag = "网页嗅探",
                                                            platformName = VideoExtractor.detectPlatform(addressText)
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }
                            }
                            if (pageUrl.isNotBlank()) {
                                loadUrl(pageUrl)
                            }
                            webViewRef = this
                        }
                    },
                    onRelease = { webView ->
                        webViewActive.set(false)
                        if (webViewRef === webView) {
                            webViewRef = null
                        }
                        webView.stopLoading()
                        // No addJavascriptInterface bridges are registered. Disabling JS
                        // neutralizes page scripts until destroy() tears the engine down.
                        webView.settings.javaScriptEnabled = false
                        webView.webChromeClient = null
                        webView.webViewClient = WebViewClient()
                        (webView.parent as? ViewGroup)?.removeView(webView)
                        webView.removeAllViews()
                        webView.destroy()
                    }
                )
            }
        }

        // 悬浮捕捉按钮
        if (state.sniffedVideos.isNotEmpty()) {
            ExtendedFloatingActionButton(
                onClick = { showSheet = true },
                icon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                text = {
                    Text(
                        pluralStringResource(
                            R.plurals.sniffer_fab_count,
                            state.sniffedVideos.size,
                            state.sniffedVideos.size
                        )
                    )
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            )
        }
    }

    if (showSheet) {
        val filteredList = when (filterTab) {
            1 -> state.sniffedVideos.filter { it.streamType.kind == MediaKind.VIDEO }
            2 -> state.sniffedVideos.filter { it.streamType.kind == MediaKind.GIF || it.streamType.kind == MediaKind.IMAGE }
            else -> state.sniffedVideos
        }
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(
                            R.string.sniffer_sheet_title,
                            state.sniffedVideos.size
                        ),
                        style = AuroraTypography.titleMedium,
                    )
                    AuroraPillButton(
                        text = stringResource(R.string.action_clear),
                        onClick = {
                            onClearDetected()
                            showSheet = false
                        },
                        style = AuroraButtonStyle.Secondary,
                        icon = Icons.Rounded.DeleteSweep,
                        minHeight = 36.dp,
                    )
                }
                AuroraFilterRow {
                    listOf(
                        stringResource(R.string.download_filter_all),
                        stringResource(R.string.media_kind_video),
                        stringResource(R.string.sniffer_filter_gif_image)
                    ).forEachIndexed { idx, label ->
                        AuroraFilterPill(
                            text = label,
                            selected = filterTab == idx,
                            onClick = { filterTab = idx },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filteredList, key = { it.id }) { candidate ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            CandidateRowCard(
                                candidate = candidate,
                                showThumb = candidate.streamType.kind == MediaKind.IMAGE || candidate.streamType.kind == MediaKind.GIF,
                                onDownload = {
                                    onDownload(candidate)
                                    showSheet = false
                                }
                            )
                            Text(
                                text = candidate.url,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
