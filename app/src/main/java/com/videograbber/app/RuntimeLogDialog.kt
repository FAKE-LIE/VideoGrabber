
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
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
    val emptyExport = stringResource(R.string.log_empty_export)
    val shareSubject = stringResource(R.string.log_share_subject)
    val shareChooser = stringResource(R.string.log_share_chooser)

    val exportText = entries
        .joinToString("\n") { it.formatted() }
        .ifBlank { emptyExport }

    VideoGrabberAlertDialog(
        onDismissRequest = onDismiss,
        snackbarHostState = snackbarHostState,
        title = {
            Text(stringResource(R.string.settings_logs_entry))
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    pluralStringResource(
                        R.plurals.log_summary,
                        entries.size,
                        entries.size
                    ),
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
                                stringResource(R.string.log_empty_detail),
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
                Text(stringResource(R.string.action_close))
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
                    Text(stringResource(R.string.action_copy))
                }

                TextButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, shareSubject)
                            putExtra(Intent.EXTRA_TEXT, exportText)
                        }
                        context.startActivity(
                            Intent.createChooser(intent, shareChooser)
                        )
                    }
                ) {
                    Text(stringResource(R.string.action_share))
                }

                TextButton(
                    onClick = {
                        LogStore.clear(context)
                        entries = emptyList()
                    }
                ) {
                    Text(stringResource(R.string.action_clear))
                }
            }
        }
    )
}
