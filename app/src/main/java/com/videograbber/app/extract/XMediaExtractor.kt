package com.videograbber.app.extract

import com.videograbber.app.domain.model.ExtractResult
import com.videograbber.app.domain.model.VideoCandidate
import com.videograbber.app.domain.model.VideoStreamType
import com.videograbber.app.domain.model.XGifMode
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI

/**
 * X（Twitter）公开推文原媒体解析器。
 * 支持提取：
 * - 原画质视频（按码率/分辨率从高到低排列）
 * - GIF 动图（原 MP4 文件 + 可选 FFmpeg 本地转存真 .gif）
 * - 高清原图（自动拼接 name=orig 获取最高分辨率，支持多图）
 *
 * 仅请求公开推文，不包含登录绕过或 DRM 解密逻辑。
 */
object XMediaExtractor {
    private val statusIdRegex = Regex("""(?:status|statuses)/(\d{10,22})""")

    fun isXUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("://x.com/") ||
            lower.contains("://www.x.com/") ||
            lower.contains("://mobile.x.com/") ||
            lower.contains("://twitter.com/") ||
            lower.contains("://www.twitter.com/") ||
            lower.contains("://mobile.twitter.com/") ||
            lower.contains("://fxtwitter.com/") ||
            lower.contains("://vxtwitter.com/") ||
            lower.contains("://fixupx.com/") ||
            lower.contains("://t.co/")
    }

    fun extract(rawUrl: String, ua: String, xGifMode: XGifMode): ExtractResult? {
        var resolvedUrl = rawUrl
        if (rawUrl.contains("://t.co/", ignoreCase = true)) {
            resolvedUrl = resolveRedirect(rawUrl, ua)
        }
        val tweetId = statusIdRegex.find(resolvedUrl)?.groupValues?.get(1) ?: return null

        // 1. 优先尝试 X 官方公开 Syndication 接口（无需登录）
        runCatching { parseSyndication(tweetId, resolvedUrl, ua, xGifMode) }
            .getOrNull()
            ?.takeIf { it.candidates.isNotEmpty() }
            ?.let { return it }

        // 2. 兜底尝试 FxTwitter 公开 JSON 接口
        runCatching { parseFxTwitter(tweetId, resolvedUrl, ua, xGifMode) }
            .getOrNull()
            ?.takeIf { it.candidates.isNotEmpty() }
            ?.let { return it }

        // 3. 兜底尝试 VxTwitter 公开 JSON 接口
        runCatching { parseVxTwitter(tweetId, resolvedUrl, ua, xGifMode) }
            .getOrNull()
            ?.takeIf { it.candidates.isNotEmpty() }
            ?.let { return it }

        return null
    }

    private fun resolveRedirect(url: String, ua: String): String {
        return runCatching {
            val req = Request.Builder().url(url).header("User-Agent", ua).build()
            VideoExtractor.httpClient.newCall(req).execute().use { resp ->
                resp.request.url.toString()
            }
        }.getOrDefault(url)
    }

    /**
     * 生成 X 官方 syndication 公开 embed token（纯本地计算，与官方前端 widgets.js 一致）
     */
    private fun computeSyndicationToken(tweetId: String): String {
        val idNum = tweetId.toDoubleOrNull() ?: return "0"
        val value = (idNum / 1e15) * PI
        val intPart = value.toLong()
        var frac = value - intPart
        val sb = StringBuilder()
        sb.append(intPart.toString(36))
        if (frac > 0) {
            sb.append('.')
            repeat(10) {
                frac *= 36
                val digit = frac.toInt()
                sb.append(digit.toString(36))
                frac -= digit
            }
        }
        return sb.toString().replace(Regex("[0.]+"), "").ifBlank { "0" }
    }

    private fun parseSyndication(
        tweetId: String,
        sourceUrl: String,
        ua: String,
        xGifMode: XGifMode
    ): ExtractResult? {
        val token = computeSyndicationToken(tweetId)
        val apiUrl = "https://cdn.syndication.twimg.com/tweet-result?id=$tweetId&lang=zh-cn&token=$token"
        val json = fetchJson(apiUrl, ua, "https://platform.twitter.com/") ?: return null

        val user = json.optJSONObject("user")
        val authorName = user?.optString("name").orEmpty()
        val screenName = user?.optString("screen_name").orEmpty()
        val authorLabel = listOf(authorName, if (screenName.isNotBlank()) "@$screenName" else "")
            .filter { it.isNotBlank() }.joinToString(" ")
        val text = cleanTweetText(json.optString("text"))
        val baseTitle = buildTweetTitle(screenName, text, tweetId)

        val candidates = mutableListOf<VideoCandidate>()
        var coverUrl = ""
        var maxDuration = 0

        val mediaDetails = json.optJSONArray("mediaDetails") ?: JSONArray()
        for (i in 0 until mediaDetails.length()) {
            val m = mediaDetails.optJSONObject(i) ?: continue
            val type = m.optString("type")
            val thumb = m.optString("media_url_https").ifBlank { m.optString("media_url") }
            if (coverUrl.isBlank() && thumb.isNotBlank()) coverUrl = thumb

            when (type) {
                "photo" -> {
                    val origUrl = upgradeTwitterImageToOrig(thumb)
                    val streamType = detectImageStreamType(origUrl)
                    val idxLabel = if (mediaDetails.length() > 1) "_图${i + 1}" else ""
                    candidates.add(
                        VideoCandidate(
                            url = origUrl,
                            title = "$baseTitle$idxLabel",
                            qualityLabel = if (mediaDetails.length() > 1) "高清原图 #${i + 1}" else "高清原图 (orig)",
                            streamType = streamType,
                            referer = "https://x.com/",
                            coverUrl = thumb,
                            sourceTag = "X 官方接口",
                            platformName = "X / Twitter"
                        )
                    )
                }
                "animated_gif" -> {
                    val variants = m.optJSONObject("video_info")?.optJSONArray("variants") ?: JSONArray()
                    val bestMp4 = pickBestMp4Variant(variants)
                    if (bestMp4 != null) {
                        val idxLabel = if (mediaDetails.length() > 1) "_动图${i + 1}" else "_GIF"
                        addGifCandidates(
                            out = candidates,
                            mp4Url = bestMp4.url,
                            title = "$baseTitle$idxLabel",
                            coverUrl = thumb,
                            sourceTag = "X 动图",
                            xGifMode = xGifMode,
                            indexLabel = if (mediaDetails.length() > 1) " #${i + 1}" else ""
                        )
                    }
                }
                "video" -> {
                    val vInfo = m.optJSONObject("video_info")
                    val durationSec = ((vInfo?.optLong("duration_millis", 0L) ?: 0L) / 1000L).toInt()
                    if (durationSec > maxDuration) maxDuration = durationSec
                    val variants = vInfo?.optJSONArray("variants") ?: JSONArray()
                    val mp4List = listSortedMp4Variants(variants)
                    val idxLabel = if (mediaDetails.length() > 1) "_视频${i + 1}" else ""
                    mp4List.forEachIndexed { vIdx, variant ->
                        val resHint = extractResolutionFromTwitterUrl(variant.url)
                        val kbps = if (variant.bitrate > 0) "${variant.bitrate / 1000} kbps" else ""
                        val quality = buildString {
                            if (vIdx == 0) append("原画 ")
                            append(resHint.ifBlank { if (vIdx == 0) "最高码率" else "画质 ${vIdx + 1}" })
                            if (kbps.isNotBlank()) append(" ($kbps)")
                        }
                        candidates.add(
                            VideoCandidate(
                                url = variant.url,
                                title = "$baseTitle$idxLabel",
                                qualityLabel = quality.trim(),
                                streamType = VideoStreamType.MP4,
                                durationSec = durationSec,
                                referer = "https://x.com/",
                                coverUrl = thumb,
                                sourceTag = if (vIdx == 0) "X 官方接口 · 推荐" else "X 官方接口",
                                platformName = "X / Twitter"
                            )
                        )
                    }
                }
            }
        }

        // Also handle simple `photos` array if mediaDetails omitted
        if (candidates.isEmpty()) {
            val photos = json.optJSONArray("photos") ?: JSONArray()
            for (i in 0 until photos.length()) {
                val p = photos.optJSONObject(i) ?: continue
                val raw = p.optString("url")
                if (raw.isBlank()) continue
                if (coverUrl.isBlank()) coverUrl = raw
                val origUrl = upgradeTwitterImageToOrig(raw)
                val idxLabel = if (photos.length() > 1) "_图${i + 1}" else ""
                candidates.add(
                    VideoCandidate(
                        url = origUrl,
                        title = "$baseTitle$idxLabel",
                        qualityLabel = if (photos.length() > 1) "高清原图 #${i + 1}" else "高清原图 (orig)",
                        streamType = detectImageStreamType(origUrl),
                        referer = "https://x.com/",
                        coverUrl = raw,
                        sourceTag = "X 官方接口",
                        platformName = "X / Twitter"
                    )
                )
            }
        }

        if (candidates.isEmpty()) return null
        return ExtractResult(
            sourceUrl = sourceUrl,
            pageTitle = baseTitle,
            platformName = "X / Twitter",
            authorName = authorLabel,
            coverUrl = coverUrl,
            durationSec = maxDuration,
            candidates = candidates
        )
    }

    private fun parseFxTwitter(
        tweetId: String,
        sourceUrl: String,
        ua: String,
        xGifMode: XGifMode
    ): ExtractResult? {
        val json = fetchJson("https://api.fxtwitter.com/status/$tweetId", ua, "https://x.com/") ?: return null
        val tweet = json.optJSONObject("tweet") ?: return null
        val author = tweet.optJSONObject("author")
        val authorName = author?.optString("name").orEmpty()
        val screenName = author?.optString("screen_name").orEmpty()
        val authorLabel = listOf(authorName, if (screenName.isNotBlank()) "@$screenName" else "")
            .filter { it.isNotBlank() }.joinToString(" ")
        val text = cleanTweetText(tweet.optString("text"))
        val baseTitle = buildTweetTitle(screenName, text, tweetId)

        val media = tweet.optJSONObject("media") ?: return null
        val all = media.optJSONArray("all") ?: JSONArray()
        val candidates = mutableListOf<VideoCandidate>()
        var coverUrl = ""
        var maxDuration = 0

        if (all.length() > 0) {
            for (i in 0 until all.length()) {
                val m = all.optJSONObject(i) ?: continue
                val type = m.optString("type").lowercase()
                val url = m.optString("url")
                val thumb = m.optString("thumbnail_url").ifBlank { url }
                if (coverUrl.isBlank() && thumb.isNotBlank()) coverUrl = thumb
                when (type) {
                    "photo" -> {
                        val origUrl = upgradeTwitterImageToOrig(url)
                        val idxLabel = if (all.length() > 1) "_图${i + 1}" else ""
                        candidates.add(
                            VideoCandidate(
                                url = origUrl,
                                title = "$baseTitle$idxLabel",
                                qualityLabel = if (all.length() > 1) "高清原图 #${i + 1}" else "高清原图 (orig)",
                                streamType = detectImageStreamType(origUrl),
                                referer = "https://x.com/",
                                coverUrl = thumb,
                                sourceTag = "X 公开解析",
                                platformName = "X / Twitter"
                            )
                        )
                    }
                    "gif" -> {
                        if (url.isNotBlank()) {
                            val idxLabel = if (all.length() > 1) "_动图${i + 1}" else "_GIF"
                            addGifCandidates(
                                out = candidates,
                                mp4Url = url,
                                title = "$baseTitle$idxLabel",
                                coverUrl = thumb,
                                sourceTag = "X 动图",
                                xGifMode = xGifMode,
                                indexLabel = if (all.length() > 1) " #${i + 1}" else ""
                            )
                        }
                    }
                    "video" -> {
                        val duration = m.optDouble("duration", 0.0).toInt()
                        if (duration > maxDuration) maxDuration = duration
                        val w = m.optInt("width", 0)
                        val h = m.optInt("height", 0)
                        val formats = m.optJSONArray("formats")
                        val idxLabel = if (all.length() > 1) "_视频${i + 1}" else ""
                        if (formats != null && formats.length() > 0) {
                            val list = mutableListOf<Triple<Int, String, String>>()
                            for (fi in 0 until formats.length()) {
                                val f = formats.optJSONObject(fi) ?: continue
                                val ct = f.optString("container")
                                val fu = f.optString("url")
                                val br = f.optInt("bitrate", 0)
                                if ((ct == "mp4" || fu.contains(".mp4", true)) && fu.startsWith("http")) {
                                    list.add(Triple(br, fu, extractResolutionFromTwitterUrl(fu)))
                                }
                            }
                            list.sortedByDescending { it.first }.distinctBy { it.second }.forEachIndexed { vIdx, (br, fu, res) ->
                                val q = buildString {
                                    if (vIdx == 0) append("原画 ")
                                    append(res.ifBlank { if (w > 0 && h > 0 && vIdx == 0) "${w}x${h}" else "画质 ${vIdx + 1}" })
                                    if (br > 0) append(" (${br / 1000} kbps)")
                                }
                                candidates.add(
                                    VideoCandidate(
                                        url = fu,
                                        title = "$baseTitle$idxLabel",
                                        qualityLabel = q.trim(),
                                        streamType = VideoStreamType.MP4,
                                        durationSec = duration,
                                        referer = "https://x.com/",
                                        coverUrl = thumb,
                                        sourceTag = if (vIdx == 0) "X 公开解析 · 推荐" else "X 公开解析",
                                        platformName = "X / Twitter"
                                    )
                                )
                            }
                        } else if (url.startsWith("http")) {
                            candidates.add(
                                VideoCandidate(
                                    url = url,
                                    title = "$baseTitle$idxLabel",
                                    qualityLabel = if (w > 0 && h > 0) "原画 ${w}x${h}" else "原画 MP4",
                                    streamType = VideoStreamType.MP4,
                                    durationSec = duration,
                                    referer = "https://x.com/",
                                    coverUrl = thumb,
                                    sourceTag = "X 公开解析 · 推荐",
                                    platformName = "X / Twitter"
                                )
                            )
                        }
                    }
                }
            }
        }

        if (candidates.isEmpty()) return null
        return ExtractResult(
            sourceUrl = sourceUrl,
            pageTitle = baseTitle,
            platformName = "X / Twitter",
            authorName = authorLabel,
            coverUrl = coverUrl,
            durationSec = maxDuration,
            candidates = candidates
        )
    }

    private fun parseVxTwitter(
        tweetId: String,
        sourceUrl: String,
        ua: String,
        xGifMode: XGifMode
    ): ExtractResult? {
        val json = fetchJson("https://api.vxtwitter.com/Twitter/status/$tweetId", ua, "https://x.com/") ?: return null
        val screenName = json.optString("user_screen_name")
        val authorName = json.optString("user_name")
        val authorLabel = listOf(authorName, if (screenName.isNotBlank()) "@$screenName" else "")
            .filter { it.isNotBlank() }.joinToString(" ")
        val text = cleanTweetText(json.optString("text"))
        val baseTitle = buildTweetTitle(screenName, text, tweetId)

        val mediaExt = json.optJSONArray("media_extended") ?: JSONArray()
        val candidates = mutableListOf<VideoCandidate>()
        var coverUrl = ""
        var maxDuration = 0

        for (i in 0 until mediaExt.length()) {
            val m = mediaExt.optJSONObject(i) ?: continue
            val type = m.optString("type").lowercase()
            val url = m.optString("url")
            val thumb = m.optString("thumbnail_url").ifBlank { url }
            if (coverUrl.isBlank() && thumb.isNotBlank()) coverUrl = thumb
            if (url.isBlank()) continue

            when (type) {
                "image", "photo" -> {
                    val origUrl = upgradeTwitterImageToOrig(url)
                    val idxLabel = if (mediaExt.length() > 1) "_图${i + 1}" else ""
                    candidates.add(
                        VideoCandidate(
                            url = origUrl,
                            title = "$baseTitle$idxLabel",
                            qualityLabel = if (mediaExt.length() > 1) "高清原图 #${i + 1}" else "高清原图 (orig)",
                            streamType = detectImageStreamType(origUrl),
                            referer = "https://x.com/",
                            coverUrl = thumb,
                            sourceTag = "X 备用解析",
                            platformName = "X / Twitter"
                        )
                    )
                }
                "gif" -> {
                    val idxLabel = if (mediaExt.length() > 1) "_动图${i + 1}" else "_GIF"
                    addGifCandidates(
                        out = candidates,
                        mp4Url = url,
                        title = "$baseTitle$idxLabel",
                        coverUrl = thumb,
                        sourceTag = "X 动图",
                        xGifMode = xGifMode,
                        indexLabel = if (mediaExt.length() > 1) " #${i + 1}" else ""
                    )
                }
                "video" -> {
                    val duration = (m.optLong("duration_millis", 0L) / 1000L).toInt()
                    if (duration > maxDuration) maxDuration = duration
                    val idxLabel = if (mediaExt.length() > 1) "_视频${i + 1}" else ""
                    candidates.add(
                        VideoCandidate(
                            url = url,
                            title = "$baseTitle$idxLabel",
                            qualityLabel = "原画 MP4",
                            streamType = VideoStreamType.MP4,
                            durationSec = duration,
                            referer = "https://x.com/",
                            coverUrl = thumb,
                            sourceTag = "X 备用解析",
                            platformName = "X / Twitter"
                        )
                    )
                }
            }
        }
        if (candidates.isEmpty()) return null
        return ExtractResult(
            sourceUrl = sourceUrl,
            pageTitle = baseTitle,
            platformName = "X / Twitter",
            authorName = authorLabel,
            coverUrl = coverUrl,
            durationSec = maxDuration,
            candidates = candidates
        )
    }

    private fun addGifCandidates(
        out: MutableList<VideoCandidate>,
        mp4Url: String,
        title: String,
        coverUrl: String,
        sourceTag: String,
        xGifMode: XGifMode,
        indexLabel: String
    ) {
        val gifCand = VideoCandidate(
            url = mp4Url,
            title = title,
            qualityLabel = "真 GIF 动图$indexLabel（本地转换）",
            streamType = VideoStreamType.GIF_IMAGE,
            referer = "https://x.com/",
            coverUrl = coverUrl,
            sourceTag = "$sourceTag · FFmpeg",
            platformName = "X / Twitter",
            convertToGif = true
        )
        val mp4Cand = VideoCandidate(
            url = mp4Url,
            title = title,
            qualityLabel = "动图原 MP4$indexLabel（无损流畅）",
            streamType = VideoStreamType.GIF_MP4,
            referer = "https://x.com/",
            coverUrl = coverUrl,
            sourceTag = sourceTag,
            platformName = "X / Twitter"
        )
        when (xGifMode) {
            XGifMode.GIF_ONLY -> out.add(gifCand)
            XGifMode.MP4_ONLY -> out.add(mp4Cand)
            XGifMode.BOTH -> {
                out.add(gifCand)
                out.add(mp4Cand)
            }
        }
    }

    private data class Mp4Variant(val bitrate: Int, val url: String)

    private fun listSortedMp4Variants(variants: JSONArray): List<Mp4Variant> {
        val list = mutableListOf<Mp4Variant>()
        for (i in 0 until variants.length()) {
            val v = variants.optJSONObject(i) ?: continue
            val ct = v.optString("content_type")
            val u = v.optString("url")
            if (ct.contains("mp4", true) && u.startsWith("http")) {
                list.add(Mp4Variant(v.optInt("bitrate", 0), u))
            }
        }
        return list.sortedByDescending { it.bitrate }.distinctBy { it.url }
    }

    private fun pickBestMp4Variant(variants: JSONArray): Mp4Variant? =
        listSortedMp4Variants(variants).firstOrNull()

    fun upgradeTwitterImageToOrig(rawUrl: String): String {
        if (!rawUrl.contains("pbs.twimg.com", true)) return rawUrl
        val base = rawUrl.substringBefore("?")
        val ext = when {
            rawUrl.contains("format=png", true) || base.endsWith(".png", true) -> "png"
            rawUrl.contains("format=webp", true) || base.endsWith(".webp", true) -> "webp"
            else -> "jpg"
        }
        val cleanBase = base.removeSuffix(".jpg").removeSuffix(".jpeg").removeSuffix(".png").removeSuffix(".webp")
        return "$cleanBase?format=$ext&name=orig"
    }

    private fun detectImageStreamType(url: String): VideoStreamType = when {
        url.contains("format=png", true) || url.endsWith(".png", true) -> VideoStreamType.IMAGE_PNG
        url.contains("format=webp", true) || url.endsWith(".webp", true) -> VideoStreamType.IMAGE_WEBP
        else -> VideoStreamType.IMAGE_JPG
    }

    private fun extractResolutionFromTwitterUrl(url: String): String {
        val m = Regex("""/(\d{3,4}x\d{3,4})/""").find(url) ?: return ""
        return m.groupValues[1]
    }

    private fun cleanTweetText(raw: String): String =
        raw.replace(Regex("""https://t\.co/\w+"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()

    private fun buildTweetTitle(screenName: String, text: String, tweetId: String): String {
        val prefix = if (screenName.isNotBlank()) "X_${screenName}_" else "X_"
        val snippet = text.take(28).trim()
        return if (snippet.isNotBlank()) "$prefix$snippet" else "${prefix}$tweetId"
    }

    private fun fetchJson(url: String, ua: String, referer: String): JSONObject? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", ua)
            .header("Accept", "application/json")
            .header("Referer", referer)
            .build()
        return VideoExtractor.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val body = resp.body?.string().orEmpty()
            if (body.isBlank()) return@use null
            runCatching { JSONObject(body) }.getOrNull()
        }
    }
}
