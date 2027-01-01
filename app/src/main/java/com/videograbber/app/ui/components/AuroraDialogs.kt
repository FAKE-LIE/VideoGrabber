package com.videograbber.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.videograbber.app.ui.designsystem.AuroraDialogShape
import com.videograbber.app.ui.designsystem.AuroraSpacing
import com.videograbber.app.ui.designsystem.AuroraTypography
import com.videograbber.app.R

data class AuroraDialogAction(
    val label: String,
    val onClick: () -> Unit,
    val style: AuroraButtonStyle = AuroraButtonStyle.Secondary,
    val enabled: Boolean = true,
    val loading: Boolean = false,
)

@Composable
fun AuroraDialog(
    title: String,
    actions: List<AuroraDialogAction>,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    icon: ImageVector? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(AuroraSpacing.XLarge),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp),
                shape = AuroraDialogShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(
                    modifier = Modifier.padding(AuroraSpacing.XLarge),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.size(AuroraSpacing.Small))
                    }
                    Text(
                        text = title,
                        style = AuroraTypography.titleLarge,
                    )
                    if (message != null) {
                        Spacer(Modifier.size(AuroraSpacing.Small))
                        Text(
                            text = message,
                            style = AuroraTypography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (content != null) {
                        Spacer(Modifier.size(AuroraSpacing.Large))
                        content()
                    }
                    Spacer(Modifier.size(AuroraSpacing.XLarge))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(AuroraSpacing.Small),
                    ) {
                        actions.forEach { action ->
                            AuroraPillButton(
                                text = action.label,
                                onClick = action.onClick,
                                style = action.style,
                                enabled = action.enabled,
                                loading = action.loading,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AuroraConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = true,
) {
    AuroraDialog(
        title = title,
        message = message,
        onDismissRequest = onDismiss,
        actions = listOf(
            AuroraDialogAction(
                label = confirmLabel,
                onClick = onConfirm,
                style = if (destructive) {
                    AuroraButtonStyle.Destructive
                } else {
                    AuroraButtonStyle.Primary
                },
            ),
            AuroraDialogAction(
                label = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                style = AuroraButtonStyle.Secondary,
            ),
        ),
    )
}
