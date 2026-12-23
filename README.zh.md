<p align="center">
  <img src="docs/icon.png" width="112" alt="Advanced TTS Remote 应用图标">
</p>

<h1 align="center">Advanced TTS Remote</h1>

<p align="center">
  <b>在电脑上把文档变成有声书——用安卓手机发送、控制和收听</b><br>
  发送文件和文本 · 控制转换 · 收听或下载 · Wi-Fi 和 Tailscale · 11 种语言 · 无需云端
</p>

<p align="center">
  <a href="LICENSE"><img alt="License: Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B-3DDC84">
  <a href="../../releases/latest"><img alt="Version 2.0" src="https://img.shields.io/badge/Version-2.0-success"></a>
  <img alt="Internet: your own PC only" src="https://img.shields.io/badge/Internet-your%20own%20PC%20only-lightgrey">
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.ru.md">Русский</a> ·
  <b>中文</b> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

本应用是 Windows 文本转语音程序 [Advanced TTS](https://github.com/MolNi1993/Advanced-TTS) 的遥控器。电脑在自己的显卡上用 AI 语音模型完成计算；手机负责发送文档、显示进度并播放
完成的 MP3 文件。没有云端，也不需要账户：手机直接与你的电脑通信。

**下载：** APK 在 [Releases 页面](../../releases/latest)。需要 Android 10 或更高版本，以及 Windows 电脑上的 [Advanced TTS 3.0 或更高版本](https://github.com/MolNi1993/Advanced-TTS/releases/latest)。

## 截图

| 扫码配对 | 正在转换 | 从其他应用分享文件 |
|---|---|---|
| ![扫码配对](docs/screenshots/zh/01-pair.png) | ![正在转换](docs/screenshots/zh/02-convert.png) | ![从其他应用分享文件](docs/screenshots/zh/03-share.png) |

| 转换文本 | 音频库 | 设置 |
|---|---|---|
| ![转换文本](docs/screenshots/zh/04-text.png) | ![音频库](docs/screenshots/zh/05-library.png) | ![设置](docs/screenshots/zh/06-settings.png) |

## 功能

- **发送：** 选择文件或从其他应用分享（TXT、PDF、DOC、DOCX、Samsung Notes），也可以输入或粘贴文本
- **控制：** 开始、暂停、继续和取消；以真实文本片段显示进度和剩余时间，通知栏中也能看到
- **随时排队：** 转换期间发送的内容会在其后立即开始；电脑关机时，应用会等待并稍后发送
- **支持 11 种语言朗读：** 自动识别或固定为一种语言，每种语言可单独选择音色（需要 Advanced TTS 4.0 或更高版本）
- **音色与输出：** 更改文本语言、音色、语速、MP3 质量和拆分方式，无需走到电脑前
- **收听：** 直接播放电脑上的 MP3 文件，支持后台播放、记住位置，最高 2 倍速
- **下载：** 把 MP3 文件保存到 `Music/Advanced TTS`，没有连接也能收听
- **应用支持 11 种语言：** 英语、德语、汉语（普通话）、印地语、西班牙语、法语、阿拉伯语、孟加拉语、葡萄牙语、俄语和乌尔都语，首次启动时选择；支持浅色和深色主题

## 连接方式

| 方式 | 适用情况 | 前提 |
|---|---|---|
| Wi-Fi | 手机和电脑在同一网络 | 无 |
| Tailscale | 外出时使用，无需在路由器上开放端口 | 手机和电脑都安装 [Tailscale](https://tailscale.com) 并使用同一账户 |

1. 在电脑的 Advanced TTS 中打开 *工具 → 远程访问（安卓）*，开启远程访问并选择 *显示二维码*。
2. 如果 Windows 防火墙阻止访问，请使用同一窗口中的防火墙按钮放行。
3. 在应用中点击 *扫描二维码*。只需操作一次。

应用会同时检查所有已知地址，优先使用 Wi-Fi，并在网络变化时自动切换。

## 隐私与安全

- 应用只与已配对的电脑通信。没有广告、没有分析、没有第三方服务。
- 连接经过加密（TLS）。应用只接受指纹与二维码一致的证书。
- 二维码中的一次性代码有效期为五分钟，且只能配对一次。每部手机都有自己的访问密钥，可随时在电脑上移除。
- 相机仅用于扫描二维码；也可以粘贴代码。

接口的技术细节（英语）：Advanced TTS 仓库中的 [Remote access](https://github.com/MolNi1993/Advanced-TTS/blob/main/docs/REMOTE-ACCESS.md)。

## 从源代码构建

需要 JDK 17 或更高版本以及 Android SDK（平台 37）。

```
./gradlew :app:assembleGithubRelease
```

没有 `signing/signing.properties` 文件时，APK 不会签名。测试会让整个应用连接 Advanced TTS 的真实服务器（使用模拟语音），需要 Python 3.12
以及其 `requirements.txt` 中的软件包：

```
ADVANCED_TTS_DIR=../Advanced-TTS ./gradlew :app:testGithubDebugUnitTest
```

## 项目结构

```
app/src/main/java/app/advancedttsremote/
  data/      配对、电脑状态、已保存的设置
  net/       加密连接、连接方式选择、传输
  service/   转换期间的通知、音频播放
  ui/        界面（Jetpack Compose）
app/src/main/res/values*/   11 种语言的文本
app/src/test/               针对真实服务器的测试
tests/device_test.py        在设备或模拟器上测试成品 APK
```

## 许可证

[Apache 许可证 2.0](LICENSE)。所用的库列在 [`THIRD_PARTY_LICENSES.md`](THIRD_PARTY_LICENSES.md) 中，均采用相同的许可证。

## 已知限制

- 电脑必须开机并运行 Advanced TTS；应用无法唤醒电脑。
- 手机或电脑上的其他 VPN 可能会阻止连接。安卓同一时间只允许一个 VPN 处于活动状态。
- 如果电脑上使用的是 Advanced TTS 3，则只能朗读德语和英语。
