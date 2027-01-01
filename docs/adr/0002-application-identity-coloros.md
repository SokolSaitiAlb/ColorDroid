# ADR-0002: Application Identity — `com.albkestrel.Coloros` applicationId, unchanged namespace

**Status:** Accepted (owner-authorized)
**Date:** 2027-01-01
**Decision owner:** project owner
**Evidence base:** register §6 (identity decision, CLEARED per ARCH-25), Wave 2a integration, PHASE_8/PHASE_2 corrections

## Context

The original implementation used `applicationId = "com.colordroid.app"` for the `:app` module. The owner specified a different published identity, `com.albkestrel.Coloros`, for the stabilized release candidate. Before any build was installed on a device, the program required an impact analysis (Auditor A finding ARCH-25) covering install identity, derived permission names, and `BuildConfig`/hardcoded-identity usage.

## Decision

- Set `applicationId = "com.albkestrel.Coloros"` in `app/build.gradle.kts` (owner-specified; applied during the Wave 2a integration).
- **Keep the Kotlin/manifest namespace `com.colordroid.app` unchanged.** The two concepts are independent: `applicationId` is the on-device package identity; `namespace` is the source/R class package. Renaming the namespace would touch ~57 files and the manifest's relative activity name for no runtime benefit, and is not authorized by the evidence.
- No signing/upgrade-path migration is needed: no prior install of the old identity was ever distributed.

## Impact analysis (verbatim from ARCH-25, verified)

- **Install identity:** adopting the new id before the first device install creates no upgrade conflict; after any device has installed a build, a second id installs as a separate app.
- **Derived permission names:** the manifest declares no custom permissions (only the three contextual media permissions + capped `READ_EXTERNAL_STORAGE`), so nothing is derived from `applicationId` — a rename cannot break permission strings.
- **`BuildConfig` / hardcoded identity:** no Kotlin file references `BuildConfig`; no source file hardcodes `com.colordroid.app` outside package/import statements; self-exclusion in the app repository uses `context.packageName` (rename-safe). The HOME role is identity-agnostic (resolved by intent filter).
- **Data:** Room and DataStore storage live inside the app sandbox and are unaffected.

## Consequences

- Published installs use `com.albkestrel.Coloros`; the launcher role, media permissions and package-visibility `<queries>` declaration work unchanged.
- Documentation and manifests that name `com.colordroid.app` refer to the *namespace* and remain correct.
- Any future namespace move requires a separate authorized pass; do not couple it to identity changes.

## Alternatives considered

- Renaming namespace and applicationId together — rejected: high blast radius (~57 files), no functional gain.
- Keeping `com.colordroid.app` as applicationId — rejected: owner-directed identity.
