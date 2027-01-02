package com.videograbber.app.download

import java.net.URI

internal data class HlsSegment(val url: String, val offset: Long = 0L, val length: Long? = null)

internal object HlsPlaylist {
    private fun attr(line: String, name: String): String? =
        Regex("[:,]" + name + "=(\"([^\"]*)\"|[^,]*)").find(line)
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
