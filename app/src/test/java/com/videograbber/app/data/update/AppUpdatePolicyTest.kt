package com.videograbber.app.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdatePolicyTest {

    @Test
    fun comparesMetadataVersionCodeWithInstalledVersionCode() {
        val release = release()
        assertTrue(AppUpdatePolicy.isUpdateAvailable(11L, release))
        assertFalse(AppUpdatePolicy.isUpdateAvailable(12L, release))
        assertFalse(AppUpdatePolicy.isUpdateAvailable(13L, release))
    }

    @Test
    fun autoCheckUsesSuccessCacheFor24Hours() {
        val now = 1_000_000_000L
        assertFalse(AppUpdatePolicy.shouldAutoCheck(now, now - hours(23), null))
        assertTrue(AppUpdatePolicy.shouldAutoCheck(now, now - hours(25), null))
    }

    @Test
    fun autoCheckUsesMetadataMissingCacheFor24Hours() {
        val now = 1_000_000_000L
        assertFalse(AppUpdatePolicy.shouldAutoCheck(now, null, now - hours(23)))
        assertTrue(AppUpdatePolicy.shouldAutoCheck(now, null, now - hours(25)))
        assertFalse(AppUpdatePolicy.shouldAutoCheck(now, now - hours(48), now - hours(23)))
    }

    @Test
    fun selectsApkInDeviceAbiPreferenceOrder() {
        val assets = listOf(
            asset("VideoGrabber-v2.2.0-arm64-v8a-zh-CN.apk"),
            asset("VideoGrabber-v2.2.0-armeabi-v7a-zh-CN.apk")
        )
        val release = release(assets = assets)
        assertEquals(
            "VideoGrabber-v2.2.0-armeabi-v7a-zh-CN.apk",
            AppUpdatePolicy.selectApkAsset(
                release,
                listOf("armeabi-v7a", "arm64-v8a")
            )?.name
        )
        assertEquals(
            "VideoGrabber-v2.2.0-arm64-v8a-zh-CN.apk",
            AppUpdatePolicy.selectApkAsset(
                release,
                listOf("arm64-v8a", "armeabi-v7a")
            )?.name
        )
        assertNull(AppUpdatePolicy.selectApkAsset(release, listOf("x86_64")))
    }

    private fun hours(count: Long): Long = count * 60L * 60L * 1000L

    private fun asset(name: String): AppUpdateAsset =
        AppUpdateAsset(name, "https://example.com/$name", 100L, null)

    private fun release(assets: List<AppUpdateAsset> = emptyList()): AppUpdateRelease =
        AppUpdateRelease(
            versionCode = 12,
            versionName = "2.2.0",
            releaseNotesZh = "说明",
            releaseNotesEn = "Notes",
            htmlUrl = "https://example.com/release",
            assets = assets
        )
}
