package com.videograbber.app.domain.model

import androidx.annotation.StringRes
import java.util.Locale

enum class AppLanguage(
    val tag: String,
    val locale: Locale,
    @StringRes val labelRes: Int,
) {
    ZH_CN(
        "zh-CN",
        Locale.SIMPLIFIED_CHINESE,
        com.videograbber.app.R.string.language_chinese
    ),
    ENGLISH(
        "en",
        Locale.ENGLISH,
        com.videograbber.app.R.string.language_english
    ),
}
