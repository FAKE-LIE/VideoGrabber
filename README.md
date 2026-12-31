# 原视频助手（VideoGrabber）

> 一款**全中文、简洁易懂的原生安卓原媒体抓取与保存工具**——支持 **X（视频 / GIF 动图 / 高清原图）、YouTube、TikTok、抖音、B站** 等主流平台的**公开、无 DRM** 原画质保存。

[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B-10B981?style=flat-square)](https://github.com/FAKE-LIE/VideoGrabber/releases/tag/v2.0.4)
[![Version](https://img.shields.io/badge/Release-v2.0.4-06B6D4?style=flat-square)](https://github.com/FAKE-LIE/VideoGrabber/releases/tag/v2.0.4)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-06B6D4?style=flat-square)](https://developer.android.com/compose)
[![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=flat-square)](./LICENSE)

📖 查看：[产品介绍](./docs/PRODUCT_INTRO.md) · [更新日志](./docs/CHANGELOG.md) · [第三方开源声明](./THIRD_PARTY_NOTICES.md)

---

## ⬇️ 下载安装（v2.0.4）

点击下方链接直接下载安装包（Android 7.0+ 直接安装，正式签名；从 v2.0.1 及更早版本升级需先卸载旧版），也可查看 [Releases v2.0.4](https://github.com/FAKE-LIE/VideoGrabber/releases/tag/v2.0.4)：

| 安装包 | 适用设备 | 大小 | SHA-256 |
| --- | --- | --- | --- |
| [**`VideoGrabber-v2.0.4-arm64-v8a-zh-CN.apk`**](https://github.com/FAKE-LIE/VideoGrabber/releases/download/v2.0.4/VideoGrabber-v2.0.4-arm64-v8a-zh-CN.apk)（推荐） | 绝大多数现代 64 位安卓手机 | 63.1 MB | `425e4620b6c93b9b8508071c615d18a1eac2716924148f1836830a9bb333f7c6` |
| [**`VideoGrabber-v2.0.4-armeabi-v7a-zh-CN.apk`**](https://github.com/FAKE-LIE/VideoGrabber/releases/download/v2.0.4/VideoGrabber-v2.0.4-armeabi-v7a-zh-CN.apk) | 较老的 32 位安卓设备 | 56.8 MB | `a960888579a660be733a321362dc3a6c5c06bf301beddbc5c40183bf0041c599` |

> 历史轻量版本 [v1.0.0（约 16 MB，仅直链/M3U8/B站）](https://github.com/FAKE-LIE/VideoGrabber/releases/tag/v1.0.0) 仍保留在 Releases 中。

---

## ✨ v2.0.0 核心升级亮点

| 平台 / 能力 | 支持内容 | 说明 |
| --- | --- | --- |
| **X / Twitter** | 原画视频、**GIF 动图**、**高清原图** | 三级公开兜底解析（官方 Syndication → FxTwitter → VxTwitter）；原图自动升级 `name=orig` 支持多图一键批量下载；GIF 支持保存 **原 MP4** 或通过内置 FFmpeg 本地转换为 **真 `.gif` 动图** |
| **YouTube** | 最高 4K/2K/1080P/720P 原画视频 + M4A 音频 | 内置 `yt-dlp` + `FFmpeg` 本地合并音视频流（仅限公开非 DRM 内容） |
| **TikTok** | 公开原画视频 + 音频提取 | 内置 `yt-dlp` 本地解析，失败时可一键转入「网页嗅探」 |
| **抖音** | 公开视频与图文笔记 | 优先轻量解析公开分享链接（含 `v.douyin.com` 短链），失败自动交由 `yt-dlp` 或「网页嗅探」 |
| **B站** | 公开免登录视频（含 `b23.tv`） | 原生极速接口 + `yt-dlp` 兜底 |
| **Instagram / Reddit / Vimeo** | 公开视频 | 内置 `yt-dlp` 本地解析 |
| **通用直链 & HLS M3U8** | MP4 / WebM / MOV / GIF / JPG / PNG / WebP / M3U8 | 支持多画质 M3U8 并发拉取合并；严格拦截 `#EXT-X-KEY` 加密流 |
| **内置网页嗅探器** | 动态网页视频 + `.gif` + X 高清原图 | 含快捷平台入口与分类筛选 |

---

## 🛠️ 工作流程

```mermaid
flowchart LR
    A["粘贴链接 / 系统分享"] --> B{"平台识别"}
    B -->|"X / Twitter"| X["X 专属解析器\n视频 / GIF / orig 原图"]
    B -->|"YouTube / TikTok / IG 等"| Y["本地 yt-dlp + FFmpeg\n原画合并 / 音频提取"]
    B -->|"抖音 / B站"| D["原生极速解析\n（失败自动回退 yt-dlp）"]
    B -->|"直链 / M3U8 / 网页"| N["直链探测 / HLS 合并\n/ 静态 HTML 提取"]
    X -->|"GIF 转真 .gif"| F["本地 FFmpeg 转换"]
    X -.->|"兜底"| S["内置网页嗅探器"]
    Y -.->|"兜底"| S
    D -.->|"兜底"| S
    N -.->|"兜底"| S
    X --> M["分类入库系统相册\nMovies / Pictures / Music"]
    F --> M
    Y --> M
    D --> M
    N --> M
    S --> M
```

---

## 📱 界面与使用

整个应用保持极简 **3 个标签页**，全部简体中文：
1. **解析下载**：粘贴分享文案自动提取链接并识别平台；多图/动图推文支持 **「一键下载全部」**；支持从浏览器/X/YouTube/TikTok/抖音 **「分享 → 原视频助手」**。
2. **网页嗅探**：内置 WebView 与快捷平台入口，实时捕捉 MP4 / WebM / MOV / M3U8 视频、`.gif` 及 X 原图。
3. **下载管理**：实时进度、网速、ETA、合并/转 GIF 状态显示；完成后按类型保存至：
   - 视频 → `Movies/原视频助手`
   - 高清原图与真 GIF → `Pictures/原视频助手`
   - 音频 → `Music/原视频助手`
4. **右上角设置**：支持切换解析引擎策略（智能自动 / 强制 yt-dlp / 仅原生轻量）、默认优先画质、X GIF 保存方式、M3U8 并发线程数、仅 Wi-Fi 下载，以及 **一键在线更新 `yt-dlp` 核心引擎**。

---

**运行日志**（v2.0.4）：可查看、复制、分享和清空，最多保留 1000 条，常见敏感信息会自动隐藏；分享前请自行检查。

## ❓ 常见问题

- **不支持 DRM 解密**：本工具严格拒绝处理 DRM 版权保护内容（如 Widevine/FairPlay/PlayReady）、`#EXT-X-KEY` 加密流或绕过付费墙/登录限制的视频。
- **不支持微信视频号**：包括 `channels.weixin.qq.com` 与 `weixin.qq.com/sph/...` 分享短链（该链接仅用于唤起微信客户端，不提供公开无加密网页视频流）。
- **YouTube / TikTok 解析失败**：请在右上角 **「设置」→「在线检查并更新 yt-dlp」** 更新核心引擎后再试。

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

产物路径：`app/build/outputs/apk/debug/app-arm64-v8a-debug.apk`、`app/build/outputs/apk/debug/app-armeabi-v7a-debug.apk`。

仓库亦已配置 [GitHub Actions 工作流](./.github/workflows/build-apk.yml)，推送代码或打 Tag 时可自动编译 APK。

---

## ⚖️ 免责声明与隐私说明

- 本工具为**纯本地客户端**，不含广告、统计 SDK 或自有云端中转服务器。
- 本工具**仅支持保存公开可访问、已获授权的非加密媒体**（如个人备份、原创作品、CC 协议资源），**不支持**破解 DRM、解密 `#EXT-X-KEY` 加密流、微信视频号私有加密视频或绕过付费墙/登录验证。
- 使用本工具时请遵守目标网站服务条款及当地法律法规。

---

## 📄 开源协议

因 v2.0.0 集成了 `youtubedl-android`（`yt-dlp` + `FFmpeg`），本项目现基于 [GNU General Public License v3.0（GPL-3.0）](./LICENSE) 开源。详见 [THIRD_PARTY_NOTICES.md](./THIRD_PARTY_NOTICES.md)。
