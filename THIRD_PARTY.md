# Third-party software, data and assets

This file is a **provenance register**, not a blanket permission to copy or redistribute listed projects. ColorDroid is currently in its documentation/foundation stage. No third-party source code, firmware, APK, binary driver, font, icon set or proprietary asset is intentionally vendored by this initial commit.

Before importing, building, linking, modifying or distributing any external component, contributors MUST record the exact upstream URL, revision, files, copyright notices, license text, modifications, build-time retrieval method and redistribution obligations. A repository-level license does not override component licenses.

## Research references

| Project / source | Upstream | Intended research relevance | Current status |
|---|---|---|---|
| Droidmony | https://github.com/NarYuki/Droidmony | Runtime architecture, Android integration, graphics and third-party notice practices | Reference only; no code copied |
| Droidmony v0.2.0 | https://github.com/NarYuki/Droidmony/releases/tag/v0.2.0 | Versioned implementation reference | Reference only |
| Droidmony notices | https://github.com/NarYuki/Droidmony/blob/main/THIRD_PARTY.md | Component-level provenance and license audit example | Read before any reuse |
| Mesa | https://gitlab.freedesktop.org/mesa/mesa | Vulkan/OpenGL userspace graphics stack; PanVK and Zink research | Reference only; exact component licenses vary |
| panvk-kbase-android | https://github.com/zenithblue-oss/panvk-kbase-android | PanVK / Arm kernel-driver integration research | Compatibility and license scope require audit |
| OpenHarmony | https://gitee.com/openharmony | Selected audio, HUKS/PIN and related implementation references | No code copied; identify exact repository and file license before reuse |
| Shizuku API | https://github.com/RikkaApps/Shizuku-API | Optional Android privileged API bridge | Reference only; verify current version and license before dependency adoption |
| Shizuku fork | https://github.com/HSSkyBoy/Shizuku | Additional fork supplied as a research reference | Fork delta, upstream lineage and license require review |

## Shipped and test-scope dependencies

The app currently builds against the following third-party dependencies (versions pinned in `gradle/libs.versions.toml`). Rows follow the import-checklist format at the required minimum (component, upstream URL, version, license, scope). Artifact-level license findings are recorded in `docs/security/LEGAL_REVIEW_EVIDENCE.md` — nothing below claims a legal conclusion; the pending owner/legal determinations stand as documented there (SBOM-L2).

### Shipped (release APK scope)

| Component | Upstream | Version | License (artifact-level finding) | Scope |
|---|---|---|---|---|
| AndroidX Compose BOM family (ui, foundation, material3, runtime, animation, ui-tooling-preview) | https://androidx.dev / https://maven.google.com (per-artifact sources at androidx repos) | BOM 2024.10.00 | Apache-2.0 | Shipped |
| androidx.activity:activity-compose + androidx.lifecycle (viewmodel/runtime compose) | https://developer.android.com/jetpack/androidx/releases | activity 1.10.1 / lifecycle 2.8.7 | Apache-2.0 | Shipped |
| androidx.room (runtime, compiler via KSP) | https://developer.android.com/jetpack/androidx/releases/room | 2.7.0 | Apache-2.0 | Shipped |
| androidx.datastore (preferences + core-okio) | https://developer.android.com/jetpack/androidx/releases/datastore | 1.1.7 | Apache-2.0 | Shipped |
| kotlinx-coroutines (core, android) | https://github.com/Kotlin/kotlinx.coroutines | 1.10.2 | Apache-2.0 | Shipped |
| org.jetbrains.kotlin:kotlin-stdlib (+ Compose compiler plugin) | https://github.com/JetBrains/kotlin | 2.2.10 | Apache-2.0 | Shipped |
| com.android.tools:desugar_jdk_libs | https://github.com/google/desugar_jdk_libs | 2.0.4 | **GPL-2.0-with-classpath-exception** per the artifact's own hash-verified POM `<licenses>` block (jar embeds no license text); the widely-published Apache-2.0 claim is not supported by the artifact — **pending owner/legal confirmation** | Shipped (desugared library classes merged into the APK by `coreLibraryDesugaring`) |
| com.android.tools:desugar_jdk_libs_configuration | https://github.com/google/desugar_jdk_libs | 2.0.4 | BSD-3-Clause (POM **and** full BSD text embedded in jar, © 2016 the R8 project authors — confirmed) | Build-time only (not a runtime APK component) |

### Test-scope only (never shipped in the APK)

| Component | Upstream | Version | License (artifact-level finding) | Scope |
|---|---|---|---|---|
| junit:junit | https://github.com/junit-team/junit4 | 4.13.2 | EPL-1.0 | Test only |
| org.robolectric:robolectric | https://github.com/robolectric/robolectric | 4.18.1 | MIT (vendor POM `<licenses>`, confirmed; jar embeds no license file) | Test only |
| org.robolectric:android-all-instrumented (framework runtimes, 6 jars) | https://github.com/robolectric/robolectric (POM points to https://source.android.com/) | 7.0.0_r1 … 17-robolectric | Apache-2.0 (POM `<licenses>` with the vendor's own AOSP SDK-EULA distribution comment); jars embed no license/NOTICE — **absent from the SBOM, recorded as a coverage gap** | Test runtime only |
| javax.annotation:javax.annotation-api | https://github.com/javaee/javax.annotation | 1.3.2 | Dual `(CDDL-1.0 OR GPL-2.0-with-classpath-exception)` — full CDDL-1.0 text embedded in jar `META-INF/LICENSE.txt`, GPL-2.0+CE option in POM header (confirmed) | Test only (transitive via robolectric POM) |
| com.google.truth:truth | https://github.com/google/truth | 1.4.5 | Apache-2.0 | Test only |
| app.cash.turbine:turbine | https://github.com/cashapp/turbine | 1.2.1 | Apache-2.0 | Test only |
| androidx.test (core / ext-junit / runner) + espresso | https://developer.android.com/testing | 1.7.0 / 1.3.0 / 1.7.0 / 3.7.0 | Apache-2.0 | Test only |
| androidx.compose.ui-test-junit4 / ui-test-manifest | https://developer.android.com/jetpack/compose/testing | BOM 2024.10.00 | Apache-2.0 | Test only |
| androidx.room:room-testing | https://developer.android.com/jetpack/androidx/releases/room | 2.7.0 | Apache-2.0 | Test only |
| org.jetbrains.kotlinx:kotlinx-coroutines-test | https://github.com/Kotlin/kotlinx.coroutines | 1.10.2 | Apache-2.0 | Test only |

Obligations follow `docs/security/LEGAL_REVIEW_EVIDENCE.md` §"Decision matrix for the owner": in particular, the desugar_jdk_libs GPL-2.0-with-classpath-exception characterization (including carrying the license text and copyright notices in distribution documentation, and source-availability expectations for the desugared subset) is an **owner/legal decision pending confirmation** — it is recorded here as an artifact-level finding only. Robolectric's `android-all-instrumented` runtime jars and the `javax.annotation-api` test-scope transitive never reach the shipped APK graph; the jna/jna-platform LGPL-2.1-only test-toolchain transitives recorded in the register (SBOM-L3) are likewise shipped-APK-excluded.

## Important license distinctions

- Droidmony's own repository declares AGPL-3.0. Its own `THIRD_PARTY.md` separately identifies components and their respective licenses. Do not assume all Droidmony files share one license.
- Mesa is a collection of components with differing license notices. Inspect the exact source files and bundled license material for the selected revision.
- PanVK, kernel-driver declarations, patches and helper code may have different copyright and license terms. Inspect exact files, not only the repository's top-level license.
- OpenHarmony contains multiple repositories and components. Do not infer the license of a file from the umbrella project's name.
- Shizuku's API/library license is distinct from the license of any fork or app. Verify the exact artifact and version being used.
- Android platform/API usage does not grant rights to proprietary OPPO ColorOS code or assets.

## Import checklist

For every dependency or copied file, add a row with:

1. Component and purpose.
2. Canonical upstream URL.
3. Exact commit SHA, release tag and download date.
4. File paths included and whether source or binary is distributed.
5. Copyright holder(s).
6. SPDX identifier and full license text path under `licenses/`.
7. Required NOTICE/attribution and modification notices.
8. Source-offer, corresponding-source, patent, trademark and redistribution obligations, if applicable.
9. Local modifications and patch location.
10. Reviewer and review date.

Do not merge third-party code until this checklist is complete and the project maintainer has reviewed compatibility with ColorDroid's distribution model.

## Firmware and proprietary material policy

The `firmware/` directory is for documentation, hashes, compatibility metadata and user-facing import policy only. Do not commit OPPO/OnePlus firmware images, proprietary APKs, vendor blobs, private keys, certificates, credentials or extracted system partitions. A user being able to download firmware does not automatically grant redistribution rights.

Any future firmware-import feature requires a separate legal, security and technical design review. ColorDroid must not download proprietary firmware from unofficial mirrors or silently extract a user's device image.

## License files

Only add license texts that correspond to components actually included or distributed. Do not populate `licenses/` with guessed or generic notices. Keep upstream license text unmodified except where the license permits explanatory annotations; store project-specific notes separately.
