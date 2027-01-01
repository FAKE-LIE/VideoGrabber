# 更新日志（Changelog）

## v2.3.4（2027-01-02）— 平台 Cookie 管理中心

### 新增
- 新增平台 Cookie 管理中心：YouTube、X / Twitter、TikTok、抖音、哔哩哔哩、Instagram、Reddit、Vimeo、小红书各自独立配置、保存、修改和删除。
- 使用本机加密存储与 Android Keystore；保存按钮仅在 Cookie 头有效且发生变化时可用，保存后不回显明文。
- YouTube Cookie 接入 yt-dlp 信息提取和下载；TikTok、Instagram、Reddit、Vimeo 使用对应 yt-dlp Cookie。
- 抖音、小红书保留原生 Cookie 接入；哔哩哔哩原生 API 与 yt-dlp 兜底接入；X / Twitter 原生公开接口不使用 Cookie，yt-dlp 兜底使用 X Cookie。
- Cookie 域名白名单、HTTPS、逐跳重定向校验和平台隔离；yt-dlp 使用官方域名受限的 Netscape Cookie 文件，并保留全局 GitHub Cookie 同步和浏览器 Cookie 回退。
- 平台识别改为按解析后的 host 判断。

### 版本
- versionCode 16 / versionName 2.3.4；Debug 构建使用 `.debug` 包名后缀，可与正式版并存。

## v2.3.3（2027-01-02）— 平台 Cookie 安全加固

### 安全
- 小红书/抖音平台 Cookie 改用官方域名白名单，严格基于解析后的 URL host 判断；小红书仅 `xiaohongshu.com` 及子域名，抖音仅 `douyin.com`、`iesdouyin.com` 及子域名。
- Cookie 仅在 HTTPS 请求中发送。
- 平台页面请求关闭自动重定向，改为手动逐跳校验协议、host 和所属平台，并限制跳转次数。
- `xhslink.com` 短链不携带 Cookie，跳转到 `xiaohongshu.com` 后才携带；HTTP 链接不发送 Cookie。
- 小红书与抖音 Cookie 隔离；下载链路不使用平台 Cookie。

### 版本
- versionCode 15 / versionName 2.3.3；Debug 构建使用 `.debug` 包名后缀，可与正式版并存。

## v2.3.2（2027-01-01）— 正式稳定版：主题、小红书、抖音图文与赞赏

### 新增
- 新增主题中心与可选玻璃效果；界面细节继续整理。
- 新增小红书解析：支持图片、视频、实况；实况静帧优先使用无水印 fileId 原图并合成 Motion Photo，内嵌 MP4 可能带小红书水印；普通图片/视频优先无水印原地址。
- 增强抖音：支持 `/slides`、`/note` 图文下载；`images[].video` 有值时按实况处理；无真实样本，抖音实况界面/检查结果标注“未验证”。
- 新增小红书/抖音独立加密 Cookie 设置；直链与 HLS 下载支持浏览器 Cookie 回退。
- 新增赞赏页面，完整展示原始赞赏码 PNG，并可将原始 PNG 字节保存到相册。

### 修复与加固（含 v2.3.1）
- 下载取消立即停止 OkHttp 请求并清理临时文件。
- HLS 主播放列表增加循环与嵌套深度保护。
- 离开网页嗅探时释放 WebView。
- Android 7–9 文件打开与分享改用 FileProvider content URI。
- 运行日志脱敏 GitHub Token。
- 发版流程先运行测试，并校验两个 ABI APK 的正式签名证书。

### 版本
- versionCode 14 / versionName 2.3.2；Debug 构建使用 `.debug` 包名后缀，可与正式版并存。

## v2.3.1（2027-01-01）— 稳定性与安全加固

### 修复与加固
- 下载取消会立即取消进行中的 OkHttp 请求，并清理任务临时目录；取消操作不再被记录为下载异常。
- HLS 主播放列表增加嵌套深度限制与循环引用检测。
- 网页嗅探页离开时停止加载、隔离回调并销毁 WebView。
- Android 7–9 的媒体打开与分享改用 FileProvider content URI，并传递读取权限与 ClipData。
- 运行日志脱敏新增 `ghp_` 和 `github_pat_` Token。
- 发版流程：Tag 构建先运行单元测试；发布前校验两个 APK 的正式签名证书指纹；Release 页面说明由 `release-notes` 自动生成。

### 版本
- versionCode 13 / versionName 2.3.1；Debug 构建使用 `.debug` 包名后缀，可与正式版并存。


## v2.3.0（2027-01-01）— 设置分页与应用内更新

### 新增
- 设置页改为多级页面，新增设置页层级切换动画。
- 新增应用内检查更新、下载、校验与安装流程。
- 全应用支持中英文语言切换。


## v2.2.0（2027-01-01）— 主题与导航

### 新增
- 新增浅色、深色、跟随系统三种主题模式，选择会在下次启动继续生效。
- 底部导航调整为「首页 / 下载 / 历史 / 设置」，新增历史记录页；网页嗅探入口移至顶部右侧和设置页。
- 设置页按外观、下载、解析、Cookie、日志、关于分类整理。


## v2.1.2（2027-01-01）— 取消与清理

### 修复
- 支持取消 GIF 转换，并补充进程和日志线程清理。
- 修正 `yt-dlp` 协程取消异常的传播。
- versionCode 10。


## v2.1.1（2026-12-31）— Cookie 提取入口

### 新增
- 设置页「GitHub Cookie 管理」新增「**不知道怎么提取？点这里！**」入口，直接打开 Cookie 转换器仓库。
- 配合 Cookie 转换器 v1.0.1：Android 版内置网页提取器，可以打开网站、登录后一键提取当前页面 Cookie。

### 文档
- README 更新操作教程与 Cookie 提取说明。


## v2.1.0（2026-12-31）— GitHub 私密仓库 Cookie 同步

### 新增功能
- 设置页新增 **GitHub Cookie 管理 / GitHub Cookie Management**：
  - 保存只读 Fine-grained Token（仅需 `Contents: Read-only`）
  - 测试 GitHub 私密仓库连接
  - 从仓库根目录 `cookies.txt` 更新 Cookie，并显示上次更新时间
  - 删除本机 Token / Cookie
- Token 与 Cookie 使用 **Android Keystore（AES-256-GCM）** 本地加密保存，支持原子写入、备份恢复和损坏回滚。
- Cookie 文件必须是 **Netscape 格式**、名为 `cookies.txt`、位于仓库根目录，大小不超过 **1 MiB**。
- `yt-dlp` 引擎在探测和下载时会通过 `--cookies` 使用同步的 Cookie；任务结束后清理临时明文文件，启动时也会清理上次遗留的明文文件。
- 新增系统备份 / 设备迁移排除规则，避免 Token 和 Cookie 被系统备份或迁移带出。
- README 新增完整的「Cookie 设置（GitHub 私密仓库）」教程、常见问题与常见报错表。

### 源码对比（v2.0.4 → v2.1.0）
- 新增 5 个文件：
  - `data/GitHubCookieRepository.kt`
  - `data/TokenSecureStorage.kt`
  - `data/CookieSecureStorage.kt`
  - `res/xml/backup_rules.xml`
  - `res/xml/data_extraction_rules.xml`
- 修改 7 个文件：
  - `MainActivity.kt`：设置页新增 GitHub Cookie 管理 UI（Token 密码框、状态、操作按钮）
  - `MainViewModel.kt`：Token / Cookie 状态、异步保存、测试、更新、删除流程
  - `YtDlpEngine.kt`：yt-dlp 任务临时解密 Cookie 并传入 `--cookies`，任务结束后清理
  - `AndroidManifest.xml`：接入备份排除规则
  - `app/build.gradle.kts`：versionCode 8 / versionName 2.1.0
  - `README.md`、`docs/CHANGELOG.md`：文档与版本记录
- 未改动 X / 抖音 / B站原生解析器，未新增第三方依赖；除 yt-dlp 注入 Cookie 和设置页 UI 外，解析 / 下载主流程不变。

### 已知限制
- 当前实现固定读取 `FAKE-LIE/VideoGrabber-Cookies`；其他用户需要 fork 并修改 `GitHubCookieRepository.kt` 的 `API_URL` 后重新编译。
- 网页嗅探使用内置 WebView 的登录状态；X 原生解析使用公开接口；它们不使用 GitHub 仓库中的 Cookie。

## v2.0.0（2026-12-30）— 全中文多平台引擎 + X 动图与原图重大升级

### 新增功能
- **X（Twitter）专属原媒体解析器**：
  - 支持提取推文中的**最高码率原画视频**（多画质排序与推荐标注）；
  - 支持提取 **X GIF 动图**，同时提供 **动图原 MP4** 与 **本地 FFmpeg 转存真 `.gif` 动图**（方便微信/相册/评论区直接发送）；
  - 支持提取 **X 高清原图**（自动升级 `pbs.twimg.com` 为 `name=orig` 原尺寸，支持多图推文）；
  - 支持多图/动图推文 **「一键下载全部」** 与缩略图预览。
  - 采用三级公开兜底解析链（官方 Syndication → FxTwitter → VxTwitter），支持 `x.com` / `twitter.com` / `t.co` 短链。
- **主流视频平台引擎（`yt-dlp` + `FFmpeg` 本地运行）**：
  - 新增支持 **YouTube、TikTok、Instagram、Reddit、Vimeo** 等主流平台的**公开、非 DRM** 视频原画质解析与音视频自动合并（4K / 2K / 1080P / 720P 等）；
  - 支持 **仅提取音频（M4A 原音）**；
  - 设置中新增 **一键在线更新 `yt-dlp` 核心引擎**，无需重新安装 APK 即可跟进平台适配。
- **抖音公开分享解析增强**：
  - 新增 `DouyinExtractor`，支持 `v.douyin.com` 短链、`video/` 视频及 `note/` 图文笔记，优先尝试无水印 `play` 直链，失败时自动交由 `yt-dlp` 或内置网页嗅探器兜底。
- **网页嗅探器升级**：
  - 顶部新增快捷站点入口（X / YouTube / TikTok / 抖音 / B站）；
  - 除了 `.mp4` / `.webm` / `.mov` / `.m3u8` 视频流外，新增实时捕捉 `.gif` 与 X 高清原图（自动升级为 `name=orig`），底部弹窗支持按「全部 / 视频 / GIF与图片」筛选。
- **下载管理与系统媒体库分类保存**：
  - 视频保存至 `Movies/原视频助手/`
  - 高清原图与真 GIF 动图保存至 `Pictures/原视频助手/`
  - 音频保存至 `Music/原视频助手/`
  - 已完成列表新增分类筛选标签（全部 / 视频 / 图/GIF / 音频），并按真实 MIME 类型调用系统相册、播放器与分享菜单。
- **设置项全面升级**：
  - 新增解析引擎策略（智能自动 / 强制 yt-dlp / 仅原生轻量）
  - 新增默认优先画质（最高原画质 / 最高 1080P / 最高 720P）
  - 新增 X GIF 默认保存方式（同时提供 MP4 和真 GIF / 仅原 MP4 / 优先转真 GIF）
  - 新增 `yt-dlp` 版本状态显示与在线更新按钮。

### 打包与合规变更
- 配置 Gradle ABI 分包输出 `arm64-v8a`（主流真机推荐）与 `armeabi-v7a`（兼容老设备），避免单包体积过大。
- **许可证变更**：因集成 `youtubedl-android`（`yt-dlp` + `FFmpeg`），v2.0.0 起开源协议由 MIT 升级为 **GPL-3.0**，新增 [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)。
- **合规边界坚持**：继续严格拦截 `#EXT-X-KEY` 加密流与 `has_drm` 受保护内容，**不包含 DRM 解密、绕过付费墙或微信视频号私有加密视频破解功能**。

---

## v1.0.0（首发版本）
- 全中文 3 标签页原生安卓客户端（解析下载 / 网页嗅探 / 下载管理）
- 支持 MP4 / WebM / MOV 直链、HLS `.m3u8` 多画质并发合并、通用网页静态提取、B站公开免登录视频（含 `b23.tv`）
- 支持 Android 系统「分享 → 原视频助手」与 `MediaStore` 自动入库相册
