# 原视频助手（VideoGrabber）v2.2.0 产品介绍

## 一、产品定位

**原视频助手** 是一款面向普通手机用户与内容创作者的**以简体中文为主、重要新界面提供中英双语的原生安卓原媒体保存工具**。界面底部提供 **首页 / 下载 / 历史 / 设置** 四个入口，并支持 **浅色 / 深色 / 跟随系统** 三种主题模式；粘贴链接或直接从任意应用分享，即可保存公开、无 DRM 保护的**原始视频、X 动图（GIF）与高清原图**到手机相册。

**VideoGrabber** is a native Android media saver with a Simplified Chinese-first UI and bilingual labels on newer screens. The bottom navigation has four entries (Home, Download, History, Settings), and the app supports Light, Dark and System theme modes. Paste a link or share from any app to save publicly accessible, non-DRM original videos, X GIFs and high-resolution images to your phone.

## 二、解决什么痛点

1. **主流平台通吃，手机一键保存**：内置开源 `yt-dlp` + `FFmpeg` 本地引擎，无需电脑敲命令行即可下载 **YouTube、TikTok、抖音、B站、X（Twitter）、Instagram、Reddit、Vimeo** 等平台公开非加密视频并自动合并原画音视频。
2. **X（Twitter）专属体验优化**：除了最高码率原画视频外，专门支持 **高清原图（自动升级 `name=orig` 多图批量保存）** 和 **GIF 动图（原 MP4 与本地 FFmpeg 转存真 `.gif`）**。
3. **动态网页与 M3U8 一网打尽**：内置 **网页嗅探器** 实时捕捉 `.mp4` / `.webm` / `.mov` / `.m3u8` / `.gif` 与 X 原图；支持多画质 M3U8 并发拉取分片与自动合并。
4. **隐私与合规边界清晰**：纯本地客户端，无广告、无埋点、无中转服务器；支持一键在线更新 `yt-dlp` 引擎；严格拒绝解密 DRM 或 `#EXT-X-KEY` 加密流，不包含绕过付费墙或登录限制功能。

## 三、核心功能一览

| 模块 | 核心功能 |
| --- | --- |
| **X 专属解析** | 官方 Syndication → FxTwitter → VxTwitter 三级公开兜底；原画视频多码率排序；高清原图 `name=orig`；GIF 动图支持原 MP4 及 FFmpeg 本地转真 `.gif`；多图一键批量下载 |
| **主流视频引擎** | 内置 `yt-dlp` + `FFmpeg` 本地运行（含 QuickJS 与 Python 运行时），支持 YouTube / TikTok / 抖音 / B站 / Instagram / Reddit 等平台最高原画质合并与 **M4A 纯音频提取** |
| **抖音与 B站极速解析** | 抖音公开分享短链（视频 + 图文笔记）与 B站公开视频（含 `b23.tv`）优先原生极速解析，失败自动交由 `yt-dlp` 或嗅探器兜底 |
| **网页嗅探器** | 内置 WebView 浏览器与平台快捷入口，实时捕捉视频流、`.gif` 及 `pbs.twimg.com` 高清原图，支持分类筛选与一键下载；入口位于顶部右侧和设置页 / Entry: top-right icon or Settings → Extraction → Web Sniffer |
| **下载管理与分类存储** | 实时进度条、网速、ETA、合并/转 GIF 状态显示；自动按类型写入 `Movies/原视频助手`、`Pictures/原视频助手`、`Music/原视频助手`，支持分类筛选、播放/查看、分享与删除 |
| **引擎与设置** | 解析引擎策略切换（智能自动 / 强制 yt-dlp / 仅原生轻量）、默认优先画质、X GIF 默认保存方式、M3U8 并发线程数、仅 Wi-Fi 下载、`yt-dlp` 一键在线更新 |
| **主题与界面** | 底部导航为首页、下载、历史、设置；设置页按外观、下载、解析、Cookie、日志、关于分类；支持浅色、深色、跟随系统主题并持久化 / Home, Download, History and Settings bottom tabs; categorized Settings; Light, Dark and System themes with persistence |

## 四、技术选型

- **UI 框架**：Kotlin 2.0.21 + Jetpack Compose + Material 3（以简体中文为主，重要新界面中英双语 / Simplified Chinese-first with bilingual labels on newer screens）
- **多平台引擎**：`youtubedl-android` 0.18.1（`yt-dlp` + CPython + QuickJS + `FFmpeg`）
- **原生网络与并发**：OkHttp 4.12 + Kotlin Coroutines（Semaphore 并发限流）
- **系统媒体库**：Android `MediaStore`（Android 10+ 分区存储免权限直接入库相册，兼容 Android 7–9）
- **构建分发**：Gradle ABI 分包（`arm64-v8a` / `armeabi-v7a`）+ GitHub Actions 自动构建

## 五、常见问题（FAQ）

**1. 能不能下载 DRM 加密视频或付费会员视频？**
不能。本工具严格拒绝 DRM 保护（如 Widevine/FairPlay/PlayReady）、`#EXT-X-KEY` 加密流及绕过付费墙/登录限制的行为。

**2. 微信视频号的视频能下载吗？**
暂不支持。微信视频号运行在微信私有环境并包含动态鉴权与自定义加密机制，本工具仅支持公开、非加密媒体（如你拥有公开未加密的 `.mp4`/`.m3u8` 直链则可正常保存）。

**3. 为什么 X 的 GIF 动图会提供 MP4 和真 GIF 两个选项？**
X 平台底层将所有 GIF 存储为无声循环 MP4 文件。**动图原 MP4** 体积更小、画质无损；**真 GIF 动图** 会在手机本地调用 FFmpeg 转换为真正的 `.gif` 文件，方便直接用于微信、评论区和图床。

**4. YouTube / TikTok 解析失败怎么办？**
视频平台会不定期更新网页结构。请在底部 **「设置」→「解析设置」→「在线检查并更新 yt-dlp」** 更新核心引擎后再试，或使用 **「网页嗅探」** 功能。 / If YouTube or TikTok extraction fails, update yt-dlp from the bottom Settings → Extraction screen and try again, or use Web Sniffer.

**5. 主题模式在哪里切换？**
打开底部 **「设置」→「外观设置」→「主题模式」**，可选择浅色、深色或跟随系统；选择会自动保存，重新打开应用后仍然生效。 / Open the bottom Settings → Appearance → Theme Mode and choose Light, Dark or System. The selection is saved automatically and persists after restart.

## 六、免责声明与开源协议

本项目基于 **GNU General Public License v3.0（GPL-3.0）** 开源（见 [LICENSE](../LICENSE) 及 [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)）。仅供学习交流及保存用户**拥有合法权限或公开可访问的非加密媒体**。
