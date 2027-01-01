package com.videograbber.app.ui.components

import androidx.compose.runtime.compositionLocalOf

/**
 * True while a screen is being shown only as a drag-fade preview, so it must
 * not start new network loads or other business side effects.
 */
val LocalPagePreviewMode = compositionLocalOf { false }
