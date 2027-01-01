# STEP E — Independent Review of Wave 2a (app/platform) + Coordinator Integration Edit

**Reviewer:** Auditor A session (read-only) · **Task:** task_2efc99234dc9 · **Dispatch:** ctx_57a0cac5b8cd
**Repo:** `C:\Users\AlbKe\orca\ColorDroid` · HEAD `026f5b9` (unchanged; nothing staged)
**Scope:** Wave 2a worker `ctx_e07c41d7fa2a` output (app/**, manifest, app themes.xml, app/build.gradle.kts) + the coordinator's `LauncherRoot.kt` theme invocation. Verified against `C:\Users\AlbKe\AppData\Local\Temp\opencode\wave2a_task_6144fbc8a620_report.md`, the full `git diff` per file, and the installed android-37.0 platform metadata.
**Snapshot note:** the working tree additionally contains in-flight Wave 2b designsystem changes (duplicate token files deleted: `Color.kt/Elevation.kt/Motion.kt/Shape.kt/Spacing.kt/Type.kt`; `ColorDroidTheme.kt` gained `colorScheme`/`tokenScheme` params + `fromMaterial3`; `colors.xml` reworked). Those are out of STEP E scope except where the coordinator's integration line depends on them (item 11). Every verdict below is based on the current state of the named app/** files.

---

## Checklist verdicts

### 1. ARCH-03 — ViewModel factory: **PASS**

- `MainActivity.kt`: `private val viewModel: LauncherViewModel by viewModels { viewModelFactory { initializer { … } } }`; inside, `this[ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY]` is unwrapped with a hard error if missing, then `LauncherDependencies.buildViewModel(LauncherDependencies.database(context), context)`.
- `LauncherRoot.kt` — `LauncherDependencies.database(context)`: process-wide cache, `@Volatile private var database: LauncherDatabase?` + double-checked `synchronized`, built on `context.applicationContext`. Activity recreation therefore never rebuilds Room. (`buildDatabase` renamed away; repo-wide grep: zero remaining references.)
- `LauncherRoot(viewModel = viewModel)` passed explicitly in `setContent` — a constructible VM with real repositories; the old default-`viewModel()` crash path is gone.
- Note (accepted deviation, documented in the 2a report): `database(context)` cache instead of the literal `LauncherDatabase.build(context)` — required by the task's own caching instruction.
- `PackageManagerAppRepository`/`DataStoreSettingsRepository` receive the Activity context but the receiver registers on `applicationContext` internally (ARCH-06), and the VM is Activity-scoped via `viewModels`, so no lifetime issue was introduced.

### 2. ARCH-08/ARCH-17 — home intent + bidirectional pager: **PASS**

- `MainActivity.onNewIntent` → `viewModel.onHomeIntentReceived()` (comment references ARCH-08/ARCH-10). `onHomeIntentReceived` clears `_searchQuery` first, then collapses overlay or resets page 0.
- `HomeScreen.kt`: the unused `onHomeIntent: () -> Unit` parameter is **removed** (diff deletes it from the signature and `LauncherRoot` no longer passes `viewModel::onHomeIntentReceived`).
- Bidirectional sync: `LaunchedEffect(state.currentPageIndex) { if (pagerState.currentPage != state.currentPageIndex) pagerState.scrollToPage(state.currentPageIndex) }` — inequality guard prevents a loop; `LauncherUiState` gained `currentPageIndex` fed from a new `WorkspaceSnapshot` combine source, so VM-driven resets reach the pager. The existing user-swipe direction (`pagerState.currentPage → setPage`) still works, and after a programmatic scroll the two effects converge with no oscillation (setPage writes the same value; the second effect no-ops on equality).

### 3. ARCH-09 — combine restructure: **PASS**

- `LauncherViewModel.kt`:
  ```kotlin
  private val appsFlow = appRepository.packageChanges
      .onStart { emit(Unit) }
      .map { appRepository.loadAllApps() }
  ```
  is the **first** source of the outer 4-source `combine(appsFlow, workspaceFlow, settings, _searchQuery)`. `_searchQuery` is a combine source; the transform (`buildUiState`) takes `apps` and `searchQuery` as parameters and performs **no** side-effecting query. Cold start emits one initial app load before any package broadcast, so the first state is non-empty-capable.
- `workspaceFlow` is a nested 4-source combine (pages, items, folders, `_currentPageIndex`) materialized into a `WorkspaceSnapshot` — clean, and `_currentPageIndex` joining the UI state enables item 2's state-driven direction.
- Commentary matches code; no stale doc claims left in this file.

### 4. ARCH-10 — search reset: **PASS**

- `_searchQuery.value = ""` at the top of `openOverlay`, `closeOverlay`, and `onHomeIntentReceived` (diff lines with ARCH-10 comments). A stale query can no longer leak between drawer/search/theme overlays; the redundant double-reset on home intent is harmless.

### 5. ARCH-12 — role request: **PASS**

- `MainActivity`: `rememberLauncherForActivityResult(contract = LauncherRoleManager.RequestHomeRole)`; `LaunchedEffect(Unit)` launches only when `!roleAsked && !isRoleHeld(this) && isRoleAvailable(this)`; `roleAsked = true` is set **before** `launch`, latching the flag for the Activity instance — no re-prompt on recomposition; on Activity/process recreation the gate re-evaluates (a granted role satisfies `isRoleHeld`, a declined role re-prompts next launch, which matches the register's own verification wording).
- `LauncherRoleManager.createSettingsFallbackIntent` now returns `Intent(Settings.ACTION_HOME_SETTINGS) + FLAG_ACTIVITY_NEW_TASK` — the MAIN/CATEGORY_HOME intent that launched the competing home app is gone. Verified not the home-intent fallback.

### 6. ARCH-13/APP-04 — media permissions: **PASS** (one P3 follow-up)

- Manifest: `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO` (justified: Music's API 33+ audio query) plus `READ_EXTERNAL_STORAGE` with `android:maxSdkVersion="32"`. Rationale comment added; the old "no permissions at all" comment block was rewritten to state the new policy honestly.
- Gallery (`GalleryScreen.kt`): permission set is API-conditional (`33+` granular vs legacy `READ_EXTERNAL_STORAGE`); `hasGalleryPermission` initial state; `RequestMultiplePermissions` launcher wired to a visible "Grant access" button; `mediaGranted` gates loading (`LaunchedEffect(mediaGranted)`); pre-grant shows an explicit `PermissionState` ("Media access needed"/"Nothing is displayed until you grant it"); post-grant-but-empty still shows "No photos found" — permission-missing vs no-media are distinct states.
- Music (`MusicScreen.kt`): same pattern with `READ_MEDIA_AUDIO` and an equivalent permission state.
- **P3 note (W2A-N1):** Android 14+ partial photo access is not modeled — no `READ_MEDIA_VISUAL_USER_SELECTED` entry and no "limited access" state; if a user picks "Select photos", the flow reports granted and shows only the selection. Acceptable baseline; register follow-up candidate.

### 7. APP-03/05/07/10/12/15/16/17: **PASS**

- **APP-03:** `SettingsScreen.ThemeModeRow` now uses `.selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)` — the handler is actually invoked; manual semantics removed in favor of the standard path. "Open theme settings" entry button added. Haptics are real: `LauncherRoot` performs `view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)` on overlay open/close (edge-triggered via `hadOverlay`, gated on `state.settings.hapticsEnabled`) and `HomeScreen` does the same on app launch (launch call sites live there); `Dock` refactored to take `onLaunch` so the dock path also haptics. The BOM-version deviation (`HapticFeedbackConstants` instead of a `HapticFeedbackType` overload) is documented in the 2a report with the exact compiler error and is correct for BOM 2024.10.00.
- **APP-05:** delete goes through `pendingDelete` → `AlertDialog` with Confirm/Cancel (`NotesScreen.kt:252-275`); archived notes reachable via Notes/Archived chips collecting `repository.archived` (delete from archived is intentionally refused with a surfaced message); every save/update/delete/pin/archive is `scope.launch { runCatching { … }.onFailure { onError(…) } }` into a visible `errorContainer` banner — N-4 satisfied (no crash path, no silent swallow).
- **APP-07:** `manualWeatherLocation` added across `SettingsRepository` (interface + `ColorDroidSettings`), `DataStoreSettingsRepository` (new key, trimmed on write and read), and `WeatherScreen` (initializes from the persisted value, writes through with a no-op guard). Persists across close/reopen.
- **APP-10:** timer target/stopwatch start+elapsed hoisted into `LauncherViewModel` (`timerTargetMs`, `stopwatchStart`, `stopwatchElapsedMs` + start/stop/reset/startTimer/clearTimer); `ClockScreen` now takes the ViewModel and collects those flows; both VM ticker and UI tick are second-boundary rate-gated (100 ms poll but only pushes on second change). Closing the Clock overlay no longer loses a running timer.
- **APP-12:** `SystemControls` gained real writes — `setBrightness` (`SCREEN_BRIGHTNESS_MODE_MANUAL` forced first, then `SCREEN_BRIGHTNESS`, `coerceIn(0,255)`, gated on `canWrite`), `setAutoRotate` (`ACCELEROMETER_ROTATION`, gated on `canSetRotation`); `ControlCenterScreen` renders a real slider ("Adjust here") / real toggle ("Turn auto-rotate on/off") when `canWrite`, and honest HANDOFF labels otherwise. Labels now match actions; the 8×8 dp dead `Box` is gone. Flashlight gate replaced: CAMERA check dropped in favor of "any camera with `FLASH_INFO_AVAILABLE`" — correct, since `setTorchMode` requires no runtime permission; the unavailable label is now "No flash-capable camera".
- **APP-15:** `LauncherOverlay.ThemeSettings` added; overlay wired in `LauncherRoot`; `ThemeSettingsScreen` reachable and now carries the honest line "Preset palettes arrive with the design-token consolidation."
- **APP-16/ARCH-26:** `NotesRepository` is a `@Volatile`/`synchronized` app-scoped singleton (`getInstance(context)`) and `NotesDatabase.build` uses `context.applicationContext`; `NotesScreen` uses `getInstance`.
- **APP-17:** Gallery `openWithViewer`, Music handoff, and Files `FileRow` all `catch (e: ActivityNotFoundException)` → toast "No app can open this"; no generic catch pretends success.

### 8. IDENTITY: **PASS**

- `app/build.gradle.kts`: `applicationId = "com.albkestrel.Coloros"` exactly; `namespace` untouched (`com.colordroid.app`), with a comment explaining the split and the register §6 authority. The manifest comment that names `com.colordroid.app.data.LauncherRoleManager` remains accurate because the namespace did not move. No other identity references exist to break (self-exclusion uses `context.packageName`; no BuildConfig usage anywhere).

### 9. ARCH-24: **PASS**

- Manifest: `android:enabled="true"` removed; `android:clearTaskOnLaunch="true"` added. `app/src/main/res/values/themes.xml`: the stale "Worker B owns…" comment replaced with a current pointer to the design-token consolidation (register DS-07).

### 10. N-2 / N-3: **PASS**

- **N-2:** `mapCategory` restored to the 9 constants android-37.0 exposes, with a code comment naming the five missing ones. The report's javap claim is independently corroborated from the platform's own metadata: `platforms/android-37.0/data/api-versions.xml` lists `CATEGORY_ACCESSIBILITY`/`CATEGORY_AUDIO` (since 26/31) but **no** `CATEGORY_FINANCE`, `CATEGORY_HEALTH`, `CATEGORY_PERSONALIZATION`, `CATEGORY_EDUCATION`, or `CATEGORY_AUDIO_VISUAL` under ApplicationInfo — only an unrelated `CATEGORY_HEALTH_PERMISSIONS` exists. The five are compileSdk-stub-blocked, not a regression: they could never compile in this SDK (which also retroactively explains the Wave 0 drop). No runtime risk from the unguarded references: these are compile-time-inlined String constants, safe at minSdk 24 (the *feature* simply reports 0/undefined below API 26, where the mapping legitimately returns null — comment added).
- **N-3:** `openBrightnessPanel` uses the stable literal `"android.settings.panel.action.BRIGHTNESS"` guarded to `SDK_INT in Q..R` under `runCatching`, falling back to `ACTION_DISPLAY_SETTINGS`; `openNotificationSettings` uses `ACTION_ALL_APPS_NOTIFICATION_SETTINGS` behind `SDK_INT >= UPSIDE_DOWN_CAKE` and the literal `"android.settings.NOTIFICATION_SETTINGS"` below (the constant is @hide from the SDK stub but resolves on devices since API 21). `api-versions.xml` confirms `ACTION_BRIGHTNESS` and plain `ACTION_NOTIFICATION_SETTINGS` are absent from the stub and `ACTION_ALL_APPS_NOTIFICATION_SETTINGS` is since=33 — the guarded-literal approach is sound and crash-free at every API level (everything is inside `runCatching` anyway).

### 11. Coordinator integration edit (LauncherRoot theme invocation): **PASS**

- Current line: `ColorDroidTheme(darkTheme = ThemeEngine.resolveDarkTheme(state.settings.themeMode), colorScheme = ThemeEngine.colorScheme(state.settings))`.
- **Re-themes on mode change:** `state.settings` comes from the DataStore-backed `uiState` combine; a `setThemeMode` write re-emits settings → `LauncherRoot` recomposes → `resolveDarkTheme`/`colorScheme` recompute → `ColorDroidTheme`'s inputs change → `MaterialTheme` updates. Correct per DS-07/ARCH-11.
- **Opt-in gate:** `ThemeEngine.kt` is unchanged and still reads `if (settings.wallpaperAwareColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) dynamic… else null; return dynamic ?: tokenScheme.toMaterial3Scheme()` — so wallpaper-aware dynamic color is opt-in and API-31-gated; on <API 31 (or opt-out) the static token scheme is passed. The earlier defect (dynamic color always-on via `ColorDroidTheme` defaults) is resolved because `dynamicColor`'s default path is bypassed whenever an explicit `colorScheme` is provided.
- **LocalColorDroidColors sync:** the current (Wave 2b) `ColorDroidTheme` signature is `(darkTheme, dynamicColor, colorScheme: ColorScheme? = null, tokenScheme: ColorDroidColorScheme? = null)`; with a non-null `colorScheme`, `effectiveTokenScheme = ColorDroidColorScheme.fromMaterial3(colorScheme)` and `LocalColorDroidColors provides effectiveTokenScheme`, so the token accessor agrees with `MaterialTheme.colorScheme` — exactly the DS-07 contract. The `// TODO(coordinator)` comment is gone, replaced by the wiring comment. No regression introduced by the edit itself.
- Caveat (process, not a finding against 2a or the edit): this path depends on Wave 2b's `fromMaterial3` API being final; a post-Wave-2b integration build is still required before any register closure cites it.

### 12. Regressions / NEW findings introduced by Wave 2a: **none blocking**

- **ARCH-19 light-touch verified:** `copyResolving` deleted; `buildUiState` passes `items` straight through and resolves folders via a single `items.filter { folderId != null }.groupBy { folderId!! }` map per emission (removes the O(n²) nested loop). Repo-wide grep: the only remaining "copyResolving" occurrence is a comment; no consumer broke. Folder contents still derive from workspace items carrying `folderId` (the deeper `FolderItemEntity`-based resolution remains register follow-up work — as scoped).
- Everything else checked: `HomeScreen` gesture block unchanged from the accepted Wave 0 state; `PackageManagerAppRepository` receiver block unchanged from Wave 0; no API was renamed in a way that breaks a consumer (`buildDatabase`→`database` has zero stale references; `AppIcon`/`FolderIcon` visibility change already accepted in Wave 0).
- **Minor notes (P3/informational, non-blocking):**
  - **W2A-N2 (P3):** `WeatherScreen` writes the location to DataStore on **every keystroke** (`onValueChange` → `setManualWeatherLocation` guarded only by inequality). Debounce or save-on-focus-loss would avoid a preference write per character.
  - **W2A-N3 (info):** `NoteEditorDialog` calls `onDismiss()` immediately after launching the save coroutine; on failure the editor closes and the error banner appears on the list screen — surfaced, but the user loses editor context. Fold into any APP-05 polish pass.
  - **W2A-N4 (info):** the stopwatch ticker polls at 100 ms for as long as the stopwatch runs, including with the overlay closed — intentional per APP-10, negligible cost, but the timer has no expiry signal (documented deferral).
  - **W2A-N5 (info):** Control Center caches `canWriteSettings`/`brightness`/`autoRotate` in `remember` at composition; changes made outside the panel (or WRITE_SETTINGS granted mid-session) are not reflected until recomposition. Acceptable for an in-app panel.
  - **W2A-N1 (P3):** see item 6 — partial photo access (API 34 "Select photos") not distinguished.

### 13. Process: **PASS**

- `git log` ends at `026f5b9`; `git status` shows only unstaged `M`/`??` entries; `git stash list` empty. Nothing staged or committed.
- **designsystem ownership:** the current `designsystem/**` modifications (deleted duplicate token files, `ColorDroidTheme` colorScheme/tokenScheme API, `colors.xml`) are consistent with Wave 2b's register scope (DS-01/02/07) and do not overlap the files in 2a's payload list; the 2a report claims app-only changes, and every app/** change I reviewed traces to a 2a register item.
- No secrets: the diff contains no keys, tokens, credentials, or unexpected URLs; the only new literals are documented Android settings action strings.
- Build evidence: the 2a report includes real `compileDebugKotlin` + `assembleDebug` success output (I did not run builds, per constraints).

---

## Overall verdict: **WAVE 2A ACCEPTED**

All thirteen checklist items PASS with file/line evidence. The implementation matches the register's correction directions (including the three documented, well-justified deviations: `LauncherDependencies.database` caching, `HapticFeedbackConstants` haptics, and the @hide-constant guarded literals — the last independently corroborated by `api-versions.xml`). Remaining work is non-blocking and belongs to the register, not this wave: P3 notes W2A-N1 (partial photo access), W2A-N2 (weather write-per-keystroke), W2A-N3/N4/N5 (info); a post-Wave-2b integration build to prove the coordinator's theme line against the final designsystem API; and the previously deferred device-side runtime verifications (ARCH-06/07, ARCH-02 gesture, role request).

*Reviewer statement: read-only review; no files edited, no builds run, no workers started. Report written to `C:\Users\AlbKe\AppData\Local\Temp\opencode\cos_wave2a_review.md`.*
