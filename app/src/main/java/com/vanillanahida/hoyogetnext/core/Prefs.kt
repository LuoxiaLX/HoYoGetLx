package com.vanillanahida.hoyogetnext.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 一个偏好键：名字、默认值。类型由默认值决定。
 * [encrypted] 为 true 的字符串字段在落盘前经 Android Keystore + AES-GCM 加密。
 */
class PrefKey<T : Any>(val name: String, val default: T, val encrypted: Boolean = false)

/**
 * 本地偏好。安全版合并为一个 DataStore；其中账号、UID 相关列表与设备标识
 * 通过 [PrefKey.encrypted] 在落盘前加密。
 */
object PrefKeys {
    val mid = PrefKey("mid", "x", encrypted = true)
    val stoken = PrefKey("stoken", "x", encrypted = true)
    val randomId = PrefKey("randomID", "x", encrypted = true)
    val showUrl = PrefKey("showUrlSwitchState", false)
    val jumpToWx = PrefKey("jumpToWxSwitchState", true)
    val fp = PrefKey("fp", "", encrypted = true)
    val userList = PrefKey("userList", "{}", encrypted = true)
    val gameAccountList = PrefKey("gameAccountList", "[]", encrypted = true)
    val getUrlCount = PrefKey("getUrlCount", 0)
    val androidId = PrefKey("androidId", "", encrypted = true)
    val fpSeedId = PrefKey("fpSeedId", "x", encrypted = true)
    val fpSeedTime = PrefKey("fpSeedTime", 0L)
    val starRailNoticeShown = PrefKey("starRailNoticeShown", false)
    val defaultPage = PrefKey("defaultPage", 0)
    val interfaceStyle = PrefKey("interfaceStyle", 1)
    /** HoYoGetLx 默认白昼外观，与 HoYoGet 的浅色界面保持一致；背景图模式仍可在设置中开启。 */
    val theme = PrefKey("theme", 1)
    val bgImgDark = PrefKey("bgImgDark", true)
    val bgImgColor = PrefKey("bgImgColor", 0L)
    val rgbSpeed = PrefKey("rgbSpeed", 1.0f)
    val cardAlphaNormal = PrefKey("cardAlphaForNormal", 0.5f)
    val cardAlphaBgimg = PrefKey("cardAlphaForBgimg", 0.5f)
    val accentColor = PrefKey("accentColorL", 0xFF002FA7L)
    /** 背景图片源：0 内置随机壁纸（默认），1 自定义图片。 */
    val imageSource = PrefKey("imageSource", 0)
    /** 内置壁纸的缓存时间，超过一天重新拉取。 */
    val wallpaperAt = PrefKey("wallpaperAt", 0L)
    val accentColorMode = PrefKey("accentColorMode", 3)
    val bgImageVersion = PrefKey("bgImageVersion", 0)
    val jumpTarget = PrefKey("jumpTarget", "")
    val privacyAgreed = PrefKey("privacyAgreed", false)
    val accentFromWallpaper = PrefKey("accentFromWallpaper", false)
    /** 0 = 应用内背景图取色（默认），1 = 系统壁纸取色，2 = 自定义颜色 */
    val accentSource = PrefKey("accentSource", 0)
    val fpVersion = PrefKey("fpVersion", 0)
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "hoyoget")

class Prefs(private val context: Context, private val scope: CoroutineScope) {

    private val store get() = context.dataStore

    /** DataStore 首次读取完成前为 false，避免用默认值闪一下未同意的协议页。 */
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    /**
     * 当前快照。所有 [state] / [flow] 都从它派生：快照写入后各流会立即更新，
     * 因此 [_loaded] 变为 true 时，已创建的流都已经拿到真实值，
     * 冷启动第一帧不会再拿 [PrefKey.default] 渲染（协议页、默认主题闪一下）。
     */
    private val _data = MutableStateFlow<Preferences?>(null)

    init {
        scope.launch {
            try {
                store.data.collect { prefs ->
                    _data.value = prefs
                    _loaded.value = true
                }
            } finally {
                // 读取出错时也要放行，否则界面会一直空着。
                _loaded.value = true
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun <T : Any> flow(key: PrefKey<T>): Flow<T> =
        _data.map { p -> if (p == null) key.default else read(p, key) }

    @Suppress("UNCHECKED_CAST")
    fun <T : Any> state(key: PrefKey<T>): StateFlow<T> =
        flow(key).stateIn(scope, SharingStarted.Eagerly, key.default)

    /** 从已加载的快照取值；快照还没读到（冷启动极早期）时返回 null。 */
    @Suppress("UNCHECKED_CAST")
    fun <T : Any> loadedValue(key: PrefKey<T>): T? = _data.value?.let { read(it, key) }

    suspend fun <T : Any> get(key: PrefKey<T>): T = read(store.data.first(), key)

    fun <T : Any> set(key: PrefKey<T>, value: T) {
        scope.launch { write(key, value) }
    }

    suspend fun <T : Any> setNow(key: PrefKey<T>, value: T) = write(key, value)

    suspend fun clearAll() {
        store.edit { it.clear() }
        // 数据清空后同步销毁加密密钥，旧密文（如有残留副本）无法再解密。
        SecureVault.deleteKey()
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T : Any> read(p: Preferences, key: PrefKey<T>): T {
        val d = key.default
        val raw: Any = when (d) {
            is String -> p[stringPreferencesKey(key.name)] ?: d
            is Boolean -> p[booleanPreferencesKey(key.name)] ?: d
            is Int -> p[intPreferencesKey(key.name)] ?: d
            is Long -> p[longPreferencesKey(key.name)] ?: d
            is Float -> p[floatPreferencesKey(key.name)] ?: d
            else -> throw IllegalArgumentException("unsupported pref default: ${d::class}")
        }
        val value: Any = if (key.encrypted && raw is String) {
            // 读取失败（密钥丢失/损坏）时回退默认值，绝不把密文当明文或崩溃。
            SecureVault.decrypt(raw) ?: return d
        } else raw
        return value as T
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T : Any> write(key: PrefKey<T>, value: T) {
        val v = value as Any
        val toStore: Any = if (key.encrypted && v is String) {
            // 失败关闭：加密不可用时跳过写入，避免敏感字段回退成明文落盘。
            SecureVault.encrypt(v) ?: run {
                SafeLog.e("Prefs", "sensitive field encryption failed; write skipped")
                return
            }
        } else v
        store.edit { p ->
            when (toStore) {
                is String -> p[stringPreferencesKey(key.name)] = toStore
                is Boolean -> p[booleanPreferencesKey(key.name)] = toStore
                is Int -> p[intPreferencesKey(key.name)] = toStore
                is Long -> p[longPreferencesKey(key.name)] = toStore
                is Float -> p[floatPreferencesKey(key.name)] = toStore
                else -> throw IllegalArgumentException("unsupported pref value: ${toStore::class}")
            }
        }
    }
}
