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
import kotlinx.coroutines.delay
import org.json.JSONObject
import org.json.JSONTokener
import java.util.concurrent.atomic.AtomicBoolean

private const val TARGET_DOUYIN_ID = "7613485123573071546"
private const val TARGET_VIDEO_SOURCE_TAG = "抖音目标视频探针"

private fun parseProbeJson(raw: String?): JSONObject? {
    if (raw.isNullOrBlank() || raw == "null") return null
    return runCatching {
        when (val value = JSONTokener(raw).nextValue()) {
            is JSONObject -> value
            is String -> JSONObject(value)
            else -> null
        }
    }.getOrNull()
}

private const val TARGET_PROBE_SCRIPT = """(function () {
  var container = document.querySelector('[data-e2e="note-container"]');
  if (!container) return { kind: 'no-container' };

  var videos = container.querySelectorAll('video');
  var bestVideo = null;
  var bestVideoArea = -1;
  var videoCount = 0;
  for (var i = 0; i < videos.length; i++) {
    var video = videos[i];
    var source = video.currentSrc || video.src || '';
    if (!source) {
      var sourceEl = video.querySelector('source');
      if (sourceEl) source = sourceEl.src || '';
    }
    if (!source) continue;
    videoCount++;
    var vr = video.getBoundingClientRect();
    var va = Math.max(0, vr.width) * Math.max(0, vr.height);
    if (va > bestVideoArea) {
      bestVideoArea = va;
      bestVideo = { source: source, paused: video.paused };
    }
  }
  if (bestVideo) {
    var isBlob = bestVideo.source.indexOf('blob:') === 0;
    return {
      kind: isBlob ? 'video-blob' : 'video',
      videoUrl: isBlob ? '' : bestVideo.source,
      videoCount: videoCount,
      paused: bestVideo.paused
    };
  }

  var imageUrl = '';
  var bestImageArea = -1;
  var images = container.querySelectorAll('img');
  for (var j = 0; j < images.length; j++) {
    var image = images[j];
    var imageSource = image.currentSrc || image.src || '';
    if (!imageSource) continue;
    var ir = image.getBoundingClientRect();
    var ia = Math.max(0, ir.width) * Math.max(0, ir.height);
    if (ia > bestImageArea) {
      bestImageArea = ia;
      imageUrl = imageSource;
    }
  }
  if (!imageUrl) {
    var backgroundEl = container.querySelector('[style*="background-image"]');
    if (backgroundEl) {
      var bg = window.getComputedStyle(backgroundEl).backgroundImage || '';
      var start = bg.indexOf('url(');
      if (start >= 0) {
        var value = bg.substring(start + 4);
        var end = value.indexOf(')');
        if (end >= 0) value = value.substring(0, end);
        imageUrl = value.replaceAll('"', '').replaceAll("'", '');
      }
    }
  }

  var animations = 0;
  if (document.getAnimations) {
    var allAnimations = document.getAnimations();
    for (var k = 0; k < allAnimations.length; k++) {
      var effect = allAnimations[k].effect;
      var target = effect && effect.target;
      if (target && container.contains(target)) animations++;
    }
  }

  var canvasCount = container.querySelectorAll('canvas').length;
  if (!imageUrl) {
    if (canvasCount > 0) return { kind: 'canvas', cssAnimations: animations, canvasCount: canvasCount };
    if (animations > 0) return { kind: 'css-animation', cssAnimations: animations, canvasCount: 0 };
    return { kind: 'unknown', cssAnimations: animations, canvasCount: 0 };
  }

  var cache = window.__dshTargetImageCache;
  if (!cache) {
    cache = {};
    window.__dshTargetImageCache = cache;
  }
  var imageAnimated = null;
  if (Object.prototype.hasOwnProperty.call(cache, imageUrl)) {
    imageAnimated = cache[imageUrl];
  } else {
    cache[imageUrl] = null;
    fetch(imageUrl).then(function (response) {
      return response.arrayBuffer();
    }).then(function (buffer) {
      var bytes = new Uint8Array(buffer);
      var animated = false;
      var isWebp = bytes.length >= 12 &&
        bytes[0] === 82 && bytes[1] === 73 && bytes[2] === 70 && bytes[3] === 70 &&
        bytes[8] === 87 && bytes[9] === 69 && bytes[10] === 66 && bytes[11] === 80;
      if (isWebp) {
        if (bytes.length >= 21 && (bytes[20] & 0x02) !== 0) animated = true;
        var limit = Math.min(bytes.length, 262144);
        var text = '';
        for (var n = 0; n < limit; n++) text += String.fromCharCode(bytes[n]);
        if (text.indexOf('ANIM') >= 0 || text.indexOf('ANMF') >= 0) animated = true;
      }
      cache[imageUrl] = animated;
    }).catch(function () {
      cache[imageUrl] = 'unknown';
    });
  }

  var kind;
  if (imageAnimated === true) kind = 'animated-image';
  else if (imageAnimated === 'unknown') kind = 'image-unknown';
  else if (imageAnimated === null) kind = 'image-checking';
  else if (animations > 0) kind = 'css-animation';
  else kind = 'static-image';
  return {
    kind: kind,
    cssAnimations: animations,
    imageAnimated: imageAnimated,
    canvasCount: canvasCount
  };
})()"""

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
    var targetProbeText by remember { mutableStateOf("") }

    LaunchedEffect(state.snifferUrl) {
        if (state.snifferUrl.isNotBlank() && state.snifferUrl != addressText) {
            addressText = state.snifferUrl
            pageUrl = state.snifferUrl
            targetProbeText = ""
            webViewRef?.loadUrl(state.snifferUrl)
        }
    }

    LaunchedEffect(pageUrl) {
        if (!BuildConfig.DEBUG || pageUrl.isBlank() || !pageUrl.contains(TARGET_DOUYIN_ID)) {
            return@LaunchedEffect
        }
        while (true) {
            delay(1500)
            val webView = webViewRef ?: continue
            webView.evaluateJavascript(TARGET_PROBE_SCRIPT) { raw ->
                val result = parseProbeJson(raw) ?: return@evaluateJavascript
                val kind = result.optString("kind")
                val videoUrl = result.optString("videoUrl")
                targetProbeText = when (kind) {
                    "video" -> {
                        if (videoUrl.startsWith("http")) {
                            onVideoDetected(
                                VideoCandidate(
                                    url = videoUrl,
                                    title = pageTitle.ifBlank { "抖音目标视频" },
                                    qualityLabel = "目标视频（调试，播放地址已隐藏）",
                                    streamType = VideoExtractor.detectStreamType(videoUrl),
                                    referer = pageUrl,
                                    origin = "https://www.douyin.com",
                                    userAgent = if (state.settings.useDesktopUserAgent) {
                                        VideoExtractor.DESKTOP_UA
                                    } else {
                                        VideoExtractor.MOBILE_UA
                                    },
                                    useWebCookies = true,
                                    sourceTag = TARGET_VIDEO_SOURCE_TAG,
                                    platformName = "抖音"
                                )
                            )
                            "目标探针：video，已加入视频列表（地址已隐藏）"
                        } else {
                            "目标探针：video（无直链）"
                        }
                    }
                    "video-blob" -> "目标探针：video（blob，无直链）"
                    "animated-image" -> "目标探针：动画图片"
                    "css-animation" -> "目标探针：页面 CSS 动画"
                    "image-checking" -> "目标探针：图片动画检测中…"
                    "image-unknown" -> "目标探针：图片（无法判定动画）"
                    "static-image" -> "目标探针：静态图片"
                    "canvas" -> "目标探针：Canvas 动画"
                    "no-container" -> "目标探针：未找到目标作品容器"
                    else -> "目标探针：无法判定（$kind）"
                }
            }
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
        targetProbeText = ""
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

            if (BuildConfig.DEBUG && targetProbeText.isNotBlank()) {
                Text(
                    text = targetProbeText,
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
                                        val isVideo = VideoExtractor.isMediaUrl(reqUrl)
                                        val isImgOrGif = VideoExtractor.isSniffableImageOrGif(reqUrl)
                                        val suppressNormalVideo = BuildConfig.DEBUG &&
                                            addressText.contains(TARGET_DOUYIN_ID) &&
                                            isVideo
                                        if ((isVideo || isImgOrGif) && !suppressNormalVideo) {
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
                                text = if (
                                    BuildConfig.DEBUG &&
                                    candidate.sourceTag == TARGET_VIDEO_SOURCE_TAG
                                ) {
                                    "目标视频地址已隐藏（仅用于本次验证）"
                                } else {
                                    candidate.url
                                },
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
