package com.vanillanahida.hoyogetnext.ui.security

import android.app.Activity
import android.view.WindowManager
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 验证敏感页面引用的按窗口引用计数与 FLAG_SECURE 的开关行为。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class ScreenSecurityTest {
    private lateinit var activity: Activity
    private val secureFlag = WindowManager.LayoutParams.FLAG_SECURE

    @Before
    fun setUp() {
        activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        ScreenSecurity.clear(activity.window)
    }

    @After
    fun tearDown() {
        ScreenSecurity.clear(activity.window)
    }

    private fun isSecure(): Boolean =
        (activity.window.attributes.flags and secureFlag) != 0

    @Test
    fun `same owner needs matching releases before screenshot protection turns off`() {
        assertFalse("初始普通窗口不应禁止截屏", isSecure())
        ScreenSecurity.acquire(activity.window, "login")
        assertTrue(isSecure())
        ScreenSecurity.acquire(activity.window, "login")
        ScreenSecurity.release(activity.window, "login")
        assertTrue("仍有同名持有者时保持保护", isSecure())
        ScreenSecurity.release(activity.window, "login")
        assertFalse("最后一个持有者释放后恢复允许截屏", isSecure())
    }

    @Test
    fun `multiple sensitive owners keep protection until all release`() {
        ScreenSecurity.acquire(activity.window, "route")
        ScreenSecurity.acquire(activity.window, "account")
        ScreenSecurity.acquire(activity.window, "link-dialog")
        assertTrue(isSecure())
        ScreenSecurity.release(activity.window, "account")
        ScreenSecurity.release(activity.window, "route")
        assertTrue("仍有敏感界面存在时保持保护", isSecure())
        ScreenSecurity.release(activity.window, "link-dialog")
        assertFalse("全部敏感界面退出后允许截屏", isSecure())
    }
}
