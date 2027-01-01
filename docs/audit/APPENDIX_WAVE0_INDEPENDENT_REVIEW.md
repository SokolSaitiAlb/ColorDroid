# Wave 0 Independent Review (STEP E) — Build Engineer Diff vs HEAD `026f5b9`

**Reviewer:** Auditor A session (read-only) · **Task:** task_4ef122ded056 · **Dispatch:** ctx_a5471f4b8fce
**Scope reviewed:** the Build Engineer's uncommitted working tree (Wave 0): version-catalog bump, regenerated wrapper, ~30 compile fixes, 9 assigned register items.
**Method:** `git log/status/diff` + file reads only. No builds run (coordinator-verified green `:app:assembleDebug`, APK SHA-256 `A9AC9BAE…AC82804E`, taken as given).
**Snapshot discipline (important):** the working tree is a *moving target*. At review start, `MainActivity.kt`, `LauncherRoot.kt`, `LauncherRoleManager.kt`, `SettingsRepository.kt` were unmodified; mid-review they appeared as modified (Wave 2a `ctx_e07c41d7fa2a` in flight — ARCH-03 factory, ARCH-12 role request + fixed fallback intent, weather-location setting, ARCH-09 combine restructure, ARCH-10 query reset are landing now). Those files' diffs are **out of STEP E scope**; every verdict below refers to the Wave 0 state I captured. Re-review is required after Wave 2a/2b settle.

---

## Checklist verdicts

### 1. ARCH-01 — LauncherApp rewrite: **PASS**

- `LauncherApp.kt` (working tree) now declares exactly `(id: String, label, packageName, activityName: String, icon: ImageBitmap? = null, category: String? = null, isSystemApp = false, isInstalledApp = false)` — matches the model the repository/UI always assumed.
- `Drawable.asLauncherImageBitmap(size: Int): ImageBitmap?` added at file bottom: square canvas at `size.coerceAtLeast(1)`, `setBounds(0,0,side,side)`, `draw(canvas)`, `asImageBitmap()`, wrapped in try/catch → null on failure. Deterministic, allocation-bounded.
- `iconPainter`, `BrandMarkPainter`, `DrawerCategory`, `componentName`: **fully gone** (`Select-String` across `launcher/*.kt`: zero hits; diff shows them deleted, not renamed).
- Consumers: `PackageManagerAppRepository` now constructs `LauncherApp(id, label, packageName, activityName, icon = runCatching { info.loadIcon(pm).asLauncherImageBitmap(64) }.getOrNull(), category, isSystemApp, isInstalledApp)` — exact match; icon source improved from `pm.getDrawable(info.icon)` to `info.loadIcon(pm)` (correct for adaptive icons). `LauncherViewModel` (appMap/associateBy), `HomeScreen` (`IconBox(bitmap: ImageBitmap?)`, `key = { it.id }`), `SearchScreen`/`AppDrawerScreen`/`FolderScreen` (`key = { it.id }`) all read only existing properties. No leftover mismatches found.
- Note: icon decode now happens inside `loadAllApps()` on `Dispatchers.IO` — unchanged, correct.

### 2. ARCH-02 — Swipe-up gesture: **PASS** (one device-verification caveat)

- `HomeScreen.kt` working tree: `onDrag = { change, dragAmount -> totalY += change.positionChange().y; change.consume() }`, `onDragEnd { if (totalY < -drawerThresholdPx) onOpenDrawer(); totalY = 0f }`, `onDragCancel { totalY = 0f }` — accumulation, consumption, and reset are all present.
- Threshold: `val density = LocalDensity.current; val drawerThresholdPx = with(density) { 64.dp.toPx() }` — dp-based, not raw pixels. Matches the register's correction direction.
- `rememberPagerState(pageCount = { pageCount })` — modern lambda overload, correct.
- Grid/pager interplay reasoning (static): the parent detector runs in the Main pass *after* descendants; `PointerInputChange.positionChange()` reports the consumption-aware remaining delta, so deltas the `HorizontalPager`/`LazyVerticalGrid` already consumed for scrolling do not meaningfully inflate `totalY`, and horizontal drags contribute ~0 to the y-axis. `change.consume()` in the ancestor is a no-op for already-consumed changes and cannot retro-block children. Caveat: **device verification still required** (register verification criterion "swipe-up opens drawer" while grid scrolls smoothly); the `totalY` var is captured by the first `pointerInput(Unit)` closure (correct lifetime), and both end/cancel paths reset it, so no stale-threshold leak.

### 3. ARCH-04 — VM setters: **PASS**

- `LauncherViewModel` (Wave 0 snapshot) added:
  ```kotlin
  fun setThemePreset(presetId: String) { viewModelScope.launch { settingsRepository.setThemePreset(presetId) } }
  fun setWallpaperAwareColors(enabled: Boolean) { viewModelScope.launch { settingsRepository.setWallpaperAwareColors(enabled) } }
  ```
- Both delegate 1:1 to the `SettingsRepository` interface methods (which `DataStoreSettingsRepository` implements; write paths verified in the same diff to actually execute `edit { … }`). Persist on `viewModelScope` — correct. `ThemeSettingsScreen.kt:93/111` now resolve.

### 4. ARCH-05 — Intent shadowing: **PASS**

- `FilesRepository.kt`: `import android.content.Intent` added; `private val Intent: android.content.Intent get() = …` **deleted** (diff shows the property removed). `buildOpenIntent`/`buildShareIntent` now resolve the class; `FilesScreen` callers unchanged and valid.

### 5. ARCH-06 — Receiver registration: **PASS** (code-level; runtime check pending device per register)

- `PackageManagerAppRepository.kt` (working tree): receiver object created **inside** `callbackFlow` (fixes the previous class-field pattern where re-collecting the flow would have registered the same receiver twice); `val appContext = context.applicationContext`; `ContextCompat.registerReceiver(appContext, packageChangeReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)`; `awaitClose { appContext.unregisterReceiver(packageChangeReceiver) }` unregisters the **same** context instance that registered it. Exactly the register's correction direction. No double-registration path remains.
- ContextCompat resolves via the new `androidx.core` availability through AGP/`activity-compose` transitive core — confirmed by the green build.

### 6. ARCH-07 — Package visibility: **PASS**

- `AndroidManifest.xml:9-14` adds `<queries><intent><action MAIN/><category LAUNCHER/></intent></queries>` with a rationale comment.
- Zero `<uses-permission>` preserved: full manifest grep shows no permission elements anywhere (only the explanatory comment). HOME/DEFAULT/LAUNCHER intent filter and `singleTask` untouched.

### 7. DS-03 / DS-12 / APP-01: **PASS with one caveat**

- **DS-03 — PASS with caveat.** `percent` import and usage are gone (repo-wide grep: zero hits). `Shape.kt` now uses `CornerRadius(0.dp.value) … CornerRadius(28.dp.value)`. `Full` changed 50%→28, consistent with `ColorDroidTokens.Shape.Full = 28.dp`. **Caveat (NEW N-1):** `CornerRadius(Float)` takes **pixels**, so `4.dp.value` yields a 4-**px** radius, not 4 dp — the duplicate `ColorDroidShape` family is now semantically px-denominated. Mitigation: nothing consumes `ColorDroidShape` outside `DesignSystem.Shape` (grep: no `ColorDroidShape.` usage in `:app`), and register DS-02/Wave 2b will delete this duplicate family anyway. The register's literal suggestion `CornerRadius(28.dp)` would not have compiled (`CornerRadius` takes Float), so the build engineer's form was the compile-viable one; the unit bug should be closed by the Wave 2b consolidation.
- **DS-12 — PASS.** `designsystem/res/values/themes.xml`: all unqualified `colorPrimary…colorInversePrimary` items removed; only `android:`-namespace attributes remain (`android:colorBackground` hex in both themes). Rationale comment added (module has no AppCompat/Material-XML dep). The referenced `@color/color_droid_light_*` resources are no longer referenced from themes.xml.
- **APP-01 — PASS.** `HomeScreen.kt`: `AppIcon` and `FolderIcon` now apply `.clickable(onClick = onClick)` **before** `.semantics { … }` (clickable → semantics order correct; the 48-dp-touch-target note from register DS-10 remains open elsewhere, but that's not a Wave 0 item). Both were also made `internal`→public (`fun AppIcon`/`fun FolderIcon`), which fixes the package-internal visibility errors in the sibling screens; no API-compat risk (no `:app` consumers outside the package... they are in-package).

### 8. The ~30 extra fixes — **smallest-scope: mostly yes; 4 findings (N-1..N-4)**

**Verified good:**
- `toMaterial3()` (ColorDroidTheme.kt): **now passes the complete M3 param set** — added `scrim = Color.Black`, `surfaceBright = surface`, `surfaceDim = surfaceVariant`, `surfaceContainer/High/Highest = surfaceVariant`, `surfaceContainerLow/Lowest = surface`, and reordered; `inversePrimary` retained; `companion object` added to `ColorDroidColorScheme` (needed for the `Companion.Current` accessor). This is **ahead of the register**: the checklist expected ARCH-18's missing roles to still be absent — they are present now, though as approximations (all containers flattened to `surfaceVariant`, `scrim` hardcoded black). Wave 2b (DS-01/02/ARCH-18) still owns the canonical-token work and should revisit this mapping (see N-5).
- Hallucinated-API removals with **zero functionality loss** (all verified by repo-wide grep — no remaining consumers of any removed symbol):
  - `material3.CheckedTextItem`/`material3.Icons` → real `material-icons-core` `Icons.Filled.*` (new dependency added to `:designsystem`) + plain ColorDroidText/Switch in the preview row (preview-only change).
  - `DefaultElevations` (`Elevation.kt`) → `ColorDroidElevation.Default` deleted; no consumers.
  - `Typography` `captionLarge/Medium/Small` (not M3 styles) → removed; preview swapped to `labelSmall`; no other consumers.
  - `DesignSystem.Theme`/`DesignSystem.ColorScheme` (illegal value re-exports of a @Composable fn / stale references) → removed; no consumers (`:app` grep for `DesignSystem.` = zero).
  - `StaticProvidableCompositionLocal`→`staticCompositionLocalOf`, `ReadonlyComposable`→`ReadOnlyComposable`, `Current` moved to `Companion` — all real-API corrections.
  - `kotlin.time.milliseconds`→`Duration.Companion.milliseconds`; `ui.unit.Duration`→`kotlin.time.Duration`; `Spring(…)` fn→`spring(): SpringSpec<Float>`; `foundation.layout.weight`→RowScope weight; `ColorDroidType.FontFamily`→`DefaultFontFamily` (kills the type/property clash); `foundation.layout.Alignment`→`ui.Alignment`; `tooling.preview.uiMode`→`res.Configuration` UI_MODE_NIGHT_YES; `foundation.shape.CornerRadius`→`ui.geometry.CornerRadius`.
  - `Accessibility.kt`: `AnimatorDurationScale`→`ANIMATOR_DURATION_SCALE`; missing `role` import added; `colorDroidButtonSemantics` now sets `stateDescription` only when non-null (small behavior improvement).
- `ColorDroidButton.kt`: duplicate `modifier =` argument removed (would not compile), `ButtonDefaults.ContentPadding`→`PaddingValues`, `filledButtonColors`→`buttonColors`, `tonalButtonColors`→`filledTonalButtonColors`, `label` moved to trailing position, `icon: (@Composable RowScope.() -> Unit)?` correctly typed, `role`/`stateDescription` applied via `semantics` (M3 Button in this BOM lacks those params). `ColorDroidCard.kt`: `PaddingValues(ColorDroidTokens.Spacing.M)` fix, clickable/non-clickable Card split with real `cardElevation`/`cardColors` builders. `ColorDroidSurface.kt`: `elevation`→`shadowElevation`, hallucinated `contentPadding` on M3 Surface replaced by explicit `Box(Modifier.padding(contentPadding))`. All smallest-scope and behavior-preserving.
- `DataStoreSettingsRepository.kt`: `suspend fun setX() = edit { … }` → braced bodies (Unit return, matches interface). Behavior unchanged; `edit` still executes.
- `RoomWorkspaceRepository.kt`: `METADATA_BOOTSTRAP_COMPLETE` unqualified import (invalid — it's a companion const) → qualified `LauncherDatabase.METADATA_BOOTSTRAP_COMPLETE`. Fine.
- `NotesScreen.kt`: suspend calls from onClick lambdas now wrapped in `rememberCoroutineScope().launch` (was a compile error at HEAD). One behavior note in N-4.
- Build files: `kotlin-android` plugin → AGP 9 built-in Kotlin (removes the impossible `composeOptions`/`kotlinOptions` blocks); `ksp` plugin + `ksp(libs.androidx.room.compiler)` added (Room 2.7.0 was on the catalog but the compiler processor was never wired — a real HEAD blocker); previously **missing** dependencies added (`foundation`, `lifecycle-viewmodel-compose`, `room-runtime/ktx`, `datastore-preferences`, `coroutines-android`, BOM platform) — HEAD referenced all of these with no dependency at all, so these additions are required, not scope creep; `:designsystem` lost the illegal `targetSdk`/`versionCode` on a library; `enableJetifier` removed (no support-lib deps); BOM coordinates switched to no-`version.ref` + `platform()` (correct); Room 2.6.1→2.7.0, datastore 1.1.1→1.1.7, activity/lifecycle minors. Wrapper regenerated for Gradle 9.3.1 (matches AGP 9.x); wrapper jar present as untracked binary (register DEP-06 covers validation).
- Expected-untouched items confirmed **untouched in the Wave 0 snapshot**: `LauncherViewModel.combine` still had the ARCH-09 defects (silent-first-source, side-effecting `loadAllApps()`, `_searchQuery` not a source) — *since re-restructured by Wave 2a, re-review needed*; `MainActivity`/`LauncherRoot`/`ThemeEngine`/`LauncherDatabase`/`WorkspaceDao`/entities unchanged at snapshot.

**Findings among the extras:**

- **N-1 (P3, DS-03 caveat):** `Shape.kt` `CornerRadius(dp.value)` — dp values interpreted as **pixels**; latent until the duplicate family gains a consumer or Wave 2b deletes it. Recommend the Wave 2b consolidation delete `ColorDroidShape` (register DS-02) rather than fix units.
- **N-2 (P3):** `PackageManagerAppRepository.mapCategory` silently dropped 5 category mappings (`FINANCE`, `HEALTH`, `PERSONALIZATION`, `EDUCATION`, `AUDIO_VISUAL`) — all constants exist (API 26+, compile-time inlined, safe on minSdk 24) and removal was not required for compilation. Drawer category tabs lose those buckets. Recommend restoring (or documenting why).
- **N-3 (P2):** `SystemControls.kt` — two behavior changes that are **not** compile fixes:
  1. `openBrightnessPanel` now opens `Settings.ACTION_DISPLAY_SETTINGS` instead of `Settings.Panel.ACTION_BRIGHTNESS`, with KDoc claiming "the dedicated brightness panel was removed by the platform" — `Settings.Panel.ACTION_BRIGHTNESS` exists (API 29+) and works on android-37.0; the justification is inaccurate, and Control Center's Brightness tile loses its quick-panel UX.
  2. `openNotificationSettings` now uses `Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS` (API 33+); on API 24–32 `startActivity` throws `ActivityNotFoundException` → `runCatching` returns false → dead button, where the previous `ACTION_NOTIFICATION_SETTINGS` worked on all supported APIs.
  Recommend reverting both or guarding with `Build.VERSION.SDK_INT` checks; PHASE_3 docs ("Opens system brightness panel") now diverge further.
- **N-4 (P3):** `NotesScreen.kt` editor save previously wrapped in `runCatching`; the coroutine rewrite dropped it, so a save failure now escapes into the scope's default handler (app crash) rather than being swallowed. Register APP-05 wants failures *surfaced*, so the direction is right, but as-landed it is a crash path, not an error surface. Coordinate with Wave 2a's APP-05 work.

### 9. Hygiene: **PASS**

- `git log` still ends at `026f5b9` (verified twice); no commits, no staged entries (`git status` shows only working-tree `M`/`??`), `git stash list` empty.
- Tracked docs: **unmodified** (no `*.md` in the diff). Two untracked additions in the tree: `docs/audit/` (5 files — the program's audit appendices + registers, coordinator artifacts, not Build Engineer code) and `gradle/wrapper/gradle-wrapper.jar` (required by the green build; uncommitted binary — register DEP-06 already tracks wrapper validation). Neither is a destructive edit; both need a deliberate commit decision.
- No secrets: diff contains only code/build changes; no keys, tokens, URLs beyond the standard Gradle distribution URL (`services.gradle.org`, `https`). No tracked file deleted (diff shows only modifications + additions).

### 10. New findings beyond the checklist

| ID | Sev | Finding |
|---|---|---|
| N-3 | **P2** | `SystemControls` brightness/notification actions changed with inaccurate justification; `ACTION_ALL_APPS_NOTIFICATION_SETTINGS` is dead on API < 33 (regression for minSdk 24 devices); `Settings.Panel.ACTION_BRIGHTNESS` still exists — the "removed by the platform" claim is false. |
| N-1 | P3 | `ColorDroidShape` radii are px-denominated (`dp.value` into `CornerRadius(Float)`); dormant (no consumers), superseded by Wave 2b DS-02 deletion. |
| N-2 | P3 | Five `mapCategory` entries removed without need or explanation; restore or document. |
| N-4 | P3 | Notes save error handling moved from swallowed to unhandled-in-coroutine (crash on failure); align with APP-05's "surface errors". |
| N-5 | info | `toMaterial3()` container roles flattened (`surfaceContainer*` all = `surfaceVariant`, `scrim` hardcoded) — visual tone change vs. both the old M3-baseline defaults and any eventual canonical container tokens; Wave 2b must own the final mapping (its register entry ARCH-18 assumed the roles were still missing — register text needs updating to reflect they now exist as approximations). |
| N-6 | info | `ColorDroidButton` Outlined variant: `borderColor`/transparent-container params dropped to match BOM 2024.10.00 `outlinedButtonColors` signature; variant still renders borderless via M3 `Button` (pre-existing design gap, unchanged by this diff; flagged for Wave 2b DS-13). |
| N-7 | info | `ColorDroidButton` signature reordered (`label` last) + `ColorDroidButtonColors.defaults` → `ColorDroidButtonColorsDefaults` — source-compat breaks with zero current `:app` consumers (preview-only). |
| N-8 | process | Working tree moved during review: Wave 2a concurrently modified `MainActivity.kt` (factory + role request + `onNewIntent → onHomeIntentReceived`), `LauncherRoot.kt` (ThemeEngine TODO comment, `onHomeIntent` param removed from call), `LauncherRoleManager.kt` (fallback now `Settings.ACTION_HOME_SETTINGS` — the fix ARCH-12 prescribed), `SettingsRepository.kt` (+weather location), `LauncherViewModel.kt` (combine restructure + query resets). Snapshot noted; these need their own STEP E pass before the register can close ARCH-03/08/09/12. |

---

## Overall verdict: **WAVE 0 ACCEPTED WITH FINDINGS**

All nine assigned register items (ARCH-01, ARCH-02, ARCH-04, ARCH-05, ARCH-06, ARCH-07, DS-03, DS-12, APP-01) are implemented as specified and verified at code level against the captured diff; the ~30 incidental compile fixes are real fixes (most were independently confirmed as HEAD compile errors during the prior audit), predominantly smallest-scope, and none removed documented behavior — with four exceptions to track:

1. **N-3 (P2):** `SystemControls` action swaps — inaccurate rationale + version regression; revert or SDK-guard.
2. **N-1 (P3):** `ColorDroidShape` px/dp semantics — close via Wave 2b deletion.
3. **N-2 (P3):** dropped category mappings — restore or document.
4. **N-4 (P3):** notes save error path — fold into APP-05.

Plus register hygiene: ARCH-18's register entry should be updated (container roles now present as approximations, N-5), and runtime verification for ARCH-02 (gesture vs. grid scroll) and ARCH-06/07 remains pending device per the register's own rules. The green `:app:assembleDebug` and unchanged HEAD are consistent with everything observed. No re-implementation was attempted and no file was touched.

---

*Reviewer statement: read-only review; no edits, no builds, no workers started. Report written to `C:\Users\AlbKe\AppData\Local\Temp\opencode\cos_wave0_review.md`.*
