package com.videograbber.app.data

import java.util.UUID

enum class MediaKind(val label: String, val folderHint: String) {
    VIDEO("视频", "Movies/原视频助手"),
    GIF("GIF动图", "Pictures/原视频助手"),
    IMAGE("图片", "Pictures/原视频助手"),
    AUDIO("音频", "Music/原视频助手")
}

enum class VideoStreamType(
    val label: String,
    val ext: String,
    val mimeType: String,
    val kind: MediaKind
) {
    MP4("MP4 视频", "mp4", "video/mp4", MediaKind.VIDEO),
    WEBM("WebM 视频", "webm", "video/webm", MediaKind.VIDEO),
    MOV("MOV 视频", "mov", "video/quicktime", MediaKind.VIDEO),
    HLS_M3U8("M3U8 流", "ts", "video/mp2t", MediaKind.VIDEO),
    YTDLP_VIDEO("原画合并 MP4", "mp4", "video/mp4", MediaKind.VIDEO),
    YTDLP_AUDIO("M4A 音频", "m4a", "audio/mp4", MediaKind.AUDIO),
    GIF_MP4("动图 MP4", "mp4", "video/mp4", MediaKind.VIDEO),
    GIF_IMAGE("真 GIF 动图", "gif", "image/gif", MediaKind.GIF),
    IMAGE_JPG("JPG 原图", "jpg", "image/jpeg", MediaKind.IMAGE),
    IMAGE_PNG("PNG 原图", "png", "image/png", MediaKind.IMAGE),
    IMAGE_WEBP("WebP 原图", "webp", "image/webp", MediaKind.IMAGE),
    OTHER("视频直链", "mp4", "video/mp4", MediaKind.VIDEO)
}

enum class EngineMode(val label: String, val desc: String) {
    AUTO("智能自动", "X/B站/抖音优先原生极速解析，YouTube/TikTok 及复杂站点自动启用 yt-dlp"),
    YTDLP("强制 yt-dlp", "优先使用内置 yt-dlp + FFmpeg 解析主流平台原画质"),
    NATIVE("仅原生轻量", "不启动 Python 引擎，适合直链、M3U8、X 媒体与 B站公开视频")
}

enum class PreferredQuality(val label: String, val maxHeight: Int) {
    BEST("最高原画质", 0),
    P1080("最高 1080P", 1080),
    P720("最高 720P", 720)
}

enum class XGifMode(val label: String) {
    BOTH("同时提供 MP4 和真 GIF"),
    MP4_ONLY("仅原 MP4 动图"),
    GIF_ONLY("优先转存真 GIF")
}

enum class ThemeMode(
    val label: String,
    val desc: String
) {
    LIGHT(
        "浅色 / Light",
        "白色背景、深色文字 / White background, dark text"
    ),
    DARK(
        "深色 / Dark",
        "深色背景、浅色文字 / Dark background, light text"
    ),
    SYSTEM(
        "跟随系统 / System",
        "自动跟随 Android 系统主题 / Follow Android system theme"
    )
}

data class VideoCandidate(
    val id: String = UUID.randomUUID().toString(),
    val url: String,
    val title: String,
    val qualityLabel: String = "原始画质",
    val streamType: VideoStreamType = VideoStreamType.MP4,
    val contentLength: Long = -1L,
    val durationSec: Int = 0,
    val referer: String = "",
    val coverUrl: String = "",
    val sourceTag: String = "网页解析",
    val platformName: String = "",
    val isEncrypted: Boolean = false,
    val useYtDlpEngine: Boolean = false,
    val ytFormatSelector: String = "",
    val convertToGif: Boolean = false,
    // 请求上下文：只保存非敏感信息，Cookie 不落盘
    val origin: String = "",
    val userAgent: String = "",
    val useWebCookies: Boolean = false
)

data class ExtractResult(
    val sourceUrl: String,
    val pageTitle: String,
    val platformName: String = "",
    val authorName: String = "",
    val coverUrl: String = "",
    val durationSec: Int = 0,
    val candidates: List<VideoCandidate> = emptyList(),
    val tipMessage: String? = null,
    val errorMessage: String? = null
)

enum class DownloadStatus(val label: String) {
    QUEUED("等待中"),
    DOWNLOADING("下载中"),
    MERGING("合并音视频"),
    CONVERTING("转换 GIF 中"),
    COMPLETED("已完成"),
    FAILED("下载失败"),
    CANCELED("已取消")
}

data class DownloadTask(
    val id: String = UUID.randomUUID().toString(),
    val candidate: VideoCandidate,
    val fileName: String,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val speedBytesPerSec: Long = 0L,
    val progressPercent: Float = -1f,
    val statusDetail: String = "",
    val segmentDone: Int = 0,
    val segmentTotal: Int = 0,
    val savedUri: String = "",
    val savedPath: String = "",
    val errorMessage: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val finishedAt: Long = 0L
) {
    val progress: Float
        get() = when {
            status == DownloadStatus.COMPLETED -> 1f
            progressPercent >= 0f -> (progressPercent / 100f).coerceIn(0f, 1f)
            segmentTotal > 0 -> (segmentDone.toFloat() / segmentTotal).coerceIn(0f, 1f)
            totalBytes > 0 -> (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
            else -> 0f
        }
}

data class AppSettings(
    val hlsConcurrency: Int = 4,
    val useDesktopUserAgent: Boolean = true,
    val autoPasteClipboard: Boolean = true,
    val wifiOnly: Boolean = false,
    val engineMode: EngineMode = EngineMode.AUTO,
    val preferredQuality: PreferredQuality = PreferredQuality.BEST,
    val xGifMode: XGifMode = XGifMode.BOTH,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)

data class ParseHistoryItem(
    val url: String,
    val title: String,
    val count: Int,
    val platformName: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class YtDlpStatus(
    val initialized: Boolean = false,
    val initializing: Boolean = false,
    val updating: Boolean = false,
    val version: String = "",
    val message: String = "按需自动初始化（支持在线更新 yt-dlp）"
)
