# Changelog

All notable changes to **OpenTone** (`com.aerouslabs.opentone`) are documented in this file.

## [7.1.1] - 2026-12-28 (versionCode 5001013, Generation 7, Stable)

### Added
- **7 Share Card Templates + QR Plaque:** `Floating Wave`, `Top Overlay`, `Poster Frame`, `Editorial`, `Light Plaque` (with scannable ZXing QR code), `Dark Plaque`, and `Pill Wave`, with cover-art `Palette` theming, 23 message presets + custom text, `"Send link"` (OG preview) & `"Send card"` (image + auto-copied text for Messenger/Instagram/Facebook).
- **Story Studio:** Clean photo-editor-style `1080×1920` silent PNG Story composer with `Layout` (`Single`, `Fan 2`, `Fan 3`), `Card` (`Tall` default, `Compact`), `Photo` (filters + interactive `StoryCropDialog` with pinch/pan/rotate/flip & ratios), `Background` (smooth separable Stack Blur + Gradient/Solid/Photo), `Text` (English & Bangla-safe `StaticLayout` captions, emoji/text/lyrics stickers), Undo/Redo, and saved style presets.
- **OpenTone Wrapped & New Year Popup:** Real on-device listening stats gated to `5 Dec – 10 Jan` and at least `10` distinct songs played `30s+` each; annual `1–10 Jan` New Year celebration playlist popup.
- **My Albums & Community:** Shareable album links (`?album=<base64url>`, up to 25 online tracks), incoming album import, and curator-reviewed `community.json` catalog.
- **Cloudflare Worker Share Host & App Links:** Primary `opentone-share-worker.opentone-share-worker.workers.dev` with 2-second health check & automatic fallback to `aerouslabs-dev.github.io`, plus verified HTTPS App Links (`/.well-known/assetlinks.json`).

### Fixed
- Eliminated Share Card preview flicker by snapshotting playback position on open and keying `AnimatedContent` strictly on `(template, trackId, message, photoVersion)`.
- Fixed Light Plaque QR/title/artist/progress overlap using font-metric baselines.
- Fixed Story Studio status bar icon visibility, pixelated background blur, and unified `com.aerouslabs.opentone` package ID across debug & release builds.

## [7.1.0] - 2026-12-28

### Added
- Initial 7-card Palette share sheet, `aerouslabs-dev.github.io` App Links, and reusable logo scroll-to-top gesture across scrollable screens.

## [7.0] - 2026-12-27

### Changed
- Generation 7 coral (`#FF6F61`) & charcoal (`#161618`) visual overhaul, 3.5-second vector boot splash, Top Albums & Album Detail redesign, 300ms predictive back transitions, and `"Remove animations"` accessibility toggle.
