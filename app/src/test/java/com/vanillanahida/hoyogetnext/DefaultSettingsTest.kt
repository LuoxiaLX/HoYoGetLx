package com.vanillanahida.hoyogetnext

import com.vanillanahida.hoyogetnext.core.PrefKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultSettingsTest {
    @Test
    fun `initial defaults match the spec`() {
        assertEquals("界面风格默认 MD3", 1, PrefKeys.interfaceStyle.default)
        assertEquals("外观默认白昼", 1, PrefKeys.theme.default)
        assertEquals("主题色默认克莱因蓝", 0xFF002FA7L, PrefKeys.accentColor.default)
        assertEquals("卡片透明度默认 0.5", 0.5f, PrefKeys.cardAlphaNormal.default, 0f)
        assertEquals("背景图卡片透明度默认 0.5", 0.5f, PrefKeys.cardAlphaBgimg.default, 0f)
        assertEquals("图片源默认内置随机壁纸", 0, PrefKeys.imageSource.default)
    }

    @Test
    fun `sensitive local fields are marked for encryption`() {
        assertTrue(PrefKeys.userList.encrypted)
        assertTrue(PrefKeys.gameAccountList.encrypted)
        assertTrue(PrefKeys.mid.encrypted)
        assertTrue(PrefKeys.stoken.encrypted)
        assertTrue(PrefKeys.randomId.encrypted)
        assertTrue(PrefKeys.fp.encrypted)
        assertTrue(PrefKeys.androidId.encrypted)
        assertTrue(PrefKeys.fpSeedId.encrypted)
        assertFalse(PrefKeys.showUrl.encrypted)
        assertFalse(PrefKeys.defaultPage.encrypted)
    }
}
