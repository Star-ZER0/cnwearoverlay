# 平台兼容

[返回项目文档](../README.md#项目文档)

本文汇总表冠适配、缺失 Wear SDK 与动态配色读取的兼容范围。表冠适配通过系统类识别平台，缺失库与动态配色回退独立生效。

## 探测原则

只通过 root/boot classloader 调用 `Class.forName(name, false, boot)`，不依赖品牌字符串，不命中应用内置桩类或第三方 SDK，也不提前触发类初始化。

boot classpath 存在 `com.google.wear.input.WearHapticFeedbackConstants` 时优先认定为原生 Wear OS，停止触觉和输入适配；动态配色读取回退独立生效。平台识别在 runtime 的 `CnWearOverlay` / `BaseOverlay` 子类与 Xposed 的 `Platform` / `Hooks` 中分别实现，修改时必须同步两端。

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

## 缺失 Wear SDK 兼容

部分国产安卓手表没有 `com.google.wear.*`，或仅提供触觉常量等少量类型。Android 版本足够高、触觉类存在，都不能保证 Google Wear 服务可用。缺失的 `Sdk`、`WearApiVersion`、manager、回调接口及方法签名中的类型，都可能导致 AndroidX 或应用在加载时崩溃。

共享 [兼容实现](../runtime/src/main/java/com/google/wear/) 以 Android 37 `optional/wear-sdk.jar` 的 67 个公开类型及其公开方法、常量为基线，包括嵌套类型：

| API | 缺少真实 SDK 时的行为 |
| --- | --- |
| `Sdk` / `WearApiVersion` | 版本值为 `0`，能力与版本查询为 `false`；已知 manager 返回不可用对象，避免 AndroidX 直接解引用时出现空指针 |
| 环境模式 | 提供 controller 与注册接口，保持交互态；不合成环境模式切换，不持有 Activity 或监听器 |
| 手势 | 支持动作与已启用动作为空，不合成手势事件 |
| 手机交互 | 状态监听通过调用方 Executor 返回不可用；启动请求调用失败回调，避免永久等待 |
| Tiles / Complications / 表盘推送 | 列表查询返回空列表，写入及安装通过失败回调结束 |
| 系统模式与设置 | 模式报告不支持，布尔状态为关闭，不修改系统设置 |
| 表盘数据、文本与表达式 | 保存本地值；时间格式使用 Android ICU，表达式不求值；Parcel 仅支持本实现往返，不兼容 Google 私有 IPC 格式 |
| `WearHapticFeedbackConstants` | 继续委托现有平台触觉实现 |

回退 manager 只保证缺失库场景可降级，不提供 Google 服务或读取厂商的同类服务状态。应用仍应处理不支持及异步失败。`Sdk` 的能力判断与表冠适配强制启用常量的 `hasWearSDK` 包装相互独立；不得为了通过探测而把通用 SDK 能力声明为可用。

Gradle 的 `generateStub=true` 注入兼容类和保护系统 SDK 优先级所需的 R8 规则。Xposed 在目标应用首个 `onPackageReady` 内、平台探测及 Compose 类加载之前补缺；检测完整清单，不以单个触觉类存在为依据。真实系统或应用实现始终优先，已有类不会被覆盖。详细顺序见 [bridge 架构](architecture.md#xposed-hook-与-bridge)。

覆盖边界：

- 基线之外的私有类、厂商扩展及后续 SDK 新增 API 仍需根据崩溃栈补充。
- 仅补充缺失类，不能修复已存在类的错误实现或方法签名；应用自行打包同名实现时，Gradle 接入需关闭 `generateStub` 避免重复类。
- Xposed 无法挽救 `onPackageReady` 之前已经发生的类加载失败；追加失败会恢复原 DEX 列表，但不能撤销 ART 已完成的类加载。
- Android 桩不进入交付物；运行时依赖对应 Android API 的接口仍受设备 API 版本限制。
- 本地回归测试以 Robolectric Android 34 覆盖 manager 降级、异步回调与 Parcel；不代表国产固件、真实 Wear OS 或 Hook 框架的真机验证。

开发检查命令：`./xposed/gradlew -p . :plugin:build`、`./xposed/gradlew -p xposed :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease`。测试源码位于 `runtime/src/test/java` 及 `xposed/app/src/test/java`，由 Xposed 构建执行，共享同一份 runtime 实现。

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

## 版本与覆盖边界

- Gradle 插件编译依赖 AGP API **9.4.1**；使用方的 AGP 兼容性需随项目验证。
- 当前稳定适配基线为 Wear Compose **1.7.2**，另已核对 **1.8.0-alpha05**；Compose UI 核查范围及具体契约见 [Compose 适配基线](architecture.md#compose-适配基线)。
- 已核查的 Wear Compose 在 Android API 35 及以下使用自定义表冠触觉路径；API 36 起使用系统 `ScrollFeedbackProvider`，不经过 `getCustomRotaryConstants`。当前补丁不强制切换这条路径，API 36 及以上厂商设备的触觉适配仍需真机验证。
- Xposed 声明 `minSdk 26`，bridge DEX 使用 D8 `--min-api 29`；低版本系统的完整功能兼容性尚需验证。
- Xposed 按名称查找 Compose 类；名称被混淆后 Hook 可能跳过。View Hook 与 SDK bridge 分别尝试安装，效果取决于应用和设备。
- 模块只处理目标应用进程；LSPosed、LSPatch 等框架需支持对应现代 libxposed API。嵌入框架的实际兼容性需在设备上验证。
- 编译、静态检查或类探测成功均不代表真机马达执行与震感正确。
