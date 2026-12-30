# OpenTune project documentation

When changing this repository, keep the Obsidian project notes at `E:\Obsidian\Projects\OpenTune` current as part of the same task:

- Update `OpenTune - Architecture.md` when modules, boundaries, data flow, or key technical choices change.
- Update `OpenTune - Roadmap.md` when planned work is completed, reprioritized, or added. Base status on source, not assumptions.
- Add a dated entry to `OpenTune - Change Log.md` for meaningful user-facing, architectural, or maintenance changes. Summarize what changed, why, impact, and follow-up.
- Record durable product or architecture choices in `OpenTune - Decisions.md`.
- Keep `OpenTune Project.md` useful as the project index. Do not put secrets, signing keys, credentials, or private user data in Obsidian.

The vault is a project knowledge base, not an automatic source-code mirror. Update the relevant notes when implementing changes; do not claim automatic synchronization.

# Platform Scope (Android & Desktop)

- Every new feature or change must explicitly state whether it applies to **Android**, **Desktop**, or **Both**.
- Keep shared business/domain logic in the pure Kotlin shared modules (`shared`, `ytmusic`, `core:model`, `core:lyrics`, `core:transfer`, `core:automix`, `sources:*`) and keep platform-specific UI/audio/packaging isolated in `app`/`player` (Android) or `desktop` (PC).

