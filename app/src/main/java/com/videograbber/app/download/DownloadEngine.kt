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
import androidx.core.content.FileProvider
import com.videograbber.app.R
import com.videograbber.app.domain.model.DownloadStatus
import com.videograbber.app.domain.model.DownloadTask
import com.videograbber.app.domain.model.MediaKind
import com.videograbber.app.domain.model.VideoCandidate
import com.videograbber.app.domain.model.VideoStreamType
import com.videograbber.app.extract.VideoExtractor
import com.videograbber.app.extract.YtDlpEngine
import com.videograbber.app.i18n.AppLanguageManager
import com.videograbber.app.i18n.LocalizedException
import com.videograbber.app.i18n.UiText
import com.videograbber.app.i18n.text
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Response
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URI
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

object DownloadEngine {
    const val CHANNEL_ID = "videograbber_downloads"
    private const val SAVE_FOLDER = "原视频助手"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val localized = AppLanguageManager.localizedContext(context)
            val ch = NotificationChannel(
                CHANNEL_ID,
                localized.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = localized.getString(
                    R.string.notification_channel_description
                )
            }
            val nm = localized.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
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
    ): DownloadTask = runDownloadInternal(
        context = context,
        task = task,
        useDesktopUa = useDesktopUa,
        hlsConcurrency = hlsConcurrency,
        onUpdate = onUpdate,
        cookieFallback = CookieFallbackSession(context),
    )

    internal suspend fun runDownloadInternal(
        context: Context,
        task: DownloadTask,
        useDesktopUa: Boolean,
        hlsConcurrency: Int,
        onUpdate: (DownloadTask) -> Unit,
        cookieFallback: CookieFallbackSession,
    ): DownloadTask = withContext(Dispatchers.IO) {
        val ua = if (useDesktopUa) VideoExtractor.DESKTOP_UA else VideoExtractor.MOBILE_UA
        val tempDir = File(context.cacheDir, "dl_${task.id}").apply { mkdirs() }
        var tempFile = File(tempDir, task.fileName)
        var finalFileName = task.fileName
        var finalStreamType = task.candidate.streamType
        var usedFallback = false
        var livePhotoSplit = false
        var secondaryFileName = ""
        var secondarySavedUri = ""
        var secondarySavedPath = ""
        var secondaryMimeType = ""

        try {
            val working = task.copy(
                status = DownloadStatus.DOWNLOADING,
                errorMessage = UiText.Raw(""),
                statusDetail = UiText.Raw("")
            )
            onUpdate(working)

            if (task.candidate.isEncrypted) {
                throw LocalizedException(text(R.string.download_error_drm))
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
                        onProgress = { pct, detail, merging ->
                            val st = if (merging) DownloadStatus.MERGING else DownloadStatus.DOWNLOADING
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

                // 2. 小红书/抖音实况：静帧 + 视频合成 Motion Photo；合成失败则分开保存
                task.candidate.motionPhotoVideoUrl.isNotBlank() -> {
                    val stillFile = File(tempDir, "live_still.bin")
                    val liveVideoFile = File(tempDir, "live_video.mp4")
                    val stillFallback = downloadDirectWithFallback(
                        candidate = task.candidate.copy(
                            motionPhotoVideoUrl = "",
                            fallbackUrl = task.candidate.fallbackUrl,
                        ),
                        ua = ua,
                        outputFile = stillFile,
                        cookieFallback = cookieFallback,
                        onFallback = {
                            usedFallback = true
                            onUpdate(
                                working.copy(
                                    statusDetail = text(R.string.download_detail_fallback)
                                )
                            )
                        },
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
                    if (stillFallback) usedFallback = true
                    val liveVideoCandidate = task.candidate.copy(
                        url = task.candidate.motionPhotoVideoUrl,
                        title = "${task.candidate.title}_video",
                        alternateUrl = "",
                        fallbackUrl = "",
                        motionPhotoVideoUrl = "",
                    )
                    downloadDirect(
                        candidate = liveVideoCandidate,
                        ua = ua,
                        outputFile = liveVideoFile,
                        cookieFallback = cookieFallback,
                        onProgress = { bytes, _, _ ->
                            onUpdate(
                                working.copy(
                                    downloadedBytes = bytes,
                                    statusDetail = text(R.string.download_detail_fetch_mp4)
                                )
                            )
                        }
                    )
                    onUpdate(
                        working.copy(
                            status = DownloadStatus.CONVERTING,
                            speedBytesPerSec = 0L,
                            progressPercent = -1f,
                            statusDetail = text(R.string.download_detail_motion_photo)
                        )
                    )
                    validateDownloadedFile(stillFile)
                    validateDownloadedFile(liveVideoFile)
                    try {
                        val motionFile = File(tempDir, "motion_photo.jpg")
                        MotionPhotoBuilder.compose(stillFile, liveVideoFile, motionFile)
                        tempFile = motionFile
                        finalStreamType = VideoStreamType.IMAGE_JPG
                        finalFileName = VideoExtractor.sanitizeFileName(
                            task.candidate.title,
                            "MP.jpg"
                        )
                        motionFile.length()
                    } catch (composeError: Exception) {
                        if (composeError is CancellationException) throw composeError
                        val fallbackVideoName = VideoExtractor.sanitizeFileName(
                            task.candidate.title + "_实况视频",
                            "mp4"
                        )
                        val (videoUri, videoPath) = saveToMediaStore(
                            context = context,
                            sourceFile = liveVideoFile,
                            fileName = fallbackVideoName,
                            mimeType = "video/mp4",
                            kind = MediaKind.VIDEO
                        )
                        livePhotoSplit = true
                        secondaryFileName = fallbackVideoName
                        secondarySavedUri = videoUri.toString()
                        secondarySavedPath = videoPath
                        secondaryMimeType = "video/mp4"
                        tempFile = stillFile
                        finalStreamType = detectImageStreamType(stillFile)
                            ?: VideoStreamType.IMAGE_JPG
                        finalFileName = VideoExtractor.sanitizeFileName(
                            task.candidate.title,
                            finalStreamType.ext
                        )
                        stillFile.length()
                    }
                }

                // 3. X 动图 MP4 下载后通过内置 FFmpeg 本地转换为真 .gif
                task.candidate.convertToGif -> {
                    val mp4File = File(tempDir, "source_gif.mp4")
                    downloadDirect(
                        candidate = task.candidate,
                        ua = ua,
                        outputFile = mp4File,
                        cookieFallback = cookieFallback,
                        onProgress = { bytes, total, speed ->
                            onUpdate(
                                working.copy(
                                    downloadedBytes = bytes,
                                    totalBytes = total,
                                    speedBytesPerSec = speed,
                                    statusDetail = text(R.string.download_detail_fetch_mp4)
                                )
                            )
                        }
                    )
                    onUpdate(
                        working.copy(
                            status = DownloadStatus.CONVERTING,
                            speedBytesPerSec = 0L,
                            progressPercent = -1f,
                            statusDetail = text(R.string.download_detail_converting_gif)
                        )
                    )
                    val gifFile = File(tempDir, task.fileName.substringBeforeLast(".") + ".gif")
                    YtDlpEngine.convertMp4ToGif(context, mp4File, gifFile)
                    tempFile = gifFile
                    finalStreamType = VideoStreamType.GIF_IMAGE
                    finalFileName = VideoExtractor.sanitizeFileName(task.candidate.title, "gif")
                    gifFile.length()
                }

                // 4. HLS M3U8 分片并发下载与合并
                task.candidate.streamType == VideoStreamType.HLS_M3U8 -> {
                    downloadHlsAndMerge(
                        candidate = task.candidate,
                        ua = ua,
                        concurrency = hlsConcurrency,
                        context = context,
                        tempDir = tempDir,
                        outputFile = tempFile,
                        cookieFallback = cookieFallback,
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

                // 5. 直链视频 / GIF / 高清原图
                else -> {
                    val fallbackUsed = downloadDirectWithFallback(
                        candidate = task.candidate,
                        ua = ua,
                        outputFile = tempFile,
                        cookieFallback = cookieFallback,
                        onFallback = {
                            usedFallback = true
                            onUpdate(
                                working.copy(
                                    statusDetail = text(R.string.download_detail_fallback)
                                )
                            )
                        },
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
                    if (fallbackUsed) usedFallback = true
                    tempFile.length()
                }
            }

            ensureActive()
            if (!tempFile.isFile || tempFile.length() <= 0L || finalBytes <= 0L) {
                throw LocalizedException(text(R.string.download_error_not_complete))
            }
            if (
                task.candidate.motionPhotoVideoUrl.isBlank() &&
                finalStreamType.kind == MediaKind.IMAGE
            ) {
                val detected = detectImageStreamType(tempFile)
                if (detected != null && detected != finalStreamType) {
                    finalStreamType = detected
                    finalFileName = VideoExtractor.sanitizeFileName(
                        task.candidate.title,
                        finalStreamType.ext
                    )
                }
            }

            val mimeType = finalStreamType.mimeType
            val (savedUri, savedPath) = saveToMediaStore(
                context = context,
                sourceFile = tempFile,
                fileName = finalFileName,
                mimeType = mimeType,
                kind = finalStreamType.kind
            )
            val localizedContext = AppLanguageManager.localizedContext(context)
            notifyFinished(
                context,
                localizedContext.getString(
                    R.string.notification_download_complete,
                    localizedContext.getString(finalStreamType.kind.labelRes)
                ),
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
                statusDetail = when {
                    livePhotoSplit -> text(R.string.download_saved_live_split)
                    usedFallback -> text(R.string.download_saved_fallback, finalFileName)
                    else -> text(R.string.download_saved_to_path, savedPath)
                },
                savedUri = savedUri.toString(),
                savedPath = savedPath,
                usedFallback = usedFallback,
                livePhotoSplit = livePhotoSplit,
                secondaryFileName = secondaryFileName,
                secondarySavedUri = secondarySavedUri,
                secondarySavedPath = secondarySavedPath,
                secondaryMimeType = secondaryMimeType,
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
                errorMessage = when (e) {
                    is LocalizedException -> e.uiText
                    else -> e.message
                        ?.takeIf { it.isNotBlank() }
                        ?.let { UiText.Raw(it) }
                        ?: text(R.string.download_error_generic)
                }
            )
            onUpdate(failed)
            failed
        } finally {
            runCatching { tempDir.deleteRecursively() }
        }
    }

    private suspend fun downloadDirectWithFallback(
        candidate: VideoCandidate,
        ua: String,
        outputFile: File,
        cookieFallback: CookieFallbackSession,
        onFallback: () -> Unit,
        onProgress: (downloaded: Long, total: Long, speed: Long) -> Unit,
    ): Boolean {
        var lastError: Exception? = null
        try {
            downloadDirect(candidate, ua, outputFile, cookieFallback, onProgress)
            return false
        } catch (ce: CancellationException) {
            throw ce
        } catch (primaryError: Exception) {
            lastError = primaryError
        }

        // A no-watermark host fallback is not a user-visible degraded result.
        if (candidate.alternateUrl.isNotBlank()) {
            outputFile.delete()
            try {
                downloadDirect(
                    candidate = candidate.copy(
                        url = candidate.alternateUrl,
                        alternateUrl = "",
                    ),
                    ua = ua,
                    outputFile = outputFile,
                    cookieFallback = cookieFallback,
                    onProgress = onProgress,
                )
                return false
            } catch (ce: CancellationException) {
                throw ce
            } catch (alternateError: Exception) {
                lastError = alternateError
            }
        }

        if (candidate.fallbackUrl.isNotBlank()) {
            outputFile.delete()
            onFallback()
            downloadDirect(
                candidate = candidate.copy(
                    url = candidate.fallbackUrl,
                    alternateUrl = "",
                    fallbackUrl = "",
                ),
                ua = ua,
                outputFile = outputFile,
                cookieFallback = cookieFallback,
                onProgress = onProgress,
            )
            return true
        }

        throw lastError ?: LocalizedException(
            text(R.string.download_error_not_complete)
        )
    }

    private fun validateDownloadedFile(file: File) {
        if (!file.isFile || file.length() <= 0L) {
            throw LocalizedException(text(R.string.download_error_not_complete))
        }
    }

    private fun detectImageStreamType(file: File): VideoStreamType? {
        val header = ByteArray(16)
        val read = runCatching {
            file.inputStream().use { input -> input.read(header) }
        }.getOrDefault(-1)
        if (read < 4) return null
        return when {
            header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() -> VideoStreamType.IMAGE_JPG
            header[0] == 0x89.toByte() && header[1] == 0x50.toByte() &&
                header[2] == 0x4E.toByte() && header[3] == 0x47.toByte() -> VideoStreamType.IMAGE_PNG
            header[0] == 'G'.code.toByte() && header[1] == 'I'.code.toByte() &&
                header[2] == 'F'.code.toByte() -> VideoStreamType.GIF_IMAGE
            read >= 12 &&
                header[0] == 'R'.code.toByte() && header[1] == 'I'.code.toByte() &&
                header[2] == 'F'.code.toByte() && header[3] == 'F'.code.toByte() &&
                header[8] == 'W'.code.toByte() && header[9] == 'E'.code.toByte() &&
                header[10] == 'B'.code.toByte() && header[11] == 'P'.code.toByte() ->
                VideoStreamType.IMAGE_WEBP
            else -> null
        }
    }

    private suspend fun downloadDirect(
        candidate: VideoCandidate,
        ua: String,
        outputFile: File,
        cookieFallback: CookieFallbackSession,
        onProgress: (downloaded: Long, total: Long, speed: Long) -> Unit
    ): Long = withContext(Dispatchers.IO) {
        executeWithCookieFallback(
            cookieFallback = cookieFallback,
            candidate = candidate,
            requestUrl = candidate.url,
            ua = ua,
        ) { resp, isRetry ->
            if (resp.code == 401 || resp.code == 403) {
                throwCookieFallback(
                    failure = LocalizedException(
                        text(R.string.download_error_http, resp.code)
                    ),
                    response = resp,
                    isRetry = isRetry,
                )
            }
            if (!resp.isSuccessful) {
                throw LocalizedException(
                    text(R.string.download_error_http, resp.code)
                )
            }
            val body = resp.body ?: throw LocalizedException(
                text(R.string.download_error_empty_response)
            )
            if (isHtmlResponse(resp)) {
                throwCookieFallback(
                    failure = LocalizedException(
                        text(R.string.download_error_html_response)
                    ),
                    response = resp,
                    isRetry = isRetry,
                )
            }
            val total = body.contentLength().takeIf { it > 0 } ?: candidate.contentLength
            val input = body.byteStream()
            val downloaded = FileOutputStream(outputFile).use { out ->
                val buf = ByteArray(16 * 1024)
                var read: Int
                var downloadedBytes = 0L
                var lastTs = System.currentTimeMillis()
                var lastBytes = 0L
                var firstChunk = true
                while (input.read(buf).also { read = it } != -1) {
                    if (firstChunk) {
                        firstChunk = false
                        if (looksLikeHtmlBytes(buf, read)) {
                            throwCookieFallback(
                                failure = LocalizedException(
                                    text(R.string.download_error_html_response)
                                ),
                                response = resp,
                                isRetry = isRetry,
                            )
                        }
                    }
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
                throw LocalizedException(text(R.string.download_error_empty_file))
            }
            downloaded
        }
    }

    private suspend fun downloadHlsAndMerge(
        candidate: VideoCandidate,
        ua: String,
        concurrency: Int,
        context: Context,
        tempDir: File,
        outputFile: File,
        cookieFallback: CookieFallbackSession,
        onProgress: (doneSeg: Int, totalSeg: Int, bytes: Long, speed: Long, status: DownloadStatus) -> Unit,
        visited: Set<String> = emptySet(),
        depth: Int = 0
    ): Long = coroutineScope {
        val playlistBody = executeWithCookieFallback(
            cookieFallback = cookieFallback,
            candidate = candidate,
            requestUrl = candidate.url,
            ua = ua,
        ) { resp, isRetry ->
            if (resp.code == 401 || resp.code == 403) {
                throwCookieFallback(
                    failure = LocalizedException(
                        text(R.string.download_error_hls_http, resp.code)
                    ),
                    response = resp,
                    isRetry = isRetry,
                )
            }
            if (!resp.isSuccessful) {
                throw LocalizedException(
                    text(R.string.download_error_hls_http, resp.code)
                )
            }
            val body = resp.body?.string().orEmpty()
            val html = isHtmlResponse(resp) || looksLikeHtmlText(body)
            if (!body.trimStart().startsWith("#EXTM3U")) {
                val failure = LocalizedException(
                    text(
                        if (html) {
                            R.string.download_error_html_response
                        } else {
                            R.string.download_error_hls_invalid
                        }
                    )
                )
                if (html) {
                    throwCookieFallback(
                        failure = failure,
                        response = resp,
                        isRetry = isRetry,
                    )
                }
                throw failure
            }
            body
        }

        val lines = playlistBody.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.any { it.startsWith("#EXT-X-KEY:") && !it.contains("METHOD=NONE", true) }) {
            throw LocalizedException(
                text(R.string.download_error_hls_encrypted)
            )
        }

        if (lines.any { it.startsWith("#EXT-X-STREAM-INF:") }) {
            val next = lines.indexOfFirst { it.startsWith("#EXT-X-STREAM-INF:") }
            val subUrl = lines.drop(next + 1).firstOrNull { !it.startsWith("#") }
                ?: throw LocalizedException(
                    text(R.string.download_error_hls_empty)
                )
            val resolved = URI(candidate.url).resolve(subUrl).toString()

            when (HlsPlaylistGuard.validate(candidate.url, resolved, visited, depth)) {
                HlsGuardError.CYCLE -> throw LocalizedException(
                    text(R.string.download_error_hls_cycle)
                )
                HlsGuardError.TOO_DEEP -> throw LocalizedException(
                    text(R.string.download_error_hls_too_deep)
                )
                null -> Unit
            }

            return@coroutineScope downloadHlsAndMerge(
                candidate = candidate.copy(
                    url = resolved,
                    hlsAudioUrl = candidate.hlsAudioUrl.ifBlank {
                        HlsPlaylist.audioUrl(lines, lines[next], candidate.url)
                    },
                ),
                context = context,
                ua = ua,
                concurrency = concurrency,
                tempDir = tempDir,
                outputFile = outputFile,
                cookieFallback = cookieFallback,
                onProgress = onProgress,
                visited = visited + candidate.url,
                depth = depth + 1
            )
        }

        val segments = HlsPlaylist.segments(lines, candidate.url)
        if (segments.isEmpty()) {
            throw LocalizedException(
                text(R.string.download_error_hls_no_segments)
            )
        }

        val segDir = File(tempDir, "segs").apply { mkdirs() }
        val totalSeg = segments.size
        val doneCount = AtomicInteger(0)
        val totalBytes = AtomicLong(0L)
        val startMs = System.currentTimeMillis()
        val semaphore = Semaphore(concurrency.coerceIn(1, 8))

        val jobs = segments.mapIndexed { idx, segment ->
            val segUrl = segment.url
            val range = segment.length?.let {
                "bytes=${segment.offset}-${segment.offset + it - 1}"
            }
            async(Dispatchers.IO) {
                semaphore.withPermit {
                    val segFile = File(
                        segDir,
                        String.format(Locale.US, "%06d.seg", idx)
                    )
                    var lastErr: Exception? = null
                    for (attempt in 0 until 2) {
                        try {
                            val bytes = executeWithCookieFallback(
                                cookieFallback = cookieFallback,
                                candidate = candidate,
                                requestUrl = segUrl,
                                ua = ua,
                                range = range,
                            ) { resp, isRetry ->
                                if (resp.code == 401 || resp.code == 403) {
                                    throwCookieFallback(
                                        failure = LocalizedException(
                                            text(
                                                R.string.download_error_segment_http,
                                                idx,
                                                resp.code
                                            )
                                        ),
                                        response = resp,
                                        isRetry = isRetry,
                                    )
                                }
                                if (!resp.isSuccessful) {
                                    throw LocalizedException(
                                        text(
                                            R.string.download_error_segment_http,
                                            idx,
                                            resp.code
                                        )
                                    )
                                }
                                if (isHtmlResponse(resp)) {
                                    throwCookieFallback(
                                        failure = LocalizedException(
                                            text(R.string.download_error_html_response)
                                        ),
                                        response = resp,
                                        isRetry = isRetry,
                                    )
                                }
                                var bytes = resp.body?.bytes() ?: ByteArray(0)
                                val length = segment.length
                                // 服务器忽略 Range 返回整个文件时，自行截取。
                                if (length != null && resp.code == 200) {
                                    val from = minOf(segment.offset, bytes.size.toLong()).toInt()
                                    val to = minOf(segment.offset + length, bytes.size.toLong()).toInt()
                                    bytes = bytes.copyOfRange(from, to)
                                }
                                if (bytes.isEmpty()) {
                                    throw LocalizedException(
                                        text(
                                            R.string.download_error_segment_empty,
                                            idx
                                        )
                                    )
                                }
                                if (looksLikeHtmlBytes(bytes, bytes.size)) {
                                    throwCookieFallback(
                                        failure = LocalizedException(
                                            text(R.string.download_error_html_response)
                                        ),
                                        response = resp,
                                        isRetry = isRetry,
                                    )
                                }
                                bytes
                            }
                            segFile.writeBytes(bytes)
                            val b = totalBytes.addAndGet(bytes.size.toLong())
                            val d = doneCount.incrementAndGet()
                            val elapsed = ((System.currentTimeMillis() - startMs) / 1000.0).coerceAtLeast(0.1)
                            val speed = (b / elapsed).toLong()
                            onProgress(d, totalSeg, b, speed, DownloadStatus.DOWNLOADING)
                            lastErr = null
                            break
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (e: Exception) {
                            lastErr = e
                            // Do not run the outer network retry again after
                            // the one allowed cookie-fallback attempt.
                            if (cookieFallback.active) break
                        }
                    }
                    if (lastErr != null) throw lastErr
                    segFile
                }
            }
        }

        val files = jobs.awaitAll()
        onProgress(totalSeg, totalSeg, totalBytes.get(), 0L, DownloadStatus.MERGING)

        val audioUrl = candidate.hlsAudioUrl
        val videoFile = if (audioUrl.isBlank()) outputFile else File(tempDir, "video.part")
        var mergedSize = 0L
        FileOutputStream(videoFile).use { out ->
            val buf = ByteArray(32 * 1024)
            files.forEach { f ->
                FileInputStream(f).use { input ->
                    var r: Int
                    while (input.read(buf).also { r = it } != -1) {
                        out.write(buf, 0, r)
                        mergedSize += r
                    }
                }
                // 已写入输出文件的分片立即删除，减少临时空间占用。
                f.delete()
            }
            out.flush()
        }
        if (mergedSize <= 0L) {
            throw LocalizedException(
                text(R.string.download_error_hls_merge_empty)
            )
        }
        if (audioUrl.isBlank()) return@coroutineScope mergedSize

        // 独立音轨：单独下载后与画面合成。
        val audioFile = File(tempDir, "audio.part")
        downloadHlsAndMerge(
            candidate = candidate.copy(url = audioUrl, hlsAudioUrl = ""),
            ua = ua,
            concurrency = concurrency,
            context = context,
            tempDir = File(tempDir, "audio").apply { mkdirs() },
            outputFile = audioFile,
            cookieFallback = cookieFallback,
            onProgress = onProgress,
        )
        onProgress(totalSeg, totalSeg, totalBytes.get(), 0L, DownloadStatus.MERGING)
        YtDlpEngine.muxAudioVideo(context, videoFile, audioFile, outputFile)
        outputFile.length()
    }

    private suspend fun <T> executeWithCookieFallback(
        cookieFallback: CookieFallbackSession,
        candidate: VideoCandidate,
        requestUrl: String,
        ua: String,
        range: String? = null,
        block: (Response, Boolean) -> T,
    ): T {
        fun build() = RequestContext.request(requestUrl, candidate, ua).let { request ->
            if (range == null) request else request.newBuilder().header("Range", range).build()
        }
        if (!cookieFallback.active) {
            val primaryRequest = build()
            try {
                return withCancellableCall(
                    RequestContext.client(candidate).newCall(primaryRequest)
                ) { response ->
                    block(response, false)
                }
            } catch (signal: CookieFallbackSignal) {
                val fallbackUrls = signal.responseUrls.mapNotNull { it.toHttpUrlOrNull() }
                val now = System.currentTimeMillis()
                val canRetry = fallbackUrls.isNotEmpty() &&
                    cookieFallback.all().any { saved ->
                        fallbackUrls.any { saved.matches(it, now) }
                    }
                if (!canRetry) throw signal.failure
                cookieFallback.activate()
            }
        }

        val fallbackRequest = build()
        return withCancellableCall(
            RequestContext.client(candidate, cookieFallback.all()).newCall(fallbackRequest)
        ) { response ->
            block(response, true)
        }
    }

    private fun throwCookieFallback(
        failure: Exception,
        response: Response,
        isRetry: Boolean,
    ): Nothing {
        if (isRetry) throw failure
        throw CookieFallbackSignal(
            failure = failure,
            responseUrls = responseUrlChain(response),
        )
    }

    private fun responseUrlChain(response: Response): List<String> {
        val urls = ArrayList<String>()
        var current: Response? = response
        while (current != null) {
            urls += current.request.url.toString()
            current = current.priorResponse
        }
        return urls
    }

    private fun isHtmlResponse(response: Response): Boolean {
        val type = response.body?.contentType()
        val mediaType = type?.type?.lowercase(Locale.US)
        val subtype = type?.subtype?.lowercase(Locale.US)
        return (mediaType == "text" && subtype == "html") ||
            (mediaType == "application" && subtype == "xhtml+xml")
    }

    private fun looksLikeHtmlText(text: String): Boolean {
        val sample = text.trimStart()
            .take(512)
            .lowercase(Locale.US)
        return sample.startsWith("<!doctype html") ||
            sample.startsWith("<html") ||
            sample.startsWith("<head") ||
            sample.startsWith("<body")
    }

    private fun looksLikeHtmlBytes(bytes: ByteArray, length: Int): Boolean {
        if (length <= 0) return false
        val sampleLength = minOf(length, bytes.size, 512)
        val sample = String(
            bytes,
            0,
            sampleLength,
            Charsets.ISO_8859_1,
        ).trimStart().lowercase(Locale.US)
        return sample.startsWith("<!doctype html") ||
            sample.startsWith("<html") ||
            sample.startsWith("<head") ||
            sample.startsWith("<body")
    }

    private class CookieFallbackSignal(
        val failure: Exception,
        val responseUrls: List<String>,
    ) : Exception(failure)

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
                ?: throw LocalizedException(
                    text(R.string.download_error_media_store_write)
                )
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input -> input.copyTo(out) }
                } ?: throw LocalizedException(
                    text(R.string.download_error_media_store_stream)
                )

                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                val updated = resolver.update(uri, values, null, null)
                if (updated <= 0) {
                    throw LocalizedException(
                        text(R.string.download_error_media_store_save)
                    )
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
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                dest
            ) to dest.absolutePath
        }
    }

    fun formatSize(bytes: Long): String = when {
        bytes < 0 -> "—"
        bytes >= 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
        else -> "$bytes B"
    }

    fun formatDuration(sec: Int): String {
        if (sec <= 0) return ""
        val h = sec / 3600
        val m = (sec % 3600) / 60
        val s = sec % 60
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }
}
