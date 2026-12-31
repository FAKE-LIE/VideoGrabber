
package com.videograbber.app.data

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.security.GeneralSecurityException
import java.util.concurrent.TimeUnit

data class GitHubConnectionResult(
    val success: Boolean,
    val message: String
)

class GitHubCookieRepository(context: Context) {

    private val tokenStorage = TokenSecureStorage(
        context.applicationContext
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .build()

    suspend fun testConnection(): GitHubConnectionResult =
        withContext(Dispatchers.IO) {

            val token = try {
                tokenStorage.readToken()
            } catch (error: GeneralSecurityException) {
                return@withContext GitHubConnectionResult(
                    false,
                    "Token 解密失败，请重新保存 Token"
                )
            } catch (error: IOException) {
                return@withContext GitHubConnectionResult(
                    false,
                    "Token 文件读取失败"
                )
            }

            if (token.isNullOrBlank()) {
                return@withContext GitHubConnectionResult(
                    false,
                    "尚未保存 GitHub Token"
                )
            }

            try {
                val request = Request.Builder()
                    .url(API_URL)
                    .header("Authorization", "Bearer $token")
                    .header(
                        "Accept",
                        "application/vnd.github+json"
                    )
                    .header(
                        "X-GitHub-Api-Version",
                        "2022-11-28"
                    )
                    .header(
                        "User-Agent",
                        "VideoGrabber-Android"
                    )
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->

                    when (response.code) {

                        200 -> {
                            val body = response.body
                                ?: return@withContext GitHubConnectionResult(
                                    false,
                                    "GitHub 返回了空响应"
                                )

                            if (
                                body.contentLength() > MAX_RESPONSE_SIZE
                            ) {
                                return@withContext GitHubConnectionResult(
                                    false,
                                    "GitHub 响应内容超过安全限制"
                                )
                            }

                            val source = body.source()

                            source.request(MAX_RESPONSE_SIZE + 1L)

                            if (
                                source.buffer.size > MAX_RESPONSE_SIZE
                            ) {
                                return@withContext GitHubConnectionResult(
                                    false,
                                    "GitHub 响应内容超过安全限制"
                                )
                            }

                            val responseText = source.readUtf8()

                            if (responseText.isBlank()) {
                                return@withContext GitHubConnectionResult(
                                    false,
                                    "GitHub 返回了空响应"
                                )
                            }

                            val json = try {
                                JSONObject(responseText)
                            } catch (error: Exception) {
                                return@withContext GitHubConnectionResult(
                                    false,
                                    "GitHub 返回的数据格式异常"
                                )
                            }

                            val filePath = json.optString("path")
                            val fileType = json.optString("type")

                            if (
                                filePath != "cookies.txt" ||
                                fileType != "file"
                            ) {
                                return@withContext GitHubConnectionResult(
                                    false,
                                    "仓库中未找到有效的 cookies.txt 文件"
                                )
                            }

                            GitHubConnectionResult(
                                true,
                                "GitHub 私有仓库连接成功，已确认 cookies.txt 可访问"
                            )
                        }

                        401 -> GitHubConnectionResult(
                            false,
                            "Token 无效或已过期，请检查 Token"
                        )

                        403 -> {
                            if (
                                response.header(
                                    "X-RateLimit-Remaining"
                                ) == "0"
                            ) {
                                GitHubConnectionResult(
                                    false,
                                    "GitHub API 请求次数已达到限制，请稍后重试"
                                )
                            } else {
                                GitHubConnectionResult(
                                    false,
                                    "GitHub 拒绝访问，请检查 Token 的仓库选择和 Contents 读取权限"
                                )
                            }
                        }

                        404 -> GitHubConnectionResult(
                            false,
                            "仓库或 cookies.txt 不存在，或 Token 无权访问"
                        )

                        429 -> GitHubConnectionResult(
                            false,
                            "GitHub 请求过于频繁，请稍后重试"
                        )

                        in 500..599 -> GitHubConnectionResult(
                            false,
                            "GitHub 服务器暂时不可用，请稍后重试"
                        )

                        else -> GitHubConnectionResult(
                            false,
                            "GitHub 请求失败，HTTP ${response.code}"
                        )
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: IOException) {
                GitHubConnectionResult(
                    false,
                    "网络连接失败，请检查网络后重试"
                )
            } catch (error: Exception) {
                GitHubConnectionResult(
                    false,
                    "连接过程中发生异常，请稍后重试"
                )
            }
        }

    companion object {
        private const val API_URL =
            "https://api.github.com/repos/FAKE-LIE/VideoGrabber-Cookies/contents/cookies.txt"

        private const val MAX_RESPONSE_SIZE = 2L * 1024L * 1024L
    }
}
