package com.vanillanahida.hoyogetnext.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.vanillanahida.hoyogetnext.ui.components.LinkResultDialog
import com.vanillanahida.hoyogetnext.ui.components.copyToClipboard
import com.vanillanahida.hoyogetnext.ui.components.ActionRow
import com.vanillanahida.hoyogetnext.ui.components.StarRailNoticeDialog
import com.vanillanahida.hoyogetnext.ui.security.ScreenshotPolicy
import com.vanillanahida.hoyogetnext.ui.security.SensitiveScreen
import com.vanillanahida.hoyogetnext.ui.theme.LocalAccent
import com.vanillanahida.hoyogetnext.vm.AppViewModel
import com.vanillanahida.hoyogetnext.ui.components.style.BasicComponent
import com.vanillanahida.hoyogetnext.ui.components.style.Card
import com.vanillanahida.hoyogetnext.ui.components.style.CardDefaults
import com.vanillanahida.hoyogetnext.ui.components.style.Icon
import com.vanillanahida.hoyogetnext.ui.components.style.IconButton
import com.vanillanahida.hoyogetnext.ui.components.style.Scaffold
import com.vanillanahida.hoyogetnext.ui.components.style.Text
import com.vanillanahida.hoyogetnext.ui.components.style.TopAppBar
import com.vanillanahida.hoyogetnext.ui.components.style.SuperBottomSheet
import com.vanillanahida.hoyogetnext.ui.components.style.SuperDialog
import com.vanillanahida.hoyogetnext.ui.components.style.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.icons.useful.*
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun HomeScreen(
    vm: AppViewModel,
    onOpenSettings: () -> Unit,
    onOpenWeb: (String, String) -> Unit,
) {
    val context = LocalContext.current
    val settings = vm.userSettings
    val defaultPage by settings.defaultPage.collectAsStateWithLifecycle()
    val showUrl by settings.showUrl.collectAsStateWithLifecycle()
    val jumpToWx by settings.jumpToWx.collectAsStateWithLifecycle()
    val starRailNoticeShown by settings.starRailNoticeShown.collectAsStateWithLifecycle()
    val link by vm.linkResult.collectAsStateWithLifecycle()
    val users by vm.users.collectAsStateWithLifecycle()
    val selectedMid by vm.selectedMid.collectAsStateWithLifecycle()

    val currentUser = users.firstOrNull { it.mid == selectedMid }
    val greeting = remember(currentUser?.nickname, currentUser?.mid) {
        val name = currentUser?.nickname.orEmpty()
        if (currentUser != null && name.isNotBlank() && !name.startsWith("[")) {
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            val period = when {
                hour in 5..10 -> "早上好"
                hour in 11..12 -> "中午好"
                hour in 13..17 -> "下午好"
                else -> "晚上好"
            }
            "$period，$name"
        } else {
            "HoYoGetLx"
        }
    }

    // 冷启动时 defaultPage 的 StateFlow 可能还是默认值 0，直接用已落盘的快照决定起始页。
    val pagerStartPage = (settings.savedDefaultPage() ?: defaultPage).coerceIn(0, 1)
    val pagerState = rememberPagerState(initialPage = pagerStartPage) { 2 }
    // 主界面（账号登录获取页、星铁获取页）始终允许截屏。
    // 仅在抽卡链接结果出现时临时禁止截屏；登录弹层与结果弹层还会单独启用安全策略。
    SensitiveScreen(
        owner = "home-sensitive",
        enabled = ScreenshotPolicy.isSensitiveHomeState(link != null),
    )
    val scope = rememberCoroutineScope()
    val showMore = remember { mutableStateOf(false) }
    val showHelp = remember { mutableStateOf(false) }
    // 检测到已登录账号时弹一次「星铁取链受限」说明弹窗；确认后持久化，之后不再提示。
    val showStarRailNotice = remember { mutableStateOf(false) }
    // 本次会话内是否已弹过，避免确认与偏好落盘之间重复弹出。
    val starRailNoticeHandled = remember { mutableStateOf(false) }
    val loggedIn = currentUser != null
    androidx.compose.runtime.LaunchedEffect(loggedIn, starRailNoticeShown) {
        if (loggedIn && !starRailNoticeShown && !starRailNoticeHandled.value) {
            showStarRailNotice.value = true
        }
    }

    val tabs = listOf("账号登录获取", "游戏抓包获取")
    val subtitles = listOf("原神 | 绝区零", "崩坏：星穹铁道")

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            // 问候语里的昵称可能很长：单行显示，超出宽度时自动横向滚动
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    // 状态栏下再留一点空隙，避免标题贴着状态栏
                    .padding(top = 10.dp)
                    .height(56.dp)
                    .padding(start = 20.dp, end = 4.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                Text(
                    text = greeting,
                    style = MiuixTheme.textStyles.title4,
                    color = MiuixTheme.colorScheme.onBackground,
                    maxLines = 1,
                    modifier = Modifier
                        .weight(1f)
                        .basicMarquee(),
                )
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        MiuixIcons.Useful.Settings,
                        contentDescription = "设置",
                        modifier = Modifier.size(22.dp),
                        tint = MiuixTheme.colorScheme.onBackground,
                    )
                }
                IconButton(onClick = { showMore.value = true }) {
                    Icon(
                        MiuixIcons.Useful.More,
                        contentDescription = "更多",
                        modifier = Modifier.size(22.dp),
                        tint = MiuixTheme.colorScheme.onBackground,
                    )
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                tabs.forEachIndexed { index, label ->
                    ModeCard(
                        label = label,
                        subtitle = subtitles[index],
                        selected = pagerState.currentPage == index,
                        modifier = Modifier.weight(1f),
                        onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(0.dp),
                pageSpacing = 0.dp,
            ) { page ->
                when (page) {
                    0 -> AccountModeScreen(vm, onOpenWeb)
                    else -> CaptureModeScreen(vm)
                }
            }
        }
    }

    SuperBottomSheet(show = showMore, title = "更多", onDismissRequest = { showMore.value = false }, backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            MoreItem("安全与隐私说明") {
                showMore.value = false
                showHelp.value = true
            }
            MoreItem("关于 HoYoGetLx") {
                showMore.value = false
                context.startActivity(android.content.Intent(context, com.vanillanahida.hoyogetnext.ui.about.AboutActivity::class.java))
            }
            MoreItem("设置") {
                showMore.value = false
                onOpenSettings()
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    SuperDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = showHelp,
        title = "安全与隐私说明",
        onDismissRequest = { showHelp.value = false },
    ) {
        Column {
            Text(
                text = "HoYoGetLx（安全开源修改版）是一个在本机获取米家游戏抽卡分析链接的工具，包含账号登录与星铁游戏内获取两种入口。\n\n" +
                    "本版本已关闭 Cookies 导出功能，不上传抽卡链接或账号凭证，不采集统计或广告数据；账号凭证与设备标识经 Android Keystore 加密后仅保存在本机，抽卡链接只显示在当前会话与系统剪贴板中。\n\n" +
                    "请只处理本人账号，并妥善保管抽卡链接与登录凭证。",
                style = MiuixTheme.textStyles.footnote1,
            )
            Spacer(Modifier.height(12.dp))
            ActionRow(
                primary = "知道了",
                onPrimary = { showHelp.value = false },
            )
        }
    }

    LinkResultDialog(
        url = link?.url,
        showUrl = showUrl,
        showJump = jumpToWx && link != null,
        gameHint = link?.gameHint.orEmpty(),
        sourceLabel = link?.source?.label.orEmpty(),
        onCopy = {
            link?.let {
                context.copyToClipboard(it.url)
                vm.toast("已复制到剪贴板")
            }
        },
        onJump = {
            if (!com.vanillanahida.hoyogetnext.core.WeChat.isInstalled(context)) {
                vm.toast("未安装微信")
            } else {
                val target = settings.jumpTarget.value
                if (!com.vanillanahida.hoyogetnext.core.WeChat.open(context, target)) {
                    vm.toast("无法打开微信")
                }
            }
        },
        onDismiss = { vm.clearLink() },
    )

    // 星铁取链受限说明：倒计时结束前不可关闭，确认后不再提示。
    StarRailNoticeDialog(
        show = { showStarRailNotice.value },
        onAcknowledge = {
            showStarRailNotice.value = false
            starRailNoticeHandled.value = true
            settings.setStarRailNoticeShown(true)
        },
    )
}

@Composable
fun ModeCard(
    label: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val accent = LocalAccent.current
    Card(
        modifier = modifier,
        onClick = onClick,
        colors = if (selected) {
            CardDefaults.defaultColors(
                color = MiuixTheme.colorScheme.primary.copy(alpha = 0.16f),
                contentColor = MiuixTheme.colorScheme.onSurface,
            )
        } else CardDefaults.defaultColors(),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                label,
                style = MiuixTheme.textStyles.footnote1,
                color = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            Text(
                subtitle,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MoreItem(title: String, onClick: () -> Unit) {
    BasicComponent(
        title = title,
        onClick = onClick,
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    )
}
