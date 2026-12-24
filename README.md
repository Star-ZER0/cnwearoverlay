# CN Wear Overlay

[![Build](https://github.com/Star-ZER0/cnwearoverlay/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/Star-ZER0/cnwearoverlay/actions/workflows/build.yml)
[![Release](https://github.com/Star-ZER0/cnwearoverlay/actions/workflows/release.yml/badge.svg)](https://github.com/Star-ZER0/cnwearoverlay/actions/workflows/release.yml)
[![Latest Release](https://img.shields.io/github/v/release/Star-ZER0/cnwearoverlay?display_name=tag)](https://github.com/Star-ZER0/cnwearoverlay/releases/latest)
[![Maven Central](https://img.shields.io/maven-central/v/cc.star0.wear.lib/cnwearoverlay?label=Maven%20Central)](https://central.sonatype.com/artifact/cc.star0.wear.lib/cnwearoverlay)

## 项目用途

- 为小米 / OPPO / 华为手表补充 Wear Compose 表冠触觉震动
- 修复小米 / OPPO / 华为手表因缺少 `com.google.wear.input.WearHapticFeedbackConstants` 导致的 `ClassNotFoundException` 闪退崩溃
- 修复小米 / OPPO / 华为手表因缺少 `com.google.wear.services.ambient.AmbientComponentState` 导致的 `NoClassDefFoundError` 闪退崩溃
- 仅在小米 OS3 修复触觉反馈常量 `CLOCK_TICK` / `SEGMENT_FREQUENT_TICK` 魔改导致的震感异常；OS4 已由系统修复，原样透传
- 缓解小米 OS4 在读取 `dynamic_color_theme_enabled` 被系统拒绝时的 `SecurityException` 闪退，回退到应用默认配色

> [!NOTE]
> 本项目仍处于较早期阶段，暂时仅支持小米 Watch 5 / Watch 6 系列、OPPO Watch 全智能系列及部分基于安卓的 HUAWEI WATCH 设备（ WATCH 3 / WATCH 4 系列）。其他设备尚待适配，兼容性未经验证。

## Todo List

- [x] 支持基于安卓的华为手表设备
- [ ] 缓解在没有 Google 私有库的设备上使用时调用私有类导致的 `ClassNotFoundException`, `NoClassDefFoundError` 闪退崩溃
- [ ] 创建表冠速率归一因数，尽可能统一不同设备之间的表冠的滚动速度

项目提供两种接入方式：可修改应用源码时使用 **Gradle 插件**；需要在应用进程内安装 Hook 时使用 **Xposed 模块**。表冠适配在运行时根据系统类识别设备，检测到系统自带 Google Wear 触觉 SDK 时不介入。详细说明见 [项目文档](#项目文档)。

## Gradle 插件使用说明

### 从 Maven Central 接入

1. 在右上角给本仓库点上 Star。

2. 在应用项目的 `settings.gradle.kts` 中配置插件仓库：

```kotlin
pluginManagement {
    repositories {
        mavenCentral() // 必须有此行
    }
}
```

3. 在应用模块的 `build.gradle.kts` 中添加插件，版本替换为实际已发布的版本：

```kotlin
plugins {
    id("cc.star0.wear.lib.cnwearoverlay") version "1.2.1"
}
```

插件坐标为 `cc.star0.wear.lib:cnwearoverlay:<version>`；发布时也会提供插件 marker，因此可直接通过上面的 `plugins` DSL 使用。无需添加 runtime 依赖。

### 从源码接入

1. 在右上角给本仓库点上 Star。

2. 在应用项目根目录（`settings.gradle.kts` 所在目录）把本仓库添加为 git submodule：

```
git submodule add https://github.com/Star-ZER0/cnwearoverlay.git cnwearoverlay
```

后续升级时只需执行 `git submodule update --remote cnwearoverlay` 即可自动同步本仓库。

3. 在应用项目的 `settings.gradle.kts` 中，将 `includeBuild` 加入已有的 `pluginManagement` 块，保留原有配置：

```kotlin
pluginManagement {
    includeBuild("cnwearoverlay")
    // 保留项目原有的 repositories 等配置。
}
```

4. 在应用模块（通常为 `app/`）的 `build.gradle.kts` 中，将插件 ID 加入已有的 `plugins` 块：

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
    patchAmbientMode.set(true)
}
```

| 选项 | 作用 |
| --- | --- |
| `enabled` | 总开关；关闭后不注入运行时或修改 ASM 字节码 |
| `patchHapticsKt` | 适配 Wear Compose 的表冠常量、输入（OPPO）和旧版 OPPO / 华为触觉调用；不依赖小米重映射开关 |
| `remapXiaomiConstants` | 将应用及依赖的 `View.performHapticFeedback` 调用接入运行时代理，仅在小米 OS3 重映射 `4/27 → 26`，并支持旧版 OPPO 的 `12` → `302` 与华为的 `19/18/20` → `VibratorEx` 路径；小米 OS4 原样透传 |
| `generateStub` | 注入缺失的 `com.google.wear.input.WearHapticFeedbackConstants` 桩类；与 `patchHapticsKt` 同时开启时才包装 `hasWearSDK` |
| `patchDynamicColor` | 独立控制动态配色读取兼容，处理边界见 [动态配色兼容](docs/compatibility.md#动态配色读取异常回退) |
| `patchAmbientMode` | 缺少 Google 环境模式 SDK 时让 Wear Compose 保持交互状态，避免创建依赖缺失类的管理器；独立于表冠适配和 `generateStub` |

插件应用于 `com.android.application` 模块；应用于 Android library 模块时仅提示，不执行修改。运行时 JAR 和所需 R8 规则会自动注入，无需手动复制。

## Xposed 模块

`xposed/` 是独立 Android 工程，使用 libxposed API 102。模块在目标应用的 `onPackageReady` 回调中安装 Hook，并在缺失 Wear SDK 时追加兼容 DEX。

下载并安装模块 APK 后，在支持对应现代 libxposed API 的框架（如 LSPosed）中启用模块并选择目标应用作用域，然后重新启动目标应用。模块没有独立配置界面；当前只处理应用进程。LSPatch 等内嵌框架场景需确认所用版本支持对应 API，并在目标设备验证。

## 项目文档

| 文档 | 内容 |
| --- | --- |
| [项目架构](docs/architecture.md) | 仓库结构、Gradle 插桩、runtime、Xposed Hook 与 DEX bridge |
| [平台兼容](docs/compatibility.md) | 系统类探测、平台常量、输入转换、动态配色与环境模式回退和兼容边界 |

## 目录内容

| 目录 | 内容 |
| --- | --- |
| `plugin/` | Gradle 插件、ASM 字节码改写与运行时打包 |
| `runtime/` | 设备识别、触觉常量、动态配色与环境模式回退、Google Wear 桩类和 consumer R8 规则 |
| `xposed/` | 独立的 libxposed 模块工程 |
| `docs/` | 按主题整理的平台兼容与实现说明 |

开发与协作约束见 [AGENTS.md](AGENTS.md)。

## 许可证

见 [LICENSE](LICENSE)（Apache-2.0 with LLVM Exceptions）。

## Star History

<a href="https://www.star-history.com/?repos=star-zer0%2Fcnwearoverlay&type=date&legend=top-left">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=star-zer0/cnwearoverlay&type=date&theme=dark&legend=top-left" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=star-zer0/cnwearoverlay&type=date&legend=top-left" />
   <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=star-zer0/cnwearoverlay&type=date&legend=top-left" />
 </picture>
</a>
