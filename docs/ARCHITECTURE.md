# Architecture overview

## Current state (updated during the stabilization program)

Two modules are **implemented**: `:designsystem` (original ColorDroid design tokens — color/spacing/shape/elevation/motion/type — plus the Compose `ColorDroidTheme` and shared components) and `:app` (launcher with home grid/dock/drawer/search/folders behind a sealed overlay state machine, theme engine over DataStore-backed settings, settings + Control Center with honest capability handoffs, gallery/files/notes/clock/weather/music, manual DI via `viewModelFactory` in `MainActivity` with a process-wide cached Room singleton). Persistence is Room v1 (workspace + notes, schema JSONs exported under `app/schemas/`) plus DataStore preferences. 101 unit tests cover the data, domain and Compose layers; CI builds, tests, lints and generates a CycloneDX SBOM. The remaining modules below (runtime, container, graphics, drivers, bridges, firmware) are **research-only placeholders** — see `docs/audit/MASTER_BLOCKERS_REGISTER.md` for verified status per claim.

## Separation of concerns

### Host application
A normal Android application responsible for onboarding, capability detection, user-facing controls, logs and lifecycle management. It must remain useful when optional services are unavailable.

### Experience layer
Original UI components that reproduce selected interaction concepts without copying proprietary ColorOS source, branding or assets. System-wide replacement of Android UI is out of scope for a normal third-party app.

### Optional privileged bridge
A narrowly scoped Shizuku client. Every privileged operation must be documented, user-authorized and guarded by runtime permission checks. The app must offer a safe fallback.

### Runtime research
A future native subsystem for a defined userspace workload. It must have explicit process, filesystem, memory and IPC boundaries. Do not assume Linux namespaces or kernel features are available to an unprivileged Android app.

### Graphics subsystem
A backend abstraction over the graphics APIs actually exposed by the host. Driver-specific work must be based on the exact GPU and kernel interface.

### Hardware bridges
Independent adapters for Android public APIs or other supported interfaces. A bridge must not imply access to vendor HALs unavailable to the app.

## Trust boundaries

- Android host OS and kernel
- ColorDroid application sandbox
- Optional Shizuku service identity
- Runtime process and its filesystem view
- User-imported files and external binaries
- External build dependencies and firmware metadata

All data crossing a boundary must be validated. Untrusted code must not execute with elevated privileges.

## Proposed module ownership

| Module | Responsibility |
|---|---|
| app | UI, lifecycle, permissions and diagnostics |
| runtime | Native runtime experiments |
| container | Isolation and lifecycle abstractions |
| compat | Compatibility interfaces |
| graphics | Graphics backend experiments |
| drivers | Device-specific research and patches |
| bridges | Optional host-service adapters |
| firmware | Provenance metadata and import policy only |
| tools | Reproducible build/audit utilities |
| tests | Unit, integration and device tests |

## Architectural decision records

Material choices should be documented under `docs/adr/` using numbered records with context, decision, alternatives, consequences and status.
