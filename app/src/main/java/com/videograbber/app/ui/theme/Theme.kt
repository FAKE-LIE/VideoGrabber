package com.videograbber.app.ui.theme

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.videograbber.app.data.ThemeMode

val Emerald = Color(0xFF10B981)
val CyanAccent = Color(0xFF06B6D4)
val AmberWarn = Color(0xFFF59E0B)
val CoralError = Color(0xFFEF4444)

private val AppDarkColors = darkColorScheme(
    primary = Emerald,
    onPrimary = Color(0xFF042F22),
    primaryContainer = Color(0xFF0E3028),
    onPrimaryContainer = Color(0xFF6EE7B7),
    secondary = CyanAccent,
    onSecondary = Color(0xFF062C33),
    secondaryContainer = Color(0xFF0E2A36),
    onSecondaryContainer = Color(0xFF67E8F9),
    tertiary = AmberWarn,
    onTertiary = Color(0xFF3B2500),
    error = CoralError,
    onError = Color.White,
    errorContainer = Color(0xFF3B1219),
    onErrorContainer = Color(0xFFFCA5A5),
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF111827),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF334155),
    surfaceContainerLowest = Color(0xFF05080F),
    surfaceContainerLow = Color(0xFF0B1120),
    surfaceContainer = Color(0xFF111827),
    surfaceContainerHigh = Color(0xFF1E293B),
    surfaceContainerHighest = Color(0xFF334155),
    surfaceDim = Color(0xFF0B1120),
    surfaceBright = Color(0xFF1E293B),
    inverseSurface = Color(0xFFF1F5F9),
    inverseOnSurface = Color(0xFF111827)
)

private val AppLightColors = lightColorScheme(
    primary = Color(0xFF059669),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF065F46),
    secondary = Color(0xFF0891B2),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF164E63),
    tertiary = AmberWarn,
    onTertiary = Color(0xFF3B2500),
    error = CoralError,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF991B1B),
    background = Color.White,
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFF8FAFC),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE2E8F0),
    surfaceContainerHighest = Color(0xFFCBD5E1),
    surfaceDim = Color(0xFFE2E8F0),
    surfaceBright = Color.White,
    inverseSurface = Color(0xFF0F172A),
    inverseOnSurface = Color(0xFFF8FAFC)
)

@Immutable
data class GlassColors(
    val backgroundColor: Color,
    val tintColor: Color,
    val borderColor: Color,
    val fallbackColor: Color,
    val shadowColor: Color,
)

private val AppLightGlassColors = GlassColors(
    // Haze recommends an opaque base beneath the blurred content. The white
    // tint is what gives the floating bar its frosted appearance.
    backgroundColor = AppLightColors.surface,
    tintColor = Color.White.copy(alpha = 0.58f),
    borderColor = AppLightColors.outline.copy(alpha = 0.68f),
    fallbackColor = Color.White.copy(alpha = 0.92f),
    shadowColor = Color(0xFF020617).copy(alpha = 0.16f),
)

private val AppDarkGlassColors = GlassColors(
    backgroundColor = AppDarkColors.surface,
    tintColor = Color(0xFF020617).copy(alpha = 0.50f),
    borderColor = Color.White.copy(alpha = 0.16f),
    fallbackColor = Color(0xFF111827).copy(alpha = 0.92f),
    shadowColor = Color.Black.copy(alpha = 0.45f),
)

val LocalGlassColors = staticCompositionLocalOf { AppLightGlassColors }

@Composable
fun VideoGrabberTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val context = LocalContext.current
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val activity = context.findActivity() ?: return@SideEffect
            WindowCompat.getInsetsController(activity.window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalGlassColors provides if (darkTheme) AppDarkGlassColors else AppLightGlassColors
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) AppDarkColors else AppLightColors,
            content = content
        )
    }
}

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
