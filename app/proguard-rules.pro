-keep class rikka.shizuku.** { *; }
-dontwarn rikka.shizuku.**

# 星铁抓包：libnetguard.so 按类名/字段名/JNI 方法名查找这些类。
-keep class com.muxiao.Venus.Link.** { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}
