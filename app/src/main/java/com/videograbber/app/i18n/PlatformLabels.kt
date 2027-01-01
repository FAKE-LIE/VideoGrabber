package com.videograbber.app.i18n

import com.videograbber.app.R

/**
 * Platform names are stored as stable identifiers in extraction results and
 * history. Resolve them only for display so persisted names follow the
 * currently selected language.
 */
fun platformUiText(raw: String): UiText = when (raw) {
    "B站" -> text(R.string.platform_bilibili)
    "抖音" -> text(R.string.platform_douyin)
    "小红书" -> text(R.string.platform_xiaohongshu)
    "微信视频号" -> text(R.string.platform_wechat_channels)
    "微信视频号（不支持）" -> text(R.string.platform_wechat_channels_unsupported)
    "M3U8 流" -> text(R.string.platform_m3u8)
    "视频直链" -> text(R.string.platform_direct_video)
    "图片/动图" -> text(R.string.platform_image_gif)
    "通用网页" -> text(R.string.platform_webpage)
    else -> UiText.Raw(raw)
}
