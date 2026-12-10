# 弹窗移除助手 (RemoveDialogXposed)

一个基于 **LSPosed / Xposed** 的模块，可以按应用单独配置关键词，自动移除包含指定文字的弹窗窗口。

## 功能特点

- 按应用单独配置规则
- 支持多个关键词（命中任意一个即移除）
- 简单易用的配置界面
- 支持从已安装应用列表中选择，或手动输入包名

## 使用方法

1. 在 **LSPosed** 中启用本模块
2. 勾选需要处理的目标应用（作用域）
3. 打开本模块的配置界面，添加应用并设置关键词
4. **强制停止并重新打开目标应用**，规则即可生效

## 工作原理

模块会在目标应用中每隔 500ms 轮询一次当前窗口的 View 树。如果发现 `TextView` 的文字包含配置的关键词，就会尝试通过反射调用 `WindowManager` 的 `removeView` 方法移除该弹窗。

## 构建

本项目使用标准 Android Gradle 项目结构，可直接用 Android Studio 打开，或通过 GitHub Actions 自动构建。

```bash
./gradlew assembleDebug
```

生成的 APK 位于：`app/build/outputs/apk/debug/app-debug.apk`

## 注意事项

- 需要 LSPosed（或兼容的 Xposed 框架）
- 修改配置后需要重启目标应用才能生效
- 部分系统级弹窗或特殊实现的弹窗可能无法移除
- 请合理使用，避免影响正常功能

## License

本项目仅供学习交流使用。
