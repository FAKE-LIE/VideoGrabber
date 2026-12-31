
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
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypted storage for Netscape cookies.txt.
 *
 * Cookie data is encrypted with AES-256-GCM.
 * The encryption key is protected by Android Keystore.
 * Files are stored in noBackupFilesDir.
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
     * Validates and encrypts a Netscape cookies.txt file.
     *
     * Empty files are rejected so an accidental empty download
     * cannot overwrite previously saved cookies.
     */
    @Synchronized
    @Throws(IOException::class, GeneralSecurityException::class)
    fun saveCookies(bytes: ByteArray) {

        if (bytes.isEmpty()) {
            throw IOException("Cookie file is empty")
        }

        if (bytes.size > MAX_COOKIE_SIZE) {
            throw IOException("Cookie file exceeds the size limit")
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

        if (iv.size != GCM_IV_LENGTH) {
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
     * Reads and decrypts the saved Cookie file.
     */
    @Synchronized
    @Throws(IOException::class, GeneralSecurityException::class)
    fun readCookies(): ByteArray? {

        if (!cookieFile.exists()) {
            return null
        }

        val fileLength = cookieFile.length()

        if (
            fileLength < MIN_FILE_SIZE ||
            fileLength > MAX_ENCRYPTED_FILE_SIZE
        ) {
            throw GeneralSecurityException(
                "Invalid encrypted Cookie file size"
            )
        }

        val input = DataInputStream(
            ByteArrayInputStream(cookieFile.readBytes())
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
                "Invalid Cookie file format"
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

        val cipher = Cipher.getInstance(TRANSFORMATION)

        cipher.init(
            Cipher.DECRYPT_MODE,
            getExistingKey(),
            GCMParameterSpec(GCM_TAG_LENGTH, iv)
        )

        val decrypted = cipher.doFinal(encrypted)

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
     * Deletes encrypted Cookie data and its encryption key.
     */
    @Synchronized
    @Throws(IOException::class, GeneralSecurityException::class)
    fun deleteCookies() {

        listOf(cookieFile, tempFile, backupFile).forEach { file ->
            if (file.exists() && !file.delete()) {
                throw IOException("Unable to delete Cookie file")
            }
        }

        val keyStore = getKeyStore()

        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS)
        }
    }

    @Synchronized
    fun hasCookies(): Boolean {
        return cookieFile.exists() &&
            cookieFile.isFile &&
            cookieFile.length() in MIN_FILE_SIZE..MAX_ENCRYPTED_FILE_SIZE
    }

    /**
     * Validates the Netscape HTTP Cookie File format.
     *
     * Each cookie record must contain seven tab-separated fields.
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

            val line = rawLine.trimEnd('\r')

            if (line.isBlank()) {
                continue
            }

            if (line.startsWith("#")) {
                continue
            }

            val fields = line.split('\t')

            if (fields.size != 7) {
                return false
            }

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

            validCookieCount++
        }

        return validCookieCount > 0
    }

    /**
     * Writes a new encrypted file and preserves the old file
     * until the replacement has succeeded.
     */
    private fun writeAtomically(bytes: ByteArray) {

        try {
            FileOutputStream(tempFile).use { output ->
                output.write(bytes)
                output.fd.sync()
            }

            if (backupFile.exists() && !backupFile.delete()) {
                throw IOException("Unable to clear old backup file")
            }

            val hadOldFile = cookieFile.exists()

            if (hadOldFile && !cookieFile.renameTo(backupFile)) {
                throw IOException("Unable to preserve old Cookie file")
            }

            if (!tempFile.renameTo(cookieFile)) {

                if (
                    hadOldFile &&
                    backupFile.exists() &&
                    !backupFile.renameTo(cookieFile)
                ) {
                    throw IOException(
                        "Replacement failed and old Cookie recovery failed"
                    )
                }

                throw IOException("Unable to save encrypted Cookie file")
            }

            if (backupFile.exists() && !backupFile.delete()) {
                // The new encrypted file is already valid.
                // A leftover encrypted backup is not plaintext.
            }

        } finally {
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    private fun getOrCreateKey(): SecretKey {

        val keyStore = getKeyStore()

        val existing = keyStore.getKey(KEY_ALIAS, null)

        if (existing is SecretKey) {
            return existing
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
