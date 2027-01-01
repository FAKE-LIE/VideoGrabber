package com.videograbber.app.ui.screens

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videograbber.app.R
import com.videograbber.app.domain.model.DownloadStatus
import com.videograbber.app.domain.model.DownloadTask
import com.videograbber.app.domain.model.MediaKind
import com.videograbber.app.i18n.UiText
import com.videograbber.app.i18n.asString
import com.videograbber.app.i18n.text
import com.videograbber.app.ui.localizedPlatformName
import com.videograbber.app.ui.localizedQualityLabel
import com.videograbber.app.download.DownloadEngine
import com.videograbber.app.ui.MainUiState
import java.io.File

@Composable
fun DownloadsScreen(
    state: MainUiState,
    onCancel: (String) -> Unit,
    onRetry: (DownloadTask) -> Unit,
    onDeleteCompleted: (DownloadTask, Boolean) -> Unit,
    onShowToast: (UiText) -> Unit,
    bottomContentPadding: Dp,
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(if (state.activeTasks.isNotEmpty()) 0 else 1) }
    var completedFilter by remember { mutableIntStateOf(0) } // 0=全部, 1=视频, 2=GIF与图片, 3=音频
    val chooseAppTitle = stringResource(R.string.action_choose_app)
    val shareFileTitle = stringResource(R.string.download_share_file)
    val mergingDefault = stringResource(R.string.download_status_merging_default)
    val convertingDefault = stringResource(R.string.download_status_converting_default)

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.FolderOpen,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.download_storage_paths),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }

        TabRow(selectedTabIndex = subTab) {
            Tab(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                text = {
                    Text(
                        stringResource(
                            R.string.download_tab_active,
                            state.activeTasks.size
                        )
                    )
                }
            )
            Tab(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                text = {
                    Text(
                        stringResource(
                            R.string.download_tab_completed,
                            state.completedTasks.size
                        )
                    )
                }
            )
        }

        if (subTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 16.dp,
                    end = 16.dp,
                    bottom = bottomContentPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.activeTasks.isEmpty()) {
                    item { EmptyMessage(stringResource(R.string.download_empty_active)) }
                }
                items(state.activeTasks, key = { it.id }) { task ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(task.candidate.streamType.labelRes),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                                Text(
                                    text = task.fileName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            val pct = (task.progress * 100).toInt()
                            val determinate = task.totalBytes > 0 || task.segmentTotal > 0 || task.progressPercent >= 0f
                            if (determinate && task.status != DownloadStatus.CONVERTING && task.status != DownloadStatus.MERGING) {
                                LinearProgressIndicator(
                                    progress = { task.progress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else if (task.status == DownloadStatus.DOWNLOADING || task.status == DownloadStatus.MERGING || task.status == DownloadStatus.CONVERTING) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                            Spacer(Modifier.height(6.dp))
                            val statusLabel = stringResource(task.status.labelRes)
                            val statusDetailText = task.statusDetail.asString()
                            val segmentLabel = if (task.segmentTotal > 0) {
                                stringResource(
                                    R.string.download_segment_progress,
                                    task.segmentDone,
                                    task.segmentTotal
                                )
                            } else {
                                null
                            }
                            val detail = when (task.status) {
                                DownloadStatus.FAILED -> stringResource(
                                    R.string.download_failed_detail,
                                    task.errorMessage.asString()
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
                                        if (task.speedBytesPerSec > 0) add("${DownloadEngine.formatSize(task.speedBytesPerSec)}/s")
                                    }
                                }.joinToString(" · ")
                            }
                            Text(
                                text = detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (task.status == DownloadStatus.FAILED) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 2
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (task.status == DownloadStatus.FAILED) {
                                    TextButton(onClick = { onRetry(task) }) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.action_retry), fontSize = 12.sp)
                                    }
                                }
                                TextButton(onClick = { onCancel(task.id) }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        stringResource(R.string.action_cancel),
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val filteredCompleted = when (completedFilter) {
                1 -> state.completedTasks.filter { it.candidate.streamType.kind == MediaKind.VIDEO }
                2 -> state.completedTasks.filter { it.candidate.streamType.kind == MediaKind.GIF || it.candidate.streamType.kind == MediaKind.IMAGE }
                3 -> state.completedTasks.filter { it.candidate.streamType.kind == MediaKind.AUDIO }
                else -> state.completedTasks
            }
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        stringResource(R.string.download_filter_all),
                        stringResource(R.string.media_kind_video),
                        stringResource(R.string.download_filter_images_gif),
                        stringResource(R.string.media_kind_audio)
                    ).forEachIndexed { idx, label ->
                        FilterChip(
                            selected = completedFilter == idx,
                            onClick = { completedFilter = idx },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        top = 8.dp,
                        end = 16.dp,
                        bottom = bottomContentPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filteredCompleted.isEmpty()) {
                        item {
                            EmptyMessage(stringResource(R.string.download_empty_completed))
                        }
                    }
                    items(filteredCompleted, key = { it.id }) { task ->
                        val kind = task.candidate.streamType.kind
                        val openMime = when (kind) {
                            MediaKind.IMAGE, MediaKind.GIF -> task.candidate.streamType.mimeType
                            MediaKind.AUDIO -> "audio/*"
                            MediaKind.VIDEO -> "video/*"
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = task.fileName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                val candidatePlatform = localizedPlatformName(
                                    task.candidate.platformName
                                )
                                val candidateType = stringResource(
                                    task.candidate.streamType.labelRes
                                )
                                val candidateQuality = localizedQualityLabel(
                                    task.candidate.qualityLabel
                                )
                                Text(
                                    text = buildList {
                                        if (task.candidate.platformName.isNotBlank()) {
                                            add(candidatePlatform)
                                        }
                                        add(candidateType)
                                        add(DownloadEngine.formatSize(task.downloadedBytes))
                                        add(candidateQuality)
                                    }.joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                val uri = mediaContentUri(context, task)
                                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(uri, openMime)
                                                    clipData = ClipData.newUri(
                                                        context.contentResolver,
                                                        task.fileName,
                                                        uri
                                                    )
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(
                                                    Intent.createChooser(intent, chooseAppTitle)
                                                )
                                            }.onFailure {
                                                onShowToast(text(R.string.download_open_failed))
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 6.dp)
                                    ) {
                                        Icon(
                                            if (kind == MediaKind.IMAGE || kind == MediaKind.GIF) Icons.Rounded.Image else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (kind == MediaKind.IMAGE || kind == MediaKind.GIF) {
                                                stringResource(R.string.action_view)
                                            } else {
                                                stringResource(R.string.action_play)
                                            },
                                            fontSize = 12.sp
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                val uri = mediaContentUri(context, task)
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = openMime
                                                    putExtra(Intent.EXTRA_STREAM, uri)
                                                    clipData = ClipData.newUri(
                                                        context.contentResolver,
                                                        task.fileName,
                                                        uri
                                                    )
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(
                                                    Intent.createChooser(intent, shareFileTitle)
                                                )
                                            }.onFailure {
                                                onShowToast(text(R.string.download_share_failed))
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.action_share), fontSize = 12.sp)
                                    }
                                    TextButton(onClick = { onDeleteCompleted(task, true) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = stringResource(R.string.action_delete),
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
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

@Composable
private fun EmptyMessage(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
