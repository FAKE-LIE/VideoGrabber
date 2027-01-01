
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

internal interface TokenStore {
    fun hasToken(): Boolean
    fun readToken(): String?
    fun saveToken(token: String)
    fun deleteToken()
}

/**
 * Secure GitHub Token storage.
 *
 * AES-256-GCM encryption with Android Keystore.
 * Encrypted data is stored in noBackupFilesDir.
 *
 * Token plaintext is never stored in SharedPreferences or DataStore.
 * No Token or encryption key is written to logs.
 */
class TokenSecureStorage(
    context: Context,
    private val keyAlias: String = KEY_ALIAS,
    tokenFileName: String = TOKEN_FILE_NAME,
    tempFileName: String = TEMP_FILE_NAME,
    backupFileName: String = BACKUP_FILE_NAME,
) : TokenStore {

    private val appContext = context.applicationContext

    private val tokenFile = File(
        appContext.noBackupFilesDir,
        tokenFileName
    )

    private val tempFile = File(
        appContext.noBackupFilesDir,
        tempFileName
    )

    private val backupFile = File(
        appContext.noBackupFilesDir,
        backupFileName
    )

    @Synchronized
    @Throws(GeneralSecurityException::class, IOException::class)
    override fun saveToken(token: String) {

        recoverFiles()

        val normalizedToken = token.trim()

        val tokenBytes = normalizedToken.toByteArray(
            StandardCharsets.UTF_8
        )

        try {
            require(tokenBytes.isNotEmpty()) {
                "Token cannot be empty"
            }

            require(tokenBytes.size <= MAX_TOKEN_SIZE) {
                "Token exceeds the maximum allowed size"
            }

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.ENCRYPT_MODE,
                getOrCreateKey()
            )

            val encrypted = cipher.doFinal(tokenBytes)

            try {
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

                val fileBytes = output.toByteArray()

                try {
                    writeEncryptedFile(fileBytes)
                } finally {
                    fileBytes.fill(0)
                    iv.fill(0)
                }
            } finally {
                encrypted.fill(0)
            }
        } finally {
            tokenBytes.fill(0)
        }
    }

    @Synchronized
    @Throws(GeneralSecurityException::class, IOException::class)
    override fun readToken(): String? {

        recoverFiles()

        if (!tokenFile.exists()) {
            return null
        }

        val decrypted = decryptFile(tokenFile)

        return try {
            String(
                decrypted,
                StandardCharsets.UTF_8
            )
        } finally {
            decrypted.fill(0)
        }
    }

    @Synchronized
    @Throws(GeneralSecurityException::class, IOException::class)
    override fun deleteToken() {

        val files = listOf(
            tokenFile,
            tempFile,
            backupFile
        )

        for (file in files) {
            if (file.exists() && !file.delete()) {
                throw IOException(
                    "Unable to delete Token storage"
                )
            }
        }

        val keyStore = getKeyStore()

        if (keyStore.containsAlias(keyAlias)) {
            keyStore.deleteEntry(keyAlias)
        }
    }

    @Synchronized
    override fun hasToken(): Boolean {

        return try {
            recoverFiles()

            if (!tokenFile.exists()) {
                false
            } else {
                val plaintext = decryptFile(tokenFile)
                plaintext.fill(0)
                true
            }
        } catch (error: Exception) {
            false
        }
    }

    /**
     * Recovers an interrupted file replacement.
     */
    private fun recoverFiles() {

        if (tempFile.exists() && !tempFile.delete()) {
            throw IOException(
                "Unable to clean temporary Token file"
            )
        }

        if (!backupFile.exists()) {

            if (tokenFile.exists() &&
                !isEncryptedFileUsable(tokenFile)
            ) {
                throw GeneralSecurityException(
                    "Token storage is invalid"
                )
            }

            return
        }

        val primaryValid = isEncryptedFileUsable(tokenFile)
        val backupValid = isEncryptedFileUsable(backupFile)

        if (primaryValid) {
            backupFile.delete()
            return
        }

        if (!backupValid) {
            throw GeneralSecurityException(
                "Token storage and backup are invalid"
            )
        }

        if (tokenFile.exists() && !tokenFile.delete()) {
            throw IOException(
                "Unable to remove invalid Token file"
            )
        }

        if (!backupFile.renameTo(tokenFile)) {
            throw IOException(
                "Unable to restore Token backup"
            )
        }

        if (!isEncryptedFileUsable(tokenFile)) {
            throw GeneralSecurityException(
                "Restored Token verification failed"
            )
        }
    }

    /**
     * Writes encrypted data with rollback support.
     */
    private fun writeEncryptedFile(bytes: ByteArray) {

        if (bytes.size > MAX_FILE_SIZE) {
            throw IOException(
                "Encrypted Token file is too large"
            )
        }

        try {

            if (backupFile.exists() && !backupFile.delete()) {
                throw IOException(
                    "Unable to clean previous Token backup"
                )
            }

            FileOutputStream(tempFile).use { output ->
                output.write(bytes)
                output.fd.sync()
            }

            if (!isEncryptedFileUsable(tempFile)) {
                throw GeneralSecurityException(
                    "Temporary Token verification failed"
                )
            }

            val hadOldFile = tokenFile.exists()

            if (hadOldFile && !tokenFile.renameTo(backupFile)) {
                throw IOException(
                    "Unable to preserve old Token"
                )
            }

            if (!tempFile.renameTo(tokenFile)) {

                if (hadOldFile && backupFile.exists()) {
                    if (!backupFile.renameTo(tokenFile)) {
                        throw IOException(
                            "Token replacement and rollback failed"
                        )
                    }
                }

                throw IOException(
                    "Unable to save encrypted Token"
                )
            }

            if (!isEncryptedFileUsable(tokenFile)) {

                if (tokenFile.exists() && !tokenFile.delete()) {
                    throw IOException(
                        "Unable to remove invalid new Token"
                    )
                }

                if (hadOldFile && backupFile.exists()) {
                    if (!backupFile.renameTo(tokenFile)) {
                        throw IOException(
                            "Unable to restore previous Token"
                        )
                    }
                }

                throw GeneralSecurityException(
                    "Committed Token verification failed"
                )
            }

            if (backupFile.exists()) {
                backupFile.delete()
            }

        } finally {
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    /**
     * Verifies that an encrypted file can be decrypted.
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
     * Decrypts and validates an encrypted Token file.
     */
    private fun decryptFile(file: File): ByteArray {

        val fileLength = file.length()

        if (fileLength < MIN_FILE_SIZE ||
            fileLength > MAX_FILE_SIZE
        ) {
            throw GeneralSecurityException(
                "Invalid Token file size"
            )
        }

        val fileBytes = file.readBytes()

        try {
            if (fileBytes.size.toLong() != fileLength) {
                throw IOException(
                    "Token storage changed during reading"
                )
            }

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

            try {
                input.readFully(iv)

                val encryptedLength = input.readInt()

                if (encryptedLength < GCM_TAG_LENGTH / 8 ||
                    encryptedLength > MAX_ENCRYPTED_SIZE ||
                    encryptedLength != input.available()
                ) {
                    throw GeneralSecurityException(
                        "Invalid encrypted Token length"
                    )
                }

                val encrypted = ByteArray(encryptedLength)

                try {
                    input.readFully(encrypted)

                    if (input.available() != 0) {
                        throw GeneralSecurityException(
                            "Unexpected Token data"
                        )
                    }

                    val cipher = Cipher.getInstance(TRANSFORMATION)

                    cipher.init(
                        Cipher.DECRYPT_MODE,
                        getExistingKey(),
                        GCMParameterSpec(
                            GCM_TAG_LENGTH,
                            iv
                        )
                    )

                    val decrypted = cipher.doFinal(encrypted)

                    if (decrypted.isEmpty() ||
                        decrypted.size > MAX_TOKEN_SIZE
                    ) {
                        decrypted.fill(0)

                        throw GeneralSecurityException(
                            "Decrypted Token is invalid"
                        )
                    }

                    return decrypted

                } finally {
                    encrypted.fill(0)
                }
            } finally {
                iv.fill(0)
            }
        } finally {
            fileBytes.fill(0)
        }
    }

    private fun getOrCreateKey(): SecretKey {

        val keyStore = getKeyStore()

        val existingKey = keyStore.getKey(keyAlias, null)

        if (existingKey is SecretKey) {
            return existingKey
        }

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEY_STORE
        )

        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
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

        return getKeyStore().getKey(
            keyAlias,
            null
        ) as? SecretKey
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

        private const val ANDROID_KEY_STORE =
            "AndroidKeyStore"

        private const val KEY_ALIAS =
            "videograbber_github_token_key"

        private const val TOKEN_FILE_NAME =
            "github_token.enc"

        private const val TEMP_FILE_NAME =
            "github_token.tmp"

        private const val BACKUP_FILE_NAME =
            "github_token.bak"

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
