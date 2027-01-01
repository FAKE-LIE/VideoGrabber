package com.videograbber.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.videograbber.app.domain.model.AppLanguage
import com.videograbber.app.domain.model.AppSettings
import com.videograbber.app.data.AppStorage
import com.videograbber.app.domain.model.ThemeMode
import com.videograbber.app.domain.model.GlassEffectMode
import com.videograbber.app.domain.model.YtDlpStatus
import com.videograbber.app.i18n.AppLanguageManager
import com.videograbber.app.i18n.UiText
import com.videograbber.app.i18n.plural
import com.videograbber.app.i18n.platformUiText
import com.videograbber.app.i18n.qualityLabelText
import com.videograbber.app.i18n.resolve
import com.videograbber.app.i18n.sourceTagText
import com.videograbber.app.i18n.text
import com.videograbber.app.ui.MainUiState
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class AppLanguageSwitchTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("videograbber_prefs_v1", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @After
    fun tearDown() {
        Locale.setDefault(Locale.US)
    }

    @Test
    fun defaultLanguageIsSimplifiedChinese() {
        assertEquals(
            AppLanguage.ZH_CN,
            AppStorage(context).loadSettings().language
        )
    }

    @Test
    fun languageSelectionPersistsForANewStorageInstance() {
        AppStorage(context).saveSettings(
            AppSettings(
                hlsConcurrency = 2,
                themeMode = ThemeMode.DARK,
                language = AppLanguage.ENGLISH
            )
        )

        val reloaded = AppStorage(context).loadSettings()

        assertEquals(AppLanguage.ENGLISH, reloaded.language)
        assertEquals(2, reloaded.hlsConcurrency)
        assertEquals(ThemeMode.DARK, reloaded.themeMode)
    }

    @Test
    fun glassEffectSelectionPersistsForANewStorageInstance() {
        AppStorage(context).saveSettings(
            AppSettings(
                glassEffect = GlassEffectMode.FROSTED,
            )
        )

        val reloaded = AppStorage(context).loadSettings()

        assertEquals(GlassEffectMode.FROSTED, reloaded.glassEffect)
    }

    @Test
    fun applicationLanguageContextSwitchesResources() {
        val chinese = AppLanguageManager.applyLanguage(
            context,
            AppLanguage.ZH_CN
        )
        val english = AppLanguageManager.applyLanguage(
            context,
            AppLanguage.ENGLISH
        )

        assertEquals("首页", chinese.getString(R.string.nav_home))
        assertEquals("Home", english.getString(R.string.nav_home))
        assertEquals("设置", chinese.getString(R.string.settings_title))
        assertEquals("Settings", english.getString(R.string.settings_title))
        assertEquals("运行日志", chinese.getString(R.string.settings_logs_entry))
        assertEquals("Runtime Logs", english.getString(R.string.settings_logs_entry))
    }

    @Test
    fun languageRestoredAfterRestartMatchesSavedSelection() {
        AppStorage(context).saveSettings(
            AppSettings(language = AppLanguage.ENGLISH)
        )

        val restored = AppLanguageManager.applyLanguage(
            context,
            AppStorage(context).loadSettings().language
        )

        assertEquals("Home", restored.getString(R.string.nav_home))
        assertEquals("Language", restored.getString(R.string.settings_language_entry))
    }

    @Test
    fun oldBilingualLabelsAreNowSingleLanguage() {
        val chinese = AppLanguageManager.applyLanguage(
            context,
            AppLanguage.ZH_CN
        )
        val english = AppLanguageManager.applyLanguage(
            context,
            AppLanguage.ENGLISH
        )

        val oldPairs = listOf(
            R.string.settings_title,
            R.string.web_sniffer_title,
            R.string.settings_download_section,
            R.string.settings_extraction_section,
            R.string.theme_mode_light
        )

        oldPairs.forEach { id ->
            assertEquals(
                "Chinese resource must not keep an English pair",
                false,
                chinese.getString(id).contains(" / ")
            )
            assertEquals(
                "English resource must not keep a Chinese pair",
                false,
                english.getString(id).contains(" / ")
            )
        }
    }

    @Test
    fun uiTextResolvesNestedMessagesInBothLanguages() {
        val chinese = AppLanguageManager.applyLanguage(
            context,
            AppLanguage.ZH_CN
        )
        val english = AppLanguageManager.applyLanguage(
            context,
            AppLanguage.ENGLISH
        )
        val nested = text(
            R.string.settings_connection_status,
            text(R.string.cookie_need_token_first)
        )

        assertTrue(nested is UiText.Res)
        assertEquals("连接状态：请先保存 Token", nested.resolve(chinese))
        assertEquals(
            "Connection status: Please save a token first",
            nested.resolve(english)
        )
    }

    @Test
    fun pluralResourcesResolveCorrectlyForEnglishAndChinese() {
        val chinese = AppLanguageManager.applyLanguage(
            context,
            AppLanguage.ZH_CN
        )
        val english = AppLanguageManager.applyLanguage(
            context,
            AppLanguage.ENGLISH
        )

        assertEquals(
            "1 thread",
            plural(R.plurals.settings_threads, 1, 1).resolve(english)
        )
        assertEquals(
            "2 threads",
            plural(R.plurals.settings_threads, 2, 2).resolve(english)
        )
        assertEquals(
            "1 线程",
            plural(R.plurals.settings_threads, 1, 1).resolve(chinese)
        )
    }

    @Test
    fun themeLabelsRemainCorrectInBothLanguages() {
        val chinese = AppLanguageManager.applyLanguage(
            context,
            AppLanguage.ZH_CN
        )
        val english = AppLanguageManager.applyLanguage(
            context,
            AppLanguage.ENGLISH
        )

        assertEquals("浅色", chinese.getString(R.string.theme_mode_light))
        assertEquals("Light", english.getString(R.string.theme_mode_light))
        assertEquals("深色", chinese.getString(R.string.theme_mode_dark))
        assertEquals("Dark", english.getString(R.string.theme_mode_dark))
    }

    @Test
    fun moduleMessagesUseTheCurrentLanguage() {
        val chinese = AppLanguageManager.applyLanguage(
            context,
            AppLanguage.ZH_CN
        )
        val english = AppLanguageManager.applyLanguage(
            context,
            AppLanguage.ENGLISH
        )

        val expected = linkedMapOf(
            R.string.settings_cookie_title to (
                "GitHub Cookie 管理" to "GitHub Cookie Management"
                ),
            R.string.settings_ytdlp_update to (
                "在线检查并更新 yt-dlp" to "Check and update yt-dlp"
                ),
            R.string.home_parse_button to (
                "解析原视频 / 动图 / 原图" to "Extract video / GIF / image"
                ),
            R.string.history_title to ("历史记录" to "History"),
            R.string.web_sniffer_title to ("网页嗅探" to "Web Sniffer"),
            R.string.log_category_parse to ("解析" to "Parse"),
            R.string.download_error_media_store_save to (
                "无法完成媒体库文件保存" to "Could not finish saving the MediaStore file"
                )
        )

        expected.forEach { (id, values) ->
            val (zh, en) = values
            assertEquals(zh, chinese.getString(id))
            assertEquals(en, english.getString(id))
        }
    }

    @Test
    fun stateMessagesArePendingUiTextNotTranslatedStrings() {
        val state = MainUiState()
        assertTrue(state.cookieConnectionMessage is UiText.Res)
        assertTrue(YtDlpStatus().message is UiText.Res)
    }

    @Test
    fun dynamicErrorAndLabelMappingsFollowCurrentLanguage() {
        val english = AppLanguageManager.applyLanguage(
            context,
            AppLanguage.ENGLISH
        )

        assertEquals(
            "Extraction failed: No URL extracted. Try Web Sniffer.",
            text(
                R.string.video_parse_failed,
                text(R.string.parse_no_url_default)
            ).resolve(english)
        )
        assertEquals(
            "1080P Ultra HD",
            qualityLabelText("1080P 超清").resolve(english)
        )
        assertEquals(
            "X official API · FFmpeg",
            sourceTagText("X 官方接口 · FFmpeg").resolve(english)
        )
        assertEquals(
            "Bilibili",
            platformUiText("B站").resolve(english)
        )
    }
}
