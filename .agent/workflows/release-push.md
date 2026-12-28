---
description: Verify secrets, tests, version, changelog, and safely push OpenTone updates to GitHub
---

# OpenTone Release & GitHub Push Workflow

Follow these steps whenever publishing or pushing OpenTone updates to GitHub (`aerouslabs-dev/OpenTone`):

1. **Secret & `.gitignore` Hygiene Check (Mandatory):**
   - Confirm `.gitignore` excludes `*.jks`, `*.p12`, `*.keystore`, `keystore.properties`, `signing.properties`, `local.properties`, `.env*`, `**/build/`, `*.apk`, and `*.aab`.
   - Run `git status --short` and `git grep` on tracked/staged files to verify **zero** keystores, passwords, API tokens, or build binaries are staged.
   - Stop immediately if any secret or `.jks` file is detected.

2. **Version, Changelog & Obsidian Sync:**
   - Verify `versionCode` (+1 on updates) and `versionName` in `app/build.gradle.kts`.
   - Update `CHANGELOG.md` and `E:\Obsidian\Projects\OpenTune\OpenTune - Change Log.md` with the dated release summary.

3. **Run Verification Suite:**
   - Execute:
     ```powershell
     .\gradlew.bat :core:designsystem:testDebugUnitTest :app:testDebugUnitTest :app:verifyOpenToneVersion :app:assembleDebug --max-workers=2 --console=plain
     ```
   - Confirm all tests and `:app:verifyOpenToneVersion` pass before committing.

4. **Conventional Commit & Clean Push:**
   - Stage only safe source, config, and documentation files (`git add -A` only after verifying `git status` shows zero ignored/secret files).
   - Commit using Conventional Commits (e.g., `feat(v7.1.1): ...` or `fix(...): ...`).
   - Push cleanly (`git push -u origin <branch>`). **Never** run `git push --force` or destructive resets without explicit user confirmation.

5. **Tag & GitHub Release (on release bumps):**
   - Create an annotated tag (`git tag -a v<versionName> -m "OpenTone <versionName>"`) and push the tag (`git push origin v<versionName>`).
   - Publish a GitHub Release via `gh release create` with notes from `CHANGELOG.md`. Attach signed release APKs/AABs only if locally verified with `apksigner`; otherwise note pending local signing.
