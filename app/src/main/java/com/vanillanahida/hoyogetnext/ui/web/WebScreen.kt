package com.vanillanahida.hoyogetnext.ui.web

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.vanillanahida.hoyogetnext.ui.components.copyToClipboard
import com.vanillanahida.hoyogetnext.ui.components.style.Icon
import com.vanillanahida.hoyogetnext.ui.components.style.IconButton
import com.vanillanahida.hoyogetnext.ui.components.style.MenuButton
import com.vanillanahida.hoyogetnext.ui.components.style.Scaffold
import com.vanillanahida.hoyogetnext.ui.components.style.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.icons.useful.Back
import top.yukonga.miuix.kmp.icon.icons.useful.More

/**
 * 应用内网页容器，用于展示帮助文档、用户协议与用户自定义页面。
 * 原版 HoYoGet 的「云游戏获取」曾在此通过 shouldInterceptRequest 拦截抽卡请求；
 * HoYoGetLx 已将该入口替换为星铁游戏内 VPN 抓包（见 CaptureModeScreen）。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebScreen(
    url: String,
    title: String,
    onBack: () -> Unit,
) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var pageTitle by remember { mutableStateOf(title) }
    // 当前页面的真实地址（跳转、重定向后都会变），菜单的「复制链接」「浏览器打开」都以它为准。
    var currentUrl by remember { mutableStateOf(url) }
    val context = androidx.compose.ui.platform.LocalContext.current

    BackHandler(enabled = true) {
        val wv = webView
        if (wv != null && wv.canGoBack()) wv.goBack() else onBack()
    }

    val webContent: @Composable (Modifier) -> Unit = { m ->
        AndroidView(
            modifier = m,
            onReset = null,
            onRelease = { view ->
                webView = null
                view.destroy()
            },
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = true
                    settings.cacheMode = android.webkit.WebSettings.LOAD_DEFAULT
                    settings.userAgentString = "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/120.0 Mobile Safari/537.36"
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            url?.let { currentUrl = it }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            url?.let { currentUrl = it }
                            view?.title?.takeIf { it.isNotBlank() }?.let { pageTitle = it }
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): Boolean {
                            val u = request?.url?.toString().orEmpty()
                            if (u.startsWith("weixin://") || u.startsWith("alipays://") || u.startsWith("intent://")) {
                                return runCatching {
                                    val intent = android.content.Intent.parseUri(u, android.content.Intent.URI_INTENT_SCHEME)
                                    intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    view?.context?.startActivity(intent)
                                    true
                                }.getOrDefault(true)
                            }
                            return false
                        }

                        override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                            super.doUpdateVisitedHistory(view, url, isReload)
                            // 单页应用用 pushState 改地址时不会触发 onPageStarted / onPageFinished。
                            url?.let { currentUrl = it }
                        }
                    }
                    loadUrl(url)
                    webView = this
                }
            },
            update = { wv -> if (wv.url != url) wv.loadUrl(url) },
        )
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                title = pageTitle,
                navigationIcon = {
                    IconButton(onClick = {
                        val wv = webView
                        if (wv != null && wv.canGoBack()) wv.goBack() else onBack()
                    }) {
                        Icon(MiuixIcons.Useful.Back, contentDescription = "返回", modifier = Modifier.size(22.dp))
                    }
                },
                actions = {
                    val isWebUrl = currentUrl.startsWith("http://") || currentUrl.startsWith("https://")
                    MenuButton(
                        items = listOf("刷新", "复制链接", "在系统浏览器中打开"),
                        contentDescription = "菜单",
                        icon = MiuixIcons.Useful.More,
                        // 本地占位页不是网页，浏览器打不开，置灰这一项。
                        disabledIndices = if (isWebUrl) emptySet() else setOf(2),
                        onSelectedIndexChange = { index ->
                            when (index) {
                                0 -> webView?.reload()
                                1 -> {
                                    context.copyToClipboard(currentUrl)
                                    android.widget.Toast.makeText(context, "已复制链接", android.widget.Toast.LENGTH_SHORT).show()
                                }
                                2 -> if (!openInBrowser(context, currentUrl)) {
                                    android.widget.Toast.makeText(context, "没有找到可以打开链接的应用", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                    )
                },
            )
        },
    ) { padding ->
        webContent(Modifier.fillMaxSize().padding(padding))
    }
}

/**
 * 用浏览器打开链接：优先普通的 ACTION_VIEW，交给用户在系统设置里选定的默认浏览器；
 * 只有系统找不到默认浏览器时才退回「浏览器类应用」。两步都失败时返回 false，由调用方提示。
 */
private fun openInBrowser(context: android.content.Context, url: String): Boolean {
    val uri = android.net.Uri.parse(url)
    val view = android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    if (runCatching { context.startActivity(view) }.isSuccess) return true
    val browser = android.content.Intent
        .makeMainSelectorActivity(android.content.Intent.ACTION_MAIN, android.content.Intent.CATEGORY_APP_BROWSER)
        .setData(uri)
        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching { context.startActivity(browser) }.isSuccess
}
