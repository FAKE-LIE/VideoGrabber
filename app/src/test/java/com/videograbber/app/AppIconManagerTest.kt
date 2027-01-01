package com.videograbber.app

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.videograbber.app.data.AppStorage
import com.videograbber.app.domain.model.AppIconStyle
import com.videograbber.app.domain.model.AppSettings
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class AppIconManagerTest {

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
    fun onlySelectedLauncherAliasIsEnabled() {
        AppIconStyle.entries.forEach { style ->
            AppIconManager.apply(context, style)
            val enabled = AppIconStyle.entries.filter { candidate ->
                context.packageManager.getComponentEnabledSetting(
                    AppIconManager.componentName(context.packageName, candidate)
                ) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            }
            assertEquals(listOf(style), enabled)
        }
    }

    @Test
    fun packageReplacedRestoresPersistedIcon() {
        AppStorage(context).saveSettings(
            AppSettings(appIconStyle = AppIconStyle.FOREST)
        )
        AppIconManager.apply(context, AppIconStyle.AURORA)

        AppIconUpdateReceiver().onReceive(
            context,
            Intent(Intent.ACTION_MY_PACKAGE_REPLACED),
        )

        val enabled = AppIconStyle.entries.filter { candidate ->
            context.packageManager.getComponentEnabledSetting(
                AppIconManager.componentName(context.packageName, candidate)
            ) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        }
        assertEquals(listOf(AppIconStyle.FOREST), enabled)
    }
}
