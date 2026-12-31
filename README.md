VideoGrabber 2.1.2 已完成全部真机验收，现批准正式发布。

项目：

- 仓库：https://github.com/FAKE-LIE/VideoGrabber
- 分支：FAKE
- 发布 Commit：d7ee2808fe925a486baaf31c5f94598b5273d816
- 版本：2.1.2
- Version Code：10

一、发布前核对

1. 确认远程 FAKE HEAD 为指定 Commit。
2. 确认工作区干净。
3. 确认 v2.1.2 Tag 和 Release 尚不存在。
4. 核对两个 APK 的版本、签名和 SHA-256。

二、创建正式发布

1. 在指定 Commit 上创建 Tag：v2.1.2。
2. 推送 Tag 到 GitHub。
3. 创建 GitHub Release。
4. 标题：VideoGrabber 2.1.2。
5. 上传以下两个正式签名 APK：

64 位：
app-arm64-v8a-release.apk

SHA-256：
dc064c282447f2d2f4bc25c780837c94ebd66e8653b95441f39a1dcf9182a070

32 位：
app-armeabi-v7a-release.apk

SHA-256：
5c9398eb61ca533a63a3df78ca898a1f6de61c108b03a5802bb85d8d78b1658f

三、Release 更新说明

- 升级版本至 2.1.2。
- Version Code 更新为 10。
- 保留原有正式签名证书。
- 完成视频解析、下载、播放及取消功能测试。
- 完成 Cookie 同步测试。
- 完成运行日志查看、复制、分享、清空测试。
- 64 位正式 APK 已完成真机覆盖安装验收。

四、安全要求

- 保留旧版 v2.1.1 Tag 和 Release。
- 不修改 FAKE 分支历史。
- 不强制推送。
- 不上传密钥、密码、Cookie。
- 不修改源码或重新构建 APK。
- 如遇异常立即停止并汇报。

五、完成反馈
提供：

1. GitHub Release 页面链接。
2. Tag 对应 Commit。
3. 两个 APK 上传状态。
4. 文件大小及 SHA-256。
5. 最终发布状态。

只有全部核验通过，才报告正式发布完成。