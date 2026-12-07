# CN Wear Overlay

[![Build](https://github.com/Star-ZER0/cnwearoverlay/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/Star-ZER0/cnwearoverlay/actions/workflows/build.yml)
[![Release](https://github.com/Star-ZER0/cnwearoverlay/actions/workflows/release.yml/badge.svg)](https://github.com/Star-ZER0/cnwearoverlay/actions/workflows/release.yml)
[![Latest Release](https://img.shields.io/github/v/release/Star-ZER0/cnwearoverlay?display_name=tag)](https://github.com/Star-ZER0/cnwearoverlay/releases/latest)
[![Maven Central](https://img.shields.io/maven-central/v/cc.star0.wear.lib/cnwearoverlay?label=Maven%20Central)](https://central.sonatype.com/artifact/cc.star0.wear.lib/cnwearoverlay)

## 项目用途
- 为小米 / OPPO / 华为手表补充 Wear Compose 表冠触觉震动
- 修复小米 / OPPO / 华为手表因缺少 `com.google.wear.input.WearHapticFeedbackConstants` 导致的 `ClassNotFoundException` 闪退崩溃
- 仅在小米 OS3 修复触觉反馈常量 `CLOCK_TICK` / `SEGMENT_FREQUENT_TICK` 魔改导致的震感异常；OS4 已由系统修复，原样透传
- 缓解读取 `dynamic_color_theme_enabled` 被系统拒绝时的 `SecurityException` 闪退，回退到应用默认配色

> [!NOTE]
> 本项目仍处于较早期阶段，暂时仅支持 Xiaomi Watch 5 系列、OPPO Watch 全智能系列及部分基于安卓的 HUAWEI WATCH 设备（ WATCH 3 / WATCH 4 系列）。其他设备尚待适配，兼容性未经验证。

## Todo List

- [x] 支持基于安卓的华为手表设备
- [ ] 缓解在没有 Google 私有库的设备上使用时调用私有类导致的 `ClassNotFoundException`, `NoClassDefFoundError` 闪退崩溃
- [ ] 创建表冠速率归一因数，尽可能统一不同设备之间的表冠的滚动速度

项目提供两种接入方式：可修改应用源码时使用 **Gradle 插件**；需要在应用进程内安装 Hook 时使用 **Xposed 模块**。表冠适配在运行时根据系统类识别设备，检测到系统自带 Google Wear 触觉 SDK 时不介入。动态配色读取兼容独立生效。

## 动态配色读取异常回退

部分系统限制 `dynamic_color_theme_enabled` 仅能由 `targetSdkVersion <= 34` 的应用读取。Wear Compose Material3 调用 `Settings.Global.getInt(ContentResolver, String, int)` 检查动态配色开关时，高 targetSdk 的应用可能抛出 `SecurityException: Settings key: <dynamic_color_theme_enabled> is only readable to apps with targetSdkVersion lower than or equal to: 34`。

两种接入方式均会先执行原始读取，仅在这个键抛出 `SecurityException` 时返回 `0`（动态配色关闭），使 `dynamicColorScheme(context)` 返回 `null`，由应用使用自身的默认配色。正常读取结果、缺失设置时的原始默认值、其他设置键及其他异常保持原逻辑，无需降低应用的 targetSdk。

Gradle 插件默认启用 `patchDynamicColor`，可单独关闭；Xposed 模块在所选应用进程内安装对应 Hook。该兼容不依赖表冠平台识别，也不依赖 Wear Compose 类名。目前覆盖上述 `Settings.Global.getInt` 三参数重载；通过其他重载或直接使用 `ContentResolver` 读取的路径尚未适配，Gradle 插桩也不覆盖反射调用。

## Gradle 插件使用说明

### 从 Maven Central 接入

1.在右上角给本仓库点上Star

2.在应用项目的 `settings.gradle.kts` 中配置插件仓库：

```kotlin
pluginManagement {
    repositories {
        mavenCentral() // 必须有此行
    }
}
```

3.在应用模块的 `build.gradle.kts` 中添加插件，版本替换为实际已发布的版本：

```kotlin
plugins {
    id("cc.star0.wear.lib.cnwearoverlay") version "1.2.1"
}
```

插件坐标为 `cc.star0.wear.lib:cnwearoverlay:<version>`；发布时也会提供插件 marker，因此可直接通过上面的 `plugins` DSL 使用。无需添加 runtime 依赖。

### 从源码接入

1.在右上角给本仓库点上Star

2.在应用项目根目录（`settings.gradle.kts` 所在目录）把本仓库添加为 git submodule：

```
git submodule add https://github.com/Star-ZER0/cnwearoverlay.git cnwearoverlay
```

后续升级时只需执行 `git submodule update --remote cnwearoverlay` 即可自动同步本仓库。

3.在应用项目的 `settings.gradle.kts` 中，将 `includeBuild` 加入已有的 `pluginManagement` 块，保留原有配置：

```kotlin
pluginManagement {
    includeBuild("cnwearoverlay")
    // 保留项目原有的 repositories 等配置。
}
```

4.在应用模块（通常为 `app/`）的 `build.gradle.kts` 中，将插件 ID 加入已有的 `plugins` 块：

```kotlin
plugins {
    // 保留项目原有的 Android、Kotlin 等插件。
    id("cc.star0.wear.lib.cnwearoverlay")
}
```

同步 Gradle，然后按原有方式构建应用即可。插件由应用项目的 Gradle 自动编译并应用，无需单独构建或发布插件，也无需修改业务代码。

**可选**配置写在同一应用模块的 `build.gradle.kts` 中：

```kotlin
// 可选，以下均为默认值。
cnWearOverlay {
    enabled.set(true)
    patchHapticsKt.set(true)
    remapXiaomiConstants.set(true)
    generateStub.set(true)
    patchDynamicColor.set(true)
}
```

| 选项 | 作用 |
| --- | --- |
| `enabled` | 总开关；关闭后不注入运行时或修改 ASM 字节码 |
| `patchHapticsKt` | 适配 Wear Compose 的表冠常量、输入（OPPO）和旧版 OPPO / 华为触觉调用；不依赖小米重映射开关 |
| `remapXiaomiConstants` | 将应用及依赖的 `View.performHapticFeedback` 调用接入运行时代理，仅在小米 OS3 重映射 `4/27 → 26`，并支持旧版 OPPO 的 `12` → `302` 与华为的 `19/18/20` → `VibratorEx` 路径；小米 OS4 原样透传 |
| `generateStub` | 注入缺失的 `com.google.wear.input.WearHapticFeedbackConstants` 桩类；与 `patchHapticsKt` 同时开启时才包装 `hasWearSDK` |
| `patchDynamicColor` | 代理 `Settings.Global.getInt(ContentResolver, String, int)`；仅在 `dynamic_color_theme_enabled` 读取抛出 `SecurityException` 时返回 `0`，独立于触觉与桩类开关 |

插件应用于 `com.android.application` 模块；应用于 Android library 模块时仅提示，不执行修改。运行时 JAR 和所需 R8 规则会自动注入，无需手动复制。

### 如何抓取日志

运行时诊断日志默认关闭，tag 为 `CnWearOverlay`。先使用包含诊断代码的本仓库版本重新构建、安装**使用方应用**；只构建插件不会更新手表上的 APK。Debug 和 Release 均可开启，但使用方若自行配置了移除 `android.util.Log` 的 R8 规则，应先停用这些规则。

连接 ADB 后，在电脑终端运行（把 `your.application.id` 换成应用包名）：

```shell
adb shell setprop log.tag.CnWearOverlay DEBUG
adb shell am force-stop your.application.id
adb logcat -b main -b system -b crash -v threadtime -T 1 "*:V" > cnwearoverlay-logcat.txt
```

保持抓取，手动打开应用，进入有表冠操作的列表或选择器，慢转、快转、反向转动表冠各数秒；列表可再滚到边界。完成后按 Ctrl+C。请从应用冷启动前开始抓取，以免漏掉只初始化一次的平台探测和反射异常。完整日志保留应用与系统进程的信息，先不要只按应用 PID 或本库 tag 过滤。

较新系统可另抓 `adb shell dumpsys vibrator_manager`；某项服务不存在时保留错误即可。厂商直接调用马达的记录未必出现在标准 vibrator dump 中，空记录不能证明没有调用。排查结束后执行 `adb shell setprop log.tag.CnWearOverlay ""` 关闭本库诊断日志。

## Xposed 模块

`xposed/` 是独立 Android 工程，使用 libxposed API 102。模块在目标应用的 `onPackageReady` 回调中安装 Hook，并在缺失 Wear SDK 时追加兼容 DEX。

下载并安装模块 APK 后，在支持对应现代 libxposed API 的框架（如 LSPosed）中启用模块并选择目标应用作用域，然后重新启动目标应用。模块没有独立配置界面；当前只处理应用进程。LSPatch 等内嵌框架场景需确认所用版本支持对应 API，并在目标设备验证。

### 构建 Xposed 模块

先设置 `ANDROID_HOME`，或在 `xposed/local.properties` 中配置 `sdk.dir`。以下两组命令均从本仓库根目录执行，选择对应平台的一组：

**Windows（PowerShell）：**

```powershell
cd xposed
.\gradlew.bat :app:assembleRelease
```

**macOS / Linux（终端）：**

```bash
cd xposed
./gradlew :app:assembleRelease
```

Xposed 工程使用 Gradle **9.7.1**、AGP **9.3.3**、Android SDK **37**，Java 源码目标版本为 **17**。

未提供签名环境变量时，Release APK 为未签名产物。

### 自动构建与发布

- 推送任意分支的提交、创建或更新 PR 时，[Build](.github/workflows/build.yml) 会构建插件与 Xposed Debug / Release APK；APK 和 R8 mapping 可从 Actions artifacts 下载，保留 14 天。Debug APK 使用临时调试签名，Release APK 未签名。
- 推送版本 tag（如 `1.2.1` 或 `v1.2.1`）时，[Release](.github/workflows/release.yml) 会校验共享版本号，构建并验证正式签名 APK，发布 GitHub Release，并将 Gradle 插件及 marker 发布到 Maven Central。
- 插件版本、APK `versionName` 和 `versionCode` 统一维护在 [version.properties](version.properties)。首次使用须先配置签名与 Central Portal 凭据。

## 兼容范围

- Gradle 插件编译依赖 AGP API **9.4.1**，使用方的 AGP 兼容性需随具体项目验证。
- 当前 Compose 补丁针对 Wear Compose **1.6.2** 的类结构与方法签名；升级依赖后需重新验证。
- 小米的表冠常量为 `(19, 18, 20)`，OPPO 为 `(12, 12, 12)`，华为为 `(19, 18, 20)`，顺序为 focus / tick / limit。
- 小米通过 boot classpath 区分两代：存在 `miwear.os.VibrationEffectIdV2` 为 `XIAOMI`（OS4）；仅有旧标记 `miwear.os.VibrationEffectId` 或 `com.xiaomi.miwear.input.WearHapticFeedbackConstants` 为 `XIAOMI_OS3`。仅 OS3 将 `CLOCK_TICK(4)` / `SEGMENT_FREQUENT_TICK(27)` 重映射为 `SEGMENT_TICK(26)`；OS4 保留系统处理，Xposed 不安装这项 View Hook。两代均继续补充 Wear Compose 常量与缺失 SDK。
- V2 类的存在用于区分 framework 代际；`ro.product.vibrate_v2` 由系统控制，项目不读取或修改该属性。
- OPPO 鼠标滚轮转 rotary 时，MODERN 仅接受设备名精确为 `oplus_crown` 的输入，LEGACY 不限制设备名；两者均要求单指 `ACTION_SCROLL` 及有限非零的 `AXIS_VSCROLL`。
- OPPO 按系统类区分两代：同时存在 `android.os.linearmotorvibrator.LinearmotorVibrator` 和 `android.view.HapticScrollFeedbackProvider` 为 `OPPO_MODERN`，仅存在前者为 `OPPO_LEGACY`。MODERN 将 `12` 交给系统；LEGACY 直接播放表冠波形 `302`（强度 `2`、不循环），保留 View / 系统触觉开关及调用 flags 的语义。反射、服务或权限不可用时返回 `false`。
- 华为（`HUAWEI`）通过 boot classpath 中的 `com.huawei.android.os.VibratorEx` 识别；向 Compose 提供 `(19, 18, 20)`，拦截表冠触觉调用并反射调用 `VibratorEx.isSupportHwVibrator` / `setHwVibrator`，`tick(18)` 播放 `watchhaptic.crown.strength1`、`focus(19)` 播放 `watchhaptic.crown.strength2`、`limit(20)` 播放 `watchhaptic.crown.strength3`，保留 View / 系统触觉开关及调用 flags 语义。不支持、无 `VIBRATE` 权限或反射异常时返回 `false`；输入侧本身为标准 `SOURCE_ROTARY_ENCODER`，无需转换。
- Xposed 声明 `minSdk 26`，独立 Wear SDK bridge DEX 按 `min-api 29` 生成；低版本系统的完整功能兼容性尚需验证。
- Xposed 按名称查找 Compose 类。目标应用混淆这些名称后，Compose Hook 可能跳过；View Hook 与 SDK bridge 仍会分别尝试安装，实际效果取决于目标应用和设备。

## 目录内容

| 目录 | 内容 |
| --- | --- |
| `plugin/` | Gradle 插件、ASM 字节码改写与运行时打包 |
| `runtime/` | 设备识别、触觉常量、动态配色设置回退、Google Wear 桩类和 consumer R8 规则 |
| `xposed/` | 独立的 libxposed 模块工程 |

开发与维护说明见 [AGENTS.md](AGENTS.md)。

## 许可证

见 [LICENSE](LICENSE)（Apache-2.0 with LLVM Exceptions）。
