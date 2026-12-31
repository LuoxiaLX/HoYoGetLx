# HoYoGetLx（安全开源修改版）

面向本地使用的米家游戏抽卡链接工具。本软件是在 **HoYoGetLx 1.0.0 的独立副本**上完成安全与隐私加固的非官方 GPL-3.0 修改版；**原 HoYoGetLx 项目本身未被修改**。应用骨架来源于 [HoYoGet Next](https://github.com/VanillaNahida/HoYoGet-Next)（GPL-3.0）。

> 本软件与米哈游 / HoYoverse 及其关联公司无任何隶属、合作或授权关系。使用前请阅读 [隐私说明](PRIVACY.md)、[免责声明](DISCLAIMER.md) 与 [安全说明](SECURITY.md)。

> **关于名称与包名：** 应用名称已恢复为 `HoYoGetLx`，包名恢复为原版 `com.hoyogetlx.app`。但本软件仍是非官方安全开源修改版，并使用**安全版专用独立签名**。若设备已安装原版 HoYoGetLx，直接覆盖安装会因签名不同被 Android 拒绝；请先备份需要保留的数据并卸载原版，再安装本包。不要将本包误认为原版官方更新。

## 版本信息

| 项目 | 值 |
| --- | --- |
| 应用名称 | HoYoGetLx |
| 包名 | `com.hoyogetlx.app` |
| 版本 | 1.2.0（versionCode 20261232，安全开源修改版） |
| 交付安装包 | `HoYoGetLx-1.2.0.apk`（Gradle 原始产物为 `app-release.apk`，交付时重命名） |
| 交付源码包 | `HoYoGetLx-1.2.0-source.zip` |
| 系统要求 | Android 7.0+（minSdk 24 / targetSdk 35） |
| 架构 | `arm64-v8a`、`armeabi-v7a` |
| 安装包签名 | 安全版专用独立自签发布证书（与 HoYoGetLx 原版、HoYoGet Next、HoYoGet 均不同） |
| 开源许可 | GPL-3.0，见 [LICENSE](LICENSE) |

**安装提示：** 若设备上已有原版 HoYoGetLx 或此前的独立包名安全版，本包会被视为不同签名的应用；请先备份并按需卸载旧版本。原版无法直接升级到本安全版，本安全版也无法直接升级原版。

## 安全与隐私改造

- **彻底移除 ADB 获取**：删除「ADB 获取」标签页与界面、`AdbCaptureService` 前台服务、`CaptureState`/`Shell`/`ShellUserService`、`IShellService.aidl`、Shizuku Provider、授权监听与 `moe.shizuku.manager.permission.API_V23` 权限、相关 `<queries>`、配置项（`adbExecMode` / `adbExecMethod`）、`GachaLog` 日志解析实现及其测试，以及对应的设置、帮助和文档说明；并从依赖中移除 Shizuku API / Provider，移除仅服务于该入口的 `FOREGROUND_SERVICE_DATA_SYNC` 权限。保留的 `FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE` 仅用于星铁游戏内获取的 VPN 前台服务。
- **关闭 Cookies 导出**：移除「导出 Cookies」入口、弹窗、剪贴板写入及对应实现；内置浏览器仅保留「清除 Cookies」能力。
- **敏感本地数据加密**：账号列表、角色列表、当前账号凭证、设备指纹种子、Android ID、随机 ID 等字符串字段使用 Android Keystore 中的 AES-256-GCM 密钥加密后写入 DataStore，密文格式为 `enc:v1:<Base64(iv||ciphertext||tag)>`。详见 [PRIVACY.md](PRIVACY.md)。
- **失败关闭**：系统密钥库不可用或加密失败时跳过敏感字段写入，不回退为明文落盘；解密失败回退默认值，不把密文当明文使用。
- **系统备份关闭**：`android:allowBackup="false"`，避免加密数据与 WebView 数据进入系统云备份/设备迁移。
- **应用代码发布包不写日志**：应用自身日志统一经 `SafeLog`，仅在 debug 构建输出；已删除包含 UID、登录凭证长度、会话 seed、authkey 长度等敏感信息的日志。第三方系统组件（如 WebView）自身行为不受此开关控制。
- **按需截屏保护**：仅对登录与含敏感信息的界面启用 `FLAG_SECURE`：
  - **主界面允许截屏**：账号登录获取页（含昵称、UID、角色列表）与星铁获取页普通状态均可正常截屏；设置、关于、用户协议正文等普通页面同样允许截屏。
  - 登录相关：内置网页登录页、扫码 / 短信 / 密码 / Cookies 登录弹层、登录方式选择弹层、人机验证弹层、账号 / 新设备登录验证网页；
  - 敏感信息与弹层：米游社用户管理弹层、删除账号确认弹层、抽卡链接结果弹层，以及星铁获取页展示链接结果时的卡片。
  - 多个敏感界面叠加时使用引用计数，最后一个敏感界面退出后才解除保护；普通弹层不申请保护。主界面账号资料现在可被截屏，请自行注意分享范围。
- **剪贴板保护**：复制内容带 Android 13+ 的敏感标记；应用不读取剪贴板，也不会自动把登录凭证写入剪贴板。
- **清除浏览器残留**：退出账号与重置数据时清理内置 WebView 的 Cookies、LocalStorage。
- **移除上游网络入口**：删除公告、检查更新、反馈、外部教程与 CNB 发布源读取逻辑；未配置自有后端，不集成统计、崩溃上报或广告 SDK。
- **极验验证码已披露**：登录触发人机验证时会加载极验 v4 组件，其域名与数据用途列在 [PRIVACY.md](PRIVACY.md) 与 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)；密码与短信验证码只提交给米哈游官方接口，不提交给极验。
- **不上传抽卡链接与凭证**：应用没有向自有或第三方业务服务器上传链接、authkey、Cookie、token 的逻辑；登录、角色查询等请求直接发往米哈游官方接口。星铁协议支持数据的更新请求不携带账号凭证、authkey 或抽卡链接。
- **纯白 + 克莱因蓝界面**：界面固定为 Material Design 3（不再提供界面风格切换），外观可选「极夜 / 白昼 / 跟随系统」，默认白昼；背景、卡片与弹层使用纯白/中性灰，文字使用中性灰黑，卡片统一为不透明表面，默认强调色为国际克莱因蓝 `#002FA7`。Material 3 与 miuix 的默认紫色调表面色、SurfaceTint、固定角色色与禁用态均已替换为中性值，白色卡片增加中性细描边。主题色支持「系统壁纸取色」（Android 12+，从系统壁纸 / 系统强调色资源取色，取不到时回退自定义颜色）与「自定义颜色」（预设 / 自选，默认国际克莱因蓝）；miuix 依赖仅用于主题色、文字样式与图标资源。
- **移除背景图片与相关依赖**：不再提供随机壁纸、图片源、刷新 / 保存壁纸、自定义背景图片的选择与裁剪，以及卡片透明度设置；应用不再请求随机壁纸服务，也不再申请外部存储读写权限。对应移除 uCrop、AppCompat、ExifInterface、Transition 依赖。旧版「跟随背景图片」会自动按「跟随系统」处理，旧版应用内背景取色设置会自动回退为自定义颜色。
- **图标恢复原版造型**：应用图标恢复为原版白色放大镜、星点与「Lx」的组合，背景由紫橙渐变改为克莱因蓝底（国际克莱因蓝 `#002FA7` 为主色），保留原版层次与阴影，不再使用青色或紫色底。
- **关于页公开信息**：「关于本应用」页面底部展示开发者的「赞赏开发者」赞赏码，以及「关注我」抖音、快手二维码。这些是开发者主动公开的静态图片，应用仅在本地显示，不自动打开或上传数据；扫码后由对应平台处理。
- **首次协议改为滑到底部即可同意**：安全阅读协议不再等待固定秒数，也不再要求复述声明；完整滚动到正文末尾后，「我已阅读并同意」按钮即可点击。
- **文档去教程化**：本仓库不提供抓包、流量解密、绕过登录或获取凭证的图文/步骤教程；只保留功能概述、隐私与安全说明。请仅按应用内界面提示使用，并自行确认符合法律法规与游戏服务条款。

## 功能范围

- **账号登录获取**：面向原神、绝区零（经米哈游官方接口）。
- **星铁游戏内获取**：面向崩坏：星穹铁道，使用本地 VPN 会话处理本机游戏请求；需要系统 VPN 授权与已安装对应客户端。
- 用户管理、外观 / 主题色、结果复制与微信跳转、设置与数据重置。

本安全版**不包含**：ADB 获取、云游戏入口、Cookies 导出、上游公告 / 更新检查 / 反馈、上游教程链接、应用内下载上游 APK、随机壁纸 / 自定义背景图片与卡片透明度调整。

## 不公开的内容

公开源码包不包含：

- 任何真实账号、UID、Cookie、stoken、ltoken、cookie_token、authkey 或抽卡链接；
- 发布 / 测试签名密钥、签名口令或 `keystore.properties`；
- 本机路径配置（`local.properties`）、构建缓存、构建日志、测试报告；
- 第三方 APK、解包后的业务代码、抓包样本或原始用户数据；
- 第三方用户的截图、聊天附件或其他个人隐私信息；
- 内部审计报告与审计临时文件（仅随本次交付单独提供）。

关于页中的赞赏码与抖音、快手二维码是开发者明确要求公开展示的推广素材（图片包含开发者公开昵称、账号 ID 或赞赏码），已包含在应用与公开源码中；这不属于第三方用户隐私，也不包含真实账号凭证。

仓库中的测试只使用合成占位值（例如 `test-only-placeholder`），不对应任何真实账号；`app/src/test` 不含真实凭证。

## 构建

环境要求：JDK 17+、Android SDK Platform 35、Build-Tools 35.0.0、Gradle 8.9（仓库含 wrapper）。

```powershell
# 1. 创建 local.properties（不要提交到版本库）
#    sdk.dir=C:/Android/Sdk

# 2. 可选：配置自己的发布签名。公开源码包不附带任何签名密钥；
#    未配置时 release 会回退为 debug 签名。
#    参考 keystore.properties.example 自行创建 keystore.properties

# 3. 构建
.\gradlew.bat :app:assembleRelease

# 4. 测试
.\gradlew.bat :app:testDebugUnitTest
```

Gradle 默认输出为 `app/build/outputs/apk/release/app-release.apk`；本次交付的成品重命名为 `HoYoGetLx-1.2.0.apk`。本次构建环境：Windows、JDK 21、Gradle 8.9、Android SDK 35。正式交付的 APK 使用安全版独立发布密钥签名，该密钥不进入源码包。

`libnetguard.so` 为 Venus v0.0.13 发布包中的预编译库，C 层源自 NetGuard；第三方组件、版本与 GPL 义务见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

## 项目结构

```
app/                      Android 应用（Kotlin + Jetpack Compose）
  src/main/java/...      界面、账号登录、星铁游戏内获取、按需截屏保护、本地加密与安全日志
  src/main/jniLibs/      预编译 libnetguard.so（arm64-v8a / armeabi-v7a）
  src/main/assets/       hsr.json：星铁协议支持数据；gt4：极验验证码前端资源
  src/test/              纯 JVM / Robolectric 测试（占位数据）
README.md                 本文件
PRIVACY.md                隐私说明
DISCLAIMER.md             免责声明
SECURITY.md               安全设计与漏洞报告
THIRD_PARTY_NOTICES.md    第三方组件与许可
LICENSE                   GPL-3.0 全文
CHANGELOG.md              安全版变更记录
TERMS_AND_PRIVACY.md      应用首次安全阅读协议正文
```

## 验证与已知限制

- 已通过 debug / release 编译、Gradle 单元测试与 APK v2 签名校验；当前单元测试共 **29 个用例、9 个测试类，0 失败**。
- 测试覆盖：合成 KCP 数据的本地协议链路、AES-GCM 字段加解密往返、账号链接拼装、设置默认值及旧版外观 / 主题色设置回退、Markdown 协议解析、时间工具，以及截屏页面判定和 `FLAG_SECURE` 引用计数开关。
- **未在真实 Android 设备上验证**：Android Keystore 的设备级密钥生成、VPN 授权与转发、真实游戏客户端请求、不同厂商 ROM 的后台行为，以及最新游戏版本的协议支持数据，需要在手机上实测。特别是截屏保护按页面动态开关、Material 3 弹层窗口的 `SecureFlagPolicy.SecureOn` 与窗口级引用计数在真机上的实际表现，以及关于页三个二维码图片的显示与扫码效果，建议安装后逐项验证。详见 [SECURITY.md](SECURITY.md)。
- 本应用依赖第三方游戏客户端与社区维护的协议支持数据，游戏更新后相关入口可能失效。
- 仅支持 `arm64-v8a` / `armeabi-v7a`，不提供 x86 模拟器库。
- 发布包 SHA-256 与签名证书指纹见 GitHub Releases 的发布说明 / 发布附件中的 `SHA256SUMS.txt`；源码树不硬编码本地密钥或证书口令。

## 许可与致谢

整体按 GNU GPL v3.0 发布。主要上游与参考实现：

- [HoYoGet Next](https://github.com/VanillaNahida/HoYoGet-Next)（GPL-3.0）：应用骨架、界面与账号登录。
- [jimmylizz/SRGachaLink](https://github.com/jimmylizz/SRGachaLink)（GPL-3.0）：星铁本地游戏内获取思路参考。
- [MuxiaoWF/Venus](https://github.com/MuxiaoWF/Venus)（GPL-3.0）：VPN 转发 / 分析模块与预编译 `libnetguard.so`。
- [NetGuard](https://github.com/M66B/NetGuard)（GPL-3.0）：用户态转发 C 层。
- 原版 HoYoGet 作者 masm611、TRIM5829；原 HoYoGetLx 作者与维护者；[juliuskreutz/stardb-exporter](https://github.com/juliuskreutz/stardb-exporter) 提供协议支持数据。

完整说明见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
