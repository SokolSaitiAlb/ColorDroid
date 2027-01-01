# ColorDroid Dependency Audit (Phase 0.7)

**Primary evidence:** `docs/security/SBOM.json` — CycloneDX 1.6, generated from the current `:app` graph (plugin applied to `:app` and `:designsystem`), **416 components** including all transitives and the test/build toolchain. SHA-256 `7F60F1930A26CD200DE5260CFA757E70CAACD7F7AFD96FA4C418BA8FA85DC2C3` (re-verified against the file on disk in the Wave 3a STEP E review).
**Version-staleness ground truth:** Auditor C (§2.3), which fetched Google Maven / Maven Central / Gradle Plugin Portal metadata live on 2027-01-01 — reproduced here as reported; marked PARTIALLY VERIFIED because no new metadata fetch was performed for this document. **No CVE database was queried in Phase 0** (Auditor C had no network access to CVE sources); no CVE numbers are asserted anywhere in this document.

---

## 1. Top-level dependency table

Direct runtime dependencies of `:app`/`:designsystem` (versions and licenses as asserted by the SBOM; transitive counts computed from the SBOM dependency graph):

| Artifact | Version | License (SBOM-asserted) | Transitive count (SBOM graph) | Purpose |
|---|---|---|---|---|
| androidx.compose:compose-bom | 2024.10.00 | Apache-2.0 | (BOM — pins the artifacts below) | Compose alignment |
| androidx.compose.ui:ui / foundation / material3 / material-icons-core / ui-tooling(-preview) | 1.7.4 (material3 1.3.0) | Apache-2.0 | 2 each | UI framework |
| androidx.activity:activity-compose | 1.10.1 | Apache-2.0 | 12 | Compose activity |
| androidx.lifecycle:lifecycle-runtime/viewmodel-compose | 2.8.7 | Apache-2.0 | 2 each | ViewModel/state |
| androidx.room:room-runtime / room-ktx / room-compiler | 2.7.0 | Apache-2.0 | 1 / 4 / 14 | Persistence |
| androidx.datastore:datastore-preferences | 1.1.7 | Apache-2.0 | 2 | Preferences |
| org.jetbrains.kotlinx:kotlinx-coroutines-android / -test | 1.10.2 | Apache-2.0 | 3 / 1 | Concurrency |
| com.android.tools:desugar_jdk_libs | 2.0.4 | GPL-2.0-with-classpath-exception *(SBOM-asserted — see §4 discrepancy note)* | 1 | minSdk 24 desugaring |
| androidx.core:core-ktx | 1.13.1 | Apache-2.0 | — | WindowInsets (DS-08) |
| junit:junit | 4.13.2 | EPL-1.0 | 1 | Unit testing (test scope — see LICENSE_REPORT.md) |
| org.robolectric:robolectric | 4.18.1 | MIT *(SBOM-asserted — see §4)* | 18 | JVM Android testing |
| com.google.truth:truth / app.cash.turbine:turbine | 1.4.5 / 1.2.1 | Apache-2.0 | 6 / 1 | Assertions / Flow testing |
| androidx.test:core / ext-junit / runner, espresso-core, ui-test-junit4/manifest | 1.7.0 / 1.3.0 / 1.7.0 / 3.7.0 / 1.7.4 | Apache-2.0 | — | Test infrastructure |
| Build toolchain (not shipped in the APK) | — | — | — | AGP 9.1.1, Kotlin 2.2.10, KSP 2.3.6, Gradle 9.3.1 wrapper, JaCoCo 0.8.14 (EPL-2.0), Bouncy Castle 1.79/1.86 (Bouncy Castle Licence), Gradle test-worker artifacts — present in the SBOM because it covers the full resolution graph |

Total: **416 components**. The runtime APK dependency set is a subset; the remainder is test/build toolchain resolved by the build.

## 2. Staleness (Auditor C §2.3, reproduced)

| Dependency | Pinned | Latest stable verified 2027-01-01 | Gap | Register |
|---|---|---|---|---|
| Compose BOM | 2024.10.00 | 2026.12.00 | **> 2 years** | **DEP-01 (P2, OPEN)** — dedicated upgrade pass with UI regression; also unblocks newer `ui-test-junit4` |
| activity-compose | 1.10.1 | 1.13.1 | 3 minors | DEP-02 (P3, OPEN) |
| androidx.lifecycle:* | 2.8.7 | 2.11.1 | 3 minors | DEP-02 |
| desugar_jdk_libs | 2.0.4 | 2.1.5 | minor | DEP-02 |
| room-* | 2.7.0 | 2.8.5 | 1 minor | DEP-02 |
| datastore-preferences | 1.1.7 | 1.3.0 | 2 minors | DEP-02 |
| kotlinx-coroutines-android | 1.10.2 | 1.11.0 | 1 minor | DEP-02 |
| AGP / Kotlin / KSP plugins | 9.1.1 / 2.2.10 / 2.3.6 | — | (toolchain; verified working) | — |

**Version skew inside the SBOM graph (observation):** the graph carries multiple versions of some artifacts (e.g., `androidx.core:core` at 1.13.0, 1.13.1 and the test `core` 1.7.0; `truth` 1.0.1 and 1.4.5) — normal for a resolution graph, but the DEP-02 batch upgrade plus a regenerated SBOM should collapse avoidable skew. No action beyond the register item.

## 3. Supply-chain controls

| Control | State | Evidence |
|---|---|---|
| Gradle wrapper validation | **WIRED** — `gradle/actions/wrapper-validation@v4` is the first executable CI step; the in-tree wrapper jar must pass before any commit is considered | `.github/workflows/android-ci.yml`; DEP-06 CLOSED-as-wired (commit of the validated jar still pending — the jar remains untracked) |
| PR dependency review | **WIRED** — `actions/dependency-review@v4`, `fail-on-severity: high`, PR events only | Same workflow; known limitation: GitHub advisory coverage only (decision-log item (c) in the workflow) |
| Full vulnerability scan | **OPEN** — no OWASP dependency-check or equivalent configured in the build yet | DEP-01 follow-up; the SBOM is the prepared input |
| Dependency verification (checksum pinning) | **OPEN-ITEM (P3, DEP-04)** — no `gradle/verification-metadata.xml` exists | Enable with CI, then add the CI verification step |
| SBOM | **WIRED** — `:app` and `:designsystem` apply `org.cyclonedx.bom` (3.6.1); `docs/security/SBOM.json` generated from the full `:app` graph | `cyclonedxBom` task; regeneration command and cadence in README.md |
| Third-party provenance register | **OPEN-ITEM (P3, LIC-01)** — `THIRD_PARTY.md` import checklist not yet executed for the dependency stack; `licenses/` contains only a README | See LICENSE_REPORT.md |

## 4. Known limitations (do not over-claim)

1. **No CVE database was queried in Phase 0.** Auditor C verified dependency *versions* against live repository metadata but performed no vulnerability-database lookup (no network to CVE sources). The only vulnerability mechanisms in place are GitHub-advisory-based `dependency-review` on PRs and the future OWASP full scan. **No CVE identifiers are asserted in this document.**
2. **Staleness is the identified risk, not any known CVE.** The >2-year Compose BOM gap (DEP-01) means missing two years of framework hardening fixes; that is a process risk, not a confirmed vulnerability.
3. **SBOM scope limitation:** the CycloneDX Gradle plugin 3.6.1 writes `cdx:maven:package:test = false` for *all* components — the SBOM cannot itself distinguish test-scope from runtime-scope dependencies (this affects the junit/Robolectric test-scope claims; see LICENSE_REPORT.md, which verifies scope from the build files instead).
4. **SBOM license-field discrepancies** exist (desugar_jdk_libs asserted `GPL-2.0-with-classpath-exception`; Robolectric artifacts asserted `MIT`) — reported as SBOM-asserted values pending the LIC-03 jar-level review, **not** as verified upstream facts.
5. The SBOM is a point-in-time artifact of the current working tree; every dependency change (DEP-02 batch upgrade, Wave 3b suites) requires regeneration before the next RC gate.
