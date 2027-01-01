# 第三方开源组件声明（Third-Party Notices）

**原视频助手（VideoGrabber）v2.3.3** 集成了以下开源组件，整体以 **GNU General Public License v3.0（GPL-3.0）** 协议开源发布（见根目录 [LICENSE](./LICENSE)）。

| 组件 | 版本 | 开源协议 | 用途说明 |
| --- | --- | --- | --- |
| [youtubedl-android](https://github.com/yausername/youtubedl-android) (`library` / `ffmpeg`) | 0.18.1 | GPL-3.0 | 在 Android 端本地运行 `yt-dlp` 与 `FFmpeg`（含 CPython 与 QuickJS 运行时） |
| [yt-dlp](https://github.com/yt-dlp/yt-dlp) | 内嵌稳定版（支持应用内在线更新） | The Unlicense | 主流平台公开、非 DRM 音视频解析与下载 |
| [FFmpeg](https://ffmpeg.org/) | 随 `youtubedl-android:ffmpeg` 分发 | GPL-3.0-or-later | 本地音视频合并、音频提取及 X 动图 MP4 → 真 `.gif` 转换 |
| [OkHttp](https://square.github.io/okhttp/) | 4.12.0 | Apache-2.0 | 原生 HTTP/HTTPS 网络请求与直链/M3U8 下载 |
| [Kotlin Coroutines](https://github.com/Kotlin/kotlinx.coroutines) | 1.9.0 | Apache-2.0 | 异步并发与 M3U8 分片限流 |
| [Haze](https://github.com/chrisbanes/haze) | 1.1.0 | Apache-2.0 | 悬浮底部导航的真实背景模糊 |
| [AndroidX Core](https://developer.android.com/jetpack/androidx/releases/core) | core-ktx 1.15.0 | Apache-2.0 | 核心 Android 兼容与系统能力封装 |
| [AndroidX Lifecycle](https://developer.android.com/jetpack/androidx/releases/lifecycle) | 2.8.7 | Apache-2.0 | Activity/ViewModel 生命周期与 Compose 集成 |
| [AndroidX Activity](https://developer.android.com/jetpack/androidx/releases/activity) | activity-compose 1.9.3 | Apache-2.0 | Compose Activity 集成 |
| AndroidX / Jetpack Compose / Material 3 | BOM 2024.12.01 | Apache-2.0 | 原生安卓 UI 框架 |

## 源码获取说明

本仓库包含 `VideoGrabber` 完整源代码与构建脚本，所有第三方依赖均通过公开 Maven 仓库（`google()` / `mavenCentral`）解析，完整对应源码可分别从上述上游开源仓库获取。

> 说明：自 v2.0.0 起因集成 GPL-3.0 的 `youtubedl-android` 与 `FFmpeg`，项目协议由 MIT（v1.0.0）变更为 GPL-3.0。v1.0.0 历史版本仍保留其原有的 MIT 声明记录于 Git 标签 `v1.0.0`。
