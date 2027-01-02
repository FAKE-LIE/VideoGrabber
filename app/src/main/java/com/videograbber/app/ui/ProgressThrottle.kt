package com.videograbber.app.ui

import com.videograbber.app.domain.model.DownloadStatus

/** 限制单个任务的进度刷新频率；状态变化时立即放行。 */
internal class ProgressThrottle(
    private val intervalMs: Long = 250L,
    private val clock: () -> Long = { System.nanoTime() / 1_000_000 }
) {
    private var lastStatus: DownloadStatus? = null
    private var lastEmitMs = 0L

    @Synchronized
    fun shouldEmit(status: DownloadStatus): Boolean {
        val now = clock()
        if (status == lastStatus && now - lastEmitMs < intervalMs) return false
        lastStatus = status
        lastEmitMs = now
        return true
    }
}
