package com.videograbber.app.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.videograbber.app.data.AppStorage
import com.videograbber.app.domain.model.AppLanguage
import com.videograbber.app.domain.model.AppSettings
import com.videograbber.app.domain.model.DownloadStatus
import com.videograbber.app.domain.model.DownloadTask
import com.videograbber.app.domain.model.ParseHistoryItem
import com.videograbber.app.domain.model.ThemeMode
import com.videograbber.app.domain.model.VideoCandidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class PreferencesAppDataRepositoryTest {

    private lateinit var context: Context
    private lateinit var repository: PreferencesAppDataRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("videograbber_prefs_v1", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        repository = PreferencesAppDataRepository(context)
    }

    @Test
    fun settingsRoundTripStillUsesLegacyPreferenceStore() {
        val settings = AppSettings(
            hlsConcurrency = 6,
            themeMode = ThemeMode.DARK,
            language = AppLanguage.ENGLISH
        )

        repository.saveSettings(settings)

        assertEquals(
            settings,
            AppStorage(context).loadSettings()
        )
        assertEquals(
            settings,
            repository.loadSettings()
        )
    }

    @Test
    fun historyAndCompletedRoundTripStillUseLegacyKeys() {
        repository.saveHistory(
            listOf(
                ParseHistoryItem(
                    url = "https://example.com/video",
                    title = "Example",
                    count = 2,
                    platformName = "X",
                    timestamp = 123L
                )
            )
        )
        repository.saveCompleted(
            listOf(
                DownloadTask(
                    candidate = VideoCandidate(
                        url = "https://example.com/video.mp4",
                        title = "Video"
                    ),
                    fileName = "video.mp4",
                    status = DownloadStatus.COMPLETED
                )
            )
        )

        val prefs = context.getSharedPreferences(
            "videograbber_prefs_v1",
            Context.MODE_PRIVATE
        )
        assertTrue(prefs.contains("parse_history"))
        assertTrue(prefs.contains("completed_tasks"))
        assertEquals(1, repository.loadHistory().size)
        assertEquals(1, repository.loadCompleted().size)
    }
}
