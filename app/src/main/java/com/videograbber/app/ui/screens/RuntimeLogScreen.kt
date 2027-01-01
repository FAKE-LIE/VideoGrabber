package com.videograbber.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.videograbber.app.R
import com.videograbber.app.data.LogStore
import com.videograbber.app.ui.components.AuroraButtonStyle
import com.videograbber.app.ui.components.AuroraCard
import com.videograbber.app.ui.components.AuroraConfirmDialog
import com.videograbber.app.ui.components.AuroraEmptyState
import com.videograbber.app.ui.components.AuroraPillButton
import com.videograbber.app.ui.components.AuroraSectionLabel
import com.videograbber.app.ui.designsystem.AuroraSpacing
import com.videograbber.app.ui.designsystem.AuroraTypography

@Composable
internal fun RuntimeLogContent() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var entries by remember {
        mutableStateOf(LogStore.getAll(context))
    }
    var confirmClear by remember { mutableStateOf(false) }

    val emptyExport = stringResource(R.string.log_empty_export)
    val shareSubject = stringResource(R.string.log_share_subject)
    val shareChooser = stringResource(R.string.log_share_chooser)
    val exportText = entries
        .joinToString("\n") { it.formatted() }
        .ifBlank { emptyExport }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = AuroraSpacing.Large,
                vertical = AuroraSpacing.Small,
            ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        AuroraSectionLabel(
            pluralStringResource(
                R.plurals.log_summary,
                entries.size,
                entries.size,
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AuroraSpacing.Small),
        ) {
            AuroraPillButton(
                text = stringResource(R.string.action_copy),
                onClick = { clipboard.setText(AnnotatedString(exportText)) },
                style = AuroraButtonStyle.Secondary,
                icon = Icons.Rounded.ContentPaste,
                minHeight = 38.dp,
                modifier = Modifier.weight(1f),
            )
            AuroraPillButton(
                text = stringResource(R.string.action_share),
                onClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, shareSubject)
                        putExtra(Intent.EXTRA_TEXT, exportText)
                    }
                    context.startActivity(Intent.createChooser(intent, shareChooser))
                },
                style = AuroraButtonStyle.Secondary,
                icon = Icons.Rounded.Share,
                minHeight = 38.dp,
                modifier = Modifier.weight(1f),
            )
            AuroraPillButton(
                text = stringResource(R.string.action_clear),
                onClick = { confirmClear = true },
                enabled = entries.isNotEmpty(),
                style = AuroraButtonStyle.Destructive,
                icon = Icons.Rounded.Clear,
                minHeight = 38.dp,
                modifier = Modifier.weight(1f),
            )
        }

        if (entries.isEmpty()) {
            AuroraCard {
                AuroraEmptyState(
                    title = stringResource(R.string.log_empty_detail),
                    icon = Icons.Rounded.Info,
                )
            }
        } else {
            AuroraCard(contentPadding = PaddingValues(0.dp)) {
                Column {
                    entries.forEachIndexed { index, entry ->
                        Text(
                            text = entry.formatted(),
                            style = AuroraTypography.bodySmall,
                            color = when (entry.level.uppercase()) {
                                "ERROR" -> MaterialTheme.colorScheme.error
                                "WARN" -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.padding(
                                horizontal = AuroraSpacing.Large,
                                vertical = AuroraSpacing.Medium,
                            ),
                        )
                        if (index != entries.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = AuroraSpacing.Large),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AuroraConfirmDialog(
            title = stringResource(R.string.confirm_clear_logs_title),
            message = stringResource(R.string.confirm_clear_logs_message),
            confirmLabel = stringResource(R.string.action_clear),
            onConfirm = {
                confirmClear = false
                LogStore.clear(context)
                entries = emptyList()
            },
            onDismiss = { confirmClear = false },
        )
    }
}
