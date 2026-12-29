# 项目架构

[返回项目文档](../README.md#项目文档)

CN Wear Overlay 有两套交付形态，共享 `runtime/` 源码。Gradle 插件在构建期改写应用及依赖字节码；Xposed 模块在目标应用进程安装 Hook，并在缺少 Google Wear SDK 时补充 DEX。两端的平台判断、触觉常量、输入语义、动态配色及环境模式回退边界必须一致。

## 仓库结构

根构建仅包含 `:plugin`，`xposed/` 为独立 Android 构建。两者共同读取根目录的 [version.properties](../version.properties)。

| 路径 | 职责 |
| --- | --- |
| [settings.gradle.kts](../settings.gradle.kts) | 主构建入口，仅包含 `:plugin` |
| [plugin/build.gradle.kts](../plugin/build.gradle.kts) | 插件构建、内嵌 runtime / stub JAR 与 Maven Central 发布 |
| [CnWearOverlayPlugin.java](../plugin/src/main/java/cc/star0/wear/lib/cnwearoverlay/gradle/CnWearOverlayPlugin.java) | 扩展默认值、应用模块注册、JAR 解压与依赖注入 |
| [CnWearOverlayExtension.java](../plugin/src/main/java/cc/star0/wear/lib/cnwearoverlay/gradle/CnWearOverlayExtension.java) | `cnWearOverlay` 的六个配置开关 |
| [CnWearInstrumentationParams.java](../plugin/src/main/java/cc/star0/wear/lib/cnwearoverlay/gradle/asm/CnWearInstrumentationParams.java) | 带 `@Input` 的 AGP worker 参数，`injectHasWearSdk` 绑定 `patchHapticsKt && generateStub` |
| [CnWearOverlayClassVisitorFactory.java](../plugin/src/main/java/cc/star0/wear/lib/cnwearoverlay/gradle/asm/CnWearOverlayClassVisitorFactory.java) | 插桩过滤与 `View` 子类判定 |
| [CnWearOverlayClassVisitor.java](../plugin/src/main/java/cc/star0/wear/lib/cnwearoverlay/gradle/asm/CnWearOverlayClassVisitor.java) | Compose 方法包装、输入包装、触觉与 Settings 调用点改写 |
| [AmbientModeClassVisitor.java](../plugin/src/main/java/cc/star0/wear/lib/cnwearoverlay/gradle/asm/AmbientModeClassVisitor.java) | 包装 Compose 环境模式工厂，在缺库时返回交互态管理器 |
| [runtime 源码](../runtime/src/main/java/cc/star0/wear/lib/cnwearoverlay/runtime/) | `CnWearOverlay` 稳定入口、`BaseOverlay` 及各平台组件、日志、动态配色与环境模式代理 |
| [WearHapticFeedbackConstants.java](../runtime/src/main/java/com/google/wear/input/WearHapticFeedbackConstants.java) | 缺失的 Google Wear 常量桩类，方法委托给 `CnWearOverlay` |
| [Android 编译桩](../runtime/src/stubs/android/) | 仅用于插件编译内嵌 runtime，不随产物分发 |
| [consumer R8 规则](../runtime/src/main/resources/META-INF/proguard/cnwearoverlay-runtime.pro) | 保护 Compose 反射契约 |
| [Xposed 构建脚本](../xposed/app/build.gradle.kts) | 以 Android `bootClasspath` 编译 runtime，并通过 D8 生成 bridge |
| [Xposed 源码](../xposed/app/src/main/java/cc/star0/wear/xposed/cnwearoverlay/) | 模块入口、`Platform`、`Hooks`、动态配色、环境模式与输入 Hook、`WearSdkBridge` |
| [Xposed 元数据](../xposed/app/src/main/resources/META-INF/xposed/) | `java_init.list`、`module.prop`，声明 `minApiVersion=101` / `targetApiVersion=102` |
| [Xposed R8 规则](../xposed/app/proguard-rules.pro) | 保留模块入口及公开无参构造 |
| [CI 工作流](../.github/workflows/) | 自动构建、签名发版与 Maven Central 发布 |

`CnWearOverlay` 缓存当前平台组件；`BaseOverlay` 提供原样透传、boot classloader 探测、Compose 常量构造、直连马达开关检查和 OPPO 输入转换。各平台组件及具体行为见 [平台兼容](compatibility.md)。

## Gradle 插件与打包

插件仅注册在 `com.android.application`，应用在 library 模块时为 no-op 并输出 warn。六个开关默认均为 `true`：

| 开关 | 行为 |
| --- | --- |
| `enabled` | 总开关；`false` 时不添加 JAR 依赖、不注册插桩 |
| `patchHapticsKt` | 包装 `HapticsKt.getCustomRotaryConstants` 与 `AndroidComposeView.dispatchGenericMotionEvent`；即使关闭小米重映射，仍将 rotary 包的触觉调用代理到 `CnWearOverlay.performRotaryHapticFeedback`，保留旧 OPPO / 华为路径 |
| `remapXiaomiConstants` | 在 `InstrumentationScope.ALL` 中将 `View` 及其子类的触觉虚调用改为运行时代理；仅小米 OS3 执行 `4/27 -> 26`，OS4 原样透传，同时包含旧 OPPO / 华为直连逻辑 |
| `generateStub` | 注入 `cnwearoverlay-stub.jar`；仅与 `patchHapticsKt` 同时开启时才包装 `hasWearSDK(Context)`，执行 `forceWearSdk() \| orig(context)` |
| `patchDynamicColor` | 独立代理 Settings 三参数读取，处理范围见 [动态配色读取回退](compatibility.md#动态配色读取异常回退) |
| `patchAmbientMode` | 独立包装 Compose 环境模式工厂，缺少 Google 环境模式 SDK 时保持交互状态，详见 [环境模式缺库回退](compatibility.md#环境模式缺库回退) |

`ExtractRuntimeJars` 通过 `TaskProvider` 在构建期解压插件资源 `/cnwearoverlay-runtime.jar` 及按需使用的 `/cnwearoverlay-stub.jar`，输出到使用方的 `build/cnwearoverlay/`。产物以 `builtBy` 关联到 `implementation`，确保 `:app:clean` 和配置缓存下的依赖顺序正确；不得改为配置期解压。

插件使用空 classpath 与 `runtime/src/stubs/` 编译 runtime。helper JAR 包含 `cc/**` 及 consumer R8 规则，Google 桩 JAR 包含 `com/**`。编译桩不得进入运行时 JAR 或 `sourcesJar`。

## ASM 改写约束

- **防止自我递归**：`isInstrumentable` 必须排除 `cc.star0.wear.lib.cnwearoverlay.runtime.*` 和 `com.google.wear.input.WearHapticFeedbackConstants`，避免内部的 View / Settings 透传被再次代理。
- **保留 `super` 调用**：`PerformHapticFeedbackRewriter` 仅匹配 `Opcodes.INVOKEVIRTUAL`，绝不能改写 `Opcodes.INVOKESPECIAL`；否则静态代理重新虚分派可能重入子类。
- **保持包装契约**：原方法重命名为 `<name>$cnwear$orig`；新包装方法必须保持参数栈形状、`StackMapTable`（`F_NEW`）及 `visitMaxs`。`getCustomRotaryConstants` 通过 `LDC HapticConstants` 传入 `Class<?>`，确保 R8 改名后引用仍有效。
- **核实 Compose 字节码**：适配基线为 Wear Compose **1.7.2**，同时核对 **1.8.0-alpha05**。只包装已核实签名且带方法体的静态 `HapticsKt` 方法；输入分发仍要求实例方法。升级前检查实际字节码和类层次，不得盲目放宽匹配。
- **保持 worker 输入完整**：新增插桩配置时同步扩展、默认值、参数映射与 `@Input`，并核对独立开关及组合行为。

## Compose 适配基线

截至 **2026-12-08**，已检查 Google Maven 发布的 AAR 字节码及对应源码。仓库不直接依赖 Wear Compose；这里的版本表示插桩与反射契约的核查范围，不会改变使用方声明的依赖版本。

| 组件 | 稳定版基线 | 额外核查 |
| --- | --- | --- |
| `androidx.wear.compose:compose-foundation` | `1.7.2` | `1.8.0-alpha05` |
| `androidx.wear.compose:compose-material3` | `1.7.2` | `1.8.0-alpha05` |
| `androidx.compose.ui:ui-android` | `1.13.1` | `1.10.0`、`1.11.0`、`1.14.0-alpha02` |

UI 的 `1.10.0` / `1.11.0` 分别覆盖上述 Wear Compose 发布元数据中的 UI 依赖版本；最新 UI 单独核查，不能从 Wear Compose 版本推断其类结构。

当前契约如下，Gradle 与 Xposed 两端必须一致：

- `HapticsKt.getCustomRotaryConstants(View): HapticConstants` 为静态方法，`hasWearSDK(Context): boolean` 为私有静态方法；两个版本均保留相同签名。
- `HapticConstants` 为抽象基类，三个字段 `scrollFocus` / `scrollTick` / `scrollLimit` 的类型均为 `java.lang.Integer`；`HapticConstants$Wear4RotaryHapticConstants` 保留私有无参构造。创建独立实例并反射写字段的方式及 consumer R8 规则继续适用。
- `AndroidComposeView` 仍继承 `ViewGroup`，`dispatchGenericMotionEvent(MotionEvent): boolean` 为带方法体的实例方法；输入包装保留现有回退和回收语义。
- Material3 仍以三参数 `Settings.Global.getInt` 读取 `dynamic_color_theme_enabled`，由现有代理处理，详见 [动态配色读取回退](compatibility.md#动态配色读取异常回退)。

后续升级以 [Wear Compose 发布记录](https://developer.android.com/jetpack/androidx/releases/wear-compose)及 [Google Maven 版本元数据](https://dl.google.com/dl/android/maven2/androidx/wear/compose/compose-foundation/maven-metadata.xml)为入口，再核查实际产物。静态签名一致不代表已完成使用方 Release R8 或真机验证。

## 环境模式工厂保护

[AmbientModeClassVisitor](../plugin/src/main/java/cc/star0/wear/lib/cnwearoverlay/gradle/asm/AmbientModeClassVisitor.java) 仅包装已核查的静态方法 `LocalAmbientModeManagerKt.rememberAmbientModeManager(Composer, int): AmbientModeManager`，保留原方法为 `rememberAmbientModeManager$cnwear$orig`。包装入口通过 `LDC AmbientModeManager` 传入应用接口的 `Class<?>`，调用共享 `AmbientModeCompat.fallback`；SDK 完整时得到 `null` 并执行原方法，缺库时直接返回交互态代理。分支保持原参数栈与帧表，不创建 Google 类或系统服务。

`AmbientModeCompat` 单独通过 boot classloader 探测 `com.google.wear.Sdk` 和环境模式类，不使用品牌判断或触觉桩的 `forceWearSdk`。代理按应用的接口类缓存，不持有 Activity 或 Composer。状态为应用类加载器中的 `AmbientMode$Interactive.INSTANCE`；`withAmbientTick` 反射应用协程库的 `DelayKt.awaitCancellation(Continuation)`，保留页面退出时的取消行为。详细范围见 [环境模式缺库回退](compatibility.md#环境模式缺库回退)。

## Xposed Hook 与 bridge

模块基于 `libxposed` API **102**，不 Hook `system_server` 或系统框架进程。`CnWearOverlayModule` 通过 `META-INF/xposed/java_init.list` 加载，必须保留公开无参构造；仅在 `onPackageReady` 且 `param.isFirstPackage()` 为真时调用 `Hooks.install`。

安装顺序如下：

1. 独立安装 `DynamicColorHook`。
2. 独立安装 `AmbientModeHook`；SDK 完整或工厂已由 Gradle 包装时跳过。
3. 探测平台；非激活平台到此退出表冠适配。
4. 仅 `XIAOMI_OS3` / `OPPO_LEGACY` / `HUAWEI` Hook `View.performHapticFeedback(int)` 与 `(int, int)`，并 `deoptimize`；小米 OS4 不安装这项 View Hook。
5. OPPO 安装 `CrownMouseHook`。
6. 安装 `WearSdkBridge`。
7. 按名查找并 Hook `HapticsKt.getCustomRotaryConstants`。

动态配色、环境模式、输入、bridge 与 Compose Hook 分别捕获安装异常。动态配色与环境模式回退不依赖平台识别；动态配色也不依赖 Compose 类名；按名称查找的 Compose Hook 遇到目标类被混淆时可能跳过，View Hook 与 bridge 仍分别尝试安装。

`Hooks.hookViewPerformHapticFeedback` 在旧 OPPO 常量 `12` 命中时调用模块主 DEX 的 `CnWearOverlay.performOppoLegacyScrollFeedback`，在华为常量 `19/18/20` 命中时调用 `CnWearOverlay.performHuaweiRotaryFeedback`。无论结果为 `true` 或 `false` 均不再调用 `chain.proceed`，避免重入重载或回退到系统震动。

`CrownMouseHook` 使用 `ExceptionMode.PASSTHROUGH` 保留原始异常；安装前探测 `dispatchGenericMotionEvent$cnwear$orig`。应用已被 Gradle 插件包装时跳过输入 Hook，避免双重转换。

bridge 由 `compileWearSdkBridge` → `wearSdkBridgeJar` → `dexWearSdkBridge` 生成，使用 Android boot classpath，D8 的 `--min-api` 与 APK 的 `minSdk` 共用 `minimumSdk`。bridge 不经过主 APK 的 R8。完整 runtime 与 Google 常量桩打入 `assets/cnwearoverlay/classes.dex`。模块主 DEX 的辅助类来自同次编译的 `moduleRuntimeJar`，不包含 Google 桩。

`WearSdkBridge` 仅在目标 `BaseDexClassLoader` 缺少 Google 常量类时，将兼容 DEX 追加至 `pathList.dexElements` 末尾，保留应用或系统已有类优先；校验失败必须原子回滚。

## Android 桩与 R8

在 runtime 使用新的 `android.*` 类或方法时，必须同步在 `runtime/src/stubs/android/` 补齐精确签名。插件用编译桩、Xposed 用真实 Android SDK 编译同份源码，两种环境均需核对。

consumer 规则使用 `-keep,allowshrinking,allowoptimization` 保留 `HapticConstants` 类名，以支持 `cls.getName() + "$Wear4RotaryHapticConstants"`；用 `-keepclassmembers` 保护三个反射字段，防止常量传播；以 `-if` 条件保留具体子类及无参构造。环境模式规则保留 `AmbientModeManager` 接口方法名、状态类名及 `AmbientMode$Interactive.INSTANCE`，以及 `kotlin.coroutines.Continuation` 类名和 `DelayKt.awaitCancellation` 反射入口。修改反射字段或类名拼接逻辑时同步更新规则，并在实际使用方的 Release R8 构建中验证。
