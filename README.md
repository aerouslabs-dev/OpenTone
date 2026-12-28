<h1 align="center">OPENTONE</h1>

<p align="center">
<b>An Open Audio Experience for Android by Aerous Labs.</b><br>
Maintained &amp; made by Aerous Labs · Developed by Ahnaf Islam Rafi
</p>

## Overview

OpenTone (`com.aerouslabs.opentone`, Generation 7 · `7.1.1`) pairs a Media3 float-PCM audio engine, parametric/5-band DSP equaliser, bit-perfect USB DAC routing, local MediaStore scanning, and YouTube Music catalogue integration with a Material 3 Jetpack Compose UI.

## Attribution

- **Maintained & made by Aerous Labs**
- **Developed by Ahnaf Islam Rafi**

## Architecture

| Module | Purpose |
|---|---|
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

Requires JDK 17+ and Android SDK (`compileSdk 37`, `minSdk 29`, `targetSdk 36`).

```sh
./gradlew :core:designsystem:testDebugUnitTest :app:testDebugUnitTest :app:verifyOpenToneVersion
./gradlew :app:assembleDebug
```

For signed release builds, provide your keystore outside git via `keystore.properties` (git-ignored) or `OPENTONE_KEYSTORE_*` environment variables, then run:

```sh
./gradlew :app:assembleRelease
```

## Licence

Licensed under [GPL-3.0](LICENSE). Third-party attributions are documented in [`third_party/NOTICES.md`](third_party/NOTICES.md).
