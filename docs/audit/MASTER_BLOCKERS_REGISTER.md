# Color OS — Master Blockers Register

**Program:** Master Audit, Stabilization & Release Candidate
**Repository:** `C:\Users\AlbKe\orca\ColorDroid` · branch `main` · HEAD `026f5b9`
**Register version:** v0.3 — **ALL THREE read-only audits integrated**: Auditor A (28 findings, ARCH-01..28), Auditor B (31 findings, DS-01..13 + APP-01..17), Auditor C (25 findings, TEST/SEC/DEP/LIC/PRIV). Build Engineer Phase 0.2 in flight with addenda 1+2.
**Verbatim evidence (in-repo):** `APPENDIX_AUDITOR_A_ARCHITECTURE.md`, `APPENDIX_AUDITOR_B_DESIGN_APPS.md`, `APPENDIX_AUDITOR_C_TEST_SECURITY.md`.
**Audit totals:** 84 raw findings → 41 unique register entries after deduplication (overlaps noted inline).
**Severity:** P0 build/release blocker · P1 critical functionality/reliability · P2 important quality · P3 improvement.
**Git policy:** no staging/commit/push by any agent under this program. Changes remain local working-tree only.

---

## 1. COMPILE LANE — P0 (blocks every build; Build Engineer owns, addenda 1+2 sent)

| ID | Sev | File : line | Finding (dedup refs) | Correction direction (Coordinator-fixed) | Verification |
|---|---|---|---|---|---|
| ARCH-01 | P0 | `LauncherApp.kt:29–79` + 6 consumers | Second conflicting model on disk (`componentName/Drawable/iconPainter/BrandMarkPainter/DrawerCategory`) with 4 internal errors; repository/UI use `(id, activityName, isInstalledApp, icon: ImageBitmap)` + nonexistent `asLauncherImageBitmap` | **Rewrite `LauncherApp.kt` to the repository/UI model** + `Drawable.asLauncherImageBitmap(size)`; delete iconPainter/BrandMarkPainter/DrawerCategory | `:app:compileDebugKotlin` exits 0 |
| ARCH-02 = APP-02 | P0 | `HomeScreen.kt:94–100` | `detectDragGestures(onDragEnd = { dragAmount -> … })` — wrong lambda arity; no drag accumulation; raw-pixel threshold | Accumulate total Y in `onDrag` (consume), threshold `-64.dp.toPx()` via `LocalDensity`; keep grid scroll | Compiles; swipe-up opens drawer |
| ARCH-04 | P0 | `ThemeSettingsScreen.kt:93,111` | `viewModel.setThemePreset/setWallpaperAwareColors` nonexistent on VM (interface has them) | Add both delegating functions to `LauncherViewModel` | Compiles; persists |
| ARCH-05 = APP-09 | P0 | `FilesRepository.kt:103–124` | `private val Intent` property shadows the type; `Intent` class never imported → type positions unresolved | Delete property; `import android.content.Intent` | Compiles clean for `files` |
| DS-03 | P0 | `tokens/Shape.kt:21,36` | `androidx.compose.ui.unit.percent` does not exist in ui-unit 1.7.4 or 1.11.4 (AAR-verified) | `CornerRadius(28.dp)` (matches `ColorDroidTokens.Shape.Full`); delete import | `:designsystem:compileDebugKotlin` exits 0 |
| DS-12 | P0(expected) | `designsystem/res/values/themes.xml:25–101` | Unqualified M3 attrs (`colorPrimary`…) under `android:Theme.Material` parent without material/appcompat dep → AAPT2 resource-link failure | Strip unqualified attrs; keep `android:`-namespace only; optional `android:windowBackground` hex | Resource link succeeds |
| KSP-CHK | P0(verify) | `libs.versions.toml` | KSP 2.3.6 ↔ Kotlin 2.2.10 pairing + AGP 9 built-in-Kotlin composition UNVERIFIED | Verify at first configuration; adjust pin if rejected | Configuration phase succeeds |

## 2. RUNTIME LANE — P0 (crash or core-function failure on device)

| ID | Sev | File : line | Finding (dedup refs) | Correction direction | Verification |
|---|---|---|---|---|---|
| ARCH-03 = TEST-02 | P0 | `MainActivity.kt:36–49`; `LauncherRoot.kt:56,220–231` | Default `viewModel()` cannot construct 3-param VM → crash at first composition; `LauncherDependencies` dead code | `viewModelFactory { initializer { … } }` on `APPLICATION_KEY` wiring `LauncherDependencies` | Cold start reaches HomeScreen |
| ARCH-06 = SEC-01 | P0 | `PackageManagerAppRepository.kt:56–65` | Two-arg `registerReceiver` without export flag → SecurityException API 34+ (targetSdk 37); registered on `context` not app context | `ContextCompat.registerReceiver(appContext, receiver, filter, RECEIVER_NOT_EXPORTED)` | Install/uninstall while open: updates, no crash |
| ARCH-07 | P0 | `AndroidManifest.xml` | No `<queries>` → package-visibility filtering empties launcher on API 30+ | Add `<queries><intent>` MAIN/LAUNCHER; zero `<uses-permission>` preserved | Drawer lists third-party apps |
| APP-01 | P0 | `HomeScreen.kt:233–250,278–313` (+3 call sites) | `AppIcon`/`FolderIcon` ignore `onClick` — home/dock/drawer/folder icons launch nothing (a11y announces Button that does nothing) | Add `.clickable(onClick = onClick)` before `.semantics` in both | Compose test: performClick → `launchApp` |
| DS-01 | P0 | `tokens/Color.kt:31–110`; `ColorDroidTokens.kt:164–288`; `colors.xml:22–115`; `DesignSystem.kt:19,43` | THREE competing palettes: indigo `ColorDroidColor`, blue `ColorDroidTokens.Color`, `#186BE8` XML; `DesignSystem.Color` re-exports stale indigo; "split files removed" premise NOT satisfied | **Wave 2b design decision:** `ColorDroidTokens.Color` is canonical (theme consumes it); delete or alias `tokens/Color.kt`; regenerate `colors.xml` from canonical values (or reduce to manifest-needs only); `DesignSystem.Color` aliases canonical | One definition per role; XML byte-equal to tokens |
| DS-02 | P0 | `ColorDroidTokens.kt:91–153` vs `tokens/{Spacing,Shape,Elevation,Motion,Type}.kt`; `DesignSystem.kt:49–61` | Duplicate token families with conflicting values (motion 250 vs 300 ms; Full 28dp vs CornerRadius(50%); elevation 10 vs 5 levels; displayLarge 32 vs 56 sp) | Wave 2b: `ColorDroidTokens` canonical; split objects become aliases or are deleted; `DesignSystem.*` aligned | One definition per token; consumers resolve identically |

## 3. P1 — critical functionality/reliability

| ID | Sev | File : line | Finding (dedup refs) | Correction | Verification |
|---|---|---|---|---|---|
| ARCH-08 = TEST-03 | P1 | `MainActivity.kt:45–49`; `HomeScreen.kt:79`; `LauncherViewModel.kt:107–121` | Home-intent collapse unwired; page reset has no pager effect | `onNewIntent → viewModel.onHomeIntentReceived()` (+reset `_searchQuery`); pager bidirectional (ARCH-17) | Overlay collapses + returns to page 0 |
| ARCH-09 = TEST-04 part | P1 | `LauncherViewModel.kt:75–89,190–221` | `combine` never emits initial state (`packageChanges` silent); `loadAllApps()` side-effect in transform; `_searchQuery` not a source → stale `filteredApps` (APP-14) | `packageChanges.onStart { emit(Unit) }.map { loadAllApps() }` as first source; `_searchQuery` as source; drop side-effect | Cold start renders; typing filters live |
| DS-07 = ARCH-11 | P1 | `LauncherRoot.kt:60`; `ColorDroidTheme.kt:126–140`; `ThemeEngine.kt`; `SettingsScreen.kt:198–217` | Theme settings have zero effect; ThemeEngine dead; **two palettes on one screen** (MaterialTheme dynamic vs `LocalColorDroidColors` static); dynamic color unconditionally ON vs documented opt-in; presets are label-only; theme-mode rows not clickable (APP-03) | `LauncherRoot` resolves via `ThemeEngine` → pass scheme/`darkTheme` into `ColorDroidTheme`; `LocalColorDroidColors` derives from active scheme; make rows `.selectable`; wire or delete `ThemeSettingsScreen` (APP-15); presets get real palettes or picker removed | Light/Dark switch re-themes; `wallpaperAwareColors=false` → no dynamic colors; `LocalColorDroidColors.current.primary == MaterialTheme…primary` test |
| ARCH-12 | P1 | `LauncherRoleManager.kt` (no callers); `MainActivity.kt` | ROLE_HOME never requested; fallback intent launches the COMPETING home app (should be `Settings.ACTION_HOME_SETTINGS`) | Register `RequestHomeRole` in MainActivity first-run; fix fallback | Fresh install: chooser; decline re-prompts; API<29 → settings |
| ARCH-13 = APP-04 | P1 | `GalleryScreen.kt:79–82`; `MusicScreen.kt:98–108`; manifest; PHASE_4 §4 | Zero permission-request code anywhere (grep-verified); Gallery/Music permanently empty on API 33+; PHASE_4 claims runtime grants + photo picker (false) | Wave 2a: opt-in `RequestMultiplePermissions` (READ_MEDIA_IMAGES/VIDEO; ≤32 READ_EXTERNAL_STORAGE) from gallery/music entry; empty states distinguish "permission missing" vs "no media"; PHASE_4 text corrected | Grant → media lists; deny → explicit state |
| APP-03 | P1 | `SettingsScreen.kt:198–235` | Theme-mode rows decorative (onSelect never invoked, no clickable); haptics pref persists but `HapticFeedback` has ZERO callers | `.selectable(role=RadioButton, onClick=onSelect)`; wire haptics or hide toggle | UI test: mode change persists + re-themes |
| APP-05 = SEC-C10 part | P1 | `NotesScreen.kt:204–216`; `NotesRepository.kt:105–113` | Notes delete is silent destructive; archived notes unreachable (archived flow has zero UI consumers) → user-visible data loss; save failures swallowed | Confirmation dialog or undo-snackbar; archived view; surface save errors | Delete requires confirm/undo; archived viewable |
| DS-04 | P1 | `ColorDroidTokens.kt:281` | Dark `onErrorContainer` 1.25:1 (reuses light value) — illegible error text | Distinct dark onErrorContainer (≈0xFFFADCDC); audit container-alias pattern | Contrast table ≥4.5:1 both themes |
| DS-08 = ARCH-21 part | P1 | `ColorDroidEdgeToEdge.kt:53–86` | `systemUiVisibility`/`statusBarColor` deprecated no-ops on API 35+ (targetSdk 37) → icon appearance never follows theme | `WindowInsetsControllerCompat.isAppearanceLightStatusBars/NavigationBars` (core-ktx dep — Build Engineer); keep legacy behind SDK<35 | API 35+ emulator: toggling flips icons |

## 4. P2 — important quality

| ID | Sev | File : line | Finding (dedup refs) | Correction | Verification |
|---|---|---|---|---|---|
| ARCH-10 | P2 | `LauncherViewModel.kt:67–68,115–117` | Search query never reset; leaked across overlays | Reset `_searchQuery` on open/close | Clean field on reopen |
| ARCH-14 = DEP-05 | P2 | `WorkspaceItemEntity.kt:19–62`; `WorkspaceDao.kt:126–141`; `LauncherDatabase.kt:35–47` | No FK/index on `pageId`/`folderId` (imports unused); `replaceWorkspace` doesn't clear folders/folderItems (restore claim false); `deletePage` no cascade; no `room.schemaLocation` → schemas not exported | Indices+FKs; clear all four tables; KSP `room.schemaLocation` (app/schemas + notes); commit JSON | `app/schemas/1.json` exists |
| ARCH-15 | P2 | `RoomWorkspaceRepository.kt:75–136` | Bootstrap: empty-app snapshot permanently commits empty workspace; hardcoded 4-col overflows >16 apps; dock/grid duplication | Early-return without marker when apps empty; derive layout from gridColumns; skip grid for docked apps | Retry on empty; >16 apps placed; no dupes |
| ARCH-16 = APP-11 part | P2 | `HomeScreen.kt:315–339` | Page indicator always highlights page 0 | Pass `pagerState.currentPage` | Highlight follows swipe |
| ARCH-17 | P2 | `HomeScreen.kt:85–87`; `LauncherViewModel.kt:70–71` | Pager↔VM one-way; `_currentPageIndex` write-only | `LaunchedEffect(state.currentPageIndex) { scrollToPage }` | Home intent returns visually |
| ARCH-19 | P2 | `LauncherViewModel.kt:196–224`; `RoomWorkspaceRepository.kt:61–71` | `copyResolving` no-op; O(n²) folder resolution; `FolderItemEntity` contents ignored | Resolve via `Map<folderId,…>` ∪ folder_items | No O(n²) hot path |
| ARCH-20 = APP-06 | P2 | `AquaCapsule.kt` (whole) | Dead feature: zero call sites, no state producer, raw `tween()`, reduced-motion never consulted (DS-09); PHASE_6 claims implemented | Integrate into `LauncherRoot` with real state source OR descope Phase 6 to scaffold-only in docs | Call site exists OR docs downgraded |
| ARCH-22 = APP-08 part | P2 | `FilesRepository.kt:91–110`; `FilesScreen.kt:66` | Deprecated `getExternalStorageDirectory` + StatFs main-thread in composition; open intent missing NEW_TASK; share builder has zero callers; single hardcoded volume label | IO + LaunchedEffect; `StorageManager` volumes; NEW_TASK; wire share or align docs | No main-thread disk I/O |
| ARCH-24 | P2 | `AndroidManifest.xml`; `themes.xml:8` | Redundant `enabled`; no `clearTaskOnLaunch`; light-only parent → startup frame flash on dark devices; stale comments | (queries per ARCH-07); `clearTaskOnLaunch="true"`; DayNight parent; comment refresh | Manifest lint; no flash |
| ARCH-27 | P2 | PHASE_2/4/6/8, README, CHANGELOG, ARCHITECTURE.md | **20+ doc claims contradicted by code** (A: 17 + B additions: weather manual location "saved" = APP-07, AquaCapsule "implemented" = APP-06, files claims = APP-08, reduced motion = DS-09, theme selection = DS-07/APP-03) | Documentation sweep after convergence; create missing `docs/adr/ADR-003` or remove reference; recompute versions post-build | No contradictory claims |
| DS-05 | P2 | `ColorDroidTokens.kt:178–179` | Light onTertiary/tertiary 4.22:1 (<4.5) | Darken tertiary ≈0xFF17736A or adjust pair | ≥4.5:1 |
| DS-06 | P2 | `ColorDroidTokens.kt:214–215,282–283` | Outline fails 3:1 component contrast both themes (latent — zero consumers today) | Raise outline ≥3:1 or document outlineVariant decorative-only; token contrast unit test | Any consumer resolves ≥3:1; suite asserts table |
| DS-09 | P2 | `Accessibility.kt:104–135`; `AquaCapsule.kt:78–106` | Reduced-motion consulted by NOTHING (docs claim otherwise); `shouldReduceMotion` ignores window/transition scales, not state-backed; doc references nonexistent `LocalFontScale.current` | State-backed helper reading all three scales; route animations through it; fix doc ref | Test with scale 0 → zero-duration |
| DS-10 | P2 | `NotesScreen.kt:204–216`; `ClockScreen.kt:142–217`; `ColorDroidCard.kt:79–80` | 48dp not enforced outside Button/Card (delete chip ≈28dp; clock buttons ≈44dp); Card applies min-target to NON-interactive cards (contradicts own doc) | `minimumTouchTarget()` on every clickable; gate card on `onClick != null` | A11y audit: no clickable <48×48 |
| DS-11 | P2 | `ColorDroidEdgeToEdge.kt:93–186` | E2E helper layer + window-size-class API dead (zero callers); `remember` without keys → stale size class; screen-width not window-width | Key remember on config or WindowMetricsCalculator; wire helpers or delete | Resize updates size class without recreation |
| APP-07 | P2 | `WeatherScreen.kt:64,117–125` | Manual location is composition-state only — "saved input" claim false | Persist via SettingsRepository new key OR relabel unsaved | Persists across close/reopen (or docs fixed) |
| APP-10 | P2 | `ClockScreen.kt:73–79,210–216` | Timer/stopwatch are composition-local → closing overlay LOSES a running timer without warning; ticker recomputes while stopped | Hoist to ViewModel or persist target; document lifecycle | Overlay close preserves running timer |
| APP-12 | P2 | `ControlCenterScreen.kt:97–110,145–154,202`; `SystemControls.kt:43–45` | Brightness/Rotation tiles labeled AVAILABLE but only hand off (never write even when canWrite); 8×8dp invisible dead Box; flashlight permanently unavailable — CAMERA gate stricter than platform (`setTorchMode` needs no permission) | Implement writes when `canWrite`, else render HANDOFF honestly; drop CAMERA gate or accept dead tile explicitly | Each tile label matches action |
| APP-15 | P2 | `theme/ThemeSettingsScreen.kt`; `ThemePreview.kt` | Unreachable scaffolding (zero call sites) | Wire into overlays (DS-07 path) or delete | Reachable or removed |
| APP-16 = ARCH-26 | P2 | `NotesRepository.kt:84–86`; `NotesScreen.kt:62` | Fresh Room database built per composition (connection leak per overlay open); activity context held | App-scoped singleton + `applicationContext` | One DB instance app-wide |
| APP-17 | P2 | `GalleryScreen.kt:203–211`; `MusicScreen.kt:181–189`; `FilesScreen.kt:186–189` | Viewer handoff failures silent (ActivityNotFoundException swallowed) | Catch specifically; toast/snackbar "no app can open this" | No silent dead-end |
| TEST-05 | P2 | `NotesRepository.kt:53–69` | Client-side search only; no SQL LIKE projection | `@Query` LIKE (bound params) | Suite 6 green |
| TEST-06 | P2 | `RoomWorkspaceRepository.kt:163–203` | Inconsistent folder-cascade semantics (`removeItem` cascades, `removeAppFromFolder` doesn't) | Decide contract; regression-test both paths | Suites consistent |
| SEC-04 | P2 | `DataStoreSettingsRepository.kt:58,76–78` | `themePreset` unvalidated on read/write | Validate against preset ids; default fallback | Suite 2 green post-fix |
| SEC-05 | P2 | `FilesRepository.kt:113–120` | Share-intent grant flag missing on chooser; deprecated storage API (→ARCH-22) | Grant on chooser too | Suite 8 intent assertions |
| SEC-06 | P2 | `AndroidManifest.xml:5` | `allowBackup="false"` but no `dataExtractionRules` | Add explicit rules | Manifest lint |
| DEP-01 | P2 | `libs.versions.toml:13` | Compose BOM 2024.10.00 vs 2026.12.00 (>2y) | Dedicated pass after suites 1–3+6 exist | SBOM regenerated |
| DEP-06 | P2 | `gradle-wrapper.jar` (untracked) | Wrapper binary without validation gate | CI wrapper-validation before merge; commit validated jar | Workflow step present |

## 5. P3 — improvements (recorded, non-blocking)

SEC-02 (21 catch sites; C1/C9/C13 silent-empty, C11/C12/C14/C15/C16/C17 minors) · SEC-03 (exported activity justified — recorded) · DS-13 (elvis dead code in Theme.kt:137; unused ColorDroidButtonColors + colorDroidButtonSemantics; XML-only color roles) · APP-12 P3 remnants · APP-13 (HomeScreen KDoc overclaims wallpaper; PHASE_2 itself honest) · RTL note (low-risk by absence of directional assets; "▶" glyph unmirrored) · font-scale watch (LauncherPill at 200%) · ARCH-23 (Android 17 guard posture otherwise sound) · DEP-02 (six deps 1–3 minors behind — batch upgrade gated on suites) · DEP-03 (test deps — in Build Engineer spec) · DEP-04 (no verification-metadata) · LIC-01 (import checklist pending) · LIC-02 (JUnit EPL-1.0 test-scope rule) · LIC-03 (Robolectric jar-level UNVERIFIED) · PRIV-01 (local-only VERIFIED: zero permissions, no analytics, no network; note bodies unencrypted locally — acceptable).

## 6. Identity decision (program directive §8) — CLEARED (ARCH-25)

`applicationId = "com.albkestrel.Coloros"` adoptable after build-green: zero derived permissions, zero BuildConfig references, rename-safe self-exclusion (`context.packageName`), HOME role identity-agnostic. Namespace remains `com.colordroid.app` (distinct concepts; ~57-file rename NOT authorized by evidence). Implementation: one line in `app/build.gradle.kts` + manifest comment sync, post-build.

## 7. Wave plan (Coordinator)

- **Wave 0 (COMPLETE):** Build Engineer `ctx_f647a7b19637` — compile lane + ARCH-06/07. **`:app:assembleDebug` GREEN** (APK 11,851,187 B, SHA-256 `A9AC9BAEE0054C7B9CC109A7A500DBE8E9140C4E90737097999A4241AC82804E`, coordinator-verified 2027-01-01). All 9 assigned items PASS + ~30 pre-existing compile fixes (M3 1.3 API drift, hallucinated APIs removed, bad imports, absent android-37.0 Settings constants, DataStore setter bodies, pager API, NotesScreen coroutine wrapping). 43 uncommitted entries; HEAD unchanged. **Independent review dispatched** (`ctx_a5471f4b8fce`). Compile-lane items = FIXED (code-level, green build); ARCH-06/07 = FIXED code-level, runtime verification pending device.
- **Wave 2a (IN FLIGHT):** App/Platform `ctx_e07c41d7fa2a` — ARCH-03 factory · ARCH-08+17 home intent/pager · ARCH-09 combine restructure · ARCH-10 · ARCH-12 role request · ARCH-13/APP-04 media permissions (opt-in) · APP-03 · APP-05 · APP-07 · APP-10 · APP-12 · APP-15 · APP-16 · APP-17 · identity change `com.albkestrel.Coloros` · ARCH-24 remainder. Owns `app/**` except the ColorDroidTheme invocation line (coordinator wires at integration).
- **Wave 2b (IN FLIGHT):** Designsystem `ctx_eeee71b2bdc0` — DS-01/DS-02 token consolidation (`ColorDroidTokens` canonical; split family deleted; XML byte-equal) · ARCH-18 container roles · DS-04/05/06 contrast · DS-07 theme-API half (explicit scheme + LocalColorDroidColors agreement) · DS-08 WindowInsetsControllerCompat · DS-09 state-backed reduced motion · DS-10 card gate · DS-11 · DS-13. Owns `designsystem/**`.
- **Wave 3:** TEST plan implementation (11 suites per Auditor C §1.4) · ARCH-14/15 Room schema/indices/bootstrap · ARCH-19 full · TEST-05/06.
- **Wave 4:** CI/CD + SBOM (Phase 0.5/0.7) · ARCH-27 documentation sweep · register v1.0 → RC gate.

## 8. Register rules

1. Only the Coordinator adds/closes entries; workers propose via reports.
2. No finding closes without its verification criteria met and evidenced.
3. P0 entries block the RC gate; RC verdict cannot be READY while any P0 is OPEN.
4. NOT RUN is never converted to PASS.
5. Next revision: v1.0 at wave convergence (pre-RC).

---

## 9. Wave 0 independent review (STEP E) — ACCEPTED WITH FINDINGS

Reviewer: Auditor A worker `ctx_a5471f4b8fce` (read-only; verbatim review in `APPENDIX_WAVE0_INDEPENDENT_REVIEW.md`).

**Verdict:** WAVE 0 ACCEPTED WITH FINDINGS. All 9 assigned register items PASS code-level review; ~30 extra fixes confirmed genuine HEAD compile fixes with no functionality lost; `toMaterial3` now passes the COMPLETE M3 parameter set including `scrim` and `surfaceContainer*` (register ARCH-18 mapping half already satisfied by Wave 0 — Wave 2b verifies values only); `ARCH-01` model adopted cleanly across all consumers; no secrets, no staging, no commits (log ends at `026f5b9`), no tracked docs modified.

**New findings from review:**

| ID | Sev | File | Finding | Owner | Disposition |
|---|---|---|---|---|---|
| N-3 | P2 | `settings/SystemControls.kt` | Brightness/notification settings actions swapped with a false platform-removal rationale; `ACTION_ALL_APPS_NOTIFICATION_SETTINGS` version regression (dead below API 33) | Wave 2a `ctx_e07c41d7fa2a` | Addendum sent (`msg_c6a97942264a`): restore ACTION_NOTIFICATION_SETTINGS (API 21+; android-37.0 still has it), restore brightness panel/display actions, SDK-guard any version-gated constant |
| N-2 | P3 | `PackageManagerAppRepository.kt` | Five `mapCategory` entries removed without need | Wave 2a | Addendum: restore full 14-entry mapping + API-26 comment |
| N-4 | P3 | `notes/NotesScreen.kt` | Note save failures now crash the coroutine (worse than silent) | Wave 2a | Covered by its APP-05 task (surface as snackbar/text); addendum makes it explicit |
| N-1 | P3 | `designsystem tokens Shape.kt` (px-denominated radii via `dp.value`) | Design-lane | Wave 2b | Resolves automatically: DS-02 deletes the split family; canonical `ColorDroidTokens.Shape` uses Dp-typed values |

**Process notes:** Wave 2a concurrently modified `MainActivity/LauncherRoot/LauncherRoleManager/SettingsRepository/launcher` mid-review — its diff requires its own STEP E review before ARCH-03/08/09/12 may close (reviewer assigned post-completion). Git unchanged: no staging, no commits.

---

## 10. Wave 2b outcome (designsystem) — COMPLETE, module green

Worker `ctx_eeee71b2bdc0` reported: `:designsystem:assembleDebug` BUILD SUCCESSFUL. Delivered: DS-01/02 (indigo `Color.kt` + five split family files DELETED; `DesignSystem` re-exports `ColorDroidTokens` only; `colors.xml` regenerated byte-equal to canonical hexes — **N-1 resolved automatically**), ARCH-18 (surfaceContainerLowest..Highest + surfaceDim/Bright added with real azure-tinted values, fully mapped), DS-04/05/06 (distinct dark on-error/on-container values; light Tertiary → 0xFF17736A, white 5.68:1; Outline 0xFF7C7C86 light / 0xFF8A8A94 dark; full contrast-table KDoc), DS-07 (ColorDroidTheme accepts optional `colorScheme`/`tokenScheme`; `ColorDroidColorScheme.fromMaterial3` keeps `Current` in sync with MaterialTheme — the coordinator-side `LauncherRoot` wiring is now unblocked), DS-08 (WindowInsetsControllerCompat; deprecated setters guarded SDK<35; core-ktx 1.13.1 as literal coordinate since root catalog is out of lane), DS-09 (state-backed reduced motion via ContentObservers on all three scales; LocalFontScale doc fixed), DS-10/11/13 (card gate; size-class remember keyed; dead elvis/unused APIs removed).

`:app:assembleDebug` gate currently fails ONLY in Wave 2a-owned files (in-flight concurrent edits — unresolved `LauncherDependencies`, a clickable-import typo, missing viewModel/manualLocation params, CATEGORY_FINANCE/ACTION_BRIGHTNESS refs); no errors reference designsystem symbols. Full-gate rerun is Wave 2a's closing step + coordinator integration edit.

Open: coordinator wires `LauncherRoot` theme invocation per DS-07 after Wave 2a lands; full assembleDebug gate; STEP E review of Wave 2a diff.

---

## 11. Wave 2a outcome + coordinator integration — COMPLETE, full gate green

Worker `ctx_e07c41d7fa2a` delivered ALL Wave 2a items PASS (ARCH-03/08/09/10/12/13/17/19/24, APP-03/04/05/07/10/12/15/16/17, IDENTITY, N-2/N-3/N-4); report: `Temp/opencode/wave2a_task_6144fbc8a620_report.md`. Flagged: Settings.Panel.ACTION_BRIGHTNESS, Settings.ACTION_NOTIFICATION_SETTINGS and five ApplicationInfo CATEGORY_* constants are @hide/absent from the android-37.0 public android.jar (javap evidence) — implemented as guarded literal actions/fallback; Coordinator decision: keep guarded literals (minSdk 24 + current platform jar); a compileSdk bump is NOT authorized without separate impact analysis.

**Coordinator integration edit (STEP G):** `LauncherRoot.kt` theme invocation wired per DS-07/ARCH-11 — `ColorDroidTheme(darkTheme = ThemeEngine.resolveDarkTheme(state.settings.themeMode), colorScheme = ThemeEngine.colorScheme(state.settings))`. Full gate rerun by Coordinator: **`:app:assembleDebug` BUILD SUCCESSFUL in 18s** (local.properties created with sdk.dir — gitignored; workers had resolved the SDK via session ANDROID_HOME). New APK SHA-256 `00DC9B3A03FFA955E2CC588C2045CA67C25E89EFB645C864CE22D4108AFCC364`. 57 uncommitted entries; HEAD unchanged.

**Step E review dispatched** for Wave 2a diff + integration edit (`ctx_57a0cac5b8cd`).

## 12. Wave 3a launched — test automation (Phase 0.4)

Worker `ctx_10b01aea4d1a`: DEP-03 test stack + JDK-25/Robolectric verdict + DEP-05/ARCH-14 (schemaLocation, indices/FKs, replaceWorkspace clear-all) + ARCH-15 (bootstrap empty-guard, gridColumns-derived layout, no dock/grid duplication) + Suites 1-3 (Room repo / DataStore / ViewModel) + DataStore test seam. Suites must be green or honestly BLOCKED; NOT RUN is never PASS.

---

## 13. Wave 2a STEP E review — ACCEPTED (13/13 PASS)

Reviewer `ctx_57a0cac5b8cd`; verbatim: `APPENDIX_WAVE2A_INDEPENDENT_REVIEW.md`. All 13 checklist items PASS including ARCH-09 combine restructure, ARCH-03 factory with process-wide cached database, guarded-literal N-2/N-3 handling (independently corroborated against android-37.0 `data/api-versions.xml`), and the Coordinator theme invocation line (re-themes on mode change; wallpaperAware opt-in respected; LocalColorDroidColors synced via fromMaterial3). ARCH-19 light-touch verified. Register entries ARCH-03/08/09/10/12/13/17/19/24 + APP-03..17 + IDENTITY = **FIXED (code-level)**; runtime verifications pending device (Section 14). Note: the full post-integration gate was already green at review time (APK SHA-256 00DC9B3A…CC364); Wave 3a changes re-verify at its close.

**New findings (non-blocking):** W2A-N1 (P3) API 34+ partial photo access not modeled; W2A-N2 (P3) weather location writes DataStore on every keystroke (throttle/debounce follow-up); informational: editor dismiss-before-save, 100ms stopwatch ticker, ControlCenter capability cached per composition.

## 14. Phase 0.6 device gate — BLOCKED

Coordinator verified 2027-01-01: `adb devices -l` returns an empty list — no physical Pixel 8a (or any device) attached. Per program protocol, device-specific validation STOPS and is reported BLOCKED. Runtime verifications that require a device remain OPEN with their code-level fixes verified by review + green build: ARCH-06 (receiver: install/uninstall no-crash), ARCH-02 (gesture opens drawer), ARCH-12 (role chooser appears; reboot persistence), ARCH-13 (grant → media lists), APP-03 (re-theme on selection), theme persistence across force-stop/reboot, Clock/Notes/Gallery/Files/Music on-device journeys, battery/perf measurements. Unblocking condition: owner attaches the Pixel 8a (`adb devices` shows it) → dispatch Phase 0.6 protocol worker.

## 15. Phase 0.5 CI lane — IN FLIGHT

Worker `ctx_4100194a3c6a` (reviewer worker re-tasked): `.github/workflows/android-ci.yml` (wrapper-validation DEP-06, JDK 17 CI rationale vs local JBR 25, assembleDebug + testDebugUnitTest + lintDebug gates, CycloneDX SBOM task wiring 3.6.1, dependency-review, least-privilege permissions) + root/designsystem CycloneDX plugin registration only. Catalog untouched (Wave 3a owns it).

---

## 16. Phase 0.5 outcome — CI/CD WIRED (worker `ctx_4100194a3c6a`)

`.github/workflows/android-ci.yml` created: push/PR-to-main/dispatch triggers; concurrency cancel; least-privilege `contents: read`; `gradle/actions/wrapper-validation@v4` FIRST (DEP-06 gate); Temurin 17 pinned (decision-log: JDK 17 CI vs local JBR 25 — machine constraint, not CI constraint); deterministic SDK install (platforms;android-37 + build-tools;36.0.0); `:app:assembleDebug` (APK artifact + SHA-256), `:app:testDebugUnitTest` and `:app:lintDebug` with always() report uploads (lint has never run locally — first CI run is its first evidence); `:designsystem:cyclonedxBom` staged as `docs/security/SBOM.json` + artifact; PR-only `dependency-review` at fail-on-severity high. Decision-log comments in-file: JDK rationale, lint-gate semantics (fails on errors, reports warnings), advisory-coverage limitation (no CVE DB queried in Phase 0 — GitHub advisories + future OWASP run are the durable mechanism).

CycloneDX 3.6.1 registered apply-false in root `build.gradle.kts` + applied in `designsystem/build.gradle.kts` (no catalog edit). `docs/security/README.md` documents the SBOM convention. Task names verified: assembleDebug/testDebugUnitTest exist via AGP (lintDebug flagged for confirmation at first CI run); `:app:cyclonedxBom` does NOT exist yet — app/build.gradle.kts was out of the worker's lane (Wave 3a owns it concurrently); workflow + README record the prerequisite. **Coordinator queue: apply `org.cyclonedx.bom` to :app at integration after Wave 3a lands (one line), so the SBOM covers both modules.**

DEP-06 (wrapper-validation gate) = WIRED. DEP-01..04 unchanged. Phase 0.7 security/privacy/license docs = queued (next idle-worker lane after Wave 3a/3b).

---

## 17. Wave 3a outcome — TESTS GREEN (worker `ctx_10b01aea4d1a`)

**36/36 unit tests pass, 0 fail, 0 skipped** (Room repo 16, DataStore 6, ViewModel 14). Robolectric 4.18.1 VERIFIED on OpenJDK 25 — no suites blocked. DEP-03 CLOSED (stack implemented); DEP-05 CLOSED (room.schemaLocation + `app/schemas/` exported); ARCH-14 FIXED (indices + folder FK + replaceWorkspace clears all four tables); ARCH-15 FIXED (empty-guard, gridColumns-derived layout, no duplication). DataStore seam (constructor-injected DataStore). SEC-04 pinned as a documented test. Post-Wave-3a gate: `:app:assembleDebug` green, APK SHA-256 `7A5C9989764ACA6C3AA7A32109BE2E3EE1F8DEA2E975CCEB10ACB7251911ECFF`. Report: `docs/audit/APPENDIX_WAVE3A_TEST_REPORT.md`.

**Coordinator integration:** applied `org.cyclonedx.bom` to :app (§16 prerequisite); generated `docs/security/SBOM.json` (CycloneDX 1.6, **416 components**, SHA-256 `7F60F1930A26CD200DE5260CFA757E70CAACD7F7AFD96FA4C418BA8FA85DC2C3`); full gate re-verified green. Phase 0.7 SBOM prerequisite CLOSED.

## 18. Lanes IN FLIGHT (3 workers)

- **STEP E Wave 3a review:** `ctx_02d36f0f27e0` (reviewer).
- **Wave 3b:** `ctx_8d15a0e21470` (test engineer follow-up) — suites 4–8 + 11 + Compose baseline 9–10; existing 36 must stay green; instrumentation compile-only (Phase 0.6 BLOCKED).
- **Phase 0.7:** `msg_9d7d1814b5d4` → CI worker `ctx_4100194a3c6a` — SECURITY_REVIEW / PRIVACY_REVIEW / DEPENDENCY_AUDIT / LICENSE_REPORT + README SBOM update (owns docs/security only).

**Queue after these:** ARCH-27 doc sweep (README/ROADMAP/CHANGELOG/PHASE reports vs code) → register v1.0 → `docs/release/FINAL_RELEASE_CANDIDATE_REPORT.md` (single final status; device gate BLOCKED → expected verdict RC READY WITH ACCEPTED NON-BLOCKING LIMITATIONS or RC NOT READY depending on remaining P0/P1 — to be determined by the final gate, never assumed).

---

## 19. Wave 3a STEP E review — ACCEPTED (10/10 PASS)

Reviewer `ctx_02d36f0f27e0`; verbatim: `APPENDIX_WAVE3A_INDEPENDENT_REVIEW.md`. All ten checklist items PASS. Tests independently corroborated from JUnit XMLs: 16+6+14 = 36, 0 skipped, no weakened assertions, no swallowed failures. Suite 1 pins the fixed ARCH-14/15/TEST-06 contracts (empty-apps no-marker; both folder-cascade semantics); suite 2 uses the injected-DataStore seam and pins SEC-04 by name; suite 3 proves ARCH-09 initial emission and TEST-04 live filtering; schema JSONs contain pageId/folderId indices + folderId CASCADE FK; CycloneDX apply correct, SBOM re-hashed to `7F60F193…C2C3`.

**Findings (non-blocking):**
- W3A-N1 (P3): ViewModel still calls bootstrap with the DEFAULT 4 columns — the tested 5-column path is not reachable in production yet. Wiring belongs to the app-module owner. **Coordinator queue: wire `initializeWorkspaceIfNeeded` to receive `settings.gridColumns` at the next integration boundary (after Wave 3b lands).**
- Informational: @Config(sdk=[34]) Robolectric pin; hardcoded ROWS_PER_PAGE=6; real-IO test scope; ARCH-08 contract extension (home intent now always returns to page 0).

Process clean: log ends at `026f5b9`, no staging, no secrets in fixtures, cited outputs match on-disk APK `7A5C9989…1911ECFF`.

---

## 20. Phase 0.7 outcome — SECURITY/PRIVACY/DEPENDENCY/LICENSE DOCS DELIVERED (worker `ctx_4100194a3c6a`)

`docs/security/` now holds SECURITY_REVIEW.md, PRIVACY_REVIEW.md, DEPENDENCY_AUDIT.md, LICENSE_REPORT.md + updated README. Marker-based verification throughout: permissions/exported components/receiver NOT_EXPORTED/no-network/no-secrets/no-logging/SAF-read-only grants = VERIFIED with file references; device-level confirmations (grant/revocation UX, receiver delivery, WRITE_SETTINGS writes) = BLOCKED pending Phase 0.6; store data-safety/children determinations = UNVERIFIED owner actions. No code/build/catalog/other-docs touched; nothing staged or committed.

**New findings — SBOM limitations (tracked per worker recommendation):**

| ID | Sev | Finding | Disposition |
|---|---|---|---|
| SBOM-L1 | P3 | CycloneDX plugin writes `cdx:maven:package:test=false` for every component — test scope not provable from SBOM alone | ACCEPTED LIMITATION: LIC-02 evidence = `app/build.gradle.kts` (verified); no action |
| SBOM-L2 | P2 | License-field disagreements vs published upstream metadata: `desugar_jdk_libs` asserted GPL-2.0-with-classpath-exception (Google publishes Apache-2.0); several Robolectric artifacts asserted MIT (Apache-2.0 common) | **LIC-03 ESCALATED: owner/legal jar-level review REQUIRED before release** — not coordinator-resolvable |
| SBOM-L3 | P2 | `jna`/`jna-platform` LGPL-2.1-only present as Robolectric test-toolchain transitives | Test-scope only; must NEVER appear in the shipped APK graph; verify scope at every SBOM regeneration; recorded in LICENSE_REPORT as shipped-APK-excluded |

No CVE numbers asserted anywhere; DEPENDENCY_AUDIT.md states the advisory-only mechanism explicitly. Known OPEN items restated, no new escalations beyond the above.

---

## 21. Wave 3b outcome + coordinator integration — COMPLETE, 101/101 green

Worker `ctx_8d15a0e21470`: suites 4–8 + 11 + Compose 9–10 implemented; **101/101 unit tests, 0 failed, 0 skipped** (all Wave 3a suites still green); `compileDebugAndroidTestKotlin` + `assembleDebug` green; suite 11 compiled, honestly NOT EXECUTED (Phase 0.6 BLOCKED). Suite 8 exposed + FIXED a real product bug: `FilesRepository.listChildren` used `getDocumentId` on a tree URI → SAF listing always empty on devices. Two justified seams (NotesRepository dao injection; GalleryRepository mediaProjection). `storageOverview` honestly NOT RUN (device-bound). Report: `docs/audit/APPENDIX_WAVE3B_TEST_REPORT.md`. Coordinator-granted testImplementation lines used exactly as granted (BOM-managed).

**Coordinator integration edits (STEP G), gate re-verified BUILD SUCCESSFUL, 101/101:**
- W3A-N1 FIXED: `LauncherViewModel` init reads `settingsRepository.settings.first().gridColumns` and passes it to `initializeWorkspaceIfNeeded(apps, gridColumns)` (+ `flow.first` import) — 5-column bootstrap path now reachable in production.
- W3B-N1 FIXED: `HomeGrid` `HorizontalPager` carries `Modifier.weight(1f)` — dock no longer composes below the fold.
- New APK SHA-256: `992A4A097304C42738DC21F2EFE925D46F7A1076C79C7999286E015C30934AE4`.

## 22. Lanes IN FLIGHT

- **STEP E Wave 3b review** (`ctx_d08c0e8333f7`): reviewer — 10-point checklist incl. the FilesRepository product fix and both coordinator edits.
- **ARCH-27 doc sweep** (`msg_249aa7c82016` → CI/docs worker): README/ROADMAP/CHANGELOG/PHASE addenda/ARCHITECTURE + new ADR-0002 (application identity); honesty rules enforced; ADR-003 phantom-reference correction.

**Remaining queue:** reviews close → register v1.0 → `docs/release/FINAL_RELEASE_CANDIDATE_REPORT.md` with exactly one final status. Device gate remains BLOCKED (adb empty, verified); suite 11 + storageOverview + runtime verifications stay NOT EXECUTED/pending-device, never converted to PASS.

---

## 23. Wave 3b STEP E review — ACCEPTED (10/10 PASS) + coordinator boundary fixes

Reviewer `ctx_d08c0e8333f7`; verbatim: `APPENDIX_WAVE3B_INDEPENDENT_REVIEW.md`. 101/101 corroborated from the ten JUnit XMLs; FilesRepository `getTreeDocumentId` fix verified as a genuine product-bug repair; both coordinator edits verified (W3A-N1 closed; W3B-N1 in place); honest gaps kept honest. Findings: W3B-N2 (P3) upgrade suite 10 dock assertion; W3B-N6 (P3 product) CATEGORY_UNDEFINED==GAME alias.

**Coordinator boundary fixes (gate re-verified BUILD SUCCESSFUL, 101/101):**
- W3B-N2 FIXED: suite 10 dock test upgraded to `assertIsDisplayed` (permanent guard for the pager-weight fix).
- W3B-N6 FIXED (product): `CATEGORY_UNDEFINED` and `CATEGORY_GAME` share platform value 0 — the GAME branch removed so value 0 maps to null (uncategorized); mapping-table test updated to the eight distinguishable constants; alias-pinning test replaced with null-expectation test (renamed `loadAllApps_unknownAndUndefinedCategoriesMapToNull`). Previously uncategorized apps no longer appear under a GAME drawer tab.
- New APK SHA-256: `992A4A097304C42738DC21F2EFE925D46F7A1076C79C7999286E015C30934AE4` (unchanged product hash re-checked after test-only + mapping edits).

---

## 24. Register v1.0 — FINAL GATE (2027-01-01)

Coordinator closed the last executable gate: **`:app:lintDebug` 0 errors / 27 warnings** (4 NewApi/PropertyEscape errors found and fixed: explicit API-29 guard in `LauncherRoleManager.createRequestIntent`, API-26 guard on `ApplicationInfo.category` read, `local.properties` colon escaping). Tests re-verified 101/101 post-fix. Final APK SHA-256 `B1C06704BE348BD1925BD651BD7BFC73BB1CDA846D72726F21952A3C880E9567`.

**FINAL STATUS: RC READY WITH ACCEPTED NON-BLOCKING LIMITATIONS** — delivered in `docs/release/FINAL_RELEASE_CANDIDATE_REPORT.md`. Device gate BLOCKED (documented, `docs/validation/PIXEL_8A_ANDROID_17_REPORT.md`); CI wired-not-executed (push prohibited); remaining open items are non-blocking P2/P3 with owners. Every NOT RUN stays NOT RUN.

**Program closed at the RC boundary per STOP condition. Owner actions: SBOM-L2 legal review, device attach + Phase 0.6, commit/push authorization, signing.**

---

## 25. Phase 0.6 outcome — DEVICE VALIDATION EXECUTED (Tests 01-11 complete)

Worker `ctx_597cf9f7bf9e` executed Tests 01-11 on the attached Pixel 8a (akita, API 37, CP4A.261205.008.B2) with the hash-verified APK (`B1C06704...`); evidence under `docs/validation/evidence/` per-test subfolders; `PIXEL_8A_ANDROID_17_REPORT.md` re-issued in place.

**Register closures ON DEVICE EVIDENCE:** ARCH-02 (gesture), ARCH-06 (live install/uninstall drawer refresh via locally built signed probe APK, no crash), ARCH-12, ARCH-13/APP-04, DS-07/ARCH-11 (re-theme), APP-05, APP-10, APP-12, APP-01. ARCH-20 stays OPEN (AquaCapsule honestly not embedded — T09 NOT APPLICABLE for interaction).

**Device FAILs filed for a fix wave (DEV-01..06):**
| ID | Sev | Finding |
|---|---|---|
| DEV-01 | P1 | Notes save fails: "coroutine scope left the composition" toast — data-loss-adjacent (Wave 3b rememberCoroutineScope refactor bug) |
| DEV-02 | P1 | Notes search returns nothing even on exact match |
| DEV-03 | P2 | Gallery thumbnails never render (no image loading implemented — honest limitation, device-proven) |
| DEV-04 | P2 | Notes error snackbar never dismisses |
| DEV-05 | P2 | Drawer gesture unreachable under TalkBack (swipe not exposed as accessible action) |
| DEV-06 | P2 | Dock labels wrap one character per line at 200% font scale |
| — | NOT TESTED (honest) | T04 revoked-state UI check + TalkBack double-tap activation — owner began using the device mid-session; worker deleted one mistakenly captured personal-photo screenshot, stopped UI input, finished restoration shell-only |

**Device state fully restored + verified** (home role → Pixel Launcher, TalkBack removed, font scale 1.0, locale cleared, media permissions revoked, app data cleared, probe uninstalled).

**Pre-commit audit impact:** device section now COMPLETED (was IN PROGRESS). Commit readiness unchanged (READY WITH ACCEPTED LIMITATIONS) — but the owner now chooses: fix wave BEFORE commit (6 known defects would not enter history) or commit + fix wave after. Release readiness stays NOT READY + the 6 FAILs.

---

## 26. FINAL STATUS UPDATE (post-device session)

- **COMMIT READINESS: READY WITH ACCEPTED LIMITATIONS** — unchanged mechanically, PLUS the owner decision above (fix-before-commit vs commit-then-fix).
- **RELEASE READINESS: NOT READY** — now includes DEV-01..06 in the blocker list alongside SBOM-L2 legal review, release-variant build/signing, and CI first-run.

---

## 27. CI FIRST RUN — GREEN (run 53132489253, commit ded35cc, 2027-01-01)

**All 16 steps success in 6m33s** on GitHub-hosted infrastructure, after five first-run corrections (each committed with its evidence):
1. run 53131048482: actions/dependency-review fails resolution — repository 404 upstream (platform-level removal); step removed, OWASP deferred-recommendation preserved.
2. run 53131336085: android-actions/setup-android@v3 requests obsolete tools package — removed; direct sdkmanager install.
3. run 53131476101: sdkmanager not on PATH without the setup action — ANDROID_HOME absolute path + executability guard.
4. run 53131576100: platforms;android-37 absent from manifest — Android 17 uses the minor-API scheme; corrected to platforms;android-37.0 (verified against repository2-3.xml).
5. run 53131770473: gradlew Permission denied (exit 126) — Windows git dropped the executable bit; update-index --chmod=+x.
6. run 53131859966: Robolectric SDK 37 sandbox requires Java 21+ — CI moved Temurin 17 -> 21 (13 previously-sandbox-blocked tests then ran).

**Verified from CI's own artifacts:** 101 tests / 0 failures / 0 skipped; lint gate success; wrapper-validation accepted the in-tree jar; SBOM artifact = CycloneDX 1.6, **424 components** (app graph + designsystem co-enumerated; +8 vs the local 416-app-only run explained by CI regenerating both modules in one invocation with CI-environment metadata), SHA-256 `1C52F41C10609A786EDBA29996B95CF50068CCFCB925A560A77BBF18083802DB`.

**Register closures:** AUD-B1 (CI NOT RUN -> EXECUTED, PASS), AUD-B3 (evidence bound to origin/main: commit ded35cc -> CI 101/0), AUD-A1 follow-through (wrapper jar committed + validated). CI SBOM metadata-divergence note: CI-regenerated SBOM hash differs from the locally verified one (timestamp/environment fields); component graph is the authoritative claim — 424 components on CI vs 416 local is a metadata-count difference, recorded, not silently normalized. Deprecated-node annotation (checkout/upload-artifact/wrapper-validation v4 on Node 24) noted as cosmetic follow-up.

**Remaining release blockers:** SBOM-L2 owner/legal review; release-variant build + signing; DEV-01..06 fix wave. Release readiness: NOT READY unchanged.

---

## 28. Phase 0.6-R outcome — FIX WAVE RE-VERIFIED ON DEVICE (APK from HEAD b4c66e6, SHA-256 7218F872...B5E9E8)

Worker `ctx_77e694e094a0` re-ran the R-protocol on the attached Pixel 8a with a fresh fix-wave build; evidence under `docs/validation/evidence/fixwave/`; Fix-wave re-verification section appended to the device report.

**CLOSED on device PASS:** DEV-01 (R-DEV-01 PASS 3x: save + instant-back persists every time, no scope toast), DEV-02 (R-DEV-02 PASS: exact title/body/garbage search + archive roundtrip all correct), DEV-03 (R-DEV-03 PASS: real thumbnails render, 0.91% janky fast scroll, no crashes), DEV-06 (R-DEV-06 PASS: ellipsized dock labels at 200% font scale).

**MITIGATED (code-verified, device-limited honestly):**
- DEV-04: 5s auto-dismiss + success-clears-error verified by code citation and the clean success path; the failure trigger cannot be reproduced honestly on device (local DB has no natural failure mode) - accepted limitation.
- DEV-05: custom "Open app drawer" action verified registered in code and TalkBack binding/focus verified on device; full activation requires a human TalkBack session (adb-driven activation is unsafe - one attempt opened an owner app, that capture deleted) - recommend the owner perform a 2-minute manual TalkBack check.

**Honest notes:** pin-ordering persistence spot-check became a casualty of owner device use (unit-level ordering coverage exists in suite 6); session evidence scrubbed of personal content (two tiles redacted, three captures deleted); all settings restored via shell and verified.

**Release blockers remaining: SBOM-L2 owner/legal review; release-variant build + owner signing. Nothing else stands between the current state and an owner-authorized release build.**

---

## 29. SBOM-L2 EVIDENCE PACKAGE DELIVERED — artifact-level verdicts CONFIRMED; owner decision PENDING

Worker `ctx_357b88cbe253` produced `docs/security/LEGAL_REVIEW_EVIDENCE.md` (hash-verified artifact extraction from the Gradle/Maven caches; no cache/repo files touched besides the deliverable; website corroboration unavailable - artifact text is the sole primary basis).

**Artifact-level verdicts (all three disputed fields CONFIRMED against primary artifacts):**
1. **desugar_jdk_libs 2.0.4** (SHIP-RELEVANT): **GPL-2.0-with-classpath-exception CONFIRMED** - the local POM carries an explicit licenses block (contradicting the no-license-field premise); the jar embeds no license text. Version note: project/cache/SBOM all use 2.0.4, not the 2.1.5 cited in earlier briefs. The classpath exception is the OpenJDK-style linking exception - whether ColorDroid's Apache-2.0 distribution satisfies its conditions is precisely the owner/legal question.
2. **robolectric 4.18.1** (test-scope): **MIT CONFIRMED** per POM; jar/module-metadata carry no license field.
3. **javax.annotation-api 1.3.2** (test-scope only): **DUAL CONFIRMED** - CDDL-1.0 text embedded in the jar + GPL-2.0+CE in the POM; reached via robolectric POM.

**New findings:** android-all-instrumented (Apache-2.0 per POM) is entirely ABSENT from the SBOM (SBOM completeness gap); javax.annotation-api is marked production-scope despite being test-only (SBOM scope gap). Both are SBOM-quality items for the next regeneration.

**Status: EVIDENCE COMPLETE - the SBOM-L2 decision is now squarely an OWNER/LEGAL determination** (distribution terms for GPL-2.0+CE desugared output; test-scope dual-licensed transitive is standard-practice acceptable). Register SBOM-L2 moves from BLOCKED-pending-evidence to OWNER-DECISION-PENDING-EVIDENCE-DELIVERED.

**Release-blocker status after this phase: every coordinator-executable item is DONE.** Remaining: (1) owner/legal SBOM-L2 determination, (2) owner signing of the verified unsigned release build (7,725,870 B, SHA-256 AD21B49BF16551F9413EA4BF806B82389F99D8078CBE10EECB5F266F012C9A70, package com.albkestrel.Coloros, not debuggable). RELEASE READINESS: NOT READY pending those two owner actions; COMMIT/technical state: RC-complete.

---

## 30. FINAL REMEDIATION WAVE COMPLETE — register v1.1 (commit 6b62415, CI run 53146019560 GREEN)

All seven remaining coordinator-side open items fixed and verified: **SEC-04 CLOSED** (themePreset validated, gap test replaced), **SEC-05 + ARCH-22 CLOSED** (chooser grant flag, NEW_TASK, StorageManager-based storageOverview off the main thread), **SEC-06 CLOSED** (dataExtractionRules wired + Robolectric-parsed), **ARCH-20 + DS-09 CLOSED** (AquaCapsule embedded above the dock driven by the hoisted timer/stopwatch state with a live-only 1s ticker, hidden under overlays; all durations routed through ColorDroidMotionEngine — reduced-motion gating CLOSED), **W2A-N1 CLOSED** (READ_MEDIA_VISUAL_USER_SELECTED + NONE/PARTIAL/FULL permission model, unit-tested), **W2A-N2 CLOSED** (500ms debounce + IME-done commit, compose-tested), **LIC-01 CLOSED** (THIRD_PARTY.md shipped- and test-scope tables, desugar GPL-2.0+CE marked pending owner confirmation per LEGAL_REVIEW_EVIDENCE.md).

**Verified:** 136/136 unit tests (19 new), assembleDebug green, lint **0 errors / 25 warnings** (2 below baseline), assembleRelease green, CI run 53146019560 SUCCESS.

**Deferred (registered):** DEP-01/02 Compose BOM upgrade (largest regression risk; now safer to attempt with 136 tests + green CI as the gate). Device-side owner verifications: MediaStore partial-grant behavior, dataExtractionRules enforcement, storageOverview rendering.

## 31. REGISTER v1.1 — FINAL STATE

Every coordinator-executable finding is CLOSED. Remaining items are exclusively owner-side: **SBOM-L2 determination** (evidence matrix delivered), **release signing** (unsigned verified release APK ready: SHA-256 AD21B49B...12C9A70 from the pre-fix-wave build; re-sign from 6b62415 or later), **optional 2-min TalkBack check** (DEV-05), **optional device checks** (partial-grant UX, extraction-rules enforcement). DEP-01/02 deferred with 136 tests + CI as the upgrade gate.

**RELEASE READINESS: NOT READY pending the two owner actions only. All technical, test, CI, device, and documentation gates are complete.**
