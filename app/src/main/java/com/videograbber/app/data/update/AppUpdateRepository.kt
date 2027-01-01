package com.videograbber.app.data.update

import android.content.Context
import com.videograbber.app.BuildConfig
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONException
import org.json.JSONObject

class AppUpdateRepository(context: Context) {
    private val appContext = context.applicationContext

    private val client = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun releaseApiUrlForDisplay(): String {
        return AppUpdateSource.resolve(
            debugBuild = BuildConfig.DEBUG,
            testSourceUrl = BuildConfig.UPDATE_TEST_SOURCE_URL
        )
    }

    suspend fun check(): AppUpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val releaseBytes = fetchBytes(releaseApiUrl(), MAX_RELEASE_BYTES, API_ACCEPT)
            val releaseJson = JSONObject(String(releaseBytes, Charsets.UTF_8))
            if (releaseJson.optBoolean("draft") || releaseJson.optBoolean("prerelease")) {
                return@withContext AppUpdateCheckResult.Failed(AppUpdateError.NO_RELEASE)
            }

            val assets = parseAssets(releaseJson)
            val metadataAssets = assets.filter { it.name == "update-metadata.json" }
            if (metadataAssets.isEmpty()) {
                return@withContext AppUpdateCheckResult.MetadataMissing
            }
            if (metadataAssets.size != 1) {
                return@withContext AppUpdateCheckResult.Failed(AppUpdateError.INVALID_METADATA)
            }
            val metadataAsset = metadataAssets.single()
            val metadataBytes = fetchBytes(metadataAsset.downloadUrl, MAX_METADATA_BYTES, ASSET_ACCEPT)
            val metadataIntegrityError = AppUpdateIntegrity.verifyBytes(
                bytes = metadataBytes,
                expectedSize = metadataAsset.size,
                digestSha256 = metadataAsset.digestSha256
            )
            if (metadataIntegrityError != null) {
                return@withContext AppUpdateCheckResult.Failed(AppUpdateError.INVALID_METADATA)
            }

            val metadata = when (val parsed = AppUpdateMetadataParser.parse(metadataBytes)) {
                is AppUpdateMetadataParser.Result.Valid -> parsed.metadata
                is AppUpdateMetadataParser.Result.Failed ->
                    return@withContext AppUpdateCheckResult.Failed(parsed.error)
            }
            val release = AppUpdateRelease(
                versionCode = metadata.versionCode,
                versionName = metadata.versionName,
                releaseNotesZh = metadata.releaseNotesZh,
                releaseNotesEn = metadata.releaseNotesEn,
                htmlUrl = releaseJson.optString("html_url"),
                assets = assets
            )
            AppUpdateCheckResult.Valid(release)
        } catch (e: AppUpdateOperationException) {
            AppUpdateCheckResult.Failed(e.error)
        } catch (e: IOException) {
            AppUpdateCheckResult.Failed(AppUpdateError.NETWORK)
        } catch (e: JSONException) {
            AppUpdateCheckResult.Failed(AppUpdateError.INVALID_METADATA)
        } catch (e: IllegalArgumentException) {
            AppUpdateCheckResult.Failed(AppUpdateError.GENERIC)
        }
    }

    fun selectApkAsset(release: AppUpdateRelease): AppUpdateAsset? =
        AppUpdatePolicy.selectApkAsset(release, android.os.Build.SUPPORTED_ABIS.toList())

    suspend fun downloadApk(
        asset: AppUpdateAsset,
        destination: File,
        onProgress: (downloaded: Long, total: Long) -> Unit
    ): File = withContext(Dispatchers.IO) {
        if (asset.size <= 0L) {
            throw AppUpdateOperationException(AppUpdateError.SIZE_MISMATCH)
        }
        destination.parentFile?.mkdirs()
        val part = File(destination.parentFile, "${destination.name}.part")
        part.delete()
        destination.delete()
        try {
            open(httpsUrl(asset.downloadUrl), ASSET_ACCEPT).use { response ->
                val body = response.body ?: throw IOException("missing response body")
                val total = asset.size
                body.byteStream().use { input ->
                    FileOutputStream(part).use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var downloaded = 0L
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            downloaded += read
                            if (downloaded > total) {
                                throw AppUpdateOperationException(AppUpdateError.SIZE_MISMATCH)
                            }
                            output.write(buffer, 0, read)
                            onProgress(downloaded, total)
                        }
                    }
                }
            }
            AppUpdateIntegrity.verifyFile(
                file = part,
                expectedSize = asset.size,
                digestSha256 = asset.digestSha256
            )?.let { throw AppUpdateOperationException(it) }
            if (!part.renameTo(destination)) {
                part.copyTo(destination, overwrite = true)
                part.delete()
            }
            destination
        } catch (e: CancellationException) {
            part.delete()
            destination.delete()
            throw e
        } catch (e: AppUpdateOperationException) {
            part.delete()
            destination.delete()
            throw e
        } catch (e: IOException) {
            part.delete()
            destination.delete()
            throw AppUpdateOperationException(AppUpdateError.DOWNLOAD_FAILED)
        }
    }

    private fun releaseApiUrl(): String = releaseApiUrlForDisplay()

    private fun httpsUrl(raw: String): HttpUrl {
        val url = raw.trim().toHttpUrlOrNull()
            ?: throw AppUpdateOperationException(AppUpdateError.GENERIC)
        if (!url.isHttps) {
            throw AppUpdateOperationException(AppUpdateError.GENERIC)
        }
        return url
    }

    private fun fetchBytes(rawUrl: String, maxBytes: Int, accept: String): ByteArray {
        return open(httpsUrl(rawUrl), accept).use { response ->
            val body = response.body ?: throw IOException("missing response body")
            if (body.contentLength() > maxBytes) {
                throw AppUpdateOperationException(AppUpdateError.INVALID_METADATA)
            }
            val output = ByteArrayOutputStream()
            body.byteStream().use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > maxBytes) {
                        throw AppUpdateOperationException(AppUpdateError.INVALID_METADATA)
                    }
                    output.write(buffer, 0, read)
                }
            }
            output.toByteArray()
        }
    }

    private fun open(url: HttpUrl, accept: String): Response {
        if (!url.isHttps) {
            throw AppUpdateOperationException(AppUpdateError.GENERIC)
        }
        var current = url
        for (attempt in 0 until MAX_REDIRECTS + 1) {
            val request = Request.Builder()
                .url(current)
                .header("Accept", accept)
                .header("User-Agent", "VideoGrabber-Android/${BuildConfig.VERSION_NAME}")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .get()
                .build()
            val response = client.newCall(request).execute()
            if (response.isRedirect) {
                val location = response.header("Location")
                response.close()
                val next = location?.let { current.resolve(it) }
                    ?: throw AppUpdateOperationException(AppUpdateError.GENERIC)
                if (!next.isHttps) {
                    throw AppUpdateOperationException(AppUpdateError.GENERIC)
                }
                current = next
                continue
            }
            if (response.code == 404) {
                response.close()
                throw AppUpdateOperationException(AppUpdateError.NO_RELEASE)
            }
            if (response.code == 403 || response.code == 429) {
                response.close()
                throw AppUpdateOperationException(AppUpdateError.RATE_LIMITED)
            }
            if (!response.isSuccessful) {
                response.close()
                throw AppUpdateOperationException(AppUpdateError.GENERIC)
            }
            return response
        }
        throw AppUpdateOperationException(AppUpdateError.GENERIC)
    }

    private fun parseAssets(releaseJson: JSONObject): List<AppUpdateAsset> {
        val assetsJson = releaseJson.optJSONArray("assets") ?: return emptyList()
        val result = mutableListOf<AppUpdateAsset>()
        for (index in 0 until assetsJson.length()) {
            val assetJson = assetsJson.optJSONObject(index) ?: continue
            val name = assetJson.optString("name").takeIf { it.isNotBlank() } ?: continue
            val downloadUrl = assetJson.optString("browser_download_url")
                .takeIf { it.isNotBlank() } ?: continue
            val size = assetJson.optLong("size", -1L)
            if (size <= 0L) continue
            val rawDigest = assetJson.optString("digest").takeIf { it.isNotBlank() }
            val sha256 = if (rawDigest == null) {
                null
            } else {
                parsedSha256(rawDigest) ?: continue
            }
            val url = downloadUrl.toHttpUrlOrNull() ?: continue
            if (!url.isHttps) continue
            result += AppUpdateAsset(
                name = name,
                downloadUrl = downloadUrl,
                size = size,
                digestSha256 = sha256
            )
        }
        return result
    }

    private fun parsedSha256(raw: String): String? {
        if (!raw.startsWith("sha256:")) return null
        val value = raw.removePrefix("sha256:").lowercase()
        if (value.length != 64 || value.any { it !in "0123456789abcdef" }) return null
        return value
    }

    private companion object {
        const val API_ACCEPT = "application/vnd.github+json"
        const val ASSET_ACCEPT = "application/octet-stream"
        const val MAX_RELEASE_BYTES = 4 * 1024 * 1024
        const val MAX_METADATA_BYTES = 256 * 1024
        const val MAX_REDIRECTS = 5
    }
}
