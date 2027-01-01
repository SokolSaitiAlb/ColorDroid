# Security documentation (Phase 0.5 scaffold)

This directory holds the project's security-process artifacts.

## `SBOM.json` — Software Bill of Materials (convention)

- **Generator:** CycloneDX Gradle plugin (`org.cyclonedx.bom`, version
  registered with `apply false` in the root `build.gradle.kts` — literal
  `3.6.1`, Auditor C metadata-verified).
- **Local command:** `./gradlew :app:cyclonedxBom :designsystem:cyclonedxBom`
  — output lands in each module's `build/reports/cyclonedx/bom.json`.
- **Module coverage (updated in Phase 0.7):** BOTH modules now apply the
  plugin — the coordinator applied `org.cyclonedx.bom` to `:app` (the
  Phase 0.5 prerequisite is closed). `docs/security/SBOM.json` was
  regenerated from the full `:app` graph: **CycloneDX 1.6, 416 components**
  including all transitives and the test/build toolchain, SHA-256
  `7F60F1930A26CD200DE5260CFA757E70CAACD7F7AFD96FA4C418BA8FA85DC2C3`.
- **CI convention:** `.github/workflows/android-ci.yml` stages the generated
  `bom.json` at `docs/security/SBOM.json` and uploads it together with its
  SHA-256 as the `sbom-cyclonedx-json` artifact. CI does **not** commit the
  staged file; it is regenerated on every run.
- **Regeneration cadence:** regenerate whenever dependencies change
  (DEP-02 batch upgrades, Wave 3b/3c suites, CI dependency bumps) and at
  every RC tag; keep the SHA-256 sidecar current so cross-references in
  `SECURITY_REVIEW.md` / `DEPENDENCY_AUDIT.md` / `LICENSE_REPORT.md` stay
  verifiable.
- **Known SBOM limitations (documented, not hidden):** the plugin writes
  `cdx:maven:package:test = false` for all components, so test scope cannot
  be proven from the SBOM (junit test-scope is verified from
  `app/build.gradle.kts` in LICENSE_REPORT.md §3); a few license fields need
  jar-level confirmation (LICENSE_REPORT.md §4).

## Relationship to the vulnerability process

- `SBOM.json` is the input for the future OWASP dependency-check (or
  equivalent) full-scan step — GitHub `dependency-review` in CI covers only
  the PR dependency diff against GitHub advisory data and has known
  coverage gaps (see the decision log inside the workflow file).
- Per the program rules, `NOT RUN` is never converted into `PASS`: no
  vulnerability scan (SBOM-based or OWASP) has been **executed and
  reviewed**; the SBOM artifact exists (416 components) and the security
  reviews in this directory document posture and residual risks from
  audit/review evidence, not from a vulnerability scan.
