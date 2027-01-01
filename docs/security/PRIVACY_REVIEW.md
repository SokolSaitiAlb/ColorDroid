# ColorDroid Privacy Review (Phase 0.7)

**Method:** derived from audit/review evidence — Auditor C §2.5 (PRIV-01), Wave 0/2a reviews, the manifest, and the data-layer sources. Every claim carries a status marker: VERIFIED / PARTIALLY VERIFIED / UNVERIFIED / OPEN-ITEM. Per program rules, no privacy-safety claim is made without its evidence trail.

---

## 1. Data inventory — what ColorDroid stores, all local

| Data | Where | Encrypted? | Lifetime | Status |
|---|---|---|---|---|
| Workspace layout (pages, grid positions, dock, folders, folder membership) | Room `colordroid_launcher.db` in the app sandbox | No (Room plaintext; no SQLCipher dependency) | Until edited or uninstall | VERIFIED (schema v1, `app/schemas/`) |
| Note titles and bodies | Room `colordroid_notes.db` in the app sandbox | **No — personal user content stored unencrypted** | Until deleted or uninstall | VERIFIED (Auditor C PRIV-01; disclosed, acceptable for a local-only app; see residuals) |
| User preferences (theme mode/preset, grid columns, icon size, haptics, dock labels, manual weather location) | DataStore `colordroid_settings` in the app sandbox | No | Until changed or uninstall | VERIFIED |
| Media queries (photos/videos/audio) | Read from MediaStore at query time; nothing cached to disk by ColorDroid | — | Ephemeral in memory | VERIFIED (no cache/persistence code in `GalleryRepository`/`MusicScreen`) |
| SAF-browsed file metadata | Read from the granted document tree at query time; not persisted | — | Ephemeral | VERIFIED |
| Anything else (contacts, location, microphone, calendar, identifiers) | **Not accessed** — no permissions declared, no code paths | — | — | VERIFIED (manifest + Auditor C source scan) |

## 2. What ColorDroid never collects

- **No analytics, telemetry, crash reporting** — no such dependency exists in the catalog; nothing in code sends data anywhere. VERIFIED (Auditor C §2.5).
- **No network access at all** — `INTERNET` is not declared; no HTTP/WebSocket/client code exists. VERIFIED. The Weather surface explicitly shows a "provider not configured" state rather than fetching anything.
- **No logging of user data** — no `Log`/`println` calls anywhere. VERIFIED (Auditor C §2.2).
- **No background collection** — the only runtime-registered receiver listens for system package broadcasts to refresh the app list; it is registered `RECEIVER_NOT_EXPORTED` and performs no data capture. VERIFIED (code-level; device check Phase 0.6 BLOCKED).

## 3. Consent surfaces (where the user is asked)

| Surface | Mechanism | Disclosure | Status |
|---|---|---|---|
| Media access (photos/videos/audio) | Runtime permission dialogs, triggered only from the Gallery/Music screens by an explicit "Grant access" tap; the screens state "Nothing is displayed until you grant it" | In-app | Code-verified (Wave 2a review); device dialog behavior UNVERIFIED (Phase 0.6 BLOCKED) |
| Folder browsing | SAF `OpenDocumentTree` picker — the user chooses exactly which tree is granted | In-app copy ("scoped-storage consent flow") | Code-verified |
| WRITE_SETTINGS (brightness / auto-rotate) | Handoff to the system `ACTION_MANAGE_WRITE_SETTINGS` screen; the user grants special access there; ColorDroid probes `Settings.System.canWrite` before writing and otherwise hands off to Android Settings | In-app | Code-verified |
| Default-home role | System `RoleManager` chooser launched from `MainActivity` on first composition, gated on `isRoleAvailable` and a declined-role latch; the user decides (never claimed silently) | System UI | Code-verified (Wave 2a review) |
| Everything else | No prompt — no other permissions exist | — | VERIFIED |

**OPEN-ITEM (P3):** partial photo access on Android 14+ ("Select photos") is not distinguished in the UI (W2A-N1); consent flows exist and are honest, but the limited-grant state is not surfaced as such.

## 4. Retention and deletion

- All data is local-only, in the app sandbox. **Uninstalling the app deletes all of it** (standard Android sandbox semantics) — VERIFIED as a platform property, not app code.
- Backups: `allowBackup="false"` — the data is excluded from auto-backup and legacy adb backup. VERIFIED. **OPEN-ITEM (SEC-06):** `dataExtractionRules` not yet declared, so the *explicit* device-to-device migration posture is implicit rather than declared.
- No remote sync, no export feature yet (notes export via SAF is a documented follow-up; when it lands it will be an explicit user action).

## 5. Store-listing privacy disclosures (draft — owner can paste)

1. **ColorDroid stores your data only on your device.** Your launcher layout, notes and preferences stay in the app's private storage. There is no account, no cloud sync, no analytics and no tracking of any kind.
2. **ColorDroid only reads your media and files after you say yes.** Photos, videos and music appear only if you grant access from the Gallery or Music screens, and file browsing works only on folders you explicitly pick. You can revoke either at any time in Android Settings.
3. **ColorDroid never talks to the internet.** The app declares no network permission and contains no ads, telemetry or crash reporting; uninstalling removes everything ColorDroid has stored.

## 6. Children / data-safety form hints (informational)

**UNVERIFIED — these are preparation hints, not determinations. Play policy details have not been verified against current Google Play documentation in this environment.**

- Data-safety form (expected answers, to be confirmed by the owner at listing time): "No data collected" (nothing leaves the device, no analytics) and "No data shared"; declare local storage of user content (notes) as on-device only, not collected.
- If any future build adds network or analytics, this document and the data-safety form must be redone — the current claims are grounded in the zero-permission, zero-network inventory above.
- Children's policy: the app is a general-audience launcher utility; no content targeting children exists. Target-age declaration is the owner's decision — UNVERIFIED here.

## 7. Residual risks

| Risk | Sev | Register ID | Status |
|---|---|---|---|
| Note bodies/titles stored unencrypted on device (readable by root/physical extraction on a compromised device) | accepted, disclosed | PRIV-01 | OPEN-ITEM (accepted for local-only; SQLCipher would be a future decision) |
| Device-to-device migration posture implicit (no `dataExtractionRules`) | P3 | SEC-06 | OPEN |
| Partial photo access not distinguished in UI | P3 | W2A-N1 | OPEN |
| Device-level confirmation of grant/revocation UX and receiver behavior | — | Phase 0.6 | **BLOCKED** (no device attached) |
| Store data-safety form and children's policy determinations | — | — | UNVERIFIED (owner action at listing time) |
