import pathlib
M='app/src/main/java/com/videograbber/app/'
def edit(path, old, new, count=1):
    p=pathlib.Path(path); s=p.read_bytes().decode()
    crlf='\r\n' in s; s=s.replace('\r\n','\n')
    assert s.count(old)==count, (path, old, s.count(old))
    s=s.replace(old,new)
    p.write_bytes((s.replace('\n','\r\n') if crlf else s).encode())

pathlib.Path(M+'download/HlsPlaylist.kt').write_text('''package com.videograbber.app.download

import java.net.URI

internal data class HlsSegment(val url: String, val offset: Long = 0L, val length: Long? = null)

internal object HlsPlaylist {
    private fun attr(line: String, name: String): String? =
        Regex("[:,]" + name + "=(\\"([^\\"]*)\\"|[^,]*)").find(line)
            ?.groupValues?.get(1)?.trim('"')

    /** 返回该清晰度对应的独立音轨地址；音频已在视频流内时返回空串。 */
    fun audioUrl(lines: List<String>, streamInf: String, baseUrl: String): String {
        val group = attr(streamInf, "AUDIO") ?: return ""
        val tracks = lines.filter {
            it.startsWith("#EXT-X-MEDIA:") && attr(it, "TYPE") == "AUDIO" &&
                attr(it, "GROUP-ID") == group
        }
        val track = tracks.firstOrNull { attr(it, "DEFAULT") == "YES" } ?: tracks.firstOrNull()
        val uri = track?.let { attr(it, "URI") } ?: return ""
        return URI(baseUrl).resolve(uri).toString()
    }

    /** 解析分片列表（含 EXT-X-MAP 与 BYTERANGE）。 */
    fun segments(lines: List<String>, baseUrl: String): List<HlsSegment> {
        val result = mutableListOf<HlsSegment>()
        val nextOffset = mutableMapOf<String, Long>()
        var range: String? = null

        fun add(uri: String, spec: String?) {
            val url = URI(baseUrl).resolve(uri).toString()
            if (spec == null) {
                result.add(HlsSegment(url))
                return
            }
            val length = spec.substringBefore('@').trim().toLong()
            val offset = if ('@' in spec) {
                spec.substringAfter('@').trim().toLong()
            } else {
                nextOffset[url] ?: 0L
            }
            nextOffset[url] = offset + length
            result.add(HlsSegment(url, offset, length))
        }

        lines.firstOrNull { it.startsWith("#EXT-X-MAP:") }?.let { map ->
            attr(map, "URI")?.let { add(it, attr(map, "BYTERANGE")) }
        }
        lines.forEach { line ->
            if (line.startsWith("#EXT-X-BYTERANGE:")) {
                range = line.substringAfter(':')
            } else if (!line.startsWith("#")) {
                add(line, range)
                range = null
            }
        }
        return result
    }
}
''')

t=pathlib.Path('app/src/test/java/com/videograbber/app/download/HlsPlaylistTest.kt')
t.write_text('''package com.videograbber.app.download

import org.junit.Assert.assertEquals
import org.junit.Test

class HlsPlaylistTest {
    private val base = "https://example.com/v/index.m3u8"

    @Test
    fun byteRangesFollowPreviousSegment() {
        val segments = HlsPlaylist.segments(
            listOf(
                "#EXTM3U",
                "#EXT-X-MAP:URI=\\"all.mp4\\",BYTERANGE=\\"100@0\\"",
                "#EXT-X-BYTERANGE:50@100",
                "all.mp4",
                "#EXT-X-BYTERANGE:70",
                "all.mp4",
            ),
            base,
        )
        assertEquals(listOf(0L, 100L, 150L), segments.map { it.offset })
        assertEquals(listOf(100L, 50L, 70L), segments.map { it.length })
    }

    @Test
    fun findsDefaultAudioTrack() {
        val lines = listOf(
            "#EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID=\\"a\\",NAME=\\"x\\",URI=\\"x.m3u8\\"",
            "#EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID=\\"a\\",NAME=\\"y\\",DEFAULT=YES,URI=\\"y.m3u8\\"",
        )
        assertEquals(
            "https://example.com/v/y.m3u8",
            HlsPlaylist.audioUrl(lines, "#EXT-X-STREAM-INF:BANDWIDTH=1,AUDIO=\\"a\\"", base),
        )
        assertEquals("", HlsPlaylist.audioUrl(lines, "#EXT-X-STREAM-INF:BANDWIDTH=1", base))
    }
}
''')

edit(M+'domain/model/Models.kt','    val motionPhotoVideoUrl: String = ""\n)','    val motionPhotoVideoUrl: String = "",\n    val hlsAudioUrl: String = ""\n)')

X=M+'extract/VideoExtractor.kt'
edit(X,'                            url = resolved,\n                            title = title,\n                            qualityLabel = label,\n',
 '                            url = resolved,\n                            hlsAudioUrl = com.videograbber.app.download.HlsPlaylist\n                                .audioUrl(lines, line, m3u8Url),\n                            title = title,\n                            qualityLabel = label,\n')

D=M+'download/DownloadEngine.kt'
edit(D,'''                        tempDir = tempDir,
                        outputFile = tempFile,
                        cookieFallback''','''                        context = context,
                        tempDir = tempDir,
                        outputFile = tempFile,
                        cookieFallback''')
edit(D,'''        tempDir: File,
        outputFile: File,
        cookieFallback: CookieFallbackSession,
        onProgress: (doneSeg''','''        context: Context,
        tempDir: File,
        outputFile: File,
        cookieFallback: CookieFallbackSession,
        onProgress: (doneSeg''')
edit(D,'''                candidate = candidate.copy(url = resolved),''','''                candidate = candidate.copy(
                    url = resolved,
                    hlsAudioUrl = candidate.hlsAudioUrl.ifBlank {
                        HlsPlaylist.audioUrl(lines, lines[next], candidate.url)
                    },
                ),
                context = context,''')
s=pathlib.Path(D).read_text()
a=s.index('        val mapLine = lines.firstOrNull'); b=s.index('        if (segments.isEmpty()) {',a)
edit(D,s[a:b].replace('\r\n','\n'),'        val segments = HlsPlaylist.segments(lines, candidate.url)\n')
edit(D,'        val jobs = segments.mapIndexed { idx, segUrl ->','''        val jobs = segments.mapIndexed { idx, segment ->
            val segUrl = segment.url
            val range = segment.length?.let {
                "bytes=${segment.offset}-${segment.offset + it - 1}"
            }''')
edit(D,'''                                requestUrl = segUrl,
                                ua = ua,
''','''                                requestUrl = segUrl,
                                ua = ua,
                                range = range,
''')
edit(D,'                                val bytes = resp.body?.bytes() ?: ByteArray(0)\n','''                                var bytes = resp.body?.bytes() ?: ByteArray(0)
                                val length = segment.length
                                // 服务器忽略 Range 返回整个文件时，自行截取。
                                if (length != null && resp.code == 200) {
                                    val from = minOf(segment.offset, bytes.size.toLong()).toInt()
                                    val to = minOf(segment.offset + length, bytes.size.toLong()).toInt()
                                    bytes = bytes.copyOfRange(from, to)
                                }
''')
edit(D,'''        var mergedSize = 0L
        FileOutputStream(outputFile).use''','''        val audioUrl = candidate.hlsAudioUrl
        val videoFile = if (audioUrl.isBlank()) outputFile else File(tempDir, "video.part")
        var mergedSize = 0L
        FileOutputStream(videoFile).use''')
edit(D,'''        mergedSize
    }

    private suspend fun <T> executeWithCookieFallback(''','''        if (audioUrl.isBlank()) return@coroutineScope mergedSize

        // 独立音轨：单独下载后与画面合成。
        val audioFile = File(tempDir, "audio.part")
        downloadHlsAndMerge(
            candidate = candidate.copy(url = audioUrl, hlsAudioUrl = ""),
            ua = ua,
            concurrency = concurrency,
            context = context,
            tempDir = File(tempDir, "audio").apply { mkdirs() },
            outputFile = audioFile,
            cookieFallback = cookieFallback,
            onProgress = onProgress,
        )
        onProgress(totalSeg, totalSeg, totalBytes.get(), 0L, DownloadStatus.MERGING)
        YtDlpEngine.muxAudioVideo(context, videoFile, audioFile, outputFile)
        outputFile.length()
    }

    private suspend fun <T> executeWithCookieFallback(''')
edit(D,'''        ua: String,
        block: (Response, Boolean) -> T,
    ): T {''','''        ua: String,
        range: String? = null,
        block: (Response, Boolean) -> T,
    ): T {
        fun build() = RequestContext.request(requestUrl, candidate, ua).let { request ->
            if (range == null) request else request.newBuilder().header("Range", range).build()
        }''')
edit(D,'val primaryRequest = RequestContext.request(requestUrl, candidate, ua)','val primaryRequest = build()')
edit(D,'val fallbackRequest = RequestContext.request(requestUrl, candidate, ua)','val fallbackRequest = build()')

Y=M+'extract/YtDlpEngine.kt'
edit(Y,'''    suspend fun convertMp4ToGif(
        context: Context,
        inputMp4: File,
        outputGif: File
    ): File = withContext(Dispatchers.IO) {

        ensureInitialized(context).getOrThrow()

        val ffmpegPath''','''    suspend fun convertMp4ToGif(
        context: Context,
        inputMp4: File,
        outputGif: File
    ): File = runFfmpeg(
        context,
        listOf(
            "-i", inputMp4.absolutePath,
            "-vf",
            "fps=15,scale='min(720,iw)':-1:flags=lanczos,split[s0][s1];[s0]palettegen=stats_mode=diff[p];[s1][p]paletteuse=dither=bayer:bayer_scale=3",
            "-loop", "0",
        ),
        outputGif,
        R.string.gif_convert_failed,
    )

    /** 把独立的画面与音轨无损合成为一个 TS 文件。 */
    suspend fun muxAudioVideo(
        context: Context,
        video: File,
        audio: File,
        output: File
    ): File = runFfmpeg(
        context,
        listOf(
            "-i", video.absolutePath,
            "-i", audio.absolutePath,
            "-map", "0:v:0", "-map", "1:a:0",
            "-c", "copy", "-f", "mpegts",
        ),
        output,
        R.string.hls_mux_failed,
    )

    private suspend fun runFfmpeg(
        context: Context,
        args: List<String>,
        outputFile: File,
        errorRes: Int
    ): File = withContext(Dispatchers.IO) {

        ensureInitialized(context).getOrThrow()

        val ffmpegPath''')
s=pathlib.Path(Y).read_text().replace('\r\n','\n')
a=s.index('            "-y",\n'); b=s.index('        val pb = ProcessBuilder(cmd)',a)
edit(Y,s[a:b],'            "-y",\n        ) + args + outputFile.absolutePath\n\n')
edit(Y,'''            !outputGif.exists() ||
            outputGif.length() == 0L''','''            !outputFile.exists() ||
            outputFile.length() == 0L''')
edit(Y,'R.string.gif_convert_failed,\n                    code,','errorRes,\n                    code,')
edit(Y,'        outputGif\n    }\n\n    fun cancel','        outputFile\n    }\n\n    fun cancel')

for d,msg in (('values','音视频合成失败（代码 %1$d）：%2$s'),('values-en','Audio/video merge failed (code %1$d): %2$s')):
    f=[p for p in pathlib.Path('app/src/main/res/'+d).glob('*.xml') if 'name="gif_convert_failed"' in p.read_text()][0]
    edit(str(f),'</resources>','    <string name="hls_mux_failed">%s</string>\n</resources>'%msg)
