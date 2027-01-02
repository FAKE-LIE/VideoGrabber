package com.videograbber.app.extract

import com.videograbber.app.R
import com.videograbber.app.domain.model.ExtractResult
import com.videograbber.app.domain.model.PlatformCookieSite
import com.videograbber.app.domain.model.VideoCandidate
import com.videograbber.app.domain.model.VideoStreamType
import com.videograbber.app.i18n.UiText
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder

/**
 * 抖音公开分享链接轻量解析器（视频 + 图文笔记）。
 * 若分享页触发验证或风控，返回 null 以自动交由 yt-dlp 或内置网页嗅探器处理。
 */
object DouyinExtractor {
    private val idRegex = Regex("""/(?:video|note|slides)/(\d{15,22})""")
    private val routerDataRegex = Regex(
        """window\._ROUTER_DATA\s*=\s*(\{.+?\})\s*</script>""",
        setOf(RegexOption.DOT_MATCHES_ALL)
    )
    private val renderDataRegex = Regex(
        """<script id="RENDER_DATA"[^>]*>(.*?)</script>""",
        setOf(RegexOption.DOT_MATCHES_ALL)
    )

    fun isDouyinUrl(url: String): Boolean {
        val host = url.toHttpUrlOrNull()?.host ?: return false
        return PlatformCookiePolicy.isOfficialHost(host, PlatformCookieSite.DOUYIN)
    }

    fun extract(
        rawUrl: String,
        cookieHeader: String = "",
    ): ExtractResult? = extractWithClient(
        rawUrl = rawUrl,
        cookieHeader = cookieHeader,
        client = PlatformWebClient.defaultClient,
    )

    internal fun extractWithClient(
        rawUrl: String,
        cookieHeader: String,
        client: OkHttpClient,
    ): ExtractResult? {
        val mobileUa = VideoExtractor.MOBILE_UA
        // 1. 解析短链跳转获取真实 item ID
        val resolvedUrl = runCatching {
            PlatformWebClient.fetch(
                rawUrl = rawUrl,
                site = PlatformCookieSite.DOUYIN,
                cookieHeader = cookieHeader,
                headers = mapOf("User-Agent" to mobileUa),
                client = client,
            )?.finalUrl
        }.getOrNull() ?: rawUrl

        val itemId = idRegex.find(resolvedUrl)?.groupValues?.get(1) ?: return null
        val sharePath = if (resolvedUrl.contains("/note/")) "note" else "video"
        val shareUrl = "https://www.iesdouyin.com/share/$sharePath/$itemId/"

        val html = runCatching {
            PlatformWebClient.fetch(
                rawUrl = shareUrl,
                site = PlatformCookieSite.DOUYIN,
                cookieHeader = cookieHeader,
                headers = mapOf(
                    "User-Agent" to mobileUa,
                    "Accept-Language" to "zh-CN,zh;q=0.9",
                ),
                client = client,
            )?.html.orEmpty()
        }.getOrDefault("")

        if (html.isBlank()) return null

        val routerJsonStr = routerDataRegex.find(html)?.groupValues?.get(1)
            ?: renderDataRegex.find(html)?.groupValues?.get(1)?.let {
                runCatching { URLDecoder.decode(it, "UTF-8") }.getOrNull()
            }
            ?: return null

        val root = runCatching { JSONObject(routerJsonStr) }.getOrNull() ?: return null
        val itemObj = findAwemeDetail(root) ?: return null

        val desc = itemObj.optString("desc").trim()
        val author = itemObj.optJSONObject("author")?.optString("nickname").orEmpty()
        val title = buildString {
            append("抖音_")
            if (author.isNotBlank()) append("${author}_")
            append(desc.take(28).ifBlank { itemId })
        }

        val candidates = mutableListOf<VideoCandidate>()
        var coverUrl = ""
        var hasLiveVideo = false

        // 图文笔记（含图集与实况图）
        val images = itemObj.optJSONArray("images")
        val hasImages = images != null && images.length() > 0
        if (hasImages) {
            for (i in 0 until images.length()) {
                val img = images.optJSONObject(i) ?: continue
                val urlList = img.optJSONArray("url_list") ?: continue
                val imgUrl = (0 until urlList.length()).mapNotNull { urlList.optString(it).takeIf { u -> u.startsWith("http") } }
                    .firstOrNull() ?: continue
                val fallbackUrl = firstHttpUrl(img.optJSONArray("download_url_list"))
                if (coverUrl.isBlank()) coverUrl = imgUrl
                val liveVideoUrl = findPlayUrl(img.optJSONObject("video"))
                val streamType = if (imgUrl.contains(".webp", true)) {
                    VideoStreamType.IMAGE_WEBP
                } else {
                    VideoStreamType.IMAGE_JPG
                }
                if (liveVideoUrl.isNotBlank()) {
                    hasLiveVideo = true
                    candidates.add(
                        VideoCandidate(
                            url = imgUrl,
                            title = "${title}_实况${i + 1}",
                            qualityLabel = "实况照片（Motion Photo，未验证）",
                            streamType = streamType,
                            referer = "https://www.douyin.com/",
                            coverUrl = imgUrl,
                            sourceTag = "抖音实况（未验证）",
                            platformName = "抖音",
                            userAgent = mobileUa,
                            fallbackUrl = if (fallbackUrl.isNotBlank() && fallbackUrl != imgUrl) fallbackUrl else "",
                            motionPhotoVideoUrl = liveVideoUrl,
                        )
                    )
                } else {
                    candidates.add(
                        VideoCandidate(
                            url = imgUrl,
                            title = "${title}_图${i + 1}",
                            qualityLabel = "高清原图 #${i + 1}",
                            streamType = streamType,
                            referer = "https://www.douyin.com/",
                            coverUrl = imgUrl,
                            sourceTag = "抖音图文",
                            platformName = "抖音",
                            userAgent = mobileUa,
                            fallbackUrl = if (fallbackUrl.isNotBlank() && fallbackUrl != imgUrl) fallbackUrl else "",
                        )
                    )
                }
            }
        }

        // 视频流（纯视频作品；图集/实况的顶层 video 常常只是背景音乐）
        val video = itemObj.optJSONObject("video")
        if (video != null && !hasImages) {
            val coverArr = video.optJSONObject("cover")?.optJSONArray("url_list")
            if (coverUrl.isBlank() && coverArr != null && coverArr.length() > 0) {
                coverUrl = coverArr.optString(0)
            }
            val durationSec = (video.optInt("duration", 0) / 1000).coerceAtLeast(0)
            val playAddr = video.optJSONObject("play_addr")
            val urlList = playAddr?.optJSONArray("url_list")
            if (urlList != null && urlList.length() > 0) {
                val rawPlay = urlList.optString(0)
                if (rawPlay.startsWith("http")) {
                    // 优先尝试官方公开无水印地址 play
                    val cleanPlay = rawPlay.replace("playwm", "play")
                    candidates.add(
                        VideoCandidate(
                            url = cleanPlay,
                            title = title,
                            qualityLabel = "原画 MP4（去水印直链）",
                            streamType = VideoStreamType.MP4,
                            durationSec = durationSec,
                            referer = "https://www.douyin.com/",
                            coverUrl = coverUrl,
                            sourceTag = "抖音公开解析",
                            platformName = "抖音"
                        )
                    )
                }
            }
        }

        if (candidates.isEmpty()) return null
        return ExtractResult(
            sourceUrl = resolvedUrl,
            pageTitle = title,
            platformName = "抖音",
            authorName = author,
            coverUrl = coverUrl,
            candidates = candidates,
            tipMessage = if (hasImages && !hasLiveVideo) {
                UiText.Res(R.string.video_tip_douyin_image_no_motion)
            } else {
                null
            },
        )
    }

    private fun firstHttpUrl(array: JSONArray?): String {
        if (array == null) return ""
        for (i in 0 until array.length()) {
            val value = array.optString(i).trim()
            if (value.startsWith("http")) return value
        }
        return ""
    }

    private fun findPlayUrl(video: JSONObject?): String {
        if (video == null) return ""
        val keys = listOf("play_addr", "play_addr_h264", "download_addr")
        for (key in keys) {
            val obj = video.optJSONObject(key) ?: continue
            val raw = firstHttpUrl(obj.optJSONArray("url_list"))
            if (raw.isNotBlank()) {
                return raw.replace("playwm", "play")
            }
        }
        return ""
    }

    private fun findAwemeDetail(node: Any?): JSONObject? {
        when (node) {
            is JSONObject -> {
                if (node.has("video") || node.has("images")) {
                    if (node.has("aweme_id") || node.has("desc")) return node
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val found = findAwemeDetail(node.opt(key))
                    if (found != null) return found
                }
            }
            is org.json.JSONArray -> {
                for (i in 0 until node.length()) {
                    val found = findAwemeDetail(node.opt(i))
                    if (found != null) return found
                }
            }
        }
        return null
    }
}
