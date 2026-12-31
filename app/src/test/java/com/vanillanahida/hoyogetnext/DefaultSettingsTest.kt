package com.vanillanahida.hoyogetnext

import com.vanillanahida.hoyogetnext.core.PrefKeys
import com.vanillanahida.hoyogetnext.core.UserSettings
import com.vanillanahida.hoyogetnext.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultSettingsTest {
    @Test
    fun `initial defaults match the spec`() {
        assertEquals("外观默认白昼", 1, PrefKeys.theme.default)
        assertEquals("主题色默认克莱因蓝", 0xFF002FA7L, PrefKeys.accentColor.default)
        assertEquals("主题色来源默认自定义颜色", UserSettings.ACCENT_SOURCE_CUSTOM, PrefKeys.accentSource.default)
    }

    @Test
    fun `background appearance mode is removed and falls back to system`() {
        assertEquals(listOf("极夜", "白昼", "跟随系统"), ThemeMode.entries.map { it.label })
        assertEquals(ThemeMode.System, ThemeMode.of(3))
    }

    @Test
    fun `legacy accent source falls back to custom color`() {
        assertEquals(UserSettings.ACCENT_SOURCE_CUSTOM, UserSettings.normalizeAccentSource(0))
        assertEquals(UserSettings.ACCENT_SOURCE_WALLPAPER, UserSettings.normalizeAccentSource(1))
        assertEquals(UserSettings.ACCENT_SOURCE_CUSTOM, UserSettings.normalizeAccentSource(2))
        assertEquals(UserSettings.ACCENT_SOURCE_CUSTOM, UserSettings.normalizeAccentSource(99))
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
