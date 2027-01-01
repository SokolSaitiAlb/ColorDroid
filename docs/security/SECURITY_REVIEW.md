# ColorDroid Security Review (Phase 0.7)

**Scope:** security posture of the current working tree (`main`, HEAD `026f5b9` + uncommitted waves), documented for the RC gate.
**Method:** documentation derived from in-repo audit/review evidence — Auditor C security audit (`docs/audit/APPENDIX_AUDITOR_C_TEST_SECURITY.md`), Wave 0 / Wave 2a independent reviews (`APPENDIX_WAVE0_INDEPENDENT_REVIEW.md`, `APPENDIX_WAVE2A_INDEPENDENT_REVIEW.md`), the master register (`docs/audit/MASTER_BLOCKERS_REGISTER.md`), and the current manifest/source state.
**Status markers:** VERIFIED (evidence with file reference) · PARTIALLY VERIFIED (code-level only; device check pending) · UNVERIFIED (no evidence trail) · OPEN-ITEM (register entry).
**Program rule honored:** `NOT RUN` is never converted to `PASS`. No device validation exists (Phase 0.6 device gate **BLOCKED** — register §14: no Pixel 8a attached).

---

## 1. Permission review

Declared permissions (current `app/src/main/AndroidManifest.xml`):

| Permission | Declared | Justification | Request flow | Revocation behavior |
|---|---|---|---|---|
| `READ_MEDIA_IMAGES` | VERIFIED (manifest, `<uses-permission>` block) | Gallery browsing (MediaStore images) — Wave 2a ARCH-13/APP-04 | Contextual: `GalleryScreen` shows an explicit permission state with a "Grant access" button wired to `RequestMultiplePermissions()`; queries run only after grant (`LaunchedEffect(mediaGranted)`) — code-verified in Wave 2a review (13/13 PASS) | Code-level: permission state is re-evaluated from `ContextCompat.checkSelfPermission` each time the screen composes, so a system revocation shows the honest "Media access needed" state on the next open. Device-level revocation behavior: PARTIALLY VERIFIED (code) / UNVERIFIED (device — Phase 0.6 BLOCKED). |
| `READ_MEDIA_VIDEO` | VERIFIED (same block) | Gallery video browsing — same feature justification | Same flow, same request batch as images | Same as above |
| `READ_MEDIA_AUDIO` | VERIFIED (same block) | Music library browsing (MediaStore audio) — declared beyond the original checklist item; justified by the Music feature's API 33+ audio query (Wave 3a-era manifest) | Contextual: `MusicScreen` permission state + grant button, audio query gated on grant | Same as above |
| `READ_EXTERNAL_STORAGE` with `android:maxSdkVersion="32"` | VERIFIED (same block) | Legacy media access on API ≤ 32 only — the cap keeps the modern granular permissions authoritative on 33+ | Same contextual flow, permission array switches by `Build.VERSION.SDK_INT >= 33` | Same as above |

**Not declared (VERIFIED absent):** `INTERNET`, `CAMERA`, location/contacts/anything else. The manifest permission-comment block states the policy: only the media permissions above; no proprietary OPPO or signature-level permissions; no Shizuku/root permissions. **WRITE_SETTINGS is intentionally NOT declared** — brightness/rotation control (Wave 2a APP-12) writes through `Settings.System` only after the user grants the special access via the `ACTION_MANAGE_WRITE_SETTINGS` handoff in Settings; capability is probed at runtime (`Settings.System.canWrite`), never requested silently.

**Known residual (OPEN-ITEM, P3):** Android 14+ partial photo access ("Select photos") is not modeled — no `READ_MEDIA_VISUAL_USER_SELECTED` entry and no limited-access state (Wave 2a review finding W2A-N1). A user picking "Select photos" gets a granted state showing only the selection; no data fabrication occurs, but the state is not distinguished in the UI.

## 2. Exported-component review

- **VERIFIED:** the manifest declares exactly **one** component — `MainActivity`, `android:exported="true"`, `launchMode="singleTask"`, `clearTaskOnLaunch="true"` (ARCH-24), intent filter `MAIN`+`LAUNCHER`+`HOME`+`DEFAULT`. Export is required for an app that can hold the HOME role; the filter is minimal and purposeful (Auditor C §2.1, SEC-03).
- **No receivers, providers, or services are declared** (VERIFIED — manifest contains one `<activity>` only). The package-change receiver is registered **in code**, not the manifest (see §3).
- **No implicit trust of intent extras (VERIFIED):** `MainActivity.onNewIntent` ignores the incoming intent's contents entirely — it calls `viewModel.onHomeIntentReceived()` (Wave 2a ARCH-08), which reads no extras. The old PRIV-01 acceptance ("exported activity receives arbitrary extras but reads nothing") still holds after the Wave 2a rewiring.
- **OPEN-ITEM:** manifest-lint confirmation of the exported-component justification is pending the first CI lint run (lint has never executed — register §16).

## 3. Receivers / providers / services inventory

| Component | Where | Export state | Verification |
|---|---|---|---|
| Package-change `BroadcastReceiver` (runtime-registered) | `PackageManagerAppRepository.kt` — listens for `ACTION_PACKAGE_ADDED/REMOVED/CHANGED/REPLACED` | **NOT_EXPORTED** via `ContextCompat.registerReceiver(applicationContext, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)` — code-verified in the Wave 0 review (ARCH-06/SEC-01 fix, PASS) and unchanged since | Code-level VERIFIED; device-level delivery/no-crash check is a Phase 0.6 runtime verification — **BLOCKED** (register §14). All four actions are protected system broadcasts only the system can send; `RECEIVER_NOT_EXPORTED` is the correct posture regardless. |
| Content providers | None (VERIFIED — manifest) | — | — |
| Services | None (VERIFIED — manifest) | — | — |

## 4. Network posture

- **VERIFIED:** no `INTERNET` permission; no network stack or dependency in the catalog; no remote endpoints, no WebView, no `URL`/`Socket`/HTTP client usage in `app/**` or `designsystem/**` (Auditor C §2.1–2.2 + reviews). No cleartext-traffic concern exists because no network code exists; a `networkSecurityConfig` is unnecessary today. The Weather surface honestly documents that it shows no fabricated data because `INTERNET` is not declared.
- Consequence for the threat model: the app has **no remote attack surface**; the entire attack surface is on-device intents, media URIs, and SAF trees.

## 5. Secrets

- **VERIFIED (Auditor C §2.2):** repo-wide grep found no API keys, tokens, secrets, or passwords; no signing configuration is committed (`app/build.gradle.kts` explicitly keeps signing material local and non-committed); the `gradle-wrapper.jar` is the only binary in-tree and is gated by CI wrapper-validation (DEP-06 wired; see DEPENDENCY_AUDIT.md).

## 6. Logging

- **VERIFIED (Auditor C §2.2):** no `android.util.Log`, `println`, or `printStackTrace` calls anywhere. Failure paths currently **under-report** rather than leak: the broad `runCatching` sites (SEC-02, 21 sites) swallow failures silently. The user-visible part was fixed in Wave 2a (notes save failures surfaced — APP-05/N-4); debug-only diagnostic logging remains an OPEN-ITEM polish (SEC-02 P3).

## 7. File / URI handling

- **VERIFIED (Auditor C §2.2, SEC-05):** all file access is consent-bounded — SAF document trees (`OpenDocumentTree`) and MediaStore URIs only; no path concatenation from user-controlled strings; no `MANAGE_EXTERNAL_STORAGE`; viewer/share handoffs grant **read-only** (`FLAG_GRANT_READ_URI_PERMISSION`).
- **OPEN-ITEM (P3, SEC-05):** `buildShareIntent` sets the grant flag on the inner intent but not on the `Chooser` wrapper — some resolvers lose the grant. Also open: deprecated `Environment.getExternalStorageDirectory` use in the storage overview.
- Viewer-launch failures are surfaced (`ActivityNotFoundException` → toast) since Wave 2a APP-17 — VERIFIED.

## 8. Backup / data-extraction posture

- **VERIFIED:** `android:allowBackup="false"` — disables auto-backup and legacy adb backup.
- **OPEN-ITEM (P3, SEC-06):** no `android:dataExtractionRules` — cloud-backup / device-to-device-migration behavior is implicitly excluded but not explicitly declared. Residual risk documented below; adding the rules is a one-line manifest change owned by the app-module lane.

## 9. Threat-model summary (per `SECURITY.md` trust boundaries)

| Boundary (SECURITY.md) | Current implementation status |
|---|---|
| Android host OS / kernel | Out of scope for the app; the app performs no privileged operations — VERIFIED posture (no root, no Shizuku, no shell construction) |
| ColorDroid application sandbox | All user data lives in the app sandbox (Room + DataStore); no backup export — VERIFIED; note bodies unencrypted locally (acceptable for local-only, disclosed in PRIVACY_REVIEW.md) |
| Optional Shizuku service identity | **Not present** — Shizuku formally deferred (PHASE_7_SHIZUKU_DEFERRED.md); the boundary does not exist in code — VERIFIED |
| Runtime process / filesystem view | Track B only; nothing implemented — VERIFIED (placeholder directories contain READMEs only) |
| User-imported files and external binaries | The app never executes external binaries; it only opens documents via SAF and hands media to external viewers with read-only grants — VERIFIED |
| External build dependencies and firmware metadata | SBOM + wrapper-validation + dependency-review wired (Phase 0.5); verification-metadata DEP-04 OPEN; no firmware code — VERIFIED for the current tree |
| Intent boundary (exported MainActivity) | Extras ignored; HOME intent handled through the ViewModel's state reset only — VERIFIED (Wave 2a review) |
| System Settings writes | Only with explicit WRITE_SETTINGS special access granted through the system screen; capability probed before any write — VERIFIED (code) / UNVERIFIED (device) |

`SECURITY.md` design principles mapped: least privilege (3 media permissions + opt-in flows), no escalation (verified), fail closed (capability gates return false/honest states), secrets out of source control (verified), threat assumptions and residual risks documented (this file + register).

## 10. Residual risks register

| Risk | Sev | Register ID | Owner | Status |
|---|---|---|---|---|
| `themePreset` persisted/read unvalidated (unknown ids reach the theme engine) | P3 | SEC-04 | app-module lane | OPEN — pinned as a documented test (`themePreset_isPersistedUnvalidated_currentBehaviorGap`); fix will visibly flip that test |
| Share-chooser grant flag missing; deprecated storage API in `FilesRepository` | P3 | SEC-05 | app-module lane | OPEN |
| No `dataExtractionRules` despite `allowBackup="false"` | P3 | SEC-06 | app-module lane | OPEN |
| Broad `runCatching` sites (silent empty lists in PM/gallery/music/SAF queries) | P3 | SEC-02 | app-module lane | OPEN (user-visible part fixed by APP-05) |
| Partial photo access (API 34 "Select photos") not modeled | P3 | W2A-N1 | app-module lane | OPEN |
| Compose BOM >2 years stale; minors behind on Room/DataStore/activity/lifecycle/coroutines/desugar | P2/P3 | DEP-01/DEP-02 | build lane | OPEN (see DEPENDENCY_AUDIT.md) |
| No dependency-verification metadata (`verification-metadata.xml`) | P3 | DEP-04 | build lane | OPEN |
| SBOM license-field discrepancies (desugar asserted GPL-2.0+CE; Robolectric artifacts asserted MIT) | P3 | LIC-03 | license lane | OPEN (see LICENSE_REPORT.md) |
| All device-level runtime verifications (receiver no-crash, gesture, role chooser, media grants, re-theme, journeys, battery/perf) | — | Phase 0.6 | owner (attach Pixel 8a) | **BLOCKED** — register §14 |
| Manifest/lint gates not yet executed by CI (first run pending) | — | §16 | CI lane | OPEN |

## 11. Verification-status summary

- VERIFIED: permission declarations and absences; single exported component; no manifest receivers/providers/services; NOT_EXPORTED receiver registration (code); no network/WebView; no secrets; no logging of user data; SAF/read-only URI grants; backup flag; intent-extras policy.
- PARTIALLY VERIFIED: everything code-level above that awaits device confirmation (grant/revocation UX, receiver delivery, WRITE_SETTINGS writes).
- UNVERIFIED: nothing asserted without a trail; device claims are marked BLOCKED, not assumed.
- OPEN-ITEM: SEC-04, SEC-05, SEC-06, SEC-02, W2A-N1, DEP-04, LIC-03, lint-first-run, Phase 0.6.

**No vulnerabilities were found and none are asserted.** This review documents posture and residuals only; exploitability claims would require device testing that has not been performed.
