# 第三方组件与开源声明

HoYoGetLx（安全开源修改版）整体以 GNU GPL v3.0 发布。完整许可见 [LICENSE](LICENSE)。
本文件列出主要上游、参考实现与运行依赖；更细的许可信息以各组件发布物为准。

## 代码与实现来源

### HoYoGet Next

- 仓库：https://github.com/VanillaNahida/HoYoGet-Next
- 许可：GPL-3.0
- 用途：安全开源修改版的应用骨架，包括 Kotlin + Jetpack Compose 界面、账号登录、用户管理、主题、设置与协议阅读页。
- 本项目在其基础上做了安全与隐私改造：彻底移除 ADB 获取入口与 Shizuku 依赖、关闭 Cookies 导出、敏感字段本地加密、关闭系统备份、应用日志禁用、登录 / 敏感页面按需截屏保护、移除上游更新/公告/反馈入口、重写协议与文档、改为纯白 + 克莱因蓝主题，并恢复原版图标造型、将底色改为克莱因蓝等。完整对应源码随交付提供，并继续按 GPL-3.0 发布。

### SRGachaLink（jimmylizz 开源实现）

- 仓库：https://github.com/jimmylizz/SRGachaLink
- 许可：GPL-3.0
- 用途：星铁本地游戏内获取链路的公开实现参考。
- 说明：原 `SRGachaLink.apk` 带加固壳，未将其二进制代码复制进本软件；本软件仅参考公开 GPL 实现中的通信模型与协议处理思路。

### Venus

- 仓库：https://github.com/MuxiaoWF/Venus
- 发布：https://github.com/MuxiaoWF/Venus/releases/tag/v0.0.13
- 许可：GPL-3.0
- 用途：星铁本地游戏内获取模块与 VPN 转发实现参考。本软件中的 `com.muxiao.Venus.Link` 包内以下文件来自/改写自 Venus：
  - `CaptureService.java`
  - `PacketAnalyzer.java`
  - `HsrKeyStore.java`（重写密钥表更新与持久化）
  - `CaptureModels.java`
  - `CaptureRuntime.java`（为可测试性拆出的运行态）
- 预编译原生库（直接取自 Venus v0.0.13 发布 APK，C 源码位于 Venus `app/src/main/cpp/netguard/`）：
  - `lib/arm64-v8a/libnetguard.so`，SHA-256 `DCB501127F7B0616537A522737E7B8F1A117C6298C9094C811A67EF786C6A3AD`
  - `lib/armeabi-v7a/libnetguard.so`，SHA-256 `0BA1C70610AE0708B385E309739CB3A381624914EA0591A53E2347C8E68CEE7D`
- 协议支持数据 `assets/hsr.json` 取自 Venus v0.0.13（SHA-256 `D2785D84E6A55052EDDB4F3049DE96B3CC7D73A6CF58BEA1D77E2606E3E991C2`）；该数据属于公开协议常量，不是账号凭证或发布签名密钥。
- 为匹配预编译库的 JNI 符号与类查找路径，相关 Java 类保留 `com.muxiao.Venus.Link` 包名。

### NetGuard

- 仓库：https://github.com/M66B/NetGuard
- 许可：GPL-3.0
- 用途：Venus 的 `libnetguard.so` C 层源自 NetGuard 的用户态协议栈；本软件通过 Venus 发布版预编译库间接使用。版权归 Marcel Bokhorst（M66B）与贡献者所有。

### 原版 HoYoGet

- 作者：masm611、TRIM5829
- 官网：https://www.wyylkjs.com/HoYoGet/
- 说明：原版 APK 仅用于功能、界面与协议的对照分析，其代码/资源未直接并入本安全版。HoYoGet Next 是按原版行为重写的 GPL-3.0 项目。

### stardb-exporter

- 仓库：https://github.com/juliuskreutz/stardb-exporter
- 用途：星铁协议支持数据的社区来源。该仓库未声明独立许可证；本项目使用的 `hsr.json` 是通过 GPL-3.0 的 Venus / SRGachaLink 项目分发的副本，仅用于版本兼容，不包含账号或抽卡数据。

## 运行时依赖

| 组件 | 许可 |
| --- | --- |
| AndroidX Core / Activity / Lifecycle / DataStore / WebKit 等 | Apache-2.0 |
| Jetpack Compose / Kotlin / kotlinx.coroutines | Apache-2.0 |
| miuix（top.yukonga.miuix.kmp，仅用于主题色、文字样式与图标资源） | Apache-2.0（以组件仓库为准） |
| OkHttp | Apache-2.0 |
| ZXing core | Apache-2.0 |
| commonmark-java 及扩展 | BSD-2-Clause |

安全版已移除 Shizuku API / Provider 依赖。v1.2.0 起不再提供随机壁纸与自定义背景图片功能，移除了 uCrop、AppCompat、ExifInterface、Transition 依赖；应用界面固定为 Material Design 3，不再提供 Miuix 界面风格或切换。

### 极验 Geetest v4 前端资源

- 文件：`app/src/main/assets/gt4/gt4.js`、`app/src/main/assets/gt4/verify.js`、`app/src/main/assets/gt4/index.html`
- 说明：极验 v4 验证码页面的前端资源与桥接脚本，仅在登录触发人机验证时加载；`gt4.js` 的版权归极验（Geetest）及其关联主体所有，适用其服务条款与隐私政策，不属本项目原创代码。本项目未修改其核心脚本。若需再分发，请同时遵守极验的相关条款。

## 测试依赖

| 组件 | 许可 |
| --- | --- |
| JUnit 4 | EPL-1.0 |
| Robolectric | MIT |
| AndroidX Test（由 Robolectric 间接使用） | Apache-2.0 |

## 商标与素材

「原神」「崩坏：星穹铁道」「绝区零」「米游社」等名称、游戏素材及相关商标归米哈游 / HoYoverse 及其关联公司所有。本软件与其无隶属、合作或授权关系。应用图标恢复为 HoYoGet / HoYoGet Next 的白色放大镜、星点与「Lx」造型，底色改为克莱因蓝，不再使用紫色或青色渐变。

「关于本应用」页中的赞赏码与抖音、快手关注二维码由开发者提供并主动公开；相关平台名称、Logo 与二维码样式归其各自权利人所有。相关图片仅作为静态素材内嵌，应用不会自动打开或上传任何信息。
