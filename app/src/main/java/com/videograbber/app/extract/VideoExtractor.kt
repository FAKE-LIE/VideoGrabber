package com.videograbber.app.extract

import android.content.Context
import com.videograbber.app.R
import com.videograbber.app.domain.model.EngineMode
import com.videograbber.app.domain.model.ExtractResult
import com.videograbber.app.domain.model.PlatformCookieSite
import com.videograbber.app.domain.model.PreferredQuality
import com.videograbber.app.domain.model.VideoCandidate
import com.videograbber.app.domain.model.VideoStreamType
import com.videograbber.app.domain.model.XGifMode
import com.videograbber.app.i18n.LocalizedException
import com.videograbber.app.i18n.UiText
import com.videograbber.app.i18n.platformUiText
import com.videograbber.app.i18n.text
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URI
import java.util.concurrent.TimeUnit

object VideoExtractor {
    const val DESKTOP_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    const val MOBILE_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val urlInTextRegex = Regex("""https?://[^\s"'<>]+""")
    private val bvRegex = Regex("""BV[0-9A-Za-z]{10}""")
    private val directVideoExtRegex = Regex("""\.(mp4|webm|mov|m4v|mkv|flv)(\?|#|$)""", RegexOption.IGNORE_CASE)
    private val directImageExtRegex = Regex("""\.(gif|jpe?g|png|webp)(\?|#|$)""", RegexOption.IGNORE_CASE)
    private val m3u8ExtRegex = Regex("""\.m3u8(\?|#|$)""", RegexOption.IGNORE_CASE)
    private val titleRegex = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val metaOgRegex = Regex(
        """<meta[^>]+(?:property|name)=["'](og:video(?::url|:secure_url)?|twitter:player:stream|og:title|og:image)["'][^>]+content=["']([^"']+)["']""",
        RegexOption.IGNORE_CASE
    )
    private val metaOgAltRegex = Regex(
        """<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["'](og:video(?::url|:secure_url)?|twitter:player:stream|og:title|og:image)["']""",
        RegexOption.IGNORE_CASE
    )
    private val videoTagSrcRegex = Regex(
        """<(?:video|source)[^>]+src=["']([^"']+)["']""",
        RegexOption.IGNORE_CASE
    )
    private val jsonLdContentUrlRegex = Regex(
        """"contentUrl"\s*:\s*"(https?:[^"]+)"""",
        RegexOption.IGNORE_CASE
    )
    private val embeddedMediaRegex = Regex(
        """https?(?::\\?/\\?/)[^\s"'<>\\]+?\.(?:mp4|m3u8|webm|mov)(?:\?[^\s"'<>\\]*)?""",
        RegexOption.IGNORE_CASE
    )
    private val embeddedUnescapedRegex = Regex(
        """https?://[^\s"'<>\\]+?\.(?:mp4|m3u8|webm|mov)(?:\?[^\s"'<>\\]*)?""",
        RegexOption.IGNORE_CASE
    )

    fun extractFirstUrl(rawText: String): String? {
        val m = urlInTextRegex.find(rawText.trim()) ?: return null
        return m.value.trimEnd(')', ']', '}', ',', '，', '。', '！', '；', ';', '、')
    }

    fun detectPlatform(url: String): String {
        return when {
            XMediaExtractor.isXUrl(url) -> "X / Twitter"
            hostMatches(url, "youtube.com", "youtu.be") -> "YouTube"
            hostMatches(url, "tiktok.com") -> "TikTok"
            DouyinExtractor.isDouyinUrl(url) -> "抖音"
            XhsExtractor.isXhsUrl(url) -> "小红书"
            hostMatches(url, "bilibili.com", "b23.tv") -> "B站"
            hostMatches(url, "instagram.com") -> "Instagram"
            hostMatches(url, "reddit.com", "redd.it") -> "Reddit"
            hostMatches(url, "vimeo.com") -> "Vimeo"
            hostMatches(url, "weixin.qq.com") -> "微信视频号（不支持）"
            m3u8ExtRegex.containsMatchIn(url) -> "M3U8 流"
            directVideoExtRegex.containsMatchIn(url) -> "视频直链"
            directImageExtRegex.containsMatchIn(url) -> "图片/动图"
            else -> "通用网页"
        }
    }

    private fun hostMatches(url: String, vararg domains: String): Boolean {
        val host = url.toHttpUrlOrNull()?.host ?: return false
        return domains.any { domain ->
            host == domain || host.endsWith(".$domain")
        }
    }

    fun isMediaUrl(url: String): Boolean {
        return directVideoExtRegex.containsMatchIn(url) || m3u8ExtRegex.containsMatchIn(url)
    }

    fun isSniffableImageOrGif(url: String): Boolean {
        val lower = url.lowercase()
        if (lower.contains("pbs.twimg.com/media/")) return true
        if (lower.contains("video.twimg.com/tweet_video/")) return true
        return Regex("""\.gif(\?|#|$)""", RegexOption.IGNORE_CASE).containsMatchIn(url)
    }

    fun detectStreamType(url: String): VideoStreamType = when {
        m3u8ExtRegex.containsMatchIn(url) -> VideoStreamType.HLS_M3U8
        url.contains("video.twimg.com/tweet_video/", true) -> VideoStreamType.GIF_MP4
        Regex("""\.gif(\?|#|$)""", RegexOption.IGNORE_CASE).containsMatchIn(url) -> VideoStreamType.GIF_IMAGE
        url.contains(".png", ignoreCase = true) || url.contains("format=png", true) -> VideoStreamType.IMAGE_PNG
        url.contains(".webp", ignoreCase = true) || url.contains("format=webp", true) -> VideoStreamType.IMAGE_WEBP
        Regex("""\.jpe?g(\?|#|$)""", RegexOption.IGNORE_CASE).containsMatchIn(url) || url.contains("format=jpg", true) -> VideoStreamType.IMAGE_JPG
        url.contains(".webm", ignoreCase = true) -> VideoStreamType.WEBM
        url.contains(".mov", ignoreCase = true) -> VideoStreamType.MOV
        url.contains(".mp4", ignoreCase = true) || url.contains(".m4v", ignoreCase = true) -> VideoStreamType.MP4
        else -> VideoStreamType.OTHER
    }

    suspend fun extract(
        context: Context,
        rawInput: String,
        useDesktopUa: Boolean = true,
        engineMode: EngineMode = EngineMode.AUTO,
        preferredQuality: PreferredQuality = PreferredQuality.BEST,
        xGifMode: XGifMode = XGifMode.BOTH,
        platformCookies: Map<PlatformCookieSite, String> = emptyMap(),
    ): ExtractResult = withContext(Dispatchers.IO) {
        val url = extractFirstUrl(rawInput)
            ?: return@withContext ExtractResult(
                sourceUrl = rawInput,
                pageTitle = "",
                errorMessage = text(R.string.video_invalid_url)
            )
        val ua = if (useDesktopUa) DESKTOP_UA else MOBILE_UA
        val platform = detectPlatform(url)

        try {
            // 0. 微信视频号：明确提示暂不支持（含 channels.weixin.qq.com 与 weixin.qq.com/sph/ 分享短链）
            if (platform == "微信视频号（不支持）") {
                return@withContext ExtractResult(
                    sourceUrl = url,
                    pageTitle = "微信视频号",
                    platformName = "微信视频号",
                    errorMessage = text(R.string.video_wechat_unsupported)
                )
            }

            // 1. 直链视频 / GIF / 图片
            if (directVideoExtRegex.containsMatchIn(url) || directImageExtRegex.containsMatchIn(url)) {
                val upgraded = if (url.contains("pbs.twimg.com/media/", true)) {
                    XMediaExtractor.upgradeTwitterImageToOrig(url)
                } else url
                val info = probeDirectMedia(upgraded, ua, url, platform)
                return@withContext ExtractResult(
                    sourceUrl = url,
                    pageTitle = info.title,
                    platformName = platform,
                    coverUrl = if (info.streamType.kind.name == "IMAGE") upgraded else "",
                    candidates = listOf(info)
                )
            }

            // 2. 直链 M3U8 流（严格拦截 #EXT-X-KEY 加密流）
            if (m3u8ExtRegex.containsMatchIn(url)) {
                val candidates = parseM3u8Candidates(url, guessNameFromUrl(url), "", ua)
                val encrypted = candidates.any { it.isEncrypted }
                return@withContext ExtractResult(
                    sourceUrl = url,
                    pageTitle = guessNameFromUrl(url),
                    platformName = "M3U8 流",
                    candidates = candidates,
                    tipMessage = if (encrypted) {
                        text(R.string.video_tip_encrypted_m3u8)
                    } else null
                )
            }

            // 3. X（Twitter）：优先专属解析器（支持原画视频 + GIF 动图 + 高清多图）
            if (XMediaExtractor.isXUrl(url)) {
                val xRes = XMediaExtractor.extract(url, ua, xGifMode)
                if (xRes != null && xRes.candidates.isNotEmpty()) return@withContext xRes

                if (engineMode != EngineMode.NATIVE) {
                    val ytRes = YtDlpEngine.extractInfo(context, url, "X / Twitter", preferredQuality)
                    if (ytRes.candidates.isNotEmpty() || ytRes.tipMessage != null) return@withContext ytRes
                }
                return@withContext ExtractResult(
                    sourceUrl = url,
                    pageTitle = "X 推文媒体",
                    platformName = "X / Twitter",
                    tipMessage = text(R.string.video_tip_x_unavailable)
                )
            }

            // 4. YouTube / TikTok / Instagram / Reddit / Vimeo：使用内置 yt-dlp + FFmpeg 本地引擎
            val isMainstreamYtDlp = platform == "YouTube" ||
                platform == "TikTok" ||
                platform == "Instagram" ||
                platform == "Reddit" ||
                platform == "Vimeo"

            if (isMainstreamYtDlp || engineMode == EngineMode.YTDLP) {
                if (engineMode == EngineMode.NATIVE && isMainstreamYtDlp) {
                    return@withContext ExtractResult(
                        sourceUrl = url,
                        pageTitle = platform,
                        platformName = platform,
                        tipMessage = text(
                            R.string.video_tip_native_mode,
                            platformUiText(platform)
                        )
                    )
                }
                val ytRes = YtDlpEngine.extractInfo(context, url, platform, preferredQuality)
                if (ytRes.candidates.isNotEmpty() || ytRes.tipMessage != null || isMainstreamYtDlp) {
                    return@withContext ytRes
                }
            }

            // 5. 小红书公开分享链接（专用移动页解析）
            if (XhsExtractor.isXhsUrl(url)) {
                val xhsRes = XhsExtractor.extract(
                    url,
                    platformCookies[PlatformCookieSite.XHS].orEmpty(),
                )
                if (xhsRes != null && xhsRes.candidates.isNotEmpty()) return@withContext xhsRes
                return@withContext ExtractResult(
                    sourceUrl = url,
                    pageTitle = "小红书笔记",
                    platformName = "小红书",
                    tipMessage = text(R.string.video_tip_xiaohongshu_unavailable)
                )
            }

            // 6. 抖音公开分享链接（先轻量解析，失败自动交由 yt-dlp）
            if (DouyinExtractor.isDouyinUrl(url)) {
                val dyRes = DouyinExtractor.extract(
                    url,
                    platformCookies[PlatformCookieSite.DOUYIN].orEmpty(),
                )
                if (dyRes != null && dyRes.candidates.isNotEmpty()) return@withContext dyRes
                if (engineMode != EngineMode.NATIVE) {
                    val ytRes = YtDlpEngine.extractInfo(context, url, "抖音", preferredQuality)
                    if (ytRes.candidates.isNotEmpty() || ytRes.tipMessage != null) return@withContext ytRes
                }
                return@withContext ExtractResult(
                    sourceUrl = url,
                    pageTitle = "抖音作品",
                    platformName = "抖音",
                    tipMessage = text(R.string.video_tip_douyin_unavailable)
                )
            }

            // 7. B站公开视频（含 b23.tv 短链）
            if (platform == "B站") {
                val biliRes = extractBilibiliPublic(
                    url,
                    ua,
                    platformCookies[PlatformCookieSite.BILIBILI].orEmpty(),
                )
                if (biliRes != null && biliRes.candidates.isNotEmpty()) return@withContext biliRes
                if (engineMode != EngineMode.NATIVE) {
                    val ytRes = YtDlpEngine.extractInfo(context, url, "B站", preferredQuality)
                    if (ytRes.candidates.isNotEmpty() || ytRes.tipMessage != null) return@withContext ytRes
                }
                if (biliRes != null) return@withContext biliRes
            }

            // 8. 通用网页 HTML 提取
            val htmlRes = extractFromHtml(url, ua, platform)
            if (htmlRes.candidates.isNotEmpty()) return@withContext htmlRes

            // 8. 通用网页兜底尝试 yt-dlp
            if (engineMode == EngineMode.AUTO) {
                val ytRes = YtDlpEngine.extractInfo(context, url, platform, preferredQuality)
                if (ytRes.candidates.isNotEmpty()) return@withContext ytRes
            }

            htmlRes
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val detail: UiText = when (e) {
                is LocalizedException -> e.uiText
                else -> e.message
                    ?.takeIf { it.isNotBlank() }
                    ?.let { UiText.Raw(it) }
                    ?: UiText.Raw(e.javaClass.simpleName)
            }
            ExtractResult(
                sourceUrl = url,
                pageTitle = "",
                platformName = platform,
                errorMessage = text(R.string.video_parse_failed, detail)
            )
        }
    }

    private fun probeDirectMedia(
        url: String,
        ua: String,
        referer: String,
        platform: String
    ): VideoCandidate {
        var size = -1L
        var ctype = ""
        runCatching {
            val req = Request.Builder()
                .url(url)
                .head()
                .header("User-Agent", ua)
                .apply { if (referer.isNotBlank()) header("Referer", referer) }
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    size = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                    ctype = resp.header("Content-Type").orEmpty()
                }
            }
        }
        val streamType = when {
            ctype.contains("image/gif", true) -> VideoStreamType.GIF_IMAGE
            ctype.contains("image/png", true) -> VideoStreamType.IMAGE_PNG
            ctype.contains("image/webp", true) -> VideoStreamType.IMAGE_WEBP
            ctype.contains("image/jpeg", true) -> VideoStreamType.IMAGE_JPG
            ctype.contains("webm", true) -> VideoStreamType.WEBM
            ctype.contains("quicktime", true) -> VideoStreamType.MOV
            else -> detectStreamType(url)
        }
        return VideoCandidate(
            url = url,
            title = guessNameFromUrl(url),
            qualityLabel = if (streamType.kind.name == "IMAGE" || streamType.kind.name == "GIF") "原始高清" else "原始直链",
            streamType = streamType,
            contentLength = size,
            referer = referer,
            coverUrl = if (streamType.kind.name == "IMAGE") url else "",
            sourceTag = "直链资源",
            platformName = platform
        )
    }

    fun parseM3u8Candidates(
        m3u8Url: String,
        title: String,
        referer: String,
        ua: String
    ): List<VideoCandidate> {
        val req = Request.Builder()
            .url(m3u8Url)
            .header("User-Agent", ua)
            .apply { if (referer.isNotBlank()) header("Referer", referer) }
            .build()
        val body = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw LocalizedException(
                    text(R.string.video_error_m3u8_http, resp.code)
                )
            }
            resp.body?.string().orEmpty()
        }

        val lines = body.lines().map { it.trim() }.filter { it.isNotBlank() }
        val isEncrypted = lines.any { it.startsWith("#EXT-X-KEY:") && !it.contains("METHOD=NONE", true) }

        if (lines.any { it.startsWith("#EXT-X-STREAM-INF:") }) {
            val found = mutableListOf<Pair<Int, VideoCandidate>>()
            for (i in lines.indices) {
                val line = lines[i]
                if (line.startsWith("#EXT-X-STREAM-INF:")) {
                    val nextUrl = lines.drop(i + 1).firstOrNull { !it.startsWith("#") } ?: continue
                    val resolved = resolveUrl(m3u8Url, nextUrl)
                    val resMatch = Regex("""RESOLUTION=(\d+x\d+)""").find(line)?.groupValues?.get(1)
                    val bw = Regex("""BANDWIDTH=(\d+)""").find(line)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                    val height = resMatch?.substringAfter("x")?.toIntOrNull() ?: 0
                    val label = when {
                        height >= 2160 -> "4K ($resMatch)"
                        height > 0 -> "${height}P ($resMatch)"
                        bw > 0 -> "${bw / 1000} kbps"
                        else -> "HLS 流"
                    }
                    found.add(
                        (height * 100000 + bw) to VideoCandidate(
                            url = resolved,
                            hlsAudioUrl = com.videograbber.app.download.HlsPlaylist
                                .audioUrl(lines, line, m3u8Url),
                            title = title,
                            qualityLabel = label,
                            streamType = VideoStreamType.HLS_M3U8,
                            referer = referer.ifBlank { m3u8Url },
                            sourceTag = "M3U8 多画质",
                            platformName = "M3U8 流",
                            isEncrypted = isEncrypted
                        )
                    )
                }
            }
            if (found.isNotEmpty()) {
                return found.sortedByDescending { it.first }.map { it.second }.distinctBy { it.url }
            }
        }

        var duration = 0.0
        lines.filter { it.startsWith("#EXTINF:") }.forEach { line ->
            val sec = line.removePrefix("#EXTINF:").substringBefore(",").toDoubleOrNull() ?: 0.0
            duration += sec
        }
        return listOf(
            VideoCandidate(
                url = m3u8Url,
                title = title,
                qualityLabel = if (isEncrypted) "已加密流（不支持解密）" else "原始 M3U8",
                streamType = VideoStreamType.HLS_M3U8,
                durationSec = duration.toInt(),
                referer = referer.ifBlank { m3u8Url },
                sourceTag = "M3U8 流",
                platformName = "M3U8 流",
                isEncrypted = isEncrypted
            )
        )
    }

    private fun extractBilibiliPublic(
        rawUrl: String,
        ua: String,
        cookieHeader: String,
    ): ExtractResult? {
        var finalUrl = rawUrl
        if (hostMatches(rawUrl, "b23.tv")) {
            runCatching {
                PlatformWebClient.fetch(
                    rawUrl = rawUrl,
                    site = PlatformCookieSite.BILIBILI,
                    cookieHeader = cookieHeader,
                    headers = mapOf("User-Agent" to ua),
                )?.let { finalUrl = it.finalUrl }
            }
        }
        val bvid = bvRegex.find(finalUrl)?.value ?: return null
        val viewUrl = "https://api.bilibili.com/x/web-interface/view?bvid=$bvid"
        val viewJson = fetchPlatformJson(
            url = viewUrl,
            ua = ua,
            referer = "https://www.bilibili.com/",
            cookieHeader = cookieHeader,
        ) ?: return null
        if (viewJson.optInt("code", -1) != 0) {
            val apiMessage = viewJson.optString("message")
                .takeIf { it.isNotBlank() }
                ?.let { UiText.Raw(it) }
                ?: text(R.string.video_bilibili_api_no_message)
            return ExtractResult(
                sourceUrl = finalUrl,
                pageTitle = bvid,
                platformName = "B站",
                errorMessage = text(
                    R.string.video_bilibili_api_hint,
                    apiMessage
                )
            )
        }
        val data = viewJson.getJSONObject("data")
        val title = data.optString("title", bvid)
        val pic = data.optString("pic").replace("http://", "https://")
        val cid = data.optLong("cid", 0L)
        val duration = data.optInt("duration", 0)
        val owner = data.optJSONObject("owner")?.optString("name").orEmpty()
        if (cid == 0L) return null

        val candidates = mutableListOf<VideoCandidate>()
        for ((qn, qLabel) in listOf(80 to "1080P 超清", 64 to "720P 高清", 32 to "480P 清晰", 16 to "360P 流畅")) {
            runCatching {
                val playUrl = "https://api.bilibili.com/x/player/playurl?bvid=$bvid&cid=$cid&qn=$qn&fnval=1&platform=html5&high_quality=1"
                fetchPlatformJson(
                    url = playUrl,
                    ua = ua,
                    referer = "https://www.bilibili.com/video/$bvid/",
                    cookieHeader = cookieHeader,
                )?.let { j ->
                    if (j.optInt("code", -1) == 0) {
                        val d = j.optJSONObject("data")
                        val realQn = d?.optInt("quality", qn) ?: qn
                        val durl = d?.optJSONArray("durl")
                        if (durl != null && durl.length() > 0) {
                            val first = durl.getJSONObject(0)
                            val videoUrl = first.optString("url")
                            val size = first.optLong("size", -1L)
                            if (videoUrl.isNotBlank() && candidates.none { it.url == videoUrl }) {
                                val actualLabel = when (realQn) {
                                    112, 80 -> "1080P 超清"
                                    64 -> "720P 高清"
                                    32 -> "480P 清晰"
                                    16 -> "360P 流畅"
                                    else -> qLabel
                                }
                                if (candidates.none { it.qualityLabel == actualLabel }) {
                                    candidates.add(
                                        VideoCandidate(
                                            url = videoUrl,
                                            title = title,
                                            qualityLabel = actualLabel,
                                            streamType = VideoStreamType.MP4,
                                            contentLength = size,
                                            durationSec = duration,
                                            referer = "https://www.bilibili.com/video/$bvid/",
                                            coverUrl = pic,
                                            sourceTag = "B站公开视频",
                                            platformName = "B站"
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        return ExtractResult(
            sourceUrl = finalUrl,
            pageTitle = title,
            platformName = "B站",
            authorName = owner,
            coverUrl = pic,
            durationSec = duration,
            candidates = candidates,
            tipMessage = if (candidates.isEmpty()) {
                text(R.string.video_tip_bilibili_unavailable)
            } else null
        )
    }

    private fun fetchPlatformJson(
        url: String,
        ua: String,
        referer: String,
        cookieHeader: String,
    ): JSONObject? {
        val page = PlatformWebClient.fetch(
            rawUrl = url,
            site = PlatformCookieSite.BILIBILI,
            cookieHeader = cookieHeader,
            headers = mapOf(
                "User-Agent" to ua,
                "Referer" to referer,
            ),
        ) ?: return null
        return runCatching { JSONObject(page.html) }.getOrNull()
    }

    private fun extractFromHtml(pageUrl: String, ua: String, platform: String): ExtractResult {
        val req = Request.Builder()
            .url(pageUrl)
            .header("User-Agent", ua)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
            .build()
        val (finalUrl, html, contentType) = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw LocalizedException(
                    text(R.string.video_error_web_http, resp.code)
                )
            }
            val ct = resp.header("Content-Type").orEmpty()
            Triple(resp.request.url.toString(), if (ct.startsWith("video/", true)) "" else resp.body?.string().orEmpty(), ct)
        }

        if (contentType.startsWith("video/", true) || contentType.startsWith("image/", true)) {
            val info = probeDirectMedia(finalUrl, ua, pageUrl, platform)
            return ExtractResult(sourceUrl = finalUrl, pageTitle = info.title, platformName = platform, candidates = listOf(info))
        }

        var pageTitle = titleRegex.find(html)?.groupValues?.get(1)?.trim()
            ?.let { decodeHtmlEntities(it) }
            .orEmpty()
            .ifBlank { guessNameFromUrl(finalUrl) }
        var coverUrl = ""
        val rawVideoUrls = linkedSetOf<String>()

        fun handleMeta(key: String, value: String) {
            val v = decodeHtmlEntities(value.trim())
            when (key.lowercase()) {
                "og:title" -> if (v.isNotBlank()) pageTitle = v
                "og:image" -> if (coverUrl.isBlank()) coverUrl = resolveUrl(finalUrl, v)
                "og:video", "og:video:url", "og:video:secure_url", "twitter:player:stream" -> {
                    if (v.startsWith("http") || v.startsWith("//") || v.startsWith("/")) {
                        val abs = resolveUrl(finalUrl, v)
                        if (isMediaUrl(abs) || !abs.endsWith(".html", true)) {
                            rawVideoUrls.add(abs)
                        }
                    }
                }
            }
        }

        metaOgRegex.findAll(html).forEach { handleMeta(it.groupValues[1], it.groupValues[2]) }
        metaOgAltRegex.findAll(html).forEach { handleMeta(it.groupValues[2], it.groupValues[1]) }

        videoTagSrcRegex.findAll(html).forEach { m ->
            val src = decodeHtmlEntities(m.groupValues[1].trim())
            if (src.isNotBlank() && !src.startsWith("blob:", true) && !src.startsWith("data:", true)) {
                rawVideoUrls.add(resolveUrl(finalUrl, src))
            }
        }

        jsonLdContentUrlRegex.findAll(html).forEach { m ->
            val u = unescapeJsonUrl(m.groupValues[1])
            if (u.startsWith("http")) rawVideoUrls.add(u)
        }

        val normalizedHtml = html.replace("\\/", "/").replace("\\u0026", "&").replace("\\u003d", "=")
        embeddedUnescapedRegex.findAll(normalizedHtml).take(16).forEach { m ->
            val u = m.value.trimEnd('\\', '"', '\'', ')', ']')
            if (!u.contains("example.com") && !u.endsWith(".js", true)) {
                rawVideoUrls.add(u)
            }
        }
        embeddedMediaRegex.findAll(html).take(10).forEach { m ->
            val u = unescapeJsonUrl(m.value)
            if (u.startsWith("http")) rawVideoUrls.add(u)
        }

        val filteredUrls = rawVideoUrls
            .filter { it.startsWith("http") && !it.endsWith(".png", true) && !it.endsWith(".jpg", true) }
            .distinct()
            .take(12)

        val candidates = mutableListOf<VideoCandidate>()
        for (u in filteredUrls) {
            if (m3u8ExtRegex.containsMatchIn(u)) {
                val m3u8List = runCatching {
                    parseM3u8Candidates(u, pageTitle, finalUrl, ua)
                }.getOrElse {
                    listOf(
                        VideoCandidate(
                            url = u,
                            title = pageTitle,
                            qualityLabel = "M3U8 流",
                            streamType = VideoStreamType.HLS_M3U8,
                            referer = finalUrl,
                            coverUrl = coverUrl,
                            sourceTag = "网页提取",
                            platformName = platform
                        )
                    )
                }
                candidates.addAll(m3u8List)
            } else if (directVideoExtRegex.containsMatchIn(u)) {
                candidates.add(
                    VideoCandidate(
                        url = u,
                        title = pageTitle,
                        qualityLabel = "原始画质",
                        streamType = detectStreamType(u),
                        referer = finalUrl,
                        coverUrl = coverUrl,
                        sourceTag = "网页提取",
                        platformName = platform
                    )
                )
            }
        }

        val unique = candidates.distinctBy { it.url }
        return ExtractResult(
            sourceUrl = finalUrl,
            pageTitle = pageTitle,
            platformName = platform,
            coverUrl = coverUrl,
            candidates = unique,
            tipMessage = if (unique.isEmpty()) {
                text(R.string.video_tip_html_no_media)
            } else null
        )
    }

    private fun resolveUrl(baseUrl: String, target: String): String {
        return try {
            when {
                target.startsWith("http://") || target.startsWith("https://") -> target
                target.startsWith("//") -> "https:$target"
                else -> URI(baseUrl).resolve(target).toString()
            }
        } catch (_: Exception) {
            target
        }
    }

    private fun unescapeJsonUrl(raw: String): String {
        return raw.replace("\\/", "/")
            .replace("\\u0026", "&")
            .replace("\\u003d", "=")
            .replace("\\u002f", "/")
            .replace("&amp;", "&")
            .trim()
    }

    private fun decodeHtmlEntities(s: String): String {
        return s.replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
    }

    fun guessNameFromUrl(url: String): String {
        val clean = url.substringBefore("?").substringBefore("#").trimEnd('/')
        val last = clean.substringAfterLast('/')
        return if (last.isNotBlank() && last.length <= 60) {
            last.substringBeforeLast('.')
                .ifBlank { "未命名媒体" }
        } else {
            "媒体_${System.currentTimeMillis() % 100000}"
        }
    }

    fun sanitizeBaseName(raw: String): String {
        return raw.replace(Regex("""[\\/:*?"<>|\r\n]+"""), "_")
            .trim()
            .trimEnd('.')
            .take(56)
            .ifBlank { "media_${System.currentTimeMillis()}" }
    }

    fun sanitizeFileName(raw: String, ext: String): String = "${sanitizeBaseName(raw)}.$ext"
}
