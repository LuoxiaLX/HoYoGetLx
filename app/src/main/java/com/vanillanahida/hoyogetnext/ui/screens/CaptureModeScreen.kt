package com.vanillanahida.hoyogetnext.ui.screens

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.VpnService
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vanillanahida.hoyogetnext.core.HsrCapture
import com.vanillanahida.hoyogetnext.core.LinkSource
import com.vanillanahida.hoyogetnext.ui.components.appCardColors
import com.vanillanahida.hoyogetnext.ui.components.copyToClipboard
import com.vanillanahida.hoyogetnext.ui.components.style.Button
import com.vanillanahida.hoyogetnext.ui.components.style.ButtonDefaults
import com.vanillanahida.hoyogetnext.ui.components.style.Card
import com.vanillanahida.hoyogetnext.ui.components.style.CardDefaults
import com.vanillanahida.hoyogetnext.ui.components.style.Text
import com.vanillanahida.hoyogetnext.ui.security.SensitiveScreen
import com.vanillanahida.hoyogetnext.vm.AppViewModel
import com.muxiao.Venus.Link.CaptureService
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 第三个获取入口：星穹铁道游戏内获取（需要系统 VPN 授权）。
 *
 * <p>本界面只负责渠道选择、授权、启动/停止服务与结果展示；具体的链接识别与
 * 本地停止策略由 CaptureService 处理。安全开源修改版不在此提供操作教程。</p>
 */
@Composable
fun CaptureModeScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val installedGames = remember { HsrCapture.installedGames(appContext) }
    var selectedPackage by remember {
        mutableStateOf(installedGames.firstOrNull()?.packageName.orEmpty())
    }
    val selectedGame = installedGames.firstOrNull { it.packageName == selectedPackage }
    val link by vm.linkResult.collectAsStateWithLifecycle()
    // 获取页在展示抽卡链接结果时属于敏感信息页面。
    SensitiveScreen(owner = "capture-result", enabled = link != null)
    var running by remember { mutableStateOf(CaptureService.running) }
    var stateText by remember {
        mutableStateOf(if (CaptureService.running) "正在获取，请按游戏内界面进入抽卡记录页面…" else "")
    }
    var capturedInSession by remember { mutableStateOf(false) }
    var starting by remember { mutableStateOf(false) }
    val lastAuthkey = remember { java.util.concurrent.atomic.AtomicReference<String?>(null) }

    fun startCaptureAndLaunch() {
        val game = selectedGame ?: run {
            starting = false
            vm.toast("未检测到可启动的《崩坏：星穹铁道》")
            return
        }
        val launchIntent = runCatching {
            appContext.packageManager.getLaunchIntentForPackage(game.packageName)
        }.getOrNull()?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        if (launchIntent == null) {
            starting = false
            vm.toast("无法启动${game.label}，请确认游戏已安装")
            return
        }
        runCatching { CaptureService.start(appContext) }.onFailure {
            starting = false
            vm.toast("启动抓包服务失败：${it.message ?: "未知错误"}")
            return
        }
        starting = true
        capturedInSession = false
        lastAuthkey.set(null)
        stateText = "正在启动 VPN 并打开游戏…"
        // 留一点时间让 VPN 接口建立，再把星铁切到前台。
        Handler(Looper.getMainLooper()).postDelayed({
            try {
                appContext.startActivity(launchIntent)
            } catch (t: Throwable) {
                vm.toast("无法打开游戏：${t.message ?: "未知错误"}")
            }
        }, 650)
    }

    val vpnLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            startCaptureAndLaunch()
        } else {
            starting = false
            vm.toast("未授权 VPN，无法开启星铁抓包")
        }
    }

    DisposableEffect(Unit) {
        val filter = IntentFilter().apply {
            addAction(CaptureService.ACTION_GET_AUTHKEY)
            addAction(CaptureService.ACTION_STATE)
            addAction(CaptureService.ACTION_CAPTURE_UPDATING)
            addAction(CaptureService.ACTION_CAPTURE_FAILED)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    CaptureService.ACTION_GET_AUTHKEY -> {
                        val authkey = intent.getStringExtra("authkey")
                        if (authkey.isNullOrEmpty()) return
                        if (lastAuthkey.getAndSet(authkey) == authkey) return
                        val channel = HsrCapture.normalizeChannel(intent.getStringExtra("channel"))
                        val url = HsrCapture.buildUrl(authkey, channel)
                        capturedInSession = true
                        starting = false
                        running = false
                        stateText = "已获取到链接，抓包已自动停止"
                        vm.onCapturedLink(
                            url,
                            LinkSource.CAPTURE,
                            "崩坏：星穹铁道（" + HsrCapture.channelLabel(channel) + "）",
                        )
                        appContext.copyToClipboard(url)
                        vm.toast("已获取星铁抽卡链接并复制到剪贴板")
                        // 拿到链接就释放 VPN，避免后台长期占用网络。
                        CaptureService.stop(appContext)
                    }
                    CaptureService.ACTION_STATE -> {
                        val nowRunning = intent.getBooleanExtra(CaptureService.EXTRA_RUNNING, false)
                        running = nowRunning
                        if (nowRunning) {
                            starting = false
                            if (!capturedInSession) stateText = "正在获取，请按游戏内界面进入抽卡记录页面…"
                        } else {
                            starting = false
                            if (!capturedInSession) stateText = "抓包已停止"
                        }
                    }
                    CaptureService.ACTION_CAPTURE_UPDATING -> {
                        if (!capturedInSession) stateText = "当前游戏版本的支持数据尚未就绪，正在联网更新…"
                    }
                    CaptureService.ACTION_CAPTURE_FAILED -> {
                        if (!capturedInSession) {
                            starting = false
                            stateText = "当前游戏版本暂未能获取到链接，请稍后重试或改用其他入口。"
                            vm.toast("当前游戏版本暂未能获取到链接")
                        }
                    }
                }
            }
        }
        ContextCompat.registerReceiver(
            appContext, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { runCatching { appContext.unregisterReceiver(receiver) } }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(Modifier.fillMaxWidth(), colors = appCardColors()) {
            Column(Modifier.padding(18.dp)) {
                Text("星铁游戏抓包", style = MiuixTheme.textStyles.title4)
                Spacer(Modifier.height(4.dp))
                Text(
                    "仅在本机处理星铁的游戏内请求；不安装证书、不读取其他应用，也不会上传抽卡链接或账号凭证。",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(14.dp))

                if (installedGames.isEmpty()) {
                    Text(
                        "未检测到《崩坏：星穹铁道》。请先安装国服、B 服或国际服客户端。",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.error,
                    )
                } else if (installedGames.size == 1) {
                    Text(
                        "将启动：" + installedGames.first().label,
                        style = MiuixTheme.textStyles.footnote1,
                    )
                } else {
                    Text(
                        "检测到多个渠道，请选择正在游玩的客户端：",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        installedGames.forEach { game ->
                            val selected = game.packageName == selectedPackage
                            Card(
                                modifier = Modifier.weight(1f),
                                onClick = { selectedPackage = game.packageName },
                                colors = if (selected) {
                                    CardDefaults.defaultColors(
                                        MiuixTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        MiuixTheme.colorScheme.onSurface,
                                    )
                                } else CardDefaults.defaultColors(),
                            ) {
                                Column(
                                    Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        HsrCapture.channelLabel(game.channel),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = if (selected) MiuixTheme.colorScheme.primary
                                        else MiuixTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Button(
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    enabled = installedGames.isNotEmpty() && !starting,
                    onClick = {
                        if (running) {
                            CaptureService.stop(appContext)
                            stateText = "正在停止抓包…"
                        } else {
                            lastAuthkey.set(null)
                            val prompt = runCatching { VpnService.prepare(appContext) }.getOrNull()
                            if (prompt == null) {
                                startCaptureAndLaunch()
                            } else {
                                starting = true
                                vpnLauncher.launch(prompt)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (running) "停止抓包"
                        else if (starting) "正在启动…"
                        else "启动游戏并开始抓包",
                        style = MiuixTheme.textStyles.button,
                    )
                }
                if (stateText.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        stateText,
                        style = MiuixTheme.textStyles.footnote1,
                        color = if (stateText.startsWith("已获取")) MiuixTheme.colorScheme.primary
                        else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                if (running || starting) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "抓包期间只让星铁流量进入本地 VPN，不安装证书、不读取其他应用；命中链接后会自动停止。",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }

        if (link != null) {
            Card(Modifier.fillMaxWidth(), colors = appCardColors()) {
                Column(Modifier.padding(16.dp)) {
                    Text("已获取到链接", style = MiuixTheme.textStyles.title4)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        link!!.url,
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        onClick = {
                            context.copyToClipboard(link!!.url)
                            vm.toast("已复制到剪贴板")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("复制链接", style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }

        Card(Modifier.fillMaxWidth(), colors = appCardColors()) {
            Column(Modifier.padding(16.dp)) {
                Text("无法获取到链接？", style = MiuixTheme.textStyles.title4)
                Spacer(Modifier.height(4.dp))
                Text(
                    "请确认已授予系统 VPN 权限、游戏可正常联网，并选择正确的客户端。\n" +
                        "若提示当前游戏版本暂不支持，请稍后重试或改用其他入口。",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }

    }
}
