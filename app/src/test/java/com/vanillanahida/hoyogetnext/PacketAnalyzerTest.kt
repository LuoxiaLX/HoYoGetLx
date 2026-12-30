package com.vanillanahida.hoyogetnext

import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import com.muxiao.Venus.Link.CaptureService
import com.muxiao.Venus.Link.HsrKeyStore
import com.muxiao.Venus.Link.PacketAnalyzer
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Base64
import java.util.concurrent.CopyOnWriteArrayList

/**
 * 使用协议构造的合成 KCP 流量验证抓包核心链路：
 * 初始密钥选择 -> 首个空 header 响应解析 seed -> MT19937-64 会话密钥 ->
 * 解密含 authkey 的抽卡报文 -> 广播 authkey/channel。
 *
 * 该测试不依赖真实游戏或真实抓包文件，但会实际调用生产代码 PacketAnalyzer 与
 * assets/hsr.json；Robolectric 只用于提供 Android Context/Base64/Log。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class)
class PacketAnalyzerTest {

    private class CollectingContext(base: Context) : ContextWrapper(base) {
        val broadcasts = CopyOnWriteArrayList<Intent>()
        override fun getApplicationContext(): Context = this
        override fun getPackageName(): String = "com.hoyogetlx.app"
        override fun sendBroadcast(intent: Intent) {
            broadcasts.add(intent)
        }
    }

    @Test
    fun `derives session key from seed and extracts authkey from kcp proto`() {
        val app = RuntimeEnvironment.getApplication()
        ShadowLog.stream = System.out
        val ctx = CollectingContext(app)
        val hsr = JSONObject(app.assets.open("hsr.json").bufferedReader().use { it.readText() })
        // 选表内第一个版本，验证 key ID 等于初始密钥前 4 字节（大端）。
        val version = hsr.keys().next()
        val initKey = Base64.getDecoder().decode(hsr.getString(version))
        assertEquals(4096, initKey.size)
        assertEquals(version.toLong(), ByteBuffer.wrap(initKey, 0, 4).int.toLong() and 0xffffffffL)
        assertEquals(hsr.getString(version), HsrKeyStore.getKey(ctx, version))

        val seed = 2147483648L
        val uidVarint = encodeVarint(128L)
        val seedVarint = encodeVarint(seed)
        // 模拟空 header 的 PlayerGetTokenScRsp：两个 varint 字段，seed 更长，会被启发式解析为第二个字段。
        val seedProto = byteArrayOf(0x08) + uidVarint + byteArrayOf(0x10) + seedVarint
        val handshakePlain = buildProto(header = ByteArray(0), proto = seedProto)
        val handshakeCipher = xor(handshakePlain, initKey)

        val authkey = "A".repeat(600) + "B+C/D=="
        val gachaProto = "webview_gacha&authkey=$authkey&game_biz=hkrpg_cn".toByteArray(Charsets.UTF_8)
        val gachaPlain = buildProto(header = byteArrayOf(1, 2, 3, 4), proto = gachaProto)
        val sessionPad = PacketAnalyzer.createXorPad(seed)
        val gachaCipher = xor(gachaPlain, sessionPad)

        val analyzer = PacketAnalyzer(ctx)
        analyzer.start()
        try {
            val first = wrapIpUdp(kcpData(conv = 0x11223344, sn = 0, payload = handshakeCipher))
            val second = wrapIpUdp(kcpData(conv = 0x11223344, sn = 1, payload = gachaCipher))
            analyzer.offerIpPacket(first, first.size)
            analyzer.offerIpPacket(second, second.size)

            val deadline = System.currentTimeMillis() + 6000
            var captured: Intent? = null
            while (System.currentTimeMillis() < deadline && captured == null) {
                captured = ctx.broadcasts.firstOrNull { it.action == CaptureService.ACTION_GET_AUTHKEY }
                if (captured == null) Thread.sleep(50)
            }
            assertNotNull("应广播 ACTION_GET_AUTHKEY", captured)
            assertEquals(authkey, captured!!.getStringExtra("authkey"))
            assertEquals(CaptureService.CHANNEL_CN, captured.getStringExtra("channel"))
        } finally {
            analyzer.stop()
        }
    }

    private fun encodeVarint(value: Long): ByteArray {
        val out = ArrayList<Byte>()
        var v = value
        while (true) {
            if (v and 0x7FL.inv() == 0L) {
                out.add(v.toByte())
                break
            }
            out.add(((v and 0x7F) or 0x80).toByte())
            v = v ushr 7
        }
        return out.toByteArray()
    }

    private fun xor(data: ByteArray, key: ByteArray): ByteArray =
        ByteArray(data.size) { i -> (data[i].toInt() xor key[i % key.size].toInt()).toByte() }

    private fun buildProto(header: ByteArray, proto: ByteArray): ByteArray {
        val buf = ByteBuffer.allocate(12 + header.size + proto.size + 4).order(ByteOrder.BIG_ENDIAN)
        buf.putInt(0x9D74C714.toInt())
        buf.putShort(0) // cmdId
        buf.putShort(header.size.toShort())
        buf.putInt(proto.size)
        buf.put(header)
        buf.put(proto)
        buf.putInt(0xD7A152C8.toInt())
        return buf.array()
    }

    private fun kcpData(conv: Int, sn: Int, payload: ByteArray): ByteArray {
        val buf = ByteBuffer.allocate(28 + payload.size).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(conv)
        buf.putInt(0x55667788)
        buf.put(81) // KCP cmd = 81 (data)
        buf.put(0) // frg
        buf.putShort(0)
        buf.putInt(0)
        buf.putInt(sn)
        buf.putInt(0)
        buf.putInt(payload.size)
        buf.put(payload)
        return buf.array()
    }

    private fun wrapIpUdp(payload: ByteArray): ByteArray {
        val total = 20 + 8 + payload.size
        val buf = ByteBuffer.allocate(total).order(ByteOrder.BIG_ENDIAN)
        buf.put(0x45) // IPv4, IHL 5
        buf.put(0)
        buf.putShort(total.toShort())
        buf.putShort(0)
        buf.putShort(0x4000)
        buf.put(64)
        buf.put(17) // UDP
        buf.putShort(0)
        buf.putInt(0x0A000002) // 10.0.0.2
        buf.putInt(0x0A000001) // 10.0.0.1
        buf.putShort(40000.toShort()) // client port
        buf.putShort(23301.toShort()) // game KCP port
        buf.putShort((8 + payload.size).toShort())
        buf.putShort(0)
        buf.put(payload)
        return buf.array()
    }
}
