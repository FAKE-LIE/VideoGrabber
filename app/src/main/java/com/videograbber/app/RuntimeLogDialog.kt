
package com.videograbber.app

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.videograbber.app.data.LogStore
import com.videograbber.app.ui.components.VideoGrabberAlertDialog

@Composable
fun RuntimeLogDialog(
    snackbarHostState: SnackbarHostState,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var entries by remember {
        mutableStateOf(LogStore.getAll(context))
    }

    val exportText = entries
        .joinToString("\n") { it.formatted() }
        .ifBlank { "暂无运行日志" }

    VideoGrabberAlertDialog(
        onDismissRequest = onDismiss,
        snackbarHostState = snackbarHostState,
        title = {
            Text("运行日志")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "最近 ${entries.size} 条记录（最多保存 1000 条，仅存储在本机）",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (entries.isEmpty()) {
                        item {
                            Text(
                                "暂无运行日志。\n尝试进行一次解析、下载或 yt-dlp 更新后，这里就会出现记录。",
                                modifier = Modifier.padding(vertical = 16.dp),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        items(
                            items = entries,
                            key = { "${it.timestamp}_${it.category}_${it.message.hashCode()}" }
                        ) { entry ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                            ) {
                                Text(
                                    entry.formatted(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = when (entry.level.uppercase()) {
                                        "ERROR" -> MaterialTheme.colorScheme.error
                                        "WARN" -> MaterialTheme.colorScheme.tertiary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭")
            }
        },
        dismissButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TextButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(exportText))
                    }
                ) {
                    Text("复制")
                }

                TextButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "VideoGrabber 运行日志")
                            putExtra(Intent.EXTRA_TEXT, exportText)
                        }
                        context.startActivity(
                            Intent.createChooser(intent, "分享运行日志")
                        )
                    }
                ) {
                    Text("分享")
                }

                TextButton(
                    onClick = {
                        LogStore.clear(context)
                        entries = emptyList()
                    }
                ) {
                    Text("清空")
                }
            }
        }
    )
}
