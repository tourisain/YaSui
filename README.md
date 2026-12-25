# YaSui

一个苹果白、极简、液态玻璃质感的 Android 多格式文件压缩器 / 解压器。

- 包名：`com.tourisain.yasui`
- 最低系统：Android 8.0（API 26）
- 目标版本：Android 17 / API 37
- 压缩格式：ZIP、7Z、TAR、TAR.GZ、TAR.XZ、TAR.ZST
- 压缩级别：Fast、Balanced、Max
- 界面语言：中文 / English
- 加密容器：YaSui PQ Vault（AES-256-GCM + Argon2id）
- 历史记录：最近 50 次压缩，可分享或清空
- 输出目录：`Downloads/YaSui`；解压目录：`Downloads/YaSui/Extracted`
- 完全本地运行，不申请网络权限

## 压缩引擎

- ZIP：libarchive 3.8.8；多文件大体积集合自动切换并行 Deflate ZIP 写入器，中央目录和数据描述符兼容标准 ZIP。
- TAR / TAR.GZ / TAR.XZ / TAR.ZST：libarchive 3.8.8，源文件直接流式读取，归档直接写入 MediaStore，不额外复制归档。
- TAR.XZ：按设备内存自适应多线程。
- TAR.ZST：Zstandard，Fast=3、Balanced=9、Max=19，多线程。
- 7Z：原生 7-Zip 16.02 JNI（arm64-v8a / armeabi-v7a），支持 LZMA2、多线程、64 MB 字典、固实块、AES-256 加密、隐藏文件名、分卷和写入后完整性测试。
- 不支持原生 7-Zip 的 ABI 自动回退到 libarchive 单线程 7Z。
- 解压：libarchive，支持 7Z、ZIP、TAR 系列、RAR/RAR5 等可读格式，支持密码和路径安全检查。
- 外部加密包恢复：手输密码、加载词典、内置弱密码表和 CPU 掩码破解；不包含 GPU 破解后端。
- 开发者：tourisain@163.com
- 压缩过程中使用前台服务，退到后台不易被系统回收。

界面使用 [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)
的 `io.github.kyant0:backdrop:2.0.2`。

## 构建与自动版本

```bash
# 首次或需要原样构建当前版本
bash release.sh --no-bump

# 以后每次更新：versionCode +1，补丁版本 +1，然后构建
bash release.sh

# 次版本 / 主版本更新
bash release.sh --minor
bash release.sh --major
```

`release.sh` 会依次：

1. 修改 `version.properties`（除非 `--no-bump`）；
2. 构建 release APK；
3. 检查 APK 的 4 字节 ZIP 对齐；
4. 使用 `apksigner` 验证 v2/v3 签名并打印证书；
5. 校验证书 SHA-256 与 `signing/cert.sha256` 一致；
6. 校验包名、`versionCode`、`versionName`、`minSdk`、`targetSdk`；
7. 输出 `dist/YaSui-v<版本>.apk`、校验报告和 SHA-256，并复制到
   `/sdcard/Download/DSH-Go/`。

### Android 版本规范

- `versionCode` 为正整数，每次发布严格递增，当前上限检查为 `2100000000`。
- `versionName` 使用 `MAJOR.MINOR.PATCH`；常规发布递增 PATCH。
- 所有更新必须继续使用 `signing/yasui-release.jks`，否则 Android 会拒绝覆盖安装。
- 请备份 `signing/yasui-release.jks`、`keystore.properties` 和
  `signing/cert.sha256`；丢失签名密钥后无法再升级现有安装。

## 设计

- 顶栏只有最左侧的 `YaSui` 字标和最右侧的液态玻璃设置按钮，两者位于同一水平中线。
- 苹果白背景、黑色正文、无彩色强调色。
- 所有可点击按钮均为液态玻璃表面；没有多余的分区、说明卡或按钮。
- 应用图标为白色背景上的 Instrument Serif Italic 艺术字母 **Y**。

## 原生 7-Zip 源码与许可

`app/src/main/jniLibs/` 中的 `libp7zip.so` 和 `libc++_shared.so` 由
`third_party/p7zip/cpp` 源码构建。7-Zip / p7zip 采用 GNU LGPL / GPL 许可，
再分发时必须保留相应许可证并提供源码。详见 `THIRD_PARTY_NOTICES.md` 和
`third_party/p7zip/`。

## 开源许可

本项目**源代码**采用 [PolyForm Noncommercial License 1.0.0](LICENSE)（该许可属于「源码可用」许可，并非 OSI 定义的开源许可）：

- 可以自由学习、研究、修改、二次开发和再分发；
- **仅限非商业用途**；任何商业使用都必须事先取得作者的书面许可；
- 再分发或发布修改版本时，须保留本许可证及原有的版权与署名声明。

如需商业授权，请联系作者：tourisain <tourisain@163.com>。

Copyright © 2026 tourisain

注意：

- 本仓库不包含发布签名密钥（`*.jks`、`keystore.properties`、`local.properties`）与构建产物，自行构建请使用自己的签名配置。
- 第三方组件、字体、素材仍遵循其原有许可证，详见正文中的第三方声明 / 许可与署名或仓库内的许可文件。
- 特别注意：`third_party/p7zip/` 以及由它构建的 `app/src/main/jniLibs/libp7zip.so` 等属于第三方代码，遵循 GNU LGPL 2.1 / GPL 2.0 及 unRAR 许可限制，**不受本项目的非商业许可覆盖**；再分发时须同时遵守其原有许可并提供对应源码。

