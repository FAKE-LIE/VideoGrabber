package com.videograbber.app.data

import java.util.UUID

enum class VideoStreamType(val label: String, val ext: String) {
    MP4("MP4 直链", "mp4"),
    WEBM("WebM 直链", "webm"),
    MOV("MOV 直链", "mov"),
    HLS_M3U8("M3U8 流", "ts"),
    OTHER("视频直链", "mp4")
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
    val isEncrypted: Boolean = false
)

data class ExtractResult(
    val sourceUrl: String,
    val pageTitle: String,
    val coverUrl: String = "",
    val durationSec: Int = 0,
    val candidates: List<VideoCandidate> = emptyList(),
    val tipMessage: String? = null,
    val errorMessage: String? = null
)

enum class DownloadStatus(val label: String) {
    QUEUED("等待中"),
    DOWNLOADING("下载中"),
    MERGING("合并中"),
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
            segmentTotal > 0 -> (segmentDone.toFloat() / segmentTotal).coerceIn(0f, 1f)
            totalBytes > 0 -> (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
            else -> 0f
        }
}

data class AppSettings(
    val hlsConcurrency: Int = 4,
    val useDesktopUserAgent: Boolean = true,
    val autoPasteClipboard: Boolean = true,
    val wifiOnly: Boolean = false
)

data class ParseHistoryItem(
    val url: String,
    val title: String,
    val count: Int,
    val timestamp: Long = System.currentTimeMillis()
)
