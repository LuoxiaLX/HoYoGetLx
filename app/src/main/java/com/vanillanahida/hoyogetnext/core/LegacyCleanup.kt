package com.vanillanahida.hoyogetnext.core

import android.content.Context
import java.io.File

/**
 * 1.2.0 移除了随机壁纸与自定义背景图片功能。
 * 升级安装时清理旧版本留在 filesDir 的图片缓存，避免不再使用的个人图片继续占用空间。
 */
object LegacyCleanup {
    private val REMOVED_BACKGROUND_FILES = listOf("wallpaper", "bgimg")

    fun deleteRemovedBackgroundFiles(context: Context) {
        REMOVED_BACKGROUND_FILES.forEach { name ->
            runCatching { File(context.filesDir, name).delete() }
        }
    }
}
