# ColorDroid Roadmap

> **Project direction:** Build an independently implemented Android experience inspired by the interaction design and product concepts of OPPO ColorOS 15, while preserving Android platform boundaries, original implementation, and third-party licensing requirements.
>
> This roadmap is a phased delivery plan, not a promise that every ColorOS capability can be reproduced on every Android device. The initial validation target is the Google Pixel 8a (Tensor G3, Mali-G715, 8 GB RAM, 128 GB storage). Verify the actual device build and capabilities before making compatibility claims.

## Product vision

ColorDroid aims to provide a cohesive, polished Android experience with:
- A shared design system and motion language.
- A launcher and theme engine.
- Settings-like and quick-control experiences within Android's supported APIs.
- A suite of independently developed everyday applications.
- Contextual activity surfaces inspired by Aqua Dynamics.
- Optional, narrowly scoped Shizuku operations where technically verified and explicitly authorized.
- Reproducible integration and device testing on the Pixel 8a.

**Design reference:** [OPPO ColorOS 15](https://www.oppo.com/en/coloros15/).

ColorDroid may study publicly observable interaction patterns and independently recreate comparable functionality. It must not copy or redistribute proprietary OPPO source code, firmware, APKs, icons, fonts, artwork, trademarks, or other protected assets without permission. Use original code and assets with documented provenance.

## Architecture tracks

### Track A — ColorDroid Android experience

The primary product track. Build an installable Android application suite using public Android SDK/NDK capabilities, original UI components, and clearly declared permissions. Where Android does not allow an ordinary application to replace or control a system surface, provide an honest in-app alternative and document the limitation.

### Track B — Platform integration and userspace runtime research

A separate, feasibility-gated research track covering Shizuku, Android platform boundaries, userspace runtime concepts, firmware dependencies, kernel interfaces, and graphics drivers.

Track B must not block ordinary Track A application work unless a feature explicitly depends on it. No runtime, firmware, or GPU-driver implementation is implied by this roadmap. The Phase 0 audit must establish technical and licensing prerequisites before any such work is authorized.

## Delivery principles

1. **Audit before implementation.** Phase 0 is the technical and licensing gate.
2. **Design system before app proliferation.** Shared tokens and components must precede individual app implementations.
3. **Public APIs first.** Prefer stable Android SDK APIs; document permission and fallback behavior.
4. **No false system-level claims.** A launcher or companion app is not a ColorOS ROM and cannot replace Android SystemUI or privileged services by itself.
5. **Shizuku is optional.** Integrate only for individually verified operations; never treat it as root or a universal privilege bypass.
6. **Original implementation and assets.** Maintain per-component provenance and comply with licenses.
7. **Pixel 8a evidence.** Mark a feature device-verified only after recording the tested Android build, steps, and results.
8. **No scope inflation.** A phase is complete only when its exit criteria are met.

## Milestones

| Phase | Name | Main deliverable | Status |
|---|---|---|---|
| 0 | Technical Feasibility & Source Audit | Evidence-backed feasibility, platform, Shizuku, and licensing report | **Complete** — three independent audits integrated (`docs/audit/MASTER_BLOCKERS_REGISTER.md`); Shizuku formally deferred (PHASE_7) |
| 1 | Design System & ColorDroid UI Foundation | Original design tokens, components, typography, themes, and motion foundations | **Delivered** — `:designsystem` module; token consolidation completed in the stabilization program |
| 2 | Launcher + Theme Engine | Installable launcher prototype and user-controlled theme engine | **Delivered** — with the audit-corrected wiring (factory, home intent, live search, theme engine); device validation pending |
| 3 | Settings + Control Center | Settings companion surfaces and supported quick-control experience | **Delivered** — real writes behind WRITE_SETTINGS, honest handoff labels |
| 4 | Gallery + File Manager + Notes | Three independently implemented productivity/media applications | **Delivered** — contextual media permissions; SAF listing bug fixed in stabilization |
| 5 | Clock + Weather + Music | Clock, weather, and music applications | **Delivered** — honest no-provider weather; alarms/playback deferred |
| 6 | Aqua Dynamics + Motion Engine | Contextual activity surface and shared motion/transition system | **Delivered** — capsule + Compose tests; system-wide dynamic island documented as not feasible |
| 7 | Shizuku Bridge | Optional permission-aware bridge for individually verified operations | **Deferred** (PHASE_7_SHIZUKU_DEFERRED.md) |
| 8 | Integration & Pixel 8a Validation | Integrated build, compatibility matrix, test evidence, and release-readiness report | **Partial** — integration, 101 unit tests, CI and SBOM complete; **device validation BLOCKED** (no Pixel 8a attached, Phase 0.6) |

---

## Phase 0 — Technical Feasibility & Source Audit

**Goal:** Establish what can actually be built on the target device, what requires elevated or platform-level access, and what can legally be reused.

This phase is READ-ONLY. No APK, runtime, firmware, Shizuku integration, or GPU driver implementation is authorized by the audit itself.

### Workstreams

1. **Droidmony v0.2.0**
   - Inspect architecture, source tree, build system, dependencies, scripts, process model, and platform assumptions.
   - Record exact upstream revision and identify reusable concepts versus platform-specific code.
2. **iDroid provenance**
   - Identify the exact upstream implementation, maintainers, source lineage, revision, and license.
   - Mark provenance or licensing as unresolved if evidence is insufficient.
3. **Pixel 8a platform**
   - Record actual Android build/API, kernel, GPU driver, Vulkan capabilities, memory constraints, and relevant public SDK/NDK boundaries.
   - Distinguish measured device facts from generic Tensor G3 documentation.
   - Evaluate PanVK against the actual Mali-G715 kernel driver/UAPI; do not assume compatibility.
   - Evaluate Zink only where a compatible Vulkan backend exists.
4. **Shizuku**
   - Inspect official API behavior, service lifecycle, permissions, ADB requirements, supported operations, and Android-version limitations.
   - Distinguish public SDK, ADB, Shizuku, root, and platform privileges.
5. **ColorOS feature feasibility**
   - Classify each desired feature as ordinary-app feasible, permission-dependent, Shizuku candidate, platform/privileged integration, proprietary dependency, or unknown.
6. **Licensing and security**
   - Verify exact revisions, per-component licenses, notices, redistribution obligations, provenance, and security risks.
   - Do not infer dependency licensing from a parent repository's license.

### Deliverables

- Droidmony architecture and dependency report.
- iDroid provenance and licensing report.
- Pixel 8a platform/GPU/Vulkan feasibility report.
- Shizuku capability and permission matrix.
- ColorOS-inspired feature feasibility matrix.
- Third-party licensing and security matrix.
- Recommended architecture and prioritized blockers.

### Exit criteria

- All six specialist workstreams have submitted evidence-backed findings.
- Unknowns and unsupported assumptions are explicitly identified.
- No unresolved license is silently treated as approved for reuse.
- PanVK/Tensor G3 compatibility is not claimed without direct evidence.
- The owner has reviewed the report and explicitly authorized the next implementation phase.

---

## Phase 1 — Design System & ColorDroid UI Foundation

**Goal:** Establish the visual and interaction foundation shared by every ColorDroid surface.

### Scope

- Define original ColorDroid brand and visual identity.
- Establish color roles and semantic design tokens.
- Define light/dark themes and dynamic theme behavior where supported.
- Define typography scale, weights, line heights, and text hierarchy.
- Define spacing, sizing, corner radii, elevation, borders, and surfaces.
- Build reusable Compose UI components and layout primitives.
- Define icon rules and original icon asset pipeline.
- Establish motion principles, durations, easing, spring behavior, and reduced-motion handling.
- Define responsive behavior, edge-to-edge layout, system-bar treatment, and display cutout handling.
- Establish accessibility standards: contrast, touch targets, semantics, screen-reader labels, and scalable text.
- Create component previews and a small visual reference gallery.
- Document design decisions and component ownership.

### Deliverables

- ColorDroid design tokens and theme implementation.
- Reusable UI component library.
- Typography, iconography, spacing, and motion specifications.
- Accessibility and responsive-layout baseline.
- Preview/demo screen showing the supported component set.

### Exit criteria

- Components use shared tokens rather than duplicated hard-coded styling.
- Light and dark themes render consistently.
- Accessibility checks and Compose previews are reviewed.
- No proprietary OPPO assets are bundled.
- Foundation is approved before Launcher and application screens expand.

---

## Phase 2 — Launcher + Theme Engine

**Goal:** Deliver the first user-facing ColorDroid home experience.

### Launcher scope

- Home screen and configurable app grid.
- App drawer and app search.
- App shortcuts and folders where supported.
- Adaptive icon support and original icon treatment.
- Wallpaper selection and home-screen presentation.
- Widget hosting using supported Android mechanisms.
- Gesture navigation within launcher capabilities.
- Default launcher role request and safe fallback to the existing launcher.
- State persistence and restoration.

### Theme Engine scope

- ColorDroid theme presets.
- Light/dark/system theme selection.
- Wallpaper-aware colors where supported by Android.
- Icon shape and launcher icon presentation options.
- Home-screen grid, icon size, labels, and spacing preferences.
- Theme preview and apply flow.
- Versioned preferences and migration-safe persistence.

### Deliverables

- Installable launcher prototype.
- Theme engine integrated with the Phase 1 design system.
- User settings and reset behavior.
- Launcher permission/role explanation and fallback behavior.

### Exit criteria

- User can set and restore ColorDroid as the default launcher.
- Home screen, app drawer, folders, and supported widgets function reliably.
- Theme preferences persist across process death and device restart.
- No claim is made that a launcher can replace lock screen, SystemUI, or OEM framework behavior.

---

## Phase 3 — Settings + Control Center

**Goal:** Provide a cohesive settings companion and quick-control interface while respecting Android's system boundaries.

### Settings scope

- ColorDroid settings home and category navigation.
- Display and theme preferences.
- Sound and haptics preferences exposed by supported APIs.
- App and notification guidance.
- Privacy and permissions status.
- Storage overview using permitted APIs.
- Battery information where exposed by Android.
- About ColorDroid, diagnostics, version, and open-source notices.
- Deep links into Android Settings for controls that cannot be changed directly.

### Control Center scope

- Original quick-control panel design.
- Brightness control only through supported APIs or system-owned UI handoff.
- Wi-Fi, Bluetooth, flashlight, rotation, and other controls only where the target Android version exposes a permitted mechanism.
- Media controls using supported media-session APIs.
- Clear state, permission, and unavailable-control presentation.
- Accessibility and one-handed interaction.

### Platform boundary

An ordinary application cannot replace Android's privileged SystemUI or Notification Shade. The ColorDroid Control Center is an in-app/launcher-accessible companion surface unless a separately authorized platform integration is proven feasible. Shizuku must not be assumed to grant arbitrary controls.

### Deliverables

- Settings companion application/surface.
- Control Center prototype with explicit capability detection.
- Android Settings handoff and unavailable-feature fallbacks.
- Permission and API compatibility documentation.

### Exit criteria

- Every control is backed by a verified API or clearly presented as unavailable.
- No hidden API or privilege bypass is introduced without separate review.
- Settings navigation, state, and fallback flows pass functional tests.

---

## Phase 4 — Gallery + File Manager + Notes

**Goal:** Deliver three independent applications using the shared design system.

### Gallery

- MediaStore-based image/video discovery.
- Albums and collections.
- Image/video viewer.
- Sorting, filtering, favorites, and search.
- User-approved media access and Android photo-picker integration where appropriate.
- Basic editing only if implemented with clear non-destructive behavior.
- No cloud upload by default.

### File Manager

- Storage overview and user-visible locations.
- SAF-based access to user-selected directories.
- Downloads and common file categories where permitted.
- File browsing, search, sorting, copy, move, rename, and delete with confirmation.
- MIME-aware open/share flows.
- Explicit handling of scoped-storage restrictions.

### Notes

- Create, edit, archive, pin, and delete notes.
- Folders or labels.
- Checklist and basic rich text.
- Search and sorting.
- Local-first persistence.
- Backup/export only with explicit user action and documented format.

### Deliverables

- ColorDroid Gallery.
- ColorDroid Files.
- ColorDroid Notes.
- Shared navigation, typography, empty states, error handling, and accessibility.

### Exit criteria

- Each app works independently and handles lifecycle/state restoration.
- Storage access follows Android's scoped-storage and SAF model.
- Destructive actions require clear confirmation.
- Local data behavior and export semantics are documented.
- No unnecessary broad storage permissions are requested.

---

## Phase 5 — Clock + Weather + Music

**Goal:** Complete the first suite of everyday utility applications.

### Clock

- Alarm creation, editing, enable/disable, and deletion.
- Timer and stopwatch.
- World clock.
- Correct time-zone and daylight-saving handling.
- Notifications and exact-alarm behavior only where permitted and justified.
- Reboot and permission-state handling.

### Weather

- Current conditions and forecast views.
- Hourly and daily forecast.
- Location search and manual location selection.
- Location permission requested only when the user enables location-based weather.
- Provider abstraction, attribution, rate-limit handling, and network error states.
- No invented weather data when offline or unavailable.

### Music

- Local media discovery through permitted media APIs.
- Library, albums, artists, playlists, and queue.
- Playback controls and media session integration.
- Audio focus and interruption handling.
- Notification and lock-screen controls using supported Android media APIs.
- Background playback service only when justified by the playback model.

### Deliverables

- ColorDroid Clock.
- ColorDroid Weather.
- ColorDroid Music.
- Provider, permission, offline, and lifecycle documentation.

### Exit criteria

- Alarm, timer, playback, and notification behavior is validated on the target Android build.
- Weather source and attribution are documented.
- Audio focus, interruptions, and background lifecycle are tested.
- Permission requests are contextual and minimal.

---

## Phase 6 — Aqua Dynamics + Motion Engine

**Goal:** Add a shared motion system and contextual activity surface inspired by the interaction concept of Aqua Dynamics.

### Motion Engine

- Shared transition and animation primitives.
- Consistent easing and spring configurations.
- Gesture-driven transitions where appropriate.
- Interruptible and lifecycle-aware animations.
- Reduced-motion and accessibility support.
- Performance profiling on Pixel 8a.
- No unnecessary perpetual animations or battery-intensive polling.

### Aqua Dynamics-inspired surface

- Compact contextual activity presentation.
- Music playback state.
- Timer and stopwatch state.
- Selected ongoing app activities where public APIs permit.
- Expand/collapse interaction and contextual actions.
- Notification/foreground-service integration only where justified and permitted.
- Graceful behavior when an activity source is unavailable.

### Platform boundary

A normal application cannot reproduce every OEM-level dynamic island, lock-screen, notification, or SystemUI integration. Scope the feature to surfaces and lifecycle hooks available to an ordinary Android app. Any deeper integration requires separate feasibility and security approval.

### Deliverables

- Shared Motion Engine.
- Aqua Dynamics-inspired component.
- Activity-source interface and lifecycle rules.
- Performance and accessibility report.

### Exit criteria

- Animations remain responsive and interruptible.
- No persistent high-frequency polling is required.
- Supported activity sources work through documented APIs.
- Unsupported system-wide behavior is explicitly excluded.

---

## Phase 7 — Optional Shizuku Bridge

**Goal:** Add a narrow, optional bridge only for operations proven feasible and useful by Phase 0 and later device tests.

### Preconditions

- Phase 0 audit completed and reviewed.
- Each proposed operation has a documented API, permission, and security assessment.
- Official Shizuku API version and license are verified.
- The owner explicitly authorizes the concrete integration scope.

### Scope

- Isolated Shizuku client/service boundary.
- Runtime detection of Shizuku availability and service state.
- Explicit user authorization and revocation handling.
- Per-operation capability checks.
- Least-privilege operation allowlist.
- Timeout, failure, and service-disconnect handling.
- No-Shizuku fallback for every feature that can operate without it.
- Security logging that avoids sensitive user data.

### Exclusions

- No root claims.
- No arbitrary shell execution interface.
- No permission bypass.
- No silent settings modification.
- No attempt to replace system framework, SystemUI, vendor HALs, or signature permissions.
- No operation added solely because it appears technically interesting.

### Deliverables

- Optional Shizuku integration module.
- Operation-by-operation capability matrix.
- Permission, threat, and failure-mode documentation.
- Tests with Shizuku available, unavailable, denied, and revoked.

### Exit criteria

- Every exposed operation has a verified use case and permission boundary.
- The app remains functional without Shizuku wherever possible.
- Authorization is explicit and revocation is handled safely.
- Security and licensing review passes.

---

## Phase 8 — Integration & Pixel 8a Validation

**Goal:** Integrate approved modules and establish reproducible device-level quality.

### Integration

- Confirm module boundaries and shared design-system usage.
- Define application navigation and inter-app handoffs.
- Verify versioned preferences, persistence, and migrations.
- Review permission prompts and onboarding.
- Verify app identity, package IDs, versioning, and build configuration.
- Prepare debug and release build variants without storing signing secrets in the repository.
- Ensure third-party notices and licenses are included where required.

### Pixel 8a validation

Record the exact tested device/build details while redacting unique identifiers:
- Android version, API level, build fingerprint with sensitive portions redacted.
- Kernel version.
- GPU and graphics driver information.
- Vulkan capabilities where relevant.
- Available memory and storage baseline.

Test:
- Install, update, launch, upgrade, and uninstall.
- Default launcher selection and fallback.
- Rotation, display scaling, font scaling, and edge-to-edge behavior.
- Permissions granted, denied, and revoked.
- Process death, reboot, and state restoration.
- Battery, background execution, and thermal behavior.
- Accessibility and reduced-motion behavior.
- Offline and network-failure behavior.
- Crash recovery and data integrity.
- Performance and memory use under realistic multitasking.

### Runtime and graphics research boundary

Runtime, PanVK, Zink, firmware, kernel, and vendor-driver work remains a separate research track. Phase 8 does not imply those components exist or are compatible. Any later runtime or driver milestone requires a separate proposal, evidence, and explicit authorization.

### Deliverables

- Integrated debug build and reproducible build instructions.
- Pixel 8a test report and known-limitations list.
- Permission and privacy review.
- Dependency/license inventory.
- Performance and stability report.
- Release-readiness recommendation.

### Exit criteria

- Required tests have recorded results; unrun tests are clearly marked.
- No critical data-loss, permission, or security defect remains unresolved.
- Supported features are verified on the actual Pixel 8a build.
- Known limitations and unsupported system-level features are documented.
- Owner reviews and explicitly authorizes any public release.

---

## Separate research backlog — Runtime and graphics

This backlog is deliberately not assigned an implementation phase in the ColorDroid Experience sequence.

Potential investigations:
- Droidmony and iDroid architecture/provenance.
- ARM64 userspace execution and process isolation.
- Android sandbox, SELinux, namespaces, seccomp, Binder, and filesystem boundaries.
- Kernel interfaces and hardware bridges.
- Mali-G715/Tensor G3 Vulkan feasibility.
- PanVK and Zink dependency/compatibility analysis.
- Firmware and vendor component requirements.

**Gate:** No runtime, firmware, kernel, or GPU-driver implementation begins until the relevant feasibility, licensing, security, and device evidence is reviewed and the owner separately authorizes the exact scope.

## Status vocabulary

- **Not started** — no implementation or audit evidence yet.
- **Authorized** — owner approved the phase; work has not necessarily started.
- **Researching** — evidence collection is in progress.
- **Blocked** — a dependency, permission, legal, or feasibility issue prevents progress.
- **Prototype** — experimental implementation exists; not production-ready.
- **Implemented** — code exists and scoped tests pass.
- **Verified on Pixel 8a** — tested on a recorded Pixel 8a build with reproducible evidence.
- **Released** — published with source, notices, build information, and known limitations.

A phase must not be marked complete merely because its documentation exists. Use its exit criteria and evidence.

## Immediate next actions

1. Execute the authorized, read-only Phase 0 audit through ORCA DEV.
2. Review and resolve Phase 0 blockers with the owner.
3. Define and approve the Phase 1 design-system brief.
4. Implement the design foundation before building individual app screens.
