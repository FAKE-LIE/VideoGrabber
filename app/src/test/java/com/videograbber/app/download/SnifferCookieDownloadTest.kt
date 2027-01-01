package com.videograbber.app.download

import android.content.Context
import android.webkit.CookieManager
import androidx.test.core.app.ApplicationProvider
import com.videograbber.app.data.LogStore
import com.videograbber.app.domain.model.DownloadStatus
import com.videograbber.app.domain.model.DownloadTask
import com.videograbber.app.domain.model.VideoCandidate
import com.videograbber.app.domain.model.VideoStreamType
import com.videograbber.app.extract.VideoExtractor
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.io.Closeable
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/**
 * Exercises the actual sniffer-cookie download path with local HTTP servers.
 *
 * CookieManager is populated directly by the test to simulate the WebView's
 * session cookie store. Loading a page in a real WebView and observing the
 * cookie it creates is a device test, not a JVM unit test.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class SnifferCookieDownloadTest {

    private lateinit var context: Context
    private lateinit var cookieManager: CookieManager
    private lateinit var server: LocalServer

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        cookieManager = CookieManager.getInstance()
        cookieManager.removeAllCookies(null)
        cookieManager.flush()
    }

    @After
    fun tearDown() {
        if (::server.isInitialized) {
            server.close()
        }
        cookieManager.removeAllCookies(null)
        cookieManager.flush()
    }

    @Test
    fun directDownloadWithWebCookieSucceeds() = runBlocking {
        server = LocalServer { request ->
            if (request.path == "/video.mp4" && request.cookie.contains("session=direct-ok")) {
                mediaResponse()
            } else {
                TestResponse(status = 403)
            }
        }
        setCookie("127.0.0.1", "session=direct-ok")

        val result = runDownload(
            candidate = candidate(
                url = server.url("127.0.0.1", "/video.mp4"),
                streamType = VideoStreamType.MP4,
                useWebCookies = true,
            ),
            fileName = "direct-ok.mp4",
        )

        assertEquals(DownloadStatus.COMPLETED, result.status)
        val request = server.requests.single { it.path == "/video.mp4" }
        assertTrue(request.cookie.contains("session=direct-ok"))
    }

    @Test
    fun directDownloadWithoutWebCookieFails() = runBlocking {
        server = LocalServer { TestResponse(status = 403) }

        val result = runDownload(
            candidate = candidate(
                url = server.url("127.0.0.1", "/video.mp4"),
                streamType = VideoStreamType.MP4,
                useWebCookies = true,
            ),
            fileName = "direct-missing-cookie.mp4",
        )

        assertEquals(DownloadStatus.FAILED, result.status)
        val request = server.requests.single { it.path == "/video.mp4" }
        assertTrue(request.cookie.isEmpty())
    }

    @Test
    fun directDownloadFallsBackToWatermarkUrlAndReportsFallback() = runBlocking {
        server = LocalServer { request ->
            when (request.path) {
                "/fallback.jpg" -> TestResponse(
                    contentType = "image/jpeg",
                    body = ByteArray(256) { it.toByte() },
                )
                else -> TestResponse(status = 403)
            }
        }

        val result = runDownload(
            candidate = candidate(
                url = server.url("127.0.0.1", "/original.jpg"),
                streamType = VideoStreamType.IMAGE_JPG,
                useWebCookies = false,
            ).copy(
                fallbackUrl = server.url("127.0.0.1", "/fallback.jpg"),
                userAgent = VideoExtractor.MOBILE_UA,
            ),
            fileName = "fallback-test.jpg",
        )

        assertEquals(DownloadStatus.COMPLETED, result.status)
        assertTrue(result.usedFallback)
        assertEquals(listOf("/original.jpg", "/fallback.jpg"), server.requests.map { it.path })
    }

    @Test
    fun liveStillUsesAlternateOriginalBeforeWatermarkFallback() = runBlocking {
        server = LocalServer { request ->
            when (request.path) {
                "/alternate.jpg" -> TestResponse(
                    contentType = "image/jpeg",
                    body = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()),
                )
                "/live.mp4" -> TestResponse(
                    contentType = "video/mp4",
                    body = ByteArray(128) { it.toByte() },
                )
                "/watermark.jpg" -> TestResponse(
                    contentType = "image/jpeg",
                    body = ByteArray(64) { it.toByte() },
                )
                else -> TestResponse(status = 403)
            }
        }

        val result = runDownload(
            candidate = candidate(
                url = server.url("127.0.0.1", "/original.jpg"),
                streamType = VideoStreamType.IMAGE_JPG,
                useWebCookies = false,
            ).copy(
                alternateUrl = server.url("127.0.0.1", "/alternate.jpg"),
                fallbackUrl = server.url("127.0.0.1", "/watermark.jpg"),
                motionPhotoVideoUrl = server.url("127.0.0.1", "/live.mp4"),
                userAgent = VideoExtractor.MOBILE_UA,
            ),
            fileName = "live.jpg",
        )

        assertEquals(DownloadStatus.COMPLETED, result.status)
        assertFalse(result.usedFallback)
        assertTrue(result.fileName.endsWith(".MP.jpg"))
        assertEquals(
            listOf("/original.jpg", "/alternate.jpg", "/live.mp4"),
            server.requests.map { it.path },
        )
    }

    @Test
    fun nonSnifferDownloadDoesNotSendWebCookie() = runBlocking {
        server = LocalServer { mediaResponse() }
        setCookie("127.0.0.1", "session=ignored-by-home")

        val result = runDownload(
            candidate = candidate(
                url = server.url("127.0.0.1", "/video.mp4"),
                streamType = VideoStreamType.MP4,
                useWebCookies = false,
            ),
            fileName = "home-no-cookie.mp4",
        )

        assertEquals(DownloadStatus.COMPLETED, result.status)
        val request = server.requests.single { it.path == "/video.mp4" }
        assertFalse(request.cookie.contains("session=ignored-by-home"))
    }

    @Test
    fun hlsDownloadSendsWebCookieToPlaylistAndSegment() = runBlocking {
        server = LocalServer { request ->
            when {
                request.path == "/hls/master.m3u8" &&
                    request.cookie.contains("session=hls-ok") -> TestResponse(
                    contentType = "application/vnd.apple.mpegurl",
                    body = mediaPlaylist().toByteArray(),
                )

                request.path == "/hls/seg0.ts" &&
                    request.cookie.contains("session=hls-ok") -> mediaResponse(
                    contentType = "video/mp2t"
                )

                else -> TestResponse(status = 403)
            }
        }
        setCookie("127.0.0.1", "session=hls-ok")

        val result = runDownload(
            candidate = candidate(
                url = server.url("127.0.0.1", "/hls/master.m3u8"),
                streamType = VideoStreamType.HLS_M3U8,
                useWebCookies = true,
            ),
            fileName = "hls-ok.ts",
        )

        assertEquals(DownloadStatus.COMPLETED, result.status)
        val playlist = server.requests.single { it.path == "/hls/master.m3u8" }
        val segment = server.requests.single { it.path == "/hls/seg0.ts" }
        assertTrue(playlist.cookie.contains("session=hls-ok"))
        assertTrue(segment.cookie.contains("session=hls-ok"))
    }

    @Test
    fun hlsDownloadWithoutWebCookieFailsAtPlaylist() = runBlocking {
        server = LocalServer { TestResponse(status = 403) }

        val result = runDownload(
            candidate = candidate(
                url = server.url("127.0.0.1", "/hls/master.m3u8"),
                streamType = VideoStreamType.HLS_M3U8,
                useWebCookies = true,
            ),
            fileName = "hls-missing-cookie.ts",
        )

        assertEquals(DownloadStatus.FAILED, result.status)
        val request = server.requests.single { it.path == "/hls/master.m3u8" }
        assertTrue(request.cookie.isEmpty())
    }

    @Test
    fun crossDomainRedirectDoesNotLeakOtherHostCookie() = runBlocking {
        server = LocalServer { request ->
            when (request.path) {
                "/redirect.mp4" -> TestResponse(
                    status = 302,
                    headers = mapOf(
                        "Location" to server.url("127.0.0.1", "/video.mp4")
                    ),
                )

                "/video.mp4" -> mediaResponse()
                else -> TestResponse(status = 404)
            }
        }
        setCookie("localhost", "site=localhost")
        setCookie("127.0.0.1", "cdn=loopback")

        val result = runDownload(
            candidate = candidate(
                url = server.url("localhost", "/redirect.mp4"),
                streamType = VideoStreamType.MP4,
                useWebCookies = true,
            ),
            fileName = "cross-domain-direct.mp4",
        )

        assertEquals(DownloadStatus.COMPLETED, result.status)
        val redirect = server.requests.single { it.path == "/redirect.mp4" }
        val media = server.requests.single { it.path == "/video.mp4" }
        assertTrue(redirect.cookie.contains("site=localhost"))
        assertFalse(redirect.cookie.contains("cdn=loopback"))
        assertTrue(media.cookie.contains("cdn=loopback"))
        assertFalse(media.cookie.contains("site=localhost"))
    }

    @Test
    fun crossDomainHlsSegmentDoesNotLeakPlaylistHostCookie() = runBlocking {
        server = LocalServer { request ->
            when (request.path) {
                "/hls/master.m3u8" -> TestResponse(
                    contentType = "application/vnd.apple.mpegurl",
                    body = mediaPlaylist(
                        segmentUrl = server.url("127.0.0.1", "/hls/seg0.ts")
                    ).toByteArray(),
                )

                "/hls/seg0.ts" -> mediaResponse(contentType = "video/mp2t")
                else -> TestResponse(status = 404)
            }
        }
        setCookie("localhost", "site=localhost")
        setCookie("127.0.0.1", "cdn=loopback")

        val result = runDownload(
            candidate = candidate(
                url = server.url("localhost", "/hls/master.m3u8"),
                streamType = VideoStreamType.HLS_M3U8,
                useWebCookies = true,
            ),
            fileName = "cross-domain-hls.ts",
        )

        assertEquals(DownloadStatus.COMPLETED, result.status)
        val playlist = server.requests.single { it.path == "/hls/master.m3u8" }
        val segment = server.requests.single { it.path == "/hls/seg0.ts" }
        assertTrue(playlist.cookie.contains("site=localhost"))
        assertFalse(playlist.cookie.contains("cdn=loopback"))
        assertTrue(segment.cookie.contains("cdn=loopback"))
        assertFalse(segment.cookie.contains("site=localhost"))
    }

    @Test
    fun sameNameSavedCookieWinsAndIsNotWrittenBackToWebView() = runBlocking {
        server = LocalServer { request ->
            if (request.path == "/video.mp4" &&
                request.cookie.contains("session=saved")
            ) {
                mediaResponse(
                    headers = mapOf(
                        "Set-Cookie" to "session=response; Path=/"
                    )
                )
            } else {
                TestResponse(status = 403)
            }
        }
        setCookie("127.0.0.1", "session=webview")

        val result = runDownloadWithFallback(
            candidate = candidate(
                url = server.url("127.0.0.1", "/video.mp4"),
                streamType = VideoStreamType.MP4,
                useWebCookies = true,
            ),
            fileName = "saved-wins.mp4",
            savedCookieFile = cookieFile(
                cookieLine(
                    domain = "127.0.0.1",
                    name = "session",
                    value = "saved",
                )
            ),
        )

        assertEquals(DownloadStatus.COMPLETED, result.status)
        val requests = server.requests.filter { it.path == "/video.mp4" }
        assertEquals(2, requests.size)
        assertTrue(requests[0].cookie.contains("session=webview"))
        assertTrue(requests[1].cookie.contains("session=saved"))
        assertFalse(requests[1].cookie.contains("session=webview"))

        val webViewCookie = cookieManager.getCookie(
            "http://127.0.0.1:${server.port}"
        ).orEmpty()
        assertTrue(webViewCookie.contains("session=webview"))
        assertFalse(webViewCookie.contains("session=response"))
    }

    @Test
    fun fallbackStopsAfterOneRetryOnPersistent403() = runBlocking {
        server = LocalServer { TestResponse(status = 403) }
        setCookie("127.0.0.1", "session=webview")

        val result = runDownloadWithFallback(
            candidate = candidate(
                url = server.url("127.0.0.1", "/video.mp4"),
                streamType = VideoStreamType.MP4,
                useWebCookies = true,
            ),
            fileName = "persistent-403.mp4",
            savedCookieFile = cookieFile(
                cookieLine(
                    domain = "127.0.0.1",
                    name = "session",
                    value = "saved",
                )
            ),
        )

        assertEquals(DownloadStatus.FAILED, result.status)
        assertEquals(2, server.requests.count { it.path == "/video.mp4" })
    }

    @Test
    fun fallbackRetriesAfter401() = runBlocking {
        server = LocalServer { request ->
            if (request.path == "/video.mp4" &&
                request.cookie.contains("session=saved")
            ) {
                mediaResponse()
            } else {
                TestResponse(status = 401)
            }
        }

        val result = runDownloadWithFallback(
            candidate = candidate(
                url = server.url("127.0.0.1", "/video.mp4"),
                streamType = VideoStreamType.MP4,
                useWebCookies = false,
            ),
            fileName = "fallback-after-401.mp4",
            savedCookieFile = cookieFile(
                cookieLine(
                    domain = "127.0.0.1",
                    name = "session",
                    value = "saved",
                )
            ),
        )

        assertEquals(DownloadStatus.COMPLETED, result.status)
        assertEquals(2, server.requests.count { it.path == "/video.mp4" })
    }

    @Test
    fun homeDownloadUsesSavedCookieOnlyAfter403() = runBlocking {
        server = LocalServer { request ->
            if (request.path == "/video.mp4" &&
                request.cookie.contains("session=saved")
            ) {
                mediaResponse()
            } else {
                TestResponse(status = 403)
            }
        }
        setCookie("127.0.0.1", "session=webview")

        val result = runDownloadWithFallback(
            candidate = candidate(
                url = server.url("127.0.0.1", "/video.mp4"),
                streamType = VideoStreamType.MP4,
                useWebCookies = false,
            ),
            fileName = "home-saved.mp4",
            savedCookieFile = cookieFile(
                cookieLine(
                    domain = "127.0.0.1",
                    name = "session",
                    value = "saved",
                )
            ),
        )

        assertEquals(DownloadStatus.COMPLETED, result.status)
        val requests = server.requests.filter { it.path == "/video.mp4" }
        assertEquals(2, requests.size)
        assertTrue(requests[0].cookie.isEmpty())
        assertTrue(requests[1].cookie.contains("session=saved"))
    }

    @Test
    fun fallbackRetriesAfterHtmlMediaResponse() = runBlocking {
        server = LocalServer { request ->
            if (request.path == "/video.mp4" &&
                request.cookie.contains("session=saved")
            ) {
                mediaResponse()
            } else {
                TestResponse(
                    contentType = "text/html",
                    body = "<html><body>login</body></html>".toByteArray(),
                )
            }
        }

        val result = runDownloadWithFallback(
            candidate = candidate(
                url = server.url("127.0.0.1", "/video.mp4"),
                streamType = VideoStreamType.MP4,
                useWebCookies = false,
            ),
            fileName = "html-fallback.mp4",
            savedCookieFile = cookieFile(
                cookieLine(
                    domain = "127.0.0.1",
                    name = "session",
                    value = "saved",
                )
            ),
        )

        assertEquals(DownloadStatus.COMPLETED, result.status)
        assertEquals(2, server.requests.count { it.path == "/video.mp4" })
    }

    @Test
    fun fallbackRetriesAfterLoginRedirect() = runBlocking {
        server = LocalServer { request ->
            when (request.path) {
                "/start.mp4" -> if (request.cookie.contains("session=saved")) {
                    mediaResponse()
                } else {
                    TestResponse(
                        status = 302,
                        headers = mapOf(
                            "Location" to server.url("127.0.0.1", "/login")
                        ),
                    )
                }

                "/login" -> TestResponse(
                    contentType = "text/html",
                    body = "<html><body>login</body></html>".toByteArray(),
                )

                else -> TestResponse(status = 404)
            }
        }

        val result = runDownloadWithFallback(
            candidate = candidate(
                url = server.url("127.0.0.1", "/start.mp4"),
                streamType = VideoStreamType.MP4,
                useWebCookies = false,
            ),
            fileName = "login-redirect.mp4",
            savedCookieFile = cookieFile(
                cookieLine(
                    domain = "127.0.0.1",
                    name = "session",
                    value = "saved",
                )
            ),
        )

        assertEquals(DownloadStatus.COMPLETED, result.status)
        assertEquals(2, server.requests.count { it.path == "/start.mp4" })
        assertEquals(1, server.requests.count { it.path == "/login" })
    }

    @Test
    fun fallbackRematchesCookieOnRedirectTargetDomain() = runBlocking {
        server = LocalServer { request ->
            when {
                request.path == "/redirect.mp4" &&
                    request.host.startsWith("127.0.0.1") -> TestResponse(
                    status = 302,
                    headers = mapOf(
                        "Location" to server.url("localhost", "/protected.mp4")
                    ),
                )

                request.path == "/protected.mp4" &&
                    request.cookie.contains("session=saved") -> mediaResponse()

                else -> TestResponse(status = 403)
            }
        }

        val result = runDownloadWithFallback(
            candidate = candidate(
                url = server.url("127.0.0.1", "/redirect.mp4"),
                streamType = VideoStreamType.MP4,
                useWebCookies = false,
            ),
            fileName = "redirect-target-cookie.mp4",
            savedCookieFile = cookieFile(
                cookieLine(
                    domain = "localhost",
                    name = "session",
                    value = "saved",
                )
            ),
        )

        assertEquals(DownloadStatus.COMPLETED, result.status)
        val protectedRequests = server.requests.filter {
            it.path == "/protected.mp4"
        }
        assertEquals(2, protectedRequests.size)
        assertTrue(protectedRequests[0].cookie.isEmpty())
        assertTrue(protectedRequests[1].cookie.contains("session=saved"))
    }

    @Test
    fun hlsPlaylistFallbackUsesSavedCookieForSegments() = runBlocking {
        server = LocalServer { request ->
            if (request.cookie.contains("session=saved")) {
                when (request.path) {
                    "/hls/master.m3u8" -> TestResponse(
                        contentType = "application/vnd.apple.mpegurl",
                        body = mediaPlaylist().toByteArray(),
                    )

                    "/hls/seg0.ts" -> mediaResponse(contentType = "video/mp2t")
                    else -> TestResponse(status = 404)
                }
            } else {
                TestResponse(status = 403)
            }
        }
        setCookie("127.0.0.1", "session=webview")

        val result = runDownloadWithFallback(
            candidate = candidate(
                url = server.url("127.0.0.1", "/hls/master.m3u8"),
                streamType = VideoStreamType.HLS_M3U8,
                useWebCookies = true,
            ),
            fileName = "hls-playlist-fallback.ts",
            savedCookieFile = cookieFile(
                cookieLine(
                    domain = "127.0.0.1",
                    name = "session",
                    value = "saved",
                )
            ),
        )

        assertEquals(DownloadStatus.COMPLETED, result.status)
        val playlists = server.requests.filter {
            it.path == "/hls/master.m3u8"
        }
        val segments = server.requests.filter { it.path == "/hls/seg0.ts" }
        assertEquals(2, playlists.size)
        assertTrue(playlists[0].cookie.contains("session=webview"))
        assertTrue(playlists[1].cookie.contains("session=saved"))
        assertEquals(1, segments.size)
        assertTrue(segments.single().cookie.contains("session=saved"))
    }

    @Test
    fun hlsSegmentFallbackRetriesOnlyTheFailedSegment() = runBlocking {
        server = LocalServer { request ->
            when (request.path) {
                "/hls/master.m3u8" -> TestResponse(
                    contentType = "application/vnd.apple.mpegurl",
                    body = mediaPlaylist().toByteArray(),
                )

                "/hls/seg0.ts" -> if (request.cookie.contains("session=saved")) {
                    mediaResponse(contentType = "video/mp2t")
                } else {
                    TestResponse(status = 403)
                }

                else -> TestResponse(status = 404)
            }
        }

        val result = runDownloadWithFallback(
            candidate = candidate(
                url = server.url("127.0.0.1", "/hls/master.m3u8"),
                streamType = VideoStreamType.HLS_M3U8,
                useWebCookies = false,
            ),
            fileName = "hls-segment-fallback.ts",
            savedCookieFile = cookieFile(
                cookieLine(
                    domain = "127.0.0.1",
                    name = "session",
                    value = "saved",
                )
            ),
        )

        assertEquals(DownloadStatus.COMPLETED, result.status)
        assertEquals(
            1,
            server.requests.count { it.path == "/hls/master.m3u8" },
        )
        assertEquals(2, server.requests.count { it.path == "/hls/seg0.ts" })
    }

    @Test
    fun networkFailureDoesNotTriggerCookieFallback() = runBlocking {
        server = LocalServer { TestResponse(dropConnection = true) }
        setCookie("127.0.0.1", "session=webview")

        val result = runDownloadWithFallback(
            candidate = candidate(
                url = server.url("127.0.0.1", "/video.mp4"),
                streamType = VideoStreamType.MP4,
                useWebCookies = true,
            ),
            fileName = "network-error.mp4",
            savedCookieFile = cookieFile(
                cookieLine(
                    domain = "127.0.0.1",
                    name = "session",
                    value = "saved",
                )
            ),
        )

        assertEquals(DownloadStatus.FAILED, result.status)
        assertEquals(1, server.requests.count { it.path == "/video.mp4" })
    }

    @Test
    fun fallbackDoesNotRetryWhenNoSavedCookieMatches() = runBlocking {
        server = LocalServer { TestResponse(status = 403) }

        val result = runDownloadWithFallback(
            candidate = candidate(
                url = server.url("127.0.0.1", "/video.mp4"),
                streamType = VideoStreamType.MP4,
                useWebCookies = false,
            ),
            fileName = "no-matching-saved-cookie.mp4",
            savedCookieFile = cookieFile(
                cookieLine(
                    domain = "example.test",
                    name = "session",
                    value = "saved",
                )
            ),
        )

        assertEquals(DownloadStatus.FAILED, result.status)
        assertEquals(1, server.requests.count { it.path == "/video.mp4" })
    }

    @Test
    fun fallbackDoesNotWriteCookieValueToRuntimeLogs() = runBlocking {
        val secret = "cookie-secret-9284"
        server = LocalServer { request ->
            if (request.cookie.contains("session=$secret")) {
                mediaResponse()
            } else {
                TestResponse(status = 403)
            }
        }

        val result = runDownloadWithFallback(
            candidate = candidate(
                url = server.url("127.0.0.1", "/video.mp4"),
                streamType = VideoStreamType.MP4,
                useWebCookies = false,
            ),
            fileName = "no-cookie-log.mp4",
            savedCookieFile = cookieFile(
                cookieLine(
                    domain = "127.0.0.1",
                    name = "session",
                    value = secret,
                )
            ),
        )

        assertEquals(DownloadStatus.COMPLETED, result.status)
        val logText = LogStore.getAll(context)
            .joinToString("\n") { it.formatted() }
        assertFalse(logText.contains(secret))
    }

    private fun setCookie(host: String, value: String) {
        cookieManager.setCookie(
            "http://$host:${server.port}",
            "$value; Path=/",
        )
        cookieManager.flush()
    }

    private suspend fun runDownload(
        candidate: VideoCandidate,
        fileName: String,
    ): DownloadTask = DownloadEngine.runDownload(
        context = context,
        task = DownloadTask(
            candidate = candidate,
            fileName = fileName,
        ),
        useDesktopUa = false,
        hlsConcurrency = 2,
        onUpdate = {},
    )

    private suspend fun runDownloadWithFallback(
        candidate: VideoCandidate,
        fileName: String,
        savedCookieFile: ByteArray?,
    ): DownloadTask = DownloadEngine.runDownloadInternal(
        context = context,
        task = DownloadTask(
            candidate = candidate,
            fileName = fileName,
        ),
        useDesktopUa = false,
        hlsConcurrency = 2,
        onUpdate = {},
        cookieFallback = CookieFallbackSession(context) { savedCookieFile },
    )

    private fun cookieLine(
        domain: String,
        name: String,
        value: String,
        includeSubdomains: Boolean = false,
        path: String = "/",
        secure: Boolean = false,
        expiresAtSeconds: Long = 0L,
    ): String = listOf(
        domain,
        if (includeSubdomains) "TRUE" else "FALSE",
        path,
        if (secure) "TRUE" else "FALSE",
        expiresAtSeconds.toString(),
        name,
        value,
    ).joinToString("\t")

    private fun cookieFile(vararg lines: String): ByteArray =
        (lines.joinToString("\n") + "\n").toByteArray()

    private fun candidate(
        url: String,
        streamType: VideoStreamType,
        useWebCookies: Boolean,
    ): VideoCandidate = VideoCandidate(
        url = url,
        title = "cookie test",
        qualityLabel = "test",
        streamType = streamType,
        referer = server.url("localhost", "/page"),
        useWebCookies = useWebCookies,
        sourceTag = "网页嗅探",
    )

    private fun mediaPlaylist(segmentUrl: String = "seg0.ts"): String = buildString {
        appendLine("#EXTM3U")
        appendLine("#EXT-X-VERSION:3")
        appendLine("#EXT-X-TARGETDURATION:1")
        appendLine("#EXT-X-MEDIA-SEQUENCE:0")
        appendLine("#EXTINF:1.0,")
        appendLine(segmentUrl)
        appendLine("#EXT-X-ENDLIST")
    }

    private fun mediaResponse(
        contentType: String = "video/mp4",
        headers: Map<String, String> = emptyMap(),
    ): TestResponse = TestResponse(
        contentType = contentType,
        body = ByteArray(1024) { it.toByte() },
        headers = headers,
    )

    private data class TestResponse(
        val status: Int = 200,
        val contentType: String = "application/octet-stream",
        val body: ByteArray = ByteArray(0),
        val headers: Map<String, String> = emptyMap(),
        val dropConnection: Boolean = false,
    )

    private data class RecordedRequest(
        val method: String,
        val path: String,
        val host: String,
        val cookie: String,
        val headers: Map<String, String>,
    )

    private class LocalServer(
        private val handler: (RecordedRequest) -> TestResponse,
    ) : Closeable {
        private val socket = ServerSocket(
            0,
            50,
            InetAddress.getByName("127.0.0.1"),
        )
        private val running = AtomicBoolean(true)
        val port: Int = socket.localPort
        val requests = CopyOnWriteArrayList<RecordedRequest>()

        private val acceptThread = thread(
            start = true,
            isDaemon = true,
            name = "sniffer-cookie-test-server",
        ) {
            acceptLoop()
        }

        fun url(host: String, path: String): String =
            "http://$host:$port$path"

        private fun acceptLoop() {
            while (running.get()) {
                val client = try {
                    socket.accept()
                } catch (_: IOException) {
                    break
                }
                thread(
                    start = true,
                    isDaemon = true,
                    name = "sniffer-cookie-test-client",
                ) {
                    handle(client)
                }
            }
        }

        private fun handle(client: Socket) {
            client.use { connection ->
                val input = connection.getInputStream()
                    .bufferedReader(Charsets.ISO_8859_1)
                val requestLine = input.readLine() ?: return
                val parts = requestLine.split(" ", limit = 3)
                val method = parts.getOrElse(0) { "" }
                val path = parts.getOrElse(1) { "/" }
                val headers = mutableMapOf<String, String>()
                while (true) {
                    val line = input.readLine() ?: break
                    if (line.isEmpty()) break
                    val separator = line.indexOf(':')
                    if (separator > 0) {
                        headers[line.substring(0, separator).trim().lowercase()] =
                            line.substring(separator + 1).trim()
                    }
                }
                val request = RecordedRequest(
                    method = method,
                    path = path,
                    host = headers["host"].orEmpty(),
                    cookie = headers["cookie"].orEmpty(),
                    headers = headers,
                )
                requests += request
                val response = runCatching { handler(request) }
                    .getOrElse { TestResponse(status = 500) }
                if (response.dropConnection) return

                val reason = when (response.status) {
                    200 -> "OK"
                    302 -> "Found"
                    403 -> "Forbidden"
                    404 -> "Not Found"
                    500 -> "Internal Server Error"
                    else -> "Response"
                }
                val headerText = buildString {
                    append("HTTP/1.1 ${response.status} $reason\r\n")
                    append("Content-Type: ${response.contentType}\r\n")
                    append("Content-Length: ${response.body.size}\r\n")
                    response.headers.forEach { (name, value) ->
                        append("$name: $value\r\n")
                    }
                    append("Connection: close\r\n")
                    append("\r\n")
                }
                val output = connection.getOutputStream()
                output.write(headerText.toByteArray(Charsets.ISO_8859_1))
                output.write(response.body)
                output.flush()
            }
        }

        override fun close() {
            running.set(false)
            runCatching { socket.close() }
            acceptThread.join(1_000)
        }
    }
}
