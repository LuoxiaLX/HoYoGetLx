package com.vanillanahida.hoyogetnext

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.vanillanahida.hoyogetnext.ui.AppRoot
import com.vanillanahida.hoyogetnext.ui.security.ScreenSecurity
import com.vanillanahida.hoyogetnext.vm.AppViewModel

class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels()

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppRoot(vm, onAppReady = { requestNotificationPermissionIfNeeded() }) }
    }

    /** 通知权限只用于星铁游戏内获取的前台服务通知，等用户同意协议后再申请。 */
    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onDestroy() {
        // 截屏保护由敏感页面按需开启；Activity 销毁时回收本窗口的所有持有者。
        ScreenSecurity.clear(window)
        super.onDestroy()
    }
}
