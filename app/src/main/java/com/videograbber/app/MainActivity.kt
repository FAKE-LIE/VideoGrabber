package com.videograbber.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.videograbber.app.domain.model.ThemeMode
import com.videograbber.app.i18n.AppLanguageManager
import com.videograbber.app.ui.AppShell
import com.videograbber.app.ui.AppViewModel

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
        applyStartupTheme()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        readShareIntent(intent)

        setContent {
            AppShell()
        }
    }

    private fun applyStartupTheme() {
        val themeMode = (application as VideoGrabberApp)
            .container
            .settingsRepository
            .loadSettings()
            .themeMode
        setTheme(
            when (themeMode) {
                ThemeMode.LIGHT -> R.style.Theme_VideoGrabber_Light
                ThemeMode.DARK -> R.style.Theme_VideoGrabber_Dark
                ThemeMode.SYSTEM -> R.style.Theme_VideoGrabber
            }
        )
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
