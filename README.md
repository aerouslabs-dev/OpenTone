<div align="center">

<img src="https://github.com/user-attachments/assets/ff4b18d6-c9a4-4aba-b78e-c7ed3f42a7f7" width="100%" alt="OpenTone brand identity and logo system" />

# OpenTone

**An Open Audio Experience for Android by Aerous Labs.**

[![Version](https://img.shields.io/badge/version-7.1.1%20(Gen%207)-FF6F61?style=flat-square)](#release--build-info)
[![Android](https://img.shields.io/badge/Android-29%20%E2%86%92%2036-0F0F11?style=flat-square)](#building)
[![License](https://img.shields.io/badge/license-GPL--3.0-22D3EE?style=flat-square)](LICENSE)

*Maintained &amp; made by Aerous Labs · Developed by Ahnaf Islam Rafi*

</div>

## Overview

OpenTone (`com.aerouslabs.opentone`, Generation 7 · `7.1.1`) pairs a Media3 float-PCM audio engine, parametric/5-band DSP equaliser, bit-perfect USB DAC routing, local MediaStore scanning, and YouTube Music catalogue integration with a Material 3 Jetpack Compose UI.

<p align="center">
  <img src="https://github.com/user-attachments/assets/cb77528a-48fb-4977-b9a2-e2526ceff3c6" width="640" alt="OpenTone v7.0 Pure Audio Redesign showcase" />
</p>

## Key Highlights (v7.1.1)

- **Audio & Playback:** Media3 float-PCM pipeline, `PrecisionAudioSink`, `EqualiserProcessor`, Automix, offline downloads, and local/online source routing.
- **Sharing & Story Studio:** 7 share card templates with `Palette` accent extraction, custom photo crop, ZXing QR plaques, `Send link` / `Send card` actions, and a `9:16` Story Studio composer with Instagram `ADD_TO_STORY` handoff (`1497217462591046`).
- **Seasonal & Community:** OpenTone Wrapped (Dec 5 – Jan 10, unlocked at 10+ distinct songs × 30s+), New Year popup (Jan 1 – Jan 10), shareable album links (up to 25 online songs), and GitHub Issues-backed community albums.
- **App Links & Fallback:** Cloudflare Worker primary host with GitHub Pages fallback (`aerouslabs-dev.github.io`) and dual-host `assetlinks.json` support.

<details>
<summary>Splash &amp; Motion Preview</summary>
<br>
<p align="center">
  <img src="https://github.com/user-attachments/assets/9931c4d1-30b3-44f4-b55a-47d79f959804" width="360" alt="OpenTone splash screen preview" />
</p>
</details>

## Architecture

| Module | Responsibility |
| --- | --- |
| `app` | Hilt DI root, Navigation, ViewModels, Share Cards, Story Studio, Wrapped, and Compose UI |
| `player` | `MediaLibraryService`, Media3 playback engine, `PrecisionAudioSink`, `EqualiserProcessor`, Automix, Downloads |
| `core:model` | Domain models, `MusicSource`, EQ math & presets |
| `core:data` | Room 3 database (`opentone.db`), DataStore Preferences (`opentone_settings`, `opentone_equaliser`, `opentone_account`), `SourceManager` |
| `core:designsystem` | `ThemeTokens` (Light, Dark, Black Glass, Automatic), typography (`Russo One` / `Urbanist`), motion tokens |
| `core:lyrics` | Multi-provider timed lyrics chain and cache |
| `core:transfer` | M3U, CSV, Spotify/Apple link import, and `OpenToneFile` backup format |
| `ytmusic` | YouTube Music client & fail-soft parser |
| `sources:*` | YouTube, local MediaStore, addon protocol, Apple & community artwork |
| `site/` | Cloudflare Share Worker (`site/cloudflare-worker`) & GitHub Pages (`site/github-pages`) |

## Building

Requires **JDK 17+** and **Android SDK** (`compileSdk 37`, `minSdk 29`, `targetSdk 36`).

```sh
./gradlew :core:designsystem:testDebugUnitTest :app:testDebugUnitTest :app:verifyOpenToneVersion
./gradlew :app:assembleDebug
```

For signed release builds, provide your keystore outside git via `keystore.properties` (git-ignored) or `OPENTONE_KEYSTORE_*` environment variables, then run:

```sh
./gradlew :app:assembleRelease
```

## Release & Build Info

- **Package:** `com.aerouslabs.opentone` (optional side-by-side install via `-Popentone.applicationIdSuffix=.rc`)
- **Version:** `7.1.1` (`versionCode 5001013`, Generation 7, Stable)
- **Signing:** Keep `*.jks`, `keystore.properties`, and `local.properties` out of Git.

## Credits & Attribution

<p align="center">
  <img src="https://github.com/user-attachments/assets/assets/Gemini_Generated_Image_efeb73dbef0be02d.jpeg" width="720" alt="The Minds Behind the OpenTone App" />
</p>

- **Maintained &amp; made by Aerous Labs**
- **Developed by Ahnaf Islam Rafi**

## Licence

Licensed under [GPL-3.0](LICENSE). Third-party attributions are documented in [`third_party/NOTICES.md`](third_party/NOTICES.md).
