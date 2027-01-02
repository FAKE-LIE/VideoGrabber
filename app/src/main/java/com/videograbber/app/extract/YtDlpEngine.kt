
package com.videograbber.app.extract

import android.content.Context
import android.os.Build
import com.videograbber.app.R
import com.videograbber.app.data.CookieSecureStorage
import com.videograbber.app.data.PlatformCookieHeader
import com.videograbber.app.data.PlatformCookieStore
import com.videograbber.app.domain.model.ExtractResult
import com.videograbber.app.domain.model.PlatformCookieSite
import com.videograbber.app.domain.model.PreferredQuality
import com.videograbber.app.domain.model.VideoCandidate
import com.videograbber.app.domain.model.VideoStreamType
import com.videograbber.app.i18n.LocalizedException
import com.videograbber.app.i18n.UiText
import com.videograbber.app.i18n.text
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.concurrent.thread

/**
 * 本地 yt-dlp + FFmpeg 引擎封装。
 * 支持主流平台的公开、非 DRM 媒体解析、音视频合并、音频提取与 GIF 转换。
 *
 * 合规说明：拒绝 DRM 保护格式，不提供 DRM 解密或绕过功能。
 */
object YtDlpEngine {

    private val initMutex = Mutex()

    /**
     * 与 [runCatching] 相同，但协程取消异常必须继续向上传播，
     * 不能被当作普通执行失败处理。
     */
    private inline fun <T> runCatchingCancellable(block: () -> T): Result<T> =
        runCatching(block).onFailure { error ->
            if (error is CancellationException) throw error
        }

    @Volatile
    private var isReady = false

    suspend fun ensureInitialized(context: Context): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (isReady) return@withContext Result.success(Unit)

            initMutex.withLock {
                if (isReady) return@withContext Result.success(Unit)

                runCatchingCancellable {
                    val appCtx = context.applicationContext
                    cleanupStaleCookieFiles(appCtx)
                    YoutubeDL.getInstance().init(appCtx)
                    FFmpeg.getInstance().init(appCtx)
                    isReady = true
                }
            }
        }

    fun isInitialized(): Boolean = isReady

    /**
     * 清理上一次进程异常结束后遗留的 Cookie 明文临时文件。
     *
     * 只处理 noBackupFilesDir/ytdlp-cookie-temp 目录中符合
     * cookies-*.txt 命名规则的普通文件，不触碰加密 Cookie 存储。
     * 如果残留文件无法删除，则阻止引擎初始化，避免继续运行时忽略
     * 已知的明文 Cookie 残留。
     */
    private fun cleanupStaleCookieFiles(context: Context) {
        val noBackupDir = context.noBackupFilesDir.canonicalFile
        val tempDir = File(noBackupDir, "ytdlp-cookie-temp")

        if (!tempDir.exists()) return

        val canonicalTempDir = tempDir.canonicalFile
        val expectedPath = File(noBackupDir, "ytdlp-cookie-temp").canonicalPath

        if (!tempDir.isDirectory || canonicalTempDir.path != expectedPath) {
            throw LocalizedException(text(R.string.ytdlp_temp_dir_invalid))
        }

        val staleFiles = tempDir.listFiles()
            ?: throw LocalizedException(text(R.string.ytdlp_temp_dir_read_failed))

        staleFiles
            .filter { file ->
                file.name.startsWith("cookies-") &&
                    file.name.endsWith(".txt") &&
                    file.isFile &&
                    file.canonicalFile.parentFile == canonicalTempDir
            }
            .forEach { file ->
                // 尽力覆盖旧明文；覆盖不构成可靠的安全擦除保证。
                runCatching {
                    FileOutputStream(file).use { output ->
                        val zeros = ByteArray(8192)
                        var remaining = file.length()

                        while (remaining > 0L) {
                            val count = minOf(
                                zeros.size.toLong(),
                                remaining
                            ).toInt()

                            output.write(zeros, 0, count)
                            remaining -= count
                        }

                        output.flush()
                        output.fd.sync()
                        zeros.fill(0)
                    }
                }

                if (!file.delete() && file.exists()) {
                    throw LocalizedException(
                        text(R.string.ytdlp_temp_file_delete_failed)
                    )
                }
            }

        // 目录为空时一并删除；目录删除失败不影响后续重新创建。
        if (tempDir.exists() && tempDir.list()?.isEmpty() == true) {
            tempDir.delete()
        }
    }

    suspend fun getVersion(context: Context): String =
        withContext(Dispatchers.IO) {
            if (!isReady) return@withContext ""

            runCatchingCancellable {
                YoutubeDL.getInstance()
                    .version(context.applicationContext)
                    .orEmpty()
            }
                .getOrDefault("")
                .ifBlank { "" }
        }

    suspend fun updateEngine(context: Context): Result<UiText> =
        withContext(Dispatchers.IO) {
            ensureInitialized(context).getOrElse {
                return@withContext Result.failure(it)
            }

            runCatchingCancellable {
                val status = YoutubeDL.getInstance().updateYoutubeDL(
                    context.applicationContext,
                    YoutubeDL.UpdateChannel.STABLE
                )

                val ver = getVersion(context)

                when (status) {
                    YoutubeDL.UpdateStatus.DONE ->
                        if (ver.isBlank()) {
                            text(R.string.ytdlp_update_done_no_version)
                        } else {
                            text(R.string.ytdlp_update_done, ver)
                        }

                    YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE ->
                        if (ver.isBlank()) {
                            text(R.string.ytdlp_update_already_latest_no_version)
                        } else {
                            text(R.string.ytdlp_update_already_latest, ver)
                        }

                    else -> if (ver.isBlank()) {
                        text(R.string.ytdlp_update_complete_no_version)
                    } else {
                        text(R.string.ytdlp_update_complete, ver)
                    }
                }
            }
        }

    /**
     * 在 yt-dlp 任务期间临时解密 Cookie。
     *
     * Cookie 原始加密文件始终保留在安全存储中。
     * 临时明文文件放在应用私有的 noBackupFilesDir 中。
     * 每个任务使用独立临时文件，避免并发任务互相覆盖。
     *
     * 任务结束后尽力覆盖并删除临时文件，同时清理内存中的明文数组。
     */
    private inline fun <T> withDecryptedCookieFile(
        context: Context,
        platformSite: PlatformCookieSite? = null,
        block: (File?) -> T
    ): T {

        val storage = CookieSecureStorage(
            context.applicationContext
        )

        val globalCookies = storage.readCookies()
        val platformCookie = platformSite?.let { site ->
            runCatching {
                PlatformCookieStore(context.applicationContext).readCookie(site)
            }.getOrNull()
        }
        val plaintext = PlatformCookieHeader.mergeNetscape(
            globalCookieFile = globalCookies,
            site = platformSite,
            platformCookieHeader = platformCookie,
        )
        if (plaintext == null) {
            globalCookies?.fill(0)
            return block(null)
        }

        var tempFile: File? = null

        try {
            val tempDir = File(
                context.applicationContext.noBackupFilesDir,
                "ytdlp-cookie-temp"
            )

            if (!tempDir.exists() && !tempDir.mkdirs()) {
                throw LocalizedException(text(R.string.ytdlp_temp_dir_create_failed))
            }

            if (!tempDir.isDirectory) {
                throw LocalizedException(text(R.string.ytdlp_temp_dir_unavailable))
            }

            val file = File.createTempFile(
                "cookies-",
                ".txt",
                tempDir
            )

            tempFile = file

            if (!file.setReadable(false, false) ||
                !file.setReadable(true, true)
            ) {
                throw LocalizedException(text(R.string.ytdlp_temp_file_permissions))
            }

            FileOutputStream(file).use { output ->
                output.write(plaintext)
                output.flush()
                output.fd.sync()
            }

            return block(file)

        } finally {

            plaintext.fill(0)
            globalCookies?.fill(0)

            tempFile?.let { file ->
                if (file.exists()) {

                    // 尽力覆盖临时明文，不将其视为可靠的安全擦除保证。
                    runCatching {
                        FileOutputStream(file).use { output ->
                            val zeros = ByteArray(8192)
                            var remaining = file.length()

                            while (remaining > 0L) {
                                val count = minOf(
                                    zeros.size.toLong(),
                                    remaining
                                ).toInt()

                                output.write(zeros, 0, count)
                                remaining -= count
                            }

                            output.flush()
                            output.fd.sync()
                            zeros.fill(0)
                        }
                    }

                    file.delete()
                }
            }
        }
    }

    internal fun applyCookieOption(
        request: YoutubeDLRequest,
        cookieFile: File?,
    ) {
        if (cookieFile != null) {
            request.addOption("--cookies", cookieFile.absolutePath)
        }
    }

    suspend fun extractInfo(
        context: Context,
        url: String,
        platformName: String,
        preferredQuality: PreferredQuality
    ): ExtractResult = withContext(Dispatchers.IO) {

        ensureInitialized(context).getOrElse { err ->
            val detail: UiText = when (err) {
                is LocalizedException -> err.uiText
                else -> UiText.Raw(
                    err.message ?: err.javaClass.simpleName
                )
            }
            return@withContext ExtractResult(
                sourceUrl = url,
                pageTitle = "",
                platformName = platformName,
                errorMessage = text(R.string.ytdlp_init_failed, detail)
            )
        }

        val req = YoutubeDLRequest(url).apply {
            addOption("--dump-single-json")
            addOption("--no-playlist")
            addOption("--no-warnings")
            addOption("--skip-download")
            addOption("--socket-timeout", "20")
        }

        val output = runCatchingCancellable {

            withDecryptedCookieFile(
                context = context,
                platformSite = PlatformCookieSite.fromPlatformName(platformName),
            ) { cookieFile ->

                applyCookieOption(req, cookieFile)

                // youtubedl-android 0.18.1 的 execute() 是阻塞调用；
                // 协程取消时通过线程中断让它销毁 yt-dlp 子进程并抛出取消异常。
                runInterruptible {
                    YoutubeDL.getInstance()
                        .execute(
                            req,
                            "probe_${System.currentTimeMillis()}"
                        )
                        .out
                }
            }

        }.getOrElse { err ->
            if (err is LocalizedException) {
                return@withContext ExtractResult(
                    sourceUrl = url,
                    pageTitle = "",
                    platformName = platformName,
                    errorMessage = err.uiText
                )
            }

            val msg = err.message.orEmpty()

            val errorLines = msg.lineSequence()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toList()

            val friendly: UiText = when {
                msg.contains("DRM", ignoreCase = true) ->
                    text(R.string.ytdlp_error_drm)

                msg.contains("Private video", ignoreCase = true) ->
                    text(R.string.ytdlp_error_private)

                msg.contains("Sign in to confirm", ignoreCase = true) ||
                    msg.contains("login required", ignoreCase = true) ||
                    msg.contains("authentication required", ignoreCase = true) ->
                    text(R.string.ytdlp_error_login)

                msg.contains("not available in your country", ignoreCase = true) ||
                    msg.contains("geo-restricted", ignoreCase = true) ||
                    msg.contains("blocked in your country", ignoreCase = true) ->
                    text(R.string.ytdlp_error_region)

                errorLines.isNotEmpty() ->
                    text(
                        R.string.ytdlp_real_error,
                        UiText.Raw(
                            errorLines.takeLast(6)
                                .joinToString("\n")
                                .take(1000)
                        )
                    )

                else ->
                    text(R.string.ytdlp_error_no_details)
            }

            return@withContext ExtractResult(
                sourceUrl = url,
                pageTitle = "",
                platformName = platformName,
                errorMessage = friendly
            )
        }

        val json = runCatchingCancellable {
            JSONObject(output)
        }.getOrElse {
            return@withContext ExtractResult(
                sourceUrl = url,
                pageTitle = "",
                platformName = platformName,
                errorMessage = text(R.string.ytdlp_invalid_response)
            )
        }

        val rawTitle = json.optString("title")
            .ifBlank { VideoExtractor.guessNameFromUrl(url) }

        val uploader = json.optString("uploader")
            .ifBlank { json.optString("channel") }

        val thumb = json.optString("thumbnail")
        val durationSec = json.optDouble("duration", 0.0).toInt()
        val formats = json.optJSONArray("formats") ?: JSONArray()

        var hasPlayableVideo = false
        var hasDrmOnly = false
        var hasAudio = false

        val heightBestSize = linkedMapOf<Int, Long>()
        // 画质档位按短边计算：竖屏 1080×1920 属于 1080P。
        var isPortrait = false

        for (i in 0 until formats.length()) {
            val f = formats.optJSONObject(i) ?: continue

            val hasDrm =
                f.optBoolean("has_drm", false) ||
                    f.optString("has_drm").equals("true", true) ||
                    f.optString("has_drm").equals("maybe", true)

            if (hasDrm) {
                hasDrmOnly = true
                continue
            }

            val vcodec = f.optString("vcodec", "none")
            val acodec = f.optString("acodec", "none")
            val height = f.optInt("height", 0)

            val fsize = f.optLong(
                "filesize",
                f.optLong("filesize_approx", -1L)
            )

            if (vcodec != "none" && height > 0) {
                hasPlayableVideo = true

                val width = f.optInt("width", 0)
                if (width in 1 until height) isPortrait = true
                val shortSide = if (width > 0) minOf(width, height) else height

                val prev = heightBestSize[shortSide] ?: -1L

                if (fsize > prev) {
                    heightBestSize[shortSide] = fsize
                }
            }

            if (acodec != "none") {
                hasAudio = true
            }
        }

        if (!hasPlayableVideo && hasDrmOnly) {
            return@withContext ExtractResult(
                sourceUrl = url,
                pageTitle = rawTitle,
                platformName = platformName,
                authorName = uploader,
                coverUrl = thumb,
                durationSec = durationSec,
                tipMessage = text(R.string.ytdlp_drm_tip)
            )
        }

        val candidates = mutableListOf<VideoCandidate>()

        // yt-dlp 的过滤条件：竖屏视频的短边是宽度。
        val side = if (isPortrait) "width" else "height"

        val bestSelector = when (preferredQuality) {
            PreferredQuality.BEST ->
                "bestvideo[ext=mp4]+bestaudio[ext=m4a]/bestvideo+bestaudio/best"

            PreferredQuality.P1080 ->
                "bestvideo[$side<=1080][ext=mp4]+bestaudio[ext=m4a]/bestvideo[$side<=1080]+bestaudio/best[$side<=1080]/best"

            PreferredQuality.P720 ->
                "bestvideo[$side<=720][ext=mp4]+bestaudio[ext=m4a]/bestvideo[$side<=720]+bestaudio/best[$side<=720]/best"
        }

        candidates.add(
            VideoCandidate(
                url = url,
                title = rawTitle,
                qualityLabel = when (preferredQuality) {
                    PreferredQuality.BEST ->
                        "最高原画质（自动合并）"

                    PreferredQuality.P1080 ->
                        "默认 1080P（自动合并）"

                    PreferredQuality.P720 ->
                        "默认 720P（自动合并）"
                },
                streamType = VideoStreamType.YTDLP_VIDEO,
                durationSec = durationSec,
                coverUrl = thumb,
                sourceTag = "yt-dlp · FFmpeg 合并",
                platformName = platformName,
                useYtDlpEngine = true,
                ytFormatSelector = bestSelector
            )
        )

        val standardHeights = listOf(2160, 1440, 1080, 720, 480, 360)

        val availableTiers = heightBestSize.keys
            .filter { h ->
                standardHeights.any {
                    kotlin.math.abs(h - it) <= 20
                }
            }
            .sortedDescending()
            .distinctBy { h ->
                standardHeights.minByOrNull {
                    kotlin.math.abs(h - it)
                }
            }
            .take(5)

        availableTiers.forEach { h ->

            val label = when {
                h >= 2160 -> "4K (${h}P) 原画"
                h >= 1440 -> "2K (${h}P) 超清"
                h >= 1080 -> "1080P 全高清"
                h >= 720 -> "720P 高清"
                h >= 480 -> "480P 标清"
                else -> "${h}P 流畅"
            }

            val approxSize = heightBestSize[h] ?: -1L

            candidates.add(
                VideoCandidate(
                    url = url,
                    title = rawTitle,
                    qualityLabel = label,
                    streamType = VideoStreamType.YTDLP_VIDEO,
                    contentLength = approxSize,
                    durationSec = durationSec,
                    coverUrl = thumb,
                    sourceTag = "yt-dlp 指定画质",
                    platformName = platformName,
                    useYtDlpEngine = true,
                    ytFormatSelector =
                        "bestvideo[$side<=$h]+bestaudio/best[$side<=$h]/best"
                )
            )
        }

        if (hasAudio) {
            candidates.add(
                VideoCandidate(
                    url = url,
                    title = rawTitle,
                    qualityLabel = "仅提取原声音频 (M4A)",
                    streamType = VideoStreamType.YTDLP_AUDIO,
                    durationSec = durationSec,
                    coverUrl = thumb,
                    sourceTag = "yt-dlp 音频提取",
                    platformName = platformName,
                    useYtDlpEngine = true,
                    ytFormatSelector = "bestaudio[ext=m4a]/bestaudio/best"
                )
            )
        }

        ExtractResult(
            sourceUrl = url,
            pageTitle = rawTitle,
            platformName = platformName,
            authorName = uploader,
            coverUrl = thumb,
            durationSec = durationSec,
            candidates = candidates
        )
    }

    /**
     * 使用 yt-dlp 下载并自动调用内置 FFmpeg 合并音视频或提取音频。
     */
    suspend fun downloadMedia(
        context: Context,
        candidate: VideoCandidate,
        outputDir: File,
        processId: String,
        onProgress: (percent: Float, detail: UiText, merging: Boolean) -> Unit
    ): File = withContext(Dispatchers.IO) {

        ensureInitialized(context).getOrThrow()
        outputDir.mkdirs()

        val safeBase = VideoExtractor.sanitizeBaseName(candidate.title)

        val outTemplate =
            File(outputDir, "$safeBase.%(ext)s").absolutePath

        val req = YoutubeDLRequest(candidate.url).apply {
            addOption("--no-playlist")
            addOption("--no-warnings")
            addOption("--newline")
            addOption("--no-mtime")

            addOption(
                "-f",
                candidate.ytFormatSelector.ifBlank {
                    "bestvideo+bestaudio/best"
                }
            )

            if (candidate.streamType == VideoStreamType.YTDLP_AUDIO) {
                addOption("-x")
                addOption("--audio-format", "m4a")
                addOption("--audio-quality", "0")
            } else {
                addOption("--merge-output-format", "mp4")
            }

            addOption("-o", outTemplate)
        }

        val resp = withDecryptedCookieFile(
            context = context,
            platformSite = PlatformCookieSite.fromPlatformName(candidate.platformName),
        ) { cookieFile ->

            applyCookieOption(req, cookieFile)

            YoutubeDL.getInstance().execute(req, processId) {
                progress, etaInSeconds, line ->

                val p = progress.coerceIn(0f, 100f)
                val merging = line.contains("[Merger]", true) ||
                    line.contains("[ffmpeg]", true)

                val detail: UiText = when {
                    merging -> text(R.string.ytdlp_progress_merging)
                    p > 0f && etaInSeconds > 0 ->
                        text(
                            R.string.ytdlp_progress_percent_eta,
                            p.toInt(),
                            etaInSeconds
                        )
                    p > 0f -> UiText.Raw("${p.toInt()}%")
                    etaInSeconds > 0 ->
                        text(R.string.ytdlp_progress_eta, etaInSeconds)
                    else -> text(R.string.ytdlp_progress_fetching)
                }

                onProgress(p, detail, merging)
            }
        }

        if (resp.exitCode != 0) {
            throw LocalizedException(
                text(R.string.ytdlp_download_exit, resp.exitCode)
            )
        }

        val files = outputDir.listFiles()
            ?.filter {
                it.isFile &&
                    it.length() > 0L &&
                    !it.name.endsWith(".part") &&
                    !it.name.endsWith(".ytdl")
            }
            ?.sortedByDescending {
                it.lastModified()
            }
            ?: emptyList()

        files.firstOrNull()
            ?: throw LocalizedException(text(R.string.ytdlp_no_media))
    }

    /**
     * 使用内置 FFmpeg 将 MP4 转换为高画质真 GIF。
     */
    suspend fun convertMp4ToGif(
        context: Context,
        inputMp4: File,
        outputGif: File
    ): File = runFfmpeg(
        context,
        listOf(
            "-i", inputMp4.absolutePath,
            "-vf",
            "fps=15,scale='min(720,iw)':-1:flags=lanczos,split[s0][s1];[s0]palettegen=stats_mode=diff[p];[s1][p]paletteuse=dither=bayer:bayer_scale=3",
            "-loop", "0",
        ),
        outputGif,
        R.string.gif_convert_failed,
    )

    /** 把独立的画面与音轨无损合成为一个 TS 文件。 */
    suspend fun muxAudioVideo(
        context: Context,
        video: File,
        audio: File,
        output: File
    ): File = runFfmpeg(
        context,
        listOf(
            "-i", video.absolutePath,
            "-i", audio.absolutePath,
            "-map", "0:v:0", "-map", "1:a:0",
            "-c", "copy", "-f", "mpegts",
        ),
        output,
        R.string.hls_mux_failed,
    )

    private suspend fun runFfmpeg(
        context: Context,
        args: List<String>,
        outputFile: File,
        errorRes: Int
    ): File = withContext(Dispatchers.IO) {

        ensureInitialized(context).getOrThrow()

        val ffmpegPath = File(
            context.applicationInfo.nativeLibraryDir,
            "libffmpeg.so"
        )

        val cmd = listOf(
            if (ffmpegPath.exists()) ffmpegPath.absolutePath else "ffmpeg",
            "-y",
        ) + args + outputFile.absolutePath

        val pb = ProcessBuilder(cmd)
            .redirectErrorStream(true)

        val packagesDir = File(
            context.noBackupFilesDir,
            "youtubedl-android/packages"
        )

        val ldPaths = listOf(
            File(packagesDir, "ffmpeg/usr/lib").absolutePath,
            File(packagesDir, "python/usr/lib").absolutePath,
            context.applicationInfo.nativeLibraryDir
        )

        pb.environment()["LD_LIBRARY_PATH"] =
            ldPaths.joinToString(":")

        val process = pb.start()
        val logStream = process.inputStream

        val output = StringBuffer()
        val reader = thread {
            runCatching {
                logStream.bufferedReader().forEachLine {
                    output.appendLine(it)
                }
            }
        }

        val code = try {
            runInterruptible {
                val exit = process.waitFor()
                reader.join()  // 必须在 destroy() 之前读完日志
                exit
            }
        } finally {
            runCatching { process.destroy() }

            // 关闭管道，解除取消时日志读取线程可能处于的阻塞。
            runCatching { logStream.close() }

            // 最多等 3 秒让 FFmpeg 退出
            val deadline = System.nanoTime() + 3_000_000_000L
            while (runCatching { process.exitValue() }.isFailure &&
                System.nanoTime() < deadline
            ) {
                try {
                    Thread.sleep(50)
                } catch (_: InterruptedException) {
                    // 不向外抛，避免覆盖 CancellationException
                }
            }

            if (runCatching { process.exitValue() }.isFailure &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ) {
                runCatching { process.destroyForcibly() }
            }

            // 取消路径也等待日志线程结束，避免遗留后台线程。
            if (runCatching { reader.join(1_000L) }.isFailure || reader.isAlive) {
                runCatching { reader.interrupt() }
                runCatching { reader.join(1_000L) }
            }
        }

        val log = output.toString()

        if (
            code != 0 ||
            !outputFile.exists() ||
            outputFile.length() == 0L
        ) {
            throw LocalizedException(
                text(
                    errorRes,
                    code,
                    UiText.Raw(log.takeLast(120))
                )
            )
        }

        outputFile
    }

    fun cancel(processId: String) {
        runCatching {
            YoutubeDL.getInstance().destroyProcessById(processId)
        }
    }
}
