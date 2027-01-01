# Changelog

All notable project changes are documented here. This project follows a pre-1.0 development model; version numbers are not promises of feature completeness.

## [Unreleased]

### Added — stabilization program (2027-01, audited waves)
- **Application track implemented (Phases 1–8 scope):** `:designsystem` (original tokens, theme, components) and `:app` (launcher with home grid/dock/drawer/search/folders, theme engine, settings + Control Center, gallery, files, notes, clock, weather, music), integrated behind the launcher's overlay state machine.
- **Quality gates:** 101 passing unit tests across 11 suites (Room repository, DataStore settings, ViewModel, PackageManager, RoleManager, Notes, Gallery, Files, Compose UI for Aqua and the home screen); instrumentation smoke suite compiles but is not executed (no device). Robolectric 4.18.1 verified on OpenJDK 25.
- **Build toolchain:** Gradle 9.3.1 wrapper, AGP 9.1.1, Kotlin 2.2.10, KSP 2.3.6, Compose BOM 2024.10.00, Room 2.7.0 (schema JSONs exported under `app/schemas/`).
- **CI (`.github/workflows/android-ci.yml`):** wrapper validation, assembleDebug with APK + SHA-256 artifact, unit-test and lint report uploads, CycloneDX SBOM generation, PR dependency-advisory review; least-privilege permissions.
- **SBOM:** `docs/security/SBOM.json` (CycloneDX 1.6, 416 components) with security, privacy, dependency and license reviews under `docs/security/`.
- **Default-launcher role request** through the system RoleManager flow with a home-settings fallback; three contextual media permissions (`READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO`, plus `READ_EXTERNAL_STORAGE` capped at API 32) for gallery/music.
- **Application identity:** `applicationId = com.albkestrel.Coloros` (owner-specified); code namespace remains `com.colordroid.app` (ADR-0002).

### Fixed — audit findings (selection; full register in `docs/audit/MASTER_BLOCKERS_REGISTER.md`)
- Launcher list populated correctly under Android 11+ package-visibility rules (`<queries>` declaration).
- Package-change receiver registered `RECEIVER_NOT_EXPORTED` on the application context (was a crash on API 34+).
- ViewModel factory wired (app no longer crashes at startup); home intent collapses overlays; live search filtering; theme mode/dynamic-color opt-in actually drives the UI.
- Workspace bootstrap no longer commits an empty layout when the app list is empty; layout derives from the configured column count; Room indices + folder foreign key added; exported Room schemas.
- Files SAF listing fixed (tree-URI document id) — listing previously returned empty on every device.

### Not implemented (unchanged)
- ColorOS system UI, SystemUI/shade/lock-screen replacement.
- Container/runtime engine; Mesa/PanVK/Zink binaries or patches; firmware import or guest OS execution.
- Shizuku integration (formally deferred).
- Device validation (Phase 0.6 BLOCKED — no Pixel 8a attached); widget hosting, alarms, in-app music playback, weather data, notes export are documented follow-ups.
