
package com.videograbber.app.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.videograbber.app.R
import com.videograbber.app.AppContainer
import com.videograbber.app.AppIconManager
import com.videograbber.app.VideoGrabberApp
import com.videograbber.app.domain.model.AppSettings
import com.videograbber.app.data.CookieSecureStorage
import com.videograbber.app.domain.model.DownloadStatus
import com.videograbber.app.domain.model.DownloadTask
import com.videograbber.app.domain.model.ExtractResult
import com.videograbber.app.data.GitHubCookieRepository
import com.videograbber.app.data.LogStore
import com.videograbber.app.data.PlatformCookieHeader
import com.videograbber.app.data.PlatformCookieStore
import com.videograbber.app.domain.model.ParseHistoryItem
import com.videograbber.app.domain.model.PlatformCookieSite
import com.videograbber.app.data.TokenSecureStorage
import com.videograbber.app.domain.model.VideoCandidate
import com.videograbber.app.domain.model.YtDlpStatus
import com.videograbber.app.domain.repository.CompletedDownloadsRepository
import com.videograbber.app.domain.repository.HistoryRepository
import com.videograbber.app.domain.repository.SettingsRepository
import com.videograbber.app.download.DownloadEngine
import com.videograbber.app.extract.VideoExtractor
import com.videograbber.app.extract.YtDlpEngine
import com.videograbber.app.i18n.AppLanguageManager
import com.videograbber.app.i18n.LocalizedException
import com.videograbber.app.i18n.UiText
import com.videograbber.app.i18n.plural
import com.videograbber.app.i18n.resolve
import com.videograbber.app.i18n.text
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
    val cookieConnectionMessage: UiText =
        text(R.string.cookie_status_untested),
    val cookieLastUpdatedAt: Long? = null,
    val platformCookieHashes: Map<PlatformCookieSite, String> = emptyMap(),
    val platformCookieBusy: Boolean = false
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val appContainer = (app as? VideoGrabberApp)?.container ?: AppContainer(app)

    private val settingsRepository: SettingsRepository = appContainer.settingsRepository
    private val historyRepository: HistoryRepository = appContainer.historyRepository
    private val completedDownloadsRepository: CompletedDownloadsRepository =
        appContainer.completedDownloadsRepository

    private val tokenStorage = TokenSecureStorage(app)

    private val cookieStorage = CookieSecureStorage(app)

    private val cookieRepository = GitHubCookieRepository(app)

    private val platformCookieStore = PlatformCookieStore(app)

    private val _uiState = MutableStateFlow(
        MainUiState(
            history = historyRepository.loadHistory(),
            completedTasks = completedDownloadsRepository.loadCompleted(),
            settings = settingsRepository.loadSettings(),
        )
    )

    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _toast = MutableSharedFlow<UiText>(extraBufferCapacity = 12)
    val toast: SharedFlow<UiText> = _toast.asSharedFlow()

    private val downloadJobs = mutableMapOf<String, Job>()

    init {
        loadSavedCredentialState()
    }

    // Keystore 解密较慢，放到后台，避免阻塞首屏。
    private fun loadSavedCredentialState() {
        viewModelScope.launch {
            val (tokenSaved, cookieSaved, hashes) = withContext(Dispatchers.IO) {
                Triple(
                    tokenStorage.hasToken(),
                    cookieStorage.hasCookies(),
                    PlatformCookieSite.entries.mapNotNull { site ->
                        runCatching { platformCookieStore.savedFingerprint(site) }
                            .getOrNull()?.let { site to it }
                    }.toMap()
                )
            }
            // 加载期间用户刚保存的值优先。
            _uiState.update {
                it.copy(
                    cookieTokenSaved = it.cookieTokenSaved || tokenSaved,
                    cookieSaved = it.cookieSaved || cookieSaved,
                    platformCookieHashes = hashes + it.platformCookieHashes
                )
            }
        }
    }

    private fun log(
        level: String,
        category: UiText,
        message: UiText,
        error: Throwable? = null
    ) {
        val localized = AppLanguageManager.localizedContext(getApplication())
        LogStore.add(
            context = getApplication(),
            level = level,
            category = category.resolve(localized),
            message = message.resolve(localized),
            error = error
        )
    }

    /**
     * 展开异常原因链，显示更新库隐藏的真实错误。
     */
    private fun describeUpdateError(error: Throwable): UiText {
        generateSequence(error) { it.cause }
            .take(6)
            .filterIsInstance<LocalizedException>()
            .firstOrNull()
            ?.let { return it.uiText }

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

        return if (details.isBlank()) {
            text(R.string.error_unknown)
        } else {
            UiText.Raw(details.take(500))
        }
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
            _toast.tryEmit(text(R.string.cookie_enter_token))
            return
        }

        _uiState.update {
            it.copy(
                cookieBusy = true,
                cookieConnectionMessage = text(R.string.cookie_saving_token)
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
                        cookieConnectionMessage = text(R.string.cookie_token_saved_state)
                    )
                }

                _toast.tryEmit(text(R.string.cookie_token_saved_toast))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        cookieBusy = false,
                        cookieConnectionMessage = text(R.string.cookie_token_save_failed)
                    )
                }

                _toast.tryEmit(
                    text(R.string.cookie_token_save_failed_retry)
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
                cookieConnectionMessage = text(R.string.cookie_deleting_token)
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
                        cookieConnectionMessage = text(R.string.cookie_token_deleted)
                    )
                }

                _toast.tryEmit(text(R.string.cookie_token_deleted))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        cookieBusy = false,
                        cookieConnectionMessage = text(R.string.cookie_token_delete_failed)
                    )
                }

                _toast.tryEmit(text(R.string.cookie_token_delete_failed))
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
                    cookieConnectionMessage = text(R.string.cookie_need_token_first)
                )
            }

            _toast.tryEmit(text(R.string.cookie_need_github_token_first))
            return
        }

        _uiState.update {
            it.copy(
                cookieBusy = true,
                cookieConnectionMessage = text(R.string.cookie_testing_connection)
            )
        }

        launchCookieOperation {
            try {
                val result = cookieRepository.testConnection()

                val message = if (result.success) {
                    text(R.string.cookie_connected)
                } else {
                    text(
                        R.string.cookie_connection_failed_detail,
                        result.message
                    )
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
                        cookieConnectionMessage = text(R.string.cookie_connection_error)
                    )
                }

                _toast.tryEmit(text(R.string.cookie_github_connection_error))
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
                    cookieConnectionMessage = text(R.string.cookie_need_token_first)
                )
            }

            _toast.tryEmit(text(R.string.cookie_need_github_token_first))
            return
        }

        _uiState.update {
            it.copy(
                cookieBusy = true,
                cookieConnectionMessage = text(R.string.cookie_downloading)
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
                                cookieConnectionMessage = text(R.string.cookie_update_success)
                            )
                        }

                        _toast.tryEmit(
                            plural(
                                R.plurals.cookie_update_success_size,
                                size,
                                size
                            )
                        )
                    },
                    onFailure = { error ->
                        val detail: UiText = when (error) {
                            is LocalizedException -> error.uiText
                            else -> error.message
                                ?.takeIf { it.isNotBlank() }
                                ?.let { UiText.Raw(it) }
                                ?: text(R.string.error_unknown)
                        }

                        _uiState.update {
                            it.copy(
                                cookieBusy = false,
                                cookieConnectionMessage = text(
                                    R.string.cookie_update_failed_status,
                                    detail
                                )
                            )
                        }

                        _toast.tryEmit(
                            text(
                                R.string.cookie_update_failed_toast,
                                detail
                            )
                        )
                    }
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        cookieBusy = false,
                        cookieConnectionMessage = text(R.string.cookie_update_error)
                    )
                }

                _toast.tryEmit(text(R.string.cookie_update_error))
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
                cookieConnectionMessage = text(R.string.cookie_deleting_local)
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
                                cookieConnectionMessage = text(R.string.cookie_local_deleted)
                            )
                        }

                        _toast.tryEmit(text(R.string.cookie_local_deleted))
                    },
                    onFailure = {
                        _uiState.update {
                            it.copy(
                                cookieBusy = false,
                                cookieConnectionMessage = text(R.string.cookie_delete_failed_ui)
                            )
                        }

                        _toast.tryEmit(text(R.string.cookie_delete_failed_ui))
                    }
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        cookieBusy = false,
                        cookieConnectionMessage = text(R.string.cookie_delete_error)
                    )
                }

                _toast.tryEmit(text(R.string.cookie_delete_error))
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
            _toast.tryEmit(text(R.string.parse_need_input))
            return
        }

        val settings = _uiState.value.settings

        log(
            "INFO",
            text(R.string.log_category_parse),
            text(R.string.log_parse_start, raw)
        )

        viewModelScope.launch {
            _uiState.update {
                it.copy(isExtracting = true, extractResult = null)
            }

            try {
                val platformCookies = withContext(Dispatchers.IO) {
                    PlatformCookieSite.entries.mapNotNull { site ->
                        val cookie = runCatching {
                            platformCookieStore.readCookie(site)
                        }.getOrNull()
                        cookie?.takeIf { it.isNotBlank() }?.let { site to it }
                    }.toMap()
                }
                val result = VideoExtractor.extract(
                    context = getApplication(),
                    rawInput = raw,
                    useDesktopUa = settings.useDesktopUserAgent,
                    engineMode = settings.engineMode,
                    preferredQuality = settings.preferredQuality,
                    xGifMode = settings.xGifMode,
                    platformCookies = platformCookies,
                )

                if (YtDlpEngine.isInitialized()) {
                    val ver = YtDlpEngine.getVersion(getApplication())

                    _uiState.update {
                        it.copy(
                            ytDlpStatus = it.ytDlpStatus.copy(
                                initialized = true,
                                version = ver,
                                message = if (ver.isBlank()) {
                                    text(R.string.ytdlp_status_ready_no_version)
                                } else {
                                    text(R.string.ytdlp_status_ready, ver)
                                }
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
                            }).take(20).also(historyRepository::saveHistory)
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
                        log(
                            "ERROR",
                            text(R.string.log_category_parse),
                            text(
                                R.string.log_parse_failed,
                                result.errorMessage
                            )
                        )
                        _toast.tryEmit(result.errorMessage)
                    }

                    result.candidates.isEmpty() -> {
                        log(
                            "WARN",
                            text(R.string.log_category_parse),
                            text(
                                R.string.log_parse_no_url,
                                result.sourceUrl
                            )
                        )
                        _toast.tryEmit(
                            result.tipMessage ?: text(R.string.parse_no_url_default)
                        )
                    }

                    else -> {
                        log(
                            "INFO",
                            text(R.string.log_category_parse),
                            plural(
                                R.plurals.log_parse_success,
                                result.candidates.size,
                                result.candidates.size
                            )
                        )
                        _toast.tryEmit(
                            plural(
                                R.plurals.parse_found_toast,
                                result.candidates.size,
                                result.candidates.size
                            )
                        )
                    }
                }
            } catch (err: CancellationException) {
                throw err
            } catch (err: Exception) {
                log(
                    "ERROR",
                    text(R.string.log_category_parse),
                    text(R.string.log_parse_exception),
                    err
                )

                _uiState.update {
                    it.copy(
                        isExtracting = false,
                        extractResult = null
                    )
                }

                val detail = err.message
                    ?.takeIf { it.isNotBlank() }
                    ?.let { UiText.Raw(it) }
                    ?: text(R.string.error_unknown)
                _toast.tryEmit(text(R.string.parse_exception, detail))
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
            log(
                "INFO",
                text(R.string.log_category_ytdlp),
                text(R.string.log_ytdlp_start)
            )

            _uiState.update {
                it.copy(
                    ytDlpStatus = it.ytDlpStatus.copy(
                        updating = true,
                        message = text(R.string.ytdlp_connecting_update)
                    )
                )
            }

            try {
                val res = YtDlpEngine.updateEngine(getApplication())

                res.onSuccess { msg ->
                    val ver = YtDlpEngine.getVersion(getApplication())

                    log(
                        "INFO",
                        text(R.string.log_category_ytdlp),
                        text(
                            R.string.log_ytdlp_update_success,
                            msg,
                            ver
                        )
                    )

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
                    val msg = text(R.string.ytdlp_update_failed, detail)

                    log(
                        "ERROR",
                        text(R.string.log_category_ytdlp),
                        msg,
                        err
                    )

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
                val msg = text(R.string.ytdlp_update_failed, detail)

                log(
                    "ERROR",
                    text(R.string.log_category_ytdlp),
                    msg,
                    err
                )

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
            _toast.tryEmit(text(R.string.download_encrypted))
            return
        }

        if (_uiState.value.settings.wifiOnly && !isOnWifi()) {
            _toast.tryEmit(text(R.string.download_wifi_only))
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

        log(
            "INFO",
            text(R.string.log_category_download),
            text(R.string.log_download_added, fileName)
        )

        _uiState.update {
            it.copy(activeTasks = listOf(task) + it.activeTasks)
        }

        _toast.tryEmit(text(R.string.download_started, fileName))
        launchDownloadJob(task)
    }

    fun downloadAll(candidates: List<VideoCandidate>) {
        val valid = candidates.filterNot { it.isEncrypted }

        if (valid.isEmpty()) {
            _toast.tryEmit(text(R.string.download_no_unencrypted))
            return
        }

        if (_uiState.value.settings.wifiOnly && !isOnWifi()) {
            _toast.tryEmit(text(R.string.download_wifi_only))
            return
        }

        val deduped = valid.distinctBy {
            "${it.url}_${it.convertToGif}_${it.ytFormatSelector}"
        }

        deduped.forEach {
            startDownload(it)
        }

        _toast.tryEmit(
            plural(
                R.plurals.download_batch_added,
                deduped.size,
                deduped.size
            )
        )
    }

    fun retryDownload(task: DownloadTask) {
        if (_uiState.value.settings.wifiOnly && !isOnWifi()) {
            _toast.tryEmit(text(R.string.download_wifi_only))
            return
        }

        val reset = task.copy(
            status = DownloadStatus.QUEUED,
            downloadedBytes = 0L,
            segmentDone = 0,
            segmentTotal = 0,
            progressPercent = -1f,
            speedBytesPerSec = 0L,
            statusDetail = UiText.Raw(""),
            errorMessage = UiText.Raw(""),
            usedFallback = false,
            livePhotoSplit = false,
            secondaryFileName = "",
            secondarySavedUri = "",
            secondarySavedPath = "",
            secondaryMimeType = "",
        )

        log(
            "INFO",
            text(R.string.log_category_download),
            text(R.string.log_download_retry, reset.fileName)
        )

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
        log(
            "INFO",
            text(R.string.log_category_download),
            text(R.string.log_download_cancel, taskId)
        )

        DownloadEngine.cancelNativeProcess(taskId)
        downloadJobs.remove(taskId)?.cancel()

        _uiState.update { state ->
            state.copy(
                activeTasks = state.activeTasks.filterNot {
                    it.id == taskId
                }
            )
        }

        _toast.tryEmit(text(R.string.download_canceled))
    }

    fun deleteCompleted(task: DownloadTask, deleteFile: Boolean) {
        if (deleteFile) {
            if (task.savedUri.isNotBlank()) {
                runCatching {
                    getApplication<Application>().contentResolver.delete(
                        Uri.parse(task.savedUri),
                        null,
                        null
                    )
                }
            }
            if (task.secondarySavedUri.isNotBlank()) {
                runCatching {
                    getApplication<Application>().contentResolver.delete(
                        Uri.parse(task.secondarySavedUri),
                        null,
                        null
                    )
                }
            }
        }

        val next = _uiState.value.completedTasks.filterNot {
            it.id == task.id
        }

        completedDownloadsRepository.saveCompleted(next)

        _uiState.update {
            it.copy(completedTasks = next)
        }

        _toast.tryEmit(
            if (deleteFile) {
                text(R.string.download_removed_file)
            } else {
                text(R.string.download_removed_record)
            }
        )
    }

    fun clearHistory() {
        historyRepository.saveHistory(emptyList())

        _uiState.update {
            it.copy(history = emptyList())
        }

        _toast.tryEmit(text(R.string.history_cleared))
    }

    fun savePlatformCookie(site: PlatformCookieSite, rawCookie: String) {
        if (_uiState.value.platformCookieBusy) return
        val fingerprint = PlatformCookieHeader.fingerprint(rawCookie) ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(platformCookieBusy = true) }
            try {
                withContext(Dispatchers.IO) {
                    platformCookieStore.saveCookie(site, rawCookie)
                }
                _uiState.update { state ->
                    state.copy(
                        platformCookieBusy = false,
                        platformCookieHashes = state.platformCookieHashes + (site to fingerprint),
                    )
                }
                _toast.tryEmit(text(R.string.platform_cookie_saved))
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(platformCookieBusy = false) }
                _toast.tryEmit(text(R.string.platform_cookie_save_failed))
            }
        }
    }

    fun deletePlatformCookie(site: PlatformCookieSite) {
        if (_uiState.value.platformCookieBusy) return

        viewModelScope.launch {
            _uiState.update { it.copy(platformCookieBusy = true) }
            try {
                withContext(Dispatchers.IO) {
                    platformCookieStore.deleteCookie(site)
                }
                _uiState.update { state ->
                    state.copy(
                        platformCookieBusy = false,
                        platformCookieHashes = state.platformCookieHashes - site,
                    )
                }
                _toast.tryEmit(text(R.string.platform_cookie_deleted))
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(platformCookieBusy = false) }
                _toast.tryEmit(text(R.string.platform_cookie_delete_failed))
            }
        }
    }

    fun updateSettings(settings: AppSettings) {
        val previous = _uiState.value.settings
        settingsRepository.saveSettings(settings)
        AppLanguageManager.setCurrentLanguage(settings.language)
        if (previous.appIconStyle != settings.appIconStyle) {
            AppIconManager.apply(getApplication(), settings.appIconStyle)
        }

        _uiState.update {
            it.copy(settings = settings)
        }
    }

    fun showToast(msg: UiText) {
        _toast.tryEmit(msg)
    }

    private fun launchDownloadJob(task: DownloadTask) {
        val settings = _uiState.value.settings

        val throttle = ProgressThrottle()
        val job = viewModelScope.launch {
            try {
                val result = DownloadEngine.runDownload(
                    context = getApplication(),
                    task = task,
                    useDesktopUa = settings.useDesktopUserAgent,
                    hlsConcurrency = settings.hlsConcurrency,
                    onUpdate = { updated ->
                        if (throttle.shouldEmit(updated.status)) {
                            _uiState.update { state ->
                                state.copy(
                                    activeTasks = state.activeTasks.map {
                                        if (it.id == updated.id) updated else it
                                    }
                                )
                            }
                        }
                    }
                )

                downloadJobs.remove(task.id)

                when (result.status) {
                    DownloadStatus.COMPLETED -> {
                        log(
                            "INFO",
                            text(R.string.log_category_download),
                            text(
                                R.string.log_download_complete,
                                result.fileName
                            )
                        )

                        val nextCompleted =
                            listOf(result) + _uiState.value.completedTasks

                        completedDownloadsRepository.saveCompleted(nextCompleted)

                        _uiState.update { state ->
                            state.copy(
                                activeTasks = state.activeTasks.filterNot {
                                    it.id == result.id
                                },
                                completedTasks = nextCompleted
                            )
                        }

                        _toast.tryEmit(
                            when {
                                result.livePhotoSplit -> text(R.string.download_saved_live_split)
                                result.usedFallback -> text(
                                    R.string.download_saved_fallback,
                                    result.fileName
                                )
                                else -> text(R.string.download_saved, result.fileName)
                            }
                        )
                    }

                    DownloadStatus.FAILED -> {
                        log(
                            "ERROR",
                            text(R.string.log_category_download),
                            text(
                                R.string.log_download_failed,
                                result.fileName,
                                result.errorMessage
                            )
                        )
                    }

                    else -> {
                        log(
                            "WARN",
                            text(R.string.log_category_download),
                            text(
                                R.string.log_download_ended,
                                text(result.status.labelRes),
                                result.fileName
                            )
                        )
                    }
                }
            } catch (err: CancellationException) {
                throw err
            } catch (err: Exception) {
                downloadJobs.remove(task.id)
                log(
                    "ERROR",
                    text(R.string.log_category_download),
                    text(
                        R.string.log_download_exception,
                        task.fileName
                    ),
                    err
                )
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
