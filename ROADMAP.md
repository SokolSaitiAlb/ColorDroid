# ColorDroid roadmap

This roadmap is a research and delivery plan, not a guarantee that every proposed capability is technically or legally achievable. Scope is gated by evidence, device compatibility, security and license review.

## Product tracks

### Track A — ColorOS-inspired Android experience
An independently implemented app and set of surfaces inspired by publicly observable design patterns. Use original code and properly licensed assets. Do not redistribute ColorOS firmware, proprietary apps, icons, fonts or artwork without permission.

### Track B — Android userspace runtime research
Investigate whether selected Linux/Android userspace components can execute in a constrained environment on stock Android without root or a traditional virtual machine. This is not equivalent to running the ColorOS operating system or OPPO's privileged framework.

The tracks may proceed independently. Track B must pass feasibility gates before significant implementation.

## Milestones

| Phase | Scope | Deliverable | Exit criteria |
|---|---|---|---|
| 0 | Research and feasibility | FEASIBILITY_REPORT.md | Evidence-backed answers for Android boundaries, ColorOS dependencies, Shizuku, Tensor G3/Mali and licenses |
| 1 | Repository foundation | Policies and project docs | Structure, license scope, notices and contributor workflow reviewed |
| 2 | Android host application | Installable diagnostic shell | Builds, installs on Pixel 8a, reports device/API capabilities |
| 3 | ColorOS-inspired experience | Original UI prototype | Navigation, settings-like surfaces and accessibility tests work without proprietary assets |
| 4 | Optional Shizuku bridge | Permission-aware integration | Explicit authorization, supported-operation list and no-Shizuku fallback |
| 5 | Runtime proof of concept | Narrow ARM64 userspace experiment | Demonstrates one explicitly scoped workload with isolation and reproducible tests |
| 6 | Graphics research | GPU feasibility report / prototype | Exact kernel UAPI and Vulkan capability evidence; no assumptions from GPU family alone |
| 7 | Hardware bridge research | Individual bridge prototypes | Each bridge has a permission model, compatibility matrix and test evidence |
| 8 | Runtime integration | Experimental environment, only if feasible | Defined workload starts/stops reliably and passes security/license review |
| 9 | Stabilization | Benchmark and compatibility report | Reproducible tests, memory/performance data and known-limitations list |
| 10 | Experimental release | v0.1.0 or later | Release artifacts, source, notices, security review and device evidence |

## Phase details

### Phase 0 — Research and feasibility (first engineering priority)

Read-only research tasks:

1. **Droidmony audit**
   - Inspect v0.2.0 source, build scripts, process model, syscalls, Binder, graphics and device bridges.
   - Map each dependency to the upstream revision and license.
   - Separate general Linux userspace mechanisms from HarmonyOS-specific implementation.
2. **iDroid lineage**
   - Identify the exact upstream project and revision referenced by Droidmony.
   - Verify its license and which ideas/code are actually used.
3. **Android host constraints**
   - Document Android app sandbox, SELinux, namespaces, seccomp, Binder, storage scopes, executable-memory policy and background execution limits for the target Android build.
   - Identify what is possible through public SDK, NDK, ADB and Shizuku separately.
4. **ColorOS dependency analysis**
   - Identify which desired experience features can be independently recreated.
   - Identify services that depend on OPPO framework, signature permissions, vendor HALs or proprietary firmware.
   - Do not assume firmware redistribution or compatibility.
5. **Pixel 8a GPU**
   - Capture device build fingerprint (redact unique identifiers), kernel version/configuration where available, GPU driver, Vulkan extensions and memory interfaces.
   - Compare PanVK requirements with the actual Tensor G3 kernel driver/UAPI.
   - Treat Turnip as Adreno-specific and not the target Pixel GPU path.
6. **License review**
   - Inspect exact source files and build-time dependencies.
   - Record SPDX identifiers, notices, patches and distribution obligations.

**Phase 0 exit:** a feasibility report classifying each target feature as feasible on public APIs, feasible with user-authorized ADB/Shizuku, research-only, requires OEM/firmware/kernel changes, or blocked/unknown. No runtime implementation should be approved based on speculation.

### Phase 1 — Repository foundation

- Maintain documentation and directory boundaries.
- Add issue/PR templates and lightweight documentation checks.
- Establish license and third-party review process.
- Do not create empty modules that imply implemented functionality.

### Phase 2 — Android host application

- Kotlin and Jetpack Compose are candidate technologies.
- Add app skeleton, capability diagnostics, permission state and log export with privacy controls.
- Record minimum SDK and target SDK only after build/toolchain selection.
- Validate install, startup, lifecycle and uninstall on Pixel 8a.

### Phase 3 — ColorOS-inspired experience

- Define original design system and interaction references.
- Prototype home/launcher-like surface, settings, quick controls and widgets as an ordinary app.
- Clearly label unavailable system-level functions.
- Do not impersonate ColorOS or use proprietary OPPO assets.

### Phase 4 — Shizuku integration

- Prefer the official Shizuku API and verify its current license/version.
- List each operation and required permission.
- Handle service stopped, permission denied, unsupported Android version and revoked authorization.
- Never imply Shizuku is root or can grant arbitrary system privileges.

### Phase 5 — Runtime proof of concept

- Start with a narrowly scoped, non-privileged ARM64 workload.
- Evaluate ELF loading, dynamic linking, syscall boundary, process lifecycle and filesystem isolation.
- Do not execute untrusted binaries.
- Define resource limits and cleanup behavior.
- Do not claim a general Linux or ColorOS runtime from a single successful demo.

### Phase 6 — Graphics research

- Establish baseline Android Vulkan/OpenGL capabilities first.
- Evaluate PanVK against the actual Mali-G715/Tensor G3 kernel interface.
- Assess Zink only where a compatible Vulkan implementation exists.
- Do not target Turnip for Mali.
- Benchmark correctness, frame pacing, GPU memory and stability; avoid kernel modifications in the no-root app.

### Phase 7 — Hardware bridge research

Investigate display, input, audio, camera, sensors and vibration independently. Each bridge needs an explicit API boundary, permission analysis, fallback and test plan. Some functionality may remain unavailable to ordinary applications.

### Phase 8 — Runtime integration

Proceed only if Phase 0 and individual prototypes show a legal and technically viable route. Define exactly which guest components are supported. Do not describe the result as full ColorOS unless the full platform compatibility is independently demonstrated.

### Phase 9 — Stabilization

- Pixel 8a test matrix across supported Android builds.
- CPU, memory, GPU, storage, battery and thermal profiling.
- Lifecycle, crash recovery and data cleanup.
- Security review and dependency/license audit.
- Publish known limitations and reproducible test steps.

### Phase 10 — Experimental release

A release must include source revision, build instructions, supported-device matrix, third-party notices, license texts, security contact and known limitations. Version 1.0 is not scheduled until compatibility and maintenance criteria are met.

## Immediate next actions

1. Complete Phase 0 source and device audit.
2. Capture Pixel 8a build/kernel/GPU/Vulkan facts.
3. Produce a ColorOS feature feasibility matrix.
4. Decide the first narrow Android host-app prototype.
5. Only then authorize implementation.

## Status vocabulary

- **Not started** — no work or evidence yet.
- **Researching** — evidence collection in progress.
- **Blocked** — dependency or feasibility issue prevents progress.
- **Prototype** — experimental implementation, not supported.
- **Implemented** — code exists and basic tests pass.
- **Verified on Pixel 8a** — tested on the named device/build with evidence.
- **Released** — published with source and notices.

Do not mark a milestone complete based on documentation alone when the exit criteria require a working prototype.
