<div align="center">

# 📥 原视频助手 · VideoGrabber

**原生安卓原媒体抓取与保存工具**<br>
A native Android media saver for public, DRM-free content.

[![Release](https://img.shields.io/github/v/release/FAKE-LIE/VideoGrabber?style=flat-square)](https://github.com/FAKE-LIE/VideoGrabber/releases/latest)
![Platform](https://img.shields.io/badge/Android-7.0%2B-10B981?style=flat-square)
[![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=flat-square)](./LICENSE)

[下载](#download) · [功能](#features) · [使用教程](#guide) · [Cookie 设置](#cookie) · [常见问题](#faq)

[更新日志](./docs/CHANGELOG.md) · [项目长期规划](./docs/PROJECT_ROADMAP.md) · [第三方开源声明](./THIRD_PARTY_NOTICES.md)

</div>

---

<a name="download"></a>

## ⬇️ 下载安装

前往 **[最新版本下载页](https://github.com/FAKE-LIE/VideoGrabber/releases/latest)**，按设备选择安装包。

### v2.3.8 正式稳定版（当前最新）

| 设备 | 下载文件 | 文件大小 | SHA-256 |
| --- | --- | --- | --- |
| 64 位手机（绝大多数现代手机，推荐） | [VideoGrabber-v2.3.8-arm64-v8a-zh-CN.apk](https://github.com/FAKE-LIE/VideoGrabber/releases/download/v2.3.8/VideoGrabber-v2.3.8-arm64-v8a-zh-CN.apk) | 67,445,333 字节 | `0449b29c395dd6493c4d6405f35f2d10dec602fa4af7e68a36fe4e3374a8e00a` |
| 较老的 32 位手机 | [VideoGrabber-v2.3.8-armeabi-v7a-zh-CN.apk](https://github.com/FAKE-LIE/VideoGrabber/releases/download/v2.3.8/VideoGrabber-v2.3.8-armeabi-v7a-zh-CN.apk) | 60,792,199 字节 | `b09294c28efc5472a6902f4613718b4021b7321188d57dc18659c22e8ef751ec` |

> 以上为 GitHub Release 中已上传的官方签名 APK；文件大小与 SHA-256 取自 v2.3.8 安装包。

> [!IMPORTANT]
> - **v2.2.0 及更早版本没有应用内更新**，需要手动下载安装一次新版。
> - v2.0.1 及更早版本升级时，需要先卸载旧版。卸载会清除应用数据。

### v2.3.8 更新重点

- HLS/M3U8：支持清晰度对应的独立音轨、`EXT-X-MAP` 与 `EXT-X-BYTERANGE`；普通内嵌音轨 HLS 保持兼容。
- yt-dlp：竖屏视频画质档位改按短边匹配，修复 1080×1920 等竖屏视频的档位判断。
- 版本号：`versionName 2.3.8` / `versionCode 20`。
- 提供 ARM64-v8a 与 armeabi-v7a 两种正式签名 APK。

### v2.3.7 更新重点

- 修复在“下载”页点击空白处误触隐藏设置页的问题。
- 版本号：`versionName 2.3.7` / `versionCode 19`。

### v2.3.6 更新重点

- 合入性能与稳定性优化：日志后台串行写入、首屏凭证后台加载、下载进度节流、应用外壳避免进度重组、封面 LRU 缓存和 HLS 分片及时清理。
- 抖音图文：拿不到动态视频时提示“未发现动态视频，仅保存静态图片”；静态 WebP/JPG 不当作实况或动图，不新增动态视频抓取能力。
- 原有 `images[].video` 实况路径仍标注“未验证”。
- 版本号：`versionName 2.3.6` / `versionCode 18`。
- 提供 ARM64-v8a 与 armeabi-v7a 两种正式签名 APK。

### v2.3.5 历史更新

- 将平台 Cookie 设置入口和页面标题统一简化为“平台 Cookie”，名称更加简洁直观。
- 平台 Cookie 管理、加密存储、平台隔离，以及各平台现有解析与下载接入能力保持不变。
- 版本号：`versionName 2.3.5` / `versionCode 17`。
- 提供 ARM64-v8a 与 armeabi-v7a 两种正式签名 APK。
- [查看 v2.3.5 历史 Release](https://github.com/FAKE-LIE/VideoGrabber/releases/tag/v2.3.5)。

### v2.3.4 历史更新

- 新增平台 Cookie 管理中心：YouTube、X / Twitter、TikTok、抖音、哔哩哔哩、Instagram、Reddit、Vimeo、小红书九个平台独立配置。
- YouTube Cookie 已接入 yt-dlp 信息提取与下载；TikTok、Instagram、Reddit、Vimeo 以及 B站、抖音、小红书按各自实际解析链路使用对应 Cookie。
- Cookie 本机加密存储、独立修改和删除、不写入日志；平台域名、HTTPS、重定向和平台隔离校验继续生效。
- [查看 v2.3.4 历史 Release](https://github.com/FAKE-LIE/VideoGrabber/releases/tag/v2.3.4)。

<a name="features"></a>

## ✨ 功能

| 平台 / 类型 | 支持内容 |
| --- | --- |
| 平台 Cookie 管理中心 | 九个平台独立加密 Cookie；YouTube Cookie 接入 yt-dlp 信息提取与下载 |
| X / Twitter | 原画视频、GIF（原 MP4 或转为 `.gif`）、高清原图批量下载 |
| YouTube | 视频与音频，内置 yt-dlp + FFmpeg 本地合并 |
| TikTok / 抖音 | 公开视频；抖音支持 `/slides`、`/note` 图文笔记；拿不到动态视频时仅保存静态图片，不当作实况或动图（实况标签仍标注未验证） |
| 小红书 | 图片、视频和实况；静帧优先无水印原图，MP4 可能带小红书水印 |
| B站 | 公开免登录视频，支持 `b23.tv` 短链 |
| Instagram / Reddit / Vimeo | 公开视频 |
| 直链与 M3U8 | 常见视频、图片格式及未加密的 HLS 流；支持独立音轨与 BYTERANGE |
| 网页嗅探 | 在内置浏览器里捕捉动态网页中的媒体 |

另有下载历史、主题中心与玻璃效果、中英文界面、应用内更新、运行日志和「支持作者」赞赏入口。

<a name="guide"></a>

## 📝 使用教程

底部有四个入口：**首页、下载、历史、设置**。

### 下载媒体

1. 在「首页」粘贴链接或分享文案，也可以在其他应用里选择「分享 → 原视频助手」。
2. 点击「解析原视频 / 动图 / 原图」。
3. 选择清晰度或资源下载。
4. 在「下载」页查看进度。

保存位置：

- 视频：`Movies/原视频助手`
- 图片与 GIF：`Pictures/原视频助手`
- 音频：`Music/原视频助手`

### 网页嗅探

解析失败时可以试试网页嗅探。

1. 点击顶部右侧图标，或进入「设置 → 下载与解析 → 网页嗅探」。
2. 打开网页（需要登录的网站在这里登录），播放视频。
3. 在捕获结果中选择并下载。

### 设置

| 分类 | 内容 |
| --- | --- |
| 外观与主题 | 主题模式（浅色 / 深色 / 跟随系统）、界面语言 |
| 下载与解析 | 仅 Wi-Fi 下载、M3U8 并发数、解析引擎、默认画质、yt-dlp 更新、网页嗅探 |
| Cookie 与同步 | GitHub Token、Cookie 管理与平台 Cookie 管理中心（九平台） |
| 日志与诊断 | 查看、复制、分享、清空运行日志 |
| 关于与更新 | 版本与更新、应用信息与许可 |
| 支持 | 支持作者赞赏码 |

### 应用内更新

1. 应用启动时会自动检查，发现新版本时提示「查看」。
2. 也可以进入「设置 → 关于与更新 → 版本与更新」点击「检查更新」。
3. 下载完成并通过校验后，点击「安装更新」。
4. Android 8.0 及以上首次安装时，需要允许本应用「安装未知应用」。

安装前会校验文件大小、包名、版本号和签名，Release 提供摘要时一并校验。任一项不通过都会拒绝安装。

<a name="cookie"></a>

## 🍪 Cookie 设置（可选）

当公开内容被平台要求登录验证时，yt-dlp 引擎可以读取一份 `cookies.txt`。网页嗅探和 X 原生解析**不使用**它。

> [!WARNING]
> `cookies.txt` 等同于你的登录凭证，只能放在**私密仓库**，不要分享给任何人。

> [!NOTE]
> 当前版本固定读取 `FAKE-LIE/VideoGrabber-Cookies` 根目录的 `cookies.txt`。其他用户需要 fork 本项目，修改 `GitHubCookieRepository.kt` 中的 `API_URL` 后自行编译。

1. 在电脑浏览器登录目标网站，用扩展（如 Get cookies.txt LOCALLY）导出 **Netscape 格式**的 `cookies.txt`，不超过 1 MiB。也可以使用 [Cookie 转换器](https://fake-lie.github.io/cookie-converter/)。
2. 上传到私密仓库根目录，文件名保持 `cookies.txt`。
3. 在 GitHub 创建 Fine-grained Token：只选择该仓库，`Contents` 权限设为 **Read-only**。
4. 在应用中打开「设置 → Cookie 与同步 → Cookie 管理与同步」。
5. 粘贴 Token，依次点击「安全保存 Token」「测试 GitHub 连接」「从 GitHub 更新 Cookie」。

Cookie 或 Token 过期后，重新生成并更新即可。

### 平台 Cookie 管理中心（九平台）

设置中的「Cookie 与同步 → 平台 Cookie 管理中心」提供九个平台的独立 Cookie 配置：
**YouTube、X / Twitter、TikTok、抖音、哔哩哔哩、Instagram、Reddit、Vimeo、小红书**。

- 每个平台使用独立输入框、保存状态、修改和删除按钮；修改或删除一个平台不会影响其他平台。
- Cookie 使用本机加密存储，不写入日志；已保存内容不会以明文回显。
- 支持多行粘贴 Cookie 请求头；内容无效或与已保存值相同时，保存按钮不可用。
- YouTube Cookie 已接入 yt-dlp 信息提取与下载；TikTok、Instagram、Reddit、Vimeo 使用对应平台的 yt-dlp Cookie。抖音、小红书保留原生解析接入；哔哩哔哩原生 API 与 yt-dlp 兜底均接入；X / Twitter 原生公开解析接口不发送 Cookie，登录内容通过 yt-dlp 兜底使用 X Cookie。
- 平台 Cookie 仅发送到对应官方域名的 HTTPS 请求，并逐跳校验重定向；平台之间不混用。yt-dlp 使用按官方域名限制的 Netscape Cookie 文件；原有 GitHub Cookie 同步和浏览器 Cookie 回退保持可用。
- `xhslink.com` 短链和 HTTP 地址不发送 Cookie；平台 Cookie 不用于普通直链下载或网页嗅探，下载相关 Cookie 回退仍由原有机制处理。

**English:** The Platform Cookie Center provides independent Cookie settings for YouTube, X / Twitter, TikTok, Douyin, Bilibili, Instagram, Reddit, Vimeo, and Xiaohongshu. YouTube Cookies are used by yt-dlp for metadata extraction and downloads. Cookies are encrypted and stored locally, never logged, and isolated per platform. Platform Cookies are sent only to the matching official HTTPS hosts, with redirect checks; the existing GitHub Cookie sync and browser Cookie fallback remain available.

<a name="faq"></a>

## ❓ 常见问题

**YouTube / TikTok 解析失败？**<br>
先在「下载与解析」中更新 yt-dlp；如果提示需要登录，再配置 Cookie 或使用网页嗅探。

**支持 DRM、付费或私密内容吗？**<br>
不支持。加密的 HLS 流（`#EXT-X-KEY`）也会被拒绝。

**支持微信视频号吗？**<br>
不支持。

**更新安装失败，提示签名不一致？**<br>
已安装的版本与官方签名不同（例如自己编译的版本）。需要卸载后重装，注意备份数据。

## 🔒 隐私与安全

- 无广告、无统计 SDK、无自有中转服务器。
- 解析和下载时会连接对应的媒体网站及其解析接口。
- 检查应用更新和更新 yt-dlp 时会联网访问相应服务。
- Token 和 Cookie 通过 Android Keystore 加密保存。
- 分享运行日志前请自行检查是否含敏感信息。

## 🧑‍💻 开发

环境：JDK 17、Android SDK 35、Gradle 8.10.2。

```bash
git clone https://github.com/FAKE-LIE/VideoGrabber.git
cd VideoGrabber
echo "sdk.dir=/path/to/android-sdk" > local.properties
gradle :app:testDebugUnitTest assembleDebug
```

APK 输出在 "app/build/outputs/apk/debug/"。

发布新版本：

1. 在 "app/build.gradle.kts" 中提高 "versionCode" 和 "versionName"。
2. 添加 "release-notes/<versionName>.json"（包含 "zh-CN" 和 "en"）。
3. 合并到 "FAKE" 分支后打 "v<versionName>" Tag，GitHub Actions 会自动构建并发布。

⚖️ 免责声明

本项目为个人开发的开源工具，仅供个人学习、研究和备份有权保存的内容，与 X、YouTube、TikTok、抖音、哔哩哔哩、小红书等平台无任何关联或授权关系。

下载内容的版权归原作者及相关权利人所有。保存内容不代表获得转载、传播、修改或商用的授权，请勿下载或传播未经许可的内容。

本工具不支持破解 DRM、解密加密流或绕过付费限制。Cookie 功能仅限使用你本人的账号访问你有权查看的内容，请妥善保管，勿使用他人凭证。自动访问可能导致账号受限。

使用者应遵守所在地法律法规及目标平台的服务条款，并自行对使用行为负责。本软件按“现状”提供，在法律允许的范围内，作者不对使用造成的损失承担责任。

本项目按 GPL-3.0 许可证发布；本声明不限制该许可证赋予的权利。

📄 开源协议

本项目基于 "GPL-3.0" (./LICENSE) 开源，第三方组件见 "THIRD_PARTY_NOTICES.md" (./THIRD_PARTY_NOTICES.md)。
