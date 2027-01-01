package com.videograbber.app.data.update

import org.junit.Assert.assertEquals
import org.junit.Test

class AppUpdateSourceTest {

    @Test
    fun releaseBuildCannotUseTestSource() {
        assertEquals(
            AppUpdateSource.OFFICIAL_RELEASE_API,
            AppUpdateSource.resolve(
                debugBuild = false,
                testSourceUrl = "https://api.github.com/repos/test/test/releases/latest"
            )
        )
    }

    @Test
    fun debugBuildCanUseHttpsTestSource() {
        val testSource = "https://api.github.com/repos/test/test/releases/latest"
        assertEquals(
            testSource,
            AppUpdateSource.resolve(debugBuild = true, testSourceUrl = testSource)
        )
        assertEquals(
            AppUpdateSource.OFFICIAL_RELEASE_API,
            AppUpdateSource.resolve(debugBuild = true, testSourceUrl = "")
        )
    }
}
