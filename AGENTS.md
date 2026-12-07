# AGENTS.md

本文面向在本仓库工作的开发与协作代理。详细说明已按主题整理到 [docs/](docs/)；所有内容以当前源码与构建脚本为准。

## 项目与文档入口

CN Wear Overlay 为国产安卓手表补充 Wear Compose 表冠触觉、输入与缺失 Google Wear SDK，并提供动态配色设置读取回退。根构建仅含 `:plugin`，`runtime/` 由插件与独立的 `xposed/` 构建共用。

开始修改前，阅读对应主题，并遵守其中的实现约束：

| 修改内容 | 先读文档 |
| --- | --- |
| 插件、ASM、runtime 打包、Xposed Hook 或 bridge | [项目架构](docs/architecture.md) |
| 平台识别、常量、马达路径或输入事件 | [平台兼容](docs/compatibility.md)及[项目架构](docs/architecture.md) |
| 动态配色兼容 | [动态配色读取回退](docs/compatibility.md#动态配色读取异常回退)及[项目架构](docs/architecture.md) |
| 工具链、构建、版本、签名、CI 或发布 | [插件构建脚本](plugin/build.gradle.kts)、[Xposed 构建脚本](xposed/app/build.gradle.kts)及[工作流](.github/workflows/) |
| 诊断或真机验证 | [平台兼容](docs/compatibility.md)及[运行时日志实现](runtime/src/main/java/cc/star0/wear/lib/cnwearoverlay/runtime/OverlayLog.java) |

## 必须保持的边界

- **双端一致**：修改平台识别、常量、事件转换、重映射或动态配色时，同时核对 runtime 与 Xposed 的 `Platform` / `Hooks` 及对应 Hook，保持语义一致。
- **系统类探测**：仅通过 root/boot classloader 执行 `Class.forName(name, false, boot)`，不依赖品牌字符串、不触发初始化。Google Wear SDK 优先退出触觉和输入适配；动态配色兼容独立生效。
- **小米代际**：先探测 `VibrationEffectIdV2` 对应的 `XIAOMI`，再探测旧标记对应的 `XIAOMI_OS3`。仅 OS3 执行 `4/27 -> 26`；OS4 原样透传，不读取或修改 `ro.product.vibrate_v2`。两代保留 SDK / Compose 适配。
- **ASM 与反射**：排除 runtime 和 Google 桩类，防止代理递归；触觉改写仅匹配 `INVOKEVIRTUAL`，绝不改写 `INVOKESPECIAL`。保持包装命名、参数栈与帧表；Compose 升级必须核对实际字节码。
- **桩类与 R8**：runtime 新增 Android API 时同步精确的 compile-only stub，不能将编译桩打包；改变反射契约时同步 consumer R8 规则。
- **Xposed 进程与重入**：只在目标应用首个 `onPackageReady` 安装，不 Hook `system_server` 或系统框架进程。保留入口公开无参构造、各 Hook 独立容错、直连触觉不重入、输入防双重转换及 bridge 校验失败原子回滚。
- **输入与直连语义**：保留 View / 系统触觉开关及 flags；OPPO 转换不缩放、不取反，未消费时回退原事件，正常与异常路径均只回收自己创建的副本。
- **动态配色异常边界**：先执行原始三参数 Settings 读取，仅在精确键 `dynamic_color_theme_enabled` 的 `SecurityException` 下返回 `0`；其他键及异常原样传递，不修改系统设置、不缓存失败。

## 开发与交付

- 遵循 Java **17**、**4 空格缩进**、**UTF-8** 与 Gradle Kotlin DSL 风格。注释重点说明固件差异、反射契约、栈及递归边界，保留无关现有文档注释。
- `version.properties` 是插件与 APK 版本的唯一数据源；不要提交本机 SDK 绝对路径或编译桩产物。
- 按修改范围选择检查。用户限制下载或编译时遵循其要求，明确记录未执行的验证；构建成功不能代替真机验证。
- 面向使用方的接入说明放在 [README.md](README.md)，详细实现与兼容说明维护在 `docs/` 对应主题；新增或迁移页面时更新 README 的文档导航及相对链接。
- 交付时简明列出修改内容、实际执行的构建 / 检查命令与结果，以及尚未在真机覆盖的设备和场景。
