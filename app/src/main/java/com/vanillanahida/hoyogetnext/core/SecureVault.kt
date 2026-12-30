package com.vanillanahida.hoyogetnext.core

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * 本地敏感字段加密：Android Keystore 中的 AES-256-GCM 密钥 + 每次随机 IV。
 *
 * <p>密文格式：{@code enc:v1:<Base64(iv || ciphertext || tag)>}。密钥不可导出、
 * 不随 Android 备份迁移。明文旧值读取时保持兼容，但下一次写入会被加密。</p>
 *
 * <p>加密失败时返回 null；调用方必须放弃写入而不是回退明文。</p>
 */
object SecureVault {
    private const val KEY_ALIAS = "hoyogetlx_safeopen_vault_v1"
    private const val PREFIX = "enc:v1:"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val KEY_BITS = 256

    fun isEncrypted(value: String): Boolean = value.startsWith(PREFIX)

    fun encrypt(plain: String): String? {
        if (plain.isEmpty()) return plain
        return runCatching { encryptWithKey(plain, getOrCreateKey()) }
            .onFailure { SafeLog.e("SecureVault", "encrypt failed", it) }
            .getOrNull()
    }

    fun decrypt(stored: String): String? {
        if (!stored.startsWith(PREFIX)) return stored
        return runCatching { decryptWithKey(stored, getOrCreateKey()) }
            .onFailure { SafeLog.e("SecureVault", "decrypt failed", it) }
            .getOrNull()
    }

    /** 纯 AES-GCM 逻辑，抽出密钥获取以便 JVM 单元测试。 */
    internal fun encryptWithKey(plain: String, key: SecretKey): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return PREFIX + Base64.encodeToString(iv + ciphertext, Base64.NO_WRAP)
    }

    internal fun decryptWithKey(stored: String, key: SecretKey): String {
        val blob = Base64.decode(stored.removePrefix(PREFIX), Base64.NO_WRAP)
        require(blob.size > IV_BYTES) { "invalid ciphertext" }
        val iv = blob.copyOfRange(0, IV_BYTES)
        val ciphertext = blob.copyOfRange(IV_BYTES, blob.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    /** 重置应用数据时销毁密钥，使旧密文不可恢复。 */
    @Synchronized
    fun deleteKey() {
        runCatching {
            val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            if (keyStore.containsAlias(KEY_ALIAS)) keyStore.deleteEntry(KEY_ALIAS)
        }.onFailure { SafeLog.w("SecureVault", "delete key failed", it) }
    }

    @Synchronized
    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_BITS)
                .setUserAuthenticationRequired(false)
                .build(),
        )
        return generator.generateKey()
    }
}
