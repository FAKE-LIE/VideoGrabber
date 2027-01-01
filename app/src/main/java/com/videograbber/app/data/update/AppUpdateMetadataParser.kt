package com.videograbber.app.data.update

import kotlin.math.floor
import org.json.JSONObject

object AppUpdateMetadataParser {
    data class Metadata(
        val versionCode: Int,
        val versionName: String,
        val releaseNotesZh: String,
        val releaseNotesEn: String,
    )

    sealed interface Result {
        data class Valid(val metadata: Metadata) : Result
        data class Failed(val error: AppUpdateError) : Result
    }

    fun parse(bytes: ByteArray): Result {
        return try {
            val root = JSONObject(String(bytes, Charsets.UTF_8))
            if (!root.has("schemaVersion")) {
                return Result.Failed(AppUpdateError.INVALID_METADATA)
            }
            val schemaValue = root.opt("schemaVersion")
            if (schemaValue !is Number || schemaValue.toDouble() != 1.0) {
                return Result.Failed(AppUpdateError.UNSUPPORTED_SCHEMA)
            }
            val versionCodeValue = root.opt("versionCode")
            if (versionCodeValue !is Number) {
                return Result.Failed(AppUpdateError.INVALID_METADATA)
            }
            val versionCodeDouble = versionCodeValue.toDouble()
            if (
                versionCodeDouble <= 0 ||
                versionCodeDouble > Int.MAX_VALUE ||
                versionCodeDouble != floor(versionCodeDouble)
            ) {
                return Result.Failed(AppUpdateError.INVALID_METADATA)
            }
            val versionName = root.optString("versionName")
                .takeIf { it.isNotBlank() }
                ?: return Result.Failed(AppUpdateError.INVALID_METADATA)
            val notes = root.optJSONObject("releaseNotes")
                ?: return Result.Failed(AppUpdateError.INVALID_METADATA)
            val zh = notes.optString("zh-CN")
                .takeIf { it.isNotBlank() }
                ?: return Result.Failed(AppUpdateError.INVALID_METADATA)
            val en = notes.optString("en")
                .takeIf { it.isNotBlank() }
                ?: return Result.Failed(AppUpdateError.INVALID_METADATA)
            Result.Valid(
                Metadata(
                    versionCode = versionCodeDouble.toInt(),
                    versionName = versionName,
                    releaseNotesZh = zh,
                    releaseNotesEn = en
                )
            )
        } catch (_: Exception) {
            Result.Failed(AppUpdateError.INVALID_METADATA)
        }
    }
}
