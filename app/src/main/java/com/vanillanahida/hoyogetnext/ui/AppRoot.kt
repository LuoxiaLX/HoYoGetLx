package com.vanillanahida.hoyogetnext.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vanillanahida.hoyogetnext.core.UserSettings
import com.vanillanahida.hoyogetnext.ui.legal.AgreementScreen
import com.vanillanahida.hoyogetnext.ui.security.ScreenshotPolicy
import com.vanillanahida.hoyogetnext.ui.security.SensitiveScreen
import com.vanillanahida.hoyogetnext.ui.screens.GeetestDialog
import com.vanillanahida.hoyogetnext.ui.screens.HomeScreen
import com.vanillanahida.hoyogetnext.ui.screens.SettingsScreen
import com.vanillanahida.hoyogetnext.ui.theme.AccentColor
import com.vanillanahida.hoyogetnext.ui.theme.HoYoGetTheme
import com.vanillanahida.hoyogetnext.ui.theme.ThemeMode
import com.vanillanahida.hoyogetnext.ui.theme.WallpaperColor
import com.vanillanahida.hoyogetnext.ui.web.WebLoginScreen
import com.vanillanahida.hoyogetnext.ui.web.WebScreen
import com.vanillanahida.hoyogetnext.vm.AppViewModel
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.theme.MiuixTheme

sealed interface Route {
    data object Main : Route
    data object Settings : Route
    data class Web(val url: String, val title: String) : Route
    data object WebLogin : Route
    data object Terms : Route
}

@Composable
fun AppRoot(vm: AppViewModel, onAppReady: () -> Unit = {}) {
    val settings = vm.userSettings
    val theme by settings.theme.collectAsStateWithLifecycle()
    val accent by settings.accentColor.collectAsStateWithLifecycle()
    val accentSource by settings.accentSource.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val prefsLoaded by settings.prefsLoaded.collectAsStateWithLifecycle()
    val agreed by settings.privacyAgreed.collectAsStateWithLifecycle()
    var acceptedInSession by rememberSaveable { mutableStateOf(false) }
    var startupTasksStarted by remember { mutableStateOf(false) }
    // 冷启动时 privacyAgreed 的 StateFlow 可能还没收到首个值（此时还是默认 false），
    // 只看它会导致协议页闪一下；改为优先读已落盘的快照。
    val showAgreement = prefsLoaded && !agreed && settings.savedPrivacyAgreed() != true && !acceptedInSession

    var stack by rememberSaveable(stateSaver = RouteSaver) {
        mutableStateOf(listOf<Route>(Route.Main))
    }
    val current = stack.last()

    LaunchedEffect(Unit) {
        vm.toast.collect { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
    }
    // 同意协议后再刷新账号资料，避免在用户同意前发起网络请求。
    LaunchedEffect(prefsLoaded, showAgreement) {
        if (prefsLoaded && !showAgreement && !startupTasksStarted) {
            startupTasksStarted = true
            onAppReady()
            delay(1200)
            vm.refreshProfile(force = true)
        }
    }
    // 兼容旧版已保存的设置：1.2.0 移除了「跟随背景图片」与「应用内背景取色」，
    // 旧值分别迁移为「跟随系统」与「自定义颜色」，避免设置页出现无效选项。
    LaunchedEffect(theme, accentSource) {
        if (theme > ThemeMode.System.ordinal) settings.setTheme(ThemeMode.System.ordinal)
        if (accentSource != UserSettings.ACCENT_SOURCE_WALLPAPER &&
            accentSource != UserSettings.ACCENT_SOURCE_CUSTOM
        ) {
            settings.setAccentSource(UserSettings.ACCENT_SOURCE_CUSTOM)
        }
    }
    LaunchedEffect(Unit) {
        vm.navigate.collect { target ->
            when (target) {
                is AppViewModel.NavTarget.Web -> stack = stack + Route.Web(target.url, target.title)
                AppViewModel.NavTarget.Settings -> stack = stack + Route.Settings
                AppViewModel.NavTarget.WebLogin -> stack = stack + Route.WebLogin
            }
        }
    }

    val push: (Route) -> Unit = { r -> stack = stack + r }
    val pop: () -> Unit = { if (stack.size > 1) stack = stack.dropLast(1) }
    BackHandler(enabled = stack.size > 1) { pop() }

    val aigis by vm.aigisChallenge.collectAsStateWithLifecycle()
    // 登录网页、米哈游账号 / 验证网页以及人机验证弹层属于敏感界面；
    // 首页、设置、关于与协议等普通页面不在此处启用截屏保护。
    val routeSensitive = when (val route = current) {
        Route.WebLogin -> true
        is Route.Web -> ScreenshotPolicy.isSensitiveWebPage(route.url, route.title)
        else -> false
    }
    SensitiveScreen(owner = "route-sensitive", enabled = routeSensitive || aigis != null)

    // 主题色来源只剩「系统壁纸取色」与「自定义颜色」；取不到系统强调色时回退到已保存的自定义颜色。
    val accentOverride = if (UserSettings.normalizeAccentSource(accentSource) ==
        UserSettings.ACCENT_SOURCE_WALLPAPER
    ) {
        WallpaperColor.accent(context)
    } else null

    HoYoGetTheme(
        mode = ThemeMode.of(theme),
        accent = AccentColor.of(accent),
        accentOverride = accentOverride,
    ) {
        // 统一使用不透明的纯色主题背景；各页面不再叠加壁纸或背景图片。
        Box(Modifier.fillMaxSize().background(MiuixTheme.colorScheme.background)) {
            if (!prefsLoaded) {
                // 等待本地偏好读取完成，避免已有用户看到协议页闪现。
            } else if (showAgreement) {
                AgreementScreen(
                    onAgreed = {
                        acceptedInSession = true
                        settings.setPrivacyAgreed(true)
                    },
                    onReject = { android.os.Process.killProcess(android.os.Process.myPid()) },
                )
            } else {
                if (aigis != null) {
                    GeetestDialog(
                        challenge = aigis!!,
                        onValidate = { json -> vm.submitAigis(json) },
                        onCancel = { vm.cancelAigis() },
                    )
                }

                AnimatedContent(
                    targetState = current,
                    transitionSpec = {
                        (slideInHorizontally { it / 6 } + fadeIn(tween(220))) togetherWith
                            (fadeOut(tween(160)))
                    },
                    label = "route",
                ) { route ->
                    when (route) {
                        Route.Main -> HomeScreen(
                            vm = vm,
                            onOpenSettings = { push(Route.Settings) },
                            onOpenWeb = { url, title -> push(Route.Web(url, title)) },
                        )
                        Route.Settings -> SettingsScreen(vm = vm, onBack = pop, onOpenTerms = { push(Route.Terms) })
                        Route.WebLogin -> WebLoginScreen(
                            onBack = pop,
                            onCookies = { cookies, raw ->
                                vm.loginFromWebCookies(cookies, raw)
                                pop()
                            },
                        )
                        Route.Terms -> com.vanillanahida.hoyogetnext.ui.legal.TermsScreen(onBack = pop)
                        is Route.Web -> WebScreen(
                            url = route.url,
                            title = route.title,
                            onBack = pop,
                        )
                    }
                }
            }
        }
    }
}

private val RouteSaver = androidx.compose.runtime.saveable.Saver<List<Route>, String>(
    save = { list ->
        list.joinToString("\u0001") {
            when (it) {
                Route.Main -> "main"
                Route.Settings -> "settings"
                Route.WebLogin -> "weblogin"
                Route.Terms -> "terms"
                is Route.Web -> "web\u0002${it.url}\u0002${it.title}"
            }
        }
    },
    restore = { s ->
        s.split("\u0001").map {
            when {
                it == "main" -> Route.Main
                it == "settings" -> Route.Settings
                it == "weblogin" -> Route.WebLogin
                it == "terms" -> Route.Terms
                it.startsWith("web\u0002") -> {
                    val parts = it.removePrefix("web\u0002").split("\u0002")
                    Route.Web(parts.getOrElse(0) { "" }, parts.getOrElse(1) { "" })
                }
                else -> Route.Main
            }
        }
    },
)
