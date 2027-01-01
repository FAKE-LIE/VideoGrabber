package com.videograbber.app

import android.content.Context
import com.videograbber.app.data.repository.PreferencesAppDataRepository
import com.videograbber.app.domain.repository.CompletedDownloadsRepository
import com.videograbber.app.domain.repository.HistoryRepository
import com.videograbber.app.domain.repository.SettingsRepository

class AppContainer(context: Context) {

    private val preferences = PreferencesAppDataRepository(context.applicationContext)

    val settingsRepository: SettingsRepository = preferences
    val historyRepository: HistoryRepository = preferences
    val completedDownloadsRepository: CompletedDownloadsRepository = preferences
}
