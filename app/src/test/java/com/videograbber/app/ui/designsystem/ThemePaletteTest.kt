package com.videograbber.app.ui.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.videograbber.app.domain.model.AppSettings
import com.videograbber.app.domain.model.ThemePreset
import com.videograbber.app.domain.model.WallpaperStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePaletteTest {

    @Test
    fun defaultPaletteKeepsCurrentColors() {
        val settings = AppSettings()

        val light = resolveThemePalette(settings, darkTheme = false)
        val dark = resolveThemePalette(settings, darkTheme = true)

        assertEquals(AuroraPalette.LightBackground, light.background)
        assertEquals(AuroraPalette.LightAccent, light.colorScheme.primary)
        assertEquals(AuroraPalette.LightSurface, light.glassColors.backgroundColor)
        assertEquals(AuroraPalette.DarkBackground, dark.background)
        assertEquals(AuroraPalette.DarkAccent, dark.colorScheme.primary)
        assertEquals(AuroraPalette.DarkSurface, dark.glassColors.backgroundColor)
    }

    @Test
    fun customLightAndDarkBackgroundsAreSavedSeparately() {
        val custom = AppSettings(
            themePreset = ThemePreset.CUSTOM,
            customLightPrimary = Color(0xFF12A4D9).toArgb(),
            customLightBackground = Color(0xFFF1E4D5).toArgb(),
            customDarkPrimary = Color(0xFF85D7FF).toArgb(),
            customDarkBackground = Color(0xFF102030).toArgb(),
        )

        val light = resolveThemePalette(custom, darkTheme = false)
        val dark = resolveThemePalette(custom, darkTheme = true)

        assertEquals(Color(0xFFF1E4D5), light.background)
        assertEquals(Color(0xFF12A4D9), light.colorScheme.primary)
        assertEquals(Color(0xFF102030), dark.background)
        assertEquals(Color(0xFF85D7FF), dark.colorScheme.primary)
        assertEquals(light.scrimColor.alpha, 0.72f, 0.005f)
    }

    @Test
    fun customSurfaceIsDerivedFromBackground() {
        val custom = AppSettings(
            themePreset = ThemePreset.CUSTOM,
            customLightPrimary = Color(0xFF7F7F7F).toArgb(),
            customLightBackground = Color(0xFFE8D9C8).toArgb(),
            customDarkPrimary = Color(0xFF7F7F7F).toArgb(),
            customDarkBackground = Color(0xFF20180F).toArgb(),
        )

        val light = resolveThemeSpec(custom, darkTheme = false)
        val dark = resolveThemeSpec(custom, darkTheme = true)

        assertNotEquals(light.background, light.surface)
        assertNotEquals(dark.background, dark.surface)
        assertTrue(light.surface.luminance() > light.background.luminance())
        assertTrue(dark.surface.luminance() > dark.background.luminance())
    }

    @Test
    fun customTextAndButtonsKeepReadableContrast() {
        val custom = AppSettings(
            themePreset = ThemePreset.CUSTOM,
            customLightPrimary = Color(0xFF7F7F7F).toArgb(),
            customLightBackground = Color(0xFFE8D9C8).toArgb(),
            customDarkPrimary = Color(0xFF808080).toArgb(),
            customDarkBackground = Color(0xFF20180F).toArgb(),
        )

        listOf(false, true).forEach { dark ->
            val spec = resolveThemeSpec(custom, darkTheme = dark)
            assertTrue(contrastRatio(spec.text, spec.background) >= 4.5f)
            assertTrue(contrastRatio(spec.text, spec.surface) >= 4.5f)
            assertTrue(contrastRatio(spec.onPrimary, spec.primary) >= 4.5f)
        }
    }

    @Test
    fun wallpaperMakesBackgroundTransparentAndKeepsAReadableTextColor() {
        val settings = AppSettings(wallpaper = WallpaperStyle.AURORA)

        val resolved = resolveThemePalette(settings, darkTheme = false)

        assertEquals(Color.Transparent, resolved.colorScheme.background)
        assertEquals(resolved.scrimColor.alpha, 0.72f, 0.005f)
        assertEquals(
            resolved.colorScheme.onSurfaceVariant,
            resolved.colorScheme.onSurface,
        )
    }

    @Test
    fun builtInPresetColorsStayAsPreviewed() {
        val settings = AppSettings()
        assertEquals(
            Color(0xFFE9F2F2),
            previewThemeSpec(ThemePreset.SEA_SALT, settings, darkTheme = false).background,
        )
        assertEquals(
            Color(0xFF6A45B5),
            previewThemeSpec(ThemePreset.VIOLET, settings, darkTheme = false).primary,
        )
    }
}
