package com.videograbber.app.ui.components

import android.app.ActivityManager
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.videograbber.app.ui.designsystem.GlassColors
import com.videograbber.app.ui.designsystem.LocalGlassColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

private val GlassElevation = 8.dp
private val GlassBlurRadius = 24.dp
private val GlassBorderWidth = 1.dp

/**
 * Returns whether this device should use real backdrop blur. Android 12+
 * provides RenderEffect, but low-RAM devices can fall back to a translucent
 * surface to avoid an expensive extra graphics layer.
 */
@Composable
fun rememberBackdropBlurAvailable(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        // Haze 1.1.0 defaults to API 32+ because of a known RenderNode
        // invalidation issue on Android 12. This project opts in on API 31
        // to provide real blur there; that path needs Android 12/12L testing.
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            context.getSystemService(ActivityManager::class.java)?.isLowRamDevice != true
    }
}

/**
 * A rounded floating surface. With [blurEnabled] it samples the page content
 * behind it through Haze; otherwise it draws a translucent fallback.
 */
@Composable
fun GlassSurface(
    hazeState: HazeState,
    blurEnabled: Boolean,
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = LocalGlassColors.current
    val baseModifier = modifier
        .shadow(
            elevation = GlassElevation,
            shape = shape,
            clip = false,
            ambientColor = glass.shadowColor,
            spotColor = glass.shadowColor,
        )
        .clip(shape)

    if (blurEnabled) {
        Box(
            modifier = baseModifier
                .hazeChild(
                    state = hazeState,
                    style = glass.hazeStyle(),
                ) {
                    this.blurEnabled = true
                }
                .border(BorderStroke(GlassBorderWidth, glass.borderColor), shape),
            content = content,
        )
    } else {
        Box(
            modifier = baseModifier
                .background(glass.fallbackColor, shape)
                .border(BorderStroke(GlassBorderWidth, glass.borderColor), shape),
            content = content,
        )
    }
}

private fun GlassColors.hazeStyle(): HazeStyle = HazeStyle(
    backgroundColor = backgroundColor,
    tints = listOf(HazeTint(tintColor)),
    blurRadius = GlassBlurRadius,
    noiseFactor = 0.03f,
    fallbackTint = HazeTint(fallbackColor),
)
