package com.videograbber.app.extract

import com.videograbber.app.domain.model.ExtractResult
import com.videograbber.app.domain.model.PlatformCookieSite
import com.videograbber.app.domain.model.VideoCandidate
import com.videograbber.app.domain.model.VideoStreamType
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject

/**
 * Xiaohongshu public note parser.
 *
 * The public note page is fetched with the mobile UA and parsed from
 * window.__INITIAL_STATE__. No cookie is required for public notes; when the
 * user saved a Cookie header it is sent only to HTTPS xiaohongshu.com URLs.
 */
object XhsExtractor {
    private const val REQUIRED_HOST_REFERER = "https://www.xiaohongshu.com/"

    fun isXhsUrl(url: String): Boolean {
        val host = url.toHttpUrlOrNull()?.host ?: return false
        return host.equals("xhslink.com", ignoreCase = true) ||
            host.endsWith(".xhslink.com", ignoreCase = true) ||
            PlatformCookiePolicy.isOfficialHost(host, PlatformCookieSite.XHS)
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
        val page = runCatching {
            PlatformWebClient.fetch(
                rawUrl = rawUrl,
                site = PlatformCookieSite.XHS,
                cookieHeader = cookieHeader,
                headers = mapOf(
                    "User-Agent" to VideoExtractor.MOBILE_UA,
                    "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
                    "Accept-Language" to "zh-CN,zh;q=0.9",
                ),
                client = client,
            )
        }.getOrNull() ?: return null
        val finalUrl = page.finalUrl
        val html = page.html

        if (html.isBlank() || finalUrl.contains("/login", ignoreCase = true)) {
            return null
        }

        val state = extractInitialState(html) ?: return null
        val root = runCatching { JSONObject(state) }.getOrNull() ?: return null
        val note = findNote(root) ?: return null

        val noteId = note.optString("noteId").trim()
        val noteType = note.optString("type").trim()
        val desc = note.optString("desc").trim()
        val rawTitle = note.optString("title").trim()
        val titleText = rawTitle.ifBlank { desc.lineSequence().firstOrNull().orEmpty().trim() }
        val author = note.optJSONObject("user")?.optString("nickName").orEmpty()
        val baseTitle = buildString {
            append("小红书_")
            if (author.isNotBlank()) append(author).append('_')
            append(titleText.take(28).ifBlank { noteId })
        }

        val imageList = note.optJSONArray("imageList")
        val video = note.optJSONObject("video")
        val candidates = mutableListOf<VideoCandidate>()
        var coverUrl = ""

        if (noteType == "video" || (video != null && (imageList == null || imageList.length() == 0))) {
            val stream = video?.optJSONObject("media")?.optJSONObject("stream")
            val selected = selectBestStream(stream)
            val originKey = video?.optJSONObject("consumer")
                ?.optString("originVideoKey")
                .orEmpty()
                .trim()
            val originUrl = if (originKey.isNotBlank()) {
                "https://sns-video-bd.xhscdn.com/$originKey"
            } else {
                ""
            }
            val pageVideoUrl = selected?.url.orEmpty()
            val primaryUrl = originUrl.ifBlank { pageVideoUrl }
            if (primaryUrl.isNotBlank()) {
                val firstImage = imageList?.optJSONObject(0)
                coverUrl = xhsCoverUrl(firstImage) ?: pageVideoUrl
                candidates.add(
                    VideoCandidate(
                        url = primaryUrl,
                        title = baseTitle,
                        qualityLabel = if (originUrl.isNotBlank()) {
                            "原画视频（无水印）"
                        } else {
                            "原画视频"
                        },
                        streamType = VideoStreamType.MP4,
                        durationSec = selected?.durationMs?.div(1000) ?: 0,
                        referer = REQUIRED_HOST_REFERER,
                        coverUrl = coverUrl,
                        sourceTag = "小红书原视频",
                        platformName = "小红书",
                        userAgent = VideoExtractor.MOBILE_UA,
                        fallbackUrl = if (
                            originUrl.isNotBlank() &&
                            pageVideoUrl.isNotBlank() &&
                            pageVideoUrl != originUrl
                        ) {
                            pageVideoUrl
                        } else {
                            ""
                        }
                    )
                )
            }
        } else if (imageList != null) {
            for (index in 0 until imageList.length()) {
                val image = imageList.optJSONObject(index) ?: continue
                val fileId = image.optString("fileId").trim()
                val live = image.optBoolean("livePhoto", false)
                val pageImageUrl = xhsPageImageUrl(image)
                val originalImageUrl = if (fileId.isNotBlank()) {
                    val host = if (live) "sns-img-bd.xhscdn.com" else "sns-img-qc.xhscdn.com"
                    "https://$host/$fileId"
                } else {
                    ""
                }
                val cover = originalImageUrl.ifBlank { pageImageUrl }
                if (coverUrl.isBlank()) coverUrl = cover

                if (live) {
                    val liveVideoUrl = selectBestStream(image.optJSONObject("stream"))?.url.orEmpty()
                    if (liveVideoUrl.isNotBlank()) {
                        candidates.add(
                            VideoCandidate(
                                url = originalImageUrl.ifBlank { pageImageUrl },
                                title = "${baseTitle}_实况${index + 1}",
                                qualityLabel = "实况照片（Motion Photo）",
                                streamType = VideoStreamType.IMAGE_JPG,
                                referer = REQUIRED_HOST_REFERER,
                                coverUrl = cover,
                                sourceTag = "小红书实况",
                                platformName = "小红书",
                                userAgent = VideoExtractor.MOBILE_UA,
                                // Live-photo stills must stay watermark-free. The
                                // page image is only a last-resort image, so never
                                // attach it as a live still fallback.
                                alternateUrl = if (originalImageUrl.isNotBlank()) {
                                    "https://sns-img-qc.xhscdn.com/$fileId"
                                } else {
                                    ""
                                },
                                fallbackUrl = "",
                                motionPhotoVideoUrl = liveVideoUrl,
                            )
                        )
                    } else if (pageImageUrl.isNotBlank()) {
                        candidates.add(
                            staticImageCandidate(
                                baseTitle = baseTitle,
                                index = index,
                                imageUrl = pageImageUrl,
                                fallbackUrl = "",
                                fallbackImage = pageImageUrl,
                                referer = REQUIRED_HOST_REFERER,
                            )
                        )
                    }
                } else if (pageImageUrl.isNotBlank() || originalImageUrl.isNotBlank()) {
                    candidates.add(
                        staticImageCandidate(
                            baseTitle = baseTitle,
                            index = index,
                            imageUrl = originalImageUrl.ifBlank { pageImageUrl },
                            fallbackUrl = if (
                                originalImageUrl.isNotBlank() &&
                                pageImageUrl.isNotBlank() &&
                                pageImageUrl != originalImageUrl
                            ) {
                                pageImageUrl
                            } else {
                                ""
                            },
                            fallbackImage = pageImageUrl,
                            referer = REQUIRED_HOST_REFERER,
                        )
                    )
                }
            }
        }

        if (candidates.isEmpty()) return null
        return ExtractResult(
            sourceUrl = finalUrl,
            pageTitle = titleText.ifBlank { baseTitle },
            platformName = "小红书",
            authorName = author,
            coverUrl = coverUrl,
            candidates = candidates,
            durationSec = candidates.maxOfOrNull { it.durationSec } ?: 0,
        )
    }

    private fun staticImageCandidate(
        baseTitle: String,
        index: Int,
        imageUrl: String,
        fallbackUrl: String,
        fallbackImage: String,
        referer: String,
    ): VideoCandidate {
        val streamType = detectImageType(fallbackImage.ifBlank { imageUrl })
        return VideoCandidate(
            url = imageUrl,
            title = "${baseTitle}_图${index + 1}",
            qualityLabel = "高清原图 #${index + 1}",
            streamType = streamType,
            referer = referer,
            coverUrl = imageUrl,
            sourceTag = "小红书原图",
            platformName = "小红书",
            userAgent = VideoExtractor.MOBILE_UA,
            fallbackUrl = fallbackUrl,
        )
    }

    private fun xhsCoverUrl(image: JSONObject?): String? {
        if (image == null) return null
        val fileId = image.optString("fileId").trim()
        val live = image.optBoolean("livePhoto", false)
        if (fileId.isNotBlank()) {
            val host = if (live) "sns-img-bd.xhscdn.com" else "sns-img-qc.xhscdn.com"
            return "https://$host/$fileId"
        }
        return xhsPageImageUrl(image)
    }

    private fun xhsPageImageUrl(image: JSONObject): String {
        val direct = image.optString("url").trim()
        if (direct.isNotBlank()) return direct
        val info = image.optJSONArray("infoList") ?: return ""
        for (i in 0 until info.length()) {
            val url = info.optJSONObject(i)?.optString("url").orEmpty()
            if (url.isNotBlank()) return url
        }
        return ""
    }

    private fun detectImageType(url: String): VideoStreamType {
        val lower = url.lowercase()
        return when {
            lower.contains(".webp", true) || lower.contains("h5_1080webp", true) -> VideoStreamType.IMAGE_WEBP
            lower.contains(".png", true) -> VideoStreamType.IMAGE_PNG
            lower.contains(".gif", true) -> VideoStreamType.GIF_IMAGE
            else -> VideoStreamType.IMAGE_JPG
        }
    }

    private data class SelectedStream(
        val url: String,
        val durationMs: Int,
    )

    private fun selectBestStream(stream: JSONObject?): SelectedStream? {
        if (stream == null) return null
        val codecOrder = listOf("h264", "h265", "h266", "av1")
        for (codec in codecOrder) {
            val array = stream.optJSONArray(codec) ?: continue
            val entries = ArrayList<SelectedStream>()
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val url = item.optString("masterUrl").trim().ifBlank {
                    val backups = item.optJSONArray("backupUrls")
                    if (backups != null && backups.length() > 0) {
                        backups.optString(0).trim()
                    } else {
                        ""
                    }
                }
                if (url.isBlank()) continue
                entries.add(
                    SelectedStream(
                        url = secureUrl(url),
                        durationMs = item.optInt("duration", 0),
                    )
                )
            }
            if (entries.isNotEmpty()) {
                return entries.maxByOrNull { it.durationMs } ?: entries.first()
            }
        }
        return null
    }

    private fun secureUrl(url: String): String =
        if (url.startsWith("http://")) "https://" + url.removePrefix("http://") else url

    private fun extractInitialState(html: String): String? {
        val marker = "window.__INITIAL_STATE__"
        val markerIndex = html.indexOf(marker)
        if (markerIndex < 0) return null
        val start = html.indexOf('{', markerIndex + marker.length)
        if (start < 0) return null

        var depth = 0
        var inString = false
        var escaped = false
        for (index in start until html.length) {
            val c = html[index]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (c == '\\') {
                    escaped = true
                } else if (c == '"') {
                    inString = false
                }
            } else {
                when (c) {
                    '"' -> inString = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) {
                            return replaceBareUndefined(html.substring(start, index + 1))
                        }
                    }
                }
            }
        }
        return null
    }

    private fun replaceBareUndefined(raw: String): String {
        val out = StringBuilder(raw.length)
        var inString = false
        var escaped = false
        var index = 0
        while (index < raw.length) {
            val c = raw[index]
            if (inString) {
                out.append(c)
                if (escaped) {
                    escaped = false
                } else if (c == '\\') {
                    escaped = true
                } else if (c == '"') {
                    inString = false
                }
                index++
            } else if (c == '"') {
                inString = true
                out.append(c)
                index++
            } else if (raw.startsWith("undefined", index)) {
                out.append("null")
                index += 9
            } else {
                out.append(c)
                index++
            }
        }
        return out.toString()
    }

    private fun findNote(node: Any?): JSONObject? {
        when (node) {
            is JSONObject -> {
                if (node.has("noteId") && (node.has("imageList") || node.has("video"))) {
                    return node
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val found = findNote(node.opt(keys.next()))
                    if (found != null) return found
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    val found = findNote(node.opt(i))
                    if (found != null) return found
                }
            }
        }
        return null
    }
}
