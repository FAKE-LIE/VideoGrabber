package com.videograbber.app.data.update

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppUpdateIntegrityTest {

    private val abcSha256 =
        "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"

    @Test
    fun acceptsMatchingSizeAndDigest() {
        assertNull(
            AppUpdateIntegrity.verifyBytes(
                bytes = "abc".toByteArray(),
                expectedSize = 3L,
                digestSha256 = abcSha256
            )
        )
        assertNull(
            AppUpdateIntegrity.verifyBytes(
                bytes = "abc".toByteArray(),
                expectedSize = 3L,
                digestSha256 = null
            )
        )
    }

    @Test
    fun rejectsSizeAndDigestMismatch() {
        assertEquals(
            AppUpdateError.SIZE_MISMATCH,
            AppUpdateIntegrity.verifyBytes("abcd".toByteArray(), 3L, abcSha256)
        )
        assertEquals(
            AppUpdateError.DIGEST_MISMATCH,
            AppUpdateIntegrity.verifyBytes("abd".toByteArray(), 3L, abcSha256)
        )
    }

    @Test
    fun verifiesDownloadedFile() {
        val file = File.createTempFile("update-integrity-", ".apk")
        try {
            file.writeBytes("abc".toByteArray())
            assertNull(AppUpdateIntegrity.verifyFile(file, 3L, abcSha256))
            assertEquals(
                AppUpdateError.DIGEST_MISMATCH,
                AppUpdateIntegrity.verifyFile(file, 3L, "0".repeat(64))
            )
            assertEquals(
                AppUpdateError.SIZE_MISMATCH,
                AppUpdateIntegrity.verifyFile(file, 4L, abcSha256)
            )
        } finally {
            file.delete()
        }
    }
}
