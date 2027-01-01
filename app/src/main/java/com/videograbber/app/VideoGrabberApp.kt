package com.videograbber.app

import android.app.Application
import com.videograbber.app.data.AppStorage
import com.videograbber.app.download.DownloadEngine
import com.videograbber.app.i18n.AppLanguageManager

class VideoGrabberApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLanguageManager.setCurrentLanguage(
            AppStorage(this).loadSettings().language
        )
        DownloadEngine.ensureNotificationChannel(this)
    }
}
