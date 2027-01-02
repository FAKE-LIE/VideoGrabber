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
- 最新正式 Release："v2.3.5"
- 最新正式版本号："versionName 2.3.5" / "versionCode 17"

重要入口：

- README：https://github.com/FAKE-LIE/VideoGrabber
- 项目长期规划："docs/PROJECT_ROADMAP.md" (./docs/PROJECT_ROADMAP.md)
- 更新日志："docs/CHANGELOG.md" (./docs/CHANGELOG.md)
- 正式版本：https://github.com/FAKE-LIE/VideoGrabber/releases/latest
- 当前开发分支：https://github.com/FAKE-LIE/VideoGrabber/tree/FAKE

2. GitHub 当前状态

以下状态已于 2027-01-02 检查。

FAKE 分支

- 本次 HANDOFF 更新前 FAKE 分支头："8802142935dca718e6867bd0ec16b9fc5cb4c89f"
- Commit 信息："Merge branch 'fix/douyin-animated' into FAKE"
- 合并提交："8802142935dca718e6867bd0ec16b9fc5cb4c89f"（父提交 `3924396` 与 `c87f75a`）
- 本次合并包含：抖音图文无动态视频时提示“未发现动态视频，仅保存静态图片”；静态图不当作实况或动图。临时探针和诊断代码已从最终文件树删除。
- README 修复 Commit："6e7be6645cd057902777d37d1e84be33054e9d8e"（仅新增 1 行关闭围栏，未删除内容；第 180 行开启 bash，第 185 行关闭；第 195 行免责声明、第 207 行开源协议在代码块外）。
- README Blob SHA："5e0d0e78e3285adfc15c50473aa9601694210383"
- README：https://github.com/FAKE-LIE/VideoGrabber/blob/FAKE/README.md
- 本次 `fix/douyin-animated` 合并未修改 README。
- "docs/PROJECT_ROADMAP.md" 已存在，内容完整。
- README 已包含项目长期规划入口。
- 当前开放 PR 数量：0。
- 本次 HANDOFF 更新提交信息："更新 HANDOFF 抖音静态图文修复合并记录"。

根目录 update-metadata.json

- versionName："2.3.5"，versionCode："17"。
- 中英文发行说明与 "release-notes/2.3.5.json" 一致。
- Git Blob SHA："ee1034a7ec8dc664dee70858852c010510fbea4f"。
- 修复提交："a50b60496fb17047acb4efd4e8c37e00e9384a10"（"更新 update-metadata.json"）。

Release metadata 独立核验（已完成）

- 正式 Tag 构建："#107"，Run ID "53185181711"，状态 success。
- Tag 构建 Artifact 中的 "update-metadata.json" 与正式 Release 附件大小均为 1821 bytes。
- 两者 SHA-256 完全一致："7fec4eb3388296c5a3bfc7962c8fa3036c02e58bd7f9f857630f9f925f5848ad"。
- metadata 内容为 schemaVersion 1、versionCode 17、versionName 2.3.5，中英文发行说明一致。
- ARM64 APK SHA-256："fc39e6a9a384daae90279f5e324568c978126771ed288a1ed6e0eb354d0c23c6"。
- armeabi-v7a APK SHA-256："2bf810224a3d2f5bee3bef3d422cd4ca0b16c31685f8b0a97f56f60aeff7cd54"。
- 两个 APK 的摘要均与正式 Release 附件 digest 一致。
- Tag 构建 Job 中 APK 签名证书校验步骤成功。
- 应用内更新逻辑会校验 Release asset 的 size 和 SHA-256，再解析 metadata 字段。
- 上述 metadata 核验已完成，不再列为待完成事项。

正式 Release

- 版本："v2.3.5"
- Release：https://github.com/FAKE-LIE/VideoGrabber/releases/tag/v2.3.5
- 发布时间：2027-01-01
- Release 状态：公开正式版，非预发布。
- Tag "v2.3.5" 指向 Commit："931943d47a2133a0dedd05711f77451b42e47204"
- Release 附件：
  - "VideoGrabber-v2.3.5-arm64-v8a-zh-CN.apk"
  - "VideoGrabber-v2.3.5-armeabi-v7a-zh-CN.apk"
  - "update-metadata.json"
- 当前核查结论：最新正式版仍是 v2.3.5；不能创建新版本，也不能移动、覆盖或删除现有 Tag 和 Release。

正式 APK 信息

架构| 文件大小| SHA-256
ARM64-v8a| 67,435,645 字节| "fc39e6a9a384daae90279f5e324568c978126771ed288a1ed6e0eb354d0c23c6"
armeabi-v7a| 60,782,511 字节| "2bf810224a3d2f5bee3bef3d422cd4ca0b16c31685f8b0a97f56f60aeff7cd54"

以上信息与正式 Release 资产及 Tag 构建 Artifact 核验结果一致。

GitHub Actions

最近检查到的运行记录：

Run 编号| Run ID| 对应 Commit 或用途| 状态
#120| "53260815793"| 合并 perf/batch2 的普通 push| 成功（success）
#119| "53254463843"| perf/batch2 的 PR 检查| 成功（success）
#118| "53254034172"| "1d94c5e" 普通 push| 成功（success）
#114| "53200893141"| README 修复后的普通 push| 成功（success）
#113| "53199905933"| 之前 HANDOFF 更新后的普通 push| 成功（success）
#112| "53198560253"| metadata 修复后的普通 push| 成功（success）
#107| "53185181711"| v2.3.5 正式 Tag 构建| 成功（success）
#111| "53198238543"| "4f3ec8e" 普通 push| 成功（success）
#110| "53197968732"| "7b295c4" 普通 push| 已取消（cancelled）
#109| "53197729539"| "a695599" 普通 push| 成功（success）
#108| "53192798312"| "a61e0d1" 普通 push| 成功（success）
#106| "53184926873"| "931943d" 普通 push| 成功（success）
#105| "53183859737"| "d5c79e2" 普通 push| 已取消（cancelled）

最新运行记录：

https://github.com/FAKE-LIE/VideoGrabber/actions/runs/53260815793

- #120 是合并 `perf/batch2` 后的普通 push 构建，不是正式 Release。
- #114 是 README 修复后的普通 push 构建，也不是正式 Release。
- #107 是 v2.3.5 的正式 Tag 构建；#106 是普通 push 构建，二者必须区分。
- #110、#105 是已取消的历史运行，不是正在运行的状态。
- 不应把普通 push 构建描述为正式 Release。

3. 已完成检查与后续审查

P0：更新元数据与正式版本一致性（已完成）

- 根目录 "update-metadata.json" 已修复为 versionName 2.3.5 / versionCode 17；Blob SHA "ee1034a7ec8dc664dee70858852c010510fbea4f"。
- 修复提交："a50b60496fb17047acb4efd4e8c37e00e9384a10"。
- Release 附件与 Tag 构建 Artifact 中的 "update-metadata.json" 已独立核验：大小 1821 bytes，SHA-256 "7fec4eb3388296c5a3bfc7962c8fa3036c02e58bd7f9f857630f9f925f5848ad"，内容为 schemaVersion 1 / versionCode 17 / versionName 2.3.5，中英文发行说明一致。
- 双架构 APK 摘要与 Release digest 一致，Tag 构建的签名证书校验步骤成功。
- 最新正式版仍为 v2.3.5；本次不创建新版本、不移动或覆盖现有 Tag 和 Release。

P1：项目健康检查（已完成）

- [x] 核对 README 与实际功能：README 主要功能描述与抽查代码基本一致；这不代表完成了完整代码审计。
- [x] 核对版本号、版本代码和正式 Release：v2.3.5 / versionCode 17，Tag 指向 "931943d47a2133a0dedd05711f77451b42e47204"。
- [x] 完整验证 "update-metadata.json"：Tag 构建 Artifact 与正式 Release 附件大小和 SHA-256 一致，字段与发行说明一致。
- [x] 核对 Tag 与 Release 对应关系：Tag 对应正式 Release，构建成功。
- [x] 检查最新 Actions 构建结果：见第 2 节，成功与取消状态已区分。
- [x] 检查双架构 APK 和正式签名：ARM64-v8a、armeabi-v7a 摘要与 Release digest 一致，签名证书校验步骤成功。
- [x] 检查未合并 PR 与遗留分支：开放 PR 数量为 0；15 个历史分支均没有 "FAKE" 尚未包含的独有提交。不得因此擅自删除历史分支。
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
- 合并后强制重跑 Debug、Release 全量测试：各 139 项通过，0 失败。
- GitHub Actions #120（合并后普通 push）成功；#107 仍是 v2.3.5 正式 Tag 构建。
- 本次性能优化仅合并到 `FAKE`，未打 Tag、未发布 Release、未修改 README。
- 本次仅重跑自动化测试，未重新进行完整代码审计/健康检查。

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
6. 抖音图文无动态视频提示修复：已完成（分支 `fix/douyin-animated`，合并提交 `8802142`；合并后强制重跑 Debug/Release 各 141 项通过；未打 Tag、未发版、未修改 README）。

下一步：

7. 等待用户提出新任务。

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