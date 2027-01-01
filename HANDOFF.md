# VideoGrabber 重构交接

> 本文件不替代 README。每完成一个步骤后更新本文件。
> 不写入密钥、Token、Cookie 或其它凭证。

## 当前状态

- 仓库：`/root/workspace/VideoGrabber`
- 当前分支：`FAKE`
- 合并来源：`refactor/ui-v3`
- 合并提交：`20e18fa Merge branch 'refactor/ui-v3' into FAKE`
- 远端分支：`origin/FAKE`
- 分支基线：`b9d5744`（PR #5 `feature/new-look` 合并后，未打 Tag、未发版）
- 当前代码提交：`20e18fa Merge branch 'refactor/ui-v3' into FAKE`
- 当前进度：**步骤 1–9 与设计修订已完成，并已合并到 FAKE**
- 已按用户要求合并到 `FAKE`；未创建 PR、未打 Tag、未发版；本步未改 README，README 保留此前用户要求的免责声明更新。
- 当前全量单元测试：Debug 60 个、Release 60 个，全部通过，0 失败。
- 最终已交付 APK：
  - `VideoGrabber-v2.3.1-ui-v3-step9-refine-debug-arm64-v8a.apk`
    - SHA-256：`d6c0f86780c0bc2c2e93b37ae2425cc4a7cae38e23911373e1fbda0b192314cd`
  - `VideoGrabber-v2.3.1-ui-v3-step9-refine-debug-armeabi-v7a.apk`
    - SHA-256：`4c51bb5a5c6680f6d720e79f97d1ad95c049ee101fd334dc846711fadbf4b309`
- 最终测试清单：`/sdcard/Download/DSH-Go/VideoGrabber-v2.3.1-ui-v3-step9-refine-测试清单.md`
- 包名：`com.videograbber.app.debug`；版本：2.3.1 / 13。

## 已完成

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

### 合并到 FAKE

- 合并提交：`20e18fa Merge branch 'refactor/ui-v3' into FAKE`
- 合并前先将本地 `FAKE` 快进到 `origin/FAKE`（b9d5744），再以 `--no-ff` 合并 `refactor/ui-v3`。
- 合并后在 `FAKE` 分支运行：Debug 60 个通过 60；Release 60 个通过 60。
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

## 排队任务（现在不做）

按用户要求排在队列最后，开始前先停下做可行性验证并等确认：

### 第 5–9 步完成后先做：v2.3.0 Release 页面说明

- 先读现有 v2.3.0 说明，再对照 `v2.2.0..v2.3.0` 提交和 CHANGELOG，列出漏写内容。
- 只写 v2.3.0 APK 中实际包含的功能，不写 2.3.1 或界面重构改动。
- 用中文（附英文对照）写新增、改进、修复、该下载哪个 APK、能否覆盖安装；未验证内容不写。
- 先把完整草稿发给用户，确认后再更新说明页面。
- 只改说明文字，不动 Tag、APK 附件和发布状态，不新发版，不改 README。

本轮明确顺序：`glass-ui` → `feature/theme-center` → `feature/douyin-xhs`（最后）。

### glass-ui（主题中心之前）

- 保留现有 Haze 入口，后续替换底栏/玻璃材质；具体范围待轮到前确认。

### feature/theme-center（glass-ui 之后、douyin-xhs 之前）

按参考视频做主题页，不做“主题包与创意工坊”：

- 明暗三张预览卡；预设配色、自定义颜色、跟随壁纸（Android 12+）。
- 功能图标三种风格；桌面图标四款切换。
- 图片快捷方式。
- 启动画面：默认/自定义图片、动图、视频，可预览、轻点跳过。
- 壁纸：默认/自定义图片、视频，循环且静音。
- 大小限制参照视频；系统不支持的功能要提示。

补充约束：

- 已排队的 `feature/splash` 并入本任务的启动画面部分。
- 视频里的图标和素材不照搬，用本应用图标做变体。
- 轮到时先给方案和图标草图，确认后再写代码。

### feature/douyin-xhs（最后）

- 抖音：下载图集里的动图。
- 小红书：下载视频、图片、动图；支持分享文本和短链接。
- 多图作品可预览、单选和批量下载；动图默认 MP4，可选转 GIF。
- 优先获取平台提供的无水印源文件：
  - 抖音动图、小红书图片/视频/动图分别说明能否拿到无水印版；
  - 拿不到的如实说明并在下载前标注，不裁剪、不涂抹。
- 只处理公开内容，不绕过付费或私密限制；需要 Cookie 时沿用现有加密存储。
- 轮到时先用真实链接做可行性验证，说明哪些能拿到、是否需要 Cookie、是否有水印，等用户确认再写代码。
- 参考开源项目前先核对许可证（XHS-Downloader 一类常见为 GPL），不要直接搬代码。

### 与 Cookie 相关的重叠需求

已排队的 `sniffer-cookie`、`cookie-fallback` 与 `feature/douyin-xhs` 的“平台 Cookie”存在重叠；实现时共用同一套 Cookie 基础能力：

- 所有平台共用加密存储、状态展示、测试、更新、删除入口；只发送到对应平台域名；
- 不写日志、不上传、不进入备份；
- 需要 Cookie 的解析入口在解析前提示，可直接跳到对应平台设置；
- Cookie 失效时明确提示重新填写。

具体 Cookie 状态（无需/建议/必须/已保存）必须等真实链接验证后再按平台标注，不能猜。

## 已知问题/待清理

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
- 修改期间每完成一步提交并推送到 `origin/refactor/ui-v3`；本次已按用户明确指令合并到 `FAKE`。
- 第 1–9 步已完成并合并到 `FAKE`；不打 Tag、不发版，合并后停止。
- 9 步和最终数据兼容测试必须按用户确认的计划执行。
- 只做已要求的功能，不加入参考视频里的无关功能。
- “平台 Cookie”与抖音/小红书功能开始前必须先做真实链接可行性验证并等确认；先查许可证。
