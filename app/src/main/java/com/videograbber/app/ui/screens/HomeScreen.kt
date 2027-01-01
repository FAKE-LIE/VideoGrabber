package com.videograbber.app.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videograbber.app.R
import com.videograbber.app.domain.model.MediaKind
import com.videograbber.app.domain.model.VideoCandidate
import com.videograbber.app.download.DownloadEngine
import com.videograbber.app.extract.VideoExtractor
import com.videograbber.app.i18n.asString
import com.videograbber.app.ui.MainUiState
import com.videograbber.app.ui.localizedQualityLabel
import com.videograbber.app.ui.localizedSourceTag
import com.videograbber.app.ui.localizedMediaTitle
import com.videograbber.app.ui.localizedPlatformName
import com.videograbber.app.ui.designsystem.AuroraCyan
import com.videograbber.app.ui.designsystem.AuroraPink
import com.videograbber.app.ui.designsystem.AuroraViolet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

@Composable
fun HomeScreen(
    state: MainUiState,
    onInputChange: (String) -> Unit,
    onClear: () -> Unit,
    onParse: () -> Unit,
    onDownload: (VideoCandidate) -> Unit,
    onDownloadAll: (List<VideoCandidate>) -> Unit,
    onOpenSniffer: (String) -> Unit,
    onClearHistory: () -> Unit,
    bottomContentPadding: Dp,
) {
    val clipboard = LocalClipboardManager.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = 16.dp,
            end = 16.dp,
            bottom = bottomContentPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 顶部引导与输入卡片
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.home_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (state.detectedPlatform.isNotBlank()) {
                            Text(
                                text = localizedPlatformName(state.detectedPlatform),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (state.detectedPlatform.contains("不支持")) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        (if (state.detectedPlatform.contains("不支持")) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }).copy(alpha = 0.14f)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    // 支持平台徽章栏
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            stringResource(R.string.home_platform_x),
                            stringResource(R.string.home_platform_youtube),
                            stringResource(R.string.home_platform_tiktok),
                            stringResource(R.string.home_platform_douyin),
                            stringResource(R.string.home_platform_bilibili),
                            stringResource(R.string.home_platform_instagram),
                            stringResource(R.string.home_platform_m3u8)
                        ).forEach { tag ->
                            Text(
                                text = tag,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = state.inputUrl,
                        onValueChange = onInputChange,
                        placeholder = { Text(stringResource(R.string.home_input_hint)) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val text = clipboard.getText()?.text.orEmpty()
                                if (text.isNotBlank()) onInputChange(text)
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(stringResource(R.string.home_paste_clipboard), fontSize = 13.sp)
                        }
                        OutlinedButton(
                            onClick = onClear,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(stringResource(R.string.action_clear), fontSize = 13.sp)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onParse,
                        enabled = !state.isExtracting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (state.isExtracting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.home_parse_loading))
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.home_parse_button),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }

        // 解析结果区域
        val result = state.extractResult
        if (result != null) {
            if (result.errorMessage != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = stringResource(R.string.home_parse_failed),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = result.errorMessage.asString(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            if (!result.sourceUrl.contains("channels.weixin.qq.com", true) &&
                                !result.sourceUrl.contains("weixin.qq.com/sph/", true)
                            ) {
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(onClick = { onOpenSniffer(result.sourceUrl) }) {
                                    Icon(Icons.Rounded.TravelExplore, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.home_open_in_sniffer))
                                }
                            }
                        }
                    }
                }
            } else {
                // 媒体信息头卡片
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NetworkThumbnail(
                                    url = result.coverUrl,
                                    kind = result.candidates.firstOrNull()?.streamType?.kind ?: MediaKind.VIDEO,
                                    modifier = Modifier
                                        .size(width = 96.dp, height = 68.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    val fallbackTitle = stringResource(R.string.home_recognized_media)
                                    val displayPageTitle = localizedMediaTitle(
                                        result.pageTitle.ifBlank { fallbackTitle }
                                    )
                                    Text(
                                        text = displayPageTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (result.authorName.isNotBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = result.authorName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    val platformName = localizedPlatformName(result.platformName)
                                    val resourceCountLabel = pluralStringResource(
                                        R.plurals.home_resource_count,
                                        result.candidates.size,
                                        result.candidates.size
                                    )
                                    val infoParts = buildList {
                                        if (result.platformName.isNotBlank()) add(platformName)
                                        add(resourceCountLabel)
                                        if (result.durationSec > 0) add(DownloadEngine.formatDuration(result.durationSec))
                                    }
                                    Text(
                                        text = infoParts.joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            // 如果存在多个图片/GIF（例如 X 多图推文），提供一键批量保存按钮
                            val imageOrGifList = result.candidates.filter {
                                it.streamType.kind == MediaKind.IMAGE || it.streamType.kind == MediaKind.GIF
                            }
                            if (imageOrGifList.size > 1) {
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { onDownloadAll(imageOrGifList) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    Icon(Icons.Rounded.DownloadForOffline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        stringResource(
                                            R.string.home_download_all_images_gif,
                                            imageOrGifList.size
                                        ),
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // 提示信息
                if (result.tipMessage != null) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = result.tipMessage.asString(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (result.candidates.isEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    Button(onClick = { onOpenSniffer(result.sourceUrl) }) {
                                        Icon(Icons.Rounded.TravelExplore, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.home_open_sniffer_capture))
                                    }
                                }
                            }
                        }
                    }
                }

                // 资源候选列表
                items(result.candidates, key = { it.id }) { candidate ->
                    CandidateRowCard(
                        candidate = candidate,
                        showThumb = candidate.streamType.kind == MediaKind.IMAGE || candidate.streamType.kind == MediaKind.GIF,
                        onDownload = { onDownload(candidate) }
                    )
                }

                if (result.candidates.isNotEmpty()) {
                    item {
                        TextButton(
                            onClick = { onOpenSniffer(result.sourceUrl) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.TravelExplore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.home_try_sniffer_more),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // 解析历史
        if (state.history.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            stringResource(R.string.home_recent_parses),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onClearHistory) {
                        Text(
                            stringResource(R.string.action_clear),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            items(state.history.take(8), key = { it.url }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.clickable {
                        onInputChange(item.url)
                        onParse()
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (item.platformName.isNotBlank()) {
                                Text(
                                    text = localizedPlatformName(item.platformName),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = pluralStringResource(
                                R.plurals.home_recent_url_line,
                                item.count,
                                item.url,
                                item.count
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 小贴士
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(R.string.home_usage_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        stringResource(R.string.home_usage_1),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        stringResource(R.string.home_usage_2),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        stringResource(R.string.home_usage_3),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun CandidateRowCard(
    candidate: VideoCandidate,
    showThumb: Boolean = false,
    onDownload: () -> Unit
) {
    val badgeColor = when (candidate.streamType.kind) {
        MediaKind.GIF -> AuroraPink
        MediaKind.IMAGE -> AuroraViolet
        MediaKind.AUDIO -> AuroraCyan
        MediaKind.VIDEO -> MaterialTheme.colorScheme.primary
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (showThumb && candidate.coverUrl.startsWith("http")) {
                NetworkThumbnail(
                    url = candidate.coverUrl,
                    kind = candidate.streamType.kind,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = localizedQualityLabel(candidate.qualityLabel),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = stringResource(candidate.streamType.labelRes),
                        fontSize = 10.sp,
                        color = badgeColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeColor.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(3.dp))
                val sourceTagLabel = localizedSourceTag(candidate.sourceTag)
                val meta = buildList {
                    add(sourceTagLabel)
                    if (candidate.contentLength > 0) add(DownloadEngine.formatSize(candidate.contentLength))
                    if (candidate.durationSec > 0) add(DownloadEngine.formatDuration(candidate.durationSec))
                }.joinToString(" · ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            if (candidate.isEncrypted) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.home_encrypted_stream),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            } else {
                Button(
                    onClick = onDownload,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (candidate.convertToGif) {
                            stringResource(R.string.home_convert)
                        } else {
                            stringResource(R.string.home_download)
                        },
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun NetworkThumbnail(
    url: String,
    modifier: Modifier = Modifier,
    kind: MediaKind = MediaKind.VIDEO
) {
    var bitmap by remember(url) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(url) {
        if (url.startsWith("http")) {
            bitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val req = Request.Builder()
                        .url(url)
                        .header("User-Agent", VideoExtractor.DESKTOP_UA)
                        .build()
                    VideoExtractor.httpClient.newCall(req).execute().use { resp ->
                        val bytes = resp.body?.bytes() ?: return@use null
                        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    }
                }.getOrNull()
            }
        }
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = stringResource(R.string.home_media_preview),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val icon = when (kind) {
                MediaKind.IMAGE -> Icons.Rounded.Image
                MediaKind.GIF -> Icons.Rounded.GifBox
                MediaKind.AUDIO -> Icons.Rounded.AudioFile
                MediaKind.VIDEO -> Icons.Rounded.PlayCircleOutline
            }
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
