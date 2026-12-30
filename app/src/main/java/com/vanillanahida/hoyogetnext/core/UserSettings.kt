package com.vanillanahida.hoyogetnext.core

import kotlinx.coroutines.flow.StateFlow
import com.vanillanahida.hoyogetnext.data.AccountRepository
import com.vanillanahida.hoyogetnext.ui.theme.AccentColor
import com.vanillanahida.hoyogetnext.ui.theme.ThemeMode

/** 设置项的响应式视图：界面只读 StateFlow，写入走 setXxx()。 */
class UserSettings(private val prefs: Prefs, private val accounts: AccountRepository) {
    /** 本地偏好是否已完成首次读取。 */
    val prefsLoaded: StateFlow<Boolean> = prefs.loaded

    val interfaceStyle: StateFlow<Int> = prefs.state(PrefKeys.interfaceStyle)
    fun setInterfaceStyle(value: Int) = prefs.set(PrefKeys.interfaceStyle,
        com.vanillanahida.hoyogetnext.ui.theme.InterfaceStyle.of(value).value)

    val theme: StateFlow<Int> = prefs.state(PrefKeys.theme)
    val bgImgDark: StateFlow<Boolean> = prefs.state(PrefKeys.bgImgDark)
    val bgImgColor: StateFlow<Long> = prefs.state(PrefKeys.bgImgColor)
    val rgbSpeed: StateFlow<Float> = prefs.state(PrefKeys.rgbSpeed)
    val cardAlphaNormal: StateFlow<Float> = prefs.state(PrefKeys.cardAlphaNormal)
    val cardAlphaBgimg: StateFlow<Float> = prefs.state(PrefKeys.cardAlphaBgimg)
    val accentColor: StateFlow<Long> = prefs.state(PrefKeys.accentColor)
    val accentColorMode: StateFlow<Int> = prefs.state(PrefKeys.accentColorMode)
    val bgImageVersion: StateFlow<Int> = prefs.state(PrefKeys.bgImageVersion)
    val imageSource: StateFlow<Int> = prefs.state(PrefKeys.imageSource)
    fun setImageSource(v: Int) = prefs.set(PrefKeys.imageSource, ImageSource.of(v).value)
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
    val effectiveCardAlpha: Float
        get() = if (theme.value == 3) 1f - cardAlphaBgimg.value else 1f - cardAlphaNormal.value

    fun setTheme(v: Int) {
        prefs.set(PrefKeys.theme, v)
        if (v == 2) prefs.set(PrefKeys.accentColorMode, 3)
    }

    fun setAccentColor(argb: Long) = prefs.set(PrefKeys.accentColor, argb)
    fun setAccentColorMode(mode: Int) = prefs.set(PrefKeys.accentColorMode, mode)
    fun setAccent(v: AccentColor) = setAccentColor(v.argb)
    val accentSource: StateFlow<Int> = prefs.state(PrefKeys.accentSource)
    fun setAccentSource(v: Int) = prefs.set(PrefKeys.accentSource, v)

    val accentFromWallpaper: StateFlow<Boolean> = prefs.state(PrefKeys.accentFromWallpaper)
    fun setAccentFromWallpaper(v: Boolean) = prefs.set(PrefKeys.accentFromWallpaper, v)

    fun setCardAlphaNormal(v: Float) = prefs.set(PrefKeys.cardAlphaNormal, v)
    fun setCardAlphaBgimg(v: Float) = prefs.set(PrefKeys.cardAlphaBgimg, v)
    fun setBgImgDark(v: Boolean) = prefs.set(PrefKeys.bgImgDark, v)
    fun setBgImgColor(v: Long) = prefs.set(PrefKeys.bgImgColor, v)
    fun setBgImageVersion(v: Int) = prefs.set(PrefKeys.bgImageVersion, v)
    fun setPrivacyAgreed(v: Boolean) = prefs.set(PrefKeys.privacyAgreed, v)
    fun setRgbSpeed(v: Float) = prefs.set(PrefKeys.rgbSpeed, v)
    fun setDefaultPage(v: Int) = prefs.set(PrefKeys.defaultPage, v)
    fun setShowUrl(v: Boolean) = prefs.set(PrefKeys.showUrl, v)
    fun setJumpToWx(v: Boolean) = prefs.set(PrefKeys.jumpToWx, v)
}
