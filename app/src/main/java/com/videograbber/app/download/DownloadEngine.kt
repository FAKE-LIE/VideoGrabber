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
import com.videograbber.app.data.VideoCandidate
import com.videograbber.app.data.VideoStreamType
import com.videograbber.app.extract.VideoExtractor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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
                "视频下载通知",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "原视频保存完成或失败时提醒"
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

    suspend fun runDownload(
        context: Context,
        task: DownloadTask,
        useDesktopUa: Boolean,
        hlsConcurrency: Int,
        onUpdate: (DownloadTask) -> Unit
    ): DownloadTask = withContext(Dispatchers.IO) {
        val ua = if (useDesktopUa) VideoExtractor.DESKTOP_UA else VideoExtractor.MOBILE_UA
        val tempDir = File(context.cacheDir, "dl_${task.id}").apply { mkdirs() }
        val tempFile = File(tempDir, task.fileName)

        try {
            val working = task.copy(status = DownloadStatus.DOWNLOADING, errorMessage = "")
            onUpdate(working)

            if (task.candidate.isEncrypted) {
                throw IllegalStateException("该视频流为加密/受保护内容，本工具不提供解密功能")
            }

            val finalBytes = if (task.candidate.streamType == VideoStreamType.HLS_M3U8) {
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
            } else {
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

            val mimeType = when (task.candidate.streamType) {
                VideoStreamType.WEBM -> "video/webm"
                VideoStreamType.MOV -> "video/quicktime"
                VideoStreamType.HLS_M3U8 -> "video/mp2t"
                else -> "video/mp4"
            }

            val (savedUri, savedPath) = saveToMediaStore(context, tempFile, task.fileName, mimeType)
            notifyFinished(context, "视频保存完成", task.fileName, task.id.hashCode())

            working.copy(
                status = DownloadStatus.COMPLETED,
                downloadedBytes = finalBytes,
                totalBytes = finalBytes,
                speedBytesPerSec = 0L,
                savedUri = savedUri.toString(),
                savedPath = savedPath,
                finishedAt = System.currentTimeMillis()
            ).also(onUpdate)
        } catch (ce: CancellationException) {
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
            FileOutputStream(outputFile).use { out ->
                val buf = ByteArray(16 * 1024)
                var read: Int
                var downloaded = 0L
                var lastTs = System.currentTimeMillis()
                var lastBytes = 0L
                while (input.read(buf).also { read = it } != -1) {
                    out.write(buf, 0, read)
                    downloaded += read
                    val now = System.currentTimeMillis()
                    if (now - lastTs >= 350L) {
                        val speed = ((downloaded - lastBytes) * 1000L / (now - lastTs)).coerceAtLeast(0L)
                        lastTs = now
                        lastBytes = downloaded
                        onProgress(downloaded, total, speed)
                    }
                }
                onProgress(downloaded, total, 0L)
                downloaded
            }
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

        val lines = playlistBody.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.any { it.startsWith("#EXT-X-KEY:") && !it.contains("METHOD=NONE", true) }) {
            throw IllegalStateException("检测到加密 M3U8 流，不支持解密或绕过保护")
        }

        // If user accidentally gave a master playlist, pick the first variant automatically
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

        // Optional fMP4 init segment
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
                                segFile.writeBytes(bytes)
                                val b = totalBytes.addAndGet(bytes.size.toLong())
                                val d = doneCount.incrementAndGet()
                                val elapsed = ((System.currentTimeMillis() - startMs) / 1000.0).coerceAtLeast(0.1)
                                val speed = (b / elapsed).toLong()
                                onProgress(d, totalSeg, b, speed, DownloadStatus.DOWNLOADING)
                            }
                            lastErr = null
                            break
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
        }
        mergedSize
    }

    private fun saveToMediaStore(
        context: Context,
        sourceFile: File,
        fileName: String,
        mimeType: String
    ): Pair<Uri, String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, mimeType)
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/$SAVE_FOLDER")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("无法写入系统相册（MediaStore）")
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input -> input.copyTo(out) }
            } ?: throw IllegalStateException("无法打开相册输出流")
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri to "Movies/$SAVE_FOLDER/$fileName"
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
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
