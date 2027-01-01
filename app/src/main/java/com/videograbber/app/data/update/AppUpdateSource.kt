package com.videograbber.app.data.update

object AppUpdateSource {
    const val OFFICIAL_RELEASE_API =
        "https://api.github.com/repos/FAKE-LIE/VideoGrabber/releases/latest"

    fun resolve(debugBuild: Boolean, testSourceUrl: String?): String {
        if (debugBuild && !testSourceUrl.isNullOrBlank()) return testSourceUrl
        return OFFICIAL_RELEASE_API
    }
}
