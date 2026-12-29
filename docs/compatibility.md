# 平台兼容

[返回项目文档](../README.md#项目文档)

本文汇总表冠适配、动态配色读取和环境模式的兼容范围。表冠适配通过系统类识别平台，动态配色与环境模式回退独立生效。

## 探测原则

只通过 root/boot classloader 调用 `Class.forName(name, false, boot)`，不依赖品牌字符串，不命中应用内置桩类或第三方 SDK，也不提前触发类初始化。

boot classpath 存在 `com.google.wear.input.WearHapticFeedbackConstants` 时优先认定为原生 Wear OS，停止触觉和输入适配；动态配色与环境模式回退独立生效。平台识别在 runtime 的 `CnWearOverlay` / `BaseOverlay` 子类与 Xposed 的 `Platform` / `Hooks` 中分别实现，修改时必须同步两端。

## 平台适配矩阵

严格按表中顺序探测。常量顺序为 `(focus, tick, limit)`。

| 优先级 | 平台状态 | Boot classpath 标记 | Compose 常量 | View 触觉处理 | OPPO 输入转换 |
| --- | --- | --- | --- | --- | --- |
| 1 | Google Wear OS（Inactive） | `com.google.wear.input.WearHapticFeedbackConstants` | 回落原逻辑 | 原样透传 | 否 |
| 2 | `XIAOMI`（OS4） | `miwear.os.VibrationEffectIdV2` | `(19, 18, 20)` | 原样透传 | 否 |
| 3 | `XIAOMI_OS3` | `miwear.os.VibrationEffectId` 或 `com.xiaomi.miwear.input.WearHapticFeedbackConstants`，且无 V2 类 | `(19, 18, 20)` | `4/27 -> 26` | 否 |
| 4 | `OPPO_MODERN` | 同时存在 `android.os.linearmotorvibrator.LinearmotorVibrator` 与 `android.view.HapticScrollFeedbackProvider` | `(12, 12, 12)` | 系统将 `12` 路由到波形 `302` | 是，仅 `oplus_crown` |
| 5 | `OPPO_LEGACY` | 存在上述 `LinearmotorVibrator`，不存在 `HapticScrollFeedbackProvider` | `(12, 12, 12)` | 拦截 `12`，直连波形 `302` / 强度 `2` | 是，不限制设备名 |
| 6 | `HUAWEI` | `com.huawei.android.os.VibratorEx` | `(19, 18, 20)` | 拦截 `19/18/20`，直连 `watchhaptic.crown.*` | 否 |
| 7 | Unknown（Inactive） | 上述标记均不存在 | 回落原逻辑 | 原样透传 | 否 |

## 小米两代系统

[XiaomiHaptics](../runtime/src/main/java/cc/star0/wear/lib/cnwearoverlay/runtime/XiaomiHaptics.java) 对应 `XIAOMI`，[XiaomiOs3Haptics](../runtime/src/main/java/cc/star0/wear/lib/cnwearoverlay/runtime/XiaomiOs3Haptics.java) 对应 `XIAOMI_OS3`。OS4 新增 `miwear.os.VibrationEffectIdV2`，同时保留旧标记，因此必须先匹配新代，再匹配旧代。

仅 OS3 将 `CLOCK_TICK(4)` / `SEGMENT_FREQUENT_TICK(27)` 重映射为 `SEGMENT_TICK(26)`，修复系统将其映射到 `TEXTURE_TICK(21)` 导致的持续振动。OS4 已由系统修复，保持原样透传，Xposed 不安装这项 View Hook。两代均继续补充 Compose 常量和缺失 SDK。

V2 类用于区分 framework 代际，不代表 V2 马达模式已启用。项目不读取或修改 `ro.product.vibrate_v2`，也不依赖版本字符串或 `SDK_INT` 区分两代。`CnWearOverlay.isXiaomi()` 包含两代，`isXiaomiOs3()` 仅匹配 OS3；其他固件的标记与真机行为仍需验证。

## OPPO 与华为直连触觉

[OppoLegacyHaptics.perform](../runtime/src/main/java/cc/star0/wear/lib/cnwearoverlay/runtime/OppoLegacyHaptics.java) 与 [HuaweiHaptics.perform](../runtime/src/main/java/cc/star0/wear/lib/cnwearoverlay/runtime/HuaweiHaptics.java) 均先经过 `BaseOverlay.canPerformDirectHaptic`：

- View 必须非空且已附加到窗口。
- 尊重 View 的触觉开关，除非调用 flags 包含 `1`。
- 尊重 `Settings.System.haptic_feedback_enabled`，除非 flags 包含 `2`；读取失败时不播放。

旧 OPPO 反射 `linearmotor` 服务及 `WaveformEffect`，设置 `effectType=302`、`strength=2`、`loop=false`、`asynchronous=false`。调用前校验 `getEffectType()` 仍为 `302`；部分不支持高压马达的固件会降级为 `6`，此时直接返回 `false`。反射、服务、权限或马达能力不可用时也返回 `false`，不回退到其他震动。

华为通过 `VibratorEx.isSupportHwVibrator` / `setHwVibrator` 检查并播放；支持结果按效果名缓存在 `SUPPORTED_EFFECTS`，不在强度档位间回退：

| 常量 | 效果 |
| --- | --- |
| `SCROLL_TICK(18)` | `watchhaptic.crown.strength1` |
| `SCROLL_ITEM_FOCUS(19)` | `watchhaptic.crown.strength2` |
| `SCROLL_LIMIT(20)` | `watchhaptic.crown.strength3` |

不支持、无 `VIBRATE` 权限或反射失败时返回 `false`，不重入 View。华为输入本身为标准 `SOURCE_ROTARY_ENCODER`，无需转换。

## OPPO 输入转换

`BaseOverlay.rotaryEvent` 只对 OPPO 生效，要求 `ACTION_SCROLL`、来源包含 `SOURCE_MOUSE` 且不包含 `SOURCE_ROTARY_ENCODER`、`pointerCount == 1`、`AXIS_VSCROLL` 为有限非零浮点数。MODERN 还要求 `InputDevice.getName()` 精确为 `oplus_crown`，LEGACY 不限制设备名。

仅复制 `PointerProperties` / `PointerCoords`，把 `AXIS_VSCROLL` 原值写入 `AXIS_SCROLL`，并设置 source 为 `SOURCE_ROTARY_ENCODER`，不缩放、不取反。

转换事件未被消费时，必须用原始事件重试一次。正常返回和异常路径的 `finally` 均调用 `recycleRotaryEvent`，仅回收自己创建的副本，不得回收或篡改调用方原始事件。Xposed 与 Gradle 包装同时存在时还需遵守 [防止双重转换的约束](architecture.md#xposed-hook-与-bridge)。

## 动态配色读取异常回退

### 问题与结果

部分系统仅允许 `targetSdkVersion <= 34` 的应用读取 `dynamic_color_theme_enabled`。Wear Compose Material3 通过 `Settings.Global.getInt(ContentResolver, String, int)` 检查动态配色开关时，高 targetSdk 应用可能遇到：

```text
SecurityException: Settings key: <dynamic_color_theme_enabled> is only readable to apps with targetSdkVersion lower than or equal to: 34
```

Gradle 插件与 Xposed 模块均先执行原始读取，仅在这个键抛出 `SecurityException` 时返回 `0`，即动态配色关闭。此时 `dynamicColorScheme(context)` 返回 `null`，由应用使用自身默认配色，无需降低 targetSdk。

### 处理边界

共享实现为 [DynamicColorSettings.java](../runtime/src/main/java/cc/star0/wear/lib/cnwearoverlay/runtime/DynamicColorSettings.java)。

| 读取结果 | 处理 |
| --- | --- |
| 正常返回数值 | 原样返回 |
| 设置缺失 | 保留调用方原始默认值 |
| 精确键 `dynamic_color_theme_enabled` 抛出 `SecurityException` | 返回 `0`，即使调用方传入其他默认值 |
| 其他键抛出 `SecurityException` | 继续抛出同一个异常对象 |
| 其他异常 | 原样传递，不捕获 |

回退不修改系统设置、不缓存读取失败，也不依赖品牌、表冠平台或系统是否存在 Google Wear SDK。原生 Wear OS 和未知平台均可独立使用此兼容。

### Gradle 插件

`patchDynamicColor` 默认开启，可在 `cnWearOverlay` 扩展中单独关闭。总开关 `enabled=false` 时不执行任何插桩。

ASM 仅匹配 `Settings.Global.getInt(ContentResolver, String, int)` 的 `INVOKESTATIC`，描述符为 `(Landroid/content/ContentResolver;Ljava/lang/String;I)I`。调用点改为 `DynamicColorSettings.getGlobalInt`，保持参数栈与返回值不变，不依赖 Compose 类名或方法名，因此同一调用出现在应用或依赖其他类中也可处理。

其他重载、反射调用和直接使用 `ContentResolver` 的读取不属于当前 Gradle 补丁范围。必须保留 [runtime 插桩排除规则](architecture.md#asm-改写约束)，防止代理内部原始 Settings 调用被再次改写而递归。

### Xposed 模块

[DynamicColorHook.java](../xposed/app/src/main/java/cc/star0/wear/xposed/cnwearoverlay/DynamicColorHook.java) Hook 同一三参数重载并去优化。原始调用抛出 `SecurityException` 时，委托 `DynamicColorSettings.onGlobalIntReadDenied` 处理；使用 `ExceptionMode.PASSTHROUGH` 保留未处理异常。

Hook 在平台探测之前独立安装于所选应用进程，不依赖 `HapticsKt` 是否存在或被混淆。其他重载或绕过这个方法直接读取 `ContentResolver` 的路径尚未适配。

### 维护与验证

修改兼容范围或回退值时，核对 Gradle 与 Xposed 两端，并同步本页。检查正常值、缺失键默认值、目标键被拒绝、其他键同一异常对象传递、其他异常传递、独立开关，以及原生 Wear OS / 未知平台的 Xposed 安装路径。

日志沿用 `CnWearOverlay` 的动态 DEBUG 开关。在 targetSdk > 34 的受限设备上冷启动实测，确认应用能采用自身默认主题。

## 环境模式缺库回退

Wear Compose **1.7.2** 的 `rememberAmbientModeManager()` 会创建 `AmbientModeManagerImpl`，构造时直接调用 `com.google.wear.services.ambient.AmbientComponentState.makeActivityStateRegistry()`。部分非 Wear OS 设备缺少该类，会抛出 `NoClassDefFoundError`。Android 系统版本较高或存在触觉常量桩，都不能证明环境模式 SDK 可用。

Gradle 插件与 Xposed 共用 [AmbientModeCompat.java](../runtime/src/main/java/cc/star0/wear/lib/cnwearoverlay/runtime/AmbientModeCompat.java)，只通过 boot classloader、禁止初始化地探测 `com.google.wear.Sdk` 和所需环境模式类。完整时保留原厂管理器；缺失时在创建它之前返回 `AmbientModeManager` 的交互态代理，不执行 `AmbientModeManagerImpl` 的构造和监听注册。

缺库时 `currentAmbientMode` 始终为 `AmbientMode.Interactive`，不提供系统环境模式切换或 tick。`withAmbientTick` 使用应用自身的 `kotlinx.coroutines.awaitCancellation` 挂起直到取消，不执行 tick 回调、不创建忙循环，取消和其他异常继续传递。这项处理只降级 Compose 环境模式能力，不提供系统 AOD 功能。

Gradle 的 `patchAmbientMode` 默认开启，独立于 `patchHapticsKt`、`generateStub` 和 `patchDynamicColor`；总开关 `enabled=false` 时同样关闭。补丁只匹配 `LocalAmbientModeManagerKt.rememberAmbientModeManager(Composer, int): AmbientModeManager`，原方法保留为 `rememberAmbientModeManager$cnwear$orig`。consumer R8 规则保护代理分发的方法名、`AmbientMode.Interactive` 单例及应用的协程反射入口。

Xposed 在平台探测前独立安装 [AmbientModeHook.java](../xposed/app/src/main/java/cc/star0/wear/xposed/cnwearoverlay/AmbientModeHook.java)，SDK 完整时跳过；检测到 Gradle 包装也跳过，避免重复处理。目标被混淆、提前内联或未使用上述工厂时，Hook 不保证生效；直接构造 `AmbientModeManagerImpl` 或直接调用 Google SDK 不属于当前补丁范围。

使用方 Release R8 构建核查真实 Wear Compose **1.7.2** 和 Compose Runtime **1.10.0** AAR 的工厂插桩及反射规则。这个环境模式入口尚未核查其他 Wear Compose 版本；小米、OPPO、华为与原生 Wear OS 的冷启动、重组、退出页面和息屏行为仍需真机验证。

## 版本与覆盖边界

- Gradle 插件编译依赖 AGP API **9.4.1**；使用方的 AGP 兼容性需随项目验证。
- 当前稳定适配基线为 Wear Compose **1.7.2**，另已核对 **1.8.0-alpha05**；Compose UI 核查范围及具体契约见 [Compose 适配基线](architecture.md#compose-适配基线)。
- 已核查的 Wear Compose 在 Android API 35 及以下使用自定义表冠触觉路径；API 36 起使用系统 `ScrollFeedbackProvider`，不经过 `getCustomRotaryConstants`。当前补丁不强制切换这条路径，API 36 及以上厂商设备的触觉适配仍需真机验证。
- Xposed APK 的 `minSdk` 和 bridge DEX 的 D8 `--min-api` 均为 28（Android 9.0）。该版本上的 Hook 与 bridge 注入仍需真机验证。
- Xposed 按名称查找 Compose 类；名称被混淆后 Hook 可能跳过。View Hook 与 SDK bridge 分别尝试安装，效果取决于应用和设备。
- 模块只处理目标应用进程；LSPosed、LSPatch 等框架需支持对应现代 libxposed API。嵌入框架的实际兼容性需在设备上验证。
- 编译、静态检查或类探测成功均不代表真机马达执行与震感正确。
