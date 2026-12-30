# Architecture overview

## Current state

This document describes a proposed architecture. The initial repository does not yet implement these modules.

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
