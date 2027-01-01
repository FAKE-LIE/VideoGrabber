package com.videograbber.app

import android.app.Application
import com.videograbber.app.download.DownloadEngine
import com.videograbber.app.i18n.AppLanguageManager

class VideoGrabberApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        AppLanguageManager.setCurrentLanguage(
            container.settingsRepository.loadSettings().language
        )
        DownloadEngine.ensureNotificationChannel(this)
    }
}
