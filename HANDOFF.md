# VideoGrabber 重构交接

> 本文件不替代 README。每完成一个步骤后更新本文件。
> 不写入密钥、Token、Cookie 或其它凭证。

## 当前状态

- 仓库：`/root/workspace/VideoGrabber`
- 当前分支：`feature/cookie-center`（开发分支，未合并；基于 `dc78a12` / v2.3.3）
- 合并来源：`refactor/ui-v3`、`feature/sniffer-cookie`、`feature/glass-ui`、`feature/theme-center`、`feature/douyin-xhs`、`feature/donate`、`fix/platform-cookie-host`
- 合并提交：`20e18fa Merge branch 'refactor/ui-v3' into FAKE`、`3d20149 Merge branch 'feature/sniffer-cookie' into FAKE`、`59a8bdf Merge branch 'feature/glass-ui' into FAKE`、`88b6584 Merge branch 'feature/theme-center' into FAKE`、`c571728 Merge branch 'feature/douyin-xhs' into FAKE`、`5e053a6 Merge branch 'feature/donate' into FAKE`、`847f0f5 Merge branch 'fix/platform-cookie-host' into FAKE`
- 远端分支：`origin/FAKE`、`origin/feature/cookie-center`
- 当前正式版：`v2.3.3` / versionCode `15`
- 正式发布 Tag：`v2.3.3`（annotated）→ `892c866 ci: pre-cache Robolectric SDK for release tests`
- Tag 对象：`330bd4c689b97abe2618b48b5d5aee456604e5f4`
- GitHub Release：`https://github.com/FAKE-LIE/VideoGrabber/releases/tag/v2.3.3`（Latest）
- 当前代码提交（Tag 指向）：`892c866 ci: pre-cache Robolectric SDK for release tests`（包含 `28449c0 release: prepare v2.3.3`）
- 当前功能分支提交：`a89b977 feat: add platform cookie center`（`feature/cookie-center`，未合并、未发布）
- 最新合并提交：`847f0f5 Merge branch 'fix/platform-cookie-host' into FAKE`
- 当前进度：**步骤 1–9、设计修订、sniffer-cookie/cookie-fallback、glass-ui、theme-center、douyin-xhs、donate、平台 Cookie 主机安全修复已完成并合并；正式稳定版 v2.3.3 已发布；平台 Cookie 管理中心功能分支已开发完成，待用户批准合并**
- 已按用户授权发布 `v2.3.3`：创建 annotated Tag、公开 GitHub Release、更新 README、release-notes、CHANGELOG 和第三方声明；未创建 PR，未改动旧 Tag/Release。
- GitHub Actions 发布运行：`53169299072`（标签 `v2.3.3`，build + release 成功）；前置分支构建 `53168875554` 成功。
- 此前失败运行 `53166811360`：Robolectric 运行时通过 Maven 抓取依赖的瞬时网络异常；第 2 次运行已成功。另在发布工作流增加 Robolectric SDK 34 预缓存步骤（固定 SHA-512 校验），不删除或跳过测试。
- 真机验收：`donate` 已由用户确认通过。
- 当前全量单元测试：Debug 139 个、Release 139 个，全部通过，0 失败。
- 正式 Release 资产：
  - `VideoGrabber-v2.3.3-arm64-v8a-zh-CN.apk`
    - 67,425,093 字节，SHA-256：`40daa2b9cbedc9549cd7426cf930c2fd6ac6014d6df23a0526ce6ef94a84b705`
  - `VideoGrabber-v2.3.3-armeabi-v7a-zh-CN.apk`
    - 60,771,963 字节，SHA-256：`0c7d0e4554f70f924bd925264b1c2efac234ff95b4c870ec77afdf2c4b5d94eb`
  - `update-metadata.json`
    - 1,804 字节，SHA-256：`cfa24a02710ccdb91c044007061029434184633dd915253e3993677dba8d2365`
    - schemaVersion 1 / versionCode 15 / versionName 2.3.3；包含 `zh-CN` 与 `en`；仓库根 `update-metadata.json` 与该 Release 资产字节一致
- README 已按 v2.3.3 Release 实际资产的大小和 SHA-256 更新；两个包均为官方签名、Release 构建、非 Debug。
- v2.3.2 历史 Tag `bdb9971...` / 发布提交 `8220c75...` 及旧 Release 均未修改。
- 赞赏码原始 PNG 仍为 `app/src/main/assets/donate_qr.png`（1110×1110，SHA-256 `27a1c19b608a7ab5ae2c7518d2c656fef9117c78b68070b18876c7328e02742b`）。
- 包名：`com.videograbber.app`；版本：2.3.3 / 15（Debug 使用 `.debug` 包名后缀）。

## 已完成

### 平台 Cookie 管理中心（feature/cookie-center，开发完成，未合并）

- 分支：`feature/cookie-center`，基于 `dc78a12`（v2.3.3）；功能提交 `a89b977 feat: add platform cookie center`。
- 9 个平台按 UI 顺序提供独立卡片：YouTube、X / Twitter、TikTok、抖音、哔哩哔哩、Instagram、Reddit、Vimeo、小红书。
- 每平台独立加密文件和密钥，沿用 `TokenSecureStorage` 的 Android Keystore AES-256-GCM 架构；旧小红书/抖音文件与 key alias 保持不变。
- 管理中心支持多行粘贴、Cookie 头校验、保存按钮仅在“有效且相对已保存内容发生变化”时启用、保存后不回显明文、修改和单平台删除；新增中英文提示。
- 真实请求链接入：
  - YouTube：yt-dlp 信息提取与下载。
  - TikTok、Instagram、Reddit、Vimeo：yt-dlp 信息提取与下载。
  - X / Twitter：yt-dlp 兜底解析与下载；原生公开解析 API 不接收 X Cookie，避免发送给第三方 API。
  - 抖音：原生页面解析与 yt-dlp 兜底。
  - 哔哩哔哩：原生 API 与 yt-dlp 兜底；B站 API 通过逐跳 HTTPS/host 策略发送 Cookie。
  - 小红书：原生页面解析。
- 9 个平台均有真实接入路径；“仅 UI、未接入解析”的平台为 0。X 的原生公开解析路径不使用 Cookie，登录内容需经 yt-dlp 兜底；这是安全设计而非仅 UI。
- Cookie 头转换为 Netscape 文件时按平台官方域名限制、`secure=TRUE`、`path=/`；yt-dlp 信息与下载共用该文件。沿用原 GitHub/WebView Cookie 文件并追加平台条目，不删除现有全局 Cookie 功能。
- 新增测试：9 平台独立保存/读取/修改/删除、用新 store 模拟重启、存储隔离、Cookie 头解析与校验、Netscape 域名隔离、yt-dlp `--cookies` 参数与 YouTube 平台映射、9 平台外站服务器/外站重定向/HTTP/域名隔离。
- 本地 Debug、Release 全量测试：各 139 项通过，0 失败。
- GitHub Actions 分支构建 `53173820122` 成功：Debug 测试、Release APK 构建、签名证书校验和制品上传均成功；Release 发布 Job 因非 Tag 跳过，未创建 Tag 或 Release。
- 本地 `assembleDebug` 成功；Debug APK 已确认 `com.videograbber.app.debug`、`debuggable=true`、versionName 2.3.3 / versionCode 15：
  - `VideoGrabber-v2.3.3-cookie-center-debug-arm64-v8a.apk`
    - 73,271,200 字节，SHA-256：`70964a6776c841c88284b4adf4720e9d4ed19cfdbfc7097e06d8951dde0e10ee`
  - `VideoGrabber-v2.3.3-cookie-center-debug-armeabi-v7a.apk`
    - 66,600,030 字节，SHA-256：`d47bcbb15b035fd9d0bd7604ce8c58b0890044e368f20eb62bfad090f586e0b1`
- 本地 `assembleRelease` 在 `:app:packageRelease` 因环境缺少 `KEYSTORE_FILE` 而被签名配置阻止；未使用 Debug 密钥冒充正式签名。GitHub Actions 分支构建使用正式签名配置成功生成两个架构 Release APK，签名证书 SHA-256 为 `12be7a1d0dae6e3cc219d47becc4c52420153001a73ecf35af762b76a2d53929`；该构建未发布。
- 真实公开链路（无 Cookie）快速验证：小红书短链得到 16 个候选，抖音短链得到 6 个候选；B站公开链路因当前环境外网 TLS 握手超时未完成验证，需在可访问 B站网络的环境补测。
- 真实登录/身份验证场景尚未验证：未使用任何真实 Cookie 或账号；所有平台的登录内容验证需用户自行提供有效 Cookie。
- 本次未修改 README、未移动旧 Tag、未修改已有 Release、未发布正式版本、未合并到 FAKE。

### 平台 Cookie 主机与重定向安全修复（已随 v2.3.3 发布）

- `0dfcdce fix: restrict platform cookies to official HTTPS hosts`，合并提交 `847f0f5`。
- 小红书 Cookie 仅发送到 `xiaohongshu.com` 及其子域名；抖音 Cookie 仅发送到 `douyin.com`、`iesdouyin.com` 及其子域名。
- 基于解析后的 URL host 严格匹配；Cookie 仅在 HTTPS 下发送；关闭自动重定向并手动逐跳处理，每跳重新校验，最多 8 次跳转。
- `xhslink.com` 短链不携带 Cookie，跳转到 `xiaohongshu.com` 后才携带；HTTP 链接不携带 Cookie；两平台 Cookie 隔离。
- 下载链路不读取平台 Cookie（v2.3.3 状态；当前 `feature/cookie-center` 已将平台 Cookie 接入 yt-dlp 下载；直链下载和 WebView 仍使用独立的 GitHub/WebView Cookie 机制）。
- 测试覆盖伪造域名、查询参数、跳转外站、HTTP、短链、平台隔离和外站服务器实际请求头不含 Cookie；Debug/Release 各 117 项通过。
- 已随 `v2.3.3` 正式发布；`v2.3.2` 历史 Tag/Release 保持原样。

### 步骤 1：持久化兼容基线

- `afe09b7 test: lock existing persisted data schemas`
- 锁定旧 `videograbber_prefs_v1` 的设置、历史、已完成任务 JSON 格式及 25/200 数量上限。

### 步骤 2：领域/数据基础

- `e9083c4 refactor: introduce domain model and repository foundation`
- 模型与语言移动到 `domain/model/`；新增设置、历史、已完成下载仓库接口、偏好实现和 `AppContainer`。
- 旧偏好键和 JSON 格式未变。

### 步骤 3：设计系统与公共组件

- `e54109f feat: add Aurora design tokens and shared components`
- 设计令牌、主题形状/字号、卡片、分组列表、筛选胶囊、搜索框、确认弹窗、大标题页头。
- 删除未使用的旧弹窗组件。

### 步骤 4：外壳、导航和底栏（仍在迭代中）

- `4f5f55e feat: add app shell with capsule navigation and predictive back`
- `45d5679 feat: use large page header in app shell`
- 将 Activity 拆薄，新增 `AppShell`、`AppViewModel`、导航状态和预测性返回。
- 新胶囊底栏保留 Haze 材质入口。
- `82d8f39 feat: match reference theme and add draggable capsule bar`
  - 中性灰/A8C5FF 配色、设置主页重构、底栏材质与拖动切换。
  - 页面代码不再直接写死颜色；应用图标保持原样。
  - 设置主页：外观预览卡、语言行、下载与解析、网页嗅探、Cookie 与同步、日志与诊断、版本信息卡。
- `53d8306 feat: drag anywhere on the capsule bar`
  - 底栏任意位置可开始拖动。
- `98dddb9 fix: track bottom bar drag one-to-one`
  - 底栏共享位置改为标签连续位置；`dragTargetCenter` 仍按像素中心限位；起手最多约 100ms 追赶，追赶目标是持续变化的；之后直接 `snapTo`，不使用逐帧弹簧；系统返回手势排除仅限底栏胶囊。
- `9b31f87 feat: crossfade pages with shared bar progress`
  - 底栏选中块和页面共享同一个连续标签位置 `tabPosition`。
  - 标签页改为透明度渐变，去掉整页横移；页面过渡、选中块滑动和设置/嗅探淡入淡出统一使用约 270ms 的 `AuroraMotion.PageTransition`。
  - 拖动时按选中块位置实时混合相邻两页；大标题使用顺序淡出/淡入避免两个大标题同时可读。
  - 主标签页保持在组合中（透明度由图层驱动），以保留滚动位置和已输入内容；预览页面通过 `LocalPagePreviewMode` 抑制缩略图网络加载。
  - 拖动中不调用 `onSelect`，不改当前 tab，不触发解析/下载等业务回调；松手后才切换。
  - 设置子页进出和嗅探页进出改为同规格淡入淡出；预测性返回仍保留。
  - 底栏淡出/淡入也使用同一 270ms 时间规格。

### 步骤 5：首页迁移

- `5238c6c feat: migrate home to reference layout`
- 首页去掉旧的页内“粘贴链接”标题，只保留外壳大标题“首页”。
- 输入区、解析结果、历史、使用说明改为设置主页式的大圆角卡片和分组小标题。
- 解析按钮/次要操作使用统一胶囊按钮；历史记录改为分组卡片行；候选媒体卡片统一圆角和按钮。
- 保留解析、批量下载图片/GIF、跳转网页嗅探、历史回填、清空历史等原有能力。
- 预览模式仍跳过缩略图网络加载。

### 步骤 6：下载与历史迁移

- `3ba2e9a feat: migrate downloads and history layout`
- 下载页去掉旧 TabRow/FilterChip 风格，改用胶囊筛选；存储路径改为内层块卡片。
- 进行中/已完成任务改为统一大圆角卡片、统一胶囊操作按钮和圆角图标块；删除操作仍保持原有行为，确认弹窗在步骤 7 统一处理。
- 历史页去掉重复的页内历史图标和标题，保留清空操作；记录改为“解析记录”分组卡片行，标题单行、平台/资源/时间/链接作为次要说明。
- 历史空状态改为卡片内的统一空状态组件。
- 保留查看、分享、重试、取消、删除、重新解析等原有枚举和回调。

### 步骤 7：设置子页、日志、Cookie、更新与确认弹窗

- `c81c7b3 feat: migrate settings detail pages and add confirmations`
- 设置子页改用外壳式大标题页头；语言、下载、解析、Cookie、关于、更新页全部改为分组小标题 + 大圆角卡片 + 胶囊控件。
- Cookie 页分为 GitHub Token、帮助、Cookie 设置、安全提示；保留保存/测试/更新/删除全部行为。
- 日志页保留复制、分享、清空；日志条目放在统一卡片中。
- 关于页保留应用图标、名称、版本、仓库、协议、免责声明和打开仓库。
- 更新页保留检查、下载、取消、安装、重试和发布说明；状态仍使用原有 ViewModel。
- 新增纵向胶囊确认弹窗：
  - 删除已完成下载；
  - 清空首页/历史页的解析历史；
  - 清空运行日志；
  - 删除本地 Cookie。
- Token 删除不在用户确认的四项行为变化内，保持原行为。
- README 的免责声明按用户单独要求改为新版完整条款，其它 README 内容未改。

### 步骤 8：网页嗅探迁移

- `3647dfa feat: migrate web sniffer layout`
- 嗅探页地址栏改为圆角卡片，保留后退、前进、刷新和地址输入。
- 快捷平台入口改为可横向滚动的胶囊按钮；空状态改为卡片内的统一空状态。
- 嗅探结果底部面板使用圆角、背景与胶囊筛选；捕捉列表继续使用统一候选卡片。
- 保留 WebView 生命周期、嗅探拦截、下载、清空捕捉列表和底部数量按钮等原有行为。

### 步骤 9：清理、最终验证与交付

- `56c2133 chore: clean up legacy refactor code`
- 删除已失效的 `SettingsRouteState.depth`、`SettingsTransitionDirection`、`settingsTransitionDirection`，并删除对应 2 个测试。
- 删除未使用的 `ui-tooling-preview` 依赖、未使用的 `FastMs`/`StandardMs` 动画令牌；将 `.kotlin/` 加入忽略。
- 未发现重复的旧 UI 页面；`MainViewModel` 仍是当前唯一的主业务状态协调器，本次未做 ViewModel 拆分或性能优化。
- 最终测试：
  - Debug：60 个，通过 60，失败 0。
  - Release：60 个，通过 60，失败 0。
  - 当前分支完整 Release 连续 5 次：每次 60/60 通过。
  - `DownloadCancellationCleanupTest` 单独运行：当前分支 Release 20/20 通过，`origin/FAKE` Release 20/20 通过。
- 测试数量相对 `464bcf0` 的 62 个变为 60 个：
  - 新增：无。
  - 删除 `SettingsNavigationTest.routeDepthMatchesNavigationLevel`（覆盖已删除的 `SettingsRouteState.depth`）。
  - 删除 `SettingsNavigationTest.transitionDirectionFollowsDepthChanges`（覆盖已删除的 `SettingsTransitionDirection`/`settingsTransitionDirection`）。
- 已构建并交付第 9 步最终 Debug APK（arm64-v8a、armeabi-v7a）。

### 后续设计修订：下载/历史空状态

- `55c47f4 feat: refine download and history empty states`
- 空状态卡片原先未铺满的原因：`AuroraCard`/`AuroraEmptyState` 没有 `fillMaxWidth`，在 `LazyColumn` 的 item 中按内容宽度包裹，没有跟随页面宽度。
- 新增共享空状态卡片：卡片铺满页面宽度、占满剩余高度，底部预留底栏空间；圆形主题色图标底、标题 18sp、说明 14sp、下方胶囊按钮“去首页解析”。
- 下载页“进行中/已完成”改为等宽分段控件；保留数量显示。
- 已完成页“全部/视频/图/GIF/音频”改为四个等宽次级筛选；选中态沿用主题强调色。
- 保存位置卡片改为两行：保存位置 · 原视频助手；视频 Movies · 图片 Pictures · 音频 Music。
- 历史空状态说明改为“解析过的链接会记在这里，点击可重新解析”。
- 空状态按钮通过 AppShell 回调切换到首页；没有改底栏、图标、非空列表和其它页面。
- 本次修改后 Debug/Release 单元测试仍为 60/60 通过；已重新构建并交付 refine Debug APK。

### Cookie fallback 实现与验证

- 调查与首轮本地服务测试：`c963294 test: cover sniffer web cookie downloads`
- 实现提交：`3205271 feat: add cookie fallback for direct and HLS downloads`
- 首次请求保持现状：嗅探下载带 WebView Cookie；首页与 X 原生解析首次不带 Cookie。
- 仅在这些响应后使用设置中的 `cookies.txt` 重试一次：401、403、登录跳转、媒体/HLS/分片返回 HTML。
- 超时、断网、连接异常不触发 fallback。
- 重试 Cookie 按名合并：WebView Cookie 与设置 Cookie 同名时设置 Cookie 覆盖；不同名并集。
- fallback 不写回 WebView；按目标 URL 过滤 domain、path、Secure、过期时间；重定向每一跳重新匹配。
- HLS 播放列表触发 fallback 后，后续分片沿用 fallback；单个分片失败只重试该分片一次。
- 新增 13 个本次实现相关测试；Debug/Release 全量均 80 个、0 失败。
- 单元测试通过注入的 Netscape Cookie 内容验证解析、合并和重试；真实 WebView 与加密 Cookie 文件的组合仍需按真机清单验证。

### Glass UI

- 实现提交：`256d67e feat: add selectable glass effects`
- 设置 → 外观设置新增“玻璃效果”三选一：关 / 毛玻璃 / 液态玻璃，默认液态玻璃；切换立即生效并持久化。
- 底栏使用 Haze 实时模糊，弹窗使用 Android 12+ 系统窗口模糊；卡片使用半透明玻璃质感与高光，避免在滚动内容中嵌套 Haze 源。
- 液态玻璃使用 Android 13 的 RuntimeShader 高光；毛玻璃需要 Android 12；更低版本降级为普通效果；低内存设备使用普通效果。
- 未新增第三方库或升级 Haze；底栏拖动手势逻辑未改。
- Debug/Release 全量测试均为 84 个、0 失败；真实视觉效果按真机清单验证。

### Theme Center

- 实现提交：`e4d6569 feat: add theme center`
- 设置 → 外观新增“主题”页：预设配色、自定义主色/背景色、应用图标颜色、内置启动画面和壁纸。
- 自定义颜色浅色/深色分别保存；卡片色由背景色推算；文字、次要文字和按钮文字自动保证对比度；支持恢复默认。
- 壁纸启用后以壁纸为背景，界面提示背景色暂不生效；叠加深浅色遮罩，玻璃卡片在壁纸下提高不透明度并保持文字清晰。
- 启动画面使用内置图；系统启动页保持中性底色，应用内启动图淡入，图标跟随当前选择。
- 图标只保留 5 个 activity-alias（对应 5 个颜色版），不做“图标 × 启动图”组合；切换启动画面不修改桌面图标。
- 覆盖安装通过 `MY_PACKAGE_REPLACED` 恢复所选图标；启动时重新应用，桌面始终只启用一个图标别名。
- 所有内置图标、启动图和壁纸均为程序自绘或基于现有图标矢量改色；未新增第三方库。
- Debug/Release 全量测试均为 93 个、0 失败；真实覆盖安装、重启和视觉效果按真机清单验证。

### 合并到 FAKE

- 合并提交：`20e18fa Merge branch 'refactor/ui-v3' into FAKE`
- 合并提交：`3d20149 Merge branch 'feature/sniffer-cookie' into FAKE`
- 合并提交：`59a8bdf Merge branch 'feature/glass-ui' into FAKE`
- 合并提交：`88b6584 Merge branch 'feature/theme-center' into FAKE`
- 合并前先将本地 `FAKE` 快进到 `origin/FAKE`（b9d5744），再以 `--no-ff` 合并 `refactor/ui-v3` 与 `feature/sniffer-cookie`。
- 合并后在 `FAKE` 分支运行：Debug 93 个通过 93；Release 93 个通过 93。
- 未打 Tag、未发版、未新增 README 修改。

## 当前已确认的视觉规则

- 浅色：背景 `#EEEBEF`、卡片 `#FBF8FC`、内层块 `#EFECF0`、强调色 `#0673DB`。
- 深色：背景 `#141318`、卡片 `#222126`、内层块 `#2B2A2F`、强调色 `#A8C5FF`。
- 主文字近黑/近白，次要文字灰色；普通图标黑白灰；强调色只用于选中状态和关键按钮；应用图标不变。
- 去掉旧紫色、彩色媒体徽章和渐变装饰；错误/危险状态保留语义红色。
- 字体层级：大标题、分组小标题、正文、次要说明四级。
- 用背景/卡片明度差分层，少用描边、阴影和彩色，圆角/间距统一；页面不写死颜色。
- 底栏：任意位置拖动、选中块中心 1:1 跟手、松手才吸附、系统返回排除仅限底栏、无 ripple、按压只轻微缩放图标、选中块贴合胶囊、表面比页面浅一档、无明显描边。
- 页面切换：无整页横移；渐变与选中块同步；约 250–300ms；背景不闪；大标题不同时叠在一起；快速切换从当前状态继续。

## 剩余步骤

无。第 1–9 步与设计修订已完成并合并到 `FAKE`；不打 Tag、不发版，合并后停止。

## 排队任务（一次只做一个）

任务状态：第 1–5 项均已完成并合并；不开始下一项。

1. **[已完成] v2.3.0 Release 说明**
   - 已按确认稿更新 v2.3.0 Release 正文，中文在前、English 在后。

2. **[已完成] glass-ui**
   - 已实现并合并到 FAKE，合并提交 `59a8bdf`。

3. **[已完成] theme-center**
   - 已实现并合并到 FAKE，合并提交 `88b6584`。

4. **[已完成] douyin-xhs**
   - 已实现并合并到 FAKE，合并提交 `c571728`。
   - 抖音支持 `/slides`、`/note` 图文下载；`images[].video` 有值时按实况处理，但没有真实样本，界面和检查结果标注“未验证”。
   - 小红书支持图片、视频、实况；静帧优先 fileId 无水印原图（bd 主地址、qc 备用原图），不再回退到带水印页图。
   - 小红书实况的静帧已强制使用无水印原图；Motion Photo 内 MP4 仍接受带小红书水印。
   - 实况静帧回归：16 张均未再下载到 1080×608 带水印页图；尺寸为 14 张 1920×1080、1 张 3840×2160、1 张 2560×1440。
   - 设置里可提前填小红书/抖音 Cookie，使用独立加密存储，不写日志、不进入普通设置 JSON。

5. **[已完成] donate（最后）**
   - 已合并到 FAKE，合并提交 `5e053a6`；真机验收已由用户确认通过。
   - 设置页新增“支持 → 支持作者”入口，进入独立全屏赞赏页。
   - assets 中保存用户提供的赞赏码原始 PNG；完整展示，不裁剪、不改色、不压缩、不重绘。
   - “保存到相册”直接写入原始 PNG 字节；MediaStore 文件名 `VideoGrabber-donate-qr.png`。
   - 已适配简体中文、English 和深浅色主题。
   - 未接入支付 SDK、广告、功能解锁或打赏记录。
   - 新增导航测试与 PNG 原字节/相册保存测试；Debug/Release 均 103 项通过。

通用规则：

- 每个任务基于最新 `FAKE` 单独开分支，一次只做一个。
- 有代码改动的任务，完成后给 `.debug` 的 Debug APK 和简单测试清单，然后停下；用户回复“通过”后才合并。
- 打 Tag、发版需要用户另外同意；不改 README。

已完成的 Cookie 基础：`sniffer-cookie`、`cookie-fallback` 已实现并合并；后续平台 Cookie 继续复用现有加密存储、按域名过滤、状态管理，不写日志、不上传、不进入备份。

## 已知问题/待清理

- 抖音实况（`images[].video`）目前无真实样本，UI/检查结果标注“未验证”。
- 小红书实况的静帧已排除带水印页图；Motion Photo 内嵌 MP4 仍接受带小红书水印，未找到稳定无水印 MP4 来源。
- 主标签页当前仍全部保持组合以保留状态；本次按“不做性能优化”未改动组合/内存策略。
- 步骤 2 只建立了模型、设置/历史/完成下载仓库和 AppContainer；解析、下载、更新实现仍在旧包，后续迁移。
- `domain/model` 中的部分标签仍引用 `@StringRes` / `UiText`，最终需把 UI 映射收回 UI 层。
- 底栏拖动起手仍有约 100ms、仅在距离较远时触发的追赶；未进入页面的历史滚动/文本状态保留由“所有主标签页保持组合”实现，最终清理时需重新评估。
- `MainViewModel` 仍是当前唯一主业务状态协调器，未做 ViewModel 拆分/性能优化。
- `DownloadCancellationCleanupTest` 曾有一次 Release 全量运行在 `withTimeout(5_000) { job.cancelAndJoin() }` 超时（`DownloadCancellationCleanupTest.kt:70`），之后当前分支单独 20/20、`origin/FAKE` 单独 20/20、当前分支完整 Release 5 次 × 60/60 均未复现；未改测试、超时、重试或下载取消逻辑，暂记录为偶发超时。
- 未实现功能、未开始步骤均不包含在当前 APK 中。

## 构建与测试方法

环境：ARM64，Android SDK `/opt/android-sdk`，Java 17，Gradle 8.7。AAPT2 是 x86 二进制，必须使用已有 qemu wrapper。

```bash
cd /root/workspace/VideoGrabber
/opt/gradle/gradle-8.7/bin/gradle \
  -Pandroid.aapt2FromMavenOverride=/tmp/aapt2-qemu/aapt2 \
  :app:testDebugUnitTest :app:assembleDebug --no-daemon
```

APK 输出：

- `app/build/outputs/apk/debug/app-arm64-v8a-debug.apk`
- `app/build/outputs/apk/debug/app-armeabi-v7a-debug.apk`

交付前复制到 `/sdcard/Download/DSH-Go/`，并记录 package/version、SHA-256 和测试总数。

## 用户规则摘要

- 中文回复，简洁、结构化。
- 不修改 README（唯一例外：用户明确要求替换免责声明的这一次）；不改包名和签名；不升级依赖；不打 Tag、不发版、不合并 refactor 分支（未要求时）。
- 每步可编译、单独提交；原有测试全过，新逻辑补测试。
- 每个后续任务基于最新 `FAKE` 单独开分支，一次只做一个。
- 有代码改动的任务完成后交付 `.debug` 的 Debug APK 和简单测试清单，然后停下；用户回复“通过”后才合并。
- 打 Tag、发版需要用户另外同意；不改 README。
- 第 1–9 步、sniffer-cookie/cookie-fallback 已完成并合并到 `FAKE`。
- 9 步和最终数据兼容测试必须按用户确认的计划执行。
- 只做已要求的功能，不加入参考视频里的无关功能。
- 抖音/小红书功能开始前必须先做真实链接可行性验证并等确认；先查开源许可证；平台 Cookie 沿用现有加密存储与域名过滤。
- 跑超过 5 分钟的命令，每 5 分钟用一两句大白话报一次：在做什么、有没有新输出；报完继续。
- 连续 10 分钟没有新输出，就查日志和进程；确认卡住就结束并重跑，并说明原因。
- 同一步卡住两次就停下询问。
