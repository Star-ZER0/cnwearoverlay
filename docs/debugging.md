# 日志与排查

[返回文档索引](README.md)

## 开启诊断日志

运行时通过 `OverlayLog` 输出诊断信息，tag 为 `CnWearOverlay`。日志默认关闭，每次使用 `Log.isLoggable("CnWearOverlay", Log.DEBUG)` 动态判断。

使用 Gradle 插件时，先以包含诊断代码的本仓库版本重新构建并安装**使用方应用**；只构建插件不会更新手表 APK。Debug 与 Release 均可开启日志；使用方若配置了移除 `android.util.Log` 的 R8 规则，应先停用。

连接 ADB 后，在电脑终端运行，把 `your.application.id` 替换为目标应用包名：

```shell
adb shell setprop log.tag.CnWearOverlay DEBUG
adb shell am force-stop your.application.id
adb logcat -b main -b system -b crash -v threadtime -T 1 "*:V" > cnwearoverlay-logcat.txt
```

必须从应用冷启动前开始抓取：平台组件 `CnWearOverlay.activeComponent` 与反射入口 `Api.INSTANCE` 只初始化一次，应用启动后才开启日志会漏掉探测和初始化结果。

## 复现与观察

1. 保持日志抓取，手动启动应用并进入有表冠操作的列表或选择器。
2. 慢转、快转、反向转动表冠各数秒，并滚到列表边界。
3. 复现所遇问题，完成后按 Ctrl+C 保存日志。

保留应用和系统进程的完整日志，先不要只按应用 PID 或本库 tag 过滤。日志可用于核对系统类探测、平台常量、事件 source / axis、是否发生转换、消费结果、原事件回退以及直连触觉失败阶段。

较新系统可另抓：

```shell
adb shell dumpsys vibrator_manager
```

服务不存在时保留错误。厂商直接调用马达的记录未必出现在标准 vibrator dump 中，空记录不能证明没有调用；反射调用成功也不能证明马达实际执行。最终震感、系统 / View 开关、权限与边界反馈仍需真机核对，参见 [验证建议](development.md#按修改范围验证)。

排查结束后关闭诊断日志：

```shell
adb shell setprop log.tag.CnWearOverlay ""
```

也可把日志等级设为 `INFO`。动态配色问题的处理范围见 [动态配色](dynamic-color.md)，平台探测与常量见 [平台兼容](compatibility.md)。
