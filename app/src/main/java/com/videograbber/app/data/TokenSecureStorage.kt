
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
import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Secure GitHub Token storage.
 *
 * AES-256-GCM encryption with Android Keystore.
 * Encrypted data is stored in noBackupFilesDir.
 *
 * Token plaintext is never stored in SharedPreferences or DataStore.
 * No Token or encryption key is written to logs.
 */
class TokenSecureStorage(context: Context) {

    private val appContext = context.applicationContext

    private val tokenFile = File(
        appContext.noBackupFilesDir,
        TOKEN_FILE_NAME
    )

    @Synchronized
    @Throws(GeneralSecurityException::class, IOException::class)
    fun saveToken(token: String) {
        val normalizedToken = token.trim()

        val tokenBytes = normalizedToken.toByteArray(
            StandardCharsets.UTF_8
        )

        require(tokenBytes.isNotEmpty()) {
            "Token cannot be empty"
        }

        require(tokenBytes.size <= MAX_TOKEN_SIZE) {
            "Token exceeds the maximum allowed size"
        }

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())

        val encrypted = cipher.doFinal(tokenBytes)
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

        writeEncryptedFile(output.toByteArray())
    }

    @Synchronized
    @Throws(GeneralSecurityException::class, IOException::class)
    fun readToken(): String? {
        if (!tokenFile.exists()) {
            return null
        }

        val fileLength = tokenFile.length()

        if (fileLength < MIN_FILE_SIZE ||
            fileLength > MAX_FILE_SIZE
        ) {
            throw GeneralSecurityException(
                "Invalid Token file size"
            )
        }

        val fileBytes = tokenFile.readBytes()

        val input = DataInputStream(
            ByteArrayInputStream(fileBytes)
        )

        val version = input.readInt()

        if (version != FILE_VERSION) {
            throw GeneralSecurityException(
                "Unsupported Token file version"
            )
        }

        val ivLength = input.readInt()

        if (ivLength != GCM_IV_LENGTH) {
            throw GeneralSecurityException(
                "Invalid Token file format"
            )
        }

        val iv = ByteArray(ivLength)
        input.readFully(iv)

        val encryptedLength = input.readInt()

        if (encryptedLength < GCM_TAG_LENGTH / 8 ||
            encryptedLength > MAX_ENCRYPTED_SIZE
        ) {
            throw GeneralSecurityException(
                "Invalid encrypted Token length"
            )
        }

        if (encryptedLength != input.available()) {
            throw GeneralSecurityException(
                "Invalid Token file content"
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

        if (decrypted.size > MAX_TOKEN_SIZE) {
            throw GeneralSecurityException(
                "Decrypted Token exceeds the maximum allowed size"
            )
        }

        return String(decrypted, StandardCharsets.UTF_8)
    }

    @Synchronized
    @Throws(GeneralSecurityException::class, IOException::class)
    fun deleteToken() {
        if (tokenFile.exists() && !tokenFile.delete()) {
            throw IOException("Unable to delete Token file")
        }

        val keyStore = getKeyStore()

        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS)
        }

        val tempFile = File(
            appContext.noBackupFilesDir,
            TEMP_FILE_NAME
        )

        if (tempFile.exists() && !tempFile.delete()) {
            throw IOException("Unable to delete temporary file")
        }
    }

    @Synchronized
    fun hasToken(): Boolean {
        return tokenFile.exists() &&
            tokenFile.isFile &&
            tokenFile.length() in MIN_FILE_SIZE..MAX_FILE_SIZE
    }

    private fun writeEncryptedFile(bytes: ByteArray) {
        if (bytes.size > MAX_FILE_SIZE) {
            throw IOException("Encrypted Token file is too large")
        }

        val tempFile = File(
            appContext.noBackupFilesDir,
            TEMP_FILE_NAME
        )

        try {
            FileOutputStream(tempFile).use { output ->
                output.write(bytes)
                output.fd.sync()
            }

            if (tokenFile.exists() && !tokenFile.delete()) {
                throw IOException("Unable to replace old Token file")
            }

            if (!tempFile.renameTo(tokenFile)) {
                throw IOException("Unable to save encrypted Token")
            }
        } finally {
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = getKeyStore()

        val existingKey = keyStore.getKey(KEY_ALIAS, null)

        if (existingKey is SecretKey) {
            return existingKey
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
                "Encryption key not found"
            )
    }

    private fun getKeyStore(): KeyStore {
        return KeyStore.getInstance(ANDROID_KEY_STORE).apply {
            load(null)
        }
    }

    companion object {
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"

        private const val KEY_ALIAS =
            "videograbber_github_token_key"

        private const val TOKEN_FILE_NAME =
            "github_token.enc"

        private const val TEMP_FILE_NAME =
            "github_token.tmp"

        private const val TRANSFORMATION =
            "AES/GCM/NoPadding"

        private const val KEY_SIZE = 256

        private const val GCM_TAG_LENGTH = 128

        private const val GCM_IV_LENGTH = 12

        private const val FILE_VERSION = 1

        private const val MAX_TOKEN_SIZE = 64 * 1024

        private const val MAX_ENCRYPTED_SIZE =
            MAX_TOKEN_SIZE + GCM_TAG_LENGTH / 8

        private const val MIN_FILE_SIZE = 40L

        private const val MAX_FILE_SIZE =
            (24 + MAX_ENCRYPTED_SIZE).toLong()
    }
}
