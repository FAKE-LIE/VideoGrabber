package com.videograbber.app.ui.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.videograbber.app.domain.model.AppSettings
import com.videograbber.app.domain.model.ThemePreset
import java.util.Locale
import kotlin.math.pow

internal data class ThemeColorSpec(
    val background: Color,
    val surface: Color,
    val inner: Color,
    val primary: Color,
    val onPrimary: Color,
    val text: Color,
    val textSecondary: Color,
)

internal data class ResolvedThemePalette(
    val colorScheme: ColorScheme,
    val glassColors: GlassColors,
    val background: Color,
    val scrimColor: Color,
    val wallpaperActive: Boolean,
)

private val DefaultLightSpec = ThemeColorSpec(
    background = AuroraPalette.LightBackground,
    surface = AuroraPalette.LightSurface,
    inner = AuroraPalette.LightInner,
    primary = AuroraPalette.LightAccent,
    onPrimary = Color.White,
    text = AuroraPalette.LightText,
    textSecondary = AuroraPalette.LightTextSecondary,
)

private val DefaultDarkSpec = ThemeColorSpec(
    background = AuroraPalette.DarkBackground,
    surface = AuroraPalette.DarkSurface,
    inner = AuroraPalette.DarkInner,
    primary = AuroraPalette.DarkAccent,
    onPrimary = AuroraPalette.DarkBackground,
    text = AuroraPalette.DarkText,
    textSecondary = AuroraPalette.DarkTextSecondary,
)

private val SeaSaltLightSpec = ThemeColorSpec(
    background = Color(0xFFE9F2F2),
    surface = Color(0xFFF8FDFD),
    inner = Color(0xFFE2EDED),
    primary = Color(0xFF0F7F8F),
    onPrimary = Color.White,
    text = Color(0xFF142021),
    textSecondary = Color(0xFF536466),
)

private val SeaSaltDarkSpec = ThemeColorSpec(
    background = Color(0xFF0D1719),
    surface = Color(0xFF172528),
    inner = Color(0xFF203135),
    primary = Color(0xFF7DDCE6),
    onPrimary = Color(0xFF0D1719),
    text = Color(0xFFE8F5F6),
    textSecondary = Color(0xFF9DB8BB),
)

private val PineLightSpec = ThemeColorSpec(
    background = Color(0xFFECF2E9),
    surface = Color(0xFFFAFDF8),
    inner = Color(0xFFE5EFE1),
    primary = Color(0xFF2C7A4B),
    onPrimary = Color.White,
    text = Color(0xFF172019),
    textSecondary = Color(0xFF5A6A5D),
)

private val PineDarkSpec = ThemeColorSpec(
    background = Color(0xFF101711),
    surface = Color(0xFF1B251D),
    inner = Color(0xFF263329),
    primary = Color(0xFF8AD8A7),
    onPrimary = Color(0xFF101711),
    text = Color(0xFFE9F4EB),
    textSecondary = Color(0xFFA4B7A8),
)

private val SunsetLightSpec = ThemeColorSpec(
    background = Color(0xFFF4EEE7),
    surface = Color(0xFFFFFBF5),
    inner = Color(0xFFF0E7DE),
    primary = Color(0xFFB45A1E),
    onPrimary = Color.White,
    text = Color(0xFF211813),
    textSecondary = Color(0xFF6D5A4C),
)

private val SunsetDarkSpec = ThemeColorSpec(
    background = Color(0xFF191310),
    surface = Color(0xFF261D18),
    inner = Color(0xFF33271F),
    primary = Color(0xFFFFB27D),
    onPrimary = Color(0xFF191310),
    text = Color(0xFFF7EEE8),
    textSecondary = Color(0xFFC0AA9B),
)

private val VioletLightSpec = ThemeColorSpec(
    background = Color(0xFFF0EDF6),
    surface = Color(0xFFFCFAFF),
    inner = Color(0xFFEAE5F2),
    primary = Color(0xFF6A45B5),
    onPrimary = Color.White,
    text = Color(0xFF1A1622),
    textSecondary = Color(0xFF625A70),
)

private val VioletDarkSpec = ThemeColorSpec(
    background = Color(0xFF15111D),
    surface = Color(0xFF221C2D),
    inner = Color(0xFF2D263A),
    primary = Color(0xFFCDB4FF),
    onPrimary = Color(0xFF15111D),
    text = Color(0xFFF2ECF9),
    textSecondary = Color(0xFFB4A9C5),
)

internal fun neutralSplashColor(darkTheme: Boolean): Color {
    return if (darkTheme) AuroraPalette.DarkBackground else AuroraPalette.LightBackground
}

internal fun previewThemeSpec(
    preset: ThemePreset,
    settings: AppSettings,
    darkTheme: Boolean,
): ThemeColorSpec {
    return when (preset) {
        ThemePreset.DEFAULT -> if (darkTheme) DefaultDarkSpec else DefaultLightSpec
        ThemePreset.SEA_SALT -> if (darkTheme) SeaSaltDarkSpec else SeaSaltLightSpec
        ThemePreset.PINE -> if (darkTheme) PineDarkSpec else PineLightSpec
        ThemePreset.SUNSET -> if (darkTheme) SunsetDarkSpec else SunsetLightSpec
        ThemePreset.VIOLET -> if (darkTheme) VioletDarkSpec else VioletLightSpec
        ThemePreset.CUSTOM -> customSpec(settings, darkTheme)
    }
}

internal fun resolveThemeSpec(
    settings: AppSettings,
    darkTheme: Boolean,
): ThemeColorSpec {
    return previewThemeSpec(settings.themePreset, settings, darkTheme)
}

internal fun resolveThemePalette(
    settings: AppSettings,
    darkTheme: Boolean,
    wallpaperActive: Boolean = settings.wallpaper != com.videograbber.app.domain.model.WallpaperStyle.NONE,
): ResolvedThemePalette {
    val spec = resolveThemeSpec(settings, darkTheme)
    val defaultPreset = settings.themePreset == ThemePreset.DEFAULT
    val baseScheme = if (defaultPreset) {
        if (darkTheme) AppDarkColors else AppLightColors
    } else {
        buildColorScheme(spec, darkTheme)
    }
    val scheme = if (wallpaperActive) {
        baseScheme.copy(
            background = Color.Transparent,
            onBackground = spec.text,
            onSurfaceVariant = spec.text,
        )
    } else {
        baseScheme
    }
    val glassColors = if (defaultPreset) {
        if (darkTheme) AppDarkGlassColors else AppLightGlassColors
    } else {
        buildGlassColors(spec, darkTheme)
    }
    return ResolvedThemePalette(
        colorScheme = scheme,
        glassColors = glassColors,
        background = spec.background,
        scrimColor = spec.background.copy(alpha = 0.72f),
        wallpaperActive = wallpaperActive,
    )
}

private fun customSpec(settings: AppSettings, darkTheme: Boolean): ThemeColorSpec {
    val fallback = if (darkTheme) DefaultDarkSpec else DefaultLightSpec
    val primaryArgb = if (darkTheme) {
        settings.customDarkPrimary
    } else {
        settings.customLightPrimary
    }
    val backgroundArgb = if (darkTheme) {
        settings.customDarkBackground
    } else {
        settings.customLightBackground
    }
    val primary = primaryArgb?.let(::Color) ?: fallback.primary
    val background = backgroundArgb?.let(::Color) ?: fallback.background
    return deriveCustomSpec(primary, background, darkTheme)
}

internal fun deriveCustomSpec(
    primary: Color,
    background: Color,
    darkTheme: Boolean,
): ThemeColorSpec {
    val surface = lerp(background, Color.White, if (darkTheme) 0.08f else 0.55f)
    val inner = lerp(background, Color.White, if (darkTheme) 0.14f else 0.22f)
    val text = chooseReadableForeground(listOf(background, surface))
    val secondary = ensureContrast(
        foreground = lerp(text, surface, 0.32f),
        backgrounds = listOf(background, surface),
        minContrast = 4.5f,
    )
    val onPrimary = ensureContrast(
        foreground = chooseReadableForeground(listOf(primary)),
        backgrounds = listOf(primary),
        minContrast = 4.5f,
    )
    return ThemeColorSpec(
        background = background,
        surface = surface,
        inner = inner,
        primary = primary,
        onPrimary = onPrimary,
        text = text,
        textSecondary = secondary,
    )
}

private fun buildColorScheme(spec: ThemeColorSpec, dark: Boolean): ColorScheme {
    val primaryContainer = lerp(spec.primary, spec.surface, if (dark) 0.76f else 0.82f)
    val onPrimaryContainer = chooseReadableForeground(listOf(primaryContainer))
    val secondary = lerp(spec.primary, spec.text, if (dark) 0.55f else 0.35f)
    val onSecondary = chooseReadableForeground(listOf(secondary))
    val tertiary = lerp(spec.primary, spec.surface, 0.52f)
    val onTertiary = chooseReadableForeground(listOf(tertiary))
    val outline = lerp(spec.surface, spec.textSecondary, 0.42f)
    val outlineVariant = lerp(spec.surface, spec.textSecondary, 0.22f)
    val error = if (dark) Color(0xFFFFB4AB) else Color(0xFFB3261E)
    val onError = if (dark) Color(0xFF690005) else Color.White
    val errorContainer = if (dark) Color(0xFF93000A) else Color(0xFFF9DEDC)
    val onErrorContainer = if (dark) Color(0xFFFFDAD6) else Color(0xFF410E0B)
    val lowest = if (dark) {
        lerp(spec.background, Color.Black, 0.35f)
    } else {
        lerp(spec.surface, Color.White, 0.55f)
    }
    val low = if (dark) {
        lerp(spec.background, spec.surface, 0.55f)
    } else {
        spec.surface
    }
    val high = if (dark) spec.inner else lerp(spec.inner, spec.surface, 0.25f)
    val highest = if (dark) lerp(spec.inner, spec.text, 0.15f) else spec.inner
    val dim = if (dark) spec.background else lerp(spec.background, spec.text, 0.10f)
    val bright = if (dark) lerp(spec.inner, spec.text, 0.20f) else lerp(spec.surface, Color.White, 0.70f)

    return if (dark) {
        darkColorScheme(
            primary = spec.primary,
            onPrimary = spec.onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            inversePrimary = spec.primary,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = spec.inner,
            onSecondaryContainer = spec.text,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = spec.inner,
            onTertiaryContainer = spec.text,
            background = spec.background,
            onBackground = spec.text,
            surface = spec.surface,
            onSurface = spec.text,
            surfaceVariant = spec.inner,
            onSurfaceVariant = spec.textSecondary,
            surfaceTint = spec.primary,
            inverseSurface = spec.text,
            inverseOnSurface = spec.inner,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            outline = outline,
            outlineVariant = outlineVariant,
            scrim = Color.Black,
            surfaceBright = bright,
            surfaceDim = dim,
            surfaceContainer = spec.surface,
            surfaceContainerHigh = high,
            surfaceContainerHighest = highest,
            surfaceContainerLow = low,
            surfaceContainerLowest = lowest,
        )
    } else {
        lightColorScheme(
            primary = spec.primary,
            onPrimary = spec.onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            inversePrimary = spec.primary,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = spec.inner,
            onSecondaryContainer = spec.text,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = spec.inner,
            onTertiaryContainer = spec.text,
            background = spec.background,
            onBackground = spec.text,
            surface = spec.surface,
            onSurface = spec.text,
            surfaceVariant = spec.inner,
            onSurfaceVariant = spec.textSecondary,
            surfaceTint = spec.primary,
            inverseSurface = spec.text,
            inverseOnSurface = spec.inner,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            outline = outline,
            outlineVariant = outlineVariant,
            scrim = Color.Black,
            surfaceBright = bright,
            surfaceDim = dim,
            surfaceContainer = spec.surface,
            surfaceContainerHigh = high,
            surfaceContainerHighest = highest,
            surfaceContainerLow = low,
            surfaceContainerLowest = lowest,
        )
    }
}

private fun buildGlassColors(spec: ThemeColorSpec, dark: Boolean): GlassColors = GlassColors(
    backgroundColor = spec.surface,
    tintColor = Color.White.copy(alpha = if (dark) 0.04f else 0.35f),
    borderColor = Color.Transparent,
    fallbackColor = spec.surface.copy(alpha = 0.96f),
    shadowColor = if (dark) {
        Color.Black.copy(alpha = 0.45f)
    } else {
        spec.background.copy(alpha = 0.12f)
    },
    highlightColor = Color.White.copy(alpha = if (dark) 0.22f else 0.55f),
)

private fun chooseReadableForeground(backgrounds: List<Color>): Color {
    val dark = Color(0xFF111114)
    val light = Color(0xFFF7F5F8)
    val darkScore = backgrounds.minOf { contrastRatio(dark, it) }
    val lightScore = backgrounds.minOf { contrastRatio(light, it) }
    return if (darkScore >= lightScore) dark else light
}

private fun ensureContrast(
    foreground: Color,
    backgrounds: List<Color>,
    minContrast: Float,
): Color {
    if (backgrounds.minOf { contrastRatio(foreground, it) } >= minContrast) {
        return foreground
    }
    val dark = Color(0xFF111114)
    val light = Color(0xFFF7F5F8)
    val target = if (
        backgrounds.minOf { contrastRatio(dark, it) } >=
        backgrounds.minOf { contrastRatio(light, it) }
    ) {
        dark
    } else {
        light
    }
    for (step in 1..20) {
        val candidate = lerp(foreground, target, step / 20f)
        if (backgrounds.minOf { contrastRatio(candidate, it) } >= minContrast) {
            return candidate
        }
    }
    return target
}

internal fun contrastRatio(a: Color, b: Color): Float {
    val l1 = relativeLuminance(a)
    val l2 = relativeLuminance(b)
    val lighter = maxOf(l1, l2)
    val darker = minOf(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

private fun relativeLuminance(color: Color): Float {
    fun channel(value: Float): Float {
        return if (value <= 0.04045f) {
            value / 12.92f
        } else {
            ((value + 0.055f) / 1.055f).pow(2.4f)
        }
    }
    return 0.2126f * channel(color.red) +
        0.7152f * channel(color.green) +
        0.0722f * channel(color.blue)
}

internal fun colorHex(argb: Int): String =
    String.format(Locale.US, "#%06X", argb and 0xFFFFFF)
