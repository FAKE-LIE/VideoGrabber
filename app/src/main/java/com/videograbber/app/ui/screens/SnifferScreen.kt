package com.videograbber.app.ui.screens

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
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
import androidx.compose.ui.platform.LocalContext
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
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import org.json.JSONTokener
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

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

private const val TARGET_DIAG_SCRIPT = """(function () {
  var targetId = '7613485123573071546';
  var viewportWidth = Math.max(0, document.documentElement ? document.documentElement.clientWidth : window.innerWidth);
  var viewportHeight = Math.max(0, document.documentElement ? document.documentElement.clientHeight : window.innerHeight);
  var candidates = [];
  var imageCache = window.__dshTargetImageCache || {};
  window.__dshTargetImageCache = imageCache;

  function tagName(el) {
    return el && el.tagName ? el.tagName.toLowerCase() : 'unknown';
  }

  function pathFor(el, prefix) {
    var parts = [];
    var node = el;
    while (node && node.nodeType === 1) {
      var part = tagName(node);
      try {
        var e2e = node.getAttribute('data-e2e');
        if (e2e) part += '[' + e2e + ']';
      } catch (e) {}
      parts.unshift(part);
      node = node.parentElement;
    }
    return (prefix ? prefix + ' > ' : '') + parts.join(' > ');
  }

  function visibleArea(el) {
    try {
      var view = el.ownerDocument && el.ownerDocument.defaultView;
      var style = (view || window).getComputedStyle(el);
      if (!style || style.display === 'none' || style.visibility === 'hidden') return 0;
      if (Number(style.opacity || '1') < 0.05) return 0;
      var r = el.getBoundingClientRect();
      var left = Math.max(0, r.left);
      var top = Math.max(0, r.top);
      var right = Math.min(viewportWidth, r.right);
      var bottom = Math.min(viewportHeight, r.bottom);
      if (right <= left || bottom <= top) return 0;
      return (right - left) * (bottom - top);
    } catch (e) {
      return 0;
    }
  }

  function addCandidate(el, prefix, kind, priority, frameNote, limit) {
    var area = visibleArea(el);
    if (limit !== null && limit !== undefined) area = Math.min(area, limit);
    if (area <= 0) return;
    var rect = el.getBoundingClientRect();
    candidates.push({
      el: el,
      area: area,
      kind: kind,
      priority: priority,
      prefix: prefix,
      frameNote: frameNote,
      width: Math.round(rect.width),
      height: Math.round(rect.height)
    });
  }

  function backgroundUrl(el) {
    try {
      var view = el.ownerDocument && el.ownerDocument.defaultView;
      var bg = (view || window).getComputedStyle(el).backgroundImage || '';
      var start = bg.indexOf('url(');
      if (start < 0) return '';
      var value = bg.substring(start + 4);
      var end = value.indexOf(')');
      if (end >= 0) value = value.substring(0, end);
      return value.split('"').join('').split("'").join('');
    } catch (e) {
      return '';
    }
  }

  function collect(root, prefix, depth, frameNote, limit) {
    if (!root || depth > 8) return;
    var all = root.querySelectorAll ? root.querySelectorAll('*') : [];
    for (var i = 0; i < all.length; i++) {
      var el = all[i];
      var tag = tagName(el);
      if (tag === 'video') addCandidate(el, prefix, 'video', 5, frameNote, limit);
      else if (tag === 'img') addCandidate(el, prefix, 'img', 4, frameNote, limit);
      else if (tag === 'canvas') addCandidate(el, prefix, 'canvas', 4, frameNote, limit);
      else if (tag === 'iframe') {
        var frameDoc = null;
        try {
          frameDoc = el.contentDocument;
        } catch (e) {
          frameDoc = null;
        }
        if (frameDoc) {
          var frameLimit = limit === null || limit === undefined ? visibleArea(el) : Math.min(limit, visibleArea(el));
          collect(frameDoc, prefix + ' > iframe', depth + 1, '同源 iframe（内部已读取）', frameLimit);
          addCandidate(el, prefix, 'iframe', 1, '同源 iframe（内部已读取）', limit);
        } else {
          addCandidate(el, prefix, 'iframe-cross-origin', 3, '跨域 iframe（内部不可读）', limit);
        }
      }
      try {
        var view = el.ownerDocument && el.ownerDocument.defaultView;
        var style = (view || window).getComputedStyle(el);
        if (style && style.backgroundImage && style.backgroundImage.indexOf('url(') >= 0) {
          addCandidate(el, prefix, 'background-image', 2, frameNote, limit);
        }
        if (style && style.animationName && style.animationName !== 'none') {
          addCandidate(el, prefix, 'css-animated-element', 2, frameNote, limit);
        }
      } catch (e) {}
      if (el.shadowRoot) {
        collect(el.shadowRoot, prefix + ' > #shadow-root', depth + 1, 'open shadow DOM', limit);
      }
    }
  }

  collect(document, '', 0, '主文档（含弹层）', null);

  var best = null;
  for (var c = 0; c < candidates.length; c++) {
    var current = candidates[c];
    if (!best || current.area > best.area ||
        (current.area === best.area && current.priority > best.priority)) {
      best = current;
    }
  }

  var currentPath = location.pathname || '';
  var pathMatches = currentPath.indexOf(targetId) >= 0;
  if (!best) {
    return {
      path: currentPath,
      pathMatches: pathMatches,
      kind: 'none',
      tag: '',
      hierarchy: '',
      width: 0,
      height: 0,
      area: 0,
      cssAnimated: false,
      cssAnimations: 0,
      imageAnimated: 'not-image',
      imageFormat: '',
      videoHost: '',
      videoType: 'none',
      videoDirect: false,
      videoUrl: '',
      frameNote: '',
      note: '未找到可识别的画面元素'
    };
  }

  var bestEl = best.el;
  var ownerDoc = bestEl.ownerDocument || document;
  var cssAnimations = 0;
  try {
    var animations = ownerDoc.getAnimations ? ownerDoc.getAnimations() : [];
    for (var a = 0; a < animations.length; a++) {
      var effect = animations[a].effect;
      var target = effect && effect.target;
      if (target && (target === bestEl || bestEl.contains(target) || target.contains(bestEl))) {
        cssAnimations++;
      }
    }
  } catch (e) {}
  var cssAnimated = cssAnimations > 0;
  try {
    var bestView = bestEl.ownerDocument && bestEl.ownerDocument.defaultView;
    var computedStyle = (bestView || window).getComputedStyle(bestEl);
    if (computedStyle && computedStyle.animationName && computedStyle.animationName !== 'none') {
      cssAnimated = true;
      if (cssAnimations === 0) cssAnimations = 1;
    }
  } catch (e) {}

  var imageUrl = '';
  if (best.kind === 'img') {
    imageUrl = bestEl.currentSrc || bestEl.src || '';
  } else if (best.kind === 'background-image') {
    imageUrl = backgroundUrl(bestEl);
  }

  var imageAnimated = 'not-image';
  var imageFormat = '';
  if (imageUrl) {
    var exists = Object.prototype.hasOwnProperty.call(imageCache, imageUrl);
    var info = exists ? imageCache[imageUrl] : undefined;
    if (info === undefined || info === null) {
      if (info === undefined) {
        imageCache[imageUrl] = null;
        fetch(imageUrl).then(function (response) {
          return response.arrayBuffer();
        }).then(function (buffer) {
          var bytes = new Uint8Array(buffer);
          var animated = 'unknown';
          var format = 'other';
          var isWebp = bytes.length >= 12 &&
            bytes[0] === 82 && bytes[1] === 73 && bytes[2] === 70 && bytes[3] === 70 &&
            bytes[8] === 87 && bytes[9] === 69 && bytes[10] === 66 && bytes[11] === 80;
          if (isWebp) {
            format = 'webp';
            var webpAnimated = bytes.length >= 21 && (bytes[20] & 0x02) !== 0;
            var limit = Math.min(bytes.length, 262144);
            var text = '';
            for (var n = 0; n < limit; n++) text += String.fromCharCode(bytes[n]);
            if (text.indexOf('ANIM') >= 0 || text.indexOf('ANMF') >= 0) webpAnimated = true;
            animated = webpAnimated;
          } else if (bytes.length >= 6 && bytes[0] === 71 && bytes[1] === 73 && bytes[2] === 70) {
            format = 'gif';
            var i = 13;
            var frames = 0;
            if (bytes[10] & 0x80) i += 3 * (1 << ((bytes[10] & 0x07) + 1));
            while (i < bytes.length) {
              var block = bytes[i++];
              if (block === 0x3B) break;
              if (block === 0x21) {
                while (i < bytes.length) {
                  var size = bytes[i++];
                  if (size === 0) break;
                  i += size;
                }
              } else if (block === 0x2C) {
                frames++;
                if (i + 8 >= bytes.length) break;
                var localFlags = bytes[i + 8];
                i += 9;
                if (localFlags & 0x80) i += 3 * (1 << ((localFlags & 0x07) + 1));
                if (i >= bytes.length) break;
                i++;
                while (i < bytes.length) {
                  var dataSize = bytes[i++];
                  if (dataSize === 0) break;
                  i += dataSize;
                }
              } else {
                break;
              }
            }
            animated = frames > 1;
          } else if (bytes.length >= 8 && bytes[0] === 137 && bytes[1] === 80 && bytes[2] === 78 && bytes[3] === 71) {
            format = 'png';
            animated = false;
          } else if (bytes.length >= 2 && bytes[0] === 255 && bytes[1] === 216) {
            format = 'jpeg';
            animated = false;
          }
          imageCache[imageUrl] = { format: format, animated: animated };
        }).catch(function () {
          imageCache[imageUrl] = { format: 'unknown', animated: 'unknown' };
        });
      }
      imageAnimated = 'checking';
    } else {
      imageAnimated = info.animated === true ? 'yes' : (info.animated === false ? 'no' : 'unknown');
      imageFormat = info.format || '';
    }
  }

  var videoUrl = '';
  var videoHost = '';
  var videoType = 'none';
  var videoDirect = false;
  if (best.kind === 'video') {
    videoUrl = bestEl.currentSrc || bestEl.src || '';
    if (!videoUrl) {
      var sourceEl = bestEl.querySelector('source');
      if (sourceEl) videoUrl = sourceEl.src || '';
    }
    if (videoUrl.indexOf('blob:') === 0) {
      videoType = 'blob';
    } else if (videoUrl) {
      try {
        var video = new URL(videoUrl);
        videoHost = video.host;
        var path = (video.pathname || '').toLowerCase();
        var search = (video.search || '').toLowerCase();
        if (path.indexOf('.m3u8') >= 0) videoType = 'm3u8';
        else if (path.indexOf('.mp4') >= 0 || search.indexOf('mime_type=video_mp4') >= 0) videoType = 'mp4';
        else videoType = 'other';
        videoDirect = video.protocol === 'https:' || video.protocol === 'http:';
      } catch (e) {
        videoType = 'invalid';
      }
    }
  }

  var note = '';
  if (best.kind === 'iframe-cross-origin') note = '跨域 iframe，内部元素不可读';
  else if (best.kind === 'iframe') note = 'iframe 内部可读取，但没有找到可识别的媒体元素';
  else if (best.kind === 'video' && videoType === 'blob') note = 'video 使用 blob 地址，无法直接下载';
  else if (imageAnimated === 'checking') note = '图片动画格式检测中';

  return {
    path: currentPath,
    pathMatches: pathMatches,
    kind: best.kind,
    tag: tagName(bestEl),
    hierarchy: pathFor(bestEl, best.prefix),
    width: best.width,
    height: best.height,
    area: Math.round(best.area),
    cssAnimated: cssAnimated,
    cssAnimations: cssAnimations,
    imageAnimated: imageAnimated,
    imageFormat: imageFormat,
    videoHost: videoHost,
    videoType: videoType,
    videoDirect: videoDirect,
    videoUrl: videoUrl,
    frameNote: best.frameNote || '',
    note: note
  };
})()"""

private suspend fun WebView.evaluateJavascriptSuspend(script: String): String? =
    suspendCancellableCoroutine { continuation ->
        evaluateJavascript(script) { value ->
            if (continuation.isActive) continuation.resume(value)
        }
    }

private fun renderDiagnostic(result: JSONObject): String {
    val path = result.optString("path")
    val pathMatches = result.optBoolean("pathMatches")
    val kind = result.optString("kind").ifBlank { "unknown" }
    val tag = result.optString("tag")
    val hierarchy = result.optString("hierarchy").ifBlank { "-" }
    val width = result.optInt("width")
    val height = result.optInt("height")
    val area = result.optLong("area")
    val cssAnimated = result.optBoolean("cssAnimated")
    val cssAnimations = result.optInt("cssAnimations")
    val imageAnimated = result.optString("imageAnimated")
    val imageFormat = result.optString("imageFormat").ifBlank { "unknown" }
    val image = when (imageAnimated) {
        "yes" -> "是（$imageFormat）"
        "no" -> "否（$imageFormat）"
        "checking" -> "检测中"
        "unknown" -> "无法判定（$imageFormat）"
        "not-image" -> "不适用"
        else -> "未知"
    }
    val videoType = result.optString("videoType").ifBlank { "none" }
    val videoHost = result.optString("videoHost")
    val videoDirect = result.optBoolean("videoDirect")
    val video = if (videoType == "none") {
        "无"
    } else {
        "${videoHost.ifBlank { "无域名" }} / $videoType / 可直接访问：${if (videoDirect) "是" else "否"}"
    }
    val frameNote = result.optString("frameNote").ifBlank { "-" }
    val note = result.optString("note")
    return buildString {
        appendLine("当前页面路径：$path（仍是该作品：${if (pathMatches) "是" else "否"}）")
        appendLine("最大可见画面元素：$kind（标签：${tag.ifBlank { "-" }}）")
        appendLine("元素层级：$hierarchy")
        appendLine("可见尺寸：${width} × ${height}，面积 ${area} px²")
        appendLine("CSS/页面动画：${if (cssAnimated) "有（$cssAnimations）" else "无"}")
        appendLine("图片动画格式：$image")
        appendLine("视频地址域名与类型：$video")
        appendLine("iframe/弹层：$frameNote")
        if (note.isNotBlank()) append("备注：$note")
    }.trim()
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
    val context = LocalContext.current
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
    var diagnosticText by remember { mutableStateOf("") }
    var diagnosisNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(state.snifferUrl) {
        if (state.snifferUrl.isNotBlank() && state.snifferUrl != addressText) {
            addressText = state.snifferUrl
            pageUrl = state.snifferUrl
            diagnosticText = ""
            webViewRef?.loadUrl(state.snifferUrl)
        }
    }

    LaunchedEffect(diagnosisNonce) {
        if (!BuildConfig.DEBUG || diagnosisNonce == 0) return@LaunchedEffect
        diagnosticText = "正在诊断当前页面…"
        repeat(6) { attempt ->
            val webView = webViewRef
            if (webView == null) {
                diagnosticText = "当前网页尚未准备好"
                return@LaunchedEffect
            }
            val raw = webView.evaluateJavascriptSuspend(TARGET_DIAG_SCRIPT)
            val result = parseProbeJson(raw) ?: run {
                diagnosticText = "诊断失败：未读取到结果"
                return@LaunchedEffect
            }
            val pathMatches = result.optBoolean("pathMatches")
            val kind = result.optString("kind")
            val videoUrl = result.optString("videoUrl")
            val videoDirect = result.optBoolean("videoDirect")
            if (kind == "video" && videoDirect && pathMatches && videoUrl.startsWith("http")) {
                onVideoDetected(
                    VideoCandidate(
                        url = videoUrl,
                        title = pageTitle.ifBlank { "抖音目标视频" },
                        qualityLabel = "目标视频（诊断，播放地址已隐藏）",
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
            }
            diagnosticText = renderDiagnostic(result)
            if (result.optString("imageAnimated") != "checking") return@LaunchedEffect
            if (attempt < 5) delay(700)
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
        diagnosticText = ""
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

            if (BuildConfig.DEBUG) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = AuroraSpacing.Large,
                            vertical = AuroraSpacing.Small,
                        ),
                    horizontalArrangement = Arrangement.spacedBy(AuroraSpacing.Small),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AuroraPillButton(
                        text = "诊断",
                        onClick = {
                            diagnosticText = "正在诊断当前页面…"
                            diagnosisNonce += 1
                        },
                        style = AuroraButtonStyle.Secondary,
                        minHeight = 36.dp,
                    )
                    if (diagnosticText.isNotBlank()) {
                        AuroraPillButton(
                            text = "复制诊断",
                            onClick = {
                                val clipboard =
                                    context.getSystemService(ClipboardManager::class.java)
                                if (clipboard != null) {
                                    clipboard.setPrimaryClip(
                                        ClipData.newPlainText(
                                            "VideoGrabber 诊断",
                                            diagnosticText,
                                        )
                                    )
                                    Toast.makeText(
                                        context,
                                        "诊断文字已复制",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                } else {
                                    Toast.makeText(
                                        context,
                                        "无法访问剪贴板",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                            style = AuroraButtonStyle.Secondary,
                            minHeight = 36.dp,
                        )
                    }
                }
                if (diagnosticText.isNotBlank()) {
                    Text(
                        text = diagnosticText,
                        style = AuroraTypography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 14,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = AuroraSpacing.Large),
                    )
                }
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
