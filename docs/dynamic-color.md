# 动态配色读取异常回退

[返回文档索引](README.md)

## 问题与结果

部分系统仅允许 `targetSdkVersion <= 34` 的应用读取 `dynamic_color_theme_enabled`。Wear Compose Material3 通过 `Settings.Global.getInt(ContentResolver, String, int)` 检查动态配色开关时，高 targetSdk 应用可能遇到：

```text
SecurityException: Settings key: <dynamic_color_theme_enabled> is only readable to apps with targetSdkVersion lower than or equal to: 34
```

Gradle 插件与 Xposed 模块均先执行原始读取，仅在这个键抛出 `SecurityException` 时返回 `0`，即动态配色关闭。此时 `dynamicColorScheme(context)` 返回 `null`，由应用使用自身默认配色，无需降低 targetSdk。

## 处理边界

共享实现为 [DynamicColorSettings.java](../runtime/src/main/java/cc/star0/wear/lib/cnwearoverlay/runtime/DynamicColorSettings.java)。

| 读取结果 | 处理 |
| --- | --- |
| 正常返回数值 | 原样返回 |
| 设置缺失 | 保留调用方原始默认值 |
| 精确键 `dynamic_color_theme_enabled` 抛出 `SecurityException` | 返回 `0`，即使调用方传入其他默认值 |
| 其他键抛出 `SecurityException` | 继续抛出同一个异常对象 |
| 其他异常 | 原样传递，不捕获 |

回退不修改系统设置、不缓存读取失败，也不依赖品牌、表冠平台或系统是否存在 Google Wear SDK。原生 Wear OS 和未知平台均可独立使用此兼容。

## Gradle 插件

`patchDynamicColor` 默认开启，可在 `cnWearOverlay` 扩展中单独关闭。总开关 `enabled=false` 时不执行任何插桩。

ASM 仅匹配 `Settings.Global.getInt(ContentResolver, String, int)` 的 `INVOKESTATIC`，描述符为 `(Landroid/content/ContentResolver;Ljava/lang/String;I)I`。调用点改为 `DynamicColorSettings.getGlobalInt`，保持参数栈与返回值不变，不依赖 Compose 类名或方法名，因此同一调用出现在应用或依赖其他类中也可处理。

其他重载、反射调用和直接使用 `ContentResolver` 的读取不属于当前 Gradle 补丁范围。必须保留 [runtime 插桩排除规则](architecture.md#asm-改写约束)，防止代理内部原始 Settings 调用被再次改写而递归。

## Xposed 模块

[DynamicColorHook.java](../xposed/app/src/main/java/cc/star0/wear/xposed/cnwearoverlay/DynamicColorHook.java) Hook 同一三参数重载并去优化。原始调用抛出 `SecurityException` 时，委托 `DynamicColorSettings.onGlobalIntReadDenied` 处理；使用 `ExceptionMode.PASSTHROUGH` 保留未处理异常。

Hook 在平台探测之前独立安装于所选应用进程，不依赖 `HapticsKt` 是否存在或被混淆。其他重载或绕过这个方法直接读取 `ContentResolver` 的路径尚未适配。

## 维护与验证

修改兼容范围或回退值时，核对 Gradle 与 Xposed 两端，并同步本页。检查正常值、缺失键默认值、目标键被拒绝、其他键同一异常对象传递、其他异常传递、独立开关，以及原生 Wear OS / 未知平台的 Xposed 安装路径。

日志沿用 `CnWearOverlay` 的动态 DEBUG 开关，抓取方式见 [日志与排查](debugging.md)。在 targetSdk > 34 的受限设备上冷启动实测，确认应用能采用自身默认主题。
