<p align="center">
  <img src="docs/icon.png" width="112" alt="Advanced TTS Remote app icon">
</p>

<h1 align="center">Advanced TTS Remote</h1>

<p align="center">
  <b>Turn documents into audiobooks on your PC – sent, controlled and heard from your Android phone</b><br>
  send files and text · control the conversion · listen or download · Wi-Fi and Tailscale · 11 languages · no cloud
</p>

<p align="center">
  <a href="LICENSE"><img alt="License: Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B-3DDC84">
  <a href="../../releases/latest"><img alt="Version 2.0" src="https://img.shields.io/badge/Version-2.0-success"></a>
  <img alt="Internet: your own PC only" src="https://img.shields.io/badge/Internet-your%20own%20PC%20only-lightgrey">
</p>

<p align="center">
  <b>English</b> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

This app is the remote control for [Advanced TTS](https://github.com/MolNi1993/Advanced-TTS), the text-to-speech program for Windows. The PC does the work with an AI voice
model on its own graphics card; the phone sends the documents, shows the progress and plays the finished MP3 files. There is no
cloud and no account: the phone talks to your PC directly.

**Download:** the APK is on the [Releases page](../../releases/latest). Requires Android 10 or later and [Advanced TTS 3.0 or later](https://github.com/MolNi1993/Advanced-TTS/releases/latest) on a Windows PC.

## Screenshots

| Pairing by QR code | Conversion in progress | Sharing a file from another app |
|---|---|---|
| ![Pairing by QR code](docs/screenshots/en/01-pair.png) | ![Conversion in progress](docs/screenshots/en/02-convert.png) | ![Sharing a file from another app](docs/screenshots/en/03-share.png) |

| Converting text | Library | Settings |
|---|---|---|
| ![Converting text](docs/screenshots/en/04-text.png) | ![Library](docs/screenshots/en/05-library.png) | ![Settings](docs/screenshots/en/06-settings.png) |

## Features

- **Send:** pick files or share them from any other app (TXT, PDF, DOC, DOCX, Samsung Notes), or type and paste text
- **Control:** start, pause, resume and cancel; progress in real text segments and remaining time, also as a notification
- **Queue on the go:** anything sent while the PC is busy starts right afterwards; if the PC is off, the app waits and sends later
- **Read aloud in 11 languages:** detected automatically or set to one language, with a separate voice for each (from Advanced TTS 4.0)
- **Voice and output:** text language, voices, speed, MP3 quality and splitting, without walking to the PC
- **Listen:** stream MP3 files straight from the PC, in the background, with remembered position and up to double speed
- **Download:** save MP3 files to `Music/Advanced TTS` and hear them without a connection
- **App in 11 languages:** English, German, Mandarin Chinese, Hindi, Spanish, French, Arabic, Bengali, Portuguese, Russian and Urdu, chosen on
  first start; light and dark theme

## Connecting

| Route | When | Requirement |
|---|---|---|
| Wi-Fi | phone and PC in the same network | none |
| Tailscale | on the go, without opening a port in the router | [Tailscale](https://tailscale.com) on phone and PC, same account |

1. On the PC in Advanced TTS, open *Tools → Remote access (Android)*, turn on remote access and choose *Show QR code*.
2. If Windows Firewall blocks access, use the button *Allow through Windows Firewall* in the same window.
3. In the app, tap *Scan QR code*. This is needed only once.

The app checks all known addresses at the same time, prefers Wi-Fi and switches by itself when the network changes.

## Privacy and security

- The app contacts only the PC you paired. No advertising, no analytics, no third-party services.
- The connection is encrypted (TLS). The app accepts only the certificate whose fingerprint was in the QR code.
- The one-time code in the QR code is valid for five minutes and one pairing. Each phone gets its own access key, which can be
  removed on the PC at any time.
- The camera is used only for scanning the QR code; pasting the code works too.

Technical details of the interface: [Remote access](https://github.com/MolNi1993/Advanced-TTS/blob/main/docs/REMOTE-ACCESS.md) in the Advanced TTS repository.

## Building from source

Requires JDK 17 or later and the Android SDK (platform 37).

```
./gradlew :app:assembleGithubRelease
```

Without a `signing/signing.properties` file the APK stays unsigned. The tests run the whole app against the real server of Advanced
TTS with a speech dummy; they need Python 3.12 with the packages from its `requirements.txt`:

```
ADVANCED_TTS_DIR=../Advanced-TTS ./gradlew :app:testGithubDebugUnitTest
```

## Project structure

```
app/src/main/java/app/advancedttsremote/
  data/      pairing, state of the PC, stored settings
  net/       encrypted connection, choice of route, transfers
  service/   notification during a conversion, audio playback
  ui/        user interface (Jetpack Compose)
app/src/main/res/values*/   texts in 11 languages
app/src/test/               tests against the real server
tests/device_test.py        test of the finished APK on a device or emulator
```

## License

[Apache License 2.0](LICENSE). The libraries used are listed in [`THIRD_PARTY_LICENSES.md`](THIRD_PARTY_LICENSES.md); all of them are under
the same license.

## Known limitations

- The PC has to be switched on and Advanced TTS has to be running; the app cannot wake it up.
- Another VPN on phone or PC can block the connection. Android allows only one active VPN at a time.
- With Advanced TTS 3 on the PC, speech output is limited to German and English.
