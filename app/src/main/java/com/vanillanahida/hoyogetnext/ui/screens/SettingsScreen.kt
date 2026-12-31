package com.vanillanahida.hoyogetnext.ui.screens

import android.webkit.CookieManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vanillanahida.hoyogetnext.core.UserSettings
import com.vanillanahida.hoyogetnext.ui.components.SectionTitle
import com.vanillanahida.hoyogetnext.ui.components.SettingRow
import com.vanillanahida.hoyogetnext.ui.theme.AccentColor
import com.vanillanahida.hoyogetnext.ui.theme.ThemeMode
import com.vanillanahida.hoyogetnext.vm.AppViewModel
import com.vanillanahida.hoyogetnext.ui.components.style.BasicComponent
import com.vanillanahida.hoyogetnext.ui.components.style.Button
import com.vanillanahida.hoyogetnext.ui.components.style.Card
import com.vanillanahida.hoyogetnext.ui.components.style.CheckIcon
import com.vanillanahida.hoyogetnext.ui.components.style.Icon
import com.vanillanahida.hoyogetnext.ui.components.style.IconButton
import com.vanillanahida.hoyogetnext.ui.components.style.Scaffold
import com.vanillanahida.hoyogetnext.ui.components.style.Slider
import com.vanillanahida.hoyogetnext.ui.components.style.Switch
import com.vanillanahida.hoyogetnext.ui.components.style.Text
import com.vanillanahida.hoyogetnext.ui.components.style.TextField
import com.vanillanahida.hoyogetnext.ui.components.style.TopAppBar
import com.vanillanahida.hoyogetnext.ui.components.style.SuperBottomSheet
import com.vanillanahida.hoyogetnext.ui.components.style.SuperDialog
import com.vanillanahida.hoyogetnext.ui.components.style.SuperDropdown
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.icons.useful.Back
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SettingsScreen(vm: AppViewModel, onBack: () -> Unit, onOpenTerms: () -> Unit) {
    val context = LocalContext.current
    val s = vm.userSettings
    val theme by s.theme.collectAsStateWithLifecycle()
    val accentValue by s.accentColor.collectAsStateWithLifecycle()
    val accentSource by s.accentSource.collectAsStateWithLifecycle()
    // 旧版「应用内背景取色」(0) 已随背景图功能移除，统一按自定义颜色显示。
    val accentSourceValue = UserSettings.normalizeAccentSource(accentSource)
    val showUrl by s.showUrl.collectAsStateWithLifecycle()
    val jump by s.jumpToWx.collectAsStateWithLifecycle()
    val defaultPage by s.defaultPage.collectAsStateWithLifecycle()

    var showReset by remember { mutableStateOf(false) }
    var cacheSizeText by remember {
        mutableStateOf("当前 " + com.vanillanahida.hoyogetnext.core.CacheManager.format(com.vanillanahida.hoyogetnext.core.CacheManager.size(context)))
    }
    val showClearCookies = remember { mutableStateOf(false) }
    var showColor by remember { mutableStateOf(false) }
    var showCustomUrl by remember { mutableStateOf(false) }
    var showJumpTarget by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                color = androidx.compose.ui.graphics.Color.Transparent,
                title = "设置",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(MiuixIcons.Useful.Back, contentDescription = "返回", modifier = Modifier.size(22.dp))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            SectionTitle("主题")
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors()) {
                Column {
                    SuperDropdown(
                        items = ThemeMode.entries.map { it.label },
                        selectedIndex = ThemeMode.of(theme).ordinal,
                        title = "外观",
                        summary = "当前为「" + ThemeMode.of(theme).label + "」",
                        onSelectedIndexChange = { s.setTheme(it) },
                    )
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(
                        title = "主题色",
                        summary = if (accentSourceValue == UserSettings.ACCENT_SOURCE_WALLPAPER) {
                            "系统壁纸取色"
                        } else {
                            "自定义 · " + AccentColor.of(accentValue).label
                        },
                        onClick = { showColor = true },
                        right = { Box(Modifier.size(22.dp).clip(CircleShape).background(MiuixTheme.colorScheme.primary)) },
                    )
                }
            }

            SectionTitle("全局设置")
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors()) {
                Column {
                    SettingRow(
                        title = "显示获取到的链接",
                        summary = "获取成功后，在弹窗中显示结果，无法自动复制到剪贴板的用户可开启，便于手动复制。",
                        right = { Switch(checked = showUrl, onCheckedChange = { s.setShowUrl(it) }) },
                    )
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(
                        title = "显示跳转按钮",
                        summary = "获取成功后，在弹窗中显示跳转按钮，点击后可快速跳转至微信或小程序。具体跳转目标可在下方设置。",
                        right = { Switch(checked = jump, onCheckedChange = { s.setJumpToWx(it) }) },
                    )
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(
                        title = "设置跳转目标",
                        summary = "设置在获取成功的弹窗中点击跳转按钮，会跳转到哪里。",
                        onClick = { showJumpTarget = true },
                    )
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SuperDropdown(
                        items = listOf("账号登录获取", "游戏抓包获取"),
                        selectedIndex = defaultPage.coerceIn(0, 1),
                        title = "默认页面",
                        summary = "开启应用时的初始页面，当前为「" + listOf("账号登录获取", "游戏抓包获取")[defaultPage.coerceIn(0, 1)] + "」",
                        onSelectedIndexChange = { s.setDefaultPage(it) },
                    )
                }
            }

            SectionTitle("清除数据")
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors()) {
                Column {
                    SettingRow(
                        title = "清除WebView的Cookies",
                        summary = "清除内置浏览器的 Cookies 与网页登录状态。本版本不提供 Cookies 导出功能。",
                        onClick = { showClearCookies.value = true },
                    )
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(
                        title = "清理缓存",
                        summary = cacheSizeText,
                        onClick = {
                            com.vanillanahida.hoyogetnext.core.CacheManager.clear(context)
                            cacheSizeText = "已清理 · 当前 " + com.vanillanahida.hoyogetnext.core.CacheManager.format(
                                com.vanillanahida.hoyogetnext.core.CacheManager.size(context),
                            )
                            Toast.makeText(context, "缓存已清理", Toast.LENGTH_SHORT).show()
                        },
                    )
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(
                        title = "重置应用",
                        summary = "删除一切用户数据，并将应用恢复到初始状态，重置完成后，应用将重新启动。",
                        onClick = { showReset = true },
                    )
                }
            }

            SectionTitle("其他")
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors()) {
                Column {
                    SettingRow(title = "关于", onClick = {
                        context.startActivity(android.content.Intent(context, com.vanillanahida.hoyogetnext.ui.about.AboutActivity::class.java))
                    })
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(title = "使用自定义页面", summary = "输入 URL 后在内置浏览器中打开", onClick = { showCustomUrl = true })
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(title = "用户协议、隐私说明与免责声明", onClick = onOpenTerms)
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    if (showReset) {
        ResetDialog(
            onDismiss = { showReset = false },
            onConfirm = {
                showReset = false
                vm.resetAll { vm.toast("重置成功，请重启 HoYoGetLx") }
            },
        )
    }
    if (showColor) {
        ColorPickerDialog(
            current = accentValue,
            source = accentSourceValue,
            onDismiss = { showColor = false },
            onSource = { s.setAccentSource(it) },
            onPick = {
                s.setAccentSource(UserSettings.ACCENT_SOURCE_CUSTOM)
                s.setAccentColor(it)
                showColor = false
            },
        )
    }
    if (showClearCookies.value) {
        ClearCookiesDialog(
            onDismiss = { showClearCookies.value = false },
            onConfirm = {
                showClearCookies.value = false
                runCatching {
                    CookieManager.getInstance().removeAllCookies(null)
                    CookieManager.getInstance().flush()
                }
                vm.toast("清除成功")
            },
        )
    }
    if (showCustomUrl) {
        CustomUrlDialog(onDismiss = { showCustomUrl = false }, onOpen = { url -> vm.openWeb(url, "自定义页面") })
    }
    if (showJumpTarget) {
        JumpTargetSheet(vm = vm, onDismiss = { showJumpTarget = false })
    }
}

@Composable
private fun ResetDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val show = remember { mutableStateOf(true) }
    SuperDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "重置应用",
        summary = "确认要清除本地数据并重置到初始状态吗？注意，清除后将无法恢复！",
        onDismissRequest = {
            show.value = false
            onDismiss()
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(colors = com.vanillanahida.hoyogetnext.ui.components.style.ButtonDefaults.buttonColorsPrimary(), onClick = onConfirm, modifier = Modifier.weight(1f)) {
                Text("确定", style = MiuixTheme.textStyles.button)
            }
            TextButton("取消", onClick = {
                show.value = false
                onDismiss()
            }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun CustomUrlDialog(onDismiss: () -> Unit, onOpen: (String) -> Unit) {
    val show = remember { mutableStateOf(true) }
    var url by remember { mutableStateOf("") }
    SuperDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "使用自定义页面",
        summary = "输入 URL",
        onDismissRequest = {
            show.value = false
            onDismiss()
        },
    ) {
        Column {
            TextField(value = url, onValueChange = { url = it }, label = "输入 URL")
            Spacer(Modifier.height(10.dp))
            Button(colors = com.vanillanahida.hoyogetnext.ui.components.style.ButtonDefaults.buttonColorsPrimary(), onClick = {
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    show.value = false
                    onDismiss()
                    onOpen(url)
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text("进入", style = MiuixTheme.textStyles.button)
            }
        }
    }
}

@Composable
private fun JumpTargetSheet(vm: AppViewModel, onDismiss: () -> Unit) {
    val show = remember { mutableStateOf(true) }
    val targets by vm.jumpTargets.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(Unit) { vm.loadJumpTargets() }
    SuperBottomSheet(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "选择跳转目标",
        onDismissRequest = {
            show.value = false
            onDismiss()
        },
    ) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            if (targets.isEmpty()) {
                Text(
                    "正在加载列表……",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(16.dp),
                )
            } else {
                targets.forEach { t ->
                    BasicComponent(
                        title = t.name,
                        onClick = {
                            vm.setJumpTarget(t.path)
                            show.value = false
                            onDismiss()
                        },
                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
            Text(
                "目前仅支持部分小程序，我们正积极与其他小程序沟通对接",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Composable
private fun ColorPickerDialog(
    current: Long,
    source: Int,
    onDismiss: () -> Unit,
    onSource: (Int) -> Unit,
    onPick: (Long) -> Unit,
) {
    val show = remember { mutableStateOf(true) }
    val base = androidx.compose.ui.graphics.Color(current)
    var r by remember { mutableStateOf(base.red) }
    var g by remember { mutableStateOf(base.green) }
    var b by remember { mutableStateOf(base.blue) }
    val custom = androidx.compose.ui.graphics.Color(r, g, b)
    SuperDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "主题色",
        summary = "选择主题色来源",
        onDismissRequest = {
            show.value = false
            onDismiss()
        },
    ) {
        Column {
            // 背景图功能移除后只剩系统壁纸取色；其余通过下方预设 / 自定义颜色选择。
            Row(
                Modifier.fillMaxWidth().clickable { onSource(1) }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(22.dp).clip(CircleShape).background(MiuixTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                    if (source == 1) {
                        CheckIcon(
                            modifier = Modifier.size(16.dp),
                            tint = androidx.compose.ui.graphics.Color.White,
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("系统壁纸取色", style = MiuixTheme.textStyles.body1)
                    Text(
                        "从系统壁纸提取主题色（Android 12+；不可用时保留当前自定义颜色）",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider()
            Spacer(Modifier.height(10.dp))
            Text("预设颜色", style = MiuixTheme.textStyles.body1)
            AccentColor.entries.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { item ->
                        Column(
                            Modifier.weight(1f).clickable { onPick(item.argb) }.padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier.size(30.dp).clip(CircleShape).background(item.color),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (item.argb == current && source == 2) {
                                    CheckIcon(
                                        modifier = Modifier.size(16.dp),
                                        tint = androidx.compose.ui.graphics.Color.White,
                                    )
                                }
                            }
                            Text(item.label, style = MiuixTheme.textStyles.footnote2, maxLines = 1)
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Spacer(Modifier.height(10.dp))
            com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider()
            Spacer(Modifier.height(10.dp))
            Text("自定义颜色", style = MiuixTheme.textStyles.body1)
            listOf("R" to r, "G" to g, "B" to b).forEach { (label, value) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    Slider(
                        value = value,
                        onValueChange = { v ->
                            when (label) { "R" -> r = v; "G" -> g = v; else -> b = v }
                        },
                        modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                    )
                    Text(
                        (value * 255).toInt().toString(),
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(custom))
                Spacer(Modifier.width(12.dp))
                Text(String.format("#%02X%02X%02X", (r * 255).toInt(), (g * 255).toInt(), (b * 255).toInt()), style = MiuixTheme.textStyles.footnote1)
                Spacer(Modifier.weight(1f))
                com.vanillanahida.hoyogetnext.ui.components.style.TextButton(text = "使用此颜色", onClick = {
                    onPick(
                        (0xFFL shl 24) or
                            ((r * 255).toInt().toLong() shl 16) or
                            ((g * 255).toInt().toLong() shl 8) or
                            (b * 255).toInt().toLong(),
                    )
                })
            }
            Spacer(Modifier.height(6.dp))
            TextButton("关闭", onClick = {
                show.value = false
                onDismiss()
            }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun TextButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    com.vanillanahida.hoyogetnext.ui.components.style.TextButton(text = text, onClick = onClick, modifier = modifier)
}
@Composable
private fun ClearCookiesDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val show = remember { mutableStateOf(true) }
    SuperDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "清除Cookies",
        summary = "清除内置浏览器的 Cookies 与网页登录状态。本版本不提供 Cookies 导出功能。确定要清除吗？",
        onDismissRequest = {
            show.value = false
            onDismiss()
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                colors = com.vanillanahida.hoyogetnext.ui.components.style.ButtonDefaults.buttonColorsPrimary(),
                onClick = {
                    show.value = false
                    onConfirm()
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("确定", style = MiuixTheme.textStyles.button)
            }
            TextButton("取消", onClick = {
                show.value = false
                onDismiss()
            }, modifier = Modifier.weight(1f))
        }
    }
}
