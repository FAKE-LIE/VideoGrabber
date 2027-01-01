package com.videograbber.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.videograbber.app.R
import com.videograbber.app.ui.MainUiState
import com.videograbber.app.ui.components.AuroraConfirmDialog
import com.videograbber.app.ui.components.AuroraListGroup
import com.videograbber.app.ui.components.AuroraListRow
import com.videograbber.app.ui.components.AuroraPageEmptyState
import com.videograbber.app.ui.components.AuroraSectionLabel
import com.videograbber.app.ui.designsystem.AuroraSpacing
import com.videograbber.app.ui.designsystem.AuroraTypography
import com.videograbber.app.ui.localizedMediaTitle
import com.videograbber.app.ui.localizedPlatformName
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    state: MainUiState,
    onParseHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onGoHome: () -> Unit,
    bottomContentPadding: Dp,
) {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    var confirmClearHistory by remember { mutableStateOf(false) }

    if (state.history.isEmpty()) {
        Column(modifier = Modifier.fillMaxSize()) {
            HistoryHeader(
                showClear = false,
                onClear = { confirmClearHistory = true },
                modifier = Modifier.padding(
                    start = AuroraSpacing.Large,
                    top = AuroraSpacing.Small,
                    end = AuroraSpacing.Large,
                ),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(
                        start = AuroraSpacing.Large,
                        top = 18.dp,
                        end = AuroraSpacing.Large,
                        bottom = bottomContentPadding,
                    )
            ) {
                AuroraPageEmptyState(
                    title = stringResource(R.string.history_empty),
                    description = stringResource(R.string.history_subtitle),
                    icon = Icons.Rounded.History,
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
                top = AuroraSpacing.Small,
                end = AuroraSpacing.Large,
                bottom = bottomContentPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                HistoryHeader(
                    showClear = true,
                    onClear = { confirmClearHistory = true },
                )
            }
            item {
                AuroraListGroup {
                    state.history.forEachIndexed { index, item ->
                        val formattedTime = dateFormat.format(Date(item.timestamp))
                        val platform = localizedPlatformName(item.platformName)
                        val resourceLine = stringResource(
                            R.string.history_resource_line,
                            item.count,
                            formattedTime,
                        )
                        val summary = buildString {
                            if (platform.isNotBlank()) {
                                append(platform)
                                append(" · ")
                            }
                            append(resourceLine)
                            append('\n')
                            append(item.url)
                        }
                        AuroraListRow(
                            title = localizedMediaTitle(item.title),
                            summary = summary,
                            icon = Icons.Rounded.History,
                            onClick = { onParseHistory(item.url) },
                            showDivider = index != state.history.lastIndex,
                        )
                    }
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
private fun HistoryHeader(
    showClear: Boolean,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AuroraSectionLabel(
            title = stringResource(R.string.history_section_label),
            modifier = Modifier.weight(1f),
        )
        if (showClear) {
            TextButton(onClick = onClear) {
                Text(
                    text = stringResource(R.string.action_clear),
                    style = AuroraTypography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
