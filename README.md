<div align="center">

# 📥 原视频助手 · VideoGrabber

**以简体中文为主、重要新界面中英双语的原生安卓原媒体抓取与保存工具**

**A native Android media saver with a Simplified Chinese-first UI and bilingual labels on newer screens.**

X · YouTube · TikTok · 抖音 · B站等公开、无 DRM 内容的原画质保存

<p>
  <a href="https://github.com/FAKE-LIE/VideoGrabber/releases/tag/v2.2.0"><img src="https://img.shields.io/badge/Platform-Android%207.0%2B-10B981?style=flat-square" alt="Platform"></a>
  <a href="https://github.com/FAKE-LIE/VideoGrabber/releases/tag/v2.2.0"><img src="https://img.shields.io/badge/Release-v2.2.0-06B6D4?style=flat-square" alt="Version"></a>
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square" alt="Kotlin"></a>
  <a href="https://developer.android.com/compose"><img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-06B6D4?style=flat-square" alt="Compose"></a>
  <a href="./LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-blue?style=flat-square" alt="License"></a>
</p>

[⬇️ 下载](#download) · [📝 教程](#guide) · [🍪 Cookie 设置](#cookie-setup) · [❓ 常见问题](#faq)

[产品介绍](./docs/PRODUCT_INTRO.md) · [更新日志](./docs/CHANGELOG.md) · [第三方开源声明](./THIRD_PARTY_NOTICES.md)

</div>

---

<a name="download"></a>

## ⬇️ 下载安装 Download（v2.2.0）

支持 Android 7.0+，正式签名。也可查看 [最新 Releases](https://github.com/FAKE-LIE/VideoGrabber/releases/latest)。

| 安装包 Package | 适用设备 Devices | 大小 Size |
| --- | --- | --- |
| [**64 位（推荐）/ 64-bit (Recommended)**](https://github.com/FAKE-LIE/VideoGrabber/releases/download/v2.2.0/VideoGrabber-v2.2.0-arm64-v8a-zh-CN.apk) | 绝大多数现代安卓手机 / Most modern Android phones | 66,231,740 字节（约 63.2 MB） / 66,231,740 bytes (~63.2 MB) |
| [**32 位 / 32-bit**](https://github.com/FAKE-LIE/VideoGrabber/releases/download/v2.2.0/VideoGrabber-v2.2.0-armeabi-v7a-zh-CN.apk) | 较老的安卓设备 / Older Android devices | 59,578,606 字节（约 56.8 MB） / 59,578,606 bytes (~56.8 MB) |

> v2.2.0 的 APK 已通过 GitHub Actions 正式构建与校验。 / The v2.2.0 APKs were produced by the official GitHub Actions build and verified.

<details>
<summary>v2.2.0 SHA-256 校验值 / Current v2.2.0 SHA-256</summary>

```text
VideoGrabber-v2.2.0-arm64-v8a-zh-CN.apk
cd395d72d38bdfccb568e699c479488b20de1efc18b0439923de8dadc18e7033

VideoGrabber-v2.2.0-armeabi-v7a-zh-CN.apk
367503def3aebbe1690043d379928a5171246428c76438a26a1c86424c6a7353
```

</details>

<details>
<summary>v2.1.2 历史版本 SHA-256 校验值 / Previous v2.1.2 SHA-256</summary>

```text
app-arm64-v8a-release.apk
dc064c282447f2d2f4bc25c780837c94ebd66e8653b95441f39a1dcf9182a070

app-armeabi-v7a-release.apk
5c9398eb61ca533a63a3df78ca898a1f6de61c108b03a5802bb85d8d78b1658f
```

</details>

> [!NOTE]
> 从 v2.0.1 及更早版本升级，需先卸载旧版。
> 历史轻量版 [v1.0.0](https://github.com/FAKE-LIE/VideoGrabber/releases/tag/v1.0.0)（约 16 MB，仅直链 / M3U8 / B站）仍可下载。
> 旧版 [v2.1.2](https://github.com/FAKE-LIE/VideoGrabber/releases/tag/v2.1.2) 仍保留在 Releases 页面。 / The previous v2.1.2 release remains available on the Releases page.

### 🆕 v2.2.0

- 版本升级至 2.2.0，Version Code 更新为 11，继续使用原有正式签名证书。 / Version 2.2.0 with versionCode 11 and the existing official signing certificate.
- 新增浅色、深色、跟随系统三种主题模式，可在「设置 → 外观设置 → 主题模式」中切换；选择会保存并在下次启动继续生效。 / Added Light, Dark and System theme modes under Settings → Appearance → Theme Mode; the selection is saved and persists across launches.
- 底部导航调整为「首页 / Home、下载 / Download、历史 / History、设置 / Settings」四个入口；新增历史记录页；网页嗅探入口移至顶部右侧和设置页。 / Bottom navigation now has Home, Download, History and Settings; a History screen was added; Web Sniffer is available from the top-right icon and Settings.
- 设置页按外观、下载、解析、Cookie、日志、关于分类整理，原有设置和功能全部保留。 / Settings is grouped into Appearance, Download, Extraction, Cookie, Logs and About; all existing settings and features are preserved.
- 原有视频解析、下载、GIF、Cookie、yt-dlp、运行日志等功能保持不变。 / Existing extraction, download, GIF, Cookie, yt-dlp and logging features remain unchanged.

### v2.1.2（历史版本 / Previous release）

- Version Code 更新为 10，沿用原正式签名证书。
- 已完成视频解析、下载、播放、取消、Cookie 同步及运行日志功能测试。
- 64 位正式 APK 已完成真机覆盖安装验收。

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

<a name="guide"></a>

## 📝 操作教程

应用底部有 **4 个入口**：**首页 / Home、下载 / Download、历史 / History、设置 / Settings**；网页嗅探入口位于顶部右侧，也可以从设置页进入。

The bottom navigation has four entries: Home, Download, History and Settings. Web Sniffer is reachable from the top-right icon and from Settings.

### 1. 首页 / Home

1. 打开应用，默认在「**首页 / Home**」页。 / Open the app; it starts on the Home screen.
2. 粘贴分享文案（会自动提取链接并识别平台），或在浏览器 / X / YouTube / TikTok / 抖音等应用里选择「**分享 → 原视频助手**」。
3. 点击「**解析原视频 / 动图 / 原图**」。
4. 解析完成后，在候选列表中选择需要的清晰度 / 资源下载；X 多图 / 动图推文可以点「**一键下载全部图片 / GIF**」。
5. 在底部「**下载 / Download**」查看实时进度、网速、ETA 与合并 / 转 GIF 状态；完成后按类型保存到： / Check progress, speed, ETA and merge/GIF status in the Download tab; saved files are grouped as follows:
   - 视频 → `Movies/原视频助手`
   - 高清原图与真 GIF → `Pictures/原视频助手`
   - 音频 → `Music/原视频助手`

> 解析失败时，错误提示里通常会提供「**转到「网页嗅探」打开此页面**」或「**用「网页嗅探」打开并捕捉**」按钮，可直接跳转重试。

### 2. 网页嗅探 / Web Sniffer

内置 WebView 与快捷平台入口，实时捕捉 MP4 / WebM / MOV / M3U8 视频、`.gif` 及 X 原图。

1. 点击顶部右侧的网页嗅探图标，或从「**设置 → 解析设置 → 网页嗅探**」进入。 / Tap the Web Sniffer icon at the top right, or open Settings → Extraction → Web Sniffer.
2. 输入网页地址，或点击顶部的 X / YouTube / TikTok / 抖音 / B站快捷入口。
3. 在页面里播放视频；需要登录的网站先在 WebView 内登录。
4. 等待捕获结果出现，可按「全部 / 视频 / GIF与图片」筛选并下载。

### 3. 设置与更新 / Settings & Updates

底部最右侧「**设置 / Settings**」按功能分为外观设置、下载设置、解析设置、Cookie 设置、日志管理、关于应用。原有解析引擎策略（智能自动 / 强制 yt-dlp / 仅原生轻量）、默认优先画质、X GIF 保存方式、M3U8 并发线程数、仅 Wi-Fi 下载等设置全部保留，并可在「**解析设置**」中更新 yt-dlp，在「**Cookie 设置**」中管理 GitHub Cookie。

The rightmost Settings tab is grouped into Appearance, Download, Extraction, Cookie, Logs and About. All previous options—engine mode, preferred quality, X GIF mode, M3U8 concurrency, Wi-Fi-only downloads, yt-dlp updates and GitHub Cookie management—are still available.

- **在线检查并更新 yt-dlp**：YouTube / TikTok 等平台解析失败时先更新核心引擎。
- **Cookie 设置 → Cookie 管理与同步 / Cookie Management & Sync**：从 GitHub 私密仓库读取 `cookies.txt`，主要供 yt-dlp 引擎使用；完整步骤见下方 [Cookie 设置](#cookie-setup)。

### 4. 主题模式 / Theme Modes

在「**设置 / Settings**」→「**外观设置 / Appearance**」→「**主题模式 / Theme Mode**」中切换：

- **浅色 / Light**：白色背景、深色文字。 / White background with dark text.
- **深色 / Dark**：深色背景、浅色文字。 / Dark background with light text.
- **跟随系统 / System**：自动跟随 Android 系统主题。 / Automatically follows the Android system theme.

主题选择会保存，重新打开应用后仍然生效。 / The selected theme is saved and persists after the app is restarted.

### 5. 运行日志 / Runtime Logs

可查看、复制、分享和清空，最多保留 1000 条，常见敏感信息会自动隐藏；分享前请自行检查。

---

<a name="cookie-setup"></a>

## 🍪 Cookie 设置（GitHub 私密仓库）

`yt-dlp` 引擎可以读取一份 Netscape 格式的 `cookies.txt`，用于处理“内容本来公开、但平台要求登录验证”的情况。把这份文件放在 GitHub **私密仓库** 里，手机端只保存一个只读 Token，就可以随时从仓库更新，不需要反复传文件。

> **这是可选功能**
> - 这套 Cookie 只交给 **yt-dlp 引擎** 使用（YouTube、TikTok、Instagram、Reddit、Vimeo 等）。
> - 「网页嗅探」使用内嵌 WebView 自己的登录状态；「X 原生解析」使用公开接口。它们**不会**读取 GitHub 仓库里的 `cookies.txt`。
> - `cookies.txt` 等同于目标网站的登录凭证，**只能放在 Private 仓库**。

> **当前实现固定读取**  
> `FAKE-LIE/VideoGrabber-Cookies` 仓库根目录的 `cookies.txt`。  
> 想用自己的 GitHub 账号/仓库，请 fork 本项目，修改 `GitHubCookieRepository.kt` 里的 `API_URL` 后自行编译；安装包不会自动识别其他仓库。

### 1. 导出 `cookies.txt`

1. 在电脑浏览器里登录目标平台（例如 YouTube）。
2. 安装 **Get cookies.txt LOCALLY** 浏览器扩展（Chrome / Edge / Firefox），在目标网站页面导出 `cookies.txt`。
3. 必须是 **Netscape 格式**，文件名必须是 `cookies.txt`，大小不能超过 **1 MiB**。
4. 多个平台可以追加到同一个文件里，但总大小仍不能超过 1 MiB。

> 如果手里是浏览器 JSON 或 Cookie 请求头，可以用 [Cookie 转换器](https://fake-lie.github.io/cookie-converter/) 转成 Netscape `cookies.txt`。
>
> **不知道怎么提取？ / Need help extracting?** 在 App 的 **设置 → Cookie 设置 → Cookie 管理与同步** 里点「**不知道怎么提取？点这里！**」，会打开 [Cookie 转换器](https://github.com/FAKE-LIE/cookie-converter) 仓库。Cookie 转换器 Android v1.0.1 内置网页提取器，可以打开网站、登录后一键提取当前页面 Cookie。 / Open **Settings → Cookie → Cookie Management & Sync** in the app and tap **Need help extracting? Click here!** to open the Cookie Converter repository.

### 2. 上传到 GitHub 私密仓库

以 `FAKE-LIE/VideoGrabber-Cookies` 为例：

1. 在 GitHub 新建一个 **Private** 仓库，名称 `VideoGrabber-Cookies`。
2. 把 `cookies.txt` 上传到仓库**根目录**；不要改名，不要放进子文件夹。
3. 确认文件已经提交到仓库的默认分支。
4. 不要把 `cookies.txt` 放进公开仓库、Gist、Issue，也不要把内容发到聊天里。

### 3. 创建只读 Token

1. 打开 GitHub → **Settings → Developer settings → Personal access tokens → Fine-grained tokens**。
2. 点击 **Generate new token**，按需设置有效期。
3. **Repository access** 选 **Only select repositories**，只勾选 `VideoGrabber-Cookies`。
4. **Repository permissions** → **Contents** 设为 **Read-only**（`Metadata` 会自动带 Read-only）。
5. 生成并复制 Token。不要使用账号密码或全权限 Token。

### 4. 在 App 里设置

1. 打开原视频助手 → 底部 **设置 / Settings** → **Cookie 设置 / Cookie** → **Cookie 管理与同步 / Cookie Management & Sync**。
2. 把 Token 粘贴到 **GitHub Fine-grained Token**，点击 **安全保存 Token**。
3. 点击 **测试 GitHub 连接**，连接状态应显示 **连接成功 / Connected successfully**。
4. 点击 **从 GitHub 更新 Cookie**，连接状态应提示 **Cookie 更新成功 / Cookies updated successfully**；本地 Cookie 显示 **已加密保存**。
5. Cookie 操作会立即生效；完成后点 **关闭 / Close** 关闭 Cookie 设置窗口。下一次 yt-dlp 解析或下载会使用新的 Cookie，不需要重启 App。 / Cookie changes take effect immediately; tap **Close** when finished. The next yt-dlp extraction or download will use the new cookies without restarting the app.

### 5. 更新与清理

- **Cookie 过期**：电脑重新导出 `cookies.txt` → 在 GitHub 仓库替换文件并提交 → App 里点 **从 GitHub 更新 Cookie**。
- **Token 过期或被撤销**：重新生成只读 Token 并保存。
- **不再使用**：点 **删除本地 Cookie** 或 **删除已保存 Token**。

### 6. 安全说明

- Token 和 Cookie 通过 **Android Keystore** 加密后保存在应用私有目录，不会写入普通设置或日志。
- yt-dlp 任务执行时才会临时解密到应用私有临时文件，任务结束后会尽量覆盖并删除。
- App 只把 Token 发送给 `api.github.com`，不会上传到其他服务器。
- Cookie 等同于目标网站的登录凭证，不要分享给任何人。

### 常见报错

| 提示 | 原因与处理 |
| --- | --- |
| Token 无效或已过期 | 重新生成 Fine-grained Token 并保存 |
| GitHub 拒绝访问，请检查 Token 的仓库选择和 Contents 读取权限 | Token 没有勾选 `VideoGrabber-Cookies`，或缺少 `Contents: Read-only` |
| 仓库或 cookies.txt 不存在，或 Token 无权访问 | 检查仓库名、根目录 `cookies.txt`，以及 Token 是否能访问这个私有仓库 |
| 未找到有效的 cookies.txt 文件 / Cookie 文件不是有效的 Netscape 格式 | 确认文件名是 `cookies.txt`、格式是 Netscape；用扩展重新导出 |
| Cookie 文件为空、大小无效或超过 1 MiB 限制 | 文件必须非空且不超过 1 MiB |
| Token 解密失败，请重新保存 Token | 重新输入 Token 保存 |
| GitHub API 请求次数已达到限制 | 稍后再试，避免频繁点击 |

---

<a name="faq"></a>

## ❓ 常见问题

### 下载与解析

- **支持哪些平台？** 支持 X（视频 / GIF / 高清原图）、YouTube、TikTok、抖音、B站、Instagram、Reddit、Vimeo、通用直链、HLS M3U8 以及网页嗅探。
- **YouTube / TikTok 解析失败怎么办？** 先在底部「**设置 / Settings**」→「**解析设置 / Extraction**」中更新 `yt-dlp`；如果提示需要登录或“确认不是机器人”，请配置 GitHub Cookie（见上方）。
- **支持 DRM、付费墙或私密账号内容吗？** 不支持。本工具严格拒绝 DRM 版权保护内容、`#EXT-X-KEY` 加密流，也不绕过付费墙/登录限制。Cookie 只用于有公开访问权限、但平台要求登录验证的情况。
- **为什么不支持微信视频号？** 包括 `channels.weixin.qq.com` 与 `weixin.qq.com/sph/...` 分享短链；这类链接只用于唤起微信客户端，本工具只处理公开、无加密的网页视频流。
- **需要登录才能看的页面怎么办？** 可以试试「网页嗅探」：在应用的 WebView 里打开平台并登录，再播放/刷新页面捕捉媒体。使用 yt-dlp 解析的平台则用 GitHub Cookie。

### Cookie 与 GitHub 私密仓库

- **Cookie 设置在哪里？** 底部 **设置 / Settings** → **Cookie 设置 / Cookie** → **Cookie 管理与同步 / Cookie Management & Sync**；完整步骤见上方 [Cookie 设置](#cookie-setup)。
- **为什么我填了 Token 还是提示 404 / 没有权限？** 当前代码固定读取 `FAKE-LIE/VideoGrabber-Cookies` 仓库根目录的 `cookies.txt`。Token 必须能读取这个私有仓库，并勾选 `Contents: Read-only`。用自己的仓库需要 fork 后修改 `GitHubCookieRepository.kt` 的 `API_URL` 再编译。
- **Cookie 可以是 JSON 吗？** 不可以，必须是 Netscape 格式的 `cookies.txt`，大小不超过 1 MiB，文件名和路径固定。可以用扩展导出，或用 [Cookie 转换器](https://fake-lie.github.io/cookie-converter/) 转换。
- **Token 和 Cookie 安全吗？** 都通过 Android Keystore 加密保存在本机；Token 只发送给 `api.github.com`。不要把 Token 或 `cookies.txt` 发到公开地方，也不要给 Token 写权限或全权限。
- **为什么配置了 GitHub Cookie，网页嗅探还是没登录？** GitHub Cookie 只供 yt-dlp 使用；网页嗅探使用内置 WebView 自己的登录状态，两者相互独立。
- **为什么配置了 GitHub Cookie，X 还是失败？** X 原生解析使用公开接口，不读取 GitHub Cookie；公开接口拿不到时会走网页嗅探。需要登录的页面请在「网页嗅探」里登录。
- **支持多个平台 / 多个 Cookie 文件吗？** 当前只读取一个 `cookies.txt`；多个平台的 Cookie 可以合并进去，但文件大小不能超过 1 MiB。
- **更新 Cookie 后要重启 App 吗？** 通常不需要；下一次 yt-dlp 解析或下载会使用新的 Cookie。
- **Token 或 Cookie 过期了怎么办？** Token 过期就重新生成并保存；Cookie 过期就在电脑重新导出、替换仓库内的 `cookies.txt`，再点「从 GitHub 更新 Cookie」。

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
