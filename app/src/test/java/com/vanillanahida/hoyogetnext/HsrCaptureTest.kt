package com.vanillanahida.hoyogetnext

import com.vanillanahida.hoyogetnext.core.HsrCapture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI
import java.net.URLDecoder

class HsrCaptureTest {
    private val authkey = "ab+cd/ef==_-09"

    @Test
    fun `cn url encodes authkey and uses cn business`() {
        val url = HsrCapture.buildUrl(authkey, HsrCapture.CHANNEL_CN)
        assertTrue(url.startsWith("https://public-operation-hkrpg.mihoyo.com/common/gacha_record/api/getGachaLog?"))
        assertTrue(url.contains("authkey_ver=1"))
        assertTrue(url.contains("sign_type=2"))
        assertTrue(url.contains("auth_appid=webview_gacha"))
        assertTrue(url.contains("game_biz=hkrpg_cn"))
        assertTrue(url.contains("lang=zh-cn"))
        assertTrue(url.contains("authkey=ab%2Bcd%2Fef%3D%3D_-09"))
        assertEquals(authkey, queryParam(url, "authkey"))
    }

    @Test
    fun `bilibili channel shares cn host but changes game_biz`() {
        val url = HsrCapture.buildUrl(authkey, HsrCapture.CHANNEL_BILI)
        assertTrue(url.startsWith("https://public-operation-hkrpg.mihoyo.com/"))
        assertTrue(url.contains("game_biz=hkrpg_bilibili"))
        assertEquals(authkey, queryParam(url, "authkey"))
    }

    @Test
    fun `global channel uses hoyoverse host and en-us`() {
        val url = HsrCapture.buildUrl(authkey, HsrCapture.CHANNEL_GLOBAL)
        assertTrue(url.startsWith("https://public-operation-hkrpg.hoyoverse.com/"))
        assertTrue(url.contains("game_biz=hkrpg_global"))
        assertTrue(url.contains("lang=en-us"))
        assertEquals(authkey, queryParam(url, "authkey"))
    }

    @Test
    fun `unknown channel falls back to cn`() {
        assertEquals("国服", HsrCapture.channelLabel("???"))
        assertTrue(HsrCapture.buildUrl("x", "???").contains("game_biz=hkrpg_cn"))
        assertEquals(HsrCapture.CHANNEL_CN, HsrCapture.normalizeChannel(null))
        assertEquals(HsrCapture.CHANNEL_BILI, HsrCapture.normalizeChannel("bilibili"))
        assertEquals(HsrCapture.CHANNEL_GLOBAL, HsrCapture.normalizeChannel("global"))
    }

    @Test
    fun `known games map to distinct channels`() {
        assertEquals(3, HsrCapture.knownGames.size)
        assertEquals(3, HsrCapture.knownGames.map { it.packageName }.toSet().size)
        assertFalse(HsrCapture.knownGames.any { it.packageName.isBlank() })
    }

    private fun queryParam(url: String, name: String): String {
        val query = URI(url).rawQuery
        return query.split('&').first { it.startsWith("$name=") }
            .substringAfter('=').let { URLDecoder.decode(it, "UTF-8") }
    }
}
