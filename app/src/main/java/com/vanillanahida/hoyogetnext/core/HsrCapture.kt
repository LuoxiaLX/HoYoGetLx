package com.vanillanahida.hoyogetnext.core

import android.content.Context
import com.muxiao.Venus.Link.CaptureService
import java.net.URLEncoder

/** 星铁游戏内抓包相关的纯逻辑与渠道信息。 */
object HsrCapture {
    const val CHANNEL_CN = "cn"
    const val CHANNEL_BILI = "bilibili"
    const val CHANNEL_GLOBAL = "global"

    data class InstalledGame(
        val packageName: String,
        val label: String,
        val channel: String,
    )

    val knownGames = listOf(
        InstalledGame("com.miHoYo.hkrpg", "崩坏：星穹铁道（国服）", CHANNEL_CN),
        InstalledGame("com.miHoYo.hkrpg.bilibili", "崩坏：星穹铁道（B 服）", CHANNEL_BILI),
        InstalledGame("com.HoYoverse.hkrpgoversea", "崩坏：星穹铁道（国际服）", CHANNEL_GLOBAL),
    )

    /** 返回设备上已安装且可启动的星铁渠道包，顺序与已知渠道一致。 */
    fun installedGames(context: Context): List<InstalledGame> {
        val pm = context.packageManager
        return knownGames.filter { game ->
            runCatching { pm.getLaunchIntentForPackage(game.packageName) != null }.getOrDefault(false)
        }
    }

    /**
     * 拼出抽卡记录 URL。authkey 是服务端下发的 URL-safe 字符串，必须整体做
     * 查询参数转义，否则其中的 '+'、'/'、'=' 会被服务端按错误值解析。
     */
    fun buildUrl(authkey: String, channel: String): String {
        val global = channel == CHANNEL_GLOBAL
        val base = if (global) {
            "https://public-operation-hkrpg.hoyoverse.com/common/gacha_record/api/getGachaLog?" +
                "authkey_ver=1&sign_type=2&auth_appid=webview_gacha&lang=en-us&authkey="
        } else {
            "https://public-operation-hkrpg.mihoyo.com/common/gacha_record/api/getGachaLog?" +
                "authkey_ver=1&sign_type=2&auth_appid=webview_gacha&lang=zh-cn&authkey="
        }
        val biz = when (channel) {
            CHANNEL_BILI -> "hkrpg_bilibili"
            CHANNEL_GLOBAL -> "hkrpg_global"
            else -> "hkrpg_cn"
        }
        return base + URLEncoder.encode(authkey, "UTF-8") +
            "&game_biz=" + biz + "&page=1&size=20&gacha_type=11&end_id=0"
    }

    fun channelLabel(channel: String): String = when (channel) {
        CHANNEL_BILI -> "B 服"
        CHANNEL_GLOBAL -> "国际服"
        else -> "国服"
    }

    /** 把抓包服务广播里的 channel 规范化为本对象的常量。 */
    fun normalizeChannel(channel: String?): String = when (channel) {
        CaptureService.CHANNEL_BILI -> CHANNEL_BILI
        CaptureService.CHANNEL_GLOBAL -> CHANNEL_GLOBAL
        else -> CHANNEL_CN
    }
}
