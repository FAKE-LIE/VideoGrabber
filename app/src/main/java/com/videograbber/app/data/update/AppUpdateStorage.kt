package com.videograbber.app.data.update

import android.content.Context

class AppUpdateStorage(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "app_update_state",
        Context.MODE_PRIVATE
    )

    fun lastSuccessAt(): Long? =
        prefs.getLong(KEY_LAST_SUCCESS_AT, 0L).takeIf { it > 0L }

    fun lastMetadataMissingAt(): Long? =
        prefs.getLong(KEY_LAST_METADATA_MISSING_AT, 0L).takeIf { it > 0L }

    fun shouldAutoCheck(nowMs: Long): Boolean = AppUpdatePolicy.shouldAutoCheck(
        nowMs = nowMs,
        lastSuccessAtMs = lastSuccessAt(),
        lastMetadataMissingAtMs = lastMetadataMissingAt()
    )

    fun recordSuccess(nowMs: Long) {
        prefs.edit()
            .putLong(KEY_LAST_SUCCESS_AT, nowMs)
            .remove(KEY_LAST_METADATA_MISSING_AT)
            .apply()
    }

    fun recordMetadataMissing(nowMs: Long) {
        prefs.edit()
            .putLong(KEY_LAST_METADATA_MISSING_AT, nowMs)
            .remove(KEY_LATEST_RELEASE)
            .apply()
    }

    fun loadLatestRelease(): AppUpdateRelease? =
        prefs.getString(KEY_LATEST_RELEASE, null)?.let(AppUpdateRelease::fromJson)

    fun saveLatestRelease(release: AppUpdateRelease) {
        prefs.edit().putString(KEY_LATEST_RELEASE, release.toJson().toString()).apply()
    }

    fun clearLatestRelease() {
        prefs.edit().remove(KEY_LATEST_RELEASE).apply()
    }

    fun lastPromptedVersionCode(): Int =
        prefs.getInt(KEY_LAST_PROMPTED_VERSION_CODE, 0)

    fun markPrompted(versionCode: Int) {
        prefs.edit().putInt(KEY_LAST_PROMPTED_VERSION_CODE, versionCode).apply()
    }

    private companion object {
        const val KEY_LAST_SUCCESS_AT = "last_success_at"
        const val KEY_LAST_METADATA_MISSING_AT = "last_metadata_missing_at"
        const val KEY_LATEST_RELEASE = "latest_release"
        const val KEY_LAST_PROMPTED_VERSION_CODE = "last_prompted_version_code"
    }
}
