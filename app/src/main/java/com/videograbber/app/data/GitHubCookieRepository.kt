
package com.videograbber.app.data

import android.content.Context
import android.util.Base64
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

    private val cookieStorage = CookieSecureStorage(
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

            val token = readStoredToken()
                ?: return@withContext GitHubConnectionResult(
                    false,
                    "Token 不存在或无法读取"
                )

            try {
                val request = createRequest(token)

                client.newCall(request).execute().use { response ->

                    if (!response.isSuccessful) {
                        return@withContext GitHubConnectionResult(
                            false,
                            httpErrorMessage(
                                response.code,
                                response.header("X-RateLimit-Remaining")
                            )
                        )
                    }

                    val json = readResponseJson(response)
                        ?: return@withContext GitHubConnectionResult(
                            false,
                            "GitHub 返回的数据格式异常"
                        )

                    if (!isCookieFile(json)) {
                        return@withContext GitHubConnectionResult(
                            false,
                            "仓库中未找到有效的 cookies.txt 文件"
                        )
                    }

                    GitHubConnectionResult(
                        true,
                        "GitHub 私有仓库连接成功"
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                GitHubConnectionResult(
                    false,
                    "GitHub 连接失败，请检查网络和 Token"
                )
            }
        }

    /**
     * Downloads and decodes cookies.txt.
     * Cookie data is returned in memory only.
     */
    suspend fun downloadCookies(): Result<ByteArray> =
        withContext(Dispatchers.IO) {

            val token = try {
                tokenStorage.readToken()
            } catch (error: CancellationException) {
                throw error
            } catch (error: GeneralSecurityException) {
                return@withContext Result.failure(
                    IOException("Token 解密失败，请重新保存 Token")
                )
            } catch (error: IOException) {
                return@withContext Result.failure(
                    IOException("Token 文件读取失败")
                )
            }

            if (token.isNullOrBlank()) {
                return@withContext Result.failure(
                    IOException("尚未保存 GitHub Token")
                )
            }

            try {
                val request = createRequest(token)

                client.newCall(request).execute().use { response ->

                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IOException(
                                httpErrorMessage(
                                    response.code,
                                    response.header("X-RateLimit-Remaining")
                                )
                            )
                        )
                    }

                    val json = readResponseJson(response)
                        ?: return@withContext Result.failure(
                            IOException("GitHub 返回的数据格式异常")
                        )

                    if (!isCookieFile(json)) {
                        return@withContext Result.failure(
                            IOException("未找到有效的 cookies.txt 文件")
                        )
                    }

                    val expectedSize = json.optLong("size", -1L)

                    if (
                        expectedSize <= 0L ||
                        expectedSize > MAX_COOKIE_SIZE
                    ) {
                        return@withContext Result.failure(
                            IOException(
                                "Cookie 文件为空、大小无效或超过 1 MiB 限制"
                            )
                        )
                    }

                    if (json.optString("encoding") != "base64") {
                        return@withContext Result.failure(
                            IOException("GitHub 返回了不支持的文件编码")
                        )
                    }

                    val content = json.optString("content")

                    if (content.isBlank()) {
                        return@withContext Result.failure(
                            IOException("Cookie 文件内容为空")
                        )
                    }

                    val decoded = try {
                        Base64.decode(
                            content,
                            Base64.DEFAULT
                        )
                    } catch (error: IllegalArgumentException) {
                        return@withContext Result.failure(
                            IOException("Cookie 文件 Base64 解码失败")
                        )
                    }

                    if (decoded.size.toLong() != expectedSize) {
                        return@withContext Result.failure(
                            IOException("Cookie 文件大小校验失败")
                        )
                    }

                    if (!cookieStorage.isValidNetscapeCookieFile(decoded)) {
                        return@withContext Result.failure(
                            IOException("Cookie 文件不是有效的 Netscape 格式")
                        )
                    }

                    Result.success(decoded)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(
                    IOException("Cookie 下载失败，请检查网络和仓库权限")
                )
            }
        }

    /**
     * Downloads, validates and securely saves cookies.txt.
     *
     * Returns the saved file size in bytes.
     * Existing cookies are preserved if download or validation fails.
     */
    suspend fun downloadAndSaveCookies(): Result<Int> =
        withContext(Dispatchers.IO) {

            val downloadResult = downloadCookies()

            val bytes = downloadResult.getOrElse { error ->
                return@withContext Result.failure(error)
            }

            try {
                cookieStorage.saveCookies(bytes)

                Result.success(bytes.size)
            } catch (error: CancellationException) {
                throw error
            } catch (error: IOException) {
                Result.failure(
                    IOException(
                        error.message ?: "Cookie 文件保存失败"
                    )
                )
            } catch (error: GeneralSecurityException) {
                Result.failure(
                    IOException("Cookie 加密保存失败")
                )
            } catch (error: Exception) {
                Result.failure(
                    IOException("Cookie 保存过程中发生异常")
                )
            }
        }

    /**
     * Reads the locally encrypted Cookie file.
     */
    suspend fun readSavedCookies(): Result<ByteArray?> =
        withContext(Dispatchers.IO) {
            try {
                Result.success(cookieStorage.readCookies())
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(
                    IOException("本地 Cookie 读取或解密失败")
                )
            }
        }

    /**
     * Deletes locally saved cookies.
     */
    suspend fun deleteSavedCookies(): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                cookieStorage.deleteCookies()
                Result.success(Unit)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(
                    IOException("Cookie 删除失败")
                )
            }
        }

    private fun readStoredToken(): String? {
        return try {
            tokenStorage.readToken()
        } catch (error: Exception) {
            null
        }
    }

    private fun createRequest(token: String): Request {
        return Request.Builder()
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
    }

    private fun readResponseJson(
        response: okhttp3.Response
    ): JSONObject? {

        val body = response.body ?: return null

        if (body.contentLength() > MAX_RESPONSE_SIZE) {
            throw IOException("GitHub 响应内容超过安全限制")
        }

        val source = body.source()

        source.request(MAX_RESPONSE_SIZE + 1L)

        if (source.buffer.size > MAX_RESPONSE_SIZE) {
            throw IOException("GitHub 响应内容超过安全限制")
        }

        val text = source.readUtf8()

        if (text.isBlank()) {
            return null
        }

        return try {
            JSONObject(text)
        } catch (error: Exception) {
            null
        }
    }

    private fun isCookieFile(json: JSONObject): Boolean {
        return json.optString("path") == "cookies.txt" &&
            json.optString("type") == "file"
    }

    private fun httpErrorMessage(
        code: Int,
        remaining: String?
    ): String {
        return when (code) {

            401 -> "Token 无效或已过期，请检查 Token"

            403 -> {
                if (remaining == "0") {
                    "GitHub API 请求次数已达到限制，请稍后重试"
                } else {
                    "GitHub 拒绝访问，请检查 Token 的仓库选择和 Contents 读取权限"
                }
            }

            404 -> "仓库或 cookies.txt 不存在，或 Token 无权访问"

            429 -> "GitHub 请求过于频繁，请稍后重试"

            in 500..599 ->
                "GitHub 服务器暂时不可用，请稍后重试"

            else -> "GitHub 请求失败，HTTP $code"
        }
    }

    companion object {

        private const val API_URL =
            "https://api.github.com/repos/FAKE-LIE/VideoGrabber-Cookies/contents/cookies.txt"

        private const val MAX_COOKIE_SIZE =
            1024L * 1024L

        private const val MAX_RESPONSE_SIZE =
            2L * 1024L * 1024L
    }
}
