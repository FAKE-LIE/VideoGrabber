package com.videograbber.app.download

internal enum class HlsGuardError {
    CYCLE,
    TOO_DEEP
}

internal object HlsPlaylistGuard {
    const val MAX_MASTER_DEPTH = 4

    fun validate(
        currentUrl: String,
        nextUrl: String,
        visited: Set<String>,
        depth: Int
    ): HlsGuardError? = when {
        nextUrl == currentUrl || nextUrl in visited -> HlsGuardError.CYCLE
        depth >= MAX_MASTER_DEPTH -> HlsGuardError.TOO_DEEP
        else -> null
    }
}
