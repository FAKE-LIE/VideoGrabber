package com.videograbber.app.data

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.io.ByteArrayOutputStream
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class DonationImageStoreTest {

    @Test
    fun assetIsTheUnmodifiedOriginalPng() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bytes = DonationImageStore.loadOriginalBytes(context)

        assertEquals(1110, java.nio.ByteBuffer.wrap(bytes, 16, 4).int)
        assertEquals(1110, java.nio.ByteBuffer.wrap(bytes, 20, 4).int)
        assertEquals(
            "27a1c19b608a7ab5ae2c7518d2c656fef9117c78b68070b18876c7328e02742b",
            sha256(bytes),
        )
        assertTrue(bytes.size == 171_574)
    }

    @Test
    fun saveToGalleryWritesOriginalBytesAsPng() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = context.contentResolver
        val shadow = shadowOf(resolver)
        val expectedUri = Uri.parse("content://media/external/images/media/1")
        val output = ByteArrayOutputStream()
        shadow.setNextDatabaseIdForInserts(0)
        shadow.registerOutputStream(expectedUri, output)

        val returnedUri = DonationImageStore.saveOriginalToGallery(context)
        val original = DonationImageStore.loadOriginalBytes(context)

        assertEquals(expectedUri, returnedUri)
        assertArrayEquals(original, output.toByteArray())
        val values = shadow.insertStatements.last().contentValues
        assertEquals(
            "VideoGrabber-donate-qr.png",
            values.getAsString(MediaStore.MediaColumns.DISPLAY_NAME),
        )
        assertEquals("image/png", values.getAsString(MediaStore.MediaColumns.MIME_TYPE))
        assertEquals(
            "Pictures/原视频助手",
            values.getAsString(MediaStore.MediaColumns.RELATIVE_PATH),
        )
        assertTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
}
