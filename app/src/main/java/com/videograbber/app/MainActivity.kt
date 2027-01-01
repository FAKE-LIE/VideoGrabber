package com.videograbber.app

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import com.videograbber.app.domain.model.AppSettings
import com.videograbber.app.domain.model.SplashImage
import com.videograbber.app.domain.model.ThemeMode
import com.videograbber.app.i18n.AppLanguageManager
import com.videograbber.app.ui.AppShell
import com.videograbber.app.ui.AppViewModel
import com.videograbber.app.ui.designsystem.neutralSplashColor
import com.videograbber.app.ui.designsystem.resolveThemePalette
import androidx.compose.ui.graphics.toArgb

class MainActivity : ComponentActivity() {

    private val appViewModel: AppViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(
            AppLanguageManager.applyLanguage(
                newBase,
                AppLanguageManager.currentLanguage()
            )
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val startupSettings = (application as VideoGrabberApp)
            .container
            .settingsRepository
            .loadSettings()
        applyStartupTheme(startupSettings)
        super.onCreate(savedInstanceState)
        applyStartupWindow(startupSettings)
        enableEdgeToEdge()
        readShareIntent(intent)

        val showLaunchSplash = savedInstanceState == null
        setContent {
            AppShell(showLaunchSplash = showLaunchSplash)
        }
    }

    private fun applyStartupTheme(settings: AppSettings) {
        setTheme(
            when (settings.themeMode) {
                ThemeMode.LIGHT -> R.style.Theme_VideoGrabber_Light
                ThemeMode.DARK -> R.style.Theme_VideoGrabber_Dark
                ThemeMode.SYSTEM -> R.style.Theme_VideoGrabber
            }
        )
    }

    private fun applyStartupWindow(settings: AppSettings) {
        val darkTheme = when (settings.themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> {
                (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
            }
        }
        val startupColor = if (settings.splashImage != SplashImage.NONE) {
            neutralSplashColor(darkTheme).toArgb()
        } else {
            resolveThemePalette(settings, darkTheme).background.toArgb()
        }
        val lightSystemBars = AndroidColor.luminance(startupColor) > 0.5f
        window.setBackgroundDrawable(ColorDrawable(startupColor))
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = lightSystemBars
            isAppearanceLightNavigationBars = lightSystemBars
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readShareIntent(intent)
    }

    private fun readShareIntent(intent: Intent?) {
        if (
            intent?.action == Intent.ACTION_SEND &&
            intent.type?.startsWith("text/") == true
        ) {
            appViewModel.onShareText(intent.getStringExtra(Intent.EXTRA_TEXT))
        }
    }
}
