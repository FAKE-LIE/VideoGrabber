package com.videograbber.app.domain.repository

import com.videograbber.app.domain.model.AppSettings
import com.videograbber.app.domain.model.DownloadTask
import com.videograbber.app.domain.model.ParseHistoryItem

interface SettingsRepository {
    fun loadSettings(): AppSettings
    fun saveSettings(settings: AppSettings)
}

interface HistoryRepository {
    fun loadHistory(): List<ParseHistoryItem>
    fun saveHistory(history: List<ParseHistoryItem>)
}

interface CompletedDownloadsRepository {
    fun loadCompleted(): List<DownloadTask>
    fun saveCompleted(completed: List<DownloadTask>)
}
