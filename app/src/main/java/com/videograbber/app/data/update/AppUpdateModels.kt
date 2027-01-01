package com.videograbber.app.data.update

import com.videograbber.app.i18n.UiText
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

enum class AppUpdateError {
    NETWORK,
    RATE_LIMITED,
    NO_RELEASE,
    INVALID_METADATA,
    UNSUPPORTED_SCHEMA,
    NO_COMPATIBLE_APK,
    DOWNLOAD_FAILED,
    SIZE_MISMATCH,
    DIGEST_MISMATCH,
    VERIFICATION_FAILED,
    SIGNATURE_UNREADABLE,
    GENERIC
}

class AppUpdateOperationException(
    val error: AppUpdateError,
) : java.io.IOException(error.name)

data class AppUpdateAsset(
    val name: String,
    val downloadUrl: String,
    val size: Long,
    val digestSha256: String?,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("name", name)
        put("downloadUrl", downloadUrl)
        put("size", size)
        if (digestSha256 != null) put("digestSha256", digestSha256)
    }

    companion object {
        fun fromJson(value: JSONObject): AppUpdateAsset? {
            val name = value.optString("name").takeIf { it.isNotBlank() } ?: return null
            val downloadUrl = value.optString("downloadUrl").takeIf { it.isNotBlank() } ?: return null
            val size = value.optLong("size", -1L)
            if (size <= 0L) return null
            val digest = value.optString("digestSha256").takeIf { it.isNotBlank() }
            return AppUpdateAsset(name, downloadUrl, size, digest)
        }
    }
}

data class AppUpdateRelease(
    val versionCode: Int,
    val versionName: String,
    val releaseNotesZh: String,
    val releaseNotesEn: String,
    val htmlUrl: String,
    val assets: List<AppUpdateAsset>,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("versionCode", versionCode)
        put("versionName", versionName)
        put("releaseNotesZh", releaseNotesZh)
        put("releaseNotesEn", releaseNotesEn)
        put("htmlUrl", htmlUrl)
        put("assets", JSONArray().apply {
            assets.forEach { put(it.toJson()) }
        })
    }

    companion object {
        fun fromJson(value: String): AppUpdateRelease? {
            return try {
                val root = JSONObject(value)
                val versionCode = root.optInt("versionCode", -1)
                val versionName = root.optString("versionName").takeIf { it.isNotBlank() } ?: return null
                val zh = root.optString("releaseNotesZh").takeIf { it.isNotBlank() } ?: return null
                val en = root.optString("releaseNotesEn").takeIf { it.isNotBlank() } ?: return null
                val assetsJson = root.optJSONArray("assets") ?: return null
                val assets = buildList {
                    for (index in 0 until assetsJson.length()) {
                        val asset = assetsJson.optJSONObject(index)?.let(AppUpdateAsset::fromJson)
                        if (asset != null) add(asset)
                    }
                }
                if (versionCode <= 0 || assets.isEmpty()) return null
                AppUpdateRelease(
                    versionCode = versionCode,
                    versionName = versionName,
                    releaseNotesZh = zh,
                    releaseNotesEn = en,
                    htmlUrl = root.optString("htmlUrl"),
                    assets = assets,
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}

sealed interface AppUpdateCheckResult {
    data class Valid(val release: AppUpdateRelease) : AppUpdateCheckResult

    data object MetadataMissing : AppUpdateCheckResult

    data class Failed(
        val error: AppUpdateError,
        val retryAfterSeconds: Long? = null,
    ) : AppUpdateCheckResult
}

sealed interface AppUpdateDownloadState {
    data object Idle : AppUpdateDownloadState
    data class Downloading(
        val downloaded: Long,
        val total: Long,
    ) : AppUpdateDownloadState

    data class Ready(
        val file: File,
    ) : AppUpdateDownloadState

    data class Failed(
        val message: UiText,
    ) : AppUpdateDownloadState
}

enum class AppUpdateVerification {
    OK,
    UNREADABLE,
    PACKAGE_MISMATCH,
    VERSION_CODE_MISMATCH,
    CURRENT_VERSION_MISMATCH,
    SIGNATURE_MISMATCH,
    SIGNATURE_UNREADABLE
}
