package com.videograbber.app.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * The donation QR image is shipped as an unmodified PNG asset. Both displaying
 * and saving must use its original bytes; never re-encode it through Bitmap.
 */
object DonationImageStore {
    const val ASSET_NAME = "donate_qr.png"
    const val DISPLAY_NAME = "VideoGrabber-donate-qr.png"
    private const val SAVE_FOLDER = "原视频助手"

    fun loadOriginalBytes(context: Context): ByteArray =
        context.assets.open(ASSET_NAME).use { it.readBytes() }

    fun saveOriginalToGallery(context: Context): Uri {
        val bytes = loadOriginalBytes(context)
        return savePngBytes(context, bytes, DISPLAY_NAME)
    }

    internal fun savePngBytes(
        context: Context,
        bytes: ByteArray,
        displayName: String,
    ): Uri {
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/$SAVE_FOLDER",
                )
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = appContext.contentResolver
            val uri = resolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                values,
            ) ?: throw IOException("Unable to create donation image")

            try {
                resolver.openOutputStream(uri)?.use { output ->
                    output.write(bytes)
                } ?: throw IOException("Unable to open donation image output")
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                if (resolver.update(uri, values, null, null) <= 0) {
                    throw IOException("Unable to finish donation image")
                }
                return uri
            } catch (error: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                throw error
            }
        }

        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            SAVE_FOLDER,
        ).apply { mkdirs() }
        var dest = File(dir, displayName)
        var counter = 1
        while (dest.exists()) {
            val base = displayName.substringBeforeLast(".")
            val ext = displayName.substringAfterLast(".", "png")
            dest = File(dir, "${base}_$counter.$ext")
            counter++
        }
        try {
            FileOutputStream(dest).use { output ->
                output.write(bytes)
            }
        } catch (error: Exception) {
            dest.delete()
            throw error
        }
        MediaScannerConnection.scanFile(
            appContext,
            arrayOf(dest.absolutePath),
            arrayOf("image/png"),
            null,
        )
        return FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            dest,
        )
    }
}
