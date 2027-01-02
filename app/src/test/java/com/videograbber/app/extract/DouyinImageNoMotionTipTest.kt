package com.videograbber.app.extract

import com.videograbber.app.R
import com.videograbber.app.domain.model.VideoStreamType
import com.videograbber.app.i18n.UiText
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class DouyinImageNoMotionTipTest {

    private val itemId = "7613485123573071546"

    @Test
    fun staticDouyinImagesGetStaticOnlyTipAndAreNotMotionPhotos() {
        val result = extract(imageWithLiveVideo = false)
        assertNotNull(result)
        val actual = result!!

        assertEquals(
            UiText.Res(R.string.video_tip_douyin_image_no_motion),
            actual.tipMessage,
        )
        val candidate = actual.candidates.single()
        assertEquals(VideoStreamType.IMAGE_WEBP, candidate.streamType)
        assertEquals("抖音图文", candidate.sourceTag)
        assertEquals("高清原图 #1", candidate.qualityLabel)
        assertTrue(candidate.motionPhotoVideoUrl.isBlank())
        assertEquals("", candidate.fallbackUrl)
    }

    @Test
    fun imageWithLiveVideoDoesNotShowStaticOnlyTip() {
        val result = extract(imageWithLiveVideo = true)
        assertNotNull(result)
        val actual = result!!

        assertNull(actual.tipMessage)
        val candidate = actual.candidates.single()
        assertTrue(candidate.motionPhotoVideoUrl.startsWith("https://video.example/live"))
        assertEquals("抖音实况（未验证）", candidate.sourceTag)
    }

    private fun extract(imageWithLiveVideo: Boolean) =
        DouyinExtractor.extractWithClient(
            rawUrl = "https://www.douyin.com/note/$itemId",
            cookieHeader = "",
            client = clientWith(
                Interceptor { chain ->
                    val request = chain.request()
                    when (request.url.host) {
                        "www.douyin.com" -> response(request, "no data")
                        "www.iesdouyin.com" -> response(request, sharePage(imageWithLiveVideo))
                        else -> error("unexpected host: ${request.url}")
                    }
                }
            ),
        )

    private fun sharePage(imageWithLiveVideo: Boolean): String {
        val image = JSONObject().apply {
            put("url_list", JSONArray().put("https://p3.douyinpic.com/static.webp"))
            put("download_url_list", JSONArray().put("https://p3.douyinpic.com/static.webp"))
            if (imageWithLiveVideo) {
                put(
                    "video",
                    JSONObject().put(
                        "play_addr",
                        JSONObject().put(
                            "url_list",
                            JSONArray().put("https://video.example/live.mp4"),
                        ),
                    ),
                )
            }
        }
        val detail = JSONObject().apply {
            put("aweme_id", itemId)
            put("desc", "动态壁纸")
            put("aweme_type", 2)
            put("images", JSONArray().put(image))
            // 图集顶层 video 只是背景音乐，不能当成动态视频。
            put(
                "video",
                JSONObject().put(
                    "play_addr",
                    JSONObject().put(
                        "url_list",
                        JSONArray().put("https://p3.douyinpic.com/music.mp3"),
                    ),
                ),
            )
        }
        val router = JSONObject().put(
            "loaderData",
            JSONObject().put("note", JSONObject().put("aweme_detail", detail)),
        )
        return "<html><script>window._ROUTER_DATA = $router</script></html>"
    }

    private fun clientWith(interceptor: Interceptor): OkHttpClient =
        OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor(interceptor)
            .build()

    private fun response(request: Request, body: String): Response =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(body.toResponseBody("text/html; charset=utf-8".toMediaType()))
            .build()
}
