# ColorDroid

> An experimental ColorOS-inspired Android environment and userspace-runtime research project.

**ColorDroid explores how far a ColorOS-like experience and selected userspace components can run on stock Android devices without root and without a traditional virtual machine.**

[![Status: research](https://img.shields.io/badge/status-research-blue)](ROADMAP.md)
[![Target: Pixel 8a](https://img.shields.io/badge/target-Google%20Pixel%208a-green)](docs/DEVICE_TARGET.md)
[![License: Apache-2.0](https://img.shields.io/badge/license-Apache--2.0-blue)](LICENSE)

## Project status

**Implemented Android experience track (Phases 1–8 scope), pre-release.** The repository contains a working Android application — `:designsystem` (original design tokens, theme, components) and `:app` (launcher, theme engine, settings/Control Center, gallery, files, notes, clock, weather, music) — with 101 passing unit tests, a wired CI pipeline, and a generated SBOM. It is **not** a ColorOS port, a guest operating system, or a working runtime: the userspace/graphics track remains research-only, and device validation is pending (no Pixel 8a attached; runtime behaviors are code-verified and test-verified, not device-verified).

Honest limitation list (maintained in `docs/audit/MASTER_BLOCKERS_REGISTER.md`): device-side verification of runtime behaviors is BLOCKED until a Pixel 8a is attached; some documentation-era claims were corrected during the stabilization audits (see the "Post-audit corrections" addenda in the PHASE_* reports); Shizuku integration is formally deferred; widget hosting, alarms, in-app media playback, weather data and note export are documented follow-ups, not features.

The project has two deliberately separate tracks:

1. **ColorOS-inspired experience:** an independently implemented Android application and interface inspired by publicly observable interaction patterns. It will not copy proprietary OPPO assets or claim to be ColorOS.
2. **Userspace runtime research:** investigate whether selected, legally redistributable components or compatible userspace workloads can run in an isolated environment on stock Android. Feasibility is not established.

A normal third-party Android application cannot replace Android's framework, kernel, vendor HALs, boot chain, or privileged system services. No-root operation therefore has strict boundaries. Shizuku/ADB permissions do not equal root or unrestricted system access.

## Target device

Initial reference device: **Google Pixel 8a**.

| Component | Target |
|---|---|
| SoC | Google Tensor G3 |
| GPU | Arm Mali-G715 |
| Memory | 8 GB RAM |
| Storage | 128 GB |
| ABI | ARM64 |
| Host | Stock Android on Pixel 8a |

Exact Android build, kernel version, bootloader state, GPU driver and Vulkan capabilities must be recorded from each test device before drawing compatibility conclusions. See [Device target](docs/DEVICE_TARGET.md).

The development workstation is a Linux PC with Intel Core i5-12400F, AMD Radeon RX 6800 16 GB, 16 GB DDR4 RAM, 512 GB NVMe and 1 TB HDD. Build concurrency should be tuned for the available memory.

## Inspiration and upstream projects

ColorDroid is an independent project. Its research is informed by work in the Android/Linux ecosystem, including:

- [Droidmony](https://github.com/NarYuki/Droidmony) — a major architectural reference for running a Linux userspace environment on Android and documenting its third-party components.
- [Droidmony v0.2.0](https://github.com/NarYuki/Droidmony/releases/tag/v0.2.0) — release reference.
- [Droidmony third-party notices](https://github.com/NarYuki/Droidmony/blob/main/THIRD_PARTY.md) — useful example of component-level attribution and license disclosure.
- [Mesa](https://gitlab.freedesktop.org/mesa/mesa) — open graphics stack; relevant components include PanVK and Zink. Turnip targets Qualcomm Adreno GPUs and is not the expected driver for the Pixel 8a Mali GPU.
- [panvk-kbase-android](https://github.com/zenithblue-oss/panvk-kbase-android) — research reference for PanVK and Arm kernel-driver integration. Compatibility with Tensor G3 is unverified.
- [OpenHarmony](https://gitee.com/openharmony) — source of selected implementation ideas/components as identified by upstream notices; any reuse requires file-level license review.
- [Shizuku API](https://github.com/RikkaApps/Shizuku-API) — optional Android privileged-API bridge.
- [Shizuku fork](https://github.com/HSSkyBoy/Shizuku) — additional reference supplied for research; upstream status and differences must be audited before use.

See [Acknowledgements](ACKNOWLEDGEMENTS.md) and [Third-party notices](THIRD_PARTY.md). Inspiration does not imply endorsement, affiliation, or permission to reuse code, trademarks, firmware, fonts, icons or other assets.

## Goals

- Build a documented, maintainable Android application foundation.
- Prototype a ColorOS-inspired experience using public Android APIs and original assets.
- Detect device capabilities and report unsupported features honestly.
- Evaluate optional Shizuku integration with explicit user consent and graceful fallback.
- Research ARM64 userspace execution, process isolation and graphics compatibility.
- Maintain auditable provenance, notices and license texts for every reused component.
- Test on real Pixel 8a hardware and publish reproducible results.

## Non-goals and constraints

- Replacing the Pixel's operating system or boot image.
- Unlocking the bootloader, rooting the device, or requiring a custom ROM.
- Claiming full ColorOS compatibility or running proprietary OPPO framework services without evidence.
- Bundling OPPO firmware, proprietary system applications, keys, credentials or copyrighted assets without explicit redistribution rights.
- Bypassing Android security boundaries, SELinux, application sandboxing or user permission prompts.
- Promising that Shizuku grants root access.
- Assuming PanVK works on Tensor G3 merely because the GPU is Mali.
- Shipping binaries built from unreviewed or license-incompatible sources.

## Architecture (proposed)

```text
ColorDroid Android app
  ├── Experience layer (original UI, launcher-like surfaces, settings)
  ├── Device capability and diagnostics
  ├── Optional Shizuku bridge (user-authorized operations only)
  └── Runtime manager (future; feasibility-gated)
        ├── userspace / compatibility research
        ├── filesystem and process isolation
        ├── graphics backend research
        └── hardware bridge research
                ↓
        Stock Android host / Pixel 8a
```

The experience layer (top two branches) is implemented as the `:designsystem` and `:app` modules; the runtime manager and everything under it remain conceptual research. See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for what exists today.

## Repository layout

| Path | Purpose |
|---|---|
| `app/` | Android host application — launcher, theme engine, data layer, settings and ColorDroid apps (implemented) |
| `designsystem/` | Original ColorDroid design tokens, theme and components (implemented) |
| `runtime/` | Native userspace runtime research (placeholder) |
| `container/` | Filesystem and lifecycle isolation (placeholder) |
| `compat/` | Compatibility abstractions (placeholder) |
| `graphics/` | Mesa/Vulkan/OpenGL research (placeholder) |
| `drivers/` | Device-specific driver integration research (placeholder) |
| `bridges/` | Android service/API bridges (placeholder) |
| `firmware/` | Firmware provenance and import policy; no firmware committed |
| `tools/` | Build, audit and diagnostic scripts (placeholder) |
| `docs/` | Architecture, ADRs, audit appendices, security/privacy/dependency/license reports |
| `licenses/` | Third-party license texts (populated as dependencies are shipped) |
| `tests/` | Automated and device tests (device reports pending a real device) |
| `.github/` | CI workflow, issue templates and PR template |

## Roadmap

Read [ROADMAP.md](ROADMAP.md). The experience track (Phases 1–8) is implemented with documented limitations; the runtime/graphics track remains behind the Phase 0 feasibility gate.

## Building and testing

Prerequisites: JDK 17 (CI) or any JDK 17+ the Gradle daemon accepts locally (the dev workstation uses Android Studio's JBR 25 — verified working with Robolectric 4.18.1), and an Android SDK with platform 37. Point `local.properties` (`sdk.dir=…`) at the SDK, then:

```bash
./gradlew :app:assembleDebug        # debug APK → app/build/outputs/apk/debug/
./gradlew :app:testDebugUnitTest    # 101 unit tests (11 suites)
./gradlew :app:lintDebug            # lint gate (CI; first run pending)
```

Toolchain: Gradle 9.3.1 (wrapper included and CI-validated), AGP 9.1.1, Kotlin 2.2.10, KSP 2.3.6, Compose BOM 2024.10.00, Room 2.7.0. Tests are JUnit 4 + Robolectric (suites 1–10); the instrumentation smoke suite (11) compiles but is NOT executed — no device is attached. CI (`.github/workflows/android-ci.yml`) validates the wrapper, builds, tests, lints, uploads the APK and SBOM artifacts, and runs a PR dependency-advisory review.

## Identity and permissions

- **applicationId:** `com.albkestrel.Coloros` (owner-specified); the code **namespace** remains `com.colordroid.app` — the two are deliberately distinct (see `docs/adr/0002-application-identity-coloros.md`).
- **Permissions:** exactly three media permissions are declared — `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO` — requested contextually from the Gallery/Music screens only, plus `READ_EXTERNAL_STORAGE` capped at `maxSdkVersion="32"` for legacy devices. No `INTERNET`, no CAMERA, no location, no analytics. Full review: `docs/security/SECURITY_REVIEW.md`.

## Testing

101 unit tests across 11 suites (Room repository, DataStore settings, ViewModel, PackageManager, RoleManager, Notes, Gallery, Files, Compose UI for the Aqua capsule and the home screen) — all green; `app/src/androidTest` compiles but is not executed without a device. Robolectric 4.18.1 is verified working on OpenJDK 25. Test evidence is not device evidence: runtime behaviors on a Pixel 8a remain to be validated (Phase 0.6 BLOCKED).

## Contributing

Contributions are welcome after reading [CONTRIBUTING.md](CONTRIBUTING.md), [AGENTS.md](AGENTS.md), and [AI_AGENTS.md](AI_AGENTS.md). Please open an issue before large architectural changes. Do not submit firmware, proprietary APKs, signing keys, personal data or unlicensed assets.

## Security

See [SECURITY.md](SECURITY.md). Do not report exploitable vulnerabilities in public issues.

## License

Original ColorDroid code is intended to be licensed under [Apache License 2.0](LICENSE), unless a file or directory states otherwise. Third-party components retain their own licenses and notices. See [THIRD_PARTY.md](THIRD_PARTY.md).

## Disclaimer

ColorDroid is an independent community project and is not affiliated with, endorsed by, or sponsored by OPPO, Google, Android, Huawei, Mesa, OpenHarmony, RikkaApps or the maintainers of referenced projects. ColorOS and OPPO are trademarks of their respective owners. Android is a trademark of Google LLC.
