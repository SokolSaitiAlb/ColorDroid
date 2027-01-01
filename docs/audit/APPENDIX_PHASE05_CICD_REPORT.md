# Phase 0.5 — CI/CD and Quality Gates: Implementation Report

**Worker:** Auditor A session · **Task:** task_462a3462c18a · **HEAD:** `026f5b9` (nothing staged/committed)

## Files created/changed

| File | Change |
|---|---|
| `.github/workflows/android-ci.yml` | **Created** — the real CI workflow (details below). |
| `build.gradle.kts` (root) | **Modified** — plugins block gains `id("org.cyclonedx.bom") version "3.6.1" apply false` with rationale comment (literal version per instruction; NOT moved into `gradle/libs.versions.toml` because the catalog is Wave 3a-owned; migration recorded as a Wave 4 cleanup candidate). No other change. |
| `designsystem/build.gradle.kts` | **Modified** — plugins block gains `id("org.cyclonedx.bom")` (applied). No other change to the file. |
| `docs/security/README.md` | **Created** — scaffolding documenting the `SBOM.json` convention (generator, local command, CI staging path, artifact name, :app coverage prerequisite, relationship to the future OWASP full scan; states explicitly that no scan has been RUN). |

Nothing outside the ownership list was touched: `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/src/**`, `designsystem/src/**`, README/ROADMAP/THIRD_PARTY are unmodified by this pass (their working-tree diffs belong to the concurrent Wave 3a/Wave 2b work).

## Workflow summary (`.github/workflows/android-ci.yml`)

- **Triggers:** push to `main`, PR to `main`, `workflow_dispatch`.
- **Concurrency:** `android-ci-${{ github.ref }}`, cancel-in-progress (superseded runs cancelled).
- **Permissions:** least-privilege `contents: read` at workflow and job level. No `security-events: write` (no SARIF/CodeQL upload is wired; adding SARIF later must add the scope together with the consuming step).
- **Job `build-test-lint-sbom`** (ubuntu-latest), steps in order:
  1. `actions/checkout@v4`.
  2. `gradle/actions/wrapper-validation@v4` — **first executable step** (register DEP-06: the in-tree wrapper jar must be validated before it is ever committed).
  3. `actions/setup-java@v4` — Temurin JDK **17**, JAVA_HOME pinned.
  4. `android-actions/setup-android@v3`.
  5. `sdkmanager --licenses` (yes-piped) + install `platform-tools`, `platforms;android-37`, `build-tools;36.0.0`.
  6. `./gradlew :app:assembleDebug --stacktrace`.
  7. SHA-256 of the APK recorded to `app-debug.apk.sha256` (artifact `app-debug-apk`, `if-no-files-found: error`).
  8. `./gradlew :app:testDebugUnitTest --stacktrace`; test reports uploaded `if: always()` (diagnosable failures without a local re-run).
  9. `./gradlew :app:lintDebug --stacktrace`; lint reports uploaded `if: always()`.
  10. `./gradlew :designsystem:cyclonedxBom --stacktrace`; `bom.json` staged as `docs/security/SBOM.json` (+ SHA-256 sidecar) and uploaded as artifact `sbom-cyclonedx-json` (`if-no-files-found: error`). Staging only — CI does not commit the SBOM.
  11. `actions/dependency-review@v4` with `fail-on-severity: high`, **PR events only**.
- **Decision log (in-file comments, per task 4):** (a) JDK 17 Temurin vs the local JBR 25 — machine constraint, not a project constraint; Gradle 9.3.1/AGP 9.1.1/Kotlin 2.2.10 are 17-compatible and a pinned CI JVM is reproducible. (b) Lint is a gate that may surface P3 findings — CI fails on lint **errors** only (AGP default abort-on-error); warnings are reported via the uploaded reports and must not be silenced without a register entry; the first run is expected to surface findings because lint has never run locally. (c) `dependency-review` covers only the PR dependency diff against GitHub advisory data — no CVE DB was queried in Phase 0; the durable mechanisms are this PR gate plus a future scheduled OWASP dependency-check full scan (register DEP-01 follow-up, not wired in 0.5).
- A "Verification notes" comment block at the bottom of the YAML records the task-name provenance.

## Task-name verification (task 3)

| Task referenced | Verification |
|---|---|
| `:app:assembleDebug` | Exists: `app/build.gradle.kts` applies `com.android.application` (verified current state, line 18) — standard AGP variant task. |
| `:app:testDebugUnitTest` | Same plugin — standard AGP unit-test variant task. |
| `:app:lintDebug` | Same plugin — standard AGP per-variant lint task. **Confidence note:** AGP task names are provided by the plugin, not enumerated in build files, and AGP 9.1.1's exact lint task naming has not been exercised locally (lint never run). Flag for confirmation at the first CI run; if AGP 9 renamed it, the fix is a one-line workflow change, not a build change. |
| `:designsystem:cyclonedxBom` | Exists after this pass: `org.cyclonedx.bom` applied in `designsystem/build.gradle.kts`; `cyclonedxBom` is the plugin's task name. Plugin 3.6.1 ↔ Gradle 9.3.1 compatibility was metadata-verified by Auditor C but not executed locally (SBOM task deliberately not run while Wave 3a is building; output path guarded in CI with a `find … -name bom.json -path '*cyclonedx*'` instead of a hardcoded path). |
| `:app:cyclonedxBom` | **Does not exist yet and is intentionally NOT referenced in the workflow** — `app/build.gradle.kts` is outside Phase 0.5 ownership. Both the workflow comment and `docs/security/README.md` record the prerequisite: the app-module owner applies the plugin, then adds `:app:cyclonedxBom` to the CI SBOM step and the artifact path. Until then the SBOM covers `:designsystem` only. |

## Constraints honored

- No staging/commits/pushes (`git log` unchanged at `026f5b9`; changes are unstaged `M`/untracked files).
- SBOM task not executed locally (Wave 3a concurrent build; exact command documented in `docs/security/README.md` and the workflow).
- No edits outside the ownership list; concurrent Wave 3a content in `app/build.gradle.kts` and `gradle/libs.versions.toml` left untouched.
