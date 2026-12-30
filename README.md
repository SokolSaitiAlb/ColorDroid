# ColorDroid

> An experimental ColorOS-inspired Android environment and userspace-runtime research project.

**ColorDroid explores how far a ColorOS-like experience and selected userspace components can run on stock Android devices without root and without a traditional virtual machine.**

[![Status: research](https://img.shields.io/badge/status-research-blue)](ROADMAP.md)
[![Target: Pixel 8a](https://img.shields.io/badge/target-Google%20Pixel%208a-green)](docs/DEVICE_TARGET.md)
[![License: Apache-2.0](https://img.shields.io/badge/license-Apache--2.0-blue)](LICENSE)

## Project status

**Pre-alpha / feasibility and repository-foundation stage.** This repository currently contains project documentation and structure. It does not yet provide an installable application, a ColorOS port, a guest operating system, or a working runtime.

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

This is a conceptual architecture, not a statement that these modules are implemented.

## Repository layout

| Path | Purpose |
|---|---|
| `app/` | Android host application |
| `runtime/` | Native userspace runtime research |
| `container/` | Filesystem and lifecycle isolation |
| `compat/` | Compatibility abstractions |
| `graphics/` | Mesa/Vulkan/OpenGL research |
| `drivers/` | Device-specific driver integration research |
| `bridges/` | Android service/API bridges |
| `firmware/` | Firmware provenance and import policy; no firmware committed |
| `tools/` | Build, audit and diagnostic scripts |
| `docs/` | Architecture, feasibility and device documentation |
| `licenses/` | Third-party license texts |
| `tests/` | Automated and device tests |
| `.github/` | Issue templates, workflows and PR template |

## Roadmap

Read [ROADMAP.md](ROADMAP.md). The first engineering milestone is a read-only feasibility audit, not runtime implementation. The experience track may progress independently if it does not depend on proprietary ColorOS assets.

## Contributing

Contributions are welcome after reading [CONTRIBUTING.md](CONTRIBUTING.md), [AGENTS.md](AGENTS.md), and [AI_AGENTS.md](AI_AGENTS.md). Please open an issue before large architectural changes. Do not submit firmware, proprietary APKs, signing keys, personal data or unlicensed assets.

## Security

See [SECURITY.md](SECURITY.md). Do not report exploitable vulnerabilities in public issues.

## License

Original ColorDroid code is intended to be licensed under [Apache License 2.0](LICENSE), unless a file or directory states otherwise. Third-party components retain their own licenses and notices. See [THIRD_PARTY.md](THIRD_PARTY.md).

## Disclaimer

ColorDroid is an independent community project and is not affiliated with, endorsed by, or sponsored by OPPO, Google, Android, Huawei, Mesa, OpenHarmony, RikkaApps or the maintainers of referenced projects. ColorOS and OPPO are trademarks of their respective owners. Android is a trademark of Google LLC.
