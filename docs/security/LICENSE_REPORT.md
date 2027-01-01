# ColorDroid License Report (Phase 0.7)

**Primary evidence:** `docs/security/SBOM.json` (CycloneDX 1.6, 416 components, SHA-256 `7F60F193…C2C3`). Per the program rules, this report states **what the SBOM actually asserts** and flags where that needs jar-level confirmation — it does not invent licenses. Every license cited below is `licenses[N].license.{id,name}` read directly from the SBOM.

---

## 1. License inventory (SBOM-asserted)

| License (as asserted by SBOM) | Components | Notes |
|---|---|---|
| Apache-2.0 | 353 (+1 asserted as the name string "Apache License 2") | The AndroidX/Compose/Room/DataStore/coroutines/Kotlin stack — the overwhelming majority of the graph |
| BSD-3-Clause | 21 | Toolchain/transitive set |
| MIT | 18 | Includes Robolectric artifacts (SBOM asserts `MIT` for `org.robolectric:robolectric` 4.18.1 and `org.robolectric:junit` — see §4) |
| Android Software Development Kit License Agreement | 5 | Google-hosted artifacts (SDK terms) |
| Bouncy Castle Licence | 5 | `bcprov/bcpkix/bcutil-jdk18on`, `bc-jdk18on-bom` — build toolchain transitives |
| EPL-2.0 | 4 | JaCoCo agent/ant/core/report 0.8.14 — Gradle build toolchain only, never shipped |
| EPL-1.0 | 1 | **JUnit 4.13.2** — see §3 (test scope) |
| LGPL-2.1-only | 2 | **`jna` / `jna-platform` 5.6.0** — transitives of the Robolectric test toolchain (JVM tests only). Standing disposition per register §20 (SBOM-L3): **shipped-APK-excluded** — verified test-scope at every SBOM regeneration, never a runtime dependency of `:app`; the exception would be a build-file regression, not a license decision. |
| GPL-2.0-with-classpath-exception | 2 | `desugar_jdk_libs` 2.0.4 and `checker-compat-qual` 2.5.5 (Guava transitive, test scope) — **discrepancy flagged in §4** |
| Unicode-3.0 | 1 | `icu4j` 79.1 |
| No license field / unspecified | 2 | `javax.annotation-api` 1.3.2 (no license field in SBOM — **SBOM limitation**, needs the jar-level check) and the `designsystem` module itself (`unspecified` — the project's own code) |
| One blank string | 1 | SBOM data-quality artifact; count it under "no assertion" |

## 2. Project license compatibility statement

- ColorDroid's own code is licensed **Apache-2.0** (root `LICENSE`). Everything asserted Apache-2.0/BSD/MIT in the table above is compatible with Apache-2.0 distribution for both linking and redistribution.
- Toolchain-only licenses (EPL-2.0 JaCoCo, Bouncy Castle, SDK agreement artifacts) apply to the build environment and never ship inside the APK.
- The three license families that require explicit care are: **EPL-1.0 (JUnit)**, **LGPL-2.1 (JNA)**, and the asserted **GPL-2.0-with-classpath-exception** entries — all are currently confined to the test toolchain or are metadata discrepancies (§3–4), and none is known to ship in the APK. Confirmed by: no test dependency is wired as `implementation`/`runtimeOnly` in `app/build.gradle.kts` (Wave 3a review verified the dependency block).

## 3. EPL-1.0 JUnit — test-scope-only rule (LIC-02)

- **VERIFIED (build files):** `junit:junit:4.13.2` is wired exclusively through `testImplementation(libs.junit)` in `app/build.gradle.kts` (Wave 3a STEP E review, PASS on item 8). It is not an `implementation`/`api` dependency, so it is **not packaged into the APK**; EPL-1.0 obligations therefore do not transfer to ColorDroid distribution.
- **SBOM limitation (documented, do not rely on the SBOM for this):** the CycloneDX Gradle plugin 3.6.1 emits `cdx:maven:package:test = "false"` for **all** components, including junit — the SBOM cannot prove test scoping. The authoritative evidence is the build file. When upgrading the plugin (DEP-02 window), re-check whether scope encoding improves.
- LIC-02 disposition: satisfied by scope; record the JUnit row in `THIRD_PARTY.md` when the import checklist (LIC-01) is executed.

## 4. SBOM-asserted values that need jar-level confirmation (LIC-03 — UNVERIFIED)

These are **not** findings that anything is mislicensed; they are places where the SBOM's license field disagrees with commonly published upstream metadata and the actual jar/license files have not been inspected:

1. **`desugar_jdk_libs` 2.0.4 asserted as `GPL-2.0-with-classpath-exception`** — Google's desugar_jdk_libs repository is commonly published under Apache-2.0. The SBOM field may come from transitive POM metadata. **Do not resolve this by assumption:** the LIC-03 jar-level review (license files inside the artifact) must decide what the *shipped* desugar runtime carries. Until then the SBOM value stands as-asserted in this report.
2. **Robolectric artifacts asserted as `MIT`** — Robolectric's repository is commonly published under Apache-2.0, with the AOSP-derived `android-all` jars Apache-2.0 as well. The SBOM asserts MIT for several Robolectric modules. Same disposition: jar-level review at LIC-03; test-scope-only either way (never shipped).
3. **`javax.annotation-api` 1.3.2 has no license field** — fill via the jar-level review (commonly Apache-2.0 via javax.annotation, but UNVERIFIED here).
4. **`icu4j` asserted Unicode-3.0** — plausible (ICU is Unicode-3.0 licensed), but include in the same review batch.

**Status: LIC-03 (P3) OPEN** — first CI SBOM run plus a jar-level license pass over the four items above closes it.

## 5. THIRD_PARTY.md import-checklist status (LIC-01 — OPEN)

- `THIRD_PARTY.md` mandates: upstream URL, exact SHA/tag, file list, copyright holders, SPDX id + license text under `licenses/`, attribution obligations, and reviewer/date **per dependency**, before any third-party code is imported or distributed.
- Current state (VERIFIED): `licenses/` contains **only `README.md`**; `THIRD_PARTY.md` lists the research references (Droidmony, Mesa, Shizuku, etc.) as *reference-only, no code copied* — which matches the code reality (Auditor C verified no Droidmony/Shizuku imports). No dependency rows for the AndroidX/test stack have been created yet.
- **Action:** when the RC gate requires distribution, execute the checklist for every runtime-shipped dependency (the `:app` `implementation` set) — the SBOM gives names/versions/hashes/purls and can seed the rows, but the license texts still need to be committed under `licenses/`.

## 6. Research references — no code imported

VERIFIED (Auditor C + reviews): no source code, firmware, fonts, icons, or binaries from the `THIRD_PARTY.md` research references (Droidmony, Mesa, panvk, OpenHarmony, Shizuku) is present in the codebase. The register rows exist for research provenance only. **GPL/AGPL exposure: none identified** — the Droidmony AGPL-3.0 reference has contributed nothing to the tree.

## 7. Verification-status summary

- VERIFIED: license distribution counts as SBOM-asserted values; junit test-scope from build files; no research-reference code in tree; project Apache-2.0 base.
- PARTIALLY VERIFIED: none in this document (binary states only).
- UNVERIFIED: §4 items (desugar/Robolectric/javax/icu4j license fields), LGPL-2.1 linking-mode detail for JNA, data-safety/children determinations (see PRIVACY_REVIEW.md).
- OPEN-ITEM: LIC-01 (import checklist), LIC-02 (THIRD_PARTY.md row pending), LIC-03 (jar-level review).
