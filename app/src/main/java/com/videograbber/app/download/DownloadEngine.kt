package com.videograbber.app.download

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.videograbber.app.data.DownloadStatus
import com.videograbber.app.data.DownloadTask
import com.videograbber.app.data.MediaKind
import com.videograbber.app.data.VideoCandidate
import com.videograbber.app.data.VideoStreamType
import com.videograbber.app.extract.VideoExtractor
import com.videograbber.app.extract.YtDlpEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URI
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

object DownloadEngine {
    const val CHANNEL_ID = "videograbber_downloads"
    private const val SAVE_FOLDER = "原视频助手"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "媒体下载通知",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "视频、GIF 动图、图片或音频保存完成时提醒"
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(ch)
        }
    }

    fun notifyFinished(context: Context, title: String, content: String, id: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val n = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(title)
            .setContentText(content)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id, n) }
    }

    fun cancelNativeProcess(taskId: String) {
        YtDlpEngine.cancel(taskId)
    }

    suspend fun runDownload(
        context: Context,
        task: DownloadTask,
        useDesktopUa: Boolean,
        hlsConcurrency: Int,
        onUpdate: (DownloadTask) -> Unit
    ): DownloadTask = withContext(Dispatchers.IO) {
        val ua = if (useDesktopUa) VideoExtractor.DESKTOP_UA else VideoExtractor.MOBILE_UA
        val tempDir = File(context.cacheDir, "dl_${task.id}").apply { mkdirs() }
        var tempFile = File(tempDir, task.fileName)
        var finalFileName = task.fileName
        var finalStreamType = task.candidate.streamType

        try {
            val working = task.copy(status = DownloadStatus.DOWNLOADING, errorMessage = "", statusDetail = "")
            onUpdate(working)

            if (task.candidate.isEncrypted) {
                throw IllegalStateException("该媒体受 DRM 或加密保护，本工具不提供解密功能")
            }

            val finalBytes: Long = when {
                // 1. yt-dlp + FFmpeg 主流平台下载与音视频合并
                task.candidate.useYtDlpEngine -> {
                    val outDir = File(tempDir, "ytdlp").apply { mkdirs() }
                    val produced = YtDlpEngine.downloadMedia(
                        context = context,
                        candidate = task.candidate,
                        outputDir = outDir,
                        processId = task.id,
                        onProgress = { pct, detail ->
                            val st = if (detail.contains("合并")) DownloadStatus.MERGING else DownloadStatus.DOWNLOADING
                            onUpdate(
                                working.copy(
                                    status = st,
                                    progressPercent = pct,
                                    statusDetail = detail
                                )
                            )
                        }
                    )
                    tempFile = produced
                    val realExt = produced.extension.lowercase().ifBlank { finalStreamType.ext }
                    finalFileName = VideoExtractor.sanitizeFileName(task.candidate.title, realExt)
                    finalStreamType = when (realExt) {
                        "m4a", "mp3", "opus", "webm" -> if (task.candidate.streamType == VideoStreamType.YTDLP_AUDIO) {
                            VideoStreamType.YTDLP_AUDIO
                        } else if (realExt == "webm") VideoStreamType.WEBM else VideoStreamType.YTDLP_VIDEO
                        else -> finalStreamType
                    }
                    produced.length()
                }

                // 2. X 动图 MP4 下载后通过内置 FFmpeg 本地转换为真 .gif
                task.candidate.convertToGif -> {
                    val mp4File = File(tempDir, "source_gif.mp4")
                    downloadDirect(
                        candidate = task.candidate,
                        ua = ua,
                        outputFile = mp4File,
                        onProgress = { bytes, total, speed ->
                            onUpdate(
                                working.copy(
                                    downloadedBytes = bytes,
                                    totalBytes = total,
                                    speedBytesPerSec = speed,
                                    statusDetail = "拉取动图原 MP4"
                                )
                            )
                        }
                    )
                    onUpdate(
                        working.copy(
                            status = DownloadStatus.CONVERTING,
                            speedBytesPerSec = 0L,
                            progressPercent = -1f,
                            statusDetail = "FFmpeg 本地转换为真 GIF 中..."
                        )
                    )
                    val gifFile = File(tempDir, task.fileName.substringBeforeLast(".") + ".gif")
                    YtDlpEngine.convertMp4ToGif(context, mp4File, gifFile)
                    tempFile = gifFile
                    finalStreamType = VideoStreamType.GIF_IMAGE
                    finalFileName = VideoExtractor.sanitizeFileName(task.candidate.title, "gif")
                    gifFile.length()
                }

                // 3. HLS M3U8 分片并发下载与合并
                task.candidate.streamType == VideoStreamType.HLS_M3U8 -> {
                    downloadHlsAndMerge(
                        candidate = task.candidate,
                        ua = ua,
                        concurrency = hlsConcurrency,
                        tempDir = tempDir,
                        outputFile = tempFile,
                        onProgress = { doneSeg, totalSeg, bytes, speed, status ->
                            onUpdate(
                                working.copy(
                                    status = status,
                                    segmentDone = doneSeg,
                                    segmentTotal = totalSeg,
                                    downloadedBytes = bytes,
                                    speedBytesPerSec = speed
                                )
                            )
                        }
                    )
                }

                // 4. 直链视频 / GIF / 高清原图
                else -> {
                    downloadDirect(
                        candidate = task.candidate,
                        ua = ua,
                        outputFile = tempFile,
                        onProgress = { bytes, total, speed ->
                            onUpdate(
                                working.copy(
                                    downloadedBytes = bytes,
                                    totalBytes = total,
                                    speedBytesPerSec = speed
                                )
                            )
                        }
                    )
                }
            }

            ensureActive()
            if (!tempFile.isFile || tempFile.length() <= 0L || finalBytes <= 0L) {
                throw IllegalStateException("下载文件为空或未生成完整，请重试")
            }

            val mimeType = finalStreamType.mimeType
            val (savedUri, savedPath) = saveToMediaStore(
                context = context,
                sourceFile = tempFile,
                fileName = finalFileName,
                mimeType = mimeType,
                kind = finalStreamType.kind
            )
            notifyFinished(
                context,
                "${finalStreamType.kind.label}保存完成",
                finalFileName,
                task.id.hashCode()
            )

            working.copy(
                fileName = finalFileName,
                candidate = working.candidate.copy(streamType = finalStreamType),
                status = DownloadStatus.COMPLETED,
                downloadedBytes = finalBytes,
                totalBytes = finalBytes,
                speedBytesPerSec = 0L,
                progressPercent = 100f,
                statusDetail = "已保存到 $savedPath",
                savedUri = savedUri.toString(),
                savedPath = savedPath,
                finishedAt = System.currentTimeMillis()
            ).also(onUpdate)
        } catch (ce: CancellationException) {
            YtDlpEngine.cancel(task.id)
            task.copy(status = DownloadStatus.CANCELED, speedBytesPerSec = 0L).also(onUpdate)
            throw ce
        } catch (e: Exception) {
            val failed = task.copy(
                status = DownloadStatus.FAILED,
                speedBytesPerSec = 0L,
                errorMessage = e.message ?: "下载失败"
            )
            onUpdate(failed)
            failed
        } finally {
            runCatching { tempDir.deleteRecursively() }
        }
    }

    private suspend fun downloadDirect(
        candidate: VideoCandidate,
        ua: String,
        outputFile: File,
        onProgress: (downloaded: Long, total: Long, speed: Long) -> Unit
    ): Long = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(candidate.url)
            .header("User-Agent", ua)
            .apply { if (candidate.referer.isNotBlank()) header("Referer", candidate.referer) }
            .build()

        VideoExtractor.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("服务器返回 HTTP ${resp.code}")
            }
            val body = resp.body ?: throw IllegalStateException("响应内容为空")
            val total = body.contentLength().takeIf { it > 0 } ?: candidate.contentLength
            val input = body.byteStream()
            val downloaded = FileOutputStream(outputFile).use { out ->
                val buf = ByteArray(16 * 1024)
                var read: Int
                var downloadedBytes = 0L
                var lastTs = System.currentTimeMillis()
                var lastBytes = 0L
                while (input.read(buf).also { read = it } != -1) {
                    ensureActive()
                    out.write(buf, 0, read)
                    downloadedBytes += read
                    val now = System.currentTimeMillis()
                    if (now - lastTs >= 350L) {
                        val speed = ((downloadedBytes - lastBytes) * 1000L / (now - lastTs)).coerceAtLeast(0L)
                        lastTs = now
                        lastBytes = downloadedBytes
                        onProgress(downloadedBytes, total, speed)
                    }
                }
                out.flush()
                onProgress(downloadedBytes, total, 0L)
                downloadedBytes
            }
            if (downloaded <= 0L) {
                throw IllegalStateException("服务器返回了空文件")
            }
            downloaded
        }
    }

    private suspend fun downloadHlsAndMerge(
        candidate: VideoCandidate,
        ua: String,
        concurrency: Int,
        tempDir: File,
        outputFile: File,
        onProgress: (doneSeg: Int, totalSeg: Int, bytes: Long, speed: Long, status: DownloadStatus) -> Unit
    ): Long = coroutineScope {
        val req = Request.Builder()
            .url(candidate.url)
            .header("User-Agent", ua)
            .apply { if (candidate.referer.isNotBlank()) header("Referer", candidate.referer) }
            .build()
        val playlistBody = VideoExtractor.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("M3U8 获取失败 HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }

        if (!playlistBody.trimStart().startsWith("#EXTM3U")) {
            throw IllegalStateException("服务器返回的内容不是有效的 M3U8 播放列表")
        }

        val lines = playlistBody.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.any { it.startsWith("#EXT-X-KEY:") && !it.contains("METHOD=NONE", true) }) {
            throw IllegalStateException("检测到加密 M3U8 流，不支持解密或绕过保护")
        }

        if (lines.any { it.startsWith("#EXT-X-STREAM-INF:") }) {
            val next = lines.indexOfFirst { it.startsWith("#EXT-X-STREAM-INF:") }
            val subUrl = lines.drop(next + 1).firstOrNull { !it.startsWith("#") }
                ?: throw IllegalStateException("M3U8 列表为空")
            val resolved = URI(candidate.url).resolve(subUrl).toString()
            return@coroutineScope downloadHlsAndMerge(
                candidate.copy(url = resolved),
                ua, concurrency, tempDir, outputFile, onProgress
            )
        }

        val mapLine = lines.firstOrNull { it.startsWith("#EXT-X-MAP:") }
        val initUri = mapLine?.let { Regex("""URI="([^"]+)"""").find(it)?.groupValues?.get(1) }
            ?.let { URI(candidate.url).resolve(it).toString() }

        val segments = mutableListOf<String>()
        if (initUri != null) segments.add(initUri)
        lines.filter { !it.startsWith("#") }.forEach { seg ->
            segments.add(URI(candidate.url).resolve(seg).toString())
        }
        if (segments.isEmpty()) throw IllegalStateException("未在 M3U8 中找到可下载的视频分片")

        val segDir = File(tempDir, "segs").apply { mkdirs() }
        val totalSeg = segments.size
        val doneCount = AtomicInteger(0)
        val totalBytes = AtomicLong(0L)
        val startMs = System.currentTimeMillis()
        val semaphore = Semaphore(concurrency.coerceIn(1, 8))

        val jobs = segments.mapIndexed { idx, segUrl ->
            async(Dispatchers.IO) {
                semaphore.withPermit {
                    val segFile = File(segDir, String.format("%06d.seg", idx))
                    var lastErr: Exception? = null
                    for (attempt in 0 until 2) {
                        try {
                            val sReq = Request.Builder()
                                .url(segUrl)
                                .header("User-Agent", ua)
                                .apply { if (candidate.referer.isNotBlank()) header("Referer", candidate.referer) }
                                .build()
                            VideoExtractor.httpClient.newCall(sReq).execute().use { resp ->
                                if (!resp.isSuccessful) throw IllegalStateException("分片 #$idx HTTP ${resp.code}")
                                val bytes = resp.body?.bytes() ?: ByteArray(0)
                                if (bytes.isEmpty()) {
                                    throw IllegalStateException("分片 #$idx 内容为空")
                                }
                                segFile.writeBytes(bytes)
                                val b = totalBytes.addAndGet(bytes.size.toLong())
                                val d = doneCount.incrementAndGet()
                                val elapsed = ((System.currentTimeMillis() - startMs) / 1000.0).coerceAtLeast(0.1)
                                val speed = (b / elapsed).toLong()
                                onProgress(d, totalSeg, b, speed, DownloadStatus.DOWNLOADING)
                            }
                            lastErr = null
                            break
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (e: Exception) {
                            lastErr = e
                        }
                    }
                    if (lastErr != null) throw lastErr
                    segFile
                }
            }
        }

        val files = jobs.awaitAll()
        onProgress(totalSeg, totalSeg, totalBytes.get(), 0L, DownloadStatus.MERGING)

        var mergedSize = 0L
        FileOutputStream(outputFile).use { out ->
            val buf = ByteArray(32 * 1024)
            files.forEach { f ->
                FileInputStream(f).use { input ->
                    var r: Int
                    while (input.read(buf).also { r = it } != -1) {
                        out.write(buf, 0, r)
                        mergedSize += r
                    }
                }
            }
            out.flush()
        }
        if (mergedSize <= 0L) {
            throw IllegalStateException("HLS 分片合并结果为空")
        }
        mergedSize
    }

    private fun saveToMediaStore(
        context: Context,
        sourceFile: File,
        fileName: String,
        mimeType: String,
        kind: MediaKind
    ): Pair<Uri, String> {
        val baseDirName = when (kind) {
            MediaKind.IMAGE, MediaKind.GIF -> Environment.DIRECTORY_PICTURES
            MediaKind.AUDIO -> Environment.DIRECTORY_MUSIC
            MediaKind.VIDEO -> Environment.DIRECTORY_MOVIES
        }
        val folderDisplay = when (kind) {
            MediaKind.IMAGE, MediaKind.GIF -> "Pictures/$SAVE_FOLDER"
            MediaKind.AUDIO -> "Music/$SAVE_FOLDER"
            MediaKind.VIDEO -> "Movies/$SAVE_FOLDER"
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val collection = when (kind) {
                MediaKind.IMAGE, MediaKind.GIF -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                MediaKind.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                MediaKind.VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, "$baseDirName/$SAVE_FOLDER")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(collection, values)
                ?: throw IllegalStateException("无法写入系统媒体库（MediaStore）")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input -> input.copyTo(out) }
                } ?: throw IllegalStateException("无法打开媒体库输出流")

                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                val updated = resolver.update(uri, values, null, null)
                if (updated <= 0) {
                    throw IllegalStateException("无法完成媒体库文件保存")
                }
                uri to "$folderDisplay/$fileName"
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(baseDirName),
                SAVE_FOLDER
            ).apply { mkdirs() }
            var dest = File(dir, fileName)
            var counter = 1
            while (dest.exists()) {
                val base = fileName.substringBeforeLast(".")
                val ext = fileName.substringAfterLast(".", "mp4")
                dest = File(dir, "${base}_$counter.$ext")
                counter++
            }
            sourceFile.copyTo(dest, overwrite = true)
            MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), arrayOf(mimeType), null)
            Uri.fromFile(dest) to dest.absolutePath
        }
    }

    fun formatSize(bytes: Long): String = when {
        bytes < 0 -> "未知大小"
        bytes >= 1024L * 1024L * 1024L -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        bytes >= 1024L * 1024L -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> String.format("%.0f KB", bytes / 1024.0)
        else -> "$bytes B"
    }

    fun formatDuration(sec: Int): String {
        if (sec <= 0) return ""
        val h = sec / 3600
        val m = (sec % 3600) / 60
        val s = sec % 60
        return if (h > 0) String.format("%d:%02d:%02d", h, m, s)
        else String.format("%02d:%02d", m, s)
    }
}
