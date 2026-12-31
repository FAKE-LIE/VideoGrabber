
package com.videograbber.app.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.videograbber.app.data.AppSettings
import com.videograbber.app.data.AppStorage
import com.videograbber.app.data.CookieSecureStorage
import com.videograbber.app.data.DownloadStatus
import com.videograbber.app.data.DownloadTask
import com.videograbber.app.data.ExtractResult
import com.videograbber.app.data.GitHubCookieRepository
import com.videograbber.app.data.LogStore
import com.videograbber.app.data.ParseHistoryItem
import com.videograbber.app.data.TokenSecureStorage
import com.videograbber.app.data.VideoCandidate
import com.videograbber.app.data.YtDlpStatus
import com.videograbber.app.download.DownloadEngine
import com.videograbber.app.extract.VideoExtractor
import com.videograbber.app.extract.YtDlpEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MainUiState(
    val inputUrl: String = "",
    val detectedPlatform: String = "",
    val isExtracting: Boolean = false,
    val extractResult: ExtractResult? = null,
    val history: List<ParseHistoryItem> = emptyList(),
    val activeTasks: List<DownloadTask> = emptyList(),
    val completedTasks: List<DownloadTask> = emptyList(),
    val sniffedVideos: List<VideoCandidate> = emptyList(),
    val snifferUrl: String = "",
    val settings: AppSettings = AppSettings(),
    val ytDlpStatus: YtDlpStatus = YtDlpStatus(),

    // GitHub Cookie management state
    val cookieTokenSaved: Boolean = false,
    val cookieSaved: Boolean = false,
    val cookieBusy: Boolean = false,
    val cookieConnectionMessage: String =
        "尚未测试连接 / Connection not tested",
    val cookieLastUpdatedAt: Long? = null
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val storage = AppStorage(app)

    private val tokenStorage = TokenSecureStorage(app)

    private val cookieStorage = CookieSecureStorage(app)

    private val cookieRepository = GitHubCookieRepository(app)

    private val _uiState = MutableStateFlow(
        MainUiState(
            history = storage.loadHistory(),
            completedTasks = storage.loadCompleted(),
            settings = storage.loadSettings(),
            cookieTokenSaved = tokenStorage.hasToken(),
            cookieSaved = cookieStorage.hasCookies()
        )
    )

    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    private val downloadJobs = mutableMapOf<String, Job>()

    private fun log(
        level: String,
        category: String,
        message: String,
        error: Throwable? = null
    ) {
        LogStore.add(
            context = getApplication(),
            level = level,
            category = category,
            message = message,
            error = error
        )
    }

    /**
     * 展开异常原因链，显示更新库隐藏的真实错误。
     */
    private fun describeUpdateError(error: Throwable): String {
        val details = generateSequence(error) { it.cause }
            .take(6)
            .map { cause ->
                val message = cause.message?.trim().orEmpty()
                if (message.isBlank()) {
                    cause.javaClass.simpleName
                } else {
                    "${cause.javaClass.simpleName}: $message"
                }
            }
            .distinct()
            .joinToString(" <- ")

        return details.ifBlank { "未知错误" }.take(500)
    }

    // ---------------------------------------------------------
    // GitHub Cookie management
    // ---------------------------------------------------------

    /**
     * Securely saves the GitHub Token.
     * Token is encrypted with Android Keystore.
     */
    fun saveGitHubToken(token: String) {
        if (_uiState.value.cookieBusy) return

        val normalizedToken = token.trim()

        if (normalizedToken.isBlank()) {
            _toast.tryEmit(
                "请输入 GitHub Token / Please enter a GitHub Token"
            )
            return
        }

        _uiState.update {
            it.copy(
                cookieBusy = true,
                cookieConnectionMessage =
                    "正在安全保存 Token / Saving Token securely..."
            )
        }

        launchCookieOperation {
            try {
                withContext(Dispatchers.IO) {
                    tokenStorage.saveToken(normalizedToken)
                }

                _uiState.update {
                    it.copy(
                        cookieTokenSaved = true,
                        cookieBusy = false,
                        cookieConnectionMessage =
                            "Token 已加密保存 / Token saved securely"
                    )
                }

                _toast.tryEmit(
                    "Token 已安全保存 / Token saved securely"
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        cookieBusy = false,
                        cookieConnectionMessage =
                            "Token 保存失败 / Failed to save Token"
                    )
                }

                _toast.tryEmit(
                    "Token 保存失败，请检查后重试 / Failed to save Token"
                )
            }
        }
    }

    /**
     * Deletes the locally encrypted GitHub Token.
     */
    fun deleteGitHubToken() {
        if (_uiState.value.cookieBusy) return

        _uiState.update {
            it.copy(
                cookieBusy = true,
                cookieConnectionMessage =
                    "正在删除 Token / Deleting Token..."
            )
        }

        launchCookieOperation {
            try {
                withContext(Dispatchers.IO) {
                    tokenStorage.deleteToken()
                }

                _uiState.update {
                    it.copy(
                        cookieTokenSaved = false,
                        cookieBusy = false,
                        cookieConnectionMessage =
                            "Token 已删除 / Token deleted"
                    )
                }

                _toast.tryEmit(
                    "Token 已删除 / Token deleted"
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        cookieBusy = false,
                        cookieConnectionMessage =
                            "Token 删除失败 / Failed to delete Token"
                    )
                }

                _toast.tryEmit(
                    "Token 删除失败 / Failed to delete Token"
                )
            }
        }
    }

    /**
     * Tests access to the private GitHub Cookie repository.
     */
    fun testGitHubCookieConnection() {
        if (_uiState.value.cookieBusy) return

        if (!_uiState.value.cookieTokenSaved) {
            _uiState.update {
                it.copy(
                    cookieConnectionMessage =
                        "请先保存 Token / Please save a Token first"
                )
            }

            _toast.tryEmit(
                "请先保存 GitHub Token / Please save a GitHub Token first"
            )
            return
        }

        _uiState.update {
            it.copy(
                cookieBusy = true,
                cookieConnectionMessage =
                    "正在测试 GitHub 连接 / Testing GitHub connection..."
            )
        }

        launchCookieOperation {
            try {
                val result = cookieRepository.testConnection()

                val message = if (result.success) {
                    "连接成功 / Connected successfully"
                } else {
                    "连接失败 / Connection failed：${result.message}"
                }

                _uiState.update {
                    it.copy(
                        cookieBusy = false,
                        cookieConnectionMessage = message
                    )
                }

                _toast.tryEmit(message)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        cookieBusy = false,
                        cookieConnectionMessage =
                            "连接异常 / Connection error"
                    )
                }

                _toast.tryEmit(
                    "GitHub 连接异常 / GitHub connection error"
                )
            }
        }
    }

    /**
     * Downloads, validates and encrypts cookies.txt.
     */
    fun updateGitHubCookies() {
        if (_uiState.value.cookieBusy) return

        if (!_uiState.value.cookieTokenSaved) {
            _uiState.update {
                it.copy(
                    cookieConnectionMessage =
                        "请先保存 Token / Please save a Token first"
                )
            }

            _toast.tryEmit(
                "请先保存 GitHub Token / Please save a GitHub Token first"
            )
            return
        }

        _uiState.update {
            it.copy(
                cookieBusy = true,
                cookieConnectionMessage =
                    "正在下载 Cookie / Downloading cookies..."
            )
        }

        launchCookieOperation {
            try {
                val result = cookieRepository.downloadAndSaveCookies()

                result.fold(
                    onSuccess = { size ->
                        val now = System.currentTimeMillis()

                        _uiState.update {
                            it.copy(
                                cookieSaved = true,
                                cookieBusy = false,
                                cookieLastUpdatedAt = now,
                                cookieConnectionMessage =
                                    "Cookie 更新成功 / Cookies updated successfully"
                            )
                        }

                        _toast.tryEmit(
                            "Cookie 更新成功，文件大小：${size} 字节 / Cookies updated: $size bytes"
                        )
                    },
                    onFailure = { error ->
                        val detail = error.message
                            ?: "未知错误 / Unknown error"

                        _uiState.update {
                            it.copy(
                                cookieBusy = false,
                                cookieConnectionMessage =
                                    "Cookie 更新失败 / Update failed：$detail"
                            )
                        }

                        _toast.tryEmit(
                            "Cookie 更新失败 / Cookie update failed：$detail"
                        )
                    }
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        cookieBusy = false,
                        cookieConnectionMessage =
                            "Cookie 更新异常 / Cookie update error"
                    )
                }

                _toast.tryEmit(
                    "Cookie 更新异常 / Cookie update error"
                )
            }
        }
    }

    /**
     * Deletes locally encrypted cookies.
     * Does not delete the GitHub Token.
     */
    fun deleteGitHubCookies() {
        if (_uiState.value.cookieBusy) return

        _uiState.update {
            it.copy(
                cookieBusy = true,
                cookieConnectionMessage =
                    "正在删除本地 Cookie / Deleting local cookies..."
            )
        }

        launchCookieOperation {
            try {
                val result = cookieRepository.deleteSavedCookies()

                result.fold(
                    onSuccess = {
                        _uiState.update {
                            it.copy(
                                cookieSaved = false,
                                cookieBusy = false,
                                cookieLastUpdatedAt = null,
                                cookieConnectionMessage =
                                    "本地 Cookie 已删除 / Local cookies deleted"
                            )
                        }

                        _toast.tryEmit(
                            "本地 Cookie 已删除 / Local cookies deleted"
                        )
                    },
                    onFailure = {
                        _uiState.update {
                            it.copy(
                                cookieBusy = false,
                                cookieConnectionMessage =
                                    "Cookie 删除失败 / Failed to delete cookies"
                            )
                        }

                        _toast.tryEmit(
                            "Cookie 删除失败 / Failed to delete cookies"
                        )
                    }
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        cookieBusy = false,
                        cookieConnectionMessage =
                            "Cookie 删除异常 / Cookie deletion error"
                    )
                }

                _toast.tryEmit(
                    "Cookie 删除异常 / Cookie deletion error"
                )
            }
        }
    }

    /**
     * Runs one Cookie operation and always releases the shared busy state,
     * including when the coroutine is cancelled.
     */
    private fun launchCookieOperation(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } finally {
                _uiState.update {
                    if (it.cookieBusy) it.copy(cookieBusy = false) else it
                }
            }
        }
    }

    // ---------------------------------------------------------
    // Existing application functions
    // ---------------------------------------------------------

    fun updateInput(text: String) {
        val url = VideoExtractor.extractFirstUrl(text)
        val platform = if (url != null) VideoExtractor.detectPlatform(url) else ""
        _uiState.update {
            it.copy(inputUrl = text, detectedPlatform = platform)
        }
    }

    fun clearInput() {
        _uiState.update {
            it.copy(inputUrl = "", detectedPlatform = "", extractResult = null)
        }
    }

    fun parseCurrentInput() {
        val raw = _uiState.value.inputUrl.trim()

        if (raw.isBlank()) {
            _toast.tryEmit("请先粘贴视频、GIF 或图片链接")
            return
        }

        val settings = _uiState.value.settings

        log("INFO", "解析", "开始解析：$raw")

        viewModelScope.launch {
            _uiState.update {
                it.copy(isExtracting = true, extractResult = null)
            }

            try {
                val result = VideoExtractor.extract(
                    context = getApplication(),
                    rawInput = raw,
                    useDesktopUa = settings.useDesktopUserAgent,
                    engineMode = settings.engineMode,
                    preferredQuality = settings.preferredQuality,
                    xGifMode = settings.xGifMode
                )

                if (YtDlpEngine.isInitialized()) {
                    val ver = YtDlpEngine.getVersion(getApplication())

                    _uiState.update {
                        it.copy(
                            ytDlpStatus = it.ytDlpStatus.copy(
                                initialized = true,
                                version = ver,
                                message = "已就绪 ($ver)"
                            )
                        )
                    }
                }

                _uiState.update { state ->
                    val newHistory =
                        if (result.errorMessage == null && result.candidates.isNotEmpty()) {
                            val item = ParseHistoryItem(
                                url = result.sourceUrl,
                                title = result.pageTitle.ifBlank { result.sourceUrl },
                                count = result.candidates.size,
                                platformName = result.platformName
                            )

                            (listOf(item) + state.history.filterNot {
                                it.url == item.url
                            }).take(20).also(storage::saveHistory)
                        } else {
                            state.history
                        }

                    state.copy(
                        isExtracting = false,
                        extractResult = result,
                        history = newHistory
                    )
                }

                when {
                    result.errorMessage != null -> {
                        log("ERROR", "解析", "解析失败：${result.errorMessage}")
                        _toast.tryEmit(result.errorMessage)
                    }

                    result.candidates.isEmpty() -> {
                        log(
                            "WARN",
                            "解析",
                            "没有提取到媒体地址：${result.sourceUrl}"
                        )
                        _toast.tryEmit(
                            result.tipMessage ?: "未提取到地址，可试试「网页嗅探」"
                        )
                    }

                    else -> {
                        log(
                            "INFO",
                            "解析",
                            "解析成功，发现 ${result.candidates.size} 个媒体"
                        )
                        _toast.tryEmit("已发现 ${result.candidates.size} 个可下载媒体")
                    }
                }
            } catch (err: CancellationException) {
                throw err
            } catch (err: Exception) {
                log("ERROR", "解析", "解析过程发生异常", err)

                _uiState.update {
                    it.copy(
                        isExtracting = false,
                        extractResult = null
                    )
                }

                _toast.tryEmit("解析异常：${err.message ?: "未知错误"}")
            } finally {
                _uiState.update { it.copy(isExtracting = false) }
            }
        }
    }

    /**
     * 手动更新 yt-dlp。
     * 不在应用启动时自动更新。
     */
    fun updateYtDlpEngine() {
        if (_uiState.value.ytDlpStatus.updating) return

        viewModelScope.launch {
            log("INFO", "yt-dlp", "开始检查并更新 yt-dlp")

            _uiState.update {
                it.copy(
                    ytDlpStatus = it.ytDlpStatus.copy(
                        updating = true,
                        message = "正在连接更新 yt-dlp..."
                    )
                )
            }

            try {
                val res = YtDlpEngine.updateEngine(getApplication())

                res.onSuccess { msg ->
                    val ver = YtDlpEngine.getVersion(getApplication())

                    log("INFO", "yt-dlp", "更新成功：$msg，版本：$ver")

                    _uiState.update {
                        it.copy(
                            ytDlpStatus = YtDlpStatus(
                                initialized = true,
                                version = ver,
                                message = msg
                            )
                        )
                    }

                    _toast.tryEmit(msg)
                }.onFailure { err ->
                    val detail = describeUpdateError(err)
                    val msg = "更新失败：$detail"

                    log("ERROR", "yt-dlp", msg, err)

                    _uiState.update {
                        it.copy(
                            ytDlpStatus = it.ytDlpStatus.copy(
                                updating = false,
                                message = msg
                            )
                        )
                    }

                    _toast.tryEmit(msg)
                }
            } catch (err: CancellationException) {
                throw err
            } catch (err: Exception) {
                val detail = describeUpdateError(err)
                val msg = "更新失败：$detail"

                log("ERROR", "yt-dlp", msg, err)

                _uiState.update {
                    it.copy(
                        ytDlpStatus = it.ytDlpStatus.copy(
                            updating = false,
                            message = msg
                        )
                    )
                }

                _toast.tryEmit(msg)
            } finally {
                _uiState.update {
                    it.copy(
                        ytDlpStatus = it.ytDlpStatus.copy(
                            updating = false
                        )
                    )
                }
            }
        }
    }

    fun openInSniffer(url: String) {
        val extracted = VideoExtractor.extractFirstUrl(url) ?: url.trim()
        _uiState.update {
            it.copy(snifferUrl = extracted)
        }
    }

    fun addSniffedVideo(candidate: VideoCandidate) {
        _uiState.update { state ->
            if (state.sniffedVideos.any { it.url == candidate.url }) {
                state
            } else {
                state.copy(
                    sniffedVideos = listOf(candidate) + state.sniffedVideos
                )
            }
        }
    }

    fun clearSniffedVideos() {
        _uiState.update {
            it.copy(sniffedVideos = emptyList())
        }
    }

    fun startDownload(candidate: VideoCandidate) {
        if (candidate.isEncrypted) {
            _toast.tryEmit("该媒体为加密或 DRM 内容，暂不支持解密下载")
            return
        }

        if (_uiState.value.settings.wifiOnly && !isOnWifi()) {
            _toast.tryEmit(
                "当前已开启「仅 Wi-Fi 下载」，请连接 Wi-Fi 或在设置中关闭"
            )
            return
        }

        val fileName = VideoExtractor.sanitizeFileName(
            candidate.title,
            candidate.streamType.ext
        )

        val task = DownloadTask(
            candidate = candidate,
            fileName = fileName,
            totalBytes = candidate.contentLength,
            status = DownloadStatus.QUEUED
        )

        log("INFO", "下载", "加入下载任务：$fileName")

        _uiState.update {
            it.copy(activeTasks = listOf(task) + it.activeTasks)
        }

        _toast.tryEmit("已加入下载：$fileName")
        launchDownloadJob(task)
    }

    fun downloadAll(candidates: List<VideoCandidate>) {
        val valid = candidates.filterNot { it.isEncrypted }

        if (valid.isEmpty()) {
            _toast.tryEmit("没有可下载的非加密媒体")
            return
        }

        if (_uiState.value.settings.wifiOnly && !isOnWifi()) {
            _toast.tryEmit(
                "当前已开启「仅 Wi-Fi 下载」，请连接 Wi-Fi 或在设置中关闭"
            )
            return
        }

        val deduped = valid.distinctBy {
            "${it.url}_${it.convertToGif}_${it.ytFormatSelector}"
        }

        deduped.forEach {
            startDownload(it)
        }

        _toast.tryEmit("已批量加入 ${deduped.size} 个下载任务")
    }

    fun retryDownload(task: DownloadTask) {
        if (_uiState.value.settings.wifiOnly && !isOnWifi()) {
            _toast.tryEmit(
                "当前已开启「仅 Wi-Fi 下载」，请连接 Wi-Fi 或在设置中关闭"
            )
            return
        }

        val reset = task.copy(
            status = DownloadStatus.QUEUED,
            downloadedBytes = 0L,
            segmentDone = 0,
            segmentTotal = 0,
            progressPercent = -1f,
            speedBytesPerSec = 0L,
            statusDetail = "",
            errorMessage = ""
        )

        log("INFO", "下载", "重试下载：${reset.fileName}")

        _uiState.update { state ->
            state.copy(
                activeTasks = state.activeTasks.map {
                    if (it.id == task.id) reset else it
                }
            )
        }

        launchDownloadJob(reset)
    }

    fun cancelDownload(taskId: String) {
        log("INFO", "下载", "取消下载任务：$taskId")

        DownloadEngine.cancelNativeProcess(taskId)
        downloadJobs.remove(taskId)?.cancel()

        _uiState.update { state ->
            state.copy(
                activeTasks = state.activeTasks.filterNot {
                    it.id == taskId
                }
            )
        }

        _toast.tryEmit("已取消下载")
    }

    fun deleteCompleted(task: DownloadTask, deleteFile: Boolean) {
        if (deleteFile && task.savedUri.isNotBlank()) {
            runCatching {
                getApplication<Application>().contentResolver.delete(
                    Uri.parse(task.savedUri),
                    null,
                    null
                )
            }
        }

        val next = _uiState.value.completedTasks.filterNot {
            it.id == task.id
        }

        storage.saveCompleted(next)

        _uiState.update {
            it.copy(completedTasks = next)
        }

        _toast.tryEmit(
            if (deleteFile) "已删除记录与本地文件" else "已移除下载记录"
        )
    }

    fun clearHistory() {
        storage.saveHistory(emptyList())

        _uiState.update {
            it.copy(history = emptyList())
        }

        _toast.tryEmit("已清空解析历史")
    }

    fun updateSettings(settings: AppSettings) {
        storage.saveSettings(settings)

        _uiState.update {
            it.copy(settings = settings)
        }
    }

    fun showToast(msg: String) {
        _toast.tryEmit(msg)
    }

    private fun launchDownloadJob(task: DownloadTask) {
        val settings = _uiState.value.settings

        val job = viewModelScope.launch {
            try {
                val result = DownloadEngine.runDownload(
                    context = getApplication(),
                    task = task,
                    useDesktopUa = settings.useDesktopUserAgent,
                    hlsConcurrency = settings.hlsConcurrency,
                    onUpdate = { updated ->
                        _uiState.update { state ->
                            state.copy(
                                activeTasks = state.activeTasks.map {
                                    if (it.id == updated.id) updated else it
                                }
                            )
                        }
                    }
                )

                downloadJobs.remove(task.id)

                when (result.status) {
                    DownloadStatus.COMPLETED -> {
                        log("INFO", "下载", "下载完成：${result.fileName}")

                        val nextCompleted =
                            listOf(result) + _uiState.value.completedTasks

                        storage.saveCompleted(nextCompleted)

                        _uiState.update { state ->
                            state.copy(
                                activeTasks = state.activeTasks.filterNot {
                                    it.id == result.id
                                },
                                completedTasks = nextCompleted
                            )
                        }

                        _toast.tryEmit("已保存：${result.fileName}")
                    }

                    DownloadStatus.FAILED -> {
                        log(
                            "ERROR",
                            "下载",
                            "下载失败：${result.fileName}；${result.errorMessage}"
                        )
                    }

                    else -> {
                        log(
                            "WARN",
                            "下载",
                            "下载任务结束，状态：${result.status}，文件：${result.fileName}"
                        )
                    }
                }
            } catch (err: Exception) {
                downloadJobs.remove(task.id)
                log("ERROR", "下载", "下载过程发生异常：${task.fileName}", err)
            }
        }

        downloadJobs[task.id] = job
    }

    private fun isOnWifi(): Boolean {
        val cm = getApplication<Application>()
            .getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false

        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }
}
