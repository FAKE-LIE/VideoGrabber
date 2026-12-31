package com.videograbber.app.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videograbber.app.data.DownloadStatus
import com.videograbber.app.data.DownloadTask
import com.videograbber.app.data.MediaKind
import com.videograbber.app.download.DownloadEngine
import com.videograbber.app.ui.MainUiState
import com.videograbber.app.ui.theme.CoralError
import com.videograbber.app.ui.theme.CyanAccent
import com.videograbber.app.ui.theme.Emerald

@Composable
fun DownloadsScreen(
    state: MainUiState,
    onCancel: (String) -> Unit,
    onRetry: (DownloadTask) -> Unit,
    onDeleteCompleted: (DownloadTask, Boolean) -> Unit,
    onShowToast: (String) -> Unit,
    bottomContentPadding: Dp,
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(if (state.activeTasks.isNotEmpty()) 0 else 1) }
    var completedFilter by remember { mutableIntStateOf(0) } // 0=全部, 1=视频, 2=GIF与图片, 3=音频

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = Emerald, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "视频: Movies/原视频助手 · 图/GIF: Pictures/原视频助手 · 音频: Music/原视频助手",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }

        TabRow(selectedTabIndex = subTab) {
            Tab(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                text = { Text("进行中 (${state.activeTasks.size})") }
            )
            Tab(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                text = { Text("已完成 (${state.completedTasks.size})") }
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
                    item { EmptyMessage("当前没有正在进行的下载任务") }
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
                                    text = task.candidate.streamType.label,
                                    fontSize = 10.sp,
                                    color = CyanAccent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(CyanAccent.copy(alpha = 0.14f))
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
                            val detail = when (task.status) {
                                DownloadStatus.FAILED -> "失败：${task.errorMessage}"
                                DownloadStatus.MERGING -> task.statusDetail.ifBlank { "正在合并音视频..." }
                                DownloadStatus.CONVERTING -> task.statusDetail.ifBlank { "正在本地转换为真 GIF..." }
                                else -> buildList {
                                    add(task.status.label)
                                    if (task.statusDetail.isNotBlank()) {
                                        add(task.statusDetail)
                                    } else {
                                        if (task.segmentTotal > 0) add("第 ${task.segmentDone}/${task.segmentTotal} 片")
                                        else if (task.totalBytes > 0) add("$pct%")
                                        if (task.downloadedBytes > 0) add(DownloadEngine.formatSize(task.downloadedBytes))
                                        if (task.speedBytesPerSec > 0) add("${DownloadEngine.formatSize(task.speedBytesPerSec)}/s")
                                    }
                                }.joinToString(" · ")
                            }
                            Text(
                                text = detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (task.status == DownloadStatus.FAILED) CoralError else MaterialTheme.colorScheme.onSurfaceVariant,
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
                                        Text("重试", fontSize = 12.sp)
                                    }
                                }
                                TextButton(onClick = { onCancel(task.id) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = CoralError, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("取消", color = CoralError, fontSize = 12.sp)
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
                    listOf("全部", "视频", "图/GIF", "音频").forEachIndexed { idx, label ->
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
                            EmptyMessage(
                                "这里还没有已保存的媒体\n去「首页 / Home」或「网页嗅探 / Web Sniffer」试试吧\nNo saved media yet. Try Home or Web Sniffer."
                            )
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
                                Text(
                                    text = buildList {
                                        if (task.candidate.platformName.isNotBlank()) add(task.candidate.platformName)
                                        add(task.candidate.streamType.label)
                                        add(DownloadEngine.formatSize(task.downloadedBytes))
                                        add(task.candidate.qualityLabel)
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
                                                val uri = Uri.parse(task.savedUri)
                                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(uri, openMime)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(Intent.createChooser(intent, "选择应用打开"))
                                            }.onFailure {
                                                onShowToast("无法打开，请到系统相册或文件管理查看")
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
                                        Text(if (kind == MediaKind.IMAGE || kind == MediaKind.GIF) "查看" else "播放", fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                val uri = Uri.parse(task.savedUri)
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = openMime
                                                    putExtra(Intent.EXTRA_STREAM, uri)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(Intent.createChooser(intent, "分享文件"))
                                            }.onFailure {
                                                onShowToast("分享失败：文件可能已被移动或删除")
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("分享", fontSize = 12.sp)
                                    }
                                    TextButton(onClick = { onDeleteCompleted(task, true) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = CoralError, modifier = Modifier.size(18.dp))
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
