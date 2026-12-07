# 构建与发布

[返回文档索引](README.md)

## 工具链

以下版本以当前构建脚本为准；根构建与 `xposed/` 构建相互独立。

| 项目 | 当前配置 | 来源 |
| --- | --- | --- |
| Gradle Wrapper | `9.7.1` | [gradle-wrapper.properties](../xposed/gradle/wrapper/gradle-wrapper.properties) |
| Gradle JVM / CI JDK | Java `25` / Temurin `25` | [daemon JVM 配置](../xposed/gradle/gradle-daemon-jvm.properties)、[Build](../.github/workflows/build.yml) |
| Java 源码与产物目标 | `17`，覆盖插件、runtime、Xposed 与 bridge | [插件构建](../plugin/build.gradle.kts)、[Xposed 构建](../xposed/app/build.gradle.kts) |
| 插件 compile-only 依赖 | AGP API `9.4.1`、ASM `9.10.1`、Kotlin stdlib `2.4.20` | [插件构建](../plugin/build.gradle.kts) |
| Maven 发布插件 | `com.vanniktech.maven.publish:0.37.0` | [插件构建](../plugin/build.gradle.kts) |
| Xposed AGP | `9.3.3` | [Xposed 根构建](../xposed/build.gradle.kts) |
| Xposed Android SDK | compile / target `37`、min `26`、Build Tools `37.0.0` | [Xposed 应用构建](../xposed/app/build.gradle.kts) |
| libxposed | `io.github.libxposed:api:102.0.0`，`compileOnly`，不打包进 APK | [Xposed 应用构建](../xposed/app/build.gradle.kts) |
| Xposed ABI | `arm64-v8a`、`armeabi-v7a` | [Xposed 应用构建](../xposed/app/build.gradle.kts) |

## 本地构建

命令均从仓库根目录执行，共用 `xposed/` 下的 Wrapper，以 `-p` 指定工程。构建 Xposed 需设置 `ANDROID_HOME`，或在被忽略的 `xposed/local.properties` 配置 `sdk.dir`；不要提交本机绝对路径。

Windows PowerShell：

```powershell
# 插件与元数据校验
.\xposed\gradlew.bat -p . :plugin:build :plugin:validatePlugins

# 仅生成内嵌 runtime / stub JAR
.\xposed\gradlew.bat -p . :plugin:cnWearRuntimeHelperJar :plugin:cnWearRuntimeStubJar

# Xposed Debug / Release APK 与 Lint
.\xposed\gradlew.bat -p xposed :app:assembleDebug :app:assembleRelease
.\xposed\gradlew.bat -p xposed :app:lintRelease

git diff --check
```

macOS / Linux 使用 `bash` 调用 Wrapper，无需先修改脚本执行权限：

```bash
bash ./xposed/gradlew -p . :plugin:build :plugin:validatePlugins
bash ./xposed/gradlew -p . :plugin:cnWearRuntimeHelperJar :plugin:cnWearRuntimeStubJar
bash ./xposed/gradlew -p xposed :app:assembleDebug :app:assembleRelease
bash ./xposed/gradlew -p xposed :app:lintRelease
git diff --check
```

这些命令按修改范围选择执行。用户限制下载或编译时遵循其要求，只执行允许的检查，并在交付时说明未验证范围。

## 版本、签名与发布凭据

插件版本、APK `versionName` 和 `versionCode` 的唯一来源是 [version.properties](../version.properties)。发版前同步递增 `version` 与 `versionCode`；tag 去除可选 `v` 前缀后，必须精确等于 `version`，且不能为 `-SNAPSHOT`。

Xposed Release 签名使用以下环境变量；未提供签名配置时，Release APK 为未签名产物。

| 环境变量 | 用途 |
| --- | --- |
| `ANDROID_KEYSTORE_PATH` | 本地签名 keystore 路径 |
| `ANDROID_KEYSTORE_PASSWORD` | keystore 密码 |
| `ANDROID_KEY_ALIAS` | 签名别名 |
| `ANDROID_KEY_PASSWORD` | 私钥密码 |

Maven Central 发布插件 `cc.star0.wear.lib:cnwearoverlay` 及插件 marker，任务为 `:plugin:publishAndReleaseToMavenCentral`。需要 `ORG_GRADLE_PROJECT_mavenCentralUsername`、`ORG_GRADLE_PROJECT_mavenCentralPassword`、`ORG_GRADLE_PROJECT_signAllPublications=true`、`ORG_GRADLE_PROJECT_signingInMemoryKey` 与 `ORG_GRADLE_PROJECT_signingInMemoryKeyPassword`。

## 自动构建与发布

- [Build](../.github/workflows/build.yml) 在任意分支提交、PR 或手动触发时构建插件与 Xposed Debug / Release APK。APK 与 R8 mapping 上传到 Actions artifacts，保留 **14 天**；Debug 使用调试签名，Release 未签名。
- [Release](../.github/workflows/release.yml) 在推送 tag 时校验版本，构建插件、签名 Release APK、运行 Lint 与 `apksigner` 校验，再发布 GitHub Release 和 Maven Central。
- 带 `-dev` 等后缀的版本发布为 GitHub prerelease，不设为 latest；Release artifacts 包含 APK、mapping 与 SHA256，保留 **90 天**。
- CI 签名凭据为 `ANDROID_KEYSTORE_BASE64`、`ANDROID_KEYSTORE_PASSWORD`、`ANDROID_KEY_ALIAS`、`ANDROID_KEY_PASSWORD`；工作流将 base64 keystore 转为临时文件并设置 `ANDROID_KEYSTORE_PATH`。
- Central Portal 与签名的仓库 secrets 为 `MAVEN_CENTRAL_USERNAME`、`MAVEN_CENTRAL_PASSWORD`、`MAVEN_SIGNING_KEY`、`MAVEN_SIGNING_PASSWORD`，由工作流映射为上述 Gradle 环境变量。

## 按修改范围验证

当前仓库没有自动化单元测试或 UI / Instrumentation 测试。构建成功不代表真机触觉、马达权限或 R8 后的反射逻辑正确。

| 修改范围 | 验证建议 |
| --- | --- |
| 插件打包或扩展 | `:plugin:build`、`:plugin:validatePlugins`；核查两个内嵌 JAR 内容、配置缓存与 clean 后依赖顺序 |
| ASM 插桩 | 插件构建后，结合真实 Wear Compose 使用方做 Release R8 构建；检查 View 子类、`super` 调用、五个开关组合及 `StackMapTable` |
| runtime / 平台逻辑 | 同时构建插件与 Xposed `:app:assembleRelease`，确认编译桩与真实 SDK 均通过；核对 `Platform` 和 `Hooks` 同步 |
| consumer R8 规则 | 真实使用方做 Release R8 构建，检查 mapping 中 `HapticConstants` / 具体子类及三个字段的反射可用性 |
| Xposed Hook / bridge | `:app:assembleRelease`、`:app:lintRelease`；检查 APK 内的 `assets/cnwearoverlay/classes.dex`、`META-INF/xposed/`，并实测目标设备 |
| 动态配色 | 覆盖 [异常边界与平台无关路径](dynamic-color.md#维护与验证)，在 targetSdk > 34 受限设备上冷启动实测 |
| 文档 | 核对路径、版本、命令、Markdown 链接与当前源码；检查 `git diff --check` |

交付时简明列出修改、实际执行的构建 / 检查命令及结果，以及未在真机覆盖的设备与场景。日志抓取见 [日志与排查](debugging.md)。
