package com.videograbber.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.videograbber.app.domain.model.AppIconStyle
import com.videograbber.app.domain.model.AppLanguage
import com.videograbber.app.domain.model.DownloadStatus
import com.videograbber.app.domain.model.DownloadTask
import com.videograbber.app.domain.model.EngineMode
import com.videograbber.app.domain.model.GlassEffectMode
import com.videograbber.app.domain.model.ParseHistoryItem
import com.videograbber.app.domain.model.PreferredQuality
import com.videograbber.app.domain.model.SplashImage
import com.videograbber.app.domain.model.ThemeMode
import com.videograbber.app.domain.model.ThemePreset
import com.videograbber.app.domain.model.WallpaperStyle
import com.videograbber.app.domain.model.VideoCandidate
import com.videograbber.app.domain.model.VideoStreamType
import com.videograbber.app.domain.model.XGifMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
class AppStorageCompatibilityTest {

    private lateinit var context: Context
    private lateinit var prefsName: String

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        prefsName = "videograbber_prefs_v1"
        prefs.edit().clear().commit()
    }

    @After
    fun tearDown() {
        prefs.edit().clear().commit()
    }

    private val prefs
        get() = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    @Test
    fun legacySettingsJsonStillDecodes() {
        prefs.edit().putString(
            "settings",
            """
            {
              "hlsConcurrency": 6,
              "useDesktopUserAgent": false,
              "autoPasteClipboard": true,
              "wifiOnly": true,
              "engineMode": "NATIVE",
              "preferredQuality": "P1080",
              "xGifMode": "MP4_ONLY",
              "themeMode": "DARK",
              "language": "ENGLISH"
            }
            """.trimIndent()
        ).commit()

        val settings = AppStorage(context).loadSettings()

        assertEquals(6, settings.hlsConcurrency)
        assertFalse(settings.useDesktopUserAgent)
        assertTrue(settings.wifiOnly)
        assertEquals(EngineMode.NATIVE, settings.engineMode)
        assertEquals(PreferredQuality.P1080, settings.preferredQuality)
        assertEquals(XGifMode.MP4_ONLY, settings.xGifMode)
        assertEquals(ThemeMode.DARK, settings.themeMode)
        assertEquals(GlassEffectMode.LIQUID, settings.glassEffect)
        assertEquals(ThemePreset.DEFAULT, settings.themePreset)
        assertNull(settings.customLightPrimary)
        assertNull(settings.customLightBackground)
        assertNull(settings.customDarkPrimary)
        assertNull(settings.customDarkBackground)
        assertEquals(AppIconStyle.AURORA, settings.appIconStyle)
        assertEquals(SplashImage.NONE, settings.splashImage)
        assertEquals(WallpaperStyle.NONE, settings.wallpaper)
        assertEquals(AppLanguage.ENGLISH, settings.language)
    }

    @Test
    fun legacyHistoryAndCompletedJsonRemainReadable() {
        prefs.edit()
            .putString(
                "parse_history",
                """
                [{"url":"https://example.com/video","title":"Example","count":2,
                  "platformName":"X","timestamp":123456}]
                """.trimIndent()
            )
            .putString(
                "completed_tasks",
                """
                [{"id":"task-1","fileName":"demo.mp4","downloadedBytes":123,
                  "totalBytes":456,"savedUri":"content://media/demo","savedPath":"/storage/emulated/0/Movies/demo.mp4",
                  "createdAt":10,"finishedAt":20,
                  "candidate":{"id":"candidate-1","url":"https://example.com/demo.mp4",
                    "title":"Demo","qualityLabel":"原始画质","streamType":"MP4",
                    "contentLength":456,"durationSec":5,"referer":"","origin":"",
                    "userAgent":"","useWebCookies":false,"coverUrl":"","sourceTag":"网页解析",
                    "platformName":"X","useYtDlpEngine":false,"ytFormatSelector":"",
                    "convertToGif":false}}]
                """.trimIndent()
            )
            .commit()

        val storage = AppStorage(context)
        val history = storage.loadHistory()
        val completed = storage.loadCompleted()

        assertEquals(1, history.size)
        assertEquals("https://example.com/video", history[0].url)
        assertEquals(2, history[0].count)
        assertEquals("X", history[0].platformName)

        assertEquals(1, completed.size)
        val task = completed[0]
        assertEquals("task-1", task.id)
        assertEquals("demo.mp4", task.fileName)
        assertEquals(DownloadStatus.COMPLETED, task.status)
        assertEquals("content://media/demo", task.savedUri)
        assertNotNull(task.candidate)
        assertEquals("candidate-1", task.candidate.id)
        assertEquals(VideoStreamType.MP4, task.candidate.streamType)
        assertEquals(5, task.candidate.durationSec)
        assertEquals("网页解析", task.candidate.sourceTag)
    }

    @Test
    fun savesKeepExistingPreferenceKeysAndLimits() {
        val storage = AppStorage(context)
        val history = (0 until 30).map { index ->
            ParseHistoryItem(
                url = "https://example.com/$index",
                title = "Item $index",
                count = 1,
                platformName = "X",
                timestamp = index.toLong()
            )
        }
        val completed = (0 until 205).map { index ->
            DownloadTask(
                id = "task-$index",
                candidate = VideoCandidate(
                    url = "https://example.com/$index.mp4",
                    title = "Item $index"
                ),
                fileName = "item-$index.mp4",
                status = DownloadStatus.COMPLETED
            )
        }

        storage.saveHistory(history)
        storage.saveCompleted(completed)

        val rawHistory = prefs.getString("parse_history", null)!!
        val rawCompleted = prefs.getString("completed_tasks", null)!!
        assertEquals(25, org.json.JSONArray(rawHistory).length())
        assertEquals(200, org.json.JSONArray(rawCompleted).length())
    }
}
