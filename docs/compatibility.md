# 平台兼容

[返回文档索引](README.md)

表冠适配通过系统类识别平台。适配边界与运行环境限制如下；构建依赖版本见 [构建与发布](development.md)，动态配色的独立兼容见 [动态配色](dynamic-color.md)。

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

## 版本与覆盖边界

- Gradle 插件编译依赖 AGP API **9.4.1**；使用方的 AGP 兼容性需随项目验证。
- 当前 Compose 补丁针对 Wear Compose **1.6.2** 的类结构与方法签名，升级后需重新验证实际字节码。
- Xposed 声明 `minSdk 26`，bridge DEX 使用 D8 `--min-api 29`；低版本系统的完整功能兼容性尚需验证。
- Xposed 按名称查找 Compose 类；名称被混淆后 Hook 可能跳过。View Hook 与 SDK bridge 分别尝试安装，效果取决于应用和设备。
- 模块只处理目标应用进程；LSPosed、LSPatch 等框架需支持对应现代 libxposed API。嵌入框架的实际兼容性需在设备上验证。
- 编译、静态检查或类探测成功均不代表真机马达执行与震感正确；验证建议见 [构建与发布](development.md#按修改范围验证)。
