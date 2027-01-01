package com.videograbber.app.domain.model

import androidx.annotation.StringRes
import com.videograbber.app.i18n.UiText
import java.util.UUID

enum class MediaKind(
    @StringRes val labelRes: Int,
    val folderHint: String
) {
    VIDEO(com.videograbber.app.R.string.media_kind_video, "Movies/原视频助手"),
    GIF(com.videograbber.app.R.string.media_kind_gif, "Pictures/原视频助手"),
    IMAGE(com.videograbber.app.R.string.media_kind_image, "Pictures/原视频助手"),
    AUDIO(com.videograbber.app.R.string.media_kind_audio, "Music/原视频助手")
}

enum class VideoStreamType(
    @StringRes val labelRes: Int,
    val ext: String,
    val mimeType: String,
    val kind: MediaKind
) {
    MP4(com.videograbber.app.R.string.stream_type_mp4, "mp4", "video/mp4", MediaKind.VIDEO),
    WEBM(com.videograbber.app.R.string.stream_type_webm, "webm", "video/webm", MediaKind.VIDEO),
    MOV(com.videograbber.app.R.string.stream_type_mov, "mov", "video/quicktime", MediaKind.VIDEO),
    HLS_M3U8(com.videograbber.app.R.string.stream_type_hls_m3u8, "ts", "video/mp2t", MediaKind.VIDEO),
    YTDLP_VIDEO(com.videograbber.app.R.string.stream_type_ytdlp_video, "mp4", "video/mp4", MediaKind.VIDEO),
    YTDLP_AUDIO(com.videograbber.app.R.string.stream_type_ytdlp_audio, "m4a", "audio/mp4", MediaKind.AUDIO),
    GIF_MP4(com.videograbber.app.R.string.stream_type_gif_mp4, "mp4", "video/mp4", MediaKind.VIDEO),
    GIF_IMAGE(com.videograbber.app.R.string.stream_type_gif_image, "gif", "image/gif", MediaKind.GIF),
    IMAGE_JPG(com.videograbber.app.R.string.stream_type_image_jpg, "jpg", "image/jpeg", MediaKind.IMAGE),
    IMAGE_PNG(com.videograbber.app.R.string.stream_type_image_png, "png", "image/png", MediaKind.IMAGE),
    IMAGE_WEBP(com.videograbber.app.R.string.stream_type_image_webp, "webp", "image/webp", MediaKind.IMAGE),
    OTHER(com.videograbber.app.R.string.stream_type_other, "mp4", "video/mp4", MediaKind.VIDEO)
}

enum class EngineMode(
    @StringRes val labelRes: Int,
    @StringRes val descRes: Int
) {
    AUTO(com.videograbber.app.R.string.engine_mode_auto, com.videograbber.app.R.string.engine_mode_auto_desc),
    YTDLP(com.videograbber.app.R.string.engine_mode_ytdlp, com.videograbber.app.R.string.engine_mode_ytdlp_desc),
    NATIVE(com.videograbber.app.R.string.engine_mode_native, com.videograbber.app.R.string.engine_mode_native_desc)
}

enum class PreferredQuality(
    @StringRes val labelRes: Int,
    val maxHeight: Int
) {
    BEST(com.videograbber.app.R.string.preferred_quality_best, 0),
    P1080(com.videograbber.app.R.string.preferred_quality_1080, 1080),
    P720(com.videograbber.app.R.string.preferred_quality_720, 720)
}

enum class XGifMode(
    @StringRes val labelRes: Int
) {
    BOTH(com.videograbber.app.R.string.xgif_mode_both),
    MP4_ONLY(com.videograbber.app.R.string.xgif_mode_mp4_only),
    GIF_ONLY(com.videograbber.app.R.string.xgif_mode_gif_only)
}

enum class ThemeMode(
    @StringRes val labelRes: Int,
    @StringRes val descRes: Int
) {
    LIGHT(
        com.videograbber.app.R.string.theme_mode_light,
        com.videograbber.app.R.string.theme_mode_light_desc
    ),
    DARK(
        com.videograbber.app.R.string.theme_mode_dark,
        com.videograbber.app.R.string.theme_mode_dark_desc
    ),
    SYSTEM(
        com.videograbber.app.R.string.theme_mode_system,
        com.videograbber.app.R.string.theme_mode_system_desc
    )
}

enum class GlassEffectMode(
    @StringRes val labelRes: Int
) {
    OFF(com.videograbber.app.R.string.glass_effect_off),
    FROSTED(com.videograbber.app.R.string.glass_effect_frosted),
    LIQUID(com.videograbber.app.R.string.glass_effect_liquid)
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
    val tipMessage: UiText? = null,
    val errorMessage: UiText? = null
)

enum class DownloadStatus(
    @StringRes val labelRes: Int
) {
    QUEUED(com.videograbber.app.R.string.download_status_queued),
    DOWNLOADING(com.videograbber.app.R.string.download_status_downloading),
    MERGING(com.videograbber.app.R.string.download_status_merging),
    CONVERTING(com.videograbber.app.R.string.download_status_converting),
    COMPLETED(com.videograbber.app.R.string.download_status_completed),
    FAILED(com.videograbber.app.R.string.download_status_failed),
    CANCELED(com.videograbber.app.R.string.download_status_canceled)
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
    val statusDetail: UiText = UiText.Raw(""),
    val segmentDone: Int = 0,
    val segmentTotal: Int = 0,
    val savedUri: String = "",
    val savedPath: String = "",
    val errorMessage: UiText = UiText.Raw(""),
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
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val glassEffect: GlassEffectMode = GlassEffectMode.LIQUID,
    val language: AppLanguage = AppLanguage.ZH_CN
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
    val message: UiText = UiText.Res(
        com.videograbber.app.R.string.ytdlp_status_auto_init
    )
)
