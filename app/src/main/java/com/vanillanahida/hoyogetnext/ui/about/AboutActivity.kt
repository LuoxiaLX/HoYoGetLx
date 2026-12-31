package com.vanillanahida.hoyogetnext.ui.about

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vanillanahida.hoyogetnext.BuildConfig
import com.vanillanahida.hoyogetnext.R
import com.vanillanahida.hoyogetnext.core.AppGraph
import com.vanillanahida.hoyogetnext.core.UserSettings
import com.vanillanahida.hoyogetnext.net.PublicLinks
import com.vanillanahida.hoyogetnext.ui.theme.AccentColor
import com.vanillanahida.hoyogetnext.ui.theme.HoYoGetTheme
import com.vanillanahida.hoyogetnext.ui.theme.ThemeMode
import com.vanillanahida.hoyogetnext.ui.components.style.Card
import com.vanillanahida.hoyogetnext.ui.components.style.Icon
import com.vanillanahida.hoyogetnext.ui.components.style.IconButton
import com.vanillanahida.hoyogetnext.ui.components.style.Scaffold
import com.vanillanahida.hoyogetnext.ui.components.style.Text
import com.vanillanahida.hoyogetnext.ui.components.style.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.icons.useful.Back
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 独立的「关于」页面：版本、安全说明、开源致谢与版权声明。 */
class AboutActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings = remember { UserSettings(AppGraph.prefs, AppGraph.accounts) }
            val context = androidx.compose.ui.platform.LocalContext.current
            val theme by settings.theme.collectAsStateWithLifecycle()
            val accent by settings.accentColor.collectAsStateWithLifecycle()
            val accentSource by settings.accentSource.collectAsStateWithLifecycle()

            // 和主界面保持一致：外观与主题色来源跟随设置；系统壁纸取色不可用时回退自定义颜色。
            val accentOverride = if (UserSettings.normalizeAccentSource(accentSource) ==
                UserSettings.ACCENT_SOURCE_WALLPAPER
            ) {
                com.vanillanahida.hoyogetnext.ui.theme.WallpaperColor.accent(context)
            } else null
            HoYoGetTheme(
                mode = ThemeMode.of(theme),
                accent = AccentColor.of(accent),
                accentOverride = accentOverride,
            ) {
                Box(Modifier.fillMaxSize().background(MiuixTheme.colorScheme.background)) {
                    AboutScreen(onBack = { finish() })
                }
            }
        }
    }

    private fun openUrl(url: String) {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    @Composable
    private fun AboutScreen(onBack: () -> Unit) {
        val context = this
        Scaffold(
            topBar = {
                TopAppBar(
                    title = "关于本应用",
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(MiuixIcons.Useful.Back, contentDescription = "返回", modifier = Modifier.size(22.dp))
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(18.dp))
                // 应用图标（克莱因蓝底 + 原版白色放大镜 / Lx），带主题色圆环
                Box(
                    Modifier
                        .size(128.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(30.dp))
                        .border(
                            3.dp,
                            MiuixTheme.colorScheme.primary,
                            androidx.compose.foundation.shape.RoundedCornerShape(30.dp),
                        )
                        .padding(8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    val iconBmp = remember {
                        runCatching {
                            ctx.packageManager.getApplicationIcon(ctx.packageName).toBitmap()
                        }.getOrNull()
                    }
                    if (iconBmp != null) {
                        Image(
                            bitmap = iconBmp.asImageBitmap(),
                            contentDescription = "应用图标",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp)),
                        )
                    } else {
                        Box(Modifier.fillMaxSize().clip(CircleShape), contentAlignment = Alignment.Center) {
                            Text("米", style = MiuixTheme.textStyles.title1)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("HoYoGetLx", style = MiuixTheme.textStyles.title1, textAlign = TextAlign.Center)
                Text(
                    "版本号 ${BuildConfig.VERSION_NAME}",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "安全开源修改版 · 本地优先 · 隐私加固",
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "原版 HoYoGet · HoYoGet Next · SRGachaLink / Venus",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))

                // 入口
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EntryCard("HoYoGet Next 仓库", Modifier.weight(1f)) {
                        context.openUrl(PublicLinks.HOYOGET_NEXT_REPO)
                    }
                    EntryCard("HoYoGet 官网", Modifier.weight(1f)) {
                        context.openUrl(PublicLinks.ORIGINAL_HOYOGET_SITE)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EntryCard("SRGachaLink 参考", Modifier.weight(1f)) {
                        context.openUrl(PublicLinks.SRGACHA_REPO)
                    }
                    EntryCard("Venus 实现参考", Modifier.weight(1f)) {
                        context.openUrl(PublicLinks.VENUS_REPO)
                    }
                }
                Spacer(Modifier.height(18.dp))

                InfoCard(
                    title = "这是什么？",
                    body = "HoYoGetLx（安全开源修改版）是一个在本机获取米家游戏抽卡分析链接的工具，提供账号登录与星铁游戏内获取两种入口。",
                )
                Spacer(Modifier.height(10.dp))
                InfoCard(
                    title = "安全版改动",
                    body = "• 已关闭 Cookies 导出功能。\n" +
                        "• 已彻底移除 ADB 获取入口及其界面、权限、依赖与说明，仅保留账号登录获取与星铁游戏内获取。\n" +
                        "• 1.2.0 起精简外观设置：界面固定为 Material Design 3，外观仅保留极夜 / 白昼 / 跟随系统；主题色支持系统壁纸取色与自定义颜色，不再申请存储权限。\n" +
                        "• 账号凭证、UID 相关列表与设备标识使用 Android Keystore + AES-256-GCM 加密后落盘；系统备份已关闭。\n" +
                        "• 应用自身日志在发布包中不输出；剪贴板内容标记为敏感；主界面与普通页面允许截屏，仅登录弹层、用户管理、抽卡链接结果、账号验证等敏感界面禁止截屏与录屏。\n" +
                        "• 不包含自有后端、统计或广告 SDK；不会上传抽卡链接或账号凭证。\n" +
                        "• 已移除上游公告、更新检查、反馈与教程等网络入口。\n" +
                        "• 默认纯白/中性灰主题与克莱因蓝强调色，去除默认紫色调。",
                )
                Spacer(Modifier.height(10.dp))
                InfoCard(
                    title = "与原版的关系",
                    body = "尽管应用名与包名沿用原版 HoYoGetLx，本软件仍是独立的安全开源修改版，不是原版官方更新。" +
                        "它不是原版 HoYoGet 或 HoYoGet Next 的官方版本。" +
                        "它基于 VanillaNahida/HoYoGet-Next（GPL-3.0）的 Kotlin + Compose 实现定制，" +
                        "仅保留账号登录获取与星铁游戏内获取两个入口。\n\n" +
                        "原版 HoYoGet 作者：masm611、TRIM5829。\n" +
                        "HoYoGet Next 重写与维护：VanillaNahida。\n" +
                        "星铁获取链路参考：jimmylizz/SRGachaLink、MuxiaoWF/Venus（C 层源自 NetGuard）。\n\n" +
                        "本项目同样按 GPL-3.0 发布，请遵守相应开源许可。",
                )
                Spacer(Modifier.height(10.dp))
                InfoCard(
                    title = "版权声明",
                    body = "© 2024–2026 masm611 & TRIM5829（原版 HoYoGet）\n" +
                        "© 2026 VanillaNahida（本fork版重写作者）\n" +
                        "星铁获取实现参考 jimmylizz/SRGachaLink、MuxiaoWF/Venus 与 NetGuard 贡献者\n" +
                        "游戏素材与商标归 miHoYo 所有，本应用与米哈游无隶属关系。",
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    "本构建未配置自有服务器；开源许可、隐私说明与免责声明见项目根目录文档。",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                QrCard(
                    title = "赞赏开发者",
                    caption = "如果这个工具对你有帮助，欢迎扫码赞赏支持（完全自愿）",
                    entries = listOf(
                        QrEntry(
                            label = "",
                            imageRes = R.drawable.about_donate_qr,
                            imageDescription = "赞赏开发者二维码",
                            aspectRatio = 1263f / 1263f,
                        ),
                    ),
                )
                Spacer(Modifier.height(10.dp))
                QrCard(
                    title = "关注我",
                    caption = "更多动态与分享，欢迎在抖音、快手关注我",
                    entries = listOf(
                        QrEntry(
                            label = "抖音",
                            imageRes = R.drawable.about_douyin_qr,
                            imageDescription = "抖音关注二维码",
                            aspectRatio = 1239f / 1262f,
                        ),
                        QrEntry(
                            label = "快手",
                            imageRes = R.drawable.about_kuaishou_qr,
                            imageDescription = "快手关注二维码",
                            aspectRatio = 1116f / 1489f,
                        ),
                    ),
                )
                Spacer(Modifier.height(28.dp))
            }
        }
    }

    @Composable
    private fun EntryCard(title: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
        Card(
            modifier = modifier,
            colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors(),
            onClick = onClick,
        ) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(title, style = MiuixTheme.textStyles.body1, textAlign = TextAlign.Center)
            }
        }
    }

    @Composable
    private fun InfoCard(title: String, body: String) {
        Card(
            Modifier.fillMaxWidth(),
            colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors(),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(title, style = MiuixTheme.textStyles.title4)
                Spacer(Modifier.height(8.dp))
                Text(body, style = MiuixTheme.textStyles.footnote1)
            }
        }
    }

    private data class QrEntry(
        val label: String,
        val imageRes: Int,
        val imageDescription: String,
        val aspectRatio: Float,
    )

    @Composable
    private fun QrCard(title: String, caption: String, entries: List<QrEntry>) {
        Card(
            Modifier.fillMaxWidth(),
            colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors(),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(title, style = MiuixTheme.textStyles.title4)
                Spacer(Modifier.height(4.dp))
                Text(
                    caption,
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                )
                entries.forEach { entry ->
                    Spacer(Modifier.height(14.dp))
                    if (entry.label.isNotBlank()) {
                        Text(entry.label, style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                    }
                    Image(
                        painter = painterResource(entry.imageRes),
                        contentDescription = entry.imageDescription,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .width(240.dp)
                            .aspectRatio(entry.aspectRatio)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                }
            }
        }
    }
}
