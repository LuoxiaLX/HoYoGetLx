package com.vanillanahida.hoyogetnext

import android.app.Application
import com.vanillanahida.hoyogetnext.core.SecureVault
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 验证 AES-256-GCM 字段加密的往返、随机 IV 与损坏密文处理。
 *
 * AndroidKeyStore 的设备级密钥生成需要在真实 Android 设备上验证；这里用 JVM
 * 生成的 AES 密钥覆盖加解密逻辑与密文格式。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class)
class SecureVaultTest {
    @Test
    fun `round trip and malformed ciphertext`() {
        val key: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val plain = "mid=123456;stoken=test-only-placeholder"
        val encrypted = SecureVault.encryptWithKey(plain, key)
        assertNotNull(encrypted)
        assertTrue(SecureVault.isEncrypted(encrypted))
        assertNotEquals(plain, encrypted)
        assertEquals(plain, SecureVault.decryptWithKey(encrypted, key))
        // 同一明文两次加密应产生不同 IV/密文。
        assertNotEquals(encrypted, SecureVault.encryptWithKey(plain, key))
        assertEquals("", SecureVault.encrypt(""))
        assertNull(runCatching { SecureVault.decryptWithKey("enc:v1:AAAA", key) }.getOrNull())
        assertEquals("legacy-plain", SecureVault.decrypt("legacy-plain"))
    }
}
