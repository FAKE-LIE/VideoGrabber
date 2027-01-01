package com.videograbber.app.extract

import com.videograbber.app.domain.model.PlatformCookieSite
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.io.Closeable
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class PlatformCookieGuardTest {

    @Test
    fun cookiePolicyUsesParsedHostAndHttpsOnly() {
        assertTrue(
            PlatformCookiePolicy.canSendCookie(
                "https://www.xiaohongshu.com/explore/abc",
                PlatformCookieSite.XHS,
            )
        )
        assertTrue(
            PlatformCookiePolicy.canSendCookie(
                "https://sub.xiaohongshu.com/explore/abc",
                PlatformCookieSite.XHS,
            )
        )
        assertTrue(
            PlatformCookiePolicy.canSendCookie(
                "https://v.douyin.com/abc",
                PlatformCookieSite.DOUYIN,
            )
        )
        assertTrue(
            PlatformCookiePolicy.canSendCookie(
                "https://www.iesdouyin.com/share/video/1",
                PlatformCookieSite.DOUYIN,
            )
        )

        // xhslink is only a short-link host, never a Cookie host.
        assertTrue(
            !PlatformCookiePolicy.canSendCookie(
                "https://xhslink.com/o/abc",
                PlatformCookieSite.XHS,
            )
        )
        // HTTPS is required, and a fake host in the query string is irrelevant.
        assertTrue(
            !PlatformCookiePolicy.canSendCookie(
                "http://www.xiaohongshu.com/explore/abc",
                PlatformCookieSite.XHS,
            )
        )
        assertTrue(
            !PlatformCookiePolicy.canSendCookie(
                "https://example.com/?next=https://www.xiaohongshu.com/",
                PlatformCookieSite.XHS,
            )
        )
        assertTrue(
            !PlatformCookiePolicy.canSendCookie(
                "https://xiaohongshu.com.evil.example/explore/abc",
                PlatformCookieSite.XHS,
            )
        )
        assertTrue(
            !PlatformCookiePolicy.canSendCookie(
                "https://evilxiaohongshu.com/explore/abc",
                PlatformCookieSite.XHS,
            )
        )
        assertTrue(
            !PlatformCookiePolicy.canSendCookie(
                "https://www.xiaohongshu.com@evil.example/explore/abc",
                PlatformCookieSite.XHS,
            )
        )
        // Cross-platform isolation: official host of one platform is not the other.
        assertTrue(
            !PlatformCookiePolicy.canSendCookie(
                "https://www.douyin.com/video/1",
                PlatformCookieSite.XHS,
            )
        )
        assertTrue(
            !PlatformCookiePolicy.canSendCookie(
                "https://www.xiaohongshu.com/explore/1",
                PlatformCookieSite.DOUYIN,
            )
        )
    }

    @Test
    fun realExternalServerNeverReceivesAnyPlatformCookie() {
        for (site in PlatformCookieSite.entries) {
            val server = CookieCapturingServer()
            try {
                val page = PlatformWebClient.fetch(
                    rawUrl = "http://127.0.0.1:${server.port}/landing" +
                        "?next=https://www.${site.cookieDomains.first()}/",
                    site = site,
                    cookieHeader = "${site.name.lowercase()}_session=secret",
                )

                assertNotNull(page)
                assertTrue(server.receivedCookies.isNotEmpty())
                assertTrue(
                    "External server received Cookie for $site: ${server.receivedCookies}",
                    server.receivedCookies.all { it == null },
                )
            } finally {
                server.close()
            }
        }
    }

    @Test
    fun everyPlatformCookieIsHostAndHttpsScoped() {
        for (site in PlatformCookieSite.entries) {
            for (domain in site.cookieDomains) {
                assertTrue(
                    "HTTPS official host rejected for $site/$domain",
                    PlatformCookiePolicy.canSendCookie("https://$domain/path", site),
                )
                assertTrue(
                    "HTTPS subdomain rejected for $site/$domain",
                    PlatformCookiePolicy.canSendCookie("https://sub.$domain/path", site),
                )
                assertTrue(
                    "HTTP official host accepted for $site/$domain",
                    !PlatformCookiePolicy.canSendCookie("http://$domain/path", site),
                )
                assertTrue(
                    "Lookalike host accepted for $site/$domain",
                    !PlatformCookiePolicy.canSendCookie("https://$domain.evil.example/path", site),
                )
                assertTrue(
                    "Official use only in query accepted for $site/$domain",
                    !PlatformCookiePolicy.canSendCookie(
                        "https://example.com/?next=https://www.$domain/",
                        site,
                    ),
                )
                assertTrue(
                    "Userinfo spoof accepted for $site/$domain",
                    !PlatformCookiePolicy.canSendCookie(
                        "https://www.$domain@evil.example/path",
                        site,
                    ),
                )
            }
            for (other in PlatformCookieSite.entries.filter { it != site }) {
                for (domain in other.cookieDomains) {
                    if (domain !in site.cookieDomains) {
                        assertTrue(
                            "$site accepted $other domain $domain",
                            !PlatformCookiePolicy.canSendCookie("https://$domain/path", site),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun shortLinkHostsNeverReceivePlatformCookies() {
        val shortLinkSites = listOf(
            PlatformCookieSite.YOUTUBE to "youtu.be",
            PlatformCookieSite.X to "t.co",
            PlatformCookieSite.BILIBILI to "b23.tv",
            PlatformCookieSite.REDDIT to "v.redd.it",
            PlatformCookieSite.XHS to "xhslink.com",
        )
        for ((site, host) in shortLinkSites) {
            assertTrue(
                "$site sent Cookie to short-link host $host",
                !PlatformCookiePolicy.canSendCookie("https://$host/path", site),
            )
        }
    }

    @Test
    fun xCookieIsNotSentToThirdPartyXApisOrShortLink() {
        for (host in listOf(
            "cdn.syndication.twimg.com",
            "api.fxtwitter.com",
            "api.vxtwitter.com",
            "t.co",
        )) {
            assertTrue(
                "X Cookie would be sent to $host",
                !PlatformCookiePolicy.canSendCookie("https://$host/path", PlatformCookieSite.X),
            )
        }
        assertTrue(
            PlatformCookiePolicy.canSendCookie("https://api.x.com/path", PlatformCookieSite.X),
        )
        assertTrue(
            PlatformCookiePolicy.canSendCookie(
                "https://api.twitter.com/path",
                PlatformCookieSite.X,
            ),
        )
    }

    @Test
    fun bilibiliCookieIsLimitedToOfficialHttpsApiHost() {
        assertTrue(
            PlatformCookiePolicy.canSendCookie(
                "https://api.bilibili.com/x/web-interface/view?bvid=BV1",
                PlatformCookieSite.BILIBILI,
            ),
        )
        assertTrue(
            !PlatformCookiePolicy.canSendCookie(
                "https://b23.tv/abc",
                PlatformCookieSite.BILIBILI,
            ),
        )
        assertTrue(
            !PlatformCookiePolicy.canSendCookie(
                "http://api.bilibili.com/x/web-interface/view?bvid=BV1",
                PlatformCookieSite.BILIBILI,
            ),
        )
    }

    @Test
    fun douyinExtractorNeverSendsCookieToExternalHttpPage() {
        val server = CookieCapturingServer()
        try {
            DouyinExtractor.extractWithClient(
                rawUrl = "http://127.0.0.1:${server.port}/landing",
                cookieHeader = "douyin_session=secret",
                client = PlatformWebClient.defaultClient,
            )

            assertTrue(server.receivedCookies.isNotEmpty())
            assertTrue(
                "Douyin extractor sent Cookie to external HTTP page",
                server.receivedCookies.all { it == null },
            )
        } finally {
            server.close()
        }
    }

    @Test
    fun redirectToExternalServerDoesNotForwardCookie() {
        val server = CookieCapturingServer()
        val interceptor = RecordingInterceptor { request ->
            if (request.url.host == "www.xiaohongshu.com") {
                syntheticResponse(
                    request = request,
                    code = 302,
                    location = "http://127.0.0.1:${server.port}/external",
                )
            } else {
                null
            }
        }
        try {
            val page = PlatformWebClient.fetch(
                rawUrl = "https://www.xiaohongshu.com/redirect",
                site = PlatformCookieSite.XHS,
                cookieHeader = "xhs_session=secret",
                client = clientWith(interceptor),
            )

            assertNotNull(page)
            assertEquals(
                "xhs_session=secret",
                interceptor.requests.first().header("Cookie"),
            )
            assertEquals(1, server.receivedCookies.size)
            assertNull(server.receivedCookies.single())
        } finally {
            server.close()
        }
    }

    @Test
    fun shortLinkRedirectsWithoutCookieThenSendsCookieToXiaohongshu() {
        val interceptor = RecordingInterceptor { request ->
            when (request.url.host) {
                "xhslink.com" -> syntheticResponse(
                    request = request,
                    code = 302,
                    location = "https://www.xiaohongshu.com/explore/abc",
                )
                "www.xiaohongshu.com" -> syntheticResponse(request, code = 200, body = "ok")
                else -> error("unexpected host: ${request.url}")
            }
        }

        val page = PlatformWebClient.fetch(
            rawUrl = "https://xhslink.com/o/abc",
            site = PlatformCookieSite.XHS,
            cookieHeader = "xhs_session=secret",
            client = clientWith(interceptor),
        )

        assertNotNull(page)
        assertEquals(
            listOf("xhslink.com", "www.xiaohongshu.com"),
            interceptor.requests.map { it.url.host },
        )
        assertNull(interceptor.requests[0].header("Cookie"))
        assertEquals("xhs_session=secret", interceptor.requests[1].header("Cookie"))
    }

    @Test
    fun httpOfficialUrlNeverSendsCookie() {
        val interceptor = RecordingInterceptor { request ->
            syntheticResponse(request, code = 200, body = "ok")
        }

        PlatformWebClient.fetch(
            rawUrl = "http://www.xiaohongshu.com/explore/abc",
            site = PlatformCookieSite.XHS,
            cookieHeader = "xhs_session=secret",
            client = clientWith(interceptor),
        )

        assertNull(interceptor.requests.single().header("Cookie"))
    }

    @Test
    fun httpRedirectToHttpsSendsCookieOnlyAfterUpgrade() {
        val interceptor = RecordingInterceptor { request ->
            if (request.url.scheme == "http") {
                syntheticResponse(
                    request = request,
                    code = 302,
                    location = "https://www.xiaohongshu.com/explore/abc",
                )
            } else {
                syntheticResponse(request, code = 200, body = "ok")
            }
        }

        PlatformWebClient.fetch(
            rawUrl = "http://www.xiaohongshu.com/explore/abc",
            site = PlatformCookieSite.XHS,
            cookieHeader = "xhs_session=secret",
            client = clientWith(interceptor),
        )

        assertEquals(2, interceptor.requests.size)
        assertNull(interceptor.requests[0].header("Cookie"))
        assertEquals("xhs_session=secret", interceptor.requests[1].header("Cookie"))
    }

    @Test
    fun spoofedHostNeverReceivesCookie() {
        val interceptor = RecordingInterceptor { request ->
            syntheticResponse(request, code = 200, body = "ok")
        }

        PlatformWebClient.fetch(
            rawUrl = "https://www.xiaohongshu.com.evil.example/explore/abc",
            site = PlatformCookieSite.XHS,
            cookieHeader = "xhs_session=secret",
            client = clientWith(interceptor),
        )

        assertNull(interceptor.requests.single().header("Cookie"))
    }

    @Test
    fun platformCookiesNeverCross() {
        val interceptor = RecordingInterceptor { request ->
            syntheticResponse(request, code = 200, body = "ok")
        }
        val client = clientWith(interceptor)

        PlatformWebClient.fetch(
            rawUrl = "https://www.douyin.com/video/1",
            site = PlatformCookieSite.XHS,
            cookieHeader = "xhs_session=secret",
            client = client,
        )
        PlatformWebClient.fetch(
            rawUrl = "https://www.xiaohongshu.com/explore/1",
            site = PlatformCookieSite.DOUYIN,
            cookieHeader = "douyin_session=secret",
            client = client,
        )
        PlatformWebClient.fetch(
            rawUrl = "https://www.douyin.com/video/2",
            site = PlatformCookieSite.DOUYIN,
            cookieHeader = "douyin_session=secret",
            client = client,
        )
        PlatformWebClient.fetch(
            rawUrl = "https://www.iesdouyin.com/share/video/3",
            site = PlatformCookieSite.DOUYIN,
            cookieHeader = "douyin_session=secret",
            client = client,
        )

        assertNull(interceptor.requests[0].header("Cookie"))
        assertNull(interceptor.requests[1].header("Cookie"))
        assertEquals("douyin_session=secret", interceptor.requests[2].header("Cookie"))
        assertEquals("douyin_session=secret", interceptor.requests[3].header("Cookie"))
    }

    @Test
    fun xhsExtractorShortLinkUsesSameHostPolicy() {
        val interceptor = RecordingInterceptor { request ->
            when (request.url.host) {
                "xhslink.com" -> syntheticResponse(
                    request = request,
                    code = 302,
                    location = "https://www.xiaohongshu.com/explore/abc",
                )
                "www.xiaohongshu.com" -> syntheticResponse(request, code = 200, body = "no state")
                else -> error("unexpected host: ${request.url}")
            }
        }

        XhsExtractor.extractWithClient(
            rawUrl = "https://xhslink.com/o/abc",
            cookieHeader = "xhs_session=secret",
            client = clientWith(interceptor),
        )

        assertNull(interceptor.requests[0].header("Cookie"))
        assertEquals("xhs_session=secret", interceptor.requests[1].header("Cookie"))
    }

    @Test
    fun douyinShortLinkOnlySendsCookieToOfficialDouyinHosts() {
        val interceptor = RecordingInterceptor { request ->
            when (request.url.host) {
                "v.douyin.com" -> syntheticResponse(
                    request = request,
                    code = 302,
                    location = "https://www.douyin.com/note/7613485123573071546/",
                )
                "www.douyin.com" -> syntheticResponse(request, code = 200, body = "no data")
                "www.iesdouyin.com" -> syntheticResponse(request, code = 200, body = "no data")
                else -> error("unexpected host: ${request.url}")
            }
        }

        DouyinExtractor.extractWithClient(
            rawUrl = "https://v.douyin.com/abc",
            cookieHeader = "douyin_session=secret",
            client = clientWith(interceptor),
        )

        assertEquals(
            listOf("v.douyin.com", "www.douyin.com", "www.iesdouyin.com"),
            interceptor.requests.map { it.url.host },
        )
        assertTrue(interceptor.requests.all { it.header("Cookie") == "douyin_session=secret" })
    }

    @Test
    fun redirectLoopStopsAtConfiguredLimit() {
        val interceptor = RecordingInterceptor { request ->
            syntheticResponse(
                request = request,
                code = 302,
                location = request.url.toString(),
            )
        }

        val page = PlatformWebClient.fetch(
            rawUrl = "https://www.xiaohongshu.com/loop",
            site = PlatformCookieSite.XHS,
            cookieHeader = "xhs_session=secret",
            client = clientWith(interceptor),
            maxRedirects = 2,
        )

        assertNull(page)
        assertEquals(3, interceptor.requests.size)
    }

    @Test
    fun everyPlatformDropsCookieOnRedirectToExternalServer() {
        for (site in PlatformCookieSite.entries) {
            val server = CookieCapturingServer()
            val officialHost = site.cookieDomains.first()
            val interceptor = RecordingInterceptor { request ->
                if (request.url.host == officialHost) {
                    syntheticResponse(
                        request = request,
                        code = 302,
                        location = "http://127.0.0.1:${server.port}/external",
                    )
                } else {
                    null
                }
            }
            try {
                val page = PlatformWebClient.fetch(
                    rawUrl = "https://$officialHost/redirect",
                    site = site,
                    cookieHeader = "${site.name.lowercase()}_session=secret",
                    client = clientWith(interceptor),
                )

                assertNotNull("Redirect failed for $site", page)
                assertEquals(
                    "${site.name.lowercase()}_session=secret",
                    interceptor.requests.first().header("Cookie"),
                )
                assertTrue(server.receivedCookies.isNotEmpty())
                assertTrue(
                    "External server received Cookie after redirect for $site: ${server.receivedCookies}",
                    server.receivedCookies.all { it == null },
                )
            } finally {
                server.close()
            }
        }
    }

    private fun clientWith(interceptor: Interceptor): OkHttpClient =
        OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor(interceptor)
            .build()

    private fun syntheticResponse(
        request: Request,
        code: Int,
        location: String? = null,
        body: String = "",
    ): Response = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(code)
        .message(if (code == 200) "OK" else "Redirect")
        .apply { location?.let { header("Location", it) } }
        .body(body.toResponseBody("text/html; charset=utf-8".toMediaType()))
        .build()

    private class RecordingInterceptor(
        private val responder: (Request) -> Response?,
    ) : Interceptor {
        val requests = CopyOnWriteArrayList<Request>()

        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            requests += request
            return responder(request) ?: chain.proceed(request)
        }
    }

    private class CookieCapturingServer : Closeable {
        private val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val port: Int get() = server.localPort
        val receivedCookies = CopyOnWriteArrayList<String?>()
        private val worker = thread(isDaemon = true, name = "platform-cookie-test-server") {
            runCatching {
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader()
                    reader.readLine()
                    var cookie: String? = null
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        if (line.startsWith("Cookie:", ignoreCase = true)) {
                            cookie = line.substringAfter(':').trim()
                        }
                    }
                    receivedCookies += cookie
                    val body = "ok".toByteArray()
                    val response = buildString {
                        append("HTTP/1.1 200 OK\r\n")
                        append("Content-Type: text/plain; charset=utf-8\r\n")
                        append("Content-Length: ${body.size}\r\n")
                        append("Connection: close\r\n\r\n")
                    }
                    socket.getOutputStream().apply {
                        write(response.toByteArray(Charsets.US_ASCII))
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
