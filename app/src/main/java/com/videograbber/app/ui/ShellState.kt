package com.videograbber.app.ui

import com.videograbber.app.i18n.UiText

/** 去掉下载任务里的进度字段，只保留外壳关心的内容。 */
internal fun MainUiState.withoutProgress(): MainUiState = copy(
    activeTasks = activeTasks.map {
        it.copy(
            downloadedBytes = 0L,
            totalBytes = -1L,
            speedBytesPerSec = 0L,
            progressPercent = -1f,
            statusDetail = UiText.Raw(""),
            segmentDone = 0,
            segmentTotal = 0
        )
    }
)
