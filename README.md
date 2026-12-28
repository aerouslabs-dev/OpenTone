<div align="center">

<img src="https://github.com/user-attachments/assets/ff4b18d6-c9a4-4aba-b78e-c7ed3f42a7f7" width="100%" alt="OpenTone brand identity and logo system" />

# OpenTone

**A privacy-first, local-intelligence Android music player engineered by Aerous Labs.**

[![Version](https://img.shields.io/badge/version-7.1.1%20(Gen%207)-FF6F61?style=flat-square)](#release--build-info)
[![Android](https://img.shields.io/badge/Android-29%20%E2%86%92%2036-0F0F11?style=flat-square)](#building)
[![License](https://img.shields.io/badge/license-GPL--3.0-22D3EE?style=flat-square)](LICENSE)

*Made by Aerous Labs · Maintained by Aerous Labs*

</div>

## Overview

OpenTone (`com.aerouslabs.opentone`) is an Android music player built around a Media3 float-PCM audio engine, parametric/5-band DSP equalisation, bit-perfect USB DAC routing, local MediaStore scanning, YouTube Music catalogue integration, and a Material 3 Jetpack Compose UI.

<p align="center">
  <img src="https://github.com/user-attachments/assets/cb77528a-48fb-4977-b9a2-e2526ceff3c6" width="640" alt="OpenTone v7.0 Pure Audio Redesign showcase" />
</p>

## Key Highlights (v7.1.1)

- **Audio & Playback:** Media3 float-PCM pipeline, `PrecisionAudioSink`, `EqualiserProcessor`, Automix, offline downloads, and local/online source routing.
- **Sharing & Story Studio:** 7 share card templates with `Palette` accent extraction, custom square photo crop, ZXing QR plaques, `Send link` / `Send card` actions, and a `9:16` Story Studio with Instagram `ADD_TO_STORY` handoff (`1497217462591046`).
- **Seasonal & Community:** OpenTone Wrapped (Dec 5 – Jan 10, unlocked at 10+ distinct songs × 30s+), New Year popup (Jan 1 – Jan 10), shareable album links (up to 25 online songs), and GitHub Issues-backed community albums.
- **App Links & Fallback:** Cloudflare Worker primary host with GitHub Pages fallback (`aerouslabs-dev.github.io`) and dual-host `assetlinks.json` support.

<details>
<summary>Splash & Motion Preview</summary>
<br>
<p align="center">
  <img src="https://github.com/user-attachments/assets/9931c4d1-30b3-44f4-b55a-47d79f959804" width="360" alt="OpenTone splash screen preview" />
</p>
</details>

## Architecture

| Module | Responsibility |
| --- | --- |
| `app` | Hilt DI root, navigation, ViewModels, and Material 3 Compose UI |
| `player` | `MediaLibraryService`, Media3 playback engine, `PrecisionAudioSink`, `EqualiserProcessor`, Automix, downloads |
| `core:model` | Domain models, `MusicSource`, EQ math & presets |
| `core:data` | Room 3 database (`opentone.db`), DataStore preferences (`opentone_settings`, `opentone_equaliser`, `opentone_account`), `SourceManager` |
| `core:designsystem` | `ThemeTokens` (Light & Dark Material 3 palettes), typography, shapes |
| `core:lyrics` | Multi-provider timed lyrics chain and cache |
| `core:transfer` | M3U, CSV, Spotify/Apple link import, and `OpenToneFile` backup format |
| `ytmusic` | YouTube Music client & fail-soft parser |
| `sources:*` | YouTube, local MediaStore, addon protocol, Apple & community artwork |

## Building

Requires **JDK 17+** and **Android SDK** (`compileSdk = 37`, `minSdk = 29`, `targetSdk = 36`).

```sh
./gradlew :ytmusic:test :core:model:test :player:testDebugUnitTest
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

Release & Build Info
Package: com.aerouslabs.opentone (side-by-side debug suffix: .debug)

Version: 7.1.1 (versionCode 5001013, Generation 7, Stable)

Signing: v1 + v2 + v3 enabled; keep *.jks, keystore.properties, and local.properties out of Git.

## Credits & Attribution

<p align="center">
  <img src="https://github.com/user-attachments/assets/13bf7dc1-a30a-465e-a0b8-a5f32ac11ab0" width="720" alt="The Minds Behind the OpenTone App" />
</p>

- **Made by Aerous Labs** · **Maintained by Aerous Labs**


- Licensed under [GPL-3.0](LICENSE). Third-party attributions are documented in [`third_party/NOTICES.md`](third_party/NOTICES.md).
Licensed under GPL-3.0. Third-party attributions are documented in third_party/NOTICES.md.
