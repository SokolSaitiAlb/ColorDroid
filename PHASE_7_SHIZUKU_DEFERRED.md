# ColorDroid Phase 7 — Shizuku Bridge: DEFERRED (Decision Record)

**Project:** ColorDroid (`C:\Users\AlbKe\orca\ColorDroid`)
**Phase:** 7 — Optional Shizuku Bridge
**Date:** 2027-01-01
**Decision:** DO NOT IMPLEMENT — formally deferred, with documented rationale.
**Input:** ColorDroid Phase 0 Specialist 4 (Shizuku Feasibility Audit), ADR-0001, `ROADMAP.md`, `AGENTS.md`.

---

## 1. Recommendation

**ColorDroid will NOT integrate Shizuku in the initial product (Phases 1–8 / RC).** Shizuku remains a documented future option, gated on explicit owner approval, a separate scoped workstream, and demonstrated Android 17 compatibility. The core application is fully functional without Shizuku — every Phase 2–6 feature operates through public Android APIs or honest capability detection with graceful fallback.

## 2. Rationale (from the Phase 0 audit — Specialist 4)

| Dimension | Finding | Bearing on ColorDroid |
|---|---|---|
| **Not root** | ADB mode = shell UID 2000, not UID 0; root mode requires a rooted device (excluded by ADR-0001) | Shizuku cannot deliver anything beyond shell-level operations |
| **Not universal** | Signature permissions and SELinux remain out of reach; system-server checks still apply | Shizuku does not expand ColorDroid's permission envelope |
| **No Android 17 claim** | Upstream latest release 13.1.5 (2023-09) predates Android 14–17; upstream docs contain no Android 17 statement | Compatibility for the target platform is unproven |
| **High setup friction** | Developer options + wireless debugging + pairing + per-reboot restart; OEM workarounds (MIUI/ColorOS/Flyme/EMUI/Sony) | Unacceptable friction for a mainstream APK |
| **Reboot persistence failure** | Non-root wireless/USB mode must be re-established after every reboot | Features depending on Shizuku silently break after reboot |
| **License surfaces** | Shizuku app: Apache-2.0 **+ §6 branding restrictions** (no reuse of icon/name/packageId/permissions); Shizuku-API library: MIT; HSSkyBoy fork includes a GPL-3.0-or-later component (`BridgeConstants.java`) | Bundling/rebranding is prohibited; fork adoption risks GPL contamination |
| **Added attack surface** | A privileged IPC bridge ColorDroid would own and be responsible for | Unjustified pre-MVP |
| **Fork risk** | HSSkyBoy fork targets SDK 37 but is unofficial, unverified, and requires `WRITE_SECURE_SETTINGS` for boot persistence | Not a safe dependency |

## 3. Concrete user benefit re-evaluation

No Phase 2–6 feature requires Shizuku:
- **Launcher/theme:** public Android APIs (RoleManager, PackageManager, LauncherApps, AppWidgetHost-deferred).
- **Settings/Control Center:** supported public APIs or honest Settings handoff.
- **Gallery/Files/Notes:** MediaStore + SAF; no elevated operations needed.
- **Clock/Weather/Music:** no Shizuku-dependent capability.
- **Aqua Dynamics:** in-app capsule; notification listener is a separately-gated opt-in, not a Shizuku capability.

**Conclusion:** Shizuku provides no concrete user benefit for the current product scope. Integrating it would add setup friction, an unverified Android 17 dependency, licensing complexity, and an expanded attack surface — for zero functional gain in the implemented feature set.

## 4. Conditions for future re-evaluation (all must hold)

1. A concrete, documented use case that public APIs cannot satisfy.
2. Upstream Shizuku ships a release explicitly supporting Android 17 (API 37) — verified.
3. The official RikkaApps artifacts are used (not the HSSkyBoy fork) to avoid the GPL-3.0-or-later component.
4. Each proposed operation has an independently verified permission and security assessment.
5. A separate ADR documents the scope, allowlist, and failure modes.
6. The owner explicitly authorizes the scoped workstream.

## 5. Repository impact

- No Shizuku dependency added to `app/build.gradle.kts`.
- No Shizuku permissions declared in `AndroidManifest.xml`.
- `bridges/` module remains documentation-only (placeholder per repo structure), matching "optional Shizuku bridge" in `docs/ARCHITECTURE.md` and Phase 7's deferred status in `ROADMAP.md`.
- `THIRD_PARTY.md` already records Shizuku as reference-only — no change needed.

## 6. Status

**DEFERRED.** This decision is consistent with ADR-0001 (Shizuku optional, not a dependency of the basic launcher or application suite) and the Phase 0 audit's Specialist 4 recommendation.

---
*No Git operations were performed. No Shizuku code was written.*