package com.videograbber.app.i18n

import com.videograbber.app.R

fun mediaTitleText(raw: String): UiText {
    when (raw.trim()) {
        "未命名媒体" -> return text(R.string.title_untitled_media)
        "X 推文媒体" -> return text(R.string.title_x_post_media)
        "抖音作品" -> return text(R.string.title_douyin_post)
        "微信视频号" -> return text(R.string.platform_wechat_channels)
        "网页嗅探" -> return text(R.string.web_sniffer_title)
    }

    val generated = Regex("""^媒体_(\d+)$""").matchEntire(raw.trim())
    if (generated != null) {
        return text(R.string.title_generated_media, generated.groupValues[1])
    }

    return UiText.Raw(raw)
}
