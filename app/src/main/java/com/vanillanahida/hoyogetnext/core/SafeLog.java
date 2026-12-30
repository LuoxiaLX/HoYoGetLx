package com.vanillanahida.hoyogetnext.core;

import android.util.Log;

import com.vanillanahida.hoyogetnext.BuildConfig;

/**
 * 安全版日志出口：发布包不写 logcat，仅 Debug 构建输出。
 *
 * <p>调用方仍不得把账号、UID、Cookie、token、authkey、抽卡链接或抓包密钥
 * 作为日志参数传入；这里的开关只是最后一道防线。</p>
 */
public final class SafeLog {
    private SafeLog() {
    }

    public static void d(String tag, String message) {
        if (BuildConfig.DEBUG) Log.d(tag, message);
    }

    public static void i(String tag, String message) {
        if (BuildConfig.DEBUG) Log.i(tag, message);
    }

    public static void i(String tag, String message, Throwable throwable) {
        if (BuildConfig.DEBUG) Log.i(tag, message, throwable);
    }

    public static void w(String tag, String message) {
        if (BuildConfig.DEBUG) Log.w(tag, message);
    }

    public static void w(String tag, String message, Throwable throwable) {
        if (BuildConfig.DEBUG) Log.w(tag, message, throwable);
    }

    public static void e(String tag, String message) {
        if (BuildConfig.DEBUG) Log.e(tag, message);
    }

    public static void e(String tag, String message, Throwable throwable) {
        if (BuildConfig.DEBUG) Log.e(tag, message, throwable);
    }
}
