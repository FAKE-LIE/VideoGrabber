
package com.videograbber.app.data

import android.content.Context
import android.util.Base64
import com.videograbber.app.R
import com.videograbber.app.i18n.LocalizedException
import com.videograbber.app.i18n.UiText
import com.videograbber.app.i18n.text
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
    val message: UiText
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
                    text(R.string.cookie_err_token_missing)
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
                            text(R.string.cookie_err_github_format)
                        )

                    if (!isCookieFile(json)) {
                        return@withContext GitHubConnectionResult(
                            false,
                            text(R.string.cookie_err_cookie_file_not_found)
                        )
                    }

                    GitHubConnectionResult(
                        true,
                        text(R.string.cookie_err_private_connected)
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: LocalizedException) {
                GitHubConnectionResult(
                    false,
                    error.uiText
                )
            } catch (error: Exception) {
                GitHubConnectionResult(
                    false,
                    text(R.string.cookie_err_connection_failed)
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
                    LocalizedException(text(R.string.cookie_err_token_decrypt_failed))
                )
            } catch (error: IOException) {
                return@withContext Result.failure(
                    LocalizedException(text(R.string.cookie_err_token_read_failed))
                )
            }

            if (token.isNullOrBlank()) {
                return@withContext Result.failure(
                    LocalizedException(text(R.string.cookie_err_token_not_saved))
                )
            }

            try {
                val request = createRequest(token)

                client.newCall(request).execute().use { response ->

                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            LocalizedException(
                                httpErrorMessage(
                                    response.code,
                                    response.header("X-RateLimit-Remaining")
                                )
                            )
                        )
                    }

                    val json = readResponseJson(response)
                        ?: return@withContext Result.failure(
                            LocalizedException(text(R.string.cookie_err_github_format))
                        )

                    if (!isCookieFile(json)) {
                        return@withContext Result.failure(
                            LocalizedException(text(R.string.cookie_err_local_file_not_found))
                        )
                    }

                    val expectedSize = json.optLong("size", -1L)

                    if (
                        expectedSize <= 0L ||
                        expectedSize > MAX_COOKIE_SIZE
                    ) {
                        return@withContext Result.failure(
                            LocalizedException(text(R.string.cookie_err_file_invalid_size))
                        )
                    }

                    if (json.optString("encoding") != "base64") {
                        return@withContext Result.failure(
                            LocalizedException(text(R.string.cookie_err_unsupported_encoding))
                        )
                    }

                    val content = json.optString("content")

                    if (content.isBlank()) {
                        return@withContext Result.failure(
                            LocalizedException(text(R.string.cookie_err_file_empty))
                        )
                    }

                    val decoded = try {
                        Base64.decode(
                            content,
                            Base64.DEFAULT
                        )
                    } catch (error: IllegalArgumentException) {
                        return@withContext Result.failure(
                            LocalizedException(text(R.string.cookie_err_base64))
                        )
                    }

                    if (decoded.size.toLong() != expectedSize) {
                        return@withContext Result.failure(
                            LocalizedException(text(R.string.cookie_err_size_mismatch))
                        )
                    }

                    if (!cookieStorage.isValidNetscapeCookieFile(decoded)) {
                        return@withContext Result.failure(
                            LocalizedException(text(R.string.cookie_err_not_netscape))
                        )
                    }

                    Result.success(decoded)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: LocalizedException) {
                Result.failure(error)
            } catch (error: Exception) {
                Result.failure(
                    LocalizedException(text(R.string.cookie_err_download_failed))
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
                    LocalizedException(
                        error.message?.let { UiText.Raw(it) }
                            ?: text(R.string.cookie_err_file_save_failed)
                    )
                )
            } catch (error: GeneralSecurityException) {
                Result.failure(
                    LocalizedException(text(R.string.cookie_err_encrypt_save_failed))
                )
            } catch (error: Exception) {
                Result.failure(
                    LocalizedException(text(R.string.cookie_err_save_exception))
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
                    LocalizedException(text(R.string.cookie_err_local_read_decrypt))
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
                    LocalizedException(text(R.string.cookie_err_delete_failed))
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
            throw LocalizedException(text(R.string.cookie_err_response_too_large))
        }

        val source = body.source()

        source.request(MAX_RESPONSE_SIZE + 1L)

        if (source.buffer.size > MAX_RESPONSE_SIZE) {
            throw LocalizedException(text(R.string.cookie_err_response_too_large))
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
    ): UiText {
        return when (code) {

            401 -> text(R.string.cookie_err_token_invalid)

            403 -> {
                if (remaining == "0") {
                    text(R.string.cookie_err_api_rate_limit)
                } else {
                    text(R.string.cookie_err_forbidden)
                }
            }

            404 -> text(R.string.cookie_err_not_found)

            429 -> text(R.string.cookie_err_too_many_requests)

            in 500..599 ->
                text(R.string.cookie_err_server_unavailable)

            else -> text(R.string.cookie_err_http_code, code)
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
