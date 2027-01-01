package com.videograbber.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.videograbber.app.BuildConfig
import com.videograbber.app.R
import com.videograbber.app.data.update.ApkVerifier
import com.videograbber.app.data.update.AppUpdateDownloadState
import com.videograbber.app.data.update.AppUpdateError
import com.videograbber.app.data.update.AppUpdateInstallResult
import com.videograbber.app.data.update.AppUpdateInstaller
import com.videograbber.app.data.update.AppUpdateOperationException
import com.videograbber.app.data.update.AppUpdatePolicy
import com.videograbber.app.data.update.AppUpdateRelease
import com.videograbber.app.data.update.AppUpdateRepository
import com.videograbber.app.data.update.AppUpdateCheckResult
import com.videograbber.app.data.update.AppUpdateStorage
import com.videograbber.app.data.update.AppUpdateVerification
import com.videograbber.app.data.update.InstalledAppVersion
import com.videograbber.app.i18n.UiText
import com.videograbber.app.i18n.text
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppUpdatePrompt(
    val versionCode: Int,
    val versionName: String,
)

data class AppUpdateUiState(
    val currentVersionCode: Long = 0L,
    val isChecking: Boolean = false,
    val latest: AppUpdateRelease? = null,
    val updateAvailable: Boolean = false,
    val metadataMissing: Boolean = false,
    val lastSuccessAt: Long? = null,
    val lastMetadataMissingAt: Long? = null,
    val statusMessage: UiText? = null,
    val download: AppUpdateDownloadState = AppUpdateDownloadState.Idle,
    val pendingPrompt: AppUpdatePrompt? = null,
)

class AppUpdateViewModel(app: Application) : AndroidViewModel(app) {

    private val storage = AppUpdateStorage(app)
    private val repository = AppUpdateRepository(app)
    private val verifier = ApkVerifier(app)
    private val installer = AppUpdateInstaller(app)

    private val cachedRelease = storage.loadLatestRelease()
    private val cachedLastSuccess = storage.lastSuccessAt()
    private val cachedMetadataMissing = storage.lastMetadataMissingAt()
    private val currentVersionCode = InstalledAppVersion.versionCode(app)

    private val _uiState = MutableStateFlow(
        AppUpdateUiState(
            currentVersionCode = currentVersionCode,
            latest = cachedRelease,
            updateAvailable = cachedRelease?.let {
                AppUpdatePolicy.isUpdateAvailable(currentVersionCode, it)
            } == true,
            metadataMissing = cachedMetadataMissing != null,
            lastSuccessAt = cachedLastSuccess,
            lastMetadataMissingAt = cachedMetadataMissing,
        )
    )
    val uiState: StateFlow<AppUpdateUiState> = _uiState.asStateFlow()

    private var checkJob: Job? = null
    private var downloadJob: Job? = null

    init {
        viewModelScope.launch {
            delay(1500)
            if (storage.shouldAutoCheck(System.currentTimeMillis())) {
                launchCheck(manual = false)
            }
        }
    }

    fun checkForUpdates() {
        launchCheck(manual = true)
    }

    private fun launchCheck(manual: Boolean) {
        val current = _uiState.value
        if (current.isChecking || current.download is AppUpdateDownloadState.Downloading) return
        if (checkJob?.isActive == true) return
        checkJob = viewModelScope.launch {
            _uiState.update {
                it.copy(isChecking = true, statusMessage = null)
            }
            val result = repository.check()
            val now = System.currentTimeMillis()
            when (result) {
                is AppUpdateCheckResult.Valid -> {
                    val release = result.release
                    storage.recordSuccess(now)
                    storage.saveLatestRelease(release)
                    val available = AppUpdatePolicy.isUpdateAvailable(
                        currentVersionCode,
                        release
                    )
                    val sameTarget = _uiState.value.latest?.versionCode == release.versionCode
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            latest = release,
                            updateAvailable = available,
                            metadataMissing = false,
                            lastSuccessAt = now,
                            lastMetadataMissingAt = null,
                            statusMessage = if (available) {
                                null
                            } else {
                                text(R.string.update_up_to_date)
                            },
                            download = when {
                                !available -> AppUpdateDownloadState.Idle
                                sameTarget -> it.download
                                else -> AppUpdateDownloadState.Idle
                            },
                        )
                    }
                    if (!manual && available &&
                        storage.lastPromptedVersionCode() != release.versionCode
                    ) {
                        storage.markPrompted(release.versionCode)
                        _uiState.update {
                            it.copy(
                                pendingPrompt = AppUpdatePrompt(
                                    versionCode = release.versionCode,
                                    versionName = release.versionName
                                )
                            )
                        }
                    }
                }

                AppUpdateCheckResult.MetadataMissing -> {
                    storage.recordMetadataMissing(now)
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            latest = null,
                            updateAvailable = false,
                            metadataMissing = true,
                            lastMetadataMissingAt = now,
                            statusMessage = text(R.string.update_metadata_missing),
                            download = AppUpdateDownloadState.Idle,
                        )
                    }
                }

                is AppUpdateCheckResult.Failed -> {
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            statusMessage = checkErrorText(result.error)
                        )
                    }
                }
            }
        }
    }

    fun startDownload() {
        val state = _uiState.value
        val release = state.latest ?: return
        if (!state.updateAvailable) return
        if (downloadJob?.isActive == true || state.isChecking) return
        val asset = repository.selectApkAsset(release)
        if (asset == null) {
            _uiState.update {
                it.copy(
                    download = AppUpdateDownloadState.Failed(
                        text(R.string.update_error_no_compatible_apk)
                    )
                )
            }
            return
        }
        val destination = File(
            getApplication<Application>().cacheDir,
            "updates/${release.versionCode}/${asset.name}"
        )
        _uiState.update {
            it.copy(
                download = AppUpdateDownloadState.Downloading(0L, asset.size),
                statusMessage = null
            )
        }
        downloadJob = viewModelScope.launch {
            try {
                val downloaded = repository.downloadApk(asset, destination) { done, total ->
                    _uiState.update {
                        it.copy(
                            download = AppUpdateDownloadState.Downloading(done, total)
                        )
                    }
                }
                val verification = verifier.verify(downloaded, release.versionCode)
                if (verification != AppUpdateVerification.OK) {
                    downloaded.delete()
                    _uiState.update {
                        it.copy(
                            download = AppUpdateDownloadState.Failed(
                                verificationErrorText(verification)
                            )
                        )
                    }
                    return@launch
                }
                _uiState.update {
                    it.copy(download = AppUpdateDownloadState.Ready(downloaded))
                }
            } catch (e: CancellationException) {
                destination.delete()
                _uiState.update {
                    it.copy(
                        download = AppUpdateDownloadState.Idle,
                        statusMessage = text(R.string.update_download_cancelled)
                    )
                }
            } catch (e: AppUpdateOperationException) {
                destination.delete()
                _uiState.update {
                    it.copy(
                        download = AppUpdateDownloadState.Failed(downloadErrorText(e.error))
                    )
                }
            } catch (e: IOException) {
                destination.delete()
                _uiState.update {
                    it.copy(
                        download = AppUpdateDownloadState.Failed(
                            text(R.string.update_error_download)
                        )
                    )
                }
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
    }

    fun installDownloaded() {
        val state = _uiState.value
        val release = state.latest ?: return
        val ready = state.download as? AppUpdateDownloadState.Ready ?: return
        val verification = verifier.verify(ready.file, release.versionCode)
        if (verification != AppUpdateVerification.OK) {
            ready.file.delete()
            _uiState.update {
                it.copy(
                    download = AppUpdateDownloadState.Failed(
                        verificationErrorText(verification)
                    )
                )
            }
            return
        }
        when (installer.install(ready.file)) {
            AppUpdateInstallResult.STARTED -> Unit
            AppUpdateInstallResult.UNKNOWN_SOURCES_REQUIRED -> _uiState.update {
                it.copy(statusMessage = text(R.string.update_error_unknown_source))
            }

            AppUpdateInstallResult.FAILED -> _uiState.update {
                it.copy(statusMessage = text(R.string.update_error_install))
            }
        }
    }

    fun consumePrompt() {
        _uiState.update { it.copy(pendingPrompt = null) }
    }

    private fun checkErrorText(error: AppUpdateError): UiText = when (error) {
        AppUpdateError.NETWORK -> text(R.string.update_error_network)
        AppUpdateError.RATE_LIMITED -> text(R.string.update_error_rate_limited)
        AppUpdateError.NO_RELEASE -> text(R.string.update_error_no_release)
        AppUpdateError.INVALID_METADATA -> text(R.string.update_error_invalid_metadata)
        AppUpdateError.UNSUPPORTED_SCHEMA -> text(R.string.update_error_unsupported_schema)
        else -> text(R.string.update_error_generic)
    }

    private fun downloadErrorText(error: AppUpdateError): UiText = when (error) {
        AppUpdateError.NO_COMPATIBLE_APK -> text(R.string.update_error_no_compatible_apk)
        AppUpdateError.SIZE_MISMATCH -> text(R.string.update_error_download_size)
        AppUpdateError.DIGEST_MISMATCH -> text(R.string.update_error_digest)
        AppUpdateError.VERIFICATION_FAILED -> text(R.string.update_error_verification)
        AppUpdateError.SIGNATURE_UNREADABLE -> text(R.string.update_error_signature_missing)
        else -> text(R.string.update_error_download)
    }

    private fun verificationErrorText(verification: AppUpdateVerification): UiText =
        when (verification) {
            AppUpdateVerification.SIGNATURE_UNREADABLE ->
                text(R.string.update_error_signature_missing)

            AppUpdateVerification.OK -> text(R.string.update_up_to_date)
            else -> text(R.string.update_error_verification)
        }
}
