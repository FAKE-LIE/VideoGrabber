package com.videograbber.app.ui.screens

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.videograbber.app.R
import com.videograbber.app.domain.model.DownloadStatus
import com.videograbber.app.domain.model.DownloadTask
import com.videograbber.app.domain.model.MediaKind
import com.videograbber.app.download.DownloadEngine
import com.videograbber.app.i18n.UiText
import com.videograbber.app.i18n.asString
import com.videograbber.app.i18n.text
import com.videograbber.app.ui.MainUiState
import com.videograbber.app.ui.components.AuroraButtonStyle
import com.videograbber.app.ui.components.AuroraCard
import com.videograbber.app.ui.components.AuroraConfirmDialog
import com.videograbber.app.ui.components.AuroraEqualFilterRow
import com.videograbber.app.ui.components.AuroraPageEmptyState
import com.videograbber.app.ui.components.AuroraPillButton
import com.videograbber.app.ui.components.AuroraSegmentedControl
import com.videograbber.app.ui.designsystem.AuroraIconContainerShape
import com.videograbber.app.ui.designsystem.AuroraRadii
import com.videograbber.app.ui.designsystem.AuroraSpacing
import com.videograbber.app.ui.designsystem.AuroraTypography
import com.videograbber.app.ui.localizedPlatformName
import com.videograbber.app.ui.localizedQualityLabel
import java.io.File

@Composable
fun DownloadsScreen(
    state: MainUiState,
    onCancel: (String) -> Unit,
    onRetry: (DownloadTask) -> Unit,
    onDeleteCompleted: (DownloadTask, Boolean) -> Unit,
    onShowToast: (UiText) -> Unit,
    onGoHome: () -> Unit,
    bottomContentPadding: Dp,
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(if (state.activeTasks.isNotEmpty()) 0 else 1) }
    var completedFilter by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        StoragePathCard()
        AuroraSegmentedControl(
            labels = listOf(
                stringResource(
                    R.string.download_tab_active,
                    state.activeTasks.size,
                ),
                stringResource(
                    R.string.download_tab_completed,
                    state.completedTasks.size,
                ),
            ),
            selectedIndex = subTab,
            onSelect = { subTab = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AuroraSpacing.Large, vertical = AuroraSpacing.Small),
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (subTab == 0) {
                ActiveDownloads(
                    state = state,
                    onRetry = onRetry,
                    onCancel = onCancel,
                    onGoHome = onGoHome,
                    bottomContentPadding = bottomContentPadding,
                )
            } else {
                CompletedDownloads(
                    state = state,
                    completedFilter = completedFilter,
                    onFilterChange = { completedFilter = it },
                    onDeleteCompleted = onDeleteCompleted,
                    onShowToast = onShowToast,
                    context = context,
                    onGoHome = onGoHome,
                    bottomContentPadding = bottomContentPadding,
                )
            }
        }
    }
}

@Composable
private fun StoragePathCard() {
    AuroraCard(
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AuroraSpacing.Large)
            .padding(top = AuroraSpacing.Small),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(AuroraIconContainerShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(AuroraSpacing.Medium))
            Column {
                Text(
                    text = stringResource(
                        R.string.download_storage_location,
                        stringResource(R.string.app_name),
                    ),
                    style = AuroraTypography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.download_storage_types),
                    style = AuroraTypography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ActiveDownloads(
    state: MainUiState,
    onRetry: (DownloadTask) -> Unit,
    onCancel: (String) -> Unit,
    onGoHome: () -> Unit,
    bottomContentPadding: Dp,
) {
    if (state.activeTasks.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = AuroraSpacing.Large,
                    top = AuroraSpacing.Small,
                    end = AuroraSpacing.Large,
                    bottom = bottomContentPadding,
                )
        ) {
            AuroraPageEmptyState(
                title = stringResource(R.string.download_empty_active),
                description = stringResource(R.string.download_empty_active_desc),
                icon = Icons.Rounded.FolderOpen,
                actionLabel = stringResource(R.string.empty_go_home_parse),
                onAction = onGoHome,
                modifier = Modifier.fillMaxSize(),
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = AuroraSpacing.Large,
                top = AuroraSpacing.Small,
                end = AuroraSpacing.Large,
                bottom = bottomContentPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(state.activeTasks, key = { it.id }) { task ->
                ActiveDownloadCard(
                    task = task,
                    onRetry = { onRetry(task) },
                    onCancel = { onCancel(task.id) },
                )
            }
        }
    }
}

@Composable
private fun ActiveDownloadCard(
    task: DownloadTask,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
) {
    val mergingDefault = stringResource(R.string.download_status_merging_default)
    val convertingDefault = stringResource(R.string.download_status_converting_default)

    AuroraCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(task.candidate.streamType.labelRes),
                style = AuroraTypography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(AuroraRadii.ExtraSmall))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
            Text(
                text = task.fileName,
                style = AuroraTypography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(AuroraSpacing.Small))
        val pct = (task.progress * 100).toInt()
        val determinate =
            task.totalBytes > 0 || task.segmentTotal > 0 || task.progressPercent >= 0f
        if (determinate && task.status != DownloadStatus.CONVERTING &&
            task.status != DownloadStatus.MERGING
        ) {
            LinearProgressIndicator(
                progress = { task.progress },
                modifier = Modifier.fillMaxWidth(),
            )
        } else if (task.status == DownloadStatus.DOWNLOADING ||
            task.status == DownloadStatus.MERGING ||
            task.status == DownloadStatus.CONVERTING
        ) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(6.dp))
        val statusLabel = stringResource(task.status.labelRes)
        val statusDetailText = task.statusDetail.asString()
        val segmentLabel = if (task.segmentTotal > 0) {
            stringResource(
                R.string.download_segment_progress,
                task.segmentDone,
                task.segmentTotal,
            )
        } else {
            null
        }
        val detail = when (task.status) {
            DownloadStatus.FAILED -> stringResource(
                R.string.download_failed_detail,
                task.errorMessage.asString(),
            )

            DownloadStatus.MERGING -> statusDetailText.ifBlank { mergingDefault }
            DownloadStatus.CONVERTING -> statusDetailText.ifBlank { convertingDefault }
            else -> buildList {
                add(statusLabel)
                if (statusDetailText.isNotBlank()) {
                    add(statusDetailText)
                } else {
                    if (segmentLabel != null) add(segmentLabel)
                    else if (task.totalBytes > 0) add("$pct%")
                    if (task.downloadedBytes > 0) add(DownloadEngine.formatSize(task.downloadedBytes))
                    if (task.speedBytesPerSec > 0) {
                        add("${DownloadEngine.formatSize(task.speedBytesPerSec)}/s")
                    }
                }
            }.joinToString(" · ")
        }
        Text(
            text = detail,
            style = AuroraTypography.labelSmall,
            color = if (task.status == DownloadStatus.FAILED) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 2,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (task.status == DownloadStatus.FAILED) {
                AuroraPillButton(
                    text = stringResource(R.string.action_retry),
                    onClick = onRetry,
                    style = AuroraButtonStyle.Secondary,
                    icon = Icons.Rounded.Refresh,
                    minHeight = 38.dp,
                )
                Spacer(Modifier.width(AuroraSpacing.Small))
            }
            AuroraPillButton(
                text = stringResource(R.string.action_cancel),
                onClick = onCancel,
                style = AuroraButtonStyle.Destructive,
                icon = Icons.Rounded.Close,
                minHeight = 38.dp,
            )
        }
    }
}

@Composable
private fun CompletedDownloads(
    state: MainUiState,
    completedFilter: Int,
    onFilterChange: (Int) -> Unit,
    onDeleteCompleted: (DownloadTask, Boolean) -> Unit,
    onShowToast: (UiText) -> Unit,
    context: Context,
    onGoHome: () -> Unit,
    bottomContentPadding: Dp,
) {
    val filteredCompleted = when (completedFilter) {
        1 -> state.completedTasks.filter {
            it.candidate.streamType.kind == MediaKind.VIDEO
        }

        2 -> state.completedTasks.filter {
            it.candidate.streamType.kind == MediaKind.GIF ||
                it.candidate.streamType.kind == MediaKind.IMAGE
        }

        3 -> state.completedTasks.filter {
            it.candidate.streamType.kind == MediaKind.AUDIO
        }

        else -> state.completedTasks
    }
    val filterLabels = listOf(
        stringResource(R.string.download_filter_all),
        stringResource(R.string.media_kind_video),
        stringResource(R.string.download_filter_images_gif),
        stringResource(R.string.media_kind_audio),
    )
    var pendingDelete by remember { mutableStateOf<DownloadTask?>(null) }

    if (filteredCompleted.isEmpty()) {
        Column(modifier = Modifier.fillMaxSize()) {
            AuroraEqualFilterRow(
                labels = filterLabels,
                selectedIndex = completedFilter,
                onSelect = onFilterChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = AuroraSpacing.Large,
                        top = AuroraSpacing.XSmall,
                        end = AuroraSpacing.Large,
                        bottom = AuroraSpacing.Small,
                    ),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(
                        start = AuroraSpacing.Large,
                        top = AuroraSpacing.XSmall,
                        end = AuroraSpacing.Large,
                        bottom = bottomContentPadding,
                    )
            ) {
                AuroraPageEmptyState(
                    title = stringResource(R.string.download_empty_completed),
                    description = stringResource(R.string.download_empty_completed_desc),
                    icon = Icons.Rounded.FolderOpen,
                    actionLabel = stringResource(R.string.empty_go_home_parse),
                    onAction = onGoHome,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = AuroraSpacing.Large,
                top = AuroraSpacing.XSmall,
                end = AuroraSpacing.Large,
                bottom = bottomContentPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                AuroraEqualFilterRow(
                    labels = filterLabels,
                    selectedIndex = completedFilter,
                    onSelect = onFilterChange,
                )
            }

            items(filteredCompleted, key = { it.id }) { task ->
                CompletedDownloadCard(
                    task = task,
                    onDelete = { pendingDelete = it },
                    onShowToast = onShowToast,
                    context = context,
                )
            }
        }
    }

    val pending = pendingDelete
    if (pending != null) {
        AuroraConfirmDialog(
            title = stringResource(R.string.confirm_delete_download_title),
            message = stringResource(R.string.confirm_delete_download_message),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                pendingDelete = null
                onDeleteCompleted(pending, true)
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun CompletedDownloadCard(
    task: DownloadTask,
    onDelete: (DownloadTask) -> Unit,
    onShowToast: (UiText) -> Unit,
    context: Context,
) {
    val kind = task.candidate.streamType.kind
    val openMime = when (kind) {
        MediaKind.IMAGE, MediaKind.GIF -> task.candidate.streamType.mimeType
        MediaKind.AUDIO -> "audio/*"
        MediaKind.VIDEO -> "video/*"
    }
    val chooseAppTitle = stringResource(R.string.action_choose_app)
    val shareFileTitle = stringResource(R.string.download_share_file)

    AuroraCard(contentPadding = PaddingValues(14.dp)) {
        Text(
            text = task.fileName,
            style = AuroraTypography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(AuroraSpacing.XSmall))
        val candidatePlatform = localizedPlatformName(task.candidate.platformName)
        val candidateType = stringResource(task.candidate.streamType.labelRes)
        val candidateQuality = localizedQualityLabel(task.candidate.qualityLabel)
        Text(
            text = buildList {
                if (task.candidate.platformName.isNotBlank()) add(candidatePlatform)
                add(candidateType)
                add(DownloadEngine.formatSize(task.downloadedBytes))
                add(candidateQuality)
            }.joinToString(" · "),
            style = AuroraTypography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AuroraPillButton(
                text = if (kind == MediaKind.IMAGE || kind == MediaKind.GIF) {
                    stringResource(R.string.action_view)
                } else {
                    stringResource(R.string.action_play)
                },
                onClick = {
                    runCatching {
                        val uri = mediaContentUri(context, task)
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, openMime)
                            clipData = ClipData.newUri(
                                context.contentResolver,
                                task.fileName,
                                uri,
                            )
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, chooseAppTitle))
                    }.onFailure {
                        onShowToast(text(R.string.download_open_failed))
                    }
                },
                style = AuroraButtonStyle.Secondary,
                icon = if (kind == MediaKind.IMAGE || kind == MediaKind.GIF) {
                    Icons.Rounded.Image
                } else {
                    Icons.Rounded.PlayArrow
                },
                minHeight = 38.dp,
                modifier = Modifier.weight(1f),
            )
            AuroraPillButton(
                text = stringResource(R.string.action_share),
                onClick = {
                    runCatching {
                        val uri = mediaContentUri(context, task)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = openMime
                            putExtra(Intent.EXTRA_STREAM, uri)
                            clipData = ClipData.newUri(
                                context.contentResolver,
                                task.fileName,
                                uri,
                            )
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, shareFileTitle))
                    }.onFailure {
                        onShowToast(text(R.string.download_share_failed))
                    }
                },
                style = AuroraButtonStyle.Secondary,
                icon = Icons.Rounded.Share,
                minHeight = 38.dp,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = { onDelete(task) },
            ) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private fun mediaContentUri(context: Context, task: DownloadTask): Uri {
    if (!task.savedUri.startsWith("file://")) {
        return Uri.parse(task.savedUri)
    }
    require(task.savedPath.isNotBlank()) {
        "Missing local media path for a file URI"
    }
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        File(task.savedPath)
    )
}
