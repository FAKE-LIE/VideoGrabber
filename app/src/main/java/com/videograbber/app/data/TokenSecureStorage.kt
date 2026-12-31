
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
 * GitHub Token 安全存储。
 *
 * 使用 Android Keystore 保存 AES 密钥，
 * 使用 AES-256-GCM 加密 Token，
 * 密文存放在 noBackupFilesDir 中。
 *
 * 不使用 SharedPreferences 或 DataStore 保存 Token。
 * 本类不输出任何 Token 或密钥日志。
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

        require(normalizedToken.isNotEmpty()) {
            "Token 不能为空"
        }

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())

        val encrypted = cipher.doFinal(
            normalizedToken.toByteArray(StandardCharsets.UTF_8)
        )

        val iv = cipher.iv

        if (iv.size != GCM_IV_LENGTH) {
            throw GeneralSecurityException("加密参数异常")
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

        val fileBytes = tokenFile.readBytes()

        val input = DataInputStream(
            ByteArrayInputStream(fileBytes)
        )

        val version = input.readInt()

        if (version != FILE_VERSION) {
            throw GeneralSecurityException("Token 文件版本不受支持")
        }

        val ivLength = input.readInt()

        if (ivLength != GCM_IV_LENGTH) {
            throw GeneralSecurityException("Token 文件格式错误")
        }

        val iv = ByteArray(ivLength)
        input.readFully(iv)

        val encryptedLength = input.readInt()

        if (encryptedLength < GCM_TAG_LENGTH / 8 ||
            encryptedLength > MAX_ENCRYPTED_SIZE
        ) {
            throw GeneralSecurityException("Token 文件长度异常")
        }

        val encrypted = ByteArray(encryptedLength)
        input.readFully(encrypted)

        if (input.available() != 0) {
            throw GeneralSecurityException("Token 文件包含无效数据")
        }

        val cipher = Cipher.getInstance(TRANSFORMATION)

        cipher.init(
            Cipher.DECRYPT_MODE,
            getExistingKey(),
            GCMParameterSpec(GCM_TAG_LENGTH, iv)
        )

        val decrypted = cipher.doFinal(encrypted)

        return String(decrypted, StandardCharsets.UTF_8)
    }

    @Synchronized
    @Throws(GeneralSecurityException::class, IOException::class)
    fun deleteToken() {
        if (tokenFile.exists() && !tokenFile.delete()) {
            throw IOException("无法删除 Token 文件")
        }

        val keyStore = getKeyStore()

        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS)
        }

        val tempFile = File(
            appContext.noBackupFilesDir,
            TEMP_FILE_NAME
        )

        if (tempFile.exists()) {
            tempFile.delete()
        }
    }

    @Synchronized
    fun hasToken(): Boolean {
        return tokenFile.exists() && tokenFile.length() > 0
    }

    private fun writeEncryptedFile(bytes: ByteArray) {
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
                throw IOException("无法替换旧 Token 文件")
            }

            if (!tempFile.renameTo(tokenFile)) {
                throw IOException("无法保存加密后的 Token")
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
                "加密密钥不存在，无法解密 Token"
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

        private const val MAX_ENCRYPTED_SIZE = 1024 * 1024
    }
}
