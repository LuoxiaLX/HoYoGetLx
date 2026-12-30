package com.muxiao.Venus.Link;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import com.vanillanahida.hoyogetnext.core.SafeLog;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 星穹铁道 KCP 初始密钥表。
 *
 * <p>内置 assets/hsr.json 作为离线底表；启动抓包时后台尝试从社区维护的
 * stardb-exporter 仓库更新（GitHub Raw + jsDelivr 兜底），仅接受可 Base64 解码为
 * 4096 字节的条目。更新结果以「相对内置表的差量」保存在应用私有 SharedPreferences。
 * 不发送任何账号 Cookie、authkey 或设备标识。</p>
 *
 * <p>密钥表来源：juliuskreutz/stardb-exporter（社区维护）。本类改写自
 * MuxiaoWF/Venus 的 HsrKeyStore（GPL-3.0）。</p>
 */
public final class HsrKeyStore {
    private static final String TAG = "HsrKeyStore";
    private static final int KEY_BYTES = 4096;
    private static final long PROACTIVE_INTERVAL_MS = 24 * 60 * 60 * 1000L;
    private static final long MISS_RETRY_MS = 10 * 60 * 1000L;
    private static final String PREFS = "hoyogetlx_hsr_keys";
    private static final String PREF_DIFF = "diff";
    private static final String PREF_TIME = "last_success";
    private static final String[] SOURCE_URLS = {
            "https://raw.githubusercontent.com/juliuskreutz/stardb-exporter/refs/heads/master/keys/hsr.json",
            "https://cdn.jsdelivr.net/gh/juliuskreutz/stardb-exporter@master/keys/hsr.json"
    };

    private static final Object initLock = new Object();
    private static final AtomicBoolean fetching = new AtomicBoolean(false);
    private static final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "HsrKeyUpdate");
        t.setDaemon(true);
        return t;
    });
    private static volatile JSONObject table;
    private static volatile long lastMissRequestMs;

    private HsrKeyStore() {
    }

    /** 按协议版本号查询初始密钥；表里没有时返回 null。 */
    public static String getKey(Context context, String version) {
        if (table == null) {
            synchronized (initLock) {
                if (table == null) table = loadRuntimeTable(context.getApplicationContext());
            }
        }
        if (table == null || table.isNull(version)) return null;
        return table.optString(version, null);
    }

    public static void checkForUpdateAsync(Context context, boolean force) {
        checkForUpdateAsync(context, force, null);
    }

    /**
     * 后台检查密钥表。force=true 用于抓包时发现未知版本的即时补拉，
     * 以 {@code MISS_RETRY_MS} 限频；force=false 为启动后的常规检查（24 小时一次）。
     * {@code onSettled} 仅在本轮确实发起网络请求并结束后回调。
     */
    public static void checkForUpdateAsync(Context context, boolean force, Runnable onSettled) {
        long now = System.currentTimeMillis();
        if (force) {
            if (now - lastMissRequestMs < MISS_RETRY_MS) return;
            lastMissRequestMs = now;
        } else if (now - getLastSuccessMs(context) < PROACTIVE_INTERVAL_MS) {
            return;
        }
        if (!fetching.compareAndSet(false, true)) return;
        final Context app = context.getApplicationContext();
        executor.execute(() -> {
            try {
                updateFromWeb(app);
            } catch (Throwable t) {
                SafeLog.w(TAG, "update hsr keys failed", t);
            } finally {
                fetching.set(false);
                if (onSettled != null) {
                    try {
                        onSettled.run();
                    } catch (Throwable t) {
                        SafeLog.w(TAG, "onSettled failed", t);
                    }
                }
            }
        });
    }

    private static void updateFromWeb(Context context) {
        for (String source : SOURCE_URLS) {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(source);
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(8000);
                conn.setRequestMethod("GET");
                conn.setRequestProperty("User-Agent", "HoYoGetLx/1.1");
                conn.setRequestProperty("Accept", "application/json");
                if (conn.getResponseCode() != 200) continue;
                String body;
                try (InputStream in = conn.getInputStream();
                     BufferedReader reader = new BufferedReader(
                             new InputStreamReader(in, StandardCharsets.UTF_8))) {
                    StringBuilder sb = new StringBuilder();
                    char[] buf = new char[4096];
                    int n;
                    while ((n = reader.read(buf)) > 0) {
                        sb.append(buf, 0, n);
                        if (sb.length() > 512 * 1024) break;
                    }
                    body = sb.toString();
                }
                JSONObject valid = filterValid(new JSONObject(body));
                if (valid.length() == 0) continue;
                mergeAndPersist(context, valid);
                SafeLog.i(TAG, "updated " + valid.length() + " hsr keys from " + source);
                return;
            } catch (Throwable t) {
                SafeLog.w(TAG, "fetch hsr keys failed: " + source, t);
            } finally {
                if (conn != null) conn.disconnect();
            }
        }
    }

    private static void mergeAndPersist(Context context, JSONObject valid) throws Exception {
        synchronized (initLock) {
            if (table == null) table = loadRuntimeTable(context);
            Iterator<String> keys = valid.keys();
            while (keys.hasNext()) {
                String version = keys.next();
                table.put(version, valid.getString(version));
            }
            JSONObject assets = loadAssets(context);
            JSONObject diff = new JSONObject();
            Iterator<String> it = table.keys();
            while (it.hasNext()) {
                String version = it.next();
                String value = table.optString(version, "");
                if (!value.equals(assets.optString(version, ""))) diff.put(version, value);
            }
            SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            prefs.edit()
                    .putString(PREF_DIFF, diff.toString())
                    .putLong(PREF_TIME, System.currentTimeMillis())
                    .apply();
        }
    }

    private static long getLastSuccessMs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(PREF_TIME, 0L);
    }

    private static JSONObject loadRuntimeTable(Context context) {
        JSONObject merged = loadAssets(context);
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String raw = prefs.getString(PREF_DIFF, "");
        if (raw != null && !raw.isEmpty()) {
            try {
                JSONObject diff = filterValid(new JSONObject(raw));
                Iterator<String> it = diff.keys();
                while (it.hasNext()) {
                    String version = it.next();
                    merged.put(version, diff.getString(version));
                }
            } catch (Throwable t) {
                SafeLog.w(TAG, "load persisted hsr keys failed", t);
            }
        }
        return merged;
    }

    private static JSONObject loadAssets(Context context) {
        try (InputStream in = context.getAssets().open("hsr.json");
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(in, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            return new JSONObject(sb.toString());
        } catch (Throwable t) {
            SafeLog.e(TAG, "load assets hsr.json failed", t);
            return new JSONObject();
        }
    }

    /** 仅保留版本号为纯数字、密钥可解码为 4096 字节的条目。 */
    private static JSONObject filterValid(JSONObject input) {
        JSONObject out = new JSONObject();
        Iterator<String> it = input.keys();
        while (it.hasNext()) {
            String version = it.next();
            try {
                if (!version.matches("\\d{1,10}")) continue;
                String value = input.getString(version);
                byte[] decoded = Base64.decode(value, Base64.DEFAULT);
                if (decoded == null || decoded.length != KEY_BYTES) continue;
                out.put(version, value);
            } catch (Throwable ignored) {
            }
        }
        return out;
    }
}
