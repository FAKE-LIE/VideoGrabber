package com.videograbber.app.data.repository

import android.content.Context
import com.videograbber.app.data.AppStorage
import com.videograbber.app.domain.model.AppSettings
import com.videograbber.app.domain.model.DownloadTask
import com.videograbber.app.domain.model.ParseHistoryItem
import com.videograbber.app.domain.repository.CompletedDownloadsRepository
import com.videograbber.app.domain.repository.HistoryRepository
import com.videograbber.app.domain.repository.SettingsRepository

class PreferencesAppDataRepository(context: Context) :
    SettingsRepository,
    HistoryRepository,
    CompletedDownloadsRepository {

    private val storage = AppStorage(context.applicationContext)

    override fun loadSettings(): AppSettings = storage.loadSettings()

    override fun saveSettings(settings: AppSettings) {
        storage.saveSettings(settings)
    }

    override fun loadHistory(): List<ParseHistoryItem> = storage.loadHistory()

    override fun saveHistory(history: List<ParseHistoryItem>) {
        storage.saveHistory(history)
    }

    override fun loadCompleted(): List<DownloadTask> = storage.loadCompleted()

    override fun saveCompleted(completed: List<DownloadTask>) {
        storage.saveCompleted(completed)
    }
}
