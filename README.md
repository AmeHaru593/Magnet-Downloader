# Magnet Downloader（磁力下载器）

Magnet Downloader 是一个磁力链接下载工具。

**仅用于下载你有权下载的内容。**

当前版本无需登录，无强制广告。

## 项目状态

当前处于**维护模式**：核心功能稳定后不承诺频繁更新，欢迎提交 Issue、PR 或申请成为 co-maintainer。

## 功能

- 粘贴或从浏览器接收磁力链接
- 后台下载（前台服务保活）
- 断点续传（以当前实现为准）
- 进度与实时速度显示
- 多语言（English / 简体中文 / 繁體中文 / 日本語 / 한국어）
- 开源可构建

## 下载

请仅从 [GitHub Releases](https://github.com/AmeHaru593/Magnet-Downloader/releases) 下载 APK。

-- APK 文件名：`app-arm64-v8a-debug.apk`（64 位手机推荐）、`app-armeabi-v7a-debug.apk`（32 位旧手机）
  （如后续改为 Release 包，请以 Releases 页面实际上传的文件名为准）
- SHA-256：待正式发布 APK 上传后填写
- 签名指纹：目前为 GitHub Actions 构建的 debug 测试包，正式 Release 版将使用固定签名并补充 SHA-256 指纹
- 支持 Android 版本：Android 8.0 及以上（`minSdk = 26`，`targetSdk = 34`）

## 权限说明

- **网络**：连接 DHT、tracker 与对等节点以下载数据。
- **通知**：显示下载进度与状态提示。
- **前台服务**：在应用退到后台时维持下载任务运行。
- **存储 / 媒体**：保存用户下载的文件。

本应用**不后台读取剪贴板、不内置资源站、不内置盗版索引**。

## 隐私

请参阅 [PRIVACY.md](PRIVACY.md)。

## 免责声明

本项目不提供、不托管、不推荐任何受版权保护的内容。用户应自行确保下载内容合法，并遵守当地法律法规。

## 构建

    # 本地构建命令（需配置 JDK 17 与 Android SDK）
    [待填写: 完整本地构建命令，例如 gradle :app:assembleDebug]

项目也可通过仓库内的 GitHub Actions 工作流自动构建。

## 致谢

请参阅 [CREDITS.md](CREDITS.md) 与 [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)。

## Support

当前不接受捐赠，后续可能支持维护。捐赠仅用于支持开发与维护，不代表购买服务或豁免任何法律责任。

## License

本仓库沿用现有 `LICENSE` 文件（不在此自动更改或替换）。请以仓库根目录的 `LICENSE` 全文为准。

- 许可证类型：`[待核实：请确认仓库现有 LICENSE 全文，此前记录为 MIT]`
- 版权人 / 年份：`[待填写]`
