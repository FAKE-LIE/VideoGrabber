package com.videograbber.app.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Alert dialog rendered in a full-screen dialog window.
 *
 * The old Material3 AlertDialog creates a compact window above the activity.
 * A Snackbar hosted by the activity's Scaffold is therefore dimmed and covered
 * by the dialog window. This dialog keeps the Snackbar inside the same window,
 * above the dialog surface, while preserving the dialog's title/content/action
 * layout.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoGrabberAlertDialog(
    onDismissRequest: () -> Unit,
    snackbarHostState: SnackbarHostState,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
) {
    val currentOnDismissRequest by rememberUpdatedState(onDismissRequest)

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // The dialog fills the window; handle clicks outside the panel here.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        detectTapGestures { currentOnDismissRequest() }
                    }
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                val maxDialogHeight = maxHeight * 0.88f

                Surface(
                    modifier = modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .heightIn(max = maxDialogHeight)
                        // Consume taps on the panel so they do not reach the scrim.
                        .pointerInput(Unit) { detectTapGestures { } },
                    shape = AlertDialogDefaults.shape,
                    color = AlertDialogDefaults.containerColor,
                    tonalElevation = AlertDialogDefaults.TonalElevation,
                    shadowElevation = 6.dp,
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        CompositionLocalProvider(
                            LocalContentColor provides AlertDialogDefaults.titleContentColor,
                            LocalTextStyle provides MaterialTheme.typography.headlineSmall,
                        ) {
                            title()
                        }
                        Spacer(Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth()
                                .padding(bottom = 24.dp)
                        ) {
                            CompositionLocalProvider(
                                LocalContentColor provides AlertDialogDefaults.textContentColor,
                                LocalTextStyle provides MaterialTheme.typography.bodyMedium,
                            ) {
                                text()
                            }
                        }
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                dismissButton?.invoke()
                                confirmButton()
                            }
                        }
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = FloatingGlassBottomBarDefaults.Height +
                                FloatingGlassBottomBarDefaults.BottomMargin,
                        )
                        // Keep taps on the Snackbar from dismissing the dialog.
                        .pointerInput(Unit) { detectTapGestures { } },
                )
            }
        }
    }
}
