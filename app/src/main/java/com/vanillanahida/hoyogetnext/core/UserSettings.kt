package com.vanillanahida.hoyogetnext.core

import kotlinx.coroutines.flow.StateFlow
import com.vanillanahida.hoyogetnext.data.AccountRepository
import com.vanillanahida.hoyogetnext.ui.theme.AccentColor
import com.vanillanahida.hoyogetnext.ui.theme.ThemeMode

/** 设置项的响应式视图：界面只读 StateFlow，写入走 setXxx()。 */
class UserSettings(private val prefs: Prefs, private val accounts: AccountRepository) {
    /** 本地偏好是否已完成首次读取。 */
    val prefsLoaded: StateFlow<Boolean> = prefs.loaded

    val theme: StateFlow<Int> = prefs.state(PrefKeys.theme)
    val accentColor: StateFlow<Long> = prefs.state(PrefKeys.accentColor)
    val jumpTarget: StateFlow<String> = prefs.state(PrefKeys.jumpTarget)
    val privacyAgreed: StateFlow<Boolean> = prefs.state(PrefKeys.privacyAgreed)

    /** 已落盘的同意状态；冷启动时用它判断，避免协议页闪一下。 */
    fun savedPrivacyAgreed(): Boolean? = prefs.loadedValue(PrefKeys.privacyAgreed)
    val defaultPage: StateFlow<Int> = prefs.state(PrefKeys.defaultPage)

    /** 已落盘的默认页面；冷启动建 pager 时用它，避免先停在第一页。 */
    fun savedDefaultPage(): Int? = prefs.loadedValue(PrefKeys.defaultPage)
    val showUrl: StateFlow<Boolean> = prefs.state(PrefKeys.showUrl)
    val jumpToWx: StateFlow<Boolean> = prefs.state(PrefKeys.jumpToWx)
    val starRailNoticeShown: StateFlow<Boolean> = prefs.state(PrefKeys.starRailNoticeShown)
    fun setStarRailNoticeShown(v: Boolean) = prefs.set(PrefKeys.starRailNoticeShown, v)
    val getUrlCount: StateFlow<Int> = prefs.state(PrefKeys.getUrlCount)

    val themeMode: ThemeMode get() = ThemeMode.of(theme.value)
    val accent: AccentColor get() = AccentColor.of(accentColor.value)

    fun setTheme(v: Int) = prefs.set(PrefKeys.theme, v.coerceIn(0, ThemeMode.System.ordinal))

    fun setAccentColor(argb: Long) = prefs.set(PrefKeys.accentColor, argb)
    fun setAccent(v: AccentColor) = setAccentColor(v.argb)
    val accentSource: StateFlow<Int> = prefs.state(PrefKeys.accentSource)
    fun setAccentSource(v: Int) = prefs.set(PrefKeys.accentSource, normalizeAccentSource(v))

    fun setPrivacyAgreed(v: Boolean) = prefs.set(PrefKeys.privacyAgreed, v)
    fun setDefaultPage(v: Int) = prefs.set(PrefKeys.defaultPage, v)
    fun setShowUrl(v: Boolean) = prefs.set(PrefKeys.showUrl, v)
    fun setJumpToWx(v: Boolean) = prefs.set(PrefKeys.jumpToWx, v)

    companion object {
        const val ACCENT_SOURCE_WALLPAPER = 1
        const val ACCENT_SOURCE_CUSTOM = 2

        /**
         * 背景图片功能已在 1.2.0 移除，主题色来源不再有「应用内背景取色」。
         * 旧版默认值 0 以及任何未知值统一回退到自定义颜色。
         */
        fun normalizeAccentSource(raw: Int): Int =
            if (raw == ACCENT_SOURCE_WALLPAPER) ACCENT_SOURCE_WALLPAPER else ACCENT_SOURCE_CUSTOM
    }
}
