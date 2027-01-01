package com.videograbber.app.ui.designsystem

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.videograbber.app.domain.model.AppSettings
import com.videograbber.app.domain.model.ThemeMode

// Neutral surfaces with a single blue interaction accent. The launcher icon
// keeps its original gradient; UI surfaces intentionally do not use it.

internal val AppDarkColors = darkColorScheme(
    primary = AuroraPalette.DarkAccent,
    onPrimary = AuroraPalette.DarkBackground,
    primaryContainer = Color(0xFF1F3A5F),
    onPrimaryContainer = Color(0xFFD5E8FF),
    secondary = Color(0xFFC8C5CC),
    onSecondary = AuroraPalette.DarkBackground,
    secondaryContainer = AuroraPalette.DarkInner,
    onSecondaryContainer = AuroraPalette.DarkText,
    tertiary = Color(0xFFC9C6CE),
    onTertiary = AuroraPalette.DarkBackground,
    tertiaryContainer = AuroraPalette.DarkInner,
    onTertiaryContainer = AuroraPalette.DarkText,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = AuroraPalette.DarkBackground,
    onBackground = AuroraPalette.DarkText,
    surface = AuroraPalette.DarkSurface,
    onSurface = AuroraPalette.DarkText,
    surfaceVariant = AuroraPalette.DarkInner,
    onSurfaceVariant = AuroraPalette.DarkTextSecondary,
    outline = Color(0xFF4A484F),
    surfaceContainerLowest = Color(0xFF0E0D11),
    surfaceContainerLow = Color(0xFF19181D),
    surfaceContainer = AuroraPalette.DarkSurface,
    surfaceContainerHigh = AuroraPalette.DarkInner,
    surfaceContainerHighest = Color(0xFF35343A),
    surfaceDim = AuroraPalette.DarkBackground,
    surfaceBright = Color(0xFF3A383F),
    inverseSurface = AuroraPalette.DarkText,
    inverseOnSurface = AuroraPalette.DarkInner
)

internal val AppLightColors = lightColorScheme(
    primary = AuroraPalette.LightAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5E8FF),
    onPrimaryContainer = Color(0xFF00325E),
    secondary = Color(0xFF5E5D64),
    onSecondary = Color.White,
    secondaryContainer = AuroraPalette.LightInner,
    onSecondaryContainer = AuroraPalette.LightText,
    tertiary = Color(0xFF6B6A70),
    onTertiary = Color.White,
    tertiaryContainer = AuroraPalette.LightInner,
    onTertiaryContainer = AuroraPalette.LightText,
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = AuroraPalette.LightBackground,
    onBackground = AuroraPalette.LightText,
    surface = AuroraPalette.LightSurface,
    onSurface = AuroraPalette.LightText,
    surfaceVariant = AuroraPalette.LightInner,
    onSurfaceVariant = AuroraPalette.LightTextSecondary,
    outline = Color(0xFFD5D1D7),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = AuroraPalette.LightSurface,
    surfaceContainer = AuroraPalette.LightSurface,
    surfaceContainerHigh = Color(0xFFF4F1F5),
    surfaceContainerHighest = AuroraPalette.LightInner,
    surfaceDim = Color(0xFFE4E0E5),
    surfaceBright = Color.White,
    inverseSurface = Color(0xFF2B2A2F),
    inverseOnSurface = AuroraPalette.DarkText
)

@Immutable
data class GlassColors(
    val backgroundColor: Color,
    val tintColor: Color,
    val borderColor: Color,
    val fallbackColor: Color,
    val shadowColor: Color,
    val highlightColor: Color,
)

internal val AppLightGlassColors = GlassColors(
    // The bar is one surface step lighter than the page. No visible outline.
    backgroundColor = AuroraPalette.LightSurface,
    tintColor = Color.White.copy(alpha = 0.35f),
    borderColor = Color.Transparent,
    fallbackColor = AuroraPalette.LightSurface.copy(alpha = 0.96f),
    shadowColor = AuroraPalette.DarkBackground.copy(alpha = 0.12f),
    highlightColor = Color.White.copy(alpha = 0.55f),
)

internal val AppDarkGlassColors = GlassColors(
    backgroundColor = AuroraPalette.DarkSurface,
    tintColor = Color.White.copy(alpha = 0.04f),
    borderColor = Color.Transparent,
    fallbackColor = AuroraPalette.DarkSurface.copy(alpha = 0.96f),
    shadowColor = Color.Black.copy(alpha = 0.45f),
    highlightColor = Color.White.copy(alpha = 0.22f),
)

val LocalGlassColors = staticCompositionLocalOf { AppLightGlassColors }
val LocalWallpaperActive = staticCompositionLocalOf { false }
val LocalWallpaperScrimColor = staticCompositionLocalOf { Color.Transparent }

@Composable
fun VideoGrabberTheme(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val darkTheme = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val resolved = resolveThemePalette(
        settings = settings,
        darkTheme = darkTheme,
    )
    val lightSystemBars = resolved.background.luminance() > 0.5f

    val context = LocalContext.current
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val activity = context.findActivity() ?: return@SideEffect
            WindowCompat.getInsetsController(activity.window, view).apply {
                isAppearanceLightStatusBars = lightSystemBars
                isAppearanceLightNavigationBars = lightSystemBars
            }
        }
    }

    CompositionLocalProvider(
        LocalGlassColors provides resolved.glassColors,
        LocalWallpaperActive provides resolved.wallpaperActive,
        LocalWallpaperScrimColor provides resolved.scrimColor,
    ) {
        MaterialTheme(
            colorScheme = resolved.colorScheme,
            shapes = AuroraShapes,
            typography = AuroraTypography,
            content = content
        )
    }
}

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
