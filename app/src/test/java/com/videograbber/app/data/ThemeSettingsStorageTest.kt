package com.videograbber.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.videograbber.app.domain.model.AppIconStyle
import com.videograbber.app.domain.model.AppSettings
import com.videograbber.app.domain.model.SplashImage
import com.videograbber.app.domain.model.ThemePreset
import com.videograbber.app.domain.model.WallpaperStyle
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.Config
import org.junit.Assert.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class ThemeSettingsStorageTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("videograbber_prefs_v1", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("videograbber_prefs_v1", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun customColorsAndThemeOptionsPersist() {
        val settings = AppSettings(
            themePreset = ThemePreset.CUSTOM,
            customLightPrimary = 0xFF112233.toInt(),
            customLightBackground = 0xFF445566.toInt(),
            customDarkPrimary = 0xFF778899.toInt(),
            customDarkBackground = 0xFFAABBCC.toInt(),
            appIconStyle = AppIconStyle.FOREST,
            splashImage = SplashImage.NIGHT_SEA,
            wallpaper = WallpaperStyle.PINE,
        )

        AppStorage(context).saveSettings(settings)
        val reloaded = AppStorage(context).loadSettings()

        assertEquals(ThemePreset.CUSTOM, reloaded.themePreset)
        assertEquals(0xFF112233.toInt(), reloaded.customLightPrimary)
        assertEquals(0xFF445566.toInt(), reloaded.customLightBackground)
        assertEquals(0xFF778899.toInt(), reloaded.customDarkPrimary)
        assertEquals(0xFFAABBCC.toInt(), reloaded.customDarkBackground)
        assertEquals(AppIconStyle.FOREST, reloaded.appIconStyle)
        assertEquals(SplashImage.NIGHT_SEA, reloaded.splashImage)
        assertEquals(WallpaperStyle.PINE, reloaded.wallpaper)
    }
}
