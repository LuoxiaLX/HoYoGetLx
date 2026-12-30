package com.muxiao.Venus.Link;

/**
 * 抓包分析线程与界面共享的运行态。
 *
 * <p>单独拆出这个类，避免 {@link PacketAnalyzer} 直接访问
 * {@link CaptureService} 的静态字段而触发其 {@code System.loadLibrary("netguard")}
 * 类初始化——这样纯协议分析逻辑可以在 JVM 单元测试中运行，不依赖 Android 原生库。</p>
 */
public final class CaptureRuntime {
    private CaptureRuntime() {
    }

    /** 最近一次捕获到的渠道（cn / bilibili / global）；null 表示本轮尚未命中。 */
    public static volatile String capturedChannel;
}
