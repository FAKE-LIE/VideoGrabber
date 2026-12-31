# 原视频助手（VideoGrabber）

> 一款**全中文、简洁易懂的原生安卓原视频抓取与保存工具**——粘贴链接或用内置网页嗅探，一键将公开的非加密原视频保存到手机相册。

[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B-10B981?style=flat-square)](https://github.com/FAKE-LIE/VideoGrabber/releases/tag/v1.0.0)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-06B6D4?style=flat-square)](https://developer.android.com/compose)
[![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)](./LICENSE)

📖 查看完整产品介绍：[docs/PRODUCT_INTRO.md](./docs/PRODUCT_INTRO.md)

---

## ⬇️ 下载安装

- **直接下载 APK**：[VideoGrabber-v1.0.0-zh-CN.apk（约 16 MB）](https://github.com/FAKE-LIE/VideoGrabber/raw/main/releases/VideoGrabber-v1.0.0-zh-CN.apk)
- **版本说明页面**：[Releases v1.0.0](https://github.com/FAKE-LIE/VideoGrabber/releases/tag/v1.0.0)

下载后在 Android 7.0 及以上手机直接安装即可（SHA-256：`f51f08479636b0f04ae3d9f7ade6d3f3dcb4ad8ffdad679e12f6764791f19197`，使用 Debug 签名打包，方便直接侧载体验）。

---

## ✨ 核心功能

整个应用只有 **3 个标签页**，打开就会用：

1. **解析下载**
   - 粘贴视频直链（`.mp4` / `.webm` / `.mov`）、`.m3u8` 播放列表或网页链接（支持从分享文案中自动提取网址）
   - 支持 **B站公开免登录视频**（`bilibili.com/video/BV...` 与 `b23.tv/...` 短链）
   - 自动识别网页 `<video>`、`og:video`、JSON-LD 及脚本内的直链视频地址
   - 支持 **多画质 M3U8 解析**，可自由挑选清晰度后一键下载
   - 支持从系统浏览器直接 **「分享 → 原视频助手」** 自动开始解析
2. **网页嗅探**
   - 针对 JS 动态加载视频的网页，内置浏览器实时捕捉 `.mp4` / `.webm` / `.mov` / `.m3u8` 网络请求
   - 底部悬浮提示 **「发现 N 个视频 · 点击下载」**，弹出列表一键保存
3. **下载管理**
   - 实时进度条、网速（`MB/s`）、M3U8 分片进度（`第 X/Y 片`）、取消与失败重试
   - 自动合并 M3U8 分片并保存到手机相册 **`Movies / 原视频助手`**
   - 已完成视频支持一键 **播放**、**分享** 或 **删除文件与记录**

---

## 🛠️ 工作流程

```mermaid
flowchart LR
    A["粘贴链接 / 系统分享"] --> B{"解析策略"}
    B -->|"直链 MP4 / WebM / MOV"| D["流式下载"]
    B -->|"HLS .m3u8"| E["多画质选择 + 并发分片合并"]
    B -->|"网页 / B站公开视频"| C["自动提取候选视频"]
    C --> D
    C --> E
    C -.->|"静态网页未找到"| S["内置网页嗅探器"]
    S --> D
    S --> E
    D --> M["保存到手机相册\nMovies/原视频助手"]
    E --> M
```

---

## 🧑‍💻 本地编译

### 环境要求
- JDK 17 或 JDK 21
- Android SDK（`compileSdk 35`、`build-tools 35.0.0`）
- Gradle 8.8+

### 构建命令
```bash
git clone https://github.com/FAKE-LIE/VideoGrabber.git
cd VideoGrabber

echo "sdk.dir=/path/to/android-sdk" > local.properties
gradle assembleDebug --no-daemon
```

产物路径：`app/build/outputs/apk/debug/app-debug.apk`

---

## ⚖️ 免责声明与隐私说明

- 本工具为**纯本地客户端**，不含广告、统计 SDK 或云端中转服务器。
- 本工具**仅支持保存公开可访问、已获授权的非加密视频**（如个人备份、原创作品、CC 协议资源），**不支持**破解 DRM、解密 `#EXT-X-KEY` 加密流、绕过付费墙或登录验证。
- 使用本工具时请遵守目标网站服务条款及当地法律法规。

---

## 📄 开源协议

本项目基于 [MIT License](./LICENSE) 开源。
