package com.vanillanahida.hoyogetnext.ui.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenshotPolicyTest {
    @Test
    fun `home allows screenshots except when a link result is shown`() {
        assertFalse("主界面普通状态允许截屏", ScreenshotPolicy.isSensitiveHomeState(hasLinkResult = false))
        assertTrue("展示抽卡链接结果时临时保护", ScreenshotPolicy.isSensitiveHomeState(hasLinkResult = true))
    }

    @Test
    fun `official account and verification web pages are sensitive`() {
        assertTrue(ScreenshotPolicy.isSensitiveWebPage("https://user.mihoyo.com/", "新设备登录验证"))
        assertTrue(ScreenshotPolicy.isSensitiveWebPage("https://www.miyoushe.com/", "米游社"))
        assertTrue(ScreenshotPolicy.isSensitiveWebPage("https://example.com/", "新设备登录验证"))
        assertFalse(ScreenshotPolicy.isSensitiveWebPage("https://example.com/", "自定义页面"))
        assertFalse(ScreenshotPolicy.isSensitiveWebPage("https://evil-mihoyo.com/", "自定义页面"))
        assertFalse(ScreenshotPolicy.isSensitiveWebPage("about:blank", "新页面"))
    }
}
