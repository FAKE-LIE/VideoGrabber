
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

/**
 * Secure encrypted storage for Netscape cookies.txt.
 *
 * AES-256-GCM encryption.
 * Android Keystore protected key.
 * Files stored in noBackupFilesDir.
 *
 * Cookie plaintext is never logged or stored in preferences.
 */
class CookieSecureStorage(context: Context) {

    private val appContext = context.applicationContext

    private val cookieFile = File(
        appContext.noBackupFilesDir,
        COOKIE_FILE_NAME
    )

    private val tempFile = File(
        appContext.noBackupFilesDir,
        TEMP_FILE_NAME
    )

    private val backupFile = File(
        appContext.noBackupFilesDir,
        BACKUP_FILE_NAME
    )

    /**
     * Validates and encrypts Netscape cookies.txt.
     */
    @Synchronized
    @Throws(IOException::class, GeneralSecurityException::class)
    fun saveCookies(bytes: ByteArray) {

        recoverFiles()

        if (bytes.isEmpty() || bytes.size > MAX_COOKIE_SIZE) {
            throw IOException("Invalid Cookie file size")
        }

        if (!isValidNetscapeCookieFile(bytes)) {
            throw IOException("Invalid Netscape Cookie file format")
        }

        val cipher = Cipher.getInstance(TRANSFORMATION)

        cipher.init(
            Cipher.ENCRYPT_MODE,
            getOrCreateKey()
        )

        val encrypted = cipher.doFinal(bytes)
        val iv = cipher.iv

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
     * Deletes encrypted Cookie files first.
     * The Keystore key is deleted only after file cleanup succeeds.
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
                    "Unable to delete Cookie storage file"
                )
            }
        }

        val keyStore = getKeyStore()

        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS)
        }
    }

    /**
     * Checks whether a valid encrypted Cookie file exists.
     */
    @Synchronized
    fun hasCookies(): Boolean {

        return try {
            recoverFiles()

            if (!cookieFile.exists() || !cookieFile.isFile) {
                false
            } else {
                decryptFile(cookieFile)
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
     * - #HttpOnly_ cookie records.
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

        var validCookieCount = 0

        for (rawLine in text.split('\n')) {

            var line = rawLine.trimEnd('\r')

            if (line.isBlank()) {
                continue
            }

            // HttpOnly records are real Cookie records.
            if (line.startsWith(HTTP_ONLY_PREFIX)) {
                line = line.removePrefix(HTTP_ONLY_PREFIX)
            } else if (line.startsWith("#")) {
                continue
            }

            // Positive limit preserves an empty final field.
            // Limit 8 also detects unexpected additional fields.
            val fields = line.split('\t', limit = 8)

            if (fields.size != 7) {
                return false
            }

            val domain = fields[0]
            val includeSubdomains = fields[1]
            val path = fields[2]
            val secure = fields[3]
            val expiry = fields[4]
            val name = fields[5]
            val value = fields[6]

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

            // Empty value is valid in Netscape Cookie format.
            // Do not reject fields[6] when it is empty.
            @Suppress("UNUSED_VARIABLE")
            val validatedValue = value

            validCookieCount++
        }

        return validCookieCount > 0
    }

    /**
     * Recovers interrupted file replacement.
     *
     * Valid primary file:
     *     Keep primary and remove stale backup.
     *
     * Missing primary:
     *     Restore valid backup.
     *
     * Invalid primary:
     *     Restore valid backup when available.
     */
    private fun recoverFiles() {

        if (tempFile.exists() && !tempFile.delete()) {
            throw IOException(
                "Unable to clean temporary Cookie file"
            )
        }

        if (!backupFile.exists()) {
            return
        }

        val primaryValid = isEncryptedFileUsable(cookieFile)
        val backupValid = isEncryptedFileUsable(backupFile)

        if (primaryValid) {

            // Primary is already verified.
            // A leftover backup is no longer needed.
            if (!backupFile.delete()) {
                throw IOException(
                    "Unable to remove obsolete Cookie backup"
                )
            }

            return
        }

        if (!backupValid) {
            throw GeneralSecurityException(
                "Cookie storage and backup are invalid"
            )
        }

        // Backup is verified before replacing the primary.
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
                "Restored Cookie storage verification failed"
            )
        }
    }

    /**
     * Writes encrypted data using temporary and backup files.
     */
    private fun writeAtomically(bytes: ByteArray) {

        try {

            FileOutputStream(tempFile).use { output ->
                output.write(bytes)
                output.fd.sync()
            }

            if (backupFile.exists()) {
                throw IOException(
                    "Cookie backup must be recovered first"
                )
            }

            val hadOldFile = cookieFile.exists()

            if (hadOldFile && !cookieFile.renameTo(backupFile)) {
                throw IOException(
                    "Unable to preserve old Cookie file"
                )
            }

            if (!tempFile.renameTo(cookieFile)) {

                if (hadOldFile && backupFile.exists()) {
                    if (!backupFile.renameTo(cookieFile)) {
                        throw IOException(
                            "Replacement failed and recovery failed"
                        )
                    }
                }

                throw IOException(
                    "Unable to save encrypted Cookie file"
                )
            }

            // Verify the new encrypted file before accepting it.
            if (!isEncryptedFileUsable(cookieFile)) {

                if (cookieFile.exists() && !cookieFile.delete()) {
                    throw IOException(
                        "Unable to remove invalid replacement"
                    )
                }

                if (backupFile.exists()) {
                    if (!backupFile.renameTo(cookieFile)) {
                        throw IOException(
                            "New file invalid and old file recovery failed"
                        )
                    }
                }

                throw GeneralSecurityException(
                    "New Cookie file verification failed"
                )
            }

            // New file is verified.
            // Failure to remove backup does not invalidate the new file.
            if (backupFile.exists()) {
                backupFile.delete()
            }

        } finally {

            // A leftover temporary file is never used as the primary.
            // Failed cleanup will be retried during the next operation.
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    /**
     * Checks whether an encrypted file can be fully decrypted
     * and its plaintext passes Netscape validation.
     */
    private fun isEncryptedFileUsable(file: File): Boolean {

        return try {
            if (!file.exists() || !file.isFile) {
                false
            } else {
                decryptFile(file)
                true
            }
        } catch (error: Exception) {
            false
        }
    }

    /**
     * Reads, validates and decrypts an encrypted Cookie file.
     */
    private fun decryptFile(file: File): ByteArray {

        val fileLength = file.length()

        if (
            fileLength < MIN_FILE_SIZE ||
            fileLength > MAX_ENCRYPTED_FILE_SIZE
        ) {
            throw GeneralSecurityException(
                "Invalid encrypted Cookie file size"
            )
        }

        val fileBytes = file.readBytes()

        if (
            fileBytes.size.toLong() != fileLength ||
            fileBytes.size.toLong() > MAX_ENCRYPTED_FILE_SIZE
        ) {
            throw IOException(
                "Cookie storage file changed during reading"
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
                "Invalid Cookie IV length"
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
                "Invalid encrypted Cookie content"
            )
        }

        val encrypted = ByteArray(encryptedLength)
        input.readFully(encrypted)

        if (input.available() != 0) {
            throw GeneralSecurityException(
                "Unexpected encrypted Cookie data"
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
            decrypted.size > MAX_COOKIE_SIZE
        ) {
            throw GeneralSecurityException(
                "Invalid decrypted Cookie size"
            )
        }

        if (!isValidNetscapeCookieFile(decrypted)) {
            throw GeneralSecurityException(
                "Saved Cookie file format is invalid"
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

            val existing = keyStore.getKey(KEY_ALIAS, null)

            if (existing is SecretKey) {
                return existing
            }

            throw GeneralSecurityException(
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
     * Retrieves an existing encryption key.
     * Never silently creates a replacement during decryption.
     */
    private fun getExistingKey(): SecretKey {

        val keyStore = getKeyStore()

        return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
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
