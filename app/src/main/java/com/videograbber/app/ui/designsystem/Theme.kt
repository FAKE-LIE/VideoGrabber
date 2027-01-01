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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.videograbber.app.domain.model.ThemeMode

// Aurora icon palette. The icon gradient keeps the original #4F6BFF stop;
// light-mode interactive primary uses the slightly darker #4360F0.
val AuroraCyan = Color(0xFF22B8F0)
val AuroraBlue = Color(0xFF4F6BFF)
val AuroraViolet = Color(0xFF8B5CF6)
val AuroraPink = Color(0xFFEC4899)
private val AuroraLightPrimary = Color(0xFF4360F0)
private val AuroraLightBackground = Color(0xFFF7F8FC)
private val AuroraDarkBackground = Color(0xFF0E1016)

private val AppDarkColors = darkColorScheme(
    primary = AuroraViolet,
    onPrimary = Color(0xFF0B0E16),
    primaryContainer = Color(0xFF36216A),
    onPrimaryContainer = Color(0xFFE9E1FF),
    secondary = AuroraCyan,
    onSecondary = Color(0xFF0B0E16),
    secondaryContainer = Color(0xFF0B3446),
    onSecondaryContainer = Color(0xFFB8EEFF),
    tertiary = AuroraBlue,
    onTertiary = Color(0xFF0B0E16),
    tertiaryContainer = Color(0xFF243084),
    onTertiaryContainer = Color(0xFFDDE3FF),
    error = AuroraPink,
    onError = Color(0xFF0B0E16),
    errorContainer = Color(0xFF4A0D2E),
    onErrorContainer = Color(0xFFFFD4E6),
    background = AuroraDarkBackground,
    onBackground = Color(0xFFF3F6FC),
    surface = Color(0xFF151A24),
    onSurface = Color(0xFFF3F6FC),
    surfaceVariant = Color(0xFF1E2534),
    onSurfaceVariant = Color(0xFFAEB9D0),
    outline = Color(0xFF3A4661),
    surfaceContainerLowest = Color(0xFF080A0F),
    surfaceContainerLow = Color(0xFF10141C),
    surfaceContainer = Color(0xFF151A24),
    surfaceContainerHigh = Color(0xFF1E2534),
    surfaceContainerHighest = Color(0xFF293245),
    surfaceDim = Color(0xFF0E1016),
    surfaceBright = Color(0xFF303A50),
    inverseSurface = Color(0xFFF3F6FC),
    inverseOnSurface = Color(0xFF151A24)
)

private val AppLightColors = lightColorScheme(
    primary = AuroraLightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E8FF),
    onPrimaryContainer = Color(0xFF15215D),
    secondary = AuroraCyan,
    onSecondary = Color(0xFF052A37),
    secondaryContainer = Color(0xFFD9F5FF),
    onSecondaryContainer = Color(0xFF063B4C),
    tertiary = AuroraViolet,
    onTertiary = Color(0xFF0B0E16),
    tertiaryContainer = Color(0xFFEDE7FF),
    onTertiaryContainer = Color(0xFF3D1D79),
    error = AuroraPink,
    onError = Color(0xFF32051B),
    errorContainer = Color(0xFFFCE0EF),
    onErrorContainer = Color(0xFF7A1247),
    background = AuroraLightBackground,
    onBackground = Color(0xFF121728),
    surface = Color.White,
    onSurface = Color(0xFF121728),
    surfaceVariant = Color(0xFFEEF2FA),
    onSurfaceVariant = Color(0xFF4E5A73),
    outline = Color(0xFFC8D2E6),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFCFF),
    surfaceContainer = Color(0xFFF1F4FA),
    surfaceContainerHigh = Color(0xFFE7ECF6),
    surfaceContainerHighest = Color(0xFFDCE3F0),
    surfaceDim = Color(0xFFE5EAF4),
    surfaceBright = Color.White,
    inverseSurface = Color(0xFF1B2030),
    inverseOnSurface = AuroraLightBackground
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
    fallbackColor = AuroraLightBackground.copy(alpha = 0.92f),
    shadowColor = AuroraDarkBackground.copy(alpha = 0.16f),
)

private val AppDarkGlassColors = GlassColors(
    backgroundColor = AppDarkColors.surface,
    tintColor = AuroraDarkBackground.copy(alpha = 0.50f),
    borderColor = Color.White.copy(alpha = 0.16f),
    fallbackColor = AppDarkColors.surface.copy(alpha = 0.92f),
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
