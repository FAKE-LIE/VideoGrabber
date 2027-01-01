package com.videograbber.app

import android.app.Application
import com.videograbber.app.download.DownloadEngine
import com.videograbber.app.i18n.AppLanguageManager

class VideoGrabberApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        val settings = container.settingsRepository.loadSettings()
        AppLanguageManager.setCurrentLanguage(
            settings.language
        )
        AppIconManager.apply(this, settings.appIconStyle)
        DownloadEngine.ensureNotificationChannel(this)
    }
}
