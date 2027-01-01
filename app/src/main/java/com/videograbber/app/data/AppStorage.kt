package com.videograbber.app.data

import android.content.Context
import com.videograbber.app.domain.model.AppLanguage
import com.videograbber.app.domain.model.AppSettings
import com.videograbber.app.domain.model.AppIconStyle
import com.videograbber.app.domain.model.DownloadStatus
import com.videograbber.app.domain.model.DownloadTask
import com.videograbber.app.domain.model.EngineMode
import com.videograbber.app.domain.model.GlassEffectMode
import com.videograbber.app.domain.model.ParseHistoryItem
import com.videograbber.app.domain.model.PreferredQuality
import com.videograbber.app.domain.model.SplashImage
import com.videograbber.app.domain.model.ThemePreset
import com.videograbber.app.domain.model.ThemeMode
import com.videograbber.app.domain.model.VideoCandidate
import com.videograbber.app.domain.model.VideoStreamType
import com.videograbber.app.domain.model.WallpaperStyle
import com.videograbber.app.domain.model.XGifMode
import org.json.JSONArray
import org.json.JSONObject

class AppStorage(context: Context) {
    private val prefs = context.getSharedPreferences("videograbber_prefs_v1", Context.MODE_PRIVATE)

    fun loadCompleted(): List<DownloadTask> {
        val raw = prefs.getString(KEY_COMPLETED, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val c = o.getJSONObject("candidate")
                    add(
                        DownloadTask(
                            id = o.optString("id"),
                            candidate = VideoCandidate(
                                id = c.optString("id"),
                                url = c.optString("url"),
                                title = c.optString("title"),
                                qualityLabel = c.optString("qualityLabel", "原始画质"),
                                streamType = runCatching {
                                    VideoStreamType.valueOf(c.optString("streamType", "MP4"))
                                }.getOrDefault(VideoStreamType.MP4),
                                contentLength = c.optLong("contentLength", -1L),
                                durationSec = c.optInt("durationSec", 0),
                                referer = c.optString("referer"),
                                origin = c.optString("origin"),
                                userAgent = c.optString("userAgent"),
                                useWebCookies = c.optBoolean("useWebCookies"),
                                coverUrl = c.optString("coverUrl"),
                                sourceTag = c.optString("sourceTag"),
                                platformName = c.optString("platformName"),
                                useYtDlpEngine = c.optBoolean("useYtDlpEngine", false),
                                ytFormatSelector = c.optString("ytFormatSelector"),
                                convertToGif = c.optBoolean("convertToGif", false)
                            ),
                            fileName = o.optString("fileName"),
                            status = DownloadStatus.COMPLETED,
                            downloadedBytes = o.optLong("downloadedBytes", 0L),
                            totalBytes = o.optLong("totalBytes", -1L),
                            savedUri = o.optString("savedUri"),
                            savedPath = o.optString("savedPath"),
                            usedFallback = o.optBoolean("usedFallback", false),
                            livePhotoSplit = o.optBoolean("livePhotoSplit", false),
                            secondaryFileName = o.optString("secondaryFileName"),
                            secondarySavedUri = o.optString("secondarySavedUri"),
                            secondarySavedPath = o.optString("secondarySavedPath"),
                            secondaryMimeType = o.optString("secondaryMimeType"),
                            createdAt = o.optLong("createdAt"),
                            finishedAt = o.optLong("finishedAt")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCompleted(list: List<DownloadTask>) {
        val arr = JSONArray()
        list.take(200).forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("fileName", t.fileName)
                put("downloadedBytes", t.downloadedBytes)
                put("totalBytes", t.totalBytes)
                put("savedUri", t.savedUri)
                put("savedPath", t.savedPath)
                put("usedFallback", t.usedFallback)
                put("livePhotoSplit", t.livePhotoSplit)
                put("secondaryFileName", t.secondaryFileName)
                put("secondarySavedUri", t.secondarySavedUri)
                put("secondarySavedPath", t.secondarySavedPath)
                put("secondaryMimeType", t.secondaryMimeType)
                put("createdAt", t.createdAt)
                put("finishedAt", t.finishedAt)
                put("candidate", JSONObject().apply {
                    put("id", t.candidate.id)
                    put("url", t.candidate.url)
                    put("title", t.candidate.title)
                    put("qualityLabel", t.candidate.qualityLabel)
                    put("streamType", t.candidate.streamType.name)
                    put("contentLength", t.candidate.contentLength)
                    put("durationSec", t.candidate.durationSec)
                    put("referer", t.candidate.referer)
                    put("origin", t.candidate.origin)
                    put("userAgent", t.candidate.userAgent)
                    put("useWebCookies", t.candidate.useWebCookies)
                    put("coverUrl", t.candidate.coverUrl)
                    put("sourceTag", t.candidate.sourceTag)
                    put("platformName", t.candidate.platformName)
                    put("useYtDlpEngine", t.candidate.useYtDlpEngine)
                    put("ytFormatSelector", t.candidate.ytFormatSelector)
                    put("convertToGif", t.candidate.convertToGif)
                })
            })
        }
        prefs.edit().putString(KEY_COMPLETED, arr.toString()).apply()
    }

    fun loadHistory(): List<ParseHistoryItem> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        ParseHistoryItem(
                            url = o.optString("url"),
                            title = o.optString("title"),
                            count = o.optInt("count", 0),
                            platformName = o.optString("platformName"),
                            timestamp = o.optLong("timestamp")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveHistory(list: List<ParseHistoryItem>) {
        val arr = JSONArray()
        list.take(25).forEach { item ->
            arr.put(JSONObject().apply {
                put("url", item.url)
                put("title", item.title)
                put("count", item.count)
                put("platformName", item.platformName)
                put("timestamp", item.timestamp)
            })
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    fun loadSettings(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return AppSettings()
        return runCatching {
            val o = JSONObject(raw)
            AppSettings(
                hlsConcurrency = o.optInt("hlsConcurrency", 4).coerceIn(1, 8),
                useDesktopUserAgent = o.optBoolean("useDesktopUserAgent", true),
                autoPasteClipboard = o.optBoolean("autoPasteClipboard", true),
                wifiOnly = o.optBoolean("wifiOnly", false),
                engineMode = runCatching {
                    EngineMode.valueOf(o.optString("engineMode", EngineMode.AUTO.name))
                }.getOrDefault(EngineMode.AUTO),
                preferredQuality = runCatching {
                    PreferredQuality.valueOf(o.optString("preferredQuality", PreferredQuality.BEST.name))
                }.getOrDefault(PreferredQuality.BEST),
                xGifMode = runCatching {
                    XGifMode.valueOf(o.optString("xGifMode", XGifMode.BOTH.name))
                }.getOrDefault(XGifMode.BOTH),
                themeMode = runCatching {
                    ThemeMode.valueOf(o.optString("themeMode", ThemeMode.SYSTEM.name))
                }.getOrDefault(ThemeMode.SYSTEM),
                themePreset = runCatching {
                    ThemePreset.valueOf(
                        o.optString("themePreset", ThemePreset.DEFAULT.name)
                    )
                }.getOrDefault(ThemePreset.DEFAULT),
                customLightPrimary = if (o.has("customLightPrimary")) {
                    o.optInt("customLightPrimary")
                } else {
                    null
                },
                customLightBackground = if (o.has("customLightBackground")) {
                    o.optInt("customLightBackground")
                } else {
                    null
                },
                customDarkPrimary = if (o.has("customDarkPrimary")) {
                    o.optInt("customDarkPrimary")
                } else {
                    null
                },
                customDarkBackground = if (o.has("customDarkBackground")) {
                    o.optInt("customDarkBackground")
                } else {
                    null
                },
                glassEffect = runCatching {
                    GlassEffectMode.valueOf(
                        o.optString("glassEffect", GlassEffectMode.LIQUID.name)
                    )
                }.getOrDefault(GlassEffectMode.LIQUID),
                appIconStyle = runCatching {
                    AppIconStyle.valueOf(
                        o.optString("appIconStyle", AppIconStyle.AURORA.name)
                    )
                }.getOrDefault(AppIconStyle.AURORA),
                splashImage = runCatching {
                    SplashImage.valueOf(
                        o.optString("splashImage", SplashImage.NONE.name)
                    )
                }.getOrDefault(SplashImage.NONE),
                wallpaper = runCatching {
                    WallpaperStyle.valueOf(
                        o.optString("wallpaper", WallpaperStyle.NONE.name)
                    )
                }.getOrDefault(WallpaperStyle.NONE),
                language = runCatching {
                    AppLanguage.valueOf(o.optString("language", AppLanguage.ZH_CN.name))
                }.getOrDefault(AppLanguage.ZH_CN)
            )
        }.getOrDefault(AppSettings())
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit().putString(
            KEY_SETTINGS,
            JSONObject().apply {
                put("hlsConcurrency", settings.hlsConcurrency)
                put("useDesktopUserAgent", settings.useDesktopUserAgent)
                put("autoPasteClipboard", settings.autoPasteClipboard)
                put("wifiOnly", settings.wifiOnly)
                put("engineMode", settings.engineMode.name)
                put("preferredQuality", settings.preferredQuality.name)
                put("xGifMode", settings.xGifMode.name)
                put("themeMode", settings.themeMode.name)
                put("themePreset", settings.themePreset.name)
                settings.customLightPrimary?.let { put("customLightPrimary", it) }
                settings.customLightBackground?.let { put("customLightBackground", it) }
                settings.customDarkPrimary?.let { put("customDarkPrimary", it) }
                settings.customDarkBackground?.let { put("customDarkBackground", it) }
                put("glassEffect", settings.glassEffect.name)
                put("appIconStyle", settings.appIconStyle.name)
                put("splashImage", settings.splashImage.name)
                put("wallpaper", settings.wallpaper.name)
                put("language", settings.language.name)
            }.toString()
        ).apply()
    }

    companion object {
        private const val KEY_COMPLETED = "completed_tasks"
        private const val KEY_HISTORY = "parse_history"
        private const val KEY_SETTINGS = "settings"
    }
}
