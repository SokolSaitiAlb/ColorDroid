# ColorDroid Audit — Auditor B: Design System, Accessibility & App Behavior

**Program:** Color OS Master Stabilization & RC
**Auditor:** B (AGENT 05 design-system/a11y + AGENT 06 app behavior) · dispatch `ctx_4d273f2f37b9` · task `task_fbb1536af8b0`
**Repo:** `C:\Users\AlbKe\orca\ColorDroid` (branch `main`, HEAD `026f5b9` per Master Blockers Register v0.1)
**Read-only audit.** No files edited. No builds/tests run.
**Snapshot caveat:** the Build Engineer was actively modifying the working tree during this audit (23 files modified; `ColorDroidTokens.kt` imports changed mid-audit; `Elevation.kt` `DefaultElevations` reference was removed mid-audit). Line numbers and API-presence findings reflect the tree as inspected at snapshot time; items already fixed by the concurrent pass are marked.

---

## Part 1 — Design system & accessibility (DS-nn)

### DS-01 · P0 · Three competing color token sources; "single canonical source" is false
- **File:** `designsystem/src/main/java/com/colordroid/designsystem/tokens/Color.kt:31-110`, `tokens/ColorDroidTokens.kt:164-288`, `res/values/colors.xml:22-115`, `DesignSystem.kt:19,43`
- **Evidence:** Three unrelated palettes coexist: `ColorDroidColor` (indigo `Primary=0xFF6366F1`, dark `DarkPrimary=0xFF818CF8`), `ColorDroidTokens.Color` (blue `Primary=0xFF2E6FAE`), and `colors.xml` (`color_droid_light_primary=#186BE8`). None matches the others. `DesignSystem.Color = ColorDroidColor` re-exports the stale indigo palette. The task's premise — "Worker B split files were removed" — is **not satisfied**: `Color.kt` and the split token files still exist.
- **Reproduction:** diff the three files; compare `Primary` values.
- **Expected vs actual:** one canonical palette → three divergent ones; any consumer importing `ColorDroidColor` or the XML resources gets different colors than the Compose theme.
- **Correction:** delete or reduce `Color.kt`/`colors.xml` to a single source; if XML resources are kept for the manifest theme, generate them from the Compose token values (or vice versa). `DesignSystem.Color` must alias the canonical source.
- **Verification:** grep shows exactly one definition per color role; XML values byte-equal Compose token values.

### DS-02 · P0 · Duplicate geometry/motion/typography token families with conflicting values
- **File:** `tokens/ColorDroidTokens.kt:91-153` (nested `Spacing`/`Elevation`/`Shape`/`Motion`) vs `tokens/Spacing.kt:26`, `tokens/Shape.kt:28`, `tokens/Elevation.kt:27`, `tokens/Motion.kt:29`, `tokens/Type.kt:33`; `DesignSystem.kt:49-61`
- **Evidence:** Two full families: `ColorDroidTokens.Spacing.M=16.dp` == `ColorDroidSpacing.M=16.dp` (agree) but `ColorDroidTokens.Motion.DurationNormal=250ms` vs `ColorDroidMotion.DurationMedium=300ms`; `ColorDroidTokens.Shape.Full=28.dp` vs `ColorDroidShape.Full=CornerRadius(50%)`; `ColorDroidTokens.Elevation` has 10 levels vs `ColorDroidElevation` 5 named; `ColorDroidTokens.ColorDroidTypography.displayLarge=32.sp` vs `ColorDroidType.DisplayLarge=56.sp`. Only the `ColorDroidTokens` family is consumed by `ColorDroidTheme`/components; the split family is referenced solely by `DesignSystem.kt` re-exports.
- **Expected vs actual:** one 8dp-grid/motion/type source → two with different values and types (`Dp` vs `CornerRadius`), so switching a consumer from one to the other silently changes visuals.
- **Correction:** keep `ColorDroidTokens` (theme-backing) as canonical; make split objects delegates/aliases or delete them; reconcile `DesignSystem` exports.
- **Verification:** every token has exactly one definition; `DesignSystem.*` resolves to the same values used by `ColorDroidTheme`.

### DS-03 · P0 · Unresolved API: `androidx.compose.ui.unit.percent` (compile blocker in Shape.kt)
- **File:** `designsystem/src/main/java/com/colordroid/designsystem/tokens/Shape.kt:21,36`
- **Evidence:** `import androidx.compose.ui.unit.percent` and `val Full = CornerRadius(50.percent)`. Verified against the pinned stack (BOM `2024.10.00` → ui-unit 1.7.4 AAR, gradle cache): no `percent` extension exists (jar/class scan, `TextUnitKt` javap). Also absent from cached ui-unit 1.11.4, so it fails under any available BOM.
- **Note:** the sibling compile blocker `androidx.compose.material3.DefaultElevations` (`Elevation.kt:39`) was **removed by the Build Engineer during this audit** — Elevation.kt now defines plain dp tokens only; re-verify at next build.
- **Correction:** replace `CornerRadius(50.percent)` with `CornerRadius(28.dp)` (matching `ColorDroidTokens.Shape.Full`) or a percent-based `RoundedCornerShape(50)` at the call site; delete the import.
- **Verification:** `:designsystem:compileDebugKotlin` exits 0; no `percent` references.

### DS-04 · P1 · Dark theme onErrorContainer contrast 1.25:1 (illegible error text)
- **File:** `tokens/ColorDroidTokens.kt:281` (`onErrorContainer = Color.OnErrorContainer`)
- **Evidence:** Dark `errorContainer = 0xFF5A1A12` but `onErrorContainer` reuses the **light** value `0xFF7A1A10`. Computed WCAG ratio: **1.25:1** (calculated with WCAG 2.1 relative luminance). Error banners/snackbars in dark theme render dark-red-on-dark-red.
- **Correction:** define a distinct dark `onErrorContainer` (≈`0xFFFADCDC`/`0xFFF9E5E1` class); do not alias light roles into the dark scheme (same pattern at `onPrimaryContainer`/`onSecondaryContainer`/`onTertiaryContainer` happens to pass: 7.67:1 / 8.29:1 / 6.31:1 — verify each, don't rely on the aliasing).
- **Verification:** contrast table regenerated from tokens; ≥4.5:1 for text pairs in both themes.

### DS-05 · P2 · Light OnTertiary/tertiary = 4.22:1 — below AA for normal text
- **File:** `tokens/ColorDroidTokens.kt:178-179`
- **Evidence:** `OnPrimary`-style white on `Tertiary=0xFF1E8A7A` computes to **4.22:1** (< 4.5:1). Passes only as large text/graphic (≥3:1).
- **Correction:** darken tertiary to ≈`0xFF17736A` class (≥4.5:1 with white) or switch `onTertiary` to `0xFF0B5248`-on-container usage.
- **Verification:** ratio ≥4.5:1.

### DS-06 · P2 · Outline token fails 3:1 component contrast in both themes (latent — currently unused)
- **File:** `tokens/ColorDroidTokens.kt:214-215`, dark `:282-283`
- **Evidence:** light `Outline #C6C6CE` on `Surface #FFFFFF` = **1.70:1**; dark `Outline #4A4A52` on `#121214` = **2.13:1**; `outlineVariant` 1.26:1 light. All below the 3:1 non-text component requirement for meaningful borders. Grep: `colorScheme.outline`/`scheme.outline` has **zero** consumers today (`PageIndicator` uses `outlineVariant` decoratively), so this is a latent trap, not a live failure.
- **Correction:** raise outline to ≥3:1 vs surface or document outlineVariant as decorative-only; add a token contrast unit test.
- **Verification:** any future border/stroke consumer resolves to ≥3:1 pairs; token test suite asserts table.

### DS-07 · P1 · Theme settings have no effect on the rendered theme; ThemeEngine is dead code
- **Files:** `app/src/main/java/com/colordroid/app/launcher/LauncherRoot.kt:60` (`ColorDroidTheme { … }` with all defaults), `designsystem/…/theme/ColorDroidTheme.kt:126-140` (`dynamicColor = true` default), `app/…/theme/ThemeEngine.kt:50-62` (never called — grep shows no call site), `theme/ThemeSettingsScreen.kt` (no call site — unreachable UI), `settings/SettingsScreen.kt:113-117`
- **Evidence:** The persisted `themeMode` (Light/Dark/System), `themePreset` and `wallpaperAwareColors` (default **false**) never reach the theme: `LauncherRoot` composes `ColorDroidTheme` with defaults, so on API 31+ **dynamic color is unconditionally ON** — the exact opposite of the opt-in model documented in `ThemeEngine.kt:42-48` and the `wallpaperAwareColors=false` default. Worse, inside `ColorDroidTheme` MaterialTheme receives the dynamic scheme while `LocalColorDroidColors` still provides the **static** token scheme, so `ColorDroidText`/`ColorDroidIcon`/`ColorDroidCard` default colors (token-backed) and Material primitives (dynamic) come from **two different palettes on the same screen**.
- **Also:** preset names in `ThemePreset.kt` (`LivingDark`, `LuminousLight`, `RadiantEmerald`) map to no palette data anywhere — presets are label-only.
- **Correction:** `LauncherRoot` must resolve dark/dynamic via `ThemeEngine.colorScheme(settings)` and pass `darkTheme`/`dynamicColor=false` into `ColorDroidTheme` (or have `ColorDroidTheme` accept a `ColorScheme`); make `ColorDroidTheme` derive `LocalColorDroidColors` from the active scheme or pass the static scheme alongside; either wire `ThemeSettingsScreen` into the overlays or delete it; give presets real palettes or remove the picker claims.
- **Verification:** switching Light/Dark in settings changes the UI without restart; with `wallpaperAwareColors=false` no dynamic colors appear; `LocalColorDroidColors.current.primary == MaterialTheme.colorScheme.primary` assertion test.

### DS-08 · P1 · Edge-to-edge theming is dead on the target API level (systemUiVisibility ignored ≥ API 35)
- **File:** `designsystem/…/theme/ColorDroidEdgeToEdge.kt:53-86`; `app/build.gradle.kts` (`targetSdk = 37`, `compileSdk = 37`)
- **Evidence:** `ColorDroidSystemBars.applyTo` uses `decorView.systemUiVisibility` + `SYSTEM_UI_FLAG_LIGHT_STATUS_BAR` and `window.statusBarColor`. All are deprecated no-ops on API 35+ (and `targetSdk` ≥ 35 enforces edge-to-edge anyway). There is no `WindowInsetsControllerCompat`/`isAppearanceLightStatusBars` path, so on the target OS generation the status/nav **icon appearance will not follow light/dark theme** — dark content can render under light icons (contrast failure, WCAG 1.4.3 for system UI chrome appearance).
- **Correction:** use `WindowInsetsControllerCompat(window, view).isAppearanceLightStatusBars/isAppearanceLightNavigationBars` (appcompat/core-ktx — requires adding the dependency, Build Engineer owns build files); drop legacy flag code or keep behind `SDK_INT < 35`.
- **Verification:** on API 35+ emulator, toggling dark theme flips status-bar icon appearance.

### DS-09 · P2 · Reduced-motion is consulted by nothing; docs claim it is
- **Files:** `designsystem/…/Accessibility.kt:104-119` (`shouldReduceMotion`, `reducedMotionDuration` — zero callers except AquaCapsule doc), `app/…/aqua/AquaCapsule.kt:78-81,103-106` (raw `tween()` defaults; `ColorDroidMotionEngine` defined at `:127-133` but never called), `Accessibility.kt:135` (doc references **nonexistent** `LocalFontScale.current`)
- **Evidence:** PHASE_6_COMPLETE.md claims "Reduced-motion support: Implemented — `Accessibility.shouldReduceMotion()` gates durations" and "Animated with design-system durations". Neither is true in code: no component or screen calls the helper or `ColorDroidMotionEngine`; `AquaCapsule` uses default `tween()`; no motion token appears in any animation (`LauncherRoot`/`AquaCapsule` use `tween()`/`spring()` literals).
- **Nuance:** Compose's Android runtime maps the system animator scale onto `MotionDurationScale`, so animations do scale with system settings; but the design-system-level API claimed in Phase 6 does not exist in usage, and `shouldReduceMotion` also only checks `ANIMATOR_DURATION_SCALE` (ignores window/transition scales) and is not state-backed (setting changes don't recompose).
- **Correction:** make `shouldReduceMotion` a `remember`-observed state reading all three scales; route `LauncherRoot`/`AquaCapsule` animation specs through it; fix the `LocalFontScale` doc reference (or implement the local).
- **Verification:** component test with `MotionDurationScale=0f` (or animator scale 0) shows zero-duration transitions; grep shows no raw `tween()` outside the helper.

### DS-10 · P2 · 48 dp minimum touch target not enforced on interactive elements outside Button/Card
- **Files:** `app/…/notes/NotesScreen.kt:204-216` (delete chip: `padding(horizontal=8.dp, vertical=4.dp)` ≈ **28 dp** tall); `app/…/clock/ClockScreen.kt:142-174,190-217` (Start/Stop/Reset/Start-timer `Surface`s: `padding(12.dp)` ≈ 44 dp); `designsystem/…/components/ColorDroidCard.kt:79-80` (contradicts its own doc: `minimumTouchTarget()` applied to **non-interactive** cards too, inflating static cards); `minimumTouchTarget`/`colorDroidButtonSemantics` have no consumers outside the two components (grep)
- **Correction:** apply `Modifier.minimumTouchTarget()` at every clickable `Surface`/`Row` in the app screens; gate card min-target on `onClick != null` as documented.
- **Verification:** a11y audit on device: no clickable node < 48×48 dp.

### DS-11 · P2 · Edge-to-edge helper layer and window-size-class API are dead / subtly wrong
- **File:** `designsystem/…/theme/ColorDroidEdgeToEdge.kt:93-186`
- **Evidence:** `colorDroidSystemBarsPadding`/`colorDroidStatusBarPadding`/`colorDroidNavigationBarPadding`/`colorDroidDisplayCutoutPadding`/`colorDroidStatusBarHeight`/`colorDroidNavigationBarHeight`/`colorDroidDisplayCutoutTop`/`rememberColorDroidWindowSizes` have **zero callers** (grep); app screens call `statusBarsPadding()` from foundation directly. `rememberColorDroidWindowSizes` uses `remember { … }` **without keys** on a `LocalConfiguration` read → stale size class when configuration changes without Activity recreation (multi-window/resize); also `configuration.screenWidthDp` is *screen* width, not window width, so it diverges from M3 window size classes in split-screen. Cutout mode comment says "content may extend into the cutout" but `LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT` does not allow that in portrait.
- **Correction:** key the remember on configuration (`remember(config) { … }`) and/or compute from `WindowMetricsCalculator`; either wire the helpers into screens (single canonical padding path per the design-system doc) or delete them.
- **Verification:** foldable resize updates size class without recreation; or module simplified.

### DS-12 · P2 · themes.xml references unqualified M3 attribute names under an `android:`-namespace parent
- **File:** `designsystem/src/main/res/values/themes.xml:25-101`; `designsystem/build.gradle.kts` (no `com.google.android.material`/appcompat dependency)
- **Evidence:** `Theme.ColorDroid.Light` (parent `android:Theme.Material.Light.NoActionBar`) sets `colorPrimary`, `colorSurface`, `colorOutline`, … — these attrs are defined by AppCompat/Material-XML, which is not a dependency of `:designsystem`; the framework only defines `android:colorPrimary` etc. Expected AAPT2 `style attribute not found` failure at resource-link time (build currently blocked by other P0s, so not yet proven — classify as *expected blocker, verify after the build pass*).
- **Correction:** add `android:` prefix + framework attrs, parent on Material Components theme with the material dependency, or drop themes.xml and set the activity theme programmatically from Compose tokens.
- **Verification:** resource link succeeds; activity background matches `ColorDroidTokens` surface to avoid startup flash.

### DS-13 · P3 · Minor design-system debt
- `ColorDroidTheme.kt:137` `dynamic ?: tokenScheme.toMaterial3()` — elvis is dead code (`dynamicLightColorScheme` is non-null); misleading fallback story.
- `components/ColorDroidButton.kt:74-82` `ColorDroidButtonColors` data class declared, never used; `colorDroidButtonSemantics` (Accessibility.kt:170) never used — button a11y relies on merged child text instead.
- `res/values/colors.xml` full M3 role set (surface containers, dim/bright, scrim) exists only as XML — unused by Compose (prune/align decision folds into DS-01).

### Contrast table (computed, WCAG 2.1 relative luminance)
| Pair | Ratio | AA verdict |
|---|---|---|
| Light onSurface/surface, onBackground/background | 17.01:1 | PASS |
| Light onPrimary/primary | 5.25:1 | PASS |
| Light onPrimaryContainer/primaryContainer | 9.51:1 | PASS |
| Light onSecondary/secondary | 5.45:1 | PASS |
| **Light onTertiary/tertiary** | **4.22:1** | **FAIL (text)** |
| Light onError/error | 5.15:1 | PASS |
| Light onSurfaceVariant/surface | 8.78:1 | PASS |
| Light outline/surface (component) | 1.70:1 | FAIL (3:1) — unused |
| Dark onSurface/surface | 15.29:1 | PASS |
| Dark onPrimary/primary | 5.65:1 | PASS |
| Dark onSecondary/secondary | 6.70:1 | PASS |
| Dark onTertiary/tertiary | 6.31:1 | PASS |
| Dark onError/error | 6.69:1 | PASS |
| **Dark onErrorContainer/errorContainer** | **1.25:1** | **FAIL (text)** |
| Dark onSurfaceVariant/surfaceVariant | 9.60:1 | PASS |
| Dark outline/surface (component) | 2.13:1 | FAIL (3:1) — unused |

### RTL (Part 1 item 4)
`supportsRtl="true"` (app manifest:9). No `layoutDirection`/`AbsoluteAlignment`/`Left|Right` usage in Kotlin (grep clean) — layouts use symmetric padding, so RTL layout is low-risk. No `AutoMirrored` icons exist anywhere (no directional vector icons used at all). Gallery tiles prefix `"▶ "` (GalleryScreen.kt:194) — a directional glyph that does not mirror in RTL (cosmetic P3). The phase-report claim of RTL support is technically satisfied by absence of directional assets rather than by design; acceptable, note for icon-asset phase.

### Font scaling (Part 1 item 5)
All text is sp via `ColorDroidTypography` — good. Fixed-height risks at 130–200%: `HomeScreen.LauncherPill` fixed `height(48.dp)` (line 183) with `labelLarge` (14sp/20sp line) — at 200% the 40sp line box ≈ 40dp still fits, but ascender/descender clipping is possible; `PageIndicator` height 8dp is non-text. `ClockScreen`/`WeatherScreen` rows are padding-based (scale-safe). No `maxLines=1` truncation traps found outside search placeholder. Verdict: PASS with the LauncherPill watch item (P3).

---

## Part 2 — System apps behavior vs documented capability (APP-nn)

### APP-01 · P0 · Launcher icons are not clickable — the home screen cannot launch anything
- **File:** `app/src/main/java/com/colordroid/app/launcher/HomeScreen.kt:233-250` (`AppIcon`), `:278-313` (`FolderIcon`); call sites `:214`, `:222`, `:361`, `AppDrawerScreen.kt:105`, `FolderScreen.kt:112`
- **Evidence:** `AppIcon` renders `Column(.padding(4.dp).semantics { contentDescription="Open ${app.label}"; role=Role.Button }) { IconBox(...); Text(label) }` — the `onClick` **parameter is never used**; no `clickable` modifier anywhere in the body. Same for `FolderIcon` (`onClick` unused). Every launch path on home grid, dock, app drawer and folder screen is dead; only `SearchScreen` rows (`SearchScreen.kt:106` on its own clickable row) launch apps.
- **Reproduction:** tap any home icon — nothing; TalkBack announces "Open <app>, button, double-tap to activate", double-tap does nothing.
- **Expected:** `PHASE_2_COMPLETE.md` "launcher navigation … implemented"; HomeScreen KDoc "top-level launcher affordances".
- **Correction:** add `.clickable(onClick = onClick, ...)` (with ripple/role already present) to `AppIcon`/`FolderIcon` modifier chains.
- **Verification:** Compose UI test: performClick on `AppIcon` triggers `viewModel.launchApp`.

### APP-02 · P1 · HomeScreen gesture lambda has wrong signature (compile blocker) + raw-pixel threshold
- **File:** `HomeScreen.kt:94-99`
- **Evidence:** `detectDragGestures(onDragEnd = { dragAmount -> if (dragAmount.y < -160f) onOpenDrawer() })` — `onDragEnd` is `() -> Unit`; a one-parameter lambda there is a compile error ("type mismatch"). Even as intended logic, `-160f` is raw **pixels**, not dp (threshold varies 3–4× across densities).
- **Correction:** use `detectVerticalDragGestures`/accumulate `onDrag` deltas, threshold in dp (`160.dp.toPx()`); also verify the parent `pointerInput` drag consumer does not fight `HorizontalPager` scroll (child consumption wins, but the catch-all parent should consume vertical only).
- **Verification:** `:app:compileDebugKotlin` exits 0; swipe-up opens drawer on all densities.

### APP-03 · P1 · Theme-mode radio rows are decorative; haptics toggle persists but does nothing
- **Files:** `settings/SettingsScreen.kt:198-217` (`ThemeModeRow` — `onSelect` parameter **never invoked**; no `clickable`), `:220-235` (`HapticSwitch`); grep: `HapticFeedback`/`performHapticFeedback` has zero callers in the app
- **Evidence:** Tapping "System"/"Light"/"Dark" does nothing (dead control dressed with `Role.RadioButton` semantics — an a11y lie). The haptic preference round-trips DataStore (`LauncherViewModel.setHapticsEnabled:180`) but no code path ever vibrates. Phase 2 report claims "light/dark/system selection … implemented". (Theme selection *does* work in the unreachable `ThemeSettingsScreen.kt:98-102` — see DS-07/APP-15.)
- **Correction:** wire `.selectable(selected=…, role=Role.RadioButton, onClick=onSelect)`; either consume `hapticsEnabled` (e.g., on dock re-order/overlay open) or hide the toggle until wired.
- **Verification:** UI test asserts mode change persists and (post DS-07) re-themes; haptic event observed when enabled.

### APP-04 · P1 · Gallery/Music permission story documented but absent — features are dead on target devices
- **Files:** `PHASE_4_COMPLETE.md:54` ("runtime `READ_MEDIA_IMAGES`/`READ_MEDIA_VIDEO` requested only when the user opens the gallery; legacy `READ_EXTERNAL_STORAGE` on older devices"), `GalleryRepository.kt:29-32` KDoc, `GalleryScreen.kt:65-69` KDoc ("prefers the Android photo picker"); `MusicScreen.kt:98-108`
- **Evidence:** Grep across `app/`: **zero** `requestPermission`/`RequestPermission`/`rememberLauncherForActivityResult(RequestPermission…)` call sites; `AndroidManifest.xml` declares **no** `<uses-permission>` at all. On Android 13+ (all Pixel 8a-class targets) MediaStore queries return empty without the grants → Gallery always shows "No photos found" and Music "No audio found. Grant media access…", with **no grant flow offered**. The "photo picker preferred" claim has no code (no `PickVisualMedia`).
- **Expected vs actual:** docs promise a permission flow + picker; code silently degrades to empty lists that read as "user has no media".
- **Correction:** declare + request the media permissions on gallery/music open (or use `PickVisualMedia`), and make empty states distinguish "permission missing" from "no media".
- **Verification:** on-device: first open triggers the grant dialog; after grant, thumbnails/track list appear.

### APP-05 · P1 · Notes delete is a silent destructive action; archived notes are unrecoverable in UI
- **Files:** `notes/NotesScreen.kt:204-216` (Delete → `repository.delete(note)` immediately), `NotesRepository.kt:105-107,112-113` (hard `@Delete`; `archived` flow exists), grep: `repository.archived` has **zero** UI consumers
- **Evidence:** PHASE_4 documents delete-immediate as a follow-up ("confirmation flow is a follow-up"), but the program rule (and the coordinator's audit mandate) forbids silent destructive actions. Additionally, toggling Archive instantly removes the note from the only list rendered; `NotesRepository.archived` is never observed, so archived notes are unreachable until a future screen exists — effectively user-visible data loss today. Save failures are swallowed (`runCatching` around create/update — cross-ref SEC-C10).
- **Correction:** confirmation dialog (or undo-snackbar soft delete) before `delete()`; surface an archived view or gate the Archive switch behind its UI; surface save errors.
- **Verification:** UI test: delete requires confirmation / undo restores; archived notes viewable.

### APP-06 · P2 · AquaCapsule is a dead feature; its documented capabilities don't exist
- **Files:** `app/…/aqua/AquaCapsule.kt` (whole file); grep: `AquaCapsule(` has **zero** call sites, `ActivityState` is never constructed anywhere; `ColorDroidMotionEngine` never called
- **Evidence:** PHASE_6_COMPLETE.md: "AquaCapsule contextual surface — Implemented — Compact capsule, expand/collapse, **timer/stopwatch/music state**"; "Reduced-motion support — Implemented"; "Animated with design-system durations". Reality: not embedded in `LauncherRoot` or any screen, no state producer (nothing connects Clock/Stopwatch/Music to `ActivityState`), animations use default `tween()` (300ms literal, not tokens), and no reduced-motion call. The honest boundary claims in the KDoc (no NotificationListenerService, no overlay permission, no system-shade claims) **are** consistent with the code and manifest — verified: no `NotificationListenerService`, no `SYSTEM_ALERT_WINDOW` anywhere.
- **Correction:** either integrate the capsule into `LauncherRoot` with a real state source or re-mark Phase 6 as scaffold-only in the phase report.
- **Verification:** grep shows a call site with state plumbing, or docs downgraded.

### APP-07 · P2 · Weather "Manual location entry — saved" is false
- **File:** `weather/WeatherScreen.kt:64,117-125`; `PHASE_5_COMPLETE.md:29` ("Manual location entry | Implemented | **Saved input** for future provider wiring")
- **Evidence:** `manualLocation` is `remember { mutableStateOf("") }` — plain composition state, never written to DataStore; it is discarded when the overlay closes. Honest no-invented-data posture is otherwise verified (no fabricated conditions, INTERNET undeclared, manifest comment matches).
- **Correction:** persist via `SettingsRepository` (new key) or re-label the field as unsaved in UI/docs.
- **Verification:** enter location, close+reopen weather, value persists (or docs updated).

### APP-08 · P2 · Files: claimed capabilities exceed the baseline; I/O on main thread
- **Files:** `files/FilesRepository.kt:103-105` ("directories are browsed in-app, not opened"), `FilesScreen.kt:181-189` (directory click is an **empty branch** with "follows in a later iteration" comment), `FilesRepository.kt:113-120` (`buildShareIntent` — **zero** UI callers, so "Open / share handoff — Implemented" is half-true), `:91-100` (`storageOverview()` = `StatFs` + deprecated `Environment.getExternalStorageDirectory()` executed on the **main thread** inside `remember` — StrictMode disk-read violation; single primary volume only despite "volumes overview" doc; label hardcoded "Internal storage")
- **Correction:** either implement recursive tree browsing + share row action, or align docs; move `storageOverview()` to IO dispatcher (`LaunchedEffect` + state); use `StorageManager`/`getAvailableBytes` per volume (cross-ref SEC-05).
- **Verification:** directories visibly navigable (or docs corrected); StrictMode clean.

### APP-09 · P1 · FilesRepository does not import `Intent`; fake `private val Intent` workaround — return types unresolved
- **File:** `files/FilesRepository.kt:103,113,122-124`
- **Evidence:** Imports are only `Context/Uri/StatFs/DocumentsContract`. A member `private val Intent: android.content.Intent get() = android.content.Intent()` shadows the name in **value** positions (`Intent.createChooser`, `Intent(Intent.ACTION_SEND)`), but in **type** positions (`fun buildOpenIntent(entry: FileEntry): Intent?`, `fun buildShareIntent(entry): Intent`) `Intent` is an unresolved class reference → `:app:compileDebugKotlin` fails.
- **Correction:** `import android.content.Intent`; delete the property.
- **Verification:** compile passes; grep shows no `private val Intent`.

### APP-10 · P2 · Clock ticking loop and timer semantics
- **File:** `clock/ClockScreen.kt:73-79,210-216`
- **Evidence:** `LaunchedEffect(Unit) { while (true) { now = …; …; delay(1000L) } }`. Assessment: this is a **cancelable coroutine ticker** (cancels with composition; `AnimatedVisibility` in `LauncherRoot.kt:144-148` means it does not run while the overlay is hidden) — **not** a runaway loop, contrary to a stricter reading. Real issues: (a) 1 s tick drifts (elapsed recomputed from wall clock — actually drift-free because stopwatch uses absolute `System.currentTimeMillis()`, good); (b) the loop recomputes `stopwatchElapsed` even while stopped and never coalesces; (c) timer completion gives only a text suffix ("— done"), no notification/sound, and dies silently if the overlay closes (timer state is composition-local — closing the Clock overlay **loses a running timer and stopwatch** without warning); (d) alarm deferral text is honest and matches manifest (no `SCHEDULE_EXACT_ALARM`).
- **Correction:** hoist timer/stopwatch state to a ViewModel or persist target; keep ticker but rate-gate stopwatch updates; document timer lifecycle.
- **Verification:** backgrounding/overlay-close preserves a running timer; regression on re-open.

### APP-11 · P2 · LauncherRoot scrim and PageIndicator bugs
- **File:** `launcher/LauncherRoot.kt:210` (hard-coded `Color.Black.copy(alpha = 0.55f)` scrim — violates the design-system "no hard-coded colors" rule; should be `colorScheme.scrim`-class token), `HomeScreen.kt:316-339` (`PageIndicator` highlights **index 0 unconditionally** — `if (index == 0)`; `pagerState` not passed; VM `currentPageIndex` collected nowhere for this purpose) — page dots never move.
- **Correction:** token-based scrim; pass `pagerState.currentPage` into `PageIndicator`.
- **Verification:** swipe pages → active dot follows.

### APP-12 · P3 · ControlCenter "Available" tiles don't do what their labels say; flashlight permanently unavailable
- **Files:** `settings/ControlCenterScreen.kt:97-110` (Brightness: status `AVAILABLE` + label "Adjust" but onClick is always `openBrightnessPanel` handoff), `:145-154` (Rotation: same — status `AVAILABLE`, action is display-settings handoff, nothing toggles rotation), `:202` (8×8 dp empty `Box` — invisible dead "indicator"), `SystemControls.kt:43-45` + manifest (no `CAMERA` permission → `canToggleFlashlight` always false → tile honestly shows "Requires camera permission" forever)
- **Evidence vs docs:** `SystemControls` KDoc is honest; the *screen* mislabels handoff-only actions as AVAILABLE and never uses `Settings.System` writing even when `canWrite` is true. Capability detection itself (canWrite/FLASHLIGHT) is honest — matches the audit mandate's requirement.
- **Correction:** if `canWrite` is true, implement actual brightness/rotation writes (needs CAMERA for torch; `WRITE_SETTINGS` grant flow exists via `openWriteRequest` in Settings); otherwise render status `HANDOFF` with accurate labels.
- **Verification:** each tile's label matches its action.

### APP-13 · P3 · HomeScreen doc claims wallpaper background; none rendered
- **File:** `HomeScreen.kt:63-70` vs `:124-128` (`background(MaterialTheme.colorScheme.background)`). PHASE_2 honestly marks wallpaper "Not yet wired" — code comment is the overclaim here. Correction: reword KDoc or implement `WallpaperManager` drawable behind the grid.

### APP-14 · P3 · Search results are stale until unrelated state changes (cross-ref TEST-04)
- **File:** `LauncherViewModel.kt:208-212` + `SearchScreen.kt:88` — `_searchQuery.value` read inside `combine` transform, not as an input flow; `filteredApps` doesn't refresh on typing. Auditor C owns TEST-04; included here because it breaks a user-visible capability ("Search — Implemented").

### APP-15 · P3 · ThemeSettingsScreen + ThemePreview are unreachable scaffolding
- **File:** `theme/ThemeSettingsScreen.kt`, `theme/ThemePreview.kt` — no call sites outside previews (grep). The only working preset/theme-mode selectors live in dead code; `SettingsScreen` exposes read-only text `Preset: ${settings.themePreset}` (`SettingsScreen.kt:113`). Combine with DS-07/APP-03 correction path.

### APP-16 · P3 · Notes repository opens a fresh Room database per screen composition
- **File:** `notes/NotesRepository.kt:84-86` + `NotesScreen.kt:62` (`remember { NotesRepository(context) }`): every entry into the Notes overlay builds `NotesDatabase` anew (connection leak per open; no singleton/close). Correction: app-scoped singleton database (pattern exists in `LauncherDatabase.build` usage via `LauncherDependencies`).

### APP-17 · P3 · Silent no-ops on system-viewer handoff failures
- **Files:** `gallery/GalleryScreen.kt:203-211`, `music/MusicScreen.kt:181-189`, `files/FilesScreen.kt:186-189` — `runCatching { startActivity(...) }` swallows `ActivityNotFoundException` with zero user feedback (cross-ref SEC-02 broad-catch rule). Correction: catch `ActivityNotFoundException` specifically and toast/snackbar "no app can open this".

### Notes on the Gallery handoff model (mandate item)
Verified: Gallery/Music/Files all use `ACTION_VIEW`/`ACTION_SEND` handoff with `FLAG_GRANT_READ_URI_PERMISSION` (+`FLAG_ACTIVITY_NEW_TASK`) and MediaStore content URIs built via `ContentUris.withAppendedId` (scoped-storage correct). Tiles render filename text only — no in-app image decoding, matching the "honest browsing baseline" phase note (thumbnails are a legitimate follow-up, not a false claim). No `MANAGE_EXTERNAL_STORAGE`, no legacy `READ_EXTERNAL_STORAGE` request — manifest is consistent with "no broad permission" but therefore makes APP-04 the blocker.

### MediaStore / SAF correctness summary
- Gallery `MediaStore.Images/Video.Media.getContentUri(VOLUME_EXTERNAL)` + bucket grouping: correct API usage.
- Music `MediaStore.Audio.Media` + `ContentUris` audio URIs + MIME handoff: correct; blocked by missing permission declaration (APP-04).
- Files `OpenDocumentTree` consent, `buildChildDocumentsUriUsingTree`, no `takePersistableUriPermission` (grant is session-scoped — acceptable for a per-session browser but worth documenting; re-grant each session).

---

## Summary tables

**Files inspected (25):**
designsystem: `tokens/{Color,ColorDroidTokens,Elevation,Motion,Shape,Spacing,Type}.kt`, `theme/{ColorDroidTheme,ColorDroidEdgeToEdge}.kt`, `Accessibility.kt`, `DesignSystem.kt`, `components/{ColorDroidButton,ColorDroidCard,ColorDroidSurface,ColorDroidText,ColorDroidIcon,ColorDroidComponentsPreview}.kt`, `res/values/{colors,themes}.xml`, `build.gradle.kts`; app: `AndroidManifest.xml`, `MainActivity.kt`, `launcher/{HomeScreen,LauncherRoot,LauncherViewModel,SearchScreen}.kt`, `gallery/{GalleryScreen,GalleryRepository}.kt`, `files/{FilesScreen,FilesRepository}.kt`, `notes/{NotesScreen,NotesRepository}.kt`, `clock/ClockScreen.kt`, `weather/WeatherScreen.kt`, `music/MusicScreen.kt`, `settings/{SettingsScreen,ControlCenterScreen,SystemControls}.kt`, `theme/{ThemeEngine,ThemePreset}.kt`, `aqua/AquaCapsule.kt`, `app/build.gradle.kts`, `gradle/libs.versions.toml`; docs: `ARCHITECTURE.md`, `PHASE_{2,4,5,6}_COMPLETE.md`, `docs/audit/MASTER_BLOCKERS_REGISTER.md`. Compose artifacts (runtime/ui-unit/material3 1.7.4 AARs) inspected for API existence via javap/zip-scan.

**Changes made: none** (strict read-only; no edits, no commits, no stash).

**Tests executed: none** (mandate: findings only). API-existence verification done by static inspection of cached Compose AAR class files instead.

**Counts:** P0 ×4 (DS-01, DS-02, DS-03, APP-01) · P1 ×7 (DS-04, DS-07, DS-08, APP-02, APP-03, APP-04, APP-05, APP-09 → 8) · P2 ×9 · P3 ×10. (Exact: 4 P0, 8 P1, 9 P2, 10 P3 across 31 findings; DS-03 partially resolved mid-audit by Build Engineer.)

**Remaining issues / handoffs:**
- Build Engineer: DS-03 (percent), APP-02 (detectDragGestures), APP-09 (FilesRepository Intent), plus Auditor C's TEST-01 — these four independently fail `:app`/`:designsystem` compilation; DS-12 (themes.xml attrs) expected to surface at resource-link time once Kotlin compiles.
- App/platform engineer: APP-01 (unclickable launcher), DS-07/APP-03/APP-15 (theme wiring cluster), APP-04 (permission flow), APP-05 (delete confirmation + archived surface), APP-10/11/12, TEST-02 (factory).
- Coordinator decisions: prune/align the duplicate token families (DS-01/02) — canonical source should be `ColorDroidTokens`; decide XML palette fate (DS-12/DS-13); decide AquaCapsule integrate-or-descope (APP-06).

**Evidence summary:** direct file reads for all findings; WCAG ratios computed from token hex values (WCAG 2.1 relative-luminance formula); Compose API existence verified against the actual pinned AARs in the Gradle cache (`runtime-android 1.7.4`: `StaticProvidableCompositionLocal` confirmed public — OK; `ui-unit-android 1.7.4` and `1.11.4`: no `percent`; `material3-android 1.3.0`: no `DefaultElevations` — since fixed); grep sweeps for permission requests, `HapticFeedback`, `AutoMirrored`, `layoutDirection`, reduced-motion callers, `AquaCapsule`/`ThemeEngine`/`ThemeSettingsScreen` call sites; working-tree `git status` for concurrency context.

**Completion status:** COMPLETE — read-only audit finished; no code changes; report written to `C:\Users\AlbKe\AppData\Local\Temp\opencode\cos_audit_design_apps.md`.
