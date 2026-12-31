package com.videograbber.app.extract

import com.videograbber.app.data.ExtractResult
import com.videograbber.app.data.VideoCandidate
import com.videograbber.app.data.VideoStreamType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URI
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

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
    private val directExtRegex = Regex("""\.(mp4|webm|mov|m4v|mkv|flv)(\?|#|$)""", RegexOption.IGNORE_CASE)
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
        return m.value.trimEnd(')', ']', '}', ',', '，', '。', '！', '；', ';')
    }

    fun isMediaUrl(url: String): Boolean {
        return directExtRegex.containsMatchIn(url) || m3u8ExtRegex.containsMatchIn(url)
    }

    fun detectStreamType(url: String): VideoStreamType = when {
        m3u8ExtRegex.containsMatchIn(url) -> VideoStreamType.HLS_M3U8
        url.contains(".webm", ignoreCase = true) -> VideoStreamType.WEBM
        url.contains(".mov", ignoreCase = true) -> VideoStreamType.MOV
        url.contains(".mp4", ignoreCase = true) || url.contains(".m4v", ignoreCase = true) -> VideoStreamType.MP4
        else -> VideoStreamType.OTHER
    }

    suspend fun extract(rawInput: String, useDesktopUa: Boolean = true): ExtractResult =
        withContext(Dispatchers.IO) {
            val url = extractFirstUrl(rawInput)
                ?: return@withContext ExtractResult(
                    sourceUrl = rawInput,
                    pageTitle = "",
                    errorMessage = "未识别到有效的网页或视频链接（请确保以 http:// 或 https:// 开头）"
                )
            val ua = if (useDesktopUa) DESKTOP_UA else MOBILE_UA

            try {
                // 1. 直链 MP4 / WebM / MOV
                if (directExtRegex.containsMatchIn(url)) {
                    val info = probeDirectMedia(url, ua, url)
                    return@withContext ExtractResult(
                        sourceUrl = url,
                        pageTitle = info.title,
                        candidates = listOf(info)
                    )
                }

                // 2. 直链 M3U8 流
                if (m3u8ExtRegex.containsMatchIn(url)) {
                    val candidates = parseM3u8Candidates(url, guessNameFromUrl(url), "", ua)
                    val encrypted = candidates.any { it.isEncrypted }
                    return@withContext ExtractResult(
                        sourceUrl = url,
                        pageTitle = guessNameFromUrl(url),
                        candidates = candidates,
                        tipMessage = if (encrypted) "检测到加密流（#EXT-X-KEY），本工具不提供解密或绕过 DRM 功能" else null
                    )
                }

                // 3. Bilibili 公开视频（含 b23.tv 短链）
                if (url.contains("bilibili.com", ignoreCase = true) || url.contains("b23.tv", ignoreCase = true)) {
                    val biliRes = extractBilibiliPublic(url, ua)
                    if (biliRes != null) return@withContext biliRes
                }

                // 4. 通用网页 HTML 自动提取
                extractFromHtml(url, ua)
            } catch (e: Exception) {
                ExtractResult(
                    sourceUrl = url,
                    pageTitle = "",
                    errorMessage = "解析失败：${e.message ?: e.javaClass.simpleName}"
                )
            }
        }

    private fun probeDirectMedia(url: String, ua: String, referer: String): VideoCandidate {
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
            ctype.contains("webm", true) -> VideoStreamType.WEBM
            ctype.contains("quicktime", true) -> VideoStreamType.MOV
            else -> detectStreamType(url)
        }
        return VideoCandidate(
            url = url,
            title = guessNameFromUrl(url),
            qualityLabel = "原始直链",
            streamType = streamType,
            contentLength = size,
            referer = referer,
            sourceTag = "视频直链"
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
            if (!resp.isSuccessful) throw IllegalStateException("M3U8 请求失败 HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }

        val lines = body.lines().map { it.trim() }.filter { it.isNotBlank() }
        val isEncrypted = lines.any { it.startsWith("#EXT-X-KEY:") && !it.contains("METHOD=NONE", true) }

        // Master playlist: multiple resolutions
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
                            title = title,
                            qualityLabel = label,
                            streamType = VideoStreamType.HLS_M3U8,
                            referer = referer.ifBlank { m3u8Url },
                            sourceTag = "M3U8 多画质",
                            isEncrypted = isEncrypted
                        )
                    )
                }
            }
            if (found.isNotEmpty()) {
                return found.sortedByDescending { it.first }.map { it.second }.distinctBy { it.url }
            }
        }

        // Single media playlist: estimate total duration
        var duration = 0.0
        lines.filter { it.startsWith("#EXTINF:") }.forEach { line ->
            val sec = line.removePrefix("#EXTINF:").substringBefore(",").toDoubleOrNull() ?: 0.0
            duration += sec
        }
        return listOf(
            VideoCandidate(
                url = m3u8Url,
                title = title,
                qualityLabel = if (isEncrypted) "已加密流（不可解密）" else "原始 M3U8",
                streamType = VideoStreamType.HLS_M3U8,
                durationSec = duration.toInt(),
                referer = referer.ifBlank { m3u8Url },
                sourceTag = "M3U8 流",
                isEncrypted = isEncrypted
            )
        )
    }

    private fun extractBilibiliPublic(rawUrl: String, ua: String): ExtractResult? {
        var finalUrl = rawUrl
        if (rawUrl.contains("b23.tv", true)) {
            runCatching {
                val req = Request.Builder().url(rawUrl).header("User-Agent", ua).build()
                httpClient.newCall(req).execute().use { resp ->
                    finalUrl = resp.request.url.toString()
                }
            }
        }
        val bvid = bvRegex.find(finalUrl)?.value ?: return null
        val viewUrl = "https://api.bilibili.com/x/web-interface/view?bvid=$bvid"
        val viewReq = Request.Builder()
            .url(viewUrl)
            .header("User-Agent", ua)
            .header("Referer", "https://www.bilibili.com/")
            .build()
        val viewJson = httpClient.newCall(viewReq).execute().use { resp ->
            JSONObject(resp.body?.string().orEmpty())
        }
        if (viewJson.optInt("code", -1) != 0) {
            return ExtractResult(
                sourceUrl = finalUrl,
                pageTitle = bvid,
                errorMessage = "B站公开接口提示：${viewJson.optString("message", "无法获取视频信息")}"
            )
        }
        val data = viewJson.getJSONObject("data")
        val title = data.optString("title", bvid)
        val pic = data.optString("pic").replace("http://", "https://")
        val cid = data.optLong("cid", 0L)
        val duration = data.optInt("duration", 0)
        if (cid == 0L) return null

        val candidates = mutableListOf<VideoCandidate>()
        // Request public HTML5 progressive MP4 streams (non-VIP, non-DRM)
        for ((qn, qLabel) in listOf(64 to "720P 高清", 32 to "480P 清晰", 16 to "360P 流畅")) {
            runCatching {
                val playUrl = "https://api.bilibili.com/x/player/playurl?bvid=$bvid&cid=$cid&qn=$qn&fnval=1&platform=html5&high_quality=1"
                val req = Request.Builder()
                    .url(playUrl)
                    .header("User-Agent", ua)
                    .header("Referer", "https://www.bilibili.com/video/$bvid/")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    val j = JSONObject(resp.body?.string().orEmpty())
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
                                            sourceTag = "B站公开视频"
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
            coverUrl = pic,
            durationSec = duration,
            candidates = candidates,
            tipMessage = if (candidates.isEmpty()) {
                "该 B站视频可能受登录/大会员或区域限制，请仅解析公开免登录视频，或尝试「网页嗅探」"
            } else null
        )
    }

    private fun extractFromHtml(pageUrl: String, ua: String): ExtractResult {
        val req = Request.Builder()
            .url(pageUrl)
            .header("User-Agent", ua)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
            .build()
        val (finalUrl, html, contentType) = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("网页请求失败 HTTP ${resp.code}")
            }
            val ct = resp.header("Content-Type").orEmpty()
            Triple(resp.request.url.toString(), if (ct.startsWith("video/", true)) "" else resp.body?.string().orEmpty(), ct)
        }

        // If URL actually redirected directly to a video file
        if (contentType.startsWith("video/", true)) {
            val info = probeDirectMedia(finalUrl, ua, pageUrl)
            return ExtractResult(sourceUrl = finalUrl, pageTitle = info.title, candidates = listOf(info))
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

        // Unescaped & JSON-escaped direct video links inside scripts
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

        // Filter out obvious non-media player pages or duplicates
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
                            sourceTag = "网页提取"
                        )
                    )
                }
                candidates.addAll(m3u8List)
            } else if (directExtRegex.containsMatchIn(u)) {
                candidates.add(
                    VideoCandidate(
                        url = u,
                        title = pageTitle,
                        qualityLabel = "原始画质",
                        streamType = detectStreamType(u),
                        referer = finalUrl,
                        coverUrl = coverUrl,
                        sourceTag = "网页提取"
                    )
                )
            }
        }

        val unique = candidates.distinctBy { it.url }
        return ExtractResult(
            sourceUrl = finalUrl,
            pageTitle = pageTitle,
            coverUrl = coverUrl,
            candidates = unique,
            tipMessage = if (unique.isEmpty()) {
                "静态网页中未发现直接视频地址（许多站点使用 JS 动态加载），请点击「网页嗅探」打开页面自动捕捉！"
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
                .ifBlank { "未命名视频" }
        } else {
            "视频_${System.currentTimeMillis() % 100000}"
        }
    }

    fun sanitizeFileName(raw: String, ext: String): String {
        val base = raw.replace(Regex("""[\\/:*?"<>|\r\n]+"""), "_")
            .trim()
            .take(56)
            .ifBlank { "video_${System.currentTimeMillis()}" }
        return "$base.$ext"
    }
}
