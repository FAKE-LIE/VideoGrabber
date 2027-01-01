package com.videograbber.app.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.videograbber.app.R
import com.videograbber.app.domain.model.MediaKind
import com.videograbber.app.domain.model.VideoCandidate
import com.videograbber.app.download.DownloadEngine
import com.videograbber.app.extract.VideoExtractor
import com.videograbber.app.i18n.asString
import com.videograbber.app.ui.MainUiState
import com.videograbber.app.ui.components.AuroraButtonStyle
import com.videograbber.app.ui.components.AuroraCard
import com.videograbber.app.ui.components.AuroraConfirmDialog
import com.videograbber.app.ui.components.AuroraListGroup
import com.videograbber.app.ui.components.AuroraListRow
import com.videograbber.app.ui.components.AuroraPillButton
import com.videograbber.app.ui.components.AuroraSectionLabel
import com.videograbber.app.ui.components.LocalPagePreviewMode
import com.videograbber.app.ui.designsystem.AuroraInnerShape
import com.videograbber.app.ui.designsystem.AuroraRadii
import com.videograbber.app.ui.designsystem.AuroraSpacing
import com.videograbber.app.ui.designsystem.AuroraTypography
import com.videograbber.app.ui.localizedMediaTitle
import com.videograbber.app.ui.localizedPlatformName
import com.videograbber.app.ui.localizedQualityLabel
import com.videograbber.app.ui.localizedSourceTag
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
    var confirmClearHistory by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = AuroraSpacing.Large,
            top = AuroraSpacing.Small,
            end = AuroraSpacing.Large,
            bottom = bottomContentPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            AuroraSectionLabel(stringResource(R.string.home_section_link))
        }

        item {
            AuroraCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(AuroraSpacing.Medium),
                ) {
                    if (state.detectedPlatform.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            val unsupported = state.detectedPlatform.contains("不支持")
                            Text(
                                text = localizedPlatformName(state.detectedPlatform),
                                style = AuroraTypography.labelSmall,
                                color = if (unsupported) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(AuroraRadii.ExtraSmall))
                                    .background(
                                        (
                                            if (unsupported) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                            ).copy(alpha = 0.14f)
                                    )
                                    .padding(horizontal = AuroraSpacing.Small, vertical = 3.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                style = AuroraTypography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(AuroraRadii.ExtraSmall))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = state.inputUrl,
                        onValueChange = onInputChange,
                        placeholder = { Text(stringResource(R.string.home_input_hint)) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        shape = AuroraInnerShape,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AuroraSpacing.Small),
                    ) {
                        AuroraPillButton(
                            text = stringResource(R.string.home_paste_clipboard),
                            onClick = {
                                val text = clipboard.getText()?.text.orEmpty()
                                if (text.isNotBlank()) onInputChange(text)
                            },
                            style = AuroraButtonStyle.Secondary,
                            icon = Icons.Rounded.ContentPaste,
                            minHeight = 44.dp,
                            modifier = Modifier.weight(1f),
                        )
                        AuroraPillButton(
                            text = stringResource(R.string.action_clear),
                            onClick = onClear,
                            style = AuroraButtonStyle.Secondary,
                            icon = Icons.Rounded.Clear,
                            minHeight = 44.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    AuroraPillButton(
                        text = if (state.isExtracting) {
                            stringResource(R.string.home_parse_loading)
                        } else {
                            stringResource(R.string.home_parse_button)
                        },
                        onClick = onParse,
                        enabled = !state.isExtracting,
                        loading = state.isExtracting,
                        style = AuroraButtonStyle.Primary,
                        icon = if (state.isExtracting) null else Icons.Rounded.Search,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        val result = state.extractResult
        if (result != null) {
            item {
                AuroraSectionLabel(stringResource(R.string.home_section_result))
            }

            if (result.errorMessage != null) {
                item {
                    AuroraCard(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.home_parse_failed),
                            style = AuroraTypography.titleSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Spacer(Modifier.height(AuroraSpacing.XSmall))
                        Text(
                            text = result.errorMessage.asString(),
                            style = AuroraTypography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        if (!result.sourceUrl.contains("channels.weixin.qq.com", true) &&
                            !result.sourceUrl.contains("weixin.qq.com/sph/", true)
                        ) {
                            Spacer(Modifier.height(AuroraSpacing.Small))
                            AuroraPillButton(
                                text = stringResource(R.string.home_open_in_sniffer),
                                onClick = { onOpenSniffer(result.sourceUrl) },
                                style = AuroraButtonStyle.Secondary,
                                icon = Icons.Rounded.TravelExplore,
                                minHeight = 40.dp,
                            )
                        }
                    }
                }
            } else {
                item {
                    AuroraCard(contentPadding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NetworkThumbnail(
                                url = result.coverUrl,
                                kind = result.candidates.firstOrNull()?.streamType?.kind
                                    ?: MediaKind.VIDEO,
                                modifier = Modifier
                                    .size(width = 104.dp, height = 72.dp)
                                    .clip(RoundedCornerShape(AuroraRadii.Medium))
                            )
                            Spacer(Modifier.width(AuroraSpacing.Medium))
                            Column(modifier = Modifier.weight(1f)) {
                                val fallbackTitle = stringResource(R.string.home_recognized_media)
                                val displayPageTitle = localizedMediaTitle(
                                    result.pageTitle.ifBlank { fallbackTitle }
                                )
                                Text(
                                    text = displayPageTitle,
                                    style = AuroraTypography.titleMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (result.authorName.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = result.authorName,
                                        style = AuroraTypography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.height(AuroraSpacing.XSmall))
                                val platformName = localizedPlatformName(result.platformName)
                                val resourceCountLabel = pluralStringResource(
                                    R.plurals.home_resource_count,
                                    result.candidates.size,
                                    result.candidates.size
                                )
                                val infoParts = buildList {
                                    if (result.platformName.isNotBlank()) add(platformName)
                                    add(resourceCountLabel)
                                    if (result.durationSec > 0) {
                                        add(DownloadEngine.formatDuration(result.durationSec))
                                    }
                                }
                                Text(
                                    text = infoParts.joinToString(" · "),
                                    style = AuroraTypography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        val imageOrGifList = result.candidates.filter {
                            it.streamType.kind == MediaKind.IMAGE ||
                                it.streamType.kind == MediaKind.GIF
                        }
                        if (imageOrGifList.size > 1) {
                            Spacer(Modifier.height(AuroraSpacing.Small))
                            AuroraPillButton(
                                text = stringResource(
                                    R.string.home_download_all_images_gif,
                                    imageOrGifList.size
                                ),
                                onClick = { onDownloadAll(imageOrGifList) },
                                style = AuroraButtonStyle.Secondary,
                                icon = Icons.Rounded.DownloadForOffline,
                                minHeight = 40.dp,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                if (result.tipMessage != null) {
                    item {
                        AuroraCard(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(AuroraSpacing.Small))
                                Text(
                                    text = result.tipMessage.asString(),
                                    style = AuroraTypography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            if (result.candidates.isEmpty()) {
                                Spacer(Modifier.height(AuroraSpacing.Small))
                                AuroraPillButton(
                                    text = stringResource(R.string.home_open_sniffer_capture),
                                    onClick = { onOpenSniffer(result.sourceUrl) },
                                    style = AuroraButtonStyle.Primary,
                                    icon = Icons.Rounded.TravelExplore,
                                    minHeight = 40.dp,
                                )
                            }
                        }
                    }
                }

                items(result.candidates, key = { it.id }) { candidate ->
                    CandidateRowCard(
                        candidate = candidate,
                        showThumb = candidate.streamType.kind == MediaKind.IMAGE ||
                            candidate.streamType.kind == MediaKind.GIF,
                        onDownload = { onDownload(candidate) },
                    )
                }

                if (result.candidates.isNotEmpty()) {
                    item {
                        AuroraPillButton(
                            text = stringResource(R.string.home_try_sniffer_more),
                            onClick = { onOpenSniffer(result.sourceUrl) },
                            style = AuroraButtonStyle.Secondary,
                            icon = Icons.Rounded.TravelExplore,
                            minHeight = 40.dp,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        if (state.history.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AuroraSectionLabel(
                        title = stringResource(R.string.home_recent_parses),
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { confirmClearHistory = true }) {
                        Text(
                            text = stringResource(R.string.action_clear),
                            style = AuroraTypography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item {
                AuroraListGroup {
                    val recent = state.history.take(8)
                    recent.forEachIndexed { index, item ->
                        val platform = localizedPlatformName(item.platformName)
                        val urlLine = pluralStringResource(
                            R.plurals.home_recent_url_line,
                            item.count,
                            item.url,
                            item.count
                        )
                        AuroraListRow(
                            title = item.title,
                            summary = if (platform.isNotBlank()) {
                                "$platform · $urlLine"
                            } else {
                                urlLine
                            },
                            icon = Icons.Rounded.History,
                            onClick = {
                                onInputChange(item.url)
                                onParse()
                            },
                            showDivider = index != recent.lastIndex,
                        )
                    }
                }
            }
        }

        item {
            AuroraSectionLabel(stringResource(R.string.home_usage_title))
        }
        item {
            AuroraCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(AuroraSpacing.XSmall)) {
                    Text(
                        text = stringResource(R.string.home_usage_1),
                        style = AuroraTypography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.home_usage_2),
                        style = AuroraTypography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.home_usage_3),
                        style = AuroraTypography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (confirmClearHistory) {
        AuroraConfirmDialog(
            title = stringResource(R.string.confirm_clear_history_title),
            message = stringResource(R.string.confirm_clear_history_message),
            confirmLabel = stringResource(R.string.action_clear),
            onConfirm = {
                confirmClearHistory = false
                onClearHistory()
            },
            onDismiss = { confirmClearHistory = false },
        )
    }
}

@Composable
fun CandidateRowCard(
    candidate: VideoCandidate,
    showThumb: Boolean = false,
    onDownload: () -> Unit,
) {
    val badgeColor = MaterialTheme.colorScheme.onSurfaceVariant
    AuroraCard(contentPadding = PaddingValues(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (showThumb && candidate.coverUrl.startsWith("http")) {
                NetworkThumbnail(
                    url = candidate.coverUrl,
                    kind = candidate.streamType.kind,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(AuroraRadii.Medium)),
                )
                Spacer(Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = localizedQualityLabel(candidate.qualityLabel),
                        style = AuroraTypography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(
                        text = stringResource(candidate.streamType.labelRes),
                        style = AuroraTypography.labelSmall,
                        color = badgeColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(AuroraRadii.ExtraSmall))
                            .background(badgeColor.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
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
                    style = AuroraTypography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            if (candidate.isEncrypted) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.home_encrypted_stream),
                        style = AuroraTypography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            } else {
                AuroraPillButton(
                    text = if (candidate.convertToGif) {
                        stringResource(R.string.home_convert)
                    } else {
                        stringResource(R.string.home_download)
                    },
                    onClick = onDownload,
                    style = AuroraButtonStyle.Primary,
                    icon = Icons.Rounded.Download,
                    minHeight = 40.dp,
                )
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
    val previewMode = LocalPagePreviewMode.current

    LaunchedEffect(url, previewMode) {
        if (!previewMode && url.startsWith("http")) {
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
        contentAlignment = Alignment.Center,
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = stringResource(R.string.home_media_preview),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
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
                modifier = Modifier.size(28.dp),
            )
        }
    }
}
