package com.videograbber.app.extract

import com.videograbber.app.domain.model.ExtractResult
import com.videograbber.app.domain.model.VideoCandidate
import com.videograbber.app.domain.model.VideoStreamType
import okhttp3.Request
import org.json.JSONObject
import java.net.URLDecoder

/**
 * 抖音公开分享链接轻量解析器（视频 + 图文笔记）。
 * 若分享页触发验证或风控，返回 null 以自动交由 yt-dlp 或内置网页嗅探器处理。
 */
object DouyinExtractor {
    private val idRegex = Regex("""/(?:video|note)/(\d{15,22})""")
    private val routerDataRegex = Regex(
        """window\._ROUTER_DATA\s*=\s*(\{.+?\})\s*</script>""",
        setOf(RegexOption.DOT_MATCHES_ALL)
    )
    private val renderDataRegex = Regex(
        """<script id="RENDER_DATA"[^>]*>(.*?)</script>""",
        setOf(RegexOption.DOT_MATCHES_ALL)
    )

    fun isDouyinUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("douyin.com") || lower.contains("iesdouyin.com")
    }

    fun extract(rawUrl: String): ExtractResult? {
        val mobileUa = VideoExtractor.MOBILE_UA
        // 1. 解析短链跳转获取真实 item ID
        val resolvedUrl = runCatching {
            val req = Request.Builder()
                .url(rawUrl)
                .header("User-Agent", mobileUa)
                .build()
            VideoExtractor.httpClient.newCall(req).execute().use { resp ->
                resp.request.url.toString()
            }
        }.getOrDefault(rawUrl)

        val itemId = idRegex.find(resolvedUrl)?.groupValues?.get(1) ?: return null
        val shareUrl = "https://www.iesdouyin.com/share/video/$itemId/"

        val html = runCatching {
            val req = Request.Builder()
                .url(shareUrl)
                .header("User-Agent", mobileUa)
                .header("Accept-Language", "zh-CN,zh;q=0.9")
                .build()
            VideoExtractor.httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) "" else resp.body?.string().orEmpty()
            }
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

        // 图文笔记
        val images = itemObj.optJSONArray("images")
        if (images != null && images.length() > 0) {
            for (i in 0 until images.length()) {
                val img = images.optJSONObject(i) ?: continue
                val urlList = img.optJSONArray("url_list") ?: continue
                val imgUrl = (0 until urlList.length()).mapNotNull { urlList.optString(it).takeIf { u -> u.startsWith("http") } }
                    .firstOrNull() ?: continue
                if (coverUrl.isBlank()) coverUrl = imgUrl
                candidates.add(
                    VideoCandidate(
                        url = imgUrl,
                        title = "${title}_图${i + 1}",
                        qualityLabel = "高清原图 #${i + 1}",
                        streamType = if (imgUrl.contains(".webp", true)) VideoStreamType.IMAGE_WEBP else VideoStreamType.IMAGE_JPG,
                        referer = "https://www.douyin.com/",
                        coverUrl = imgUrl,
                        sourceTag = "抖音图文",
                        platformName = "抖音"
                    )
                )
            }
        }

        // 视频流
        val video = itemObj.optJSONObject("video")
        if (video != null) {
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
            candidates = candidates
        )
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
