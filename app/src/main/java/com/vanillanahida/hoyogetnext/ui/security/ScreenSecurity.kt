package com.vanillanahida.hoyogetnext.ui.security

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.Window
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView

/**
 * 只在登录 / 账号 / 抽卡链接等敏感界面启用 `FLAG_SECURE`。
 *
 * <p>多个敏感界面可能同时存在（例如账号页上再打开扫码登录弹层），因此按窗口和
 * 持有者计数：只有最后一个持有者退出时才清除截屏保护。普通页面不会设置该标志。</p>
 */
object ScreenSecurity {
    private val owners = mutableMapOf<Window, MutableMap<String, Int>>()

    @Synchronized
    fun acquire(window: Window, owner: String) {
        val byOwner = owners.getOrPut(window) { mutableMapOf() }
        byOwner[owner] = (byOwner[owner] ?: 0) + 1
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    @Synchronized
    fun release(window: Window, owner: String) {
        val byOwner = owners[window] ?: return
        val remaining = (byOwner[owner] ?: 0) - 1
        if (remaining > 0) byOwner[owner] = remaining else byOwner.remove(owner)
        if (byOwner.isEmpty()) {
            owners.remove(window)
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    /** Activity 销毁时回收该窗口的全部持有者，避免旧窗口的状态残留。 */
    @Synchronized
    fun clear(window: Window) {
        owners.remove(window)
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}

/**
 * 当前 Composable 需要对所属 Activity 窗口启用截屏 / 录屏保护时调用。
 *
 * [owner] 在当前窗口内必须唯一；[enabled] 变化时会自动释放或重新申请。
 */
@Composable
fun SensitiveScreen(owner: String, enabled: Boolean = true) {
    val view = LocalView.current
    val window = view.context.findActivity()?.window
    DisposableEffect(window, owner, enabled) {
        val active = enabled && window != null
        if (active) ScreenSecurity.acquire(window!!, owner)
        onDispose {
            if (active) ScreenSecurity.release(window!!, owner)
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
