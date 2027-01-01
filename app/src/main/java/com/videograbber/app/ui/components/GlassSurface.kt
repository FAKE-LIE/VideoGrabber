package com.videograbber.app.ui.components

import android.app.ActivityManager
import android.graphics.LinearGradient
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.videograbber.app.domain.model.GlassEffectMode
import com.videograbber.app.ui.designsystem.AuroraCardShape
import com.videograbber.app.ui.designsystem.GlassColors
import com.videograbber.app.ui.designsystem.LocalGlassColors
import com.videograbber.app.ui.designsystem.LocalWallpaperActive
import com.videograbber.app.ui.designsystem.resolveGlassEffectMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

private val GlassElevation = 8.dp
private val GlassBlurRadius = 24.dp
private val LiquidBlurRadius = 20.dp
private val GlassBorderWidth = 1.dp

private val LIQUID_GLASS_SHADER = """
uniform float2 uSize;
uniform float4 uHighlight;

half4 main(float2 fragCoord) {
    float2 safeSize = float2(max(uSize.x, 1.0), max(uSize.y, 1.0));
    float2 uv = fragCoord / safeSize;
    float wave = sin(uv.x * 6.2831853 + uv.y * 3.1415926);
    float band = 1.0 - smoothstep(0.0, 0.18, abs(uv.y - (0.18 + 0.05 * wave)));
    float edge = smoothstep(0.0, 0.12, uv.y) * (1.0 - smoothstep(0.88, 1.0, uv.y));
    float alpha = band * edge * 0.18;
    return half4(uHighlight.rgb, alpha * uHighlight.a);
}
""".trimIndent()

@Immutable
data class GlassHost(
    val effectiveMode: GlassEffectMode,
    val hazeState: HazeState,
)

val LocalGlassHost = staticCompositionLocalOf<GlassHost?> { null }

@Composable
fun rememberEffectiveGlassMode(requested: GlassEffectMode): GlassEffectMode {
    val context = LocalContext.current
    val lowRam = remember(context) {
        context.getSystemService(ActivityManager::class.java)
            ?.isLowRamDevice == true
    }
    return remember(requested, lowRam) {
        resolveGlassEffectMode(
            requested = requested,
            sdkInt = Build.VERSION.SDK_INT,
            lowRam = lowRam,
        )
    }
}

/**
 * A rounded floating surface. When [blurEnabled] is true and a Haze state is
 * supplied, the surface samples the page content behind it through Haze;
 * otherwise it uses a static translucent fallback. Liquid glass adds an
 * Android 13 RuntimeShader highlight layer.
 */
@Composable
fun GlassSurface(
    hazeState: HazeState?,
    blurEnabled: Boolean,
    mode: GlassEffectMode,
    shape: Shape,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    elevation: Dp = GlassElevation,
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = LocalGlassColors.current
    val wallpaperActive = LocalWallpaperActive.current
    val baseModifier = modifier
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = glass.shadowColor,
            spotColor = glass.shadowColor,
        )
        .clip(shape)

    if (blurEnabled && hazeState != null && mode != GlassEffectMode.OFF) {
        Box(
            modifier = baseModifier
                .hazeChild(
                    state = hazeState,
                    style = glass.hazeStyle(mode),
                ) {
                    this.blurEnabled = true
                }
                .border(BorderStroke(GlassBorderWidth, glass.borderColor), shape),
        ) {
            LiquidGlassOverlayIfNeeded(mode)
            content()
        }
    } else {
        val baseColor = containerColor ?: glass.backgroundColor
        val surfaceColor = when (mode) {
            GlassEffectMode.OFF -> glass.fallbackColor
            GlassEffectMode.FROSTED -> baseColor.copy(
                alpha = if (wallpaperActive) 0.94f else 0.86f,
            )
            GlassEffectMode.LIQUID -> baseColor.copy(
                alpha = if (wallpaperActive) 0.88f else 0.74f,
            )
        }
        Box(
            modifier = baseModifier
                .background(surfaceColor, shape)
                .border(BorderStroke(GlassBorderWidth, glass.borderColor), shape),
        ) {
            LiquidGlassOverlayIfNeeded(mode)
            content()
        }
    }
}

@Composable
private fun BoxScope.LiquidGlassOverlayIfNeeded(mode: GlassEffectMode) {
    if (mode == GlassEffectMode.LIQUID &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    ) {
        LiquidGlassOverlay()
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun BoxScope.LiquidGlassOverlay() {
    val glass = LocalGlassColors.current
    val brush = remember(glass.highlightColor) {
        LiquidGlassBrush(glass.highlightColor)
    }
    Box(
        modifier = Modifier
            .matchParentSize()
            .drawBehind { drawRect(brush = brush) }
    )
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class LiquidGlassBrush(
    private val highlight: Color,
) : ShaderBrush() {
    override fun createShader(size: Size): android.graphics.Shader {
        return runCatching {
            val shader = RuntimeShader(LIQUID_GLASS_SHADER)
            shader.setFloatUniform("uSize", size.width, size.height)
            shader.setFloatUniform(
                "uHighlight",
                highlight.red,
                highlight.green,
                highlight.blue,
                highlight.alpha,
            )
            shader
        }.getOrElse {
            val strong = highlight.copy(alpha = highlight.alpha * 0.18f).toArgb()
            val clear = highlight.copy(alpha = 0f).toArgb()
            LinearGradient(
                0f,
                0f,
                size.width,
                size.height,
                intArrayOf(strong, clear, strong),
                floatArrayOf(0f, 0.55f, 1f),
                android.graphics.Shader.TileMode.CLAMP,
            )
        }
    }
}

/**
 * Card surface shared by cards and grouped lists. Glass uses a static
 * translucent surface so it stays safe inside the app's scrolling content;
 * live blur is reserved for the bottom bar and dialog windows.
 */
@Composable
fun GlassCardSurface(
    modifier: Modifier = Modifier,
    shape: Shape = AuroraCardShape,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val mode = LocalGlassHost.current?.effectiveMode ?: GlassEffectMode.OFF
    if (mode == GlassEffectMode.OFF) {
        Card(
            modifier = modifier,
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = containerColor),
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content,
            )
        }
    } else {
        GlassSurface(
            hazeState = null,
            blurEnabled = false,
            mode = mode,
            shape = shape,
            modifier = modifier,
            containerColor = containerColor,
            elevation = 0.dp,
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content,
            )
        }
    }
}

private fun GlassColors.hazeStyle(mode: GlassEffectMode): HazeStyle = HazeStyle(
    backgroundColor = backgroundColor,
    tints = listOf(HazeTint(tintColor)),
    blurRadius = if (mode == GlassEffectMode.LIQUID) {
        LiquidBlurRadius
    } else {
        GlassBlurRadius
    },
    noiseFactor = 0.03f,
    fallbackTint = HazeTint(fallbackColor),
)
