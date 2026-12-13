# 弹窗移除助手 (RemoveDialogXposed)

一个基于 **LSPosed / Xposed API** 的 Android 模块，可按应用配置关键词，并尝试移除窗口内容中包含这些关键词的弹窗。

## 功能

- 为不同应用分别配置规则
- 每条规则支持多个关键词，命中任意关键词即触发
- 可从已安装应用列表选择目标，也可手动输入包名
- 可单独启用、停用或删除规则

## 使用方法

1. 在 LSPosed 中启用本模块。
2. 在 LSPosed 作用域中勾选需要处理的目标应用。
3. 打开模块配置界面，为目标应用添加关键词。
4. 强制停止并重新打开目标应用，使规则重新加载。

## 工作方式与限制

模块在目标应用进程中运行，按约 500ms 的间隔检查窗口根 View 的文本内容。发现关键词后，会尝试通过反射调用 `WindowManagerGlobal` 的内部方法移除对应窗口。

此实现依赖 Android 内部 API 和反射，可能受 Android 版本、系统实现及目标应用窗口类型影响。并非所有系统弹窗或特殊窗口都能被处理。频繁轮询也可能带来额外开销，请谨慎配置关键词和作用域。

## 构建

- JDK：17
- Gradle：8.7（CI 使用版本）
- Android Gradle Plugin：8.5.2
- Kotlin：1.9.24
- compileSdk / targetSdk：34
- minSdk：26

本仓库没有提交 Gradle Wrapper。安装 Gradle 后，在项目根目录执行：

```bash
gradle assembleDebug --no-daemon
```

Debug APK 输出位置：

```text
app/build/outputs/apk/debug/app-debug.apk
```

也可以在 Android Studio 中打开项目并同步 Gradle。GitHub Actions 会在推送到 `main`、Pull Request 或手动触发时构建，并上传 Debug APK Artifact。

## 项目结构

```text
.
├── .github/workflows/build.yml
├── app/
│   └── src/main/
│       ├── assets/xposed_init
│       ├── java/com/example/removedialog/
│       └── res/
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

## License

本项目当前未附带独立开源许可证文件。使用、修改或再分发前，请先确认项目作者的许可。
