# ADR-0001: Product Direction — No-Root APK First, Deeper Platform Research Later

- **Status:** Accepted
- **Date:** 2026-12-30
- **Decision owner:** Project owner
- **Scope:** Product sequencing and architecture for ColorDroid

## Context

ColorDroid uses OPPO ColorOS 15 as a design and feature reference. The project has two broad areas of work:

1. An independently implemented Android experience with a launcher, shared design system, and companion applications.
2. Deeper platform research involving privileged Android integration, userspace runtime concepts, firmware dependencies, kernel interfaces, and graphics drivers.

The project needs a clear delivery order that produces a useful installable result early, without prematurely committing to technically or legally uncertain system-level work.

## Decision

The project will follow **Option C: build the no-root Android APK experience first, then conduct a deeper platform-integration research track**.

The approved sequence is:

1. **Phase 0 — Technical Feasibility & Source Audit:** Complete the already authorized read-only audit. This is an initial feasibility and licensing gate, not authorization to implement runtime, drivers, firmware, or privileged system modifications.
2. **Phase 1 — Design System & ColorDroid UI Foundation:** Establish original design tokens, components, themes, typography, accessibility, and motion foundations.
3. **Phase 2 — Launcher + Theme Engine:** Build the first installable no-root user-facing experience.
4. **Phase 3 — Settings + Control Center:** Implement companion surfaces using supported Android APIs, with clear system-boundary fallbacks.
5. **Phase 4 — Gallery + File Manager + Notes:** Build the first productivity/media application group.
6. **Phase 5 — Clock + Weather + Music:** Build the utility and media application group.
7. **Phase 6 — Aqua Dynamics + Motion Engine:** Add contextual activity UI and shared motion behavior within ordinary-app capabilities.
8. **Phase 7 — Optional Shizuku Bridge:** Include only operations verified by the audit, individually justified, permission-aware, and useful to the no-root application. Shizuku is not root and is not a universal privilege bypass. If no suitable operation is verified, this phase may be reduced or skipped.
9. **Phase 8 — Integration & Pixel 8a Validation:** Integrate and validate the no-root ColorDroid APK/application suite on the actual Pixel 8a. Record build details, compatibility, performance, permissions, accessibility, and known limitations.
10. **Post-APK research — Deeper Platform Integration:** Only after Phase 8 has produced a reviewed and validated no-root milestone, prepare a separate research proposal for deeper Android/platform integration. This proposal may investigate system-image approaches, platform signing requirements, AOSP/OEM boundaries, kernel and vendor interfaces, runtime feasibility, firmware dependencies, and graphics-driver feasibility. It is research-only until a separate scope and authorization are approved.

## Explicit sequencing rule

The initial no-root APK is the first product milestone. Deeper platform integration is deferred until after the Phase 8 validation and owner review.

The Phase 0 audit may investigate deeper platform constraints now because those findings inform architecture and prevent invalid assumptions. However, that investigation does not authorize implementation of a runtime, firmware import, kernel changes, GPU drivers, system image, or privileged services.

The Shizuku bridge remains an optional capability inside the no-root product track. It must not become a dependency for the basic launcher or application suite.

## Alternatives considered

- **System-level integration first:** Rejected because it creates early dependence on OEM-specific components, privileged access, firmware, and unresolved hardware/driver questions before a working product exists.
- **Parallel full implementation of APK and runtime:** Rejected for the initial delivery because it increases scope and makes it harder to isolate platform risks.
- **No-root APK only, with no future platform research:** Rejected because the project owner wants to preserve a long-term path for deeper research after the first application milestone.

## Consequences

### Positive

- A useful installable product can be delivered without requiring root.
- UI and application work can progress using public Android APIs.
- Platform-specific limitations can be isolated behind capability checks and optional bridges.
- Runtime and driver work cannot silently become assumed prerequisites for the application suite.
- The Pixel 8a provides a concrete device-validation target.

### Constraints and risks

- A normal APK cannot replace Android SystemUI, framework services, vendor HALs, or signature-protected capabilities.
- Shizuku grants only the operations permitted by its service identity and Android version.
- Some ColorOS behaviors may remain approximations or be unavailable without OEM/platform integration.
- Deeper platform research may conclude that some goals are infeasible, unsafe, legally unavailable, or unsuitable for the Pixel 8a.
- No proprietary OPPO code, firmware, applications, artwork, fonts, or other assets may be redistributed without appropriate rights.

## Acceptance criteria

This decision is considered followed when:

- Phase 0 is completed and reviewed before implementation scope is finalized.
- The first product milestone is an independently implemented no-root Android APK.
- Shizuku is optional and operation-specific.
- Phase 8 validation is completed and reviewed on the Pixel 8a.
- A separate owner-approved proposal exists before deeper platform implementation begins.

## References

- [ColorOS 15 official product reference](https://www.oppo.com/en/coloros15/)
- [ColorDroid roadmap](../../ROADMAP.md)
- [ColorDroid agent instructions](../../AGENTS.md)
