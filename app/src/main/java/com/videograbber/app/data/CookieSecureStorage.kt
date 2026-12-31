
package com.videograbber.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class CookieSecureStorage(context: Context) {

    private val cookieFile = File(
        context.applicationContext.noBackupFilesDir,
        COOKIE_FILE_NAME
    )

    private val tempFile = File(
        context.applicationContext.noBackupFilesDir,
        TEMP_FILE_NAME
    )

    private val backupFile = File(
        context.applicationContext.noBackupFilesDir,
        BACKUP_FILE_NAME
    )

    /**
     * Encrypts and saves validated Netscape cookies.
     */
    @Synchronized
    @Throws(IOException::class, GeneralSecurityException::class)
    fun saveCookies(bytes: ByteArray) {

        recoverFiles()

        if (
            bytes.isEmpty() ||
            bytes.size > MAX_COOKIE_SIZE
        ) {
            throw IOException("Invalid Cookie file size")
        }

        if (!isValidNetscapeCookieFile(bytes)) {
            throw IOException("Invalid Netscape Cookie format")
        }

        val cipher = Cipher.getInstance(TRANSFORMATION)

        cipher.init(
            Cipher.ENCRYPT_MODE,
            getOrCreateKey()
        )

        val iv = cipher.iv
        val encrypted = cipher.doFinal(bytes)

        if (
            iv.size != GCM_IV_LENGTH ||
            encrypted.size < GCM_TAG_LENGTH / 8 ||
            encrypted.size > MAX_ENCRYPTED_SIZE
        ) {
            throw GeneralSecurityException(
                "Invalid encryption parameters"
            )
        }

        val output = ByteArrayOutputStream()

        DataOutputStream(output).use { data ->
            data.writeInt(FILE_VERSION)
            data.writeInt(iv.size)
            data.write(iv)
            data.writeInt(encrypted.size)
            data.write(encrypted)
        }

        writeAtomically(output.toByteArray())
    }

    /**
     * Reads and decrypts saved cookies.
     */
    @Synchronized
    @Throws(IOException::class, GeneralSecurityException::class)
    fun readCookies(): ByteArray? {

        recoverFiles()

        if (!cookieFile.exists()) {
            return null
        }

        if (!cookieFile.isFile) {
            throw IOException("Cookie storage is not a file")
        }

        return decryptFile(cookieFile)
    }

    /**
     * Deletes Cookie files before deleting the encryption key.
     */
    @Synchronized
    @Throws(IOException::class, GeneralSecurityException::class)
    fun deleteCookies() {

        val files = listOf(
            cookieFile,
            tempFile,
            backupFile
        )

        for (file in files) {
            if (file.exists() && !file.delete()) {
                throw IOException(
                    "Unable to delete Cookie storage"
                )
            }
        }

        val keyStore = getKeyStore()

        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS)
        }
    }

    /**
     * Returns true only when encrypted cookies can be decrypted
     * and their plaintext format is valid.
     */
    @Synchronized
    fun hasCookies(): Boolean {

        return try {
            recoverFiles()

            if (!cookieFile.exists()) {
                false
            } else {
                val plaintext = decryptFile(cookieFile)
                plaintext.fill(0)
                true
            }
        } catch (error: Exception) {
            false
        }
    }

    /**
     * Validates Netscape Cookie format.
     *
     * Supports:
     * - Ordinary comments.
     * - #HttpOnly_ records.
     * - Empty Cookie values.
     */
    fun isValidNetscapeCookieFile(bytes: ByteArray): Boolean {

        if (
            bytes.isEmpty() ||
            bytes.size > MAX_COOKIE_SIZE
        ) {
            return false
        }

        val text = try {
            StandardCharsets.UTF_8
                .newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        } catch (error: Exception) {
            return false
        }

        var count = 0

        for (rawLine in text.split('\n')) {

            var line = rawLine.removeSuffix("\r")

            if (line.isBlank()) {
                continue
            }

            if (line.startsWith(HTTP_ONLY_PREFIX)) {
                line = line.removePrefix(HTTP_ONLY_PREFIX)
            } else if (line.startsWith("#")) {
                continue
            }

            val fields = parseCookieLine(line)
                ?: return false

            val domain = fields[0]
            val includeSubdomains = fields[1]
            val path = fields[2]
            val secure = fields[3]
            val expiry = fields[4]
            val name = fields[5]

            if (domain.isBlank()) {
                return false
            }

            if (
                includeSubdomains != "TRUE" &&
                includeSubdomains != "FALSE"
            ) {
                return false
            }

            if (!path.startsWith("/")) {
                return false
            }

            if (
                secure != "TRUE" &&
                secure != "FALSE"
            ) {
                return false
            }

            if (expiry.toLongOrNull() == null) {
                return false
            }

            if (name.isBlank()) {
                return false
            }

            // fields[6] may legitimately be empty.
            count++
        }

        return count > 0
    }

    /**
     * Splits exactly seven fields without dropping
     * an empty seventh field.
     */
    private fun parseCookieLine(line: String): List<String>? {

        val fields = ArrayList<String>(7)
        var start = 0

        repeat(6) {

            val separator = line.indexOf('\t', start)

            if (separator < 0) {
                return null
            }

            fields.add(line.substring(start, separator))
            start = separator + 1
        }

        // The remaining text is field seven.
        // An empty string is explicitly allowed.
        val value = line.substring(start)

        if (value.contains('\t')) {
            return null
        }

        fields.add(value)

        return fields
    }

    /**
     * Recovers interrupted file replacement.
     */
    private fun recoverFiles() {

        // Temporary files are never treated as committed data.
        if (tempFile.exists() && !tempFile.delete()) {
            throw IOException(
                "Unable to clean temporary Cookie file"
            )
        }

        if (!backupFile.exists()) {

            if (cookieFile.exists() &&
                !isEncryptedFileUsable(cookieFile)
            ) {
                throw GeneralSecurityException(
                    "Cookie storage is invalid"
                )
            }

            return
        }

        val primaryValid = isEncryptedFileUsable(cookieFile)
        val backupValid = isEncryptedFileUsable(backupFile)

        // A verified primary represents the committed version.
        if (primaryValid) {

            // A stale backup is harmless if cleanup fails.
            backupFile.delete()

            return
        }

        // Never destroy the only remaining backup.
        if (!backupValid) {
            throw GeneralSecurityException(
                "Cookie storage and backup are invalid"
            )
        }

        if (cookieFile.exists() && !cookieFile.delete()) {
            throw IOException(
                "Unable to remove invalid Cookie storage"
            )
        }

        if (!backupFile.renameTo(cookieFile)) {
            throw IOException(
                "Unable to restore Cookie backup"
            )
        }

        if (!isEncryptedFileUsable(cookieFile)) {
            throw GeneralSecurityException(
                "Restored Cookie verification failed"
            )
        }
    }

    /**
     * Writes encrypted data with rollback support.
     */
    private fun writeAtomically(bytes: ByteArray) {

        try {

            if (backupFile.exists()) {

                if (!backupFile.delete()) {
                    throw IOException(
                        "Unable to clean previous Cookie backup"
                    )
                }
            }

            FileOutputStream(tempFile).use { output ->
                output.write(bytes)
                output.fd.sync()
            }

            // Verify temporary encrypted file before replacement.
            if (!isEncryptedFileUsable(tempFile)) {
                throw GeneralSecurityException(
                    "Temporary Cookie verification failed"
                )
            }

            val hadOldFile = cookieFile.exists()

            if (hadOldFile) {

                if (!cookieFile.renameTo(backupFile)) {
                    throw IOException(
                        "Unable to preserve old Cookie file"
                    )
                }
            }

            if (!tempFile.renameTo(cookieFile)) {

                if (hadOldFile && backupFile.exists()) {

                    if (!backupFile.renameTo(cookieFile)) {
                        throw IOException(
                            "Replacement failed and rollback failed"
                        )
                    }
                }

                throw IOException(
                    "Unable to replace Cookie file"
                )
            }

            // Verify committed file.
            if (!isEncryptedFileUsable(cookieFile)) {

                if (cookieFile.exists() && !cookieFile.delete()) {
                    throw IOException(
                        "Unable to remove invalid new Cookie file"
                    )
                }

                if (hadOldFile && backupFile.exists()) {

                    if (!backupFile.renameTo(cookieFile)) {
                        throw IOException(
                            "Unable to restore previous Cookie file"
                        )
                    }
                }

                throw GeneralSecurityException(
                    "Committed Cookie verification failed"
                )
            }

            // At this point the new primary file is verified.
            // A leftover backup can be cleaned on the next operation.
            if (backupFile.exists()) {
                backupFile.delete()
            }

        } finally {

            // Never use temporary files as valid Cookie storage.
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    /**
     * Tests whether an encrypted file is usable.
     */
    private fun isEncryptedFileUsable(file: File): Boolean {

        return try {

            if (!file.exists() || !file.isFile) {
                return false
            }

            val plaintext = decryptFile(file)

            plaintext.fill(0)

            true

        } catch (error: Exception) {
            false
        }
    }

    /**
     * Decrypts and validates encrypted Cookie storage.
     */
    private fun decryptFile(file: File): ByteArray {

        val length = file.length()

        if (
            length < MIN_FILE_SIZE ||
            length > MAX_ENCRYPTED_FILE_SIZE
        ) {
            throw GeneralSecurityException(
                "Invalid encrypted file size"
            )
        }

        val fileBytes = file.readBytes()

        if (fileBytes.size.toLong() != length) {
            throw IOException(
                "Cookie storage changed during reading"
            )
        }

        val input = DataInputStream(
            ByteArrayInputStream(fileBytes)
        )

        val version = input.readInt()

        if (version != FILE_VERSION) {
            throw GeneralSecurityException(
                "Unsupported Cookie file version"
            )
        }

        val ivLength = input.readInt()

        if (ivLength != GCM_IV_LENGTH) {
            throw GeneralSecurityException(
                "Invalid GCM IV length"
            )
        }

        val iv = ByteArray(ivLength)
        input.readFully(iv)

        val encryptedLength = input.readInt()

        if (
            encryptedLength < GCM_TAG_LENGTH / 8 ||
            encryptedLength > MAX_ENCRYPTED_SIZE ||
            encryptedLength != input.available()
        ) {
            throw GeneralSecurityException(
                "Invalid encrypted content length"
            )
        }

        val encrypted = ByteArray(encryptedLength)
        input.readFully(encrypted)

        if (input.available() != 0) {
            throw GeneralSecurityException(
                "Unexpected encrypted data"
            )
        }

        val cipher = Cipher.getInstance(TRANSFORMATION)

        cipher.init(
            Cipher.DECRYPT_MODE,
            getExistingKey(),
            GCMParameterSpec(GCM_TAG_LENGTH, iv)
        )

        val decrypted = try {
            cipher.doFinal(encrypted)
        } catch (error: AEADBadTagException) {
            throw GeneralSecurityException(
                "Cookie authentication failed",
                error
            )
        }

        if (
            decrypted.isEmpty() ||
            decrypted.size > MAX_COOKIE_SIZE ||
            !isValidNetscapeCookieFile(decrypted)
        ) {
            decrypted.fill(0)

            throw GeneralSecurityException(
                "Decrypted Cookie data is invalid"
            )
        }

        return decrypted
    }

    /**
     * Retrieves or creates the AES-256 key.
     */
    private fun getOrCreateKey(): SecretKey {

        val keyStore = getKeyStore()

        if (keyStore.containsAlias(KEY_ALIAS)) {

            val key = keyStore.getKey(KEY_ALIAS, null)

            return key as? SecretKey
                ?: throw GeneralSecurityException(
                    "Invalid Cookie encryption key"
                )
        }

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEY_STORE
        )

        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or
                KeyProperties.PURPOSE_DECRYPT
        )
            .setKeySize(KEY_SIZE)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(
                KeyProperties.ENCRYPTION_PADDING_NONE
            )
            .setRandomizedEncryptionRequired(true)
            .setUserAuthenticationRequired(false)
            .build()

        generator.init(spec)

        return generator.generateKey()
    }

    /**
     * Does not silently create a new key when decrypting.
     */
    private fun getExistingKey(): SecretKey {

        return getKeyStore().getKey(
            KEY_ALIAS,
            null
        ) as? SecretKey
            ?: throw GeneralSecurityException(
                "Cookie encryption key not found"
            )
    }

    private fun getKeyStore(): KeyStore {

        return KeyStore.getInstance(ANDROID_KEY_STORE).apply {
            load(null)
        }
    }

    companion object {

        private const val ANDROID_KEY_STORE =
            "AndroidKeyStore"

        private const val KEY_ALIAS =
            "videograbber_cookie_encryption_key"

        private const val COOKIE_FILE_NAME =
            "github_cookies.enc"

        private const val TEMP_FILE_NAME =
            "github_cookies.tmp"

        private const val BACKUP_FILE_NAME =
            "github_cookies.bak"

        private const val TRANSFORMATION =
            "AES/GCM/NoPadding"

        private const val HTTP_ONLY_PREFIX =
            "#HttpOnly_"

        private const val KEY_SIZE = 256

        private const val GCM_TAG_LENGTH = 128

        private const val GCM_IV_LENGTH = 12

        private const val FILE_VERSION = 1

        private const val MAX_COOKIE_SIZE =
            1024 * 1024

        private const val MAX_ENCRYPTED_SIZE =
            MAX_COOKIE_SIZE + GCM_TAG_LENGTH / 8

        private const val MIN_FILE_SIZE = 40L

        private const val MAX_ENCRYPTED_FILE_SIZE =
            (24 + MAX_ENCRYPTED_SIZE).toLong()
    }
}
