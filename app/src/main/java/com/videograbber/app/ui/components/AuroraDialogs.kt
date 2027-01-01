package com.videograbber.app.ui.components

import android.os.Build
import android.view.Window
import android.view.WindowManager
import android.view.View
import android.view.ViewParent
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.videograbber.app.R
import com.videograbber.app.domain.model.GlassEffectMode
import com.videograbber.app.ui.designsystem.AuroraDialogShape
import com.videograbber.app.ui.designsystem.AuroraSpacing
import com.videograbber.app.ui.designsystem.AuroraTypography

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
    val glassHost = LocalGlassHost.current
    val glassMode = glassHost?.effectiveMode ?: GlassEffectMode.OFF
    val view = LocalView.current
    val density = LocalDensity.current
    val blurRadiusPx = with(density) {
        (if (glassMode == GlassEffectMode.LIQUID) 20.dp else 24.dp).toPx()
    }.toInt()

    DisposableEffect(glassMode, view) {
        val window = findDialogWindow(view)
        applyDialogWindowBlur(
            window = window,
            enabled = glassMode != GlassEffectMode.OFF,
            radiusPx = blurRadiusPx,
        )
        onDispose {
            applyDialogWindowBlur(window, enabled = false, radiusPx = 0)
        }
    }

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
            val surfaceModifier = modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
            if (glassMode == GlassEffectMode.OFF) {
                Surface(
                    modifier = surfaceModifier,
                    shape = AuroraDialogShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    DialogBody(
                        icon = icon,
                        title = title,
                        message = message,
                        content = content,
                        actions = actions,
                    )
                }
            } else {
                GlassSurface(
                    hazeState = null,
                    blurEnabled = false,
                    mode = glassMode,
                    shape = AuroraDialogShape,
                    modifier = surfaceModifier,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    elevation = 8.dp,
                ) {
                    DialogBody(
                        icon = icon,
                        title = title,
                        message = message,
                        content = content,
                        actions = actions,
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogBody(
    icon: ImageVector?,
    title: String,
    message: String?,
    content: (@Composable ColumnScope.() -> Unit)?,
    actions: List<AuroraDialogAction>,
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

private fun findDialogWindow(view: View): Window? {
    var parent: ViewParent? = view.parent
    while (parent != null) {
        if (parent is DialogWindowProvider) {
            return parent.window
        }
        parent = parent.parent
    }
    return null
}

private fun applyDialogWindowBlur(
    window: Window?,
    enabled: Boolean,
    radiusPx: Int,
) {
    if (window == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    runCatching {
        val params = window.attributes
        params.flags = if (enabled) {
            params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
        } else {
            params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
        }
        params.blurBehindRadius = if (enabled) radiusPx else 0
        window.attributes = params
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
