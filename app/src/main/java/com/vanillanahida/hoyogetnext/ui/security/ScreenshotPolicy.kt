package com.vanillanahida.hoyogetnext.ui.security

import java.net.URI

/**
 * 页面是否需要禁止截屏 / 录屏的判定。
 *
 * <p>主界面（账号登录获取页、星铁获取页）普通状态允许截屏；只有出现抽卡链接
 * 结果时才临时保护。网页路由中，米哈游账号 / 验证页面与新设备登录验证页敏感，
 * 其余自定义页面不敏感。登录弹层、人机验证与用户管理等敏感弹层由调用方单独
 * 标记为敏感，不依赖主界面整体禁截屏。</p>
 */
object ScreenshotPolicy {
    /** 主界面普通状态允许截屏；当前存在待展示 / 已展示的抽卡链接结果时临时保护。 */
    fun isSensitiveHomeState(hasLinkResult: Boolean): Boolean = hasLinkResult

    /** 应用内网页：米哈游官方页面或新设备登录验证页。 */
    fun isSensitiveWebPage(url: String, title: String): Boolean {
        if (title == "新设备登录验证") return true
        val host = runCatching { URI(url).host }.getOrNull()?.lowercase().orEmpty()
        if (host.isEmpty()) return false
        return host == "mihoyo.com" ||
            host == "hoyoverse.com" ||
            host.endsWith(".mihoyo.com") ||
            host.endsWith(".miyoushe.com") ||
            host.endsWith(".hoyoverse.com")
    }
}
