VideoGrabber 项目交接文档

«本文件记录项目当前真实状态、已完成工作、待处理事项和 AI 协作规则。

本文件不替代 README 和长期规划。版本、构建、Release 等信息应以 GitHub 实际记录为准。

更新时不得把计划中的工作写成已完成，也不得把未验证的功能写成已验证。

不得在本文档中记录 Token、Cookie、密码、私钥等凭证。»

1. 项目基本信息

- 项目名称：VideoGrabber（原视频助手）
- GitHub 仓库："FAKE-LIE/VideoGrabber"
- 主开发分支："FAKE"
- 应用包名："com.videograbber.app"
- 项目类型：Android 原生媒体解析与下载工具
- 最低 Android 版本：Android 7.0+
- 最新正式 Release："v2.3.7"
- 最新正式版本号："versionName 2.3.7" / "versionCode 19"

重要入口：

- README：https://github.com/FAKE-LIE/VideoGrabber
- 项目长期规划："docs/PROJECT_ROADMAP.md" (./docs/PROJECT_ROADMAP.md)
- 更新日志："docs/CHANGELOG.md" (./docs/CHANGELOG.md)
- 正式版本：https://github.com/FAKE-LIE/VideoGrabber/releases/latest
- 当前开发分支：https://github.com/FAKE-LIE/VideoGrabber/tree/FAKE

2. GitHub 当前状态

以下状态已于 2027-01-02 检查。

FAKE 分支

- 本次 HANDOFF 更新前 FAKE 分支头："8e8a0141f7e7fc659c483a80e81e123496460fe6"
- Commit 信息："Update README with v2.3.7 release details"
- 最新正式发布 Tag："v2.3.7" -> `53787dce80e93ae3ef0807e3ffbfec49e98aab5d`
- 最新发布包含：修复下载页空白区域误触隐藏设置页的问题；性能优化与抖音图文静态提示沿用 v2.3.6。
- README 已在发布后由用户手动更新到 v2.3.7。
- README Blob SHA："b3eddbeb72b17ce502561cfb814128113d13edd6"
- README：https://github.com/FAKE-LIE/VideoGrabber/blob/FAKE/README.md
- "docs/PROJECT_ROADMAP.md" 已存在，内容完整。
- 当前开放 PR 数量：0。
- 本次 HANDOFF 更新提交信息："收尾清理：更新 v2.3.7 元数据与删除历史分支"。

根目录 update-metadata.json

- versionName："2.3.7"，versionCode："19"。
- 中英文发行说明与当前 v2.3.7 Release 正文（已去除预发布措辞）一致。
- Git Blob SHA："c5ff6530689ed5b957a271073a9e30c669a77c98"。
- 当前内容与 Release 附件 update-metadata.json 一致：1,567 bytes，SHA-256 "9dc43cf30945a6254d4415c9df116ea6a8d31068b81286bd7f0fb6465f85f6bd"。

Release metadata 独立核验（已完成）

- v2.3.7 Tag 构建："#128"，Run ID "53282539546"，状态 success；构建产生的初始 Release 为预发布。
- 用户之后将 Release 转为正式版（Latest），并手动更新 Release 说明与 README；Release 附件 "update-metadata.json" 已替换为稳定版本文本，APK 未改动。
- 当前 Release 附件 metadata：1,567 bytes，SHA-256 "9dc43cf30945a6254d4415c9df116ea6a8d31068b81286bd7f0fb6465f85f6bd"；schemaVersion 1、versionCode 19、versionName 2.3.7，中英文发行说明一致。
- 根目录 "update-metadata.json" 与当前 Release 附件 SHA-256 完全一致。
- ARM64 APK SHA-256："d9031f6fba13b44cdeb6cc843c9904d1e04cb3a8988660de0ea485fcad6ec2bf"。
- armeabi-v7a APK SHA-256："c245dd94830e32b3347693d539d92add796169a668feed760799e7c6210164e9"。
- 两个 APK 的摘要均与正式 Release 附件 digest 一致。
- Tag 构建 Job 中 APK 签名证书校验步骤成功。
- 应用内更新逻辑会校验 Release asset 的 size 和 SHA-256，再解析 metadata 字段。
- 上述 metadata 核验已完成，不再列为待完成事项。

正式 Release

- 版本："v2.3.7"
- Release：https://github.com/FAKE-LIE/VideoGrabber/releases/tag/v2.3.7
- 发布时间：2027-01-02
- Release 状态：公开正式版，非预发布；当前 Latest。
- Tag "v2.3.7" 指向 Commit："53787dce80e93ae3ef0807e3ffbfec49e98aab5d"
- Release 附件：
  - "VideoGrabber-v2.3.7-arm64-v8a-zh-CN.apk"
  - "VideoGrabber-v2.3.7-armeabi-v7a-zh-CN.apk"
  - "update-metadata.json"
- 当前核查结论：最新正式版是 v2.3.7；不得移动、覆盖或删除现有 Tag 和 Release。

正式 APK 信息

架构| 文件大小| SHA-256
ARM64-v8a| 67,441,437 字节| "d9031f6fba13b44cdeb6cc843c9904d1e04cb3a8988660de0ea485fcad6ec2bf"
armeabi-v7a| 60,788,303 字节| "c245dd94830e32b3347693d539d92add796169a668feed760799e7c6210164e9"

以上信息与正式 Release 资产及 Tag 构建 Artifact 核验结果一致。

GitHub Actions

最近检查到的运行记录：

Run 编号| Run ID| 对应 Commit 或用途| 状态
#128| "53282539546"| v2.3.7 Tag 构建（初始发布为预发布，后转 Latest）| 成功（success）
#127| "53282531888"| v2.3.7 发布提交普通 push| 失败（failure；Run unit tests exit 1）
#126| "53269761233"| README 更新（v2.3.6 链接与哈希）| 成功（success）
#125| "53269173166"| v2.3.6 正式 Tag 构建| 成功（success）
#124| "53269165101"| v2.3.6 发布提交普通 push| 成功（success）
#123| "53267713809"| 更新 HANDOFF 抖音静态图文合并记录| 成功（success）
#122| "53267639783"| Merge `fix/douyin-animated` into `FAKE`| 成功（success）
#121| "53261297884"| 更新 HANDOFF 性能优化合并记录| 成功（success）
#120| "53260815793"| Merge `perf/batch2` into `FAKE`| 成功（success）

最近一次发布相关运行：

https://github.com/FAKE-LIE/VideoGrabber/actions/runs/53282539546

- #128 是 v2.3.7 的 Tag 构建并生成 Release，状态成功。
- #127 是同一发布提交的普通 push 构建，单元测试失败；与 #128 的 Tag 构建结果不同。
- #125 是 v2.3.6 的 Tag 构建并生成 Release，状态成功。
- 不应把普通 push 构建描述为正式 Release。

3. 已完成检查与后续审查

P0：更新元数据与正式版本一致性（已完成）

- 根目录 "update-metadata.json" 已更新为 versionName 2.3.7 / versionCode 19；Blob SHA "c5ff6530689ed5b957a271073a9e30c669a77c98"。
- 根目录 "update-metadata.json" 与当前 Release 附件一致：1,567 bytes，SHA-256 "9dc43cf30945a6254d4415c9df116ea6a8d31068b81286bd7f0fb6465f85f6bd"，内容为 schemaVersion 1 / versionCode 19 / versionName 2.3.7，中英文发行说明一致。
- v2.3.7 Tag 构建曾生成预发布文案的初始 metadata；用户转为 Latest 并手动更新 Release 说明/README 后，Release 附件 metadata 已替换为稳定版本文本，APK 未改动。
- 双架构 APK 摘要与 Release digest 一致，Tag 构建的签名证书校验步骤成功。
- 最新正式版为 v2.3.7；本次清理不创建新版本，不移动或覆盖现有 Tag 和 Release。

P1：项目健康检查（已完成）

- [x] 核对 README 与实际功能：README 主要功能描述与抽查代码基本一致；这不代表完成了完整代码审计。
- [x] 核对版本号、版本代码和正式 Release：v2.3.7 / versionCode 19，Tag 指向 "53787dce80e93ae3ef0807e3ffbfec49e98aab5d"。
- [x] 验证 "update-metadata.json"：根目录与当前 Release 附件 SHA-256 一致，字段与发行说明一致。
- [x] 核对 Tag 与 Release 对应关系：Tag v2.3.7 对应正式 Release，当前为 Latest。
- [x] 检查最新 Actions 构建结果：见第 2 节，Tag #128 成功；同提交普通 push #127 单元测试失败。
- [x] 检查双架构 APK 和正式签名：ARM64-v8a、armeabi-v7a 摘要与 Release digest 一致，签名证书校验步骤成功。
- [x] 检查未合并 PR 与遗留分支：开放 PR 数量为 0；perf/batch1、test/write-check 已确认无 FAKE 未包含的独有有用改动并删除，其余历史分支保留。
- [x] 检查正式发布资产与更新流程的一致性：应用内更新逻辑先校验 Release asset 的 size 和 SHA-256，再解析 metadata 字段。
- 九个平台 Cookie 配置项已通过源代码抽查确认存在，不代表完成了完整代码审计。
- "FAKE" 分支当前没有启用 Branch Protection（"protected:false"），列为 P3 安全审查事项；未经用户同意不得修改。

健康检查结论：本轮项目健康检查已完成；上述结论基于源码抽查、Release 资产与 Tag 构建核验，不构成完整代码审计。

P2：自动化发布流程审查（尚未开始）

- [ ] 双架构 APK 构建流程。
- [ ] 正式签名与签名一致性检查。
- [ ] 更新元数据自动生成与同步。
- [ ] Release 自动上传。
- [ ] 防止错误提交触发正式发布。
- [ ] 检查失败日志和异常处理。

P3：安全机制审查（尚未开始）

- [ ] Cookie 加密存储与使用边界。
- [ ] GitHub Actions 最小权限。
- [ ] 仓库敏感信息扫描。
- [ ] 分支保护与合并规则（"FAKE" 当前 "protected:false"；不得在未经用户同意时修改）。
- [ ] Release 发布权限与误发布风险。

P2、P3 均保留为后续计划，尚未开始；不得自动执行。

4. 已完成的主要功能

以下内容是项目已经实现并合并到 "FAKE" 的主要功能概况。

基础应用与界面

- Android 原生应用。
- 首页解析、下载、历史、网页嗅探。
- Aurora 设计系统与统一卡片、按钮、弹窗。
- 胶囊式底栏与拖动切换。
- 浅色和深色主题。
- Glass UI 玻璃效果。
- Theme Center 主题中心。
- 自定义颜色、图标、启动画面和壁纸。
- 下载、历史和设置页面统一改版。

下载与数据管理

- 视频、图片、GIF、音频等媒体资源处理。
- 下载任务管理。
- 下载历史和解析历史。
- 下载取消与清理逻辑。
- Cookie fallback。
- WebView Cookie 与设置 Cookie 的合并和使用规则。
- 抖音图文无动态视频时提示“未发现动态视频，仅保存静态图片”；静态 WebP/JPG 不当作实况或动图（合并 `8802142`）。
- 下载页空白区域误触修复：非当前页保留组合与滚动状态，但不再参与点击命中（合并 `9a94d09`，随 v2.3.7 发布）。

性能优化

- 第一批性能优化（`1d94c5e`，`perf: 第一批性能优化 (#7)`）：
  - 日志写入改到单线程后台执行，读取和清空按提交顺序排队。
  - 首屏 Cookie/Token 状态加载移到后台线程，避免 Keystore 解密阻塞启动。
  - 下载进度按 250 ms 节流，状态变化时立即发送。
- 第二批性能优化（`perf/batch2`，合并提交 `79a262e`）：
  - HLS 合并完成后立即删除分片临时文件，减少临时空间占用。
  - 应用外壳的状态订阅过滤下载进度并去重，避免进度变化引发整页重组；下载页继续独立订阅完整状态。
  - 新增封面 LRU 内存缓存（上限 16 MB），解码时按显示需要缩小到最大边 720。
  - 新增 `ShellState.withoutProgress()`。
- 临时补丁脚本 `.github/apply_perf2.py` 和临时 workflow `.github/workflows/apply-perf.yml` 已删除，当前文件树无残留；历史中保留添加与删除提交。当前仅保留 `.github/workflows/build-apk.yml`。
- 两批性能优化已随 v2.3.6 正式版发布；v2.3.7 继续包含。
- v2.3.6、v2.3.7 发布前 Debug/Release 单元测试各 141 项全部通过。
- 本次版本未重新进行完整代码审计/健康检查。

平台 Cookie 管理中心

已实现九个平台的独立 Cookie 配置：

1. YouTube
2. X / Twitter
3. TikTok
4. 抖音
5. 哔哩哔哩
6. Instagram
7. Reddit
8. Vimeo
9. 小红书

主要能力：

- 独立保存、修改和删除。
- 本机加密存储。
- 保存内容不以明文回显。
- Cookie 格式校验。
- 平台之间互相隔离。
- 按官方域名限制 Cookie 使用范围。
- HTTPS 限制和逐跳重定向检查。
- yt-dlp 与对应平台下载链路接入。

抖音与小红书

- 抖音支持图文内容解析和下载。
- 小红书支持图片、视频和实况相关处理。
- 小红书实况静帧优先使用无水印原图。
- Motion Photo 内嵌 MP4 仍可能带有小红书水印。

赞赏功能

- 设置页提供支持作者入口。
- 独立赞赏页面。
- 保存用户提供的原始赞赏码 PNG。
- 保存到相册时保留原始 PNG 字节。
- 支持简体中文、English 和深浅色主题。
- 未接入支付 SDK、广告或功能解锁。

5. 尚未完全验证的功能与已知问题

以下内容必须继续保留为明确的限制，不得在文档或发行说明中误写为完全验证。

抖音实况

- "images[].video" 实况处理路径已经实现。
- 目前缺少真实实况样本。
- UI 和检查结果应标注“未验证”。
- 需要取得真实样本后再进行完整验收。

小红书实况

- 静帧优先使用无水印原图。
- Motion Photo 内嵌 MP4 仍可能带水印。
- 尚未找到稳定可靠的无水印 MP4 来源。

架构与维护

- "MainViewModel" 仍承担主要业务状态协调工作。
- 解析、下载、更新等部分实现仍在旧包结构中。
- 后续可继续推进领域层和 UI 层职责分离。
- 性能优化和 ViewModel 拆分尚未完成。

6. 重要历史与版本记录

版本| 主要内容
v2.3.2| 历史正式稳定版
v2.3.3| 平台 Cookie 主机与重定向安全修复
v2.3.4| 九平台 Cookie 管理中心
v2.3.5| 平台 Cookie 页面名称简化等更新
v2.3.6| 性能优化、抖音图文静态图片提示
v2.3.7| 修复下载页空白区域误触隐藏设置页问题

历史 Tag 和 Release 必须保持可追溯，不得擅自移动、覆盖或删除。

主要功能分支和合并记录可通过 GitHub Commit 历史查询。具体代码实现以仓库当前文件为准，不以本文件中的历史摘要代替代码审查。

7. AI 协作与项目操作规则

所有参与维护的 AI 必须遵守：

1. 默认使用中文。
2. Android 手机操作提供清晰、简单的步骤。
3. 一次只安排一个主要操作步骤。
4. 修改代码或配置文件时，优先提供完整文件替换内容，不要求用户寻找局部代码。
5. 用户完成操作后，先检查 GitHub 实际结果，再安排下一步。
6. 未经用户明确批准，不修改代码、不合并 PR、不发布 Release。
7. 未经用户批准，不创建或移动正式 Tag。
8. 不得擅自覆盖历史正式版本。
9. 不要求用户向 AI 提供 PAT、Token、Cookie 或账号密码。
10. 不得将规划事项写成已完成。
11. 不得将缺少真实样本的功能写成已经完成真机验证。
12. 每完成一个重要阶段，更新本交接文档。
13. 多个 AI 不得同时修改同一个文件。
14. 修改前先检查最新 "FAKE" 分支，避免基于旧提交操作。
15. 代码修改后必须运行对应测试，并检查 GitHub Actions。
16. 正式发布必须经过必要的构建验证和真机验收。

分支开发规则

- 新功能基于最新 "FAKE" 单独建立功能分支。
- 一次只进行一个主要功能任务。
- 代码改动完成后先构建 Debug APK。
- 向用户提供简单测试清单。
- 用户明确回复通过后，才可以安排合并。
- 打 Tag 和发布 Release 必须另行征得用户同意。

8. 后续执行顺序

当前已完成：

1. 元数据根目录修复：已完成（提交 "a50b60496fb17047acb4efd4e8c37e00e9384a10"；Blob SHA "ee1034a7ec8dc664dee70858852c010510fbea4f"）。
2. 最近 GitHub Actions 检查：已完成（#114 "53200893141"、#113 "53199905933"、#112 "53198560253"、#107 "53185181711" 等为成功；#110、#105 为已取消）。
3. 项目健康检查：已完成（结论记录在第 3 节）。
4. 整理检查报告：已完成（健康检查结论与后续事项已记录在本文件中）。
5. `perf/batch2` 合并与第二次性能优化测试：已完成（合并提交 `79a262e`；Debug/Release 各 139 项通过；Actions #120 成功）。
6. 抖音图文无动态视频提示修复：已完成（分支 `fix/douyin-animated`，合并提交 `8802142`；合并后强制重跑 Debug/Release 各 141 项通过；后续随 v2.3.6 发布）。
7. v2.3.6 正式发布：已完成（Tag `v2.3.6`；性能优化与抖音静态图文提示；Debug/Release 各 141 项通过；Actions #125 成功）。
8. v2.3.7 正式发布：已完成（Tag `v2.3.7` -> `53787dc`；修复下载页空白区域误触；Debug/Release 各 141 项通过；Actions #128 成功；用户转为 Latest 并手动更新 Release 说明/README）。
9. 收尾清理：已完成（`release-notes/2.3.7.json` 和根目录 `update-metadata.json` 去除预发布措辞；HANDOFF 更新到 v2.3.7；删除 `perf/batch1`、`test/write-check`）。

下一步：

10. 等待用户提出新任务。

抖音动态视频探测记录（已停止）：

三次探测结果：
1. 公开分享页/SSR 与详情数据探测：`images[0]` 仅静态 WebP，没有 `images[0].video`；顶层 `video` 只是背景音乐 MP3。未找到动态来源。
2. App 内 WebView 视频 CDN 探针：目标壁纸在页面中会动，但“视频”分类没有目标作品；探针捕获的是推荐视频，不能计为目标作品。未找到动态来源。
3. 可见画面元素诊断：最大可见元素为静态 WebP `<img>`，无 `video`、无 CSS/页面动画。未找到动态来源。

结论：未找到动态来源，停止抓取尝试。临时探针和诊断代码已全部删除。

已完成修改：
- 抖音图文拿不到视频时，解析结果提示“未发现动态视频，仅保存静态图片”；
- 静态图保持 `IMAGE_WEBP` / `IMAGE_JPG`，不生成 `motionPhotoVideoUrl`，不标记为实况或动图；
- 测试：新增 2 个用例；Debug/Release 单元测试各 141 项全部通过。

后续计划（尚未开始，不得自动执行）：

- 自动化发布流程审查（P2）。
- 安全机制审查（P3）。
- AI 协作流程完善。

具体目标和长期方向以 "docs/PROJECT_ROADMAP.md" (./docs/PROJECT_ROADMAP.md) 为准。

---

文档维护原则：

本文件只记录已经确认的事实、当前真实状态和明确待办。每次更新时，应优先检查 GitHub 实际分支、Commit、Actions、Tag、Release 和文件内容。

最后更新时间：2027-01-02