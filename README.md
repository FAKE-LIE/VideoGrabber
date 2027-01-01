<div align="center">

# 📥 原视频助手 · VideoGrabber

**原生安卓原媒体抓取与保存工具**<br>
A native Android media saver for public, DRM-free content.

[![Release](https://img.shields.io/github/v/release/FAKE-LIE/VideoGrabber?style=flat-square)](https://github.com/FAKE-LIE/VideoGrabber/releases/latest)
![Platform](https://img.shields.io/badge/Android-7.0%2B-10B981?style=flat-square)
[![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=flat-square)](./LICENSE)

[下载](#download) · [功能](#features) · [使用教程](#guide) · [Cookie 设置](#cookie) · [常见问题](#faq)

[更新日志](./docs/CHANGELOG.md) · [第三方开源声明](./THIRD_PARTY_NOTICES.md)

</div>

---

<a name="download"></a>

## ⬇️ 下载安装

前往 **[最新版本下载页](https://github.com/FAKE-LIE/VideoGrabber/releases/latest)**，按设备选择安装包。

### v2.3.3 正式版

| 设备 | 下载文件 | 文件大小 | SHA-256 |
| --- | --- | --- | --- |
| 64 位手机（绝大多数现代手机，推荐） | [VideoGrabber-v2.3.3-arm64-v8a-zh-CN.apk](https://github.com/FAKE-LIE/VideoGrabber/releases/download/v2.3.3/VideoGrabber-v2.3.3-arm64-v8a-zh-CN.apk) | 67,425,093 字节 | `40daa2b9cbedc9549cd7426cf930c2fd6ac6014d6df23a0526ce6ef94a84b705` |
| 较老的 32 位手机 | [VideoGrabber-v2.3.3-armeabi-v7a-zh-CN.apk](https://github.com/FAKE-LIE/VideoGrabber/releases/download/v2.3.3/VideoGrabber-v2.3.3-armeabi-v7a-zh-CN.apk) | 60,771,963 字节 | `0c7d0e4554f70f924bd925264b1c2efac234ff95b4c870ec77afdf2c4b5d94eb` |

> 以上为 GitHub Actions 构建的官方签名 Release APK，不是 Debug 包。

> [!IMPORTANT]
> - **v2.2.0 及更早版本没有应用内更新**，需要手动下载安装一次新版。
> - v2.0.1 及更早版本升级时，需要先卸载旧版。卸载会清除应用数据。

<a name="features"></a>

## ✨ 功能

| 平台 / 类型 | 支持内容 |
| --- | --- |
| X / Twitter | 原画视频、GIF（原 MP4 或转为 `.gif`）、高清原图批量下载 |
| YouTube | 视频与音频，内置 yt-dlp + FFmpeg 本地合并 |
| TikTok / 抖音 | 公开视频；抖音支持 `/slides`、`/note` 图文笔记（实况标签暂标注未验证） |
| 小红书 | 图片、视频和实况；静帧优先无水印原图，MP4 可能带小红书水印 |
| B站 | 公开免登录视频，支持 `b23.tv` 短链 |
| Instagram / Reddit / Vimeo | 公开视频 |
| 直链与 M3U8 | 常见视频、图片格式及未加密的 HLS 流 |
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
| Cookie 与同步 | GitHub Token、Cookie 管理与平台 Cookie（小红书/抖音） |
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

### 平台 Cookie（小红书 / 抖音）

平台 Cookie 为可选项，只用于对应平台的页面解析，保存在本机加密存储中。发送前会严格校验：

- 仅通过 HTTPS 发送。
- host 必须等于官方域名或其子域名：小红书仅 `xiaohongshu.com`；抖音仅 `douyin.com`、`iesdouyin.com`。
- 每次重定向都重新校验，平台之间 Cookie 不混用。
- `xhslink.com` 短链和 HTTP 地址不发送 Cookie。
- 下载媒体文件时不使用平台 Cookie。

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

APK 输出在 `app/build/outputs/apk/debug/`。

**发布新版本：**

1. 在 `app/build.gradle.kts` 中提高 `versionCode` 和 `versionName`。
2. 添加 `release-notes/<versionName>.json`（包含 `zh-CN` 和 `en`）。
3. 合并到 `FAKE` 分支后打 `v<versionName>` Tag，GitHub Actions 会自动构建并发布。

## ⚖️ 免责声明

本项目为个人开发的开源工具，仅供个人学习、研究和备份有权保存的内容，与 X、YouTube、TikTok、抖音、哔哩哔哩、小红书等平台无任何关联或授权关系。

下载内容的版权归原作者及相关权利人所有。保存内容不代表获得转载、传播、修改或商用的授权，请勿下载或传播未经许可的内容。

本工具不支持破解 DRM、解密加密流或绕过付费限制。Cookie 功能仅限使用你本人的账号访问你有权查看的内容，请妥善保管，勿使用他人凭证。自动访问可能导致账号受限。

使用者应遵守所在地法律法规及目标平台的服务条款，并自行对使用行为负责。本软件按“现状”提供，在法律允许的范围内，作者不对使用造成的损失承担责任。

本项目按 GPL-3.0 许可证发布；本声明不限制该许可证赋予的权利。

## 📄 开源协议

本项目基于 [GPL-3.0](./LICENSE) 开源，第三方组件见 [THIRD_PARTY_NOTICES.md](./THIRD_PARTY_NOTICES.md)。
