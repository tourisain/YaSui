# YaSui

> 苹果白、极简、液态玻璃质感的多格式压缩 / 解压器。

![YaSui banner](docs/banner.png)

[![License](https://img.shields.io/badge/license-CC%20BY--NC--SA%204.0-111111)](LICENSE)
[![Latest release](https://img.shields.io/github/v/release/tourisain/YaSui?color=111111)](https://github.com/tourisain/YaSui/releases/latest)
![Platform](https://img.shields.io/badge/Android-8.0%2B-3DDC84)
![Language](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white)

[下载 APK](https://github.com/tourisain/YaSui/releases/latest) · [更新日志](CHANGELOG.md) · [问题反馈](https://github.com/tourisain/YaSui/issues) · [参与贡献](CONTRIBUTING.md)

## 简介

YaSui 是一款完全本地运行的 Android 多格式文件压缩 / 解压应用：苹果白与墨黑配色、Instrument Serif / Inter 字体，以及来自 [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) 的液态玻璃控件。它支持 ZIP、7Z、TAR、TAR.GZ、TAR.XZ、TAR.ZST，内置原生 7-Zip 引擎、libarchive、YaSui PQ Vault 加密容器与外部加密包密码恢复。

- 应用名：**YaSui**
- 包名：`com.tourisain.yasui`
- 当前版本：**1.2.3**（versionCode 9）
- 最低系统：Android 8.0（API 26） · 目标系统：Android 17（API 37）
- 技术栈：Kotlin 2.4.21 + Jetpack Compose 1.13.0 + AGP 9.5.3 + Gradle 9.9.3
- 界面语言：中文 / English
- 完全本地运行，不申请网络权限

## 特性

### 压缩与解压

- **压缩格式**：ZIP、7Z、TAR、TAR.GZ、TAR.XZ、TAR.ZST；压缩级别 Fast、Balanced、Max。
- **ZIP**：libarchive 3.8.8；多文件大体积集合自动切换并行 Deflate ZIP 写入器，中央目录与数据描述符兼容标准 ZIP。
- **TAR 系列**：libarchive 3.8.8，源文件直接流式读取，归档直接写入 MediaStore，不额外复制归档；TAR.XZ 按设备内存自适应多线程；TAR.ZST 使用 Zstandard（Fast = 3、Balanced = 9、Max = 19）并支持多线程。
- **7Z**：原生 7-Zip 16.02 JNI（arm64-v8a / armeabi-v7a），支持 LZMA2、多线程、64 MB 字典、固实块、AES-256 加密、隐藏文件名、分卷与写入后完整性测试；不支持原生 7-Zip 的 ABI 自动回退到 libarchive 单线程 7Z。
- **解压**：libarchive，支持 7Z、ZIP、TAR 系列、RAR / RAR5 等可读格式，支持密码与路径安全检查；不包含 RAR 写入。
- 纯 Java ZIP 解压路径用于未加密 ZIP，常见解压不再依赖原生库；加密 ZIP / 7Z / RAR 仍走原生 7-Zip。
- 压缩过程中使用前台服务，退到后台不易被系统回收。

### 加密与恢复

- **YaSui PQ Vault**：AES-256-GCM + Argon2id 的自定义认证容器，可在 YaSui 中解密。
- 结果页可直接对归档加密；支持隐藏文件名。
- 外部加密包密码恢复：手动输入、加载词典、内置弱密码表与 CPU 掩码暴力尝试；不包含 GPU 破解后端。
- 压缩历史：最近 50 次记录，可分享或清空。

### 界面与其他

- 顶栏只保留最左侧 `YaSui` 字标与最右侧液态玻璃设置按钮。
- 苹果白背景、黑色正文、无彩色强调色；可点击按钮均为液态玻璃表面。
- 应用图标为白色背景上的 Instrument Serif Italic 艺术字母 **Y**。
- 输出目录：`Downloads/YaSui`；解压目录：`Downloads/YaSui/Extracted`。
- 无账户、无广告、无统计。

## 下载安装

最新版 APK 通过 [GitHub Releases](https://github.com/tourisain/YaSui/releases/latest) 发布：

- `YaSui-1.2.3.apk`（[下载](https://github.com/tourisain/YaSui/releases/download/v1.2.3/YaSui-1.2.3.apk)）
- SHA-256：

```text
9c3a427dea116b0b0fe28a86e7954c691526c206bed8281a940775c5c00dfdde  YaSui-1.2.3.apk
```

```bash
adb install -r YaSui-1.2.3.apk
```

## 构建

环境要求：JDK 21、Android SDK Platform 37.2、Build-Tools 37.0.0、Gradle 9.9.3（`gradlew` 优先使用已安装的 Gradle 9.9.3，找不到时回退到 wrapper）。

1. 创建 `local.properties`（不提交）：

   ```properties
   sdk.dir=/path/to/Android/Sdk
   ```

2. 构建调试包：

   ```bash
   bash gradlew :app:assembleDebug
   ```

3. 发行构建需要自己的签名密钥（`signing/yasui-release.jks`、`keystore.properties`、`signing/cert.sha256`，均被 git 忽略）：

   ```bash
   bash release.sh --no-bump    # 保持当前版本构建
   bash release.sh              # 递增 patch 与 versionCode
   bash release.sh --minor      # 递增 minor
   bash release.sh --major      # 递增 major
   ```

`release.sh` 会依次递增版本（除非 `--no-bump`）、构建 release APK、检查 ZIP 对齐、用 `apksigner` 验证 v2 / v3 签名并核对 `signing/cert.sha256`、校验包名 / 版本 / `minSdk` / `targetSdk`，最后在 `dist/` 输出 APK、校验报告与 SHA-256。**仓库不含发布签名密钥。**

原生库 `app/src/main/jniLibs/*/libp7zip.so` 与 `libc++_shared.so` 由 `third_party/p7zip/cpp` 构建；需要重新编译时参见 `third_party/p7zip/BUILD.md`。

## 项目结构

```text
app/src/main/
  java/com/hzy/libp7zip/P7ZipApi.java      JNI 桥接
  java/com/tourisain/yasui/data/            压缩 / 解压引擎、并行 ZIP、加密、
                                            PQ Vault、密码恢复、历史与设备适配
  java/com/tourisain/yasui/service/         压缩前台服务
  kotlin/com/tourisain/yasui/
    MainActivity.kt
    ui/                                     Compose 界面、液态玻璃、设置与各类面板
  jniLibs/                                  libp7zip.so / libc++_shared.so
  res/font/                                 Instrument Serif / Inter
third_party/p7zip/                          7-Zip / p7zip 源码与许可证
release.sh                                  版本递增 + 构建 + 签名 + 校验
gradlew / gradle/                           Gradle 9.9.3
tools/                                      版本递增与 ZIP 对齐检查
docs/                                       横幅与图标
version.properties                          当前发行版本
```

## 技术栈

- Kotlin 2.4.21 / AGP 9.5.3 / Gradle 9.9.3
- Jetpack Compose 1.13.0（animation / foundation / ui，无 Material 组件）
- `io.github.kyant0:backdrop:2.0.2`、`io.github.kyant0:shapes:1.2.1`（AndroidLiquidGlass，Apache-2.0）
- `me.zhanghai.android.libarchive:library:1.1.7`（libarchive-android，Apache-2.0；内置 libarchive BSD-2-Clause）
- `org.bouncycastle:bcprov-jdk18on:1.80.2`（Bouncy Castle Licence）
- `androidx.core:core-ktx`、`androidx.activity:activity-compose`、`kotlinx-coroutines-android`
- 原生 7-Zip 16.02 JNI（`third_party/p7zip`）与 Android NDK libc++

## 权限与隐私

| 权限 | 用途 |
| --- | --- |
| `WRITE_EXTERNAL_STORAGE`（`maxSdkVersion=28`） | 在 Android 8–9 写入 `Downloads/YaSui` 输出目录 |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_DATA_SYNC` | 压缩过程前台服务 |
| `POST_NOTIFICATIONS` | 压缩进度与完成通知 |

- **不申请 `INTERNET`**；压缩、解压、加密与密码恢复全部在本机完成。
- `allowBackup=false`；归档只写入用户指定的 Downloads 位置。
- 密码恢复仅使用本机 CPU；不收集、不上传任何文件或密码。

## 第三方与许可

YaSui 包含或链接了多种开源组件，完整清单与许可见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) 与 `third_party/p7zip/`：

- [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)，Apache License 2.0
- [libarchive-android](https://github.com/zhanghai/libarchive-android)，Apache License 2.0；内置 libarchive（BSD-2-Clause）
- 7-Zip / p7zip 16.02，GNU LGPL 2.1 / GPL 2.0 及 unRAR 许可限制；**这些第三方代码不受本项目的 CC BY-NC-SA 4.0 许可覆盖**，再分发时须同时遵守其原有许可并提供对应源码
- Bouncy Castle（MIT 风格）、AndroidX / Compose（Apache-2.0）、Instrument Serif / Inter（SIL OFL 1.1）
- `licenses/` 目录包含 Apache-2.0 与 OFL 1.1 文本；p7zip 的 GPL / LGPL / LICENSE 全文位于 `third_party/p7zip/`

## 许可证

本项目**源代码**采用 [Creative Commons Attribution-NonCommercial-ShareAlike 4.0 International（CC BY-NC-SA 4.0）](LICENSE)：

- **署名**：再分发或修改时须保留作者署名（tourisain）与许可链接，并说明是否做过修改；
- **非商业**：不得将本项目用于商业目的；商业使用必须事先取得作者的书面许可；
- **相同方式共享**：基于本项目创作的派生作品须以相同的 CC BY-NC-SA 4.0 许可发布。

该许可证不是 OSI 认可的软件开源许可证。

商业授权请联系作者：tourisain <tourisain@163.com>。

Copyright © 2026 tourisain

本仓库不包含发布签名密钥（`*.jks`、`keystore.properties`、`local.properties`）与构建产物；APK 仅通过 Releases 提供。第三方组件、字体与素材仍遵循各自原有的许可证；尤其注意 `third_party/p7zip/` 及由它构建的 `libp7zip.so` 不属于 CC BY-NC-SA 4.0 的授权范围。

## 参与贡献

欢迎通过 [Issues](https://github.com/tourisain/YaSui/issues) 反馈问题或提出建议，也欢迎提交 Pull Request。请先阅读 [CONTRIBUTING.md](CONTRIBUTING.md) 与 [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)；安全问题请按 [SECURITY.md](SECURITY.md) 私下报告。

## 联系

- 作者：tourisain
- 邮箱：tourisain@163.com
