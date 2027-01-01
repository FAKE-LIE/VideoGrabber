package com.videograbber.app.data.update

import java.io.File
import java.security.MessageDigest

object AppUpdateIntegrity {
    fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }

    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun verifyBytes(
        bytes: ByteArray,
        expectedSize: Long,
        digestSha256: String?
    ): AppUpdateError? {
        if (bytes.size.toLong() != expectedSize) return AppUpdateError.SIZE_MISMATCH
        if (digestSha256 != null && sha256(bytes) != digestSha256) {
            return AppUpdateError.DIGEST_MISMATCH
        }
        return null
    }

    fun verifyFile(
        file: File,
        expectedSize: Long,
        digestSha256: String?
    ): AppUpdateError? {
        if (!file.isFile || file.length() != expectedSize) return AppUpdateError.SIZE_MISMATCH
        if (digestSha256 != null && sha256(file) != digestSha256) {
            return AppUpdateError.DIGEST_MISMATCH
        }
        return null
    }
}
