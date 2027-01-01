package com.videograbber.app.extract

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.io.Closeable
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class XhsLiveStillRegressionTest {

    @Test
    fun liveStillUsesFileIdOriginalWithNoWatermarkFallback() {
        val server = LocalPageServer(pageHtml())
        try {
            val result = XhsExtractor.extract(
                "http://127.0.0.1:${server.port}/note",
                cookieHeader = "xhs_session=does-not-belong-to-localhost",
            )
            assertTrue(server.receivedCookies.all { it == null })
            assertNotNull(result)
            val candidate = result!!.candidates.single()
            assertEquals("https://sns-img-bd.xhscdn.com/file123", candidate.url)
            assertEquals("https://sns-img-qc.xhscdn.com/file123", candidate.alternateUrl)
            assertEquals("", candidate.fallbackUrl)
            assertFalse(candidate.url.contains("!h5_1080jpg"))
            assertFalse(candidate.alternateUrl.contains("!h5_1080jpg"))
            assertTrue(candidate.motionPhotoVideoUrl.isNotBlank())
            assertEquals("实况照片（Motion Photo）", candidate.qualityLabel)
        } finally {
            server.close()
        }
    }

    private fun pageHtml(): String {
        val image = JSONObject().apply {
            put("fileId", "file123")
            put("livePhoto", true)
            put(
                "url",
                "http://sns-webpic-qc.xhscdn.com/watermark/abc!h5_1080jpg",
            )
            put(
                "stream",
                JSONObject().put(
                    "h264",
                    JSONArray().put(
                        JSONObject().apply {
                            put("masterUrl", "https://sns-video-bd.xhscdn.com/live.mp4")
                            put("duration", 3900)
                        }
                    )
                )
            )
        }
        val note = JSONObject().apply {
            put("noteId", "68dca77c0000000004022b92")
            put("type", "normal")
            put("title", "live title")
            put("desc", "live desc")
            put("user", JSONObject().put("nickName", "tester"))
            put("imageList", JSONArray().put(image))
        }
        val state = JSONObject().put(
            "noteData",
            JSONObject().put(
                "data",
                JSONObject().put("noteData", note),
            ),
        )
        return "<html><head><script>window.__INITIAL_STATE__ = $state;</script></head></html>"
    }

    private class LocalPageServer(html: String) : Closeable {
        private val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val port: Int get() = server.localPort
        val receivedCookies = java.util.concurrent.CopyOnWriteArrayList<String?>()
        private val worker = thread(isDaemon = true, name = "xhs-live-regression-server") {
            runCatching {
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader()
                    var receivedCookie: String? = null
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        if (line.startsWith("Cookie:", ignoreCase = true)) {
                            receivedCookie = line.substringAfter(':').trim()
                        }
                    }
                    receivedCookies += receivedCookie
                    val body = html.toByteArray(Charsets.UTF_8)
                    val headers = buildString {
                        append("HTTP/1.1 200 OK\r\n")
                        append("Content-Type: text/html; charset=utf-8\r\n")
                        append("Content-Length: ${body.size}\r\n")
                        append("Connection: close\r\n\r\n")
                    }
                    socket.getOutputStream().apply {
                        write(headers.toByteArray(Charsets.US_ASCII))
                        write(body)
                        flush()
                    }
                }
            }
        }

        override fun close() {
            runCatching { server.close() }
            worker.join(1_000)
        }
    }
}
