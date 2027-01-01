package com.videograbber.app.data.update

object AppUpdatePolicy {
    const val CHECK_INTERVAL_MS: Long = 24L * 60L * 60L * 1000L

    fun shouldAutoCheck(
        nowMs: Long,
        lastSuccessAtMs: Long?,
        lastMetadataMissingAtMs: Long?,
    ): Boolean {
        val last = listOfNotNull(lastSuccessAtMs, lastMetadataMissingAtMs).maxOrNull()
            ?: return true
        return nowMs - last >= CHECK_INTERVAL_MS
    }

    fun isUpdateAvailable(currentVersionCode: Long, release: AppUpdateRelease): Boolean =
        release.versionCode.toLong() > currentVersionCode

    fun selectApkAsset(
        release: AppUpdateRelease,
        supportedAbis: List<String>,
    ): AppUpdateAsset? {
        for (abi in supportedAbis) {
            val expectedName = "VideoGrabber-v${release.versionName}-$abi-zh-CN.apk"
            release.assets.firstOrNull { it.name == expectedName }?.let { return it }
        }
        return null
    }
}
