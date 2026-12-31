package com.videograbber.app

import android.app.Application
import com.videograbber.app.download.DownloadEngine

class VideoGrabberApp : Application() {
    override fun onCreate() {
        super.onCreate()
        DownloadEngine.ensureNotificationChannel(this)
    }
}
