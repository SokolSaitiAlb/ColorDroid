# ColorDroid — Auditor A: Repository & Architecture Audit (AGENT 01)

**Program:** Color OS Master Stabilization & RC — Phase 0.1 + Phase 0.3 (architecture portion)
**Repository:** `C:\Users\AlbKe\orca\ColorDroid` · branch `main` · HEAD `026f5b9`
**Audit state:** read-only. Inspection performed against the **working tree**, which includes the build engineer's uncommitted, in-progress changes to Gradle files, wrapper, and designsystem sources (20 modified files + untracked `gradle/wrapper/gradle-wrapper.jar`). Kotlin files under `app/` are unmodified from HEAD `026f5b9` (`git status` confirms).
**Date:** 2027-01-01

---

## Executive summary

The repository's declared "Phases 1–8 complete / structurally complete" posture is not supported by the code. The `:app` module **does not compile at HEAD `026f5b9`** — there are at least five independent compile-breaking defects (mismatched `LauncherApp` model, invalid gesture lambda, missing ViewModel factory wiring, `ThemeSettingsScreen` referencing nonexistent ViewModel methods, and an `Intent` name-shadowing bug in `FilesRepository`). Even ignoring compilation, the runtime-critical paths are broken: the default `viewModel()` factory cannot construct `LauncherViewModel` (crash on first launch), the package-change receiver throws `SecurityException` on API 34+ devices, package visibility filtering (API 30+) empties the app list because the manifest has no `<queries>`, the Home intent collapse is a documented but unwired no-op, and the 5-flow `combine()` never produces initial state because `packageChanges` emits nothing until a broadcast arrives.

Multiple phase reports (`PHASE_2_COMPLETE.md`, `PHASE_4_COMPLETE.md`, `PHASE_6_COMPLETE.md`, `PHASE_8_FINAL_RC_ASSESSMENT.md`) contain claims that are contradicted by the code (e.g., "Home intent collapse — Implemented", "runtime READ_MEDIA grants requested when the user opens the gallery", "reduced-motion gates durations").

Everything below is evidence with file/line references. No files were modified.

---

## Findings

### ARCH-01 — `:app` cannot compile: `LauncherApp` model mismatch (P0)

- **Affected files:** `app/src/main/java/com/colordroid/app/launcher/LauncherApp.kt:39-49`; consumers `PackageManagerAppRepository.kt:92-109`, `LauncherViewModel.kt:197-218`, `HomeScreen.kt:212,232-253`, `SearchScreen.kt:103`, `AppDrawerScreen.kt:104`, `FolderScreen.kt:111`
- **Severity:** P0 (build/release blocker)

**Evidence.** `LauncherApp.kt` declares:

```kotlin
data class LauncherApp(
  val label: String,
  val packageName: String,
  val componentName: ComponentName?,
  val icon: Drawable?,
  val category: String = DrawerCategory.Other.id,
  val isSystemApp: Boolean = false,
)
```

But every consumer constructs and reads a different model:

- `PackageManagerAppRepository.kt:92-109` constructs `LauncherApp(id = …, activityName = info.activityInfo.name, icon = …asLauncherImageBitmap(ICON_DECODE_SIZE), isInstalledApp = true, …)` — properties `id`, `activityName`, `isInstalledApp` do not exist in `LauncherApp.kt`; the import `com.colordroid.app.launcher.asLauncherImageBitmap` (line 29) resolves to **no definition anywhere in the repo**.
- `LauncherApp.kt:44` references `DrawerCategory.Other.id` — `DrawerCategory` is **defined nowhere**.
- `HomeScreen.kt:253` `IconBox(bitmap: ImageBitmap?)` reads `app.icon` as `ImageBitmap?`; `LauncherApp.icon` is `Drawable?`.
- `SearchScreen.kt:103` / `AppDrawerScreen.kt:104` use `key = { it.id }` — no `id` property.

`LauncherApp.kt` itself also contains several independent compile errors:
- `LauncherApp.kt:48` `val iconPainter: Painter = icon?.let { it.toBitmap() }.let { BitmapPainter(it) }` — `BitmapPainter` requires non-null; `it` is nullable.
- `LauncherApp.kt:52-60` `Drawable.toBitmap()` body: `Canvas(bitmap).apply { drawable.draw(this) }` — `drawable` is not a member of `Canvas` and not a resolvable symbol inside `apply`.
- `LauncherApp.kt:71` `override fun draw(DrawScope scope, alpha: Float)` — `Painter` declares `fun DrawScope.draw()`, no parameters; the override matches nothing.
- `LauncherApp.kt:75` `ColorDroidColorScheme.Current` is a `@Composable` accessor (`ColorDroidTheme.kt:56-59`) read from a non-composable property initializer.

**Reproduction.** `./gradlew :app:compileDebugKotlin` (requires the wrapper the build engineer is standing up). Compilation fails on `LauncherApp.kt` and on every file constructing/reading `LauncherApp`.

**Expected vs actual.** One canonical `LauncherApp` model (`id`, `label`, `packageName`, `activityName`, `icon: ImageBitmap?`, `category: String?`, `isSystemApp`, `isInstalledApp`) matching the repository + UI usage; actual: two conflicting shapes in one file, plus a half-written icon pipeline.

**Recommended correction.** Define the model used by `PackageManagerAppRepository`/UI in `WorkspaceModels.kt` (or `LauncherApp.kt`), implement `asLauncherImageBitmap(size)` there (Drawable → Bitmap on IO dispatcher, wrapped as `ImageBitmap.asImageBitmap()`), and delete the dead `iconPainter`/`BrandMarkPainter` code or make it compile. Coordinate with the build engineer, who is actively restructuring `:designsystem`.

**Verification criteria.** `:app:compileDebugKotlin` reports zero unresolved references to `id`/`activityName`/`isInstalledApp`/`asLauncherImageBitmap`/`DrawerCategory`.

---

### ARCH-02 — Home-screen swipe-up gesture is broken (P0)

- **Affected file:** `app/src/main/java/com/colordroid/app/launcher/HomeScreen.kt:94-100`
- **Severity:** P0 (compile error in committed code)

**Evidence.**

```kotlin
.pointerInput(Unit) {
    detectDragGestures(
        onDragEnd = { dragAmount ->
            if (dragAmount.y < -160f) onOpenDrawer()
        },
    )
}
```

`PointerInputScope.detectDragGestures(onDragStart: (Offset) -> Unit = {}, onDragEnd: () -> Unit = {}, onDragCancel: () -> Unit = {}, onDrag: (PointerInputChange) -> Unit = {})` — `onDragEnd` takes **no** parameters. The lambda `{ dragAmount -> dragAmount.y … }` does not type-check ("lambda must accept no parameters"). Even if it compiled, no `onDrag` accumulation exists, so drag distance could never be measured; and the threshold is raw pixels (`-160f`), not dp.

**Reproduction.** Compile `HomeScreen.kt`; also code-review: open drawer gesture never triggers on device.

**Expected vs actual.** Swipe up anywhere opens the drawer (per KDoc and `PHASE_2_COMPLETE.md` "Gesture navigation — Implemented"); actual: does not compile, and the implementation has no drag tracking.

**Recommended correction.** Use `detectDragGestures` with an `onDrag` accumulator tracking total vertical delta from drag start (or `detectVerticalDragGestures`), convert the threshold with `LocalDensity` (e.g. `64.dp.toPx()`), and skip the gesture when a child pager/grid consumes the drag.

**Verification criteria.** Compiles; swipe-up on home opens the drawer; vertical scroll of the grid still works.

---

### ARCH-03 — ViewModel is never provided its dependencies; default factory cannot instantiate `LauncherViewModel` (P0)

- **Affected files:** `app/src/main/java/com/colordroid/app/MainActivity.kt:36-49`; `LauncherRoot.kt:56,220-231`; `LauncherViewModel.kt:40-44`
- **Severity:** P0 (crash on first launch)

**Evidence.** `MainActivity.onCreate` calls `setContent { LauncherRoot() }`; `LauncherRoot` uses the default parameter `viewModel: LauncherViewModel = viewModel()`. `LauncherViewModel` has a 3-parameter constructor (`appRepository`, `workspaceRepository`, `settingsRepository`) and no no-arg constructor. The Compose default `viewModel()` resolves through `ViewModelProvider`'s reflection factory, which throws `IllegalStateException: Cannot create an instance of class com.colordroid.app.launcher.LauncherViewModel` at first composition.

The intended wiring exists but is **dead code**: `LauncherDependencies` (`LauncherRoot.kt:220-231`) builds the database + repositories, but nothing ever calls it — no `viewModelFactory { }` / `ViewModelProvider.Factory` is registered, no `InitializationParameter`, and `LauncherDatabase`/`RoomWorkspaceRepository`/`DataStoreSettingsRepository` are never instantiated anywhere in the module.

**Reproduction.** Install the (hypothetically compiling) APK and launch: process crashes in `MainActivity` before any UI renders. Also `grep -r "LauncherDependencies"` shows only its definition.

**Expected vs actual.** `MainActivity` should build `LauncherDependencies.buildViewModel(...)` (e.g. via a `ViewModelFactory`/`CreationExtras` in `setContent`); actual: crash before first frame.

**Recommended correction.** In `MainActivity`, construct `LauncherDependencies.buildDatabase(this)` + `buildViewModel(...)` and pass the instance explicitly (`LauncherRoot(viewModel = vm)`), or register a `viewModelFactory { initializer { … } }` keyed on `APPLICATION_KEY`.

**Verification criteria.** Cold start reaches `HomeScreen`; process death + recreation preserves state.

---

### ARCH-04 — `ThemeSettingsScreen` references nonexistent ViewModel methods (P0) and is unreachable (P2)

- **Affected files:** `app/src/main/java/com/colordroid/app/theme/ThemeSettingsScreen.kt:93,111`; `LauncherViewModel.kt:168-186`
- **Severity:** P0 (compile error), plus P2 (dead screen)

**Evidence.** `ThemeSettingsScreen.kt:93` calls `viewModel.setThemePreset(preset.id)` and line 111 `viewModel.setWallpaperAwareColors(it)`; `LauncherViewModel` defines only `setThemeMode`, `setGridColumns`, `setIconSize`, `setHapticsEnabled`, `setDockLabelsVisible`. Neither `setThemePreset` nor `setWallpaperAwareColors` exists on the ViewModel or on `SettingsRepository` callers used by the VM (the repository interface *does* declare `setThemePreset`/`setWallpaperAwareColors` — `SettingsRepository.kt:32-38` — but the VM never exposes them).

Additionally, no code path renders `ThemeSettingsScreen`: `LauncherRoot` opens `com.colordroid.app.settings.SettingsScreen` for the `Settings` overlay, and `SettingsScreen` contains no navigation into theme settings. Same for `ThemePreview` (preview-only, acceptable).

**Reproduction.** Compile; unresolved references at lines 93 and 111.

**Expected vs actual.** The theme settings surface described by `PHASE_2_COMPLETE.md` §3 ("Light/Dark/System — Implemented — ThemeSettingsScreen.kt") should compile and be reachable; actual: not compiling and not wired.

**Recommended correction.** Either add `setThemePreset`/`setWallpaperAwareColors` delegating functions to `LauncherViewModel` and add an entry point (e.g., a "Theme" row in `SettingsScreen` opening a new overlay state), or delete the screen until it can be wired. Do not leave it committed-and-broken.

**Verification criteria.** Compiles; theme settings reachable from launcher settings; presets persist via DataStore.

---

### ARCH-05 — `FilesRepository` shadows the `Intent` type with a property (P0)

- **Affected file:** `app/src/main/java/com/colordroid/app/files/FilesRepository.kt:103-123`
- **Severity:** P0 (compile error)

**Evidence.** The file imports `android.net.Uri` but **not** `android.content.Intent`, and declares:

```kotlin
private val Intent: android.content.Intent
    get() = android.content.Intent()
```

`buildOpenIntent` (line 103-110) and `buildShareIntent` (113-120) then use `Intent(Intent.ACTION_VIEW)`, `Intent(Intent.ACTION_SEND)`, `Intent.EXTRA_STREAM`, `Intent.createChooser(...)`. With the class not imported and a member *value* named `Intent` in scope, the constructor calls and static-constant references do not resolve (you cannot call a property, and Java statics are not reachable through an instance). `FilesScreen.kt:186-188` calls `repository.buildOpenIntent(entry)`.

**Reproduction.** Compile `:app`; errors in `FilesRepository.kt` body expressions.

**Expected vs actual.** Type `android.content.Intent` resolves; actual: shadowed by a same-named property.

**Recommended correction.** Delete the `private val Intent` property, add `import android.content.Intent`, and hoist the two builders to plain functions.

**Verification criteria.** `:app:compileDebugKotlin` clean for the `files` package.

---

### ARCH-06 — Package-change receiver registered without `RECEIVER_NOT_EXPORTED` (P0)

- **Affected file:** `app/src/main/java/com/colordroid/app/data/repository/PackageManagerAppRepository.kt:50-67`
- **Severity:** P0 (SecurityException on API 34+; also stale-launcher state on older devices)

**Evidence.**

```kotlin
context.registerReceiver(packageChangeReceiver, filter)
```

with `targetSdk = 37` (`app/build.gradle.kts:30`). On Android 14+ (API 34+, targetSdk 34+), the two-arg `registerReceiver` for non-system broadcasts throws `SecurityException: One of RECEIVER_EXPORTED or RECEIVER_NOT_EXPORTED should be specified`. The receiver listens to `ACTION_PACKAGE_ADDED/REMOVED/CHANGED/REPLACED`, which are protected broadcasts and therefore never need to be exported — the KDoc even claims "registers a non-exported package-change receiver", but no flag is passed.

**Reproduction.** On an API 34+ device/emulator, collect `packageChanges` (the VM's `combine` does so on first subscription) → crash.

**Expected vs actual.** Receiver registered, not exported; actual: runtime exception; `awaitClose { unregisterReceiver }` never reached.

**Recommended correction.**

```kotlin
if (Build.VERSION.SDK_INT >= 34) {
    context.registerReceiver(packageChangeReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
} else {
    context.registerReceiver(packageChangeReceiver, filter)
}
```

(or unconditional `RECEIVER_NOT_EXPORTED` via context-registered receiver API on 33+ semantics).

**Verification criteria.** Install/uninstall an app while the launcher is open: app list updates without crash.

---

### ARCH-07 — No `<queries>` declaration: package-visibility filtering empties the launcher on API 30+ (P0)

- **Affected files:** `app/src/main/AndroidManifest.xml:2-34`; `PackageManagerAppRepository.kt:69-119`
- **Severity:** P0 (core launcher function on all modern devices)

**Evidence.** The manifest declares no `<queries>` element and no `<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES"/>`. `loadAllApps()` calls `packageManager.queryIntentActivities(Intent(ACTION_MAIN).addCategory(CATEGORY_LAUNCHER), …)`. With `targetSdk = 37` on Android 11+ (API 30+), package visibility filtering returns only the app's own package plus system-resolved entries unless the manifest declares a matching `<queries>` intent filter. Result: the launcher shows (approximately) no apps on the target Pixel 8a.

Note: `QUERY_ALL_PACKAGES` is Play-restricted and would break the manifest's "no permissions" posture; a `<queries>` intent-filter declaration (MAIN/LAUNCHER) is the correct, permission-free fix. Alternatively migrate discovery to `LauncherApps.getActivityList(null, Process.myUserHandle())`, which a default **launcher** may use without any visibility declaration (shortcut-host role required for `LauncherApps`, obtainable through the HOME role — currently never requested, see ARCH-12).

**Reproduction.** On any API 30+ device, open the app drawer/home grid: empty except (at most) the host app itself.

**Expected vs actual.** `LauncherUiState.apps` lists installed launchable activities; actual: filtered empty list, and bootstrap then persists an empty workspace (see ARCH-15).

**Recommended correction.** Add to the manifest:

```xml
<queries>
    <intent>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent>
</queries>
```

**Verification criteria.** Fresh install on Android 12–17: drawer lists third-party apps; zero `<uses-permission>` still holds.

---

### ARCH-08 — Home intent collapse is not wired anywhere (P1)

- **Affected files:** `app/src/main/java/com/colordroid/app/MainActivity.kt:45-49`; `LauncherRoot.kt:71`; `HomeScreen.kt:79,91-111`; `LauncherViewModel.kt:107-113`
- **Severity:** P1

**Evidence.** `MainActivity.onNewIntent` is an empty override whose comment asserts "The ViewModel exposes onHomeIntentReceived". The VM does expose it, but the only wiring is `LauncherRoot` passing `onHomeIntent = viewModel::onHomeIntentReceived` into `HomeScreen`, whose `onHomeIntent: () -> Unit` parameter is **never referenced in the function body** (lines 79, 91-111). `LauncherViewModel.onHomeIntentReceived` also resets `_currentPageIndex` to 0, but nothing feeds `_currentPageIndex` back into the pager (see ARCH-17), so even a wired call would not scroll home.

`PHASE_2_COMPLETE.md` line 26 claims "Home intent collapse (onNewIntent) — Implemented (hooks wired; overlay reset delegated to VM)" and `PHASE_8_FINAL_RC_ASSESSMENT.md` line 27 claims "Back press and the Home intent collapse overlays" — both contradicted by the code.

**Reproduction.** Set ColorDroid as default launcher, open drawer, press the device home gesture: on `singleTask` reuse, `onNewIntent` fires but the drawer stays open. Overlay must collapse.

**Expected vs actual.** Home intent → `onHomeIntentReceived()` → overlay collapses (or page resets); actual: no-op.

**Recommended correction.** In `onNewIntent`: `viewModel.onHomeIntentReceived()` (retain the VM across configuration via a factory; also reset `_searchQuery`); wire `_currentPageIndex` → `pagerState.scrollToPage` via `LaunchedEffect` (ARCH-17); remove the unused `onHomeIntent` parameter or actually use it.

**Verification criteria.** With drawer/search/settings open, pressing home collapses the overlay and returns to page 0.

---

### ARCH-09 — 5-flow `combine()` is incorrect: no initial emission, side-effecting transform, stale `filteredApps` (P1)

- **Affected file:** `app/src/main/java/com/colordroid/app/launcher/LauncherViewModel.kt:75-89,190-221`
- **Severity:** P1

**Evidence.**

```kotlin
val uiState: StateFlow<LauncherUiState> = combine(
    appRepository.packageChanges,     // callbackFlow, emits NOTHING until a broadcast arrives
    workspaceRepository.observePages(),
    workspaceRepository.observeItems(),
    workspaceRepository.observeFolders(),
    settingsRepository.settings,
) { _, pages, items, folders, settings ->
    val apps = appRepository.loadAllApps()   // suspend IO call inside the transform
    buildUiState(pages, items, folders, apps, settings)
}.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LauncherUiState())
```

Three distinct defects:

1. `combine` waits for the **first value of every source flow**. `packageChangeFlow` (`PackageManagerAppRepository.kt:56-65`) is a `callbackFlow` that emits only when a package broadcast arrives. On a fresh install the launcher therefore stays at the empty `LauncherUiState()` initial value indefinitely — no UI ever renders — until some app is installed/updated/replaced.
2. The transform performs `loadAllApps()` (a full PackageManager query + icon decode, IO) as an implicit side effect inside `combine`; the first source value is discarded (`_`), so the code conflates "re-query apps" with "workspace/settings changed" and re-queries on every settings or Room emission too.
3. `buildUiState` reads `_searchQuery.value` (line 208-212) to compute `filteredApps`, but `_searchQuery` is **not one of the combined flows**. Typing in the search field changes `searchQuery` (separate StateFlow consumed by `SearchScreen.kt:61`) but never re-triggers the combine → `filteredApps` (which `SearchScreen.kt:88` and `AppDrawerScreen.kt:87` render) is stale: after the first keystroke the drawer/search keeps showing the unfiltered list regardless of the query.

**Reproduction.** Fresh install: open drawer → "No apps yet" until a package event. Then type in search: results never filter.

**Expected vs actual.** UI should render immediately from Room + settings + a one-shot app query, and re-query only on package events; search results should track the live query.

**Recommended correction.** Split: build `apps` from a dedicated flow, e.g. `packageChanges.onStart { emit(Unit) }.map { loadAllApps() }` and add it as the *first* combine source; include `_searchQuery` as a sixth combine source (or filter in the UI from the collected `searchQuery` state); drop `loadAllApps()` out of the transform.

**Verification criteria.** Cold start renders the grid within the first frame; typing filters live; install/uninstall refreshes.

---

### ARCH-10 — Search state never resets and is shared across drawer/search overlays (P2)

- **Affected files:** `LauncherViewModel.kt:67-68,115-117`; `SearchScreen.kt:61,78`; `AppDrawerScreen.kt:63,75`; `LauncherRoot.kt:103-116`
- **Severity:** P2

**Evidence.** `_searchQuery` is only ever written by the two overlays' text fields and never reset on `closeOverlay()`/`openOverlay()`. After closing Search with "calc" typed, the App Drawer (and the drawer's empty state / `filteredApps`, which search also feeds) still operates under the stale query. Both overlays bind the same `OutlinedTextField` value, so a query typed in one pre-fills the other.

**Reproduction.** Type "calc" in Search → close → open App Drawer: field pre-filled "calc", grid filtered by a query the user never entered *there*.

**Expected vs actual.** Each overlay opens with a clean query state (or intentionally shared, documented); actual: leaked state.

**Recommended correction.** In `openOverlay`/`closeOverlay`, reset `_searchQuery` to `""` (or track per-overlay queries).

**Verification criteria.** Open drawer after closing search: empty query field, full app list.

---

### ARCH-11 — Theme engine and theme settings have zero effect on the launcher UI (P1)

- **Affected files:** `LauncherRoot.kt:43,60`; `ThemeEngine.kt` (whole file); `SettingsScreen.kt:112-120,198-217`; `ThemeSettingsScreen.kt` (whole file); `ColorDroidTheme.kt:127-140`
- **Severity:** P1

**Evidence.**

- `LauncherRoot` imports `com.colordroid.app.theme.ThemeEngine` (line 43) but the import is **unused**; the body calls `ColorDroidTheme { … }` with all-default parameters — `darkTheme = isSystemInDarkTheme()`, `dynamicColor = true`. Therefore:
  - `settings.themeMode` (LIGHT/DARK/SYSTEM, persisted by `setThemeMode`) never influences the app's theme.
  - `settings.wallpaperAwareColors` never gates dynamic color — dynamic color is **always on** when the device is API 31+ (`ColorDroidTheme.kt:134-139`), contradicting "Wallpaper-aware dynamic color … opt-in" (ThemeEngine KDoc; PHASE_2 §3).
  - `settings.themePreset` never applied anywhere (`ThemePreset.kt` presets map to nothing).
- `SettingsScreen.ThemeModeRow` (lines 198-217) accepts `onSelect: () -> Unit` but the `Row` has **no `clickable`** modifier and the handler is never invoked — the three theme-mode rows are inert; only the data-store read side would ever move if the value changed by other means.
- VM exposes `setGridColumns`/`setIconSize`/`setHapticsEnabled`/`setDockLabelsVisible`, but `SettingsScreen` wires only theme-mode + haptics; icon size, dock labels, and grid columns (except via `state.settings.gridColumns` being read by HomeScreen) have no settings UI in the reachable screen, and icon size / dock labels / haptics are never applied in any rendering code (`HomeScreen` ignores `dockLabelsVisible` and `iconSize`; haptics is never performed).
- `PHASE_2_COMPLETE.md` §3 marks "Light/Dark/System theme selection — Implemented", "Wallpaper-aware dynamic color (opt-in) — Implemented"; PHASE_8 §5 admits icon-size/haptics/dock-label wiring is pending, but claims the theme mode and preset are functional — code says otherwise.

**Reproduction.** Settings → Theme → tap "Dark": nothing happens (row not clickable). Set mode via DataStore manipulation: UI still follows system setting.

**Expected vs actual.** User-selected theme mode/preset and opt-in dynamic color drive `ColorDroidTheme`; actual: static defaults.

**Recommended correction.** Have `LauncherRoot` collect `state.settings` and call `ColorDroidTheme(darkTheme = ThemeEngine.resolveDarkTheme(settings.themeMode), dynamicColor = settings.wallpaperAwareColors)`, make `ThemeModeRow` clickable, add `setThemePreset`/`setWallpaperAwareColors` to the VM (ARCH-04), and either implement icon-size/dock-label rendering or mark those preferences explicitly "persisted, not yet applied" in the UI copy.

**Verification criteria.** Selecting Dark immediately re-themes; disabling wallpaper-aware colors restores the static token scheme; toggles persist across restart.

---

### ARCH-12 — Default-launcher role flow is never invoked; fallback intent launches the wrong app (P1)

- **Affected files:** `app/src/main/java/com/colordroid/app/data/LauncherRoleManager.kt` (whole file); `MainActivity.kt` (no usage)
- **Severity:** P1

**Evidence.** `LauncherRoleManager` (`isRoleAvailable`, `isRoleHeld`, `createRequestIntent`, `RequestHomeRole` contract) has **no callers** — `grep` finds references only inside the file itself. `MainActivity` never registers `rememberLauncherForActivityResult(LauncherRoleManager.RequestHomeRole)` and never checks `isRoleHeld`. So the app never asks the user to set it as home, contradicting `PHASE_2_COMPLETE.md` ("Default launcher role request (RoleManager.ROLE_HOME) — Implemented") and `PHASE_8_FINAL_RC_ASSESSMENT.md` step 4 ("verify default-launcher role request").

Additionally `createSettingsFallbackIntent` (lines 70-74) builds `Intent(ACTION_MAIN).addCategory(CATEGORY_HOME)` — this resolves to the **current default home app**, i.e. it *launches the competing launcher* rather than "open[ing] the default-home settings screen" as its KDoc states. The correct action is `Settings.ACTION_HOME_SETTINGS` (`android.settings.HOME_SETTINGS`).

**Reproduction.** Launch ColorDroid normally: no role dialog ever appears; with role unavailable, `RequestHomeRole.createIntent` would open the other home app instead of settings.

**Expected vs actual.** Role request surfaced to the user (e.g. first run), with correct fallback; actual: dead code + wrong fallback intent.

**Recommended correction.** In `MainActivity` (first composition / after role check), register `RequestHomeRole` and launch when `!isRoleHeld(this) && isRoleAvailable(this)`; change the fallback to `Intent(Settings.ACTION_HOME_SETTINGS)`.

**Verification criteria.** Fresh install: role chooser appears; declining re-prompts on next launch; devices without RoleManager (API < 29) route to the Android home-settings screen.

---

### ARCH-13 — Gallery cannot display media: zero-permission claim vs PHASE_4 report (P1)

- **Affected files:** `app/src/main/AndroidManifest.xml:26-33`; `GalleryScreen.kt:79-82`; `GalleryRepository.kt:25-105`; `PHASE_4_COMPLETE.md` §4
- **Severity:** P1 (functional), P2 (doc honesty)

**Evidence.** The manifest has no permission entries and no runtime permission request exists anywhere in the codebase (`grep` for `RequestPermission|READ_MEDIA` finds only the repository's KDoc comment). `PHASE_4_COMPLETE.md` §4 states: "Gallery: runtime READ_MEDIA_IMAGES/READ_MEDIA_VIDEO requested only when the user opens the gallery" — **unsupported**: there is no request flow. On Android 13+ (API 33+), a MediaStore query for images/videos without the media permissions returns only the *calling app's own* media, so the Gallery is permanently empty on the target device. The report also claims "Photo picker preferred for user-driven selection — Implemented/…"; no photo-picker (`PickVisualMedia`) code exists.

**Reproduction.** Open Settings → Gallery on a device with photos: "No photos found".

**Expected vs actual.** Either (a) honest empty/permission state with an opt-in runtime grant path, or (b) documented read-only-own-media limitation; actual: report claims working permission flow that doesn't exist.

**Recommended correction.** Add `rememberLauncherForActivityResult(RequestMultiplePermissions())` for `READ_MEDIA_IMAGES`/`READ_MEDIA_VIDEO` (API 33+) / `READ_EXTERNAL_STORAGE` (≤32) triggered from the Gallery entry, gated by an explicit user action and surfaced as a settings handoff; and correct PHASE_4's §4 text. Note this interacts with the program's "zero-permission APK" posture: the coordinator should decide whether Gallery ships permissionless (honest empty state) or with opt-in grants.

**Verification criteria.** Report text matches code; with grant, photos list; without grant, explicit permission state shown.

---

### ARCH-14 — Room schema posture: missing FKs/indices, `replaceWorkspace` gaps, exported schemas absent (P2)

- **Affected files:** `app/src/main/java/com/colordroid/app/data/entity/WorkspaceItemEntity.kt:19-22,44-62`; `WorkspaceDao.kt:126-141`; `LauncherDatabase.kt:45-47`; `NotesRepository.kt:71`
- **Severity:** P2

**Evidence.**

1. `WorkspaceItemEntity` imports `ForeignKey` and `Index` (lines 19-22) but declares **neither**: `pageId` has no FK to `workspace_pages` and no index (every screen filters `items.filter { it.pageId == … }` — `HomeScreen.kt:133,343` — over an unindexed full-table list); `folderId` has no FK to `workspace_folders`, so deleting a folder without `RoomWorkspaceRepository.deleteFolder`'s manual cleanup (e.g. any future write path) strands orphan rows. The database KDoc says "Migrations must be added when the schema changes" but v1 arrives without the declared constraints.
2. `WorkspaceDao.replaceWorkspace` (126-141) clears items+pages but **not** `workspace_folders`/`folder_items`; its KDoc promises "Atomically replaces the whole workspace contents … for layout restore", which would leave stale folder rows. Bootstrap on a fresh DB is unaffected, but the restore claim is false.
3. `deletePage` (49-50) does not delete its items — no cascade, documented nowhere.
4. `exportSchema = true` is set on both `LauncherDatabase` (line 46) and `NotesDatabase`, but `app/schemas/` **does not exist** (verified) and no `room.schemaLocation` KSP argument is configured (`app/build.gradle.kts` has only `ksp(libs.androidx.room.compiler)`). `LauncherDatabase.kt:35` claims "exported schemas live under `app/schemas/`" — unsupported; KSP will only emit warnings and no schema history for future migrations.

**Reproduction.** Inspect entity annotations; check `Test-Path app/schemas` → false; run a build and observe the Room schema-location warning.

**Expected vs actual.** Indices on hot filter columns, FK integrity, committed JSON schemas for v1; actual: none.

**Recommended correction.** Add `Index("pageId")`, `Index("folderId")` (+ FK to folders with `SET_NULL`/`CASCADE` semantics per product intent) to `WorkspaceItemEntity`; make `replaceWorkspace` clear folders/folderItems too (or rename the function to reflect scope); configure `room.schemaLocation` via KSP arg and commit `app/schemas/1.json` before any release; fix or scope the `LauncherDatabase` doc comment.

**Verification criteria.** Build exports `app/schemas/1.json`; PR review confirms indices/FKs; `replaceWorkspace` clears all four tables.

---

### ARCH-15 — Bootstrap idempotency has first-run data-loss edge cases and ignores settings (P2)

- **Affected file:** `app/src/main/java/com/colordroid/app/data/repository/RoomWorkspaceRepository.kt:75-136`
- **Severity:** P2

**Evidence.**

1. `initializeWorkspaceIfNeeded(apps)` seeds from `apps.take(DOCK_SEED_COUNT)` + the remainder, then unconditionally writes `METADATA_BOOTSTRAP_COMPLETE`. If `apps` is empty on first run — exactly what ARCH-06/ARCH-07 produce — the marker is committed with an **empty workspace**, and the idempotency guard then preserves the empty layout forever; the launcher can never self-heal.
2. Seeding hardcodes a 4-column layout (`cellX = (index % 4)`, `APPS_PER_PAGE = 8`) while the grid is user-configurable to 5 columns (`settings.gridColumns`), and only 2 pages exist (`page-0`, `page-1`): every app with `index ≥ 16` lands on `page-1` with `cellY = index/4 ≥ 4`, stacking far beyond a screenful — bootstrapped layout is wrong for >16 apps (typical device: 100+).
3. Dock items use `id = "dock-${app.packageName}"` while grid items use `"home-${app.packageName}"` — the same app can occupy both dock and grid on first run (duplicated icon); `replaceWorkspace`'s `clearItems` makes that consistent per-run but the duplication is visible.

**Reproduction.** Fresh install on a device with >16 launchable apps: page 1 grid rows beyond the visible area; with visibility filtering active (ARCH-07): empty workspace, permanently bootstrapped.

**Expected vs actual.** Idempotent bootstrap that tolerates an empty app snapshot (retry, don't mark complete), a layout derived from the actual column count, and no dock/grid duplication.

**Recommended correction.** Return early without writing the marker when `apps.isEmpty()`; compute `APPS_PER_PAGE = gridColumns * rows` from the seeded column count (or defer layout entirely and let the UI auto-place); skip grid insertion for apps already seeded to the dock; consider seeding pages lazily as apps are added.

**Verification criteria.** First run with empty app query: marker absent, bootstrap retried next launch; >16 apps all placed; no duplicate icons.

---

### ARCH-16 — Page indicator always highlights page 0 (P2)

- **Affected file:** `app/src/main/java/com/colordroid/app/launcher/HomeScreen.kt:315-339`
- **Severity:** P2

**Evidence.** `PageIndicator(pageCount)` renders `if (index == 0) primary else outlineVariant` — it never receives `pagerState.currentPage` or `viewModel.currentPageIndex`. On page 1+, the first dot stays highlighted and no dot reflects the active page. `PHASE_2_COMPLETE.md` lists "page indicator" as implemented.

**Reproduction.** Swipe to page 2: indicator unchanged.

**Expected vs actual.** Highlight follows the selected page.

**Recommended correction.** Pass `pagerState.currentPage` (and animate on `targetPage`) into `PageIndicator`.

**Verification criteria.** Swipe pages: highlight follows.

---

### ARCH-17 — Pager state and VM page index are one-way (P2)

- **Affected files:** `HomeScreen.kt:85-87`; `LauncherViewModel.kt:70-71,107-121`
- **Severity:** P2

**Evidence.** `LaunchedEffect(pagerState.currentPage) { viewModel.setPage(pagerState.currentPage) }` writes VM state, but `_currentPageIndex` is never observed by the pager (`pagerState` has no `scrollToPage` effect), and nothing consumes `viewModel.currentPageIndex` anywhere (grep: only definition + setter). Consequence: `onHomeIntentReceived`'s "reset to page 0" (ARCH-08) cannot work, and `setPage` is a write-only counter.

**Reproduction.** On page 2, trigger a home intent (once ARCH-08 is wired): VM resets to 0 but the pager stays on page 2.

**Expected vs actual.** Bidirectional sync: user swipe → VM; programmatic reset → pager.

**Recommended correction.** `LaunchedEffect(state.currentPageIndex) { if (pagerState.currentPage != state.currentPageIndex) pagerState.scrollToPage(state.currentPageIndex) }`.

**Verification criteria.** Home intent returns to page 0 visually; no scroll loop when equal.

---

### ARCH-18 — Token→Material3 mapping omits the container-surface roles the app actually uses; two divergent color sources (P2)

- **Affected files:** `designsystem/src/main/java/com/colordroid/designsystem/theme/ColorDroidTheme.kt:72-102`; `designsystem/…/tokens/ColorDroidTokens.kt:164-288`; `designsystem/…/tokens/Color.kt:31-60` (build-engineer WIP)
- **Severity:** P2

**Evidence.**

1. `toMaterial3()` constructs `ColorScheme(...)` passing 27 roles but **not** `surfaceContainer`, `surfaceContainerHigh`, `surfaceContainerHighest`, `surfaceContainerLow`, `surfaceContainerLowest`, `surfaceDim`, `surfaceBright`, `surfaceVariant` IS mapped. Meanwhile `:app` screens read `MaterialTheme.colorScheme.surfaceContainerHigh` (`HomeScreen.kt:189,350`, `SettingsScreen.kt:187,252`, `ControlCenterScreen.kt:179-180`, `AppDrawerScreen`/`SearchScreen`/`FolderScreen`/`AquaCapsule`/`GalleryScreen`/`FilesScreen` similarly) and `surfaceContainer`/`surfaceContainerLowest`. Unspecified parameters fall back to Material 3's **baseline defaults**, so those surfaces render in stock M3 colors, not ColorDroid tokens — visible palette inconsistency (e.g. purple-grey container tones against the azure identity).
2. Two parallel "color token" definitions exist with different values and different representations: `ColorDroidTokens.Color` (Compose `Color`, azure `0xFF2E6FAE`, used by the theme) vs `ColorDroidColor` (Int ARGB, indigo `0xFF6366F1`, re-exported by `DesignSystem.Color`). `DesignSystem.kt` advertises `ColorDroidColor` as the canonical color roles, but nothing consumes it. A future contributor following `DesignSystem` will paint with the indigo palette while the theme renders azure.

**Reproduction.** Inspect `toMaterial3()` param list vs `grep -c "surfaceContainerHigh"` across `:app`; compare palettes of the two token objects.

**Expected vs actual.** One token source mapped completely into M3; actual: partial mapping + duplicated divergent sources.

**Recommended correction.** Extend `ColorDroidColorScheme` with the container roles and map them in `toMaterial3()`; delete or unify `ColorDroidColor` with `ColorDroidTokens.Color` (build-engineer coordination required — that file is mid-refactor).

**Verification criteria.** All `colorScheme.surfaceContainer*` reads resolve to token values; a single color-token object exists.

---

### ARCH-19 — Dead resolution code: `copyResolving` no-op and O(n²) folder resolution (P2)

- **Affected file:** `app/src/main/java/com/colordroid/app/launcher/LauncherViewModel.kt:196-224`; `RoomWorkspaceRepository.kt:61-71`
- **Severity:** P2

**Evidence.**

```kotlin
private fun WorkspaceItem.copyResolving(app: LauncherApp?): WorkspaceItem = this
```

`resolvedItems` (line 198-201) maps every item through a function that returns `this` unchanged — the "resolve app into item" step is a no-op, and `WorkspaceItem` has no resolved-app field to fill. `LauncherIcon` re-resolves via `state.apps.find { … }` (`HomeScreen.kt:212`), so it works by accident but the VM-level resolution is dead weight and misleading. Folder resolution (202-207) is O(apps × items) per emission, nested `items.any` inside `apps.filter`; `RoomWorkspaceRepository.observeFolders` always returns `apps = emptyList()` while `WorkspaceModels.kt:56-58` documents "resolved, currently-installed app references".

**Reproduction.** Code review; set breakpoints/inspection of `LauncherUiState.resolvedItems`.

**Expected vs actual.** Items resolve their app references once; actual: no-op copy + UI re-resolution.

**Recommended correction.** Either give `WorkspaceItem` a `resolved: LauncherApp?` field filled by `copyResolving` and consume it in the UI, or delete `copyResolving` and the misleading name. Rebuild folder resolution from a `Map<String, List<WorkspaceItem>>` grouped by `folderId` (and fold in `FolderItemEntity` contents, which the VM currently ignores entirely — folders are populated only from workspace items that carry `folderId`, never from `dao.getFolderItems`).

**Verification criteria.** Folder contents match `folder_items` rows ∪ items with `folderId`; no O(n²) path on the hot path.

---

### ARCH-20 — Dead and unreachable API surface (P2)

- **Affected files:** `LauncherRoot.kt:220-231` (ARCH-03); `data/LauncherRoleManager.kt` (ARCH-12); `theme/ThemeEngine.kt`, `theme/ThemeSettingsScreen.kt`, `theme/ThemePreview.kt`; `aqua/AquaCapsule.kt` (`AquaCapsule` composable and `ColorDroidMotionEngine` referenced nowhere — `grep` confirms only self-references); `LauncherViewModel.kt:125-135,139-186` (`openAppDetails`, `requestUninstall`, `moveItem`, `removeItem`, `renameFolder` reachable, but no long-press/context menu or drag-drop UI exists anywhere, so `moveItem`/`removeItem`/`openAppDetails`/`requestUninstall` have no caller; `addAppToWorkspace`/`addAppToFolder`/`removeAppFromFolder` likewise); `AppRepository.kt:62-65` `getShortcutsForPackage`/`launchShortcut` unused; `AppDrawerScreen.kt:118-126` category tabs render but `onClick = { /* follow-up */ }` (no filtering); `HomeScreen.kt:79` `onHomeIntent` param unused (ARCH-08).
- **Severity:** P2

**Evidence.** See per-file references; `grep` for each symbol returns only its declaration site (plus internal uses).

**Expected vs actual.** `PHASE_6_COMPLETE.md` claims "AquaCapsule contextual surface — Implemented — … timer/stopwatch/music state" and "Reduced-motion support — Implemented — `Accessibility.shouldReduceMotion()` gates durations": the capsule is never embedded in any screen (launcher-embedded presentation is the phase's own stated scope), and its animations use hardcoded `tween()` (`AquaCapsule.kt:80-81,105-106`) — `ColorDroidMotionEngine.transitionDuration` is never called, so reduced motion is not actually honored anywhere in the app.

**Recommended correction.** Triage: wire AquaCapsule + reduced-motion durations, or move the claim to "not wired". Add the long-press context menu (app details / uninstall / remove / move) that the VM and reports assume, or document those VM functions as reserved. Keep the shortcut API only with a consumer or an explicit "phase 2.x" marker.

**Verification criteria.** Every public symbol has a caller or an explicit "not wired yet" note in the phase docs.

---

### ARCH-21 — Edge-to-edge implementation is deprecated-API based (P2/P3)

- **Affected file:** `designsystem/src/main/java/com/colordroid/designsystem/theme/ColorDroidEdgeToEdge.kt:49-85`
- **Severity:** P2 on targetSdk 37

**Evidence.** `ColorDroidSystemBars.applyTo` sets `window.statusBarColor`/`navigationBarColor` and mutates `decorView.systemUiVisibility` with `SYSTEM_UI_FLAG_LAYOUT_*` flags. On Android 15+ (API 35+) — and ColorDroid targets API 37 — edge-to-edge is enforced and these APIs are deprecated **no-ops**; window insets then must be handled purely through `WindowInsets` (the Compose padding modifiers do this part correctly). On API < 35 the legacy path works. `MainActivity` does not call `enableEdgeToEdge()`; `ColorDroidTheme`'s `SideEffect` (ColorDroidTheme.kt:159-162) covers it, but only after first composition (possible one-frame flash behind the system bar).

**Expected vs actual.** Consistent E2E across API 24-37; actual: functional pre-35, partially inert post-35 (translucent scrim colors and light-icon handling can't be set via these APIs).

**Recommended correction.** Route through `androidx.activity.enableEdgeToEdge(SystemBarStyle…)`, set `WindowCompat.setDecorFitsSystemWindows(window, false)`, and keep only the cutout-mode branch. (Coordinate with the build engineer: this file is in their modified set.)

**Verification criteria.** Correct bar icon contrast on API 24–37 emulators; no deprecated-API lint errors under targetSdk 37.

---

### ARCH-22 — `FilesRepository.storageOverview` uses deprecated APIs on the main thread; open intent missing `NEW_TASK` (P2)

- **Affected files:** `FilesRepository.kt:91-100,103-110`; `FilesScreen.kt:66,186-189`
- **Severity:** P2

**Evidence.**

1. `storageOverview()` calls deprecated `Environment.getExternalStorageDirectory()` (removed semantics on scoped storage; returns `null` → falls back to literal `"/storage"` which `StatFs` rejects on many devices, caught by `runCatching` → 0-byte display) and is executed synchronously in composition via `remember { repository.storageOverview() }` (`FilesScreen.kt:66`) — disk I/O on the main thread during first composition.
2. `buildOpenIntent` adds `FLAG_GRANT_READ_URI_PERMISSION` but not `FLAG_ACTIVITY_NEW_TASK`; `FilesScreen` starts it from an Activity context so it happens to work today, but the same builder used with an application context would throw.

**Recommended correction.** Compute the overview in `LaunchedEffect`/`Dispatchers.IO` and expose it as state (or use `StorageManager`/`StatFs(Environment.getDataDirectory())`); add `FLAG_ACTIVITY_NEW_TASK`.

**Verification criteria.** Storage card populates after first frame without jank; open from background launch context works.

---

### ARCH-23 — Android 17 posture (verified, mostly sound) (P3 / informational)

- **Evidence.** Installed SDK platforms on the machine: `android-36`, `android-36.1`, `android-37.0` (contains `android.jar`, `build.prop`, `source.properties`) — `compileSdk = 37` / `targetSdk = 37` are satisfiable locally. `minSdk = 24` guards checked per API use:
  - `LauncherApps` + shortcuts: guarded at `PackageManagerAppRepository.kt:154,175` with `Build.VERSION_CODES.N_MR1` (25) ✅
  - Dynamic color: guarded at `ColorDroidTheme.kt:135` and `ThemeEngine.kt:55` with `S` (31) ✅ (though ARCH-11 shows the app-level gate is bypassed)
  - `RoleManager`: guarded with `Q` (29) at `LauncherRoleManager.kt:40,48` ✅
  - Light navigation bar: `O` guard (ColorDroidEdgeToEdge.kt:69); cutout mode: `P` guard (line 80) ✅
  - `java.time` in `ClockScreen.kt:52-55`: covered by `coreLibraryDesugaring` (`app/build.gradle.kts:37`) ✅
  - `Context.RECEIVER_NOT_EXPORTED` **missing** where it is mandatory (ARCH-06) ❌
  - Query-based `queryIntentActivities` without visibility declaration (ARCH-07) ❌
  - `resolveInfo.loadLabel` / `getDrawable` fine on all APIs; `ActivityInfo.category` (API 26+) accessed on lower APIs returns 0 (`ApplicationInfo.category` field exists since API 26; on API 24/25 it is 0 → `mapCategory` returns null — acceptable behavior, worth a comment).

**Recommended correction.** Fix ARCH-06/07; optionally add an API-26 comment for category mapping.

---

### ARCH-24 — Manifest review (P3)

- **Affected file:** `app/src/main/AndroidManifest.xml`
- **Evidence/notes.**
  - Zero `<uses-permission>`: **verified** — claim holds, but two consequences are already covered above (ARCH-06 crash, ARCH-07 filtering) and gallery/flashlight features become honest-but-dead ends (ARCH-13, and `ControlCenterScreen.kt:128-142` flashlight tile can never be AVAILABLE because `canToggleFlashlight` requires the CAMERA permission which can never be granted; note `CameraManager.setTorchMode` itself needs no permission, so the gate is stricter than the platform — either drop the gate or accept the dead tile explicitly).
  - `application` has `theme="@style/Theme.ColorDroid"` → `themes.xml:8` is a placeholder `android:Theme.Material.Light.NoActionBar` — light-only parent means a dark-mode device shows a light-colored window frame during startup before Compose takes over; no `android:windowSplashScreen*` configuration. The comment ("Worker B owns … will replace/extend this") is stale — Worker B's work went to Compose, not this XML.
  - `MainActivity`: `android:enabled="true"` redundant; `launchMode="singleTask"` correct for a HOME activity; no `android:clearTaskOnLaunch` (consider for launcher semantics so returning home returns to the root state); no `android:configChanges` (acceptable — recreation is handled, but combined with ARCH-03 the crash would repeat); no `android:label` on the activity (inherits app_name — fine); HOME + DEFAULT + LAUNCHER categories correct; `android:exported="true"` required and present.
  - Missing `<queries>` (ARCH-07).

**Recommended correction.** Add `<queries>`; consider `android:clearTaskOnLaunch="true"` on MainActivity; refresh the themes.xml comment or adopt a DayNight parent.

---

### ARCH-25 — Application identity (evidence only — no change made) (P3 / informational)

- **Affected file:** `app/build.gradle.kts:24,28` (build-engineer owned — inspected, not modified)
- **Exact current values:** `namespace = "com.colordroid.app"`, `applicationId = "com.colordroid.app"` (working tree; identical at HEAD).
- **Target identity (per coordinator):** `com.albkestrel.Coloros` — recorded here only; nothing changed.
- **Change impact assessment (conceptual):**
  - **Install identity:** changing `applicationId` creates a brand-new package; no prior release exists in-tree, so there is no upgrade-path cost today — but after any user device has installed a `com.colordroid.app` build, the new id installs as a separate app and the old one must be removed manually.
  - **Derived permission names:** the manifest declares **zero** permissions, so no derived/`${applicationId}.permission.*` names exist; a rename cannot break permissions. ✅
  - **BuildConfig usage:** no Kotlin file references `BuildConfig` (verified by grep); nothing hardcodes `com.colordroid.app` outside package/import statements. Self-exclusion in `PackageManagerAppRepository.kt:85,91` uses `context.packageName`, which is rename-safe. Room/DataStore storage are keyed to the app sandbox, unaffected. The manifest comment references `com.colordroid.app.data.LauncherRoleManager` by name (line 32) — a comment only; keep in sync if the namespace also moves.
  - **Namespace vs applicationId:** the Kotlin package tree is `com.colordroid.app`; if the target identity is adopted as `applicationId` only, `namespace` may stay `com.colordroid.app` (valid); renaming the namespace additionally would touch ~57 files' package lines and the manifest `package`-relative activity name `.MainActivity`.
  - **Launcher role:** HOME role is identity-agnostic; the system resolves by intent filter.
- **Recommendation to coordinator:** safe to adopt `applicationId = "com.albkestrel.Coloros"` now (before any device install) while leaving `namespace` unchanged, or defer to the build engineer's in-flight Gradle changes. No file was modified by this audit.

---

### ARCH-26 — Data layer contracts (verified sound, with notes) (P3 / informational)

- `DataStoreSettingsRepository`: validation at read time is real (`takeIf { it == 4 || it == 5 }`, `valueOf` in `runCatching`); `preferencesDataStore` top-level singleton is correct; write paths coerce (`coerceIn(4,5)`). ✅
- `AppRepository`/`WorkspaceRepository`/`SettingsRepository` interfaces cleanly separate domain from Android plumbing; `PackageManagerAppRepository` isolates framework code; `runCatching` usage on external calls is consistent. ✅
- Notes: second independent Room database (`NotesDatabase`, version 1, exportSchema=true — same missing-schema issue as ARCH-14); `NotesRepository` builds its DB with the passed (activity) context rather than `applicationContext` (`NotesRepository.kt:79`) — Room holds the context; use `applicationContext`. Search implemented as claimed (NotesScreen.kt:118-123). ✅
- `WorkspaceDao` is coherent; `getPages`/`getFolders` are unused today; `insertItem` REPLACE on random UUID ids is safe.

---

### ARCH-27 — Documentation vs implementation: unsupported claims (P2)

| Claim | Where | Reality |
|---|---|---|
| "Home intent collapse (onNewIntent) — Implemented (hooks wired; overlay reset delegated to VM)" | PHASE_2_COMPLETE.md:26 | `onNewIntent` is empty (ARCH-08) |
| "Gesture navigation (swipe up for drawer) — Implemented" | PHASE_2_COMPLETE.md:23 | Does not compile (ARCH-02) |
| "Icon decode (Drawable → ImageBitmap, off main thread) — Implemented — LauncherApp.kt" | PHASE_2_COMPLETE.md:55 | No `asLauncherImageBitmap` exists anywhere (ARCH-01) |
| "Light/Dark/System theme selection — Implemented", "Wallpaper-aware dynamic color (opt-in) — Implemented" | PHASE_2_COMPLETE.md:35-36 | ThemeEngine unused; dynamic color always-on via ColorDroidTheme defaults; mode rows not clickable (ARCH-11) |
| "Default launcher role request — Implemented" | PHASE_2_COMPLETE.md:24 | `LauncherRoleManager` has no callers (ARCH-12) |
| "Gallery: runtime READ_MEDIA_* requested only when the user opens the gallery" | PHASE_4_COMPLETE.md §4 | No permission request code exists (ARCH-13) |
| "Photo picker preferred for user-driven selection" | PHASE_4_COMPLETE.md Gallery table | No `PickVisualMedia` code |
| "AquaCapsule … Implemented — timer/stopwatch/music state", "launcher-embedded", "Reduced-motion gates durations", "Animated with design-system durations" | PHASE_6_COMPLETE.md §2 | Capsule never rendered anywhere; hardcoded `tween()`; `ColorDroidMotionEngine` dead (ARCH-20) |
| "Stable navigation PASS (code review) — overlay state machine, back handling, home intent" | PHASE_8_FINAL_RC_ASSESSMENT.md:60 | Home intent not wired (ARCH-08); VM never constructible (ARCH-03) |
| "exported schemas live under `app/schemas/`" | LauncherDatabase.kt:35 | Directory absent; no schemaLocation (ARCH-14) |
| "registers a non-exported package-change receiver" | PackageManagerAppRepository.kt:40-41 | No export flag → crash on API 34+ (ARCH-06) |
| "Fallback … open the default-home settings screen" | LauncherRoleManager.kt:67-68 | Intent opens the current home app, not settings (ARCH-12) |
| "First-run bootstrap … preserves user layouts" + idempotency framing | RoomWorkspaceRepository.kt:41-45 | Empty-app snapshot permanently commits empty workspace; layout overflow >16 apps (ARCH-15) |
| README: "It does not yet provide an installable application" / CHANGELOG "Not implemented: Android application or APK" / ARCHITECTURE.md "does not yet implement these modules" | README.md:13, CHANGELOG.md "Not implemented", docs/ARCHITECTURE.md:5 | Contradicts Phases 1–8 reports; README's `runtime/`, `container/`, `compat/`, `graphics/`, `drivers/`, `bridges/`, `firmware/`, `tools/`, `tests/`, `licenses/` exist but contain only README placeholders; README links `docs/DEVICE_TARGET.md` (exists) |
| "Gradle 8.14.1 / AGP 8.14.0 / Kotlin 2.1.20", build instructions `gradle wrapper --gradle-version 8.14.1` | PHASE_8_FINAL_RC_ASSESSMENT.md:128,86-104 | Working tree is now Gradle 9.3.1 / AGP 9.1.1 / Kotlin 2.2.10 / KSP 2.3.6 (build-engineer WIP); `gradle.properties:3` comment still says "AGP 8.14 requires a JDK 17" |
| "widget hosting deferred (ADR-003)" | PHASE_2_COMPLETE.md:27, WorkspaceItemType.kt:30-34 | `docs/adr/` contains only ADR-0001; ADR-003 does not exist |
| PHASE_8 header "HEAD: 6ca6ddf" | PHASE_8_FINAL_RC_ASSESSMENT.md:7 | Actual main HEAD is `026f5b9` (docs commit landed after); cosmetic |
| "57 Kotlin source files" | PHASE_8_FINAL_RC_ASSESSMENT.md:127 | Verified: 57 `.kt` files ✅ (accurate) |

**Recommended correction.** Sweep phase reports and README/CHANGELOG so every "Implemented" row matches reality or carries the same "NOT RUN/NOT WIRED" honesty the reports themselves use for compilation. Recompute build-instruction versions after the build engineer lands their changes.

---

### ARCH-28 — Build configuration observations (build-engineer files — inspected, not modified) (P3 / informational)

- `gradle/libs.versions.toml` (working tree): `ksp = "2.3.6"` — KSP plugin versions historically track the Kotlin compiler (`<kotlin>-<release>`, e.g. `2.2.10-2.0.2`); a standalone `2.3.6` should be verified against Kotlin `2.2.10` when the wrapper lands (the build engineer owns this; flagged for the coordinator's build lane, not a code finding).
- `:app` applies `android-application`, `compose-compiler`, `ksp` — with AGP 9's built-in Kotlin support, the standalone `kotlin-android` alias is intentionally unapplied; verify the `kotlin { compilerOptions { … } }` block resolves under AGP 9 built-in Kotlin.
- `settings.gradle.kts`/root build are clean; `dependencyResolutionManagement` FAIL_ON_PROJECT_REPOS is good.
- Untracked `gradle/wrapper/gradle-wrapper.jar` present (the PHASE_8 blocker "wrapper jar not present" is being resolved by the build engineer).

---

## Files inspected

**:app — source (40 Kotlin files, all read in full or in relevant part):**
`MainActivity.kt`, `launcher/{LauncherApp, LauncherRoot, LauncherViewModel, HomeScreen, AppDrawerScreen, SearchScreen, FolderScreen, WorkspaceModels}.kt`, `theme/{ThemeEngine, ThemePreset, ThemePreview, ThemeSettingsScreen}.kt`, `data/{LauncherDatabase, LauncherRoleManager}.kt`, `data/dao/WorkspaceDao.kt`, `data/entity/{WorkspacePageEntity, WorkspaceItemEntity, WorkspaceFolderEntity, FolderItemEntity, WorkspaceMetadataEntity}.kt`, `data/repository/{AppRepository, WorkspaceRepository, RoomWorkspaceRepository, PackageManagerAppRepository, SettingsRepository, DataStoreSettingsRepository}.kt`, `settings/{SettingsScreen, ControlCenterScreen, SystemControls}.kt`, `gallery/{GalleryScreen, GalleryRepository}.kt`, `files/{FilesScreen, FilesRepository}.kt`, `notes/{NotesScreen, NotesRepository}.kt`, `clock/ClockScreen.kt`, `weather/WeatherScreen.kt`, `music/MusicScreen.kt`, `aqua/AquaCapsule.kt`

**:app — resources/build:** `AndroidManifest.xml`, `res/values/themes.xml`, `res/values/strings.xml`, `res/drawable/ic_launcher.xml` (referenced), `app/build.gradle.kts` (inspected; owned by build engineer)

**:designsystem (17 Kotlin files):** `DesignSystem.kt`, `Accessibility.kt`, `theme/{ColorDroidTheme, ColorDroidEdgeToEdge}.kt`, `tokens/{ColorDroidTokens, Color, Spacing, Shape, Elevation, Motion, Type}.kt`, `components/{ColorDroidText, ColorDroidSurface, ColorDroidIcon, ColorDroidButton, ColorDroidCard, ColorDroidComponentsPreview}.kt` — `ColorDroidTheme.kt`, `ColorDroidEdgeToEdge.kt`, `Accessibility.kt`, `ColorDroidTokens.kt`, `Color.kt`, `ColorDroidText.kt`, `DesignSystem.kt` read in full; remaining components skimmed for API usage

**Build/config (inspected, never modified):** root `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, `designsystem/build.gradle.kts`, `gradlew`/`gradlew.bat` (status only)

**Docs (all phase reports, project docs):** `README.md`, `ROADMAP.md` (head), `CHANGELOG.md` (head), `docs/ARCHITECTURE.md`, `docs/adr/{README, 0001-…}.md` (index), `PHASE_1_COMPLETE.md` (existence), `PHASE_2_COMPLETE.md`, `PHASE_3_COMPLETE.md`, `PHASE_4_COMPLETE.md`, `PHASE_5_COMPLETE.md`, `PHASE_6_COMPLETE.md`, `PHASE_7_SHIZUKU_DEFERRED.md` (index), `PHASE_8_FINAL_RC_ASSESSMENT.md`

**Environment:** Android SDK platforms present: `android-36`, `android-36.1`, `android-37.0`; no `app/schemas/` directory; `.github/` contains only templates + `workflows/README.md` (no CI pipelines yet — CI engineer's lane)

**Tests:** `tests/` contains only `README.md`; no `src/test` or `src/androidTest` source sets exist in either module (confirmed — expect-none assumption holds).

## Changes made

**None.** Strictly read-only: no file created, modified, or deleted in the repository; no git mutations (status/log/diff only).

## Tests executed

**None** (audit scope explicitly excludes running builds/tests; findings above include the reproduction procedure the build lane should execute — in particular `:app:compileDebugKotlin`, which is expected to fail per ARCH-01/02/04/05).

## Remaining issues (for the coordinator's tracking)

1. **P0 compile lane:** ARCH-01/02/04/05 must be fixed (or assigned) before any `assembleDebug` attempt; they are independent of the build engineer's Gradle work but will surface the moment the wrapper runs. Coordinate ownership — several sit in `:app` Kotlin, some files touch the build engineer's designsystem refactor.
2. **P0 runtime lane:** ARCH-03 (factory wiring), ARCH-06 (receiver flag), ARCH-07 (`<queries>`), ARCH-08/09 (home intent + combine).
3. **P1 functionality:** ARCH-11 (theme wiring incl. clickable rows), ARCH-12 (role request + fallback intent), ARCH-13 (gallery permission honesty).
4. **P2 quality:** ARCH-10, 14–22 as listed; ARCH-27 doc sweep; ADR-003 referenced but missing.
5. **Identity decision (ARCH-25):** `com.albkestrel.Coloros` is adoptable with no derived-permission/BuildConfig fallout; decide before the first device install.
6. **Verify KSP 2.3.6 ↔ Kotlin 2.2.10 compatibility and AGP 9 built-in-Kotlin plugin composition** once the wrapper is runnable (ARCH-28).

## Evidence summary

- 5 independent compile-breaking defects in `:app` at HEAD `026f5b9` (ARCH-01, 02, 04, 05 + `LauncherApp.kt` internals).
- 3 runtime crash paths on a modern device (ARCH-03 factory, ARCH-06 receiver, plus the compile blockers themselves).
- 2 core-launcher functionality failures on API 30+ (ARCH-07 visibility, ARCH-09 combine stall) and 2 silent no-op paths (ARCH-08 home intent, ARCH-11 theme).
- 17 documentation claims contradicted by code (ARCH-27), with 1 verified-accurate claim ("57 Kotlin files") and 1 honest self-report ("compilation NOT RUN") that the RC report itself flags.
- Zero-permission manifest claim verified true (ARCH-24), with its functional consequences (ARCH-13, flashlight dead-end) documented.
- Android 17 / minSdk 24 API-guard posture verified sound except the two flagged exceptions (ARCH-23).

## Completion status

**COMPLETE.** Audit scope (structure, inventory, manifest, identity, architecture, data layer, docs comparison, Android 17 posture) fully covered; findings written to `C:\Users\AlbKe\AppData\Local\Temp\opencode\cos_audit_architecture.md`. Nothing edited; no tests run; no Orca helper workers started.
