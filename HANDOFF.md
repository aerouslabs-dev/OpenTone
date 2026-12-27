# OpenTone Migration Handoff

**Package / App ID:** `com.aerouslabs.opentone` · **Attribution:** Made by Aerous Labs · Maintained by Aerous Labs  
**Status:** Phase 2 complete (`grep -ri "aether"` = 0 hits; upstream updater removed). Ready for Phase 3A.

---

## 1. Completed Phase 2 Architecture & Key Files

- **Rename & Build Config:** All 14 Gradle modules moved from `app.aether.*` to `com.aerouslabs.opentone.*`, including Room schema (`OpenToneDatabase`, `opentone.db`), `OpenToneFile`, `opentone://track/<id>`, Keystore alias `opentone.session`, and 15 JNI C++ symbols (`Java_com_aerouslabs_opentone_player_automix_*`).
  - Version catalog & build: `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts` (`buildConfig = true`).
- **Hilt DI:**
  - `@HiltAndroidApp`: `app/src/main/kotlin/com/aerouslabs/opentone/OpenToneApp.kt` (lazy `Container` backing Hilt singletons).
  - `@AndroidEntryPoint`: `MainActivity.kt`, `SignInActivity.kt`, `player/.../PlaybackService.kt`.
  - Singleton bindings: `app/src/main/kotlin/com/aerouslabs/opentone/di/AppModule.kt` (`Settings`, `EqualiserStore`, `OpenToneDatabase`, `Library`, `DatabaseQueueStore`, `Account`, `LocalSource`, `SourceManager`, `PlaybackConnection`, `Downloads`, `LyricsRepository`, `LocalLyrics`, `Online`, `PlaylistSnapshots`, `PlaylistSync`, `AccountPlaylists`, `KeepSync`, `Transfer`, art/canvas providers).
- **DataStore Persistence (`:core:data`):**
  - `Sources.kt` (`Settings`): migrated to `preferencesDataStore("opentone_settings")`, added `ThemeMode` (`SYSTEM`, `LIGHT`, `DARK`).
  - `EqualiserStore.kt`: migrated to `preferencesDataStore("opentone_equaliser")`, added `customBands: StateFlow<List<Float>>` and `setCustomBands(...)`.
  - `Account.kt`: migrated to `preferencesDataStore("opentone_account")` with Android Keystore AES-GCM sealing.
- **EQ Presets (`:core:model`):**
  - `Equaliser.kt` (`EqTunings`): added 5-band presets (`Flat`, `Bass Boost`, `Hip-Hop`, `Rock`, `Vocal`, `Custom` at `60Hz`, `230Hz`, `910Hz`, `3.6kHz`, `14kHz`) and `bandsFor()` / `customProfile()`, wired exclusively to `EqualiserProcessor` / `DspChain` (no `android.media.audiofx.Equalizer`).
- **Design System, Logo & Attribution:**
  - `core/designsystem/.../theme/ThemeTokens.kt`: `ThemeTokens.Light`, `ThemeTokens.Dark`, `OpenToneTheme`, `ThemeTokens.Typography`, `ThemeTokens.Shapes`. Wired into `ui/Root.kt` (`OpenToneRoot`) + `values/themes.xml` & `values-night/themes.xml`.
  - Brand marks: `ic_opentone_logo.xml`, `ic_launcher_foreground.xml`, `ic_launcher_background.xml`, `ic_launcher_monochrome.xml`, `mipmap-anydpi-v26/ic_launcher*.xml`, legacy `< API 26` mipmaps, and `player/.../drawable/opentone_mark.xml`.
  - Attribution (`Made by Aerous Labs` / `Maintained by Aerous Labs`): `strings.xml`, `ui/common/Colophon.kt`, `ui/settings/Settings.kt`, `ui/settings/AboutScreen.kt`, `README.md`.

---

## 2. Remaining Tasks

### Phase 3A — Explore + Bottom Navigation (`NavHost` + UDF ViewModel)
- Replace `Shell.kt` / `Navigation.kt` custom glass navigation with Compose `NavHost` + Material 3 scaffold/bottom bar:
  - 4 real destinations: `Explore`, center elevated `Now Playing` / OpenTone mark action, `Library`, `Queue` (+ routes for `Equalizer`, `Settings`, `About`, `Album`, `Artist`, `Playlist`).
- Build `ExploreViewModel` (`@HiltViewModel`, `StateFlow<ExploreUiState>`) backed by `SourceManager`, `Library`, and `PlaybackConnection`.
- Build `ExploreScreen`:
  - Top bar: `"Explore"` title, inline/expandable search, filter action, overflow menu (`Settings`, `About`).
  - Rounded track rows: 44–56dp circular artwork (`Coil`), two-line title/artist, trailing pill-shaped Play/Pause button bound to `PlaybackState.current?.id` & `isPlaying`.
  - Horizontal `"Popular Playlist"` / `"Monthly Ranking"` card rails using `ThemeTokens` surfaces & 16–24dp shapes (no hardcoded hex values).

### Phase 3B — Now Playing (`NowPlayingViewModel` + Screen)
- Build `NowPlayingViewModel` (`@HiltViewModel`) exposing `PlaybackState`, `Flow`-backed position (`PlaybackConnection.position` / `player.currentPosition`, no drifting timer), favorite status (`Library.isLiked`), shuffle/repeat, and debounced transport actions.
- Build `NowPlayingScreen`:
  - Top bar: collapse/back chevron, track source label, overflow (add to playlist / share / go to album).
  - Hero vinyl/turntable artwork stage with interactive **drag-to-seek** circular progress ring in `colorScheme.primary` + `currentTime / totalTime` readout.
  - Optional left action rail: favorite toggle (Room-persisted), shuffle toggle (reflects real state), EQ shortcut, Queue shortcut.
  - Debounced transport row (prev, large play/pause, next) + bottom utility bar (EQ, favorite, queue/playlist).
  - Verify handling of audio focus loss, headset/BT disconnect (`PlaybackService` already configures `setAudioAttributes(..., true)` & `setHandleAudioBecomingNoisy(true)`), and empty-queue state (non-crashing empty UI).

### Phase 3C — Library + Queue + Equalizer UI + Permissions & Verification
- **Library & Queue:** Wire `LibraryViewModel` + `LibraryScreen` (playlists, liked, kept, on-device folders, albums, artists) and `QueueViewModel` + `QueueScreen` (reorder/jump/remove/clear + empty state) as real Nav destinations.
- **Equalizer UI:** Build `EqualizerViewModel` + `EqualizerScreen` bound strictly to `EqualiserStore` -> `EqualiserProcessor`:
  - Live `EqMath.curve(...)` frequency response preview (animated via `animateFloatAsState`).
  - 5 vertical band sliders (`60Hz`, `230Hz`, `910Hz`, `3.6kHz`, `14kHz`); dragging any slider switches selection to `Custom` and persists via `EqualiserStore.setCustomBands`.
  - Full-text preset chips: `Flat`, `Bass Boost`, `Hip-Hop`, `Rock`, `Vocal`, `Custom`.
- **Runtime Permissions (API 33+):** Ensure clean `READ_MEDIA_AUDIO` (fallback `READ_EXTERNAL_STORAGE` <= 32) and `POST_NOTIFICATIONS` request flow with rationale/denied empty state.
- **Settings UI Refresh & Phase 5 Checks:** Wire `ThemeMode` toggle (`System` / `Light` / `Dark`) in Settings + navigation to `AboutScreen`; add JUnit + Turbine ViewModel tests; inspect merged manifest for unexpected `exported="true"` components; run full Light + Dark UI & build checks.

---

## 3. Known Compile / Environment Risks to Verify Locally

1. **JDK / Android SDK & NDK Setup:** Gradle could not run in the sandbox (`java` and `ANDROID_HOME`/`D:\Android` were not visible). Local build requires JDK 17+ (project targets JVM 17), Android SDK API 37, NDK `28.2.13676358`, and CMake `3.22.1` (for `player/src/main/cpp`).
2. **AGP `9.4.1` + Hilt `2.61` + KSP `2.3.12`:** Added `com.google.dagger.hilt.android` (`2.61`), `androidx.hilt:hilt-navigation-compose` (`1.4.0`), `androidx.navigation:navigation-compose` (`2.10.2`), `androidx.datastore:datastore-preferences` (`1.3.0`), and `app.cash.turbine:turbine` (`1.2.1`) without a live Gradle sync; verify plugin/KSP compatibility with AGP 9.4.1 and Kotlin `2.4.20` on first `./gradlew :app:assembleDebug`.
3. **Legacy `android:theme` vs. Material 3:** `themes.xml` uses `android:Theme.Material.Light.NoActionBar` / `NoActionBar` (`windowSplashScreenAnimatedIcon` set to `@drawable/ic_launcher_foreground`) while Compose renders `OpenToneTheme`; verify splash rendering on API 31+.
4. **Old Aether Screens During Transition:** Until Phase 3A–3C replaces `Shell.kt` / `Settings.kt` / `Root.kt`, legacy composables still exist alongside `OpenToneTheme` and `AboutScreen.kt` (note `OpenToneRoot` in `Root.kt` is already wrapped in `OpenToneTheme`). Verify no unused/broken imports remain after `update` removal when compiling `:app`.
