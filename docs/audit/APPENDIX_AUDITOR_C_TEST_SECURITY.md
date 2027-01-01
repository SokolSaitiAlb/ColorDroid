# ColorDroid — Auditor C: Test Infrastructure, Security & Dependencies

Program: Color OS Master Stabilization & RC
Date: 2027-01-01
Working directory: `C:\Users\AlbKe\orca\ColorDroid` (read-only audit)
Scope: AGENT 07 (test infra + plan) + AGENT 08 (security, dependencies, licenses, privacy, SBOM plan)
Version state audited: commit `026f5b9` plus in-flight working-tree edits from the build engineer (`gradle/libs.versions.toml`, `app/build.gradle.kts`, wrapper files read as current on disk).

Severity scale: P0 blocks RC / blocks other work, P1 must fix for RC, P2 should fix, P3 polish/record.

---

## PART 1 — TEST INFRASTRUCTURE AUDIT + IMPLEMENTATION PLAN (AGENT 07)

### 1.1 Inventory of existing tests — confirmed ZERO

| Check | Result | Evidence |
|---|---|---|
| `app/src/test/` | **Absent** | Directory does not exist (`Test-Path` = False); only `app/src/main/` exists under `app/src/` |
| `app/src/androidTest/` | **Absent** | Directory does not exist (`Test-Path` = False) |
| `:designsystem` tests | **Absent** | `designsystem/src/` contains only `main/` |
| JUnit/AndroidX-Test/Robolectric usage in any `.kt` | **None** | Grep for `@Test`, `org.junit`, `androidx.test`, `robolectric` (case-insensitive) across repo: 0 matches |
| Test dependencies declared in build files | **None** | `app/build.gradle.kts` lines 56–75 declare no `testImplementation`/`androidTestImplementation`; no `testFixtures` |
| `tests/` repo-root directory | Placeholder only | `tests/README.md` (5 lines) reserves the directory for future device-test reports; contains no tests |
| Test report location contract | `tests/README.md` requires device reports to name exact Pixel 8a build/kernel/GPU driver and redact PII — future device-test policy to honor |
| CI | No workflow files exist | `.github/workflows/` contains only `README.md`, which forbids green placeholder workflows until a real toolchain exists — test work must land before CI is added |

**Conclusion:** the project currently ships no automated verification of any kind. Every functional claim in `PHASE_1…8` reports is manually/visually asserted.

---

### 1.2 Catalog of unit-testable units

#### TEST-CAT-1 · `RoomWorkspaceRepository` — P0 priority
File: `app/src/main/java/com/colordroid/app/data/repository/RoomWorkspaceRepository.kt`

| Testable behavior | Lines | Notes |
|---|---|---|
| Bootstrap idempotency | 75–136 | Second call must not reseed: guarded by `bootstrapMutex` + `METADATA_BOOTSTRAP_COMPLETE` metadata key (`LauncherDatabase.kt:56`). Verify user layout preserved after first bootstrap. |
| Bootstrap seeding shape | 80–129 | `page-0`/`page-1` created; first 4 apps become dock items (`DOCK_SEED_COUNT = 4`); remaining apps distributed by `APPS_PER_PAGE = 8` with `cellX = index % 4`, `cellY = index / 4`. Deterministic — assertable. |
| Bootstrap runs in a transaction | 124–129 | `dao.replaceWorkspace` is `@Transaction` (`WorkspaceDao.kt:126–141`); assert partial state never observable on failure. |
| `moveItem` | 140–143 | Only updates `cellX/cellY` of the matched item; unknown id is a silent no-op (assertable). |
| `addAppToWorkspace` | 145–161 | Generates UUID id, `position = dao.getItems().count()`, `isDock = false`. |
| `removeItem` folder cascade | 163–173 | Removing the last item referencing a folder deletes the folder; removing a non-folder item leaves folders intact. Note: `item.folderId!!` at line 168 is safe here but flagged for a defensive rewrite. |
| `deleteFolder` cascade | 180–185 | Clears folder items, deletes folder, removes workspace items referencing it. |
| `renameFolder` | 175–178 | Unknown id silently no-ops. |
| `addAppToFolder` / `removeAppFromFolder` | 187–203 | Appends `FolderItemEntity` at `position = items.size`; removal does **not** cascade folder deletion here (unlike `removeItem`) — behavior to pin down in a test. |
| Entity→domain mapping | 207–227 | `WorkspaceItemType` mapping; unknown ordinal falls back to `APP` (else-branch at line 213 — edge case to lock in). |

Prereq: `LauncherDatabase.inMemory(context)` already exists (`LauncherDatabase.kt:66–70`) — built for exactly this test use.

#### TEST-CAT-2 · `DataStoreSettingsRepository` — P0 priority
File: `app/src/main/java/com/colordroid/app/data/repository/DataStoreSettingsRepository.kt`

| Testable behavior | Lines | Notes |
|---|---|---|
| Defaults when keys absent | 55–74 | `ColorDroidSettings()` defaults per field. |
| Invalid enum fallback | 59–61, 67–69 | Corrupted `theme_mode` / `icon_size` strings fall back to `SYSTEM` / `BALANCED` via `runCatching { valueOf }.getOrNull()`. |
| `gridColumns` whitelist | 64–66 | Only 4 or 5 accepted at read; write coerces to [4,5] (line 90). A persisted `7` is ignored on read. |
| `themePreset` NOT validated | 58 | **Gap:** any string is accepted at read and written verbatim (line 76–78); invalid preset ids flow into the theme engine. See SEC-04. |
| Round-trip setters | 76–105 | All 7 setters persist and re-read correctly. |

#### TEST-CAT-3 · `PackageManagerAppRepository` — P1 priority
File: `app/src/main/java/com/colordroid/app/data/repository/PackageManagerAppRepository.kt`

| Testable behavior | Lines | Notes |
|---|---|---|
| Self-exclusion | 85, 91 | Own package filtered out of results. |
| Category mapping | 193–209 | 14 `ApplicationInfo.CATEGORY_*` constants → label strings (`CATEGORY_AUDIO_VISUAL → "MEDIA"`); unknown → null. Pure function — unit-testable after minor refactor to a top-level function. |
| Uninstall guard | 141–150 | `isSystemApp == true` → returns false without starting any intent. |
| Launch intents | 124–139 | Explicit `setClassName` + `FLAG_ACTIVITY_NEW_TASK`; failure → false (`runCatching.getOrDefault`). |
| Sort order | 112–117 | `label.lowercase()` then `packageName`; `distinctBy { packageName }` dedupes multi-activity apps. |
| Receiver registration | 50–65 | See SEC-01. Robolectric can assert add/remove/replace broadcasts re-emit `packageChanges`. |
| Shortcut gating | 152–189 | API 25 gate, `hasShortcutHostPermission()` gate, empty on failure. Robolectric shadow of `LauncherApps` needed. |

#### TEST-CAT-4 · `LauncherRoleManager` — P1 priority
File: `app/src/main/java/com/colordroid/app/data/LauncherRoleManager.kt`

| Testable behavior | Lines | Notes |
|---|---|---|
| `isRoleAvailable` / `isRoleHeld` | 39–52 | API < Q → false; no `RoleManager` service → false. Robolectric `ShadowRoleManager`. |
| `createRequestIntent` | 59–64 | Null when role unavailable (contract: callers handle null). |
| `createSettingsFallbackIntent` | 70–73 | ACTION_MAIN + CATEGORY_HOME + NEW_TASK. |
| `RequestHomeRole` contract | 80–87 | `createIntent` falls back to settings intent when request intent is null; `parseResult` is `resultCode == RESULT_OK`. Pure — testable without Robolectric beyond the createIntent path. |

#### TEST-CAT-5 · `NoteDao` / `NotesRepository` — P1 priority
File: `app/src/main/java/com/colordroid/app/notes/NotesRepository.kt`

| Testable behavior | Lines | Notes |
|---|---|---|
| CRUD | 53–69, 96–107 | insert returns autogen id; `getNote` round-trip; `update` stamps `updatedAtMs = System.currentTimeMillis()` (102); delete removes row. |
| Ordering | 55–56 | `ORDER BY isPinned DESC, updatedAtMs DESC`. |
| Archive split | 89–94 | `notes` excludes archived; `archived` yields only archived. |
| Pin/archive | 109–113 | `setPinned`/`setArchived` route through `update` (timestamp refresh side effect to assert). |
| Search projection | — | **Missing**: no SQL search query exists; search is client-side `contains` filtering in `NotesScreen.kt:118–123`. Recommend adding `@Query` `WHERE title LIKE '%'||:q||'%' OR body LIKE ...` (plain SQL, no injection since Room binds params) and testing it. See TEST-05. |

#### TEST-CAT-6 · `GalleryRepository` query-builder logic — P2 priority
File: `app/src/main/java/com/colordroid/app/gallery/GalleryRepository.kt`

| Testable behavior | Lines | Notes |
|---|---|---|
| `groupByAlbum` | 58–59 | Null/absent `bucketDisplayName` groups under `"Unknown"`; grouping preserves order. Pure — directly unit-testable. |
| Collection URI selection | 62–66 | Images vs Videos `getContentUri(VOLUME_EXTERNAL)`. |
| Projection | 67–73 | 5 columns only — assert exact array to prevent accidental over-fetch. |
| Cursor mapping | 74–104 | Date-desc sort string; null `displayName` → `""`; `ContentUris.withAppendedId` URI correctness. Requires Robolectric `ShadowContentResolver` with a fake cursor. `queryMedia` is private — recommend extracting row-mapping into a `MediaItem`-building function taking the column indices for direct testing. |

#### TEST-CAT-7 · App-search filtering in `LauncherViewModel` — P0 priority
File: `app/src/main/java/com/colordroid/app/launcher/LauncherViewModel.kt`

| Testable behavior | Lines | Notes |
|---|---|---|
| Filter | 208–212 | Blank query → all apps; otherwise case-insensitive `label.contains`. **Bug-prone: reads `_searchQuery.value` inside the combine transform, so typing a query does not re-trigger the combine** — filtered list only refreshes when a workspace/package/settings flow emits. See TEST-04. |
| Overlay state machine | 49–64, 99–113 | Mutually exclusive overlays; `onHomeIntentReceived` collapses overlay or resets page 0. |
| `setPage` | 119–121 | Coerces to ≥ 0. |
| Folder overlay close on delete | 147–154 | Deleting the open folder closes its overlay. |
| UI state build | 190–221 | `copyResolving(app)` at 223–224 is a no-op returning `this` — resolution is dead code (TEST-04). |

#### TEST-CAT-8 · `AquaCapsule` state — P2 priority
File: `app/src/main/java/com/colordroid/app/aqua/AquaCapsule.kt`

| Testable behavior | Lines | Notes |
|---|---|---|
| Collapsed/expanded | 76–119 | `ActivityState` data class (62–65); collapsed shows title only, expanded shows subtitle; semantics `contentDescription = "Activity: ${state?.title}"`, `Role.Button` (88–91) — Compose UI-test assertable. |
| Null-state hiding | 78–79 | `AnimatedVisibility(visible = state != null)` — capsule disappears entirely. |
| Reduced motion | 127–133 | `ColorDroidMotionEngine.transitionDuration` returns 0 when `Accessibility.shouldReduceMotion()` — Robolectric/Compose test with a overridden accessibility flag. |

---

### 1.3 Blockers found that gate any test work (details in findings)

- **TEST-01 (P0):** `:app` does not compile as committed — `PackageManagerAppRepository` constructs `LauncherApp` with named arguments (`id`, `activityName`, `isInstalledApp`) that do not exist on the declared `LauncherApp` data class, and imports a non-existent extension `com.colordroid.app.launcher.asLauncherImageBitmap`. No test of any kind can run until this is fixed.
- **TEST-02 (P1):** `MainActivity` never installs a ViewModel factory; `LauncherRoot(viewModel = viewModel())` (LauncherRoot.kt:56) would attempt to instantiate the 3-constructor-parameter `LauncherViewModel` through the default factory and crash (or fail test). `LauncherDependencies` (LauncherRoot.kt:220–231) is dead code — unused by `MainActivity`.

---

### 1.4 Prioritized test implementation plan

#### Framework & versions (recommendation, verified against Maven Central / Google Maven metadata on 2027-01-01)

Test JVM stack (unit tests, Robolectric):

| Dependency | Recommended version | Latest stable verified | License | Notes |
|---|---|---|---|---|
| `junit:junit` | **4.13.2** | 4.13.2 | EPL-1.0 (see LIC-02) | Stable for a decade; JUnit5 optional later. |
| `org.robolectric:robolectric` | **4.18.1** | 4.18.1 (4.19-beta-1 pre-release) | Apache-2.0 (AOSP-derived `android-all` jars also Apache-2.0) | JDK 25 support: **UNVERIFIED** — validate against a JDK 17/21 Gradle toolchain first, then check 4.18.x release notes for JDK 25 sign-off before running on a JDK 25 daemon. |
| `org.jetbrains.kotlinx:kotlinx-coroutines-test` | **1.10.2** (pin to the project's coroutines version) | 1.11.0 stable (1.12.0-rc01 pre) | Apache-2.0 | Keep test artifact on the same version as `kotlinx-coroutines-android` to avoid BOM drift. |
| `com.google.truth:truth` | **1.4.5** | 1.4.5 | Apache-2.0 | Optional assertion library. |
| `app.cash.turbine:turbine` | **1.2.1** | 1.2.1 | Apache-2.0 | Flow testing for `observePages/observeItems/settings`. |
| `androidx.test:core` | **1.7.0** | 1.7.0 | Apache-2.0 | `ApplicationProvider`. |
| `androidx.room:room-testing` | **2.7.0** (match room version) | 2.8.5 | Apache-2.0 | Migration testing from schema v1. |
| `androidx.datastore:datastore-preferences` (already `implementation`) | 1.1.7 | 1.3.0 | Apache-2.0 | Unit-testable directly; no extra artifact needed. |

Instrumentation stack (androidTest — compile-only for RC; no device available):

| Dependency | Recommended version | Latest stable verified |
|---|---|---|
| `androidx.test.ext:junit` | 1.3.0 | 1.3.0 |
| `androidx.test:runner` | 1.7.0 | 1.7.0 |
| `androidx.test:rules` | 1.7.0 | 1.7.0 |
| `androidx.test.espresso:espresso-core` | 3.7.0 | 3.7.0 |
| `androidx.compose.ui:ui-test-junit4` (BOM-managed) | project BOM 2024.10.00 → 1.7.x (if BOM upgraded to 2026.12.00 → 1.13.1) | — |
| `androidx.compose.ui:ui-test-manifest` (BOM-managed, debugImplementation) | — | — |

Kotlin/AGP alignment notes (informational only — build engineer owns build files):
- `gradle.properties` (lines 3–9) says "JDK 17 toolchain; AGP 8.14 requires JDK 17" while `libs.versions.toml` pins `agp = 9.1.1` — the comment is stale; confirm which JDK the Gradle daemon uses because it decides the Robolectric compatibility story (JDK 25 vs 17/21).
- `org.gradle.jvmargs=-Xmx2048m` may need raising once Robolectric downloads `android-all` jars and runs a full suite.
- Room `exportSchema = true` is set on both databases but **no `room.schemaLocation` KSP argument is configured anywhere** (grep over all `.kts`: no match) — schemas are silently not exported, which blocks future migration tests (DEP-05).

#### Suite plan, exact files, and effort estimates

Order = priority. Effort assumes the blockers in TEST-01/TEST-02 are fixed first.

| # | Suite (file to create) | Priority | Effort | Covers |
|---|---|---|---|---|
| 1 | `app/src/test/java/com/colordroid/app/data/repository/RoomWorkspaceRepositoryTest.kt` | P0 | 2–3 d | Bootstrap idempotency, seeding shape, move/add/remove, folder cascade, mapping fallback, transaction semantics (Robolectric in-memory Room + `runTest` + Turbine) |
| 2 | `app/src/test/java/com/colordroid/app/data/repository/DataStoreSettingsRepositoryTest.kt` | P0 | 1 d | Defaults, invalid enum/grid fallbacks, round-trip setters, themePreset gap (expected-fail test documenting SEC-04) |
| 3 | `app/src/test/java/com/colordroid/app/launcher/LauncherViewModelTest.kt` | P0 | 1.5–2 d | Overlay state machine, search filtering (expected-fail on live-update bug, TEST-04), setPage coercion, folder-delete overlay close. Needs fake `AppRepository`/`WorkspaceRepository`/`SettingsRepository` in `app/src/test/java/com/colordroid/app/testing/FakeRepositories.kt` |
| 4 | `app/src/test/java/com/colordroid/app/data/repository/PackageManagerAppRepositoryTest.kt` | P1 | 2 d | Self-exclusion, sorting, category mapping, uninstall guard, launch intents, receiver flow via Robolectric shadows |
| 5 | `app/src/test/java/com/colordroid/app/data/LauncherRoleManagerTest.kt` | P1 | 0.5–1 d | Role availability/held/fallback intents, `RequestHomeRole` contract |
| 6 | `app/src/test/java/com/colordroid/app/notes/NotesRepositoryTest.kt` | P1 | 1 d | NoteDao CRUD, pin/archive, ordering, archive split, (new) SQL search projection |
| 7 | `app/src/test/java/com/colordroid/app/gallery/GalleryRepositoryTest.kt` | P2 | 1 d | groupByAlbum, projection, cursor mapping via ShadowContentResolver (needs the small `queryMedia` extraction refactor) |
| 8 | `app/src/test/java/com/colordroid/app/files/FilesRepositoryTest.kt` | P2 | 0.5–1 d | `buildOpenIntent`/`buildShareIntent` flags, directory short-circuit, SAF listing via shadow (storageOverview is device-bound; skip on JVM) |
| 9 | `app/src/test/java/com/colordroid/app/aqua/ActivityStateTest.kt` (+ Compose UI test for expand/collapse & semantics) | P2 | 0.5–1 d | AquaCapsule state & accessibility semantics, reduced-motion duration |
| 10 | `app/src/test/java/com/colordroid/app/launcher/HomeScreenComposeTest.kt` (Robolectric + `createComposeRule`) | P2 | 2 d | Compose UI baseline: renders page/dock/app labels, drawer/search semantics, token-driven colors |
| 11 | `app/src/androidTest/java/com/colordroid/app/MainActivityInstrumentedTest.kt` | P1 (compile-only) | 0.5 d | Instrumentation baseline that compiles but is not run (no device): MainActivity launches, `LauncherRoleManager` integration smoke |

Supporting (non-test) artifacts, owner = build engineer (I only specify requirements):
- `app/build.gradle.kts`: `testOptions { unitTests { isIncludeAndroidResources = true } }` (required for Robolectric), `testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"`, room schemaLocation KSP arg, and the dependency block above.
- Test data: none needed beyond fakes; Room seeding uses real entities.

**Total estimate:** ~13–16 working days to reach the RC target: 5 P0 suites green (≈6 d), P1 suites green (≈4 d), P2 suites (≈4.5 d), instrumentation compile-only (0.5 d). A "first signal" milestone (suites 1–3) is reachable in ≈6 days.

#### DataStore test coroutine-scope pattern (required by task)

`preferencesDataStore` delegates cannot be used in tests (singleton per process). Pattern:

```kotlin
@Test
fun invalidGridColumnsFallsBackToDefault() = runTest {
    val testScope = backgroundScope // or a dedicated CoroutineScope(SupervisorJob() + testDispatcher)
    val store = PreferenceDataStoreFactory.create(
        scope = CoroutineScope(Dispatchers.IO.limitedParallelism(1) + SupervisorJob()),
        produceFile = { File(tempDir, "colordroid_settings.preferences_pb") },
        corruptionExceptionMapper = null, // default; assert fallback behavior not crash
    )
    val repo = DataStoreSettingsRepository-under-test built against `store`
    // seed invalid value, then assert repo.settings.first().gridColumns == default
}
```

Rules: one file per test (unique temp dir), `cancel` the store scope in `@After`, never share the DataStore instance across tests, and drive all reads with `runTest` + `first()`/Turbine. The repository currently hard-binds `Context.colorDroidSettingsDataStore` (line 37, private extension) — a test seam (constructor-injected `DataStore<Preferences>`) is required; recommend the refactor as part of suite 2.

---

## PART 2 — SECURITY & DEPENDENCY AUDIT (AGENT 08)

### 2.1 Manifest review

| Check | Result | Evidence |
|---|---|---|
| `<uses-permission>` entries | **Zero — verified** | `AndroidManifest.xml` lines 1–35 contain no permissions; comment block (26–33) documents the intentional omission (no INTERNET, no runtime grants, no OPPO/signature permissions, no Shizuku) |
| Exported `MainActivity` | Required, justified | `AndroidManifest.xml:11–23` — `exported="true"`, `launchMode="singleTask"`, intent filter `MAIN` + `LAUNCHER` + `HOME` + `DEFAULT`. An app claiming the HOME role must be exported to receive the system home intent; no implicit/pending intents flow in, and `onNewIntent` reads nothing from the intent (see TEST-03 for the dead handler). Correct and minimal. |
| Receivers / providers / services declared | **None — verified** | Manifest contains exactly one `<activity>` and no other components |
| Backup policy | `android:allowBackup="false"` at line 5 — verified | Disables auto-backup and legacy adb backup. Gap: no `android:dataExtractionRules` (SEC-06, P3). |
| `android:enabled` on the activity | `enabled="true"` (line 13) — harmless redundancy | — |
| `networkSecurityConfig` | Not needed | No INTERNET permission, no network code |

### 2.2 Source security scan

**Secrets / tokens / API keys — none.** Repo-wide grep for `api key|token|secret|password` matches only license-header URLs and comments. No hardcoded credentials, no `.properties` with keys in-tree, no signing config committed (`app/build.gradle.kts:46–47` explicitly keeps signing local/non-committed). The `gradle/wrapper/gradle-wrapper.jar` is a newly added untracked binary (build engineer) — recommend Gradle wrapper-validation in CI before it is committed (DEP-06).

**Logging of sensitive data — none.** No `android.util.Log`, `println`, or `printStackTrace` calls exist anywhere (grep: 0 matches). Failure paths currently under-report rather than leak.

**WebView — absent.** No `WebView`/`WebViewClient`/`JS bridge` anywhere. No remote content is rendered.

**`runCatching` / catch-site inventory (21 sites)** — none hide security failures, but several hide *all* failures, which complicates RC debugging:

| ID | File:line | What it swallows | Hides real failure? | Verdict |
|---|---|---|---|---|
| SEC-C1 | `PackageManagerAppRepository.kt:81–83` | Any PM query exception → `emptyList()` | Partially: a persistent SecurityException (missing QUERY_ALL_PACKAGES-style filter failure) is indistinguishable from "no apps" | P3: log once via debug-only path; also note the catch is at query scope, so one bad query empties the launcher |
| SEC-C2 | `PackageManagerAppRepository.kt:94–98` | Label-load failure → falls back to `packageName` | No — safe fallback | OK |
| SEC-C3 | `PackageManagerAppRepository.kt:124–131` (`launchApp`) | Any `startActivity` failure → false | Returns false to caller (ignored by ViewModel, line 125–127) | P3: propagate failure into UI state (test in suite 4) |
| SEC-C4 | `PackageManagerAppRepository.kt:133–139` (`openAppDetails`) | Same pattern | Same | OK |
| SEC-C5 | `PackageManagerAppRepository.kt:141–150` (`requestUninstall`) | Same; **guard: system apps return false before this** | Guard is correct | OK |
| SEC-C6 | `PackageManagerAppRepository.kt:158–171` (shortcuts) | Shortcut query failure → empty list | Acceptable; shortcut host permission already gated | OK |
| SEC-C7 | `PackageManagerAppRepository.kt:179–188` (`launchShortcut`) | Same | OK | OK |
| SEC-C8 | `DataStoreSettingsRepository.kt:60`, `:68` | `valueOf` IllegalArgumentException → default | Intentional corruption-fallback — this is the designed behavior | OK (unit-test it) |
| SEC-C9 | `GalleryRepository.kt:74–104` | Any MediaStore query error → empty list | Same "silent empty" as C1 | P3 |
| SEC-C10 | `NotesScreen.kt:240–246` | **Save-note failure swallowed; dialog closes as if saved** | Yes — data loss invisible to user | **P2: surface failure to user (this also makes suite 6's repository tests the right place to catch it)** |
| SEC-C11 | `FilesScreen.kt:187` | `startActivity` failure for open intent | Minor UX | P3 |
| SEC-C12 | `GalleryScreen.kt:204–210` | Viewer launch failure | Minor | P3 |
| SEC-C13 | `MusicScreen.kt:132–168` | Audio query error → empty list | Same as C9 | P3 |
| SEC-C14 | `MusicScreen.kt:182–188` | Playback intent failure | Minor | P3 |
| SEC-C15 | `FilesRepository.kt:53–88` (`listChildren`) | SAF query failure → empty list | "Silent empty" for a consented tree — misleading | P3 |
| SEC-C16 | `FilesRepository.kt:91–100` (`storageOverview`) | `StatFs` failure → zeros | Acceptable; uses deprecated `getExternalStorageDirectory` (P3 cleanup) | P3 |
| SEC-C17 | `SystemControls.kt:59–65, 68–74, 79–88, 106–111` | Settings-panel/flashlight failures → false | Returns false; UI can show honest unavailability | OK |

**File path handling / traversal surface in `FilesRepository`** — low risk (SEC-05, P3):
- All access is through SAF document-tree URIs granted by the user (`FilesRepository.kt:24–32`); no code concatenates user-controlled paths onto filesystem paths. `listChildren` builds children URIs strictly from `DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, DocumentsContract.getDocumentId(treeUri))` (lines 54–57) — the traversal surface is bounded to the granted tree, and the provider enforces that.
- `buildOpenIntent` (103–110) grants only `FLAG_GRANT_READ_URI_PERMISSION` on a SAF document URI — correct; no `FLAG_GRANT_WRITE` or `MANAGE_EXTERNAL_STORAGE`.
- `buildShareIntent` (113–120) sets the grant flag on the **inner** intent but not on the `Chooser` intent; some resolvers lose the grant this way — recommend adding the flag to the chooser intent too (P3).
- Sub-directory browsing is not implemented (`FilesScreen.kt:182–184`), so no deeper traversal surface exists yet.

**Intent flags** — all `startActivity` calls originate from an application context and consistently add `FLAG_ACTIVITY_NEW_TASK` (`PackageManagerAppRepository.kt:128, 136, 146`; `SystemControls.kt:62, 71, 108`; fallback intent `LauncherRoleManager.kt:73`; gallery/music viewers `GalleryScreen.kt:208`, `MusicScreen.kt:186`). No implicit-to-explicit escalation, no `FLAG_GRANT_*` on internal components, no `createChooser` without flags except SEC-05's note.

**URI permission grants** — only outbound read grants on content URIs owned by other apps (`FilesRepository.kt:109, 118`; `GalleryScreen.kt:208`; `MusicScreen.kt:186`). No inbound grant handling, no `grantUriPermission` calls. Correct for the feature set.

**Receiver registration API and export flags** — see SEC-01 (below): `context.registerReceiver(packageChangeReceiver, filter)` at `PackageManagerAppRepository.kt:63` registers **without** `RECEIVER_EXPORTED`/`RECEIVER_NOT_EXPORTED`. All four actions (`ACTION_PACKAGE_ADDED/REMOVED/CHANGED/REPLACED`, lines 58–61) are protected system broadcasts that only the system can send, so the Android 14 "must specify export state" rule is believed to exempt this registration (**UNVERIFIED** against the exact framework exemption list) — but the flag should be made explicit on API 33+ regardless, and `registerReceiver` on `Context` (not `applicationContext`) risks leaking the receiver if a non-application context is ever supplied (currently always application-scoped via `LauncherDependencies.buildViewModel(context)` — verify callers pass app context).

### 2.3 Dependency audit (read-only snapshot; build engineer's edits included as-found)

Declared versions (`gradle/libs.versions.toml`, read 2027-01-01) vs latest stable (verified today against Google Maven / Maven Central metadata):

| Dependency (artifact) | Pinned | Latest stable verified | Δ | License | CVE posture (static) |
|---|---|---|---|---|---|
| `androidx.compose:compose-bom` | 2024.10.00 | **2026.12.00** | >2 years behind | Apache-2.0 | No known CVEs for Compose artifacts historically; staleness itself is the risk (misses 2 years of security/hardening fixes — treat as DEP-01 P2) |
| `androidx.activity:activity-compose` | 1.10.1 | **1.13.1** | 3 minors behind | Apache-2.0 | None known |
| `androidx.lifecycle:*` | 2.8.7 | **2.11.1** | 3 minors behind | Apache-2.0 | None known |
| `com.android.tools:desugar_jdk_libs` | 2.0.4 | **2.1.5** | minor behind | Apache-2.0 | None known |
| `androidx.room:room-*` | 2.7.0 | **2.8.5** | 1 minor behind | Apache-2.0 | None known |
| `androidx.datastore:datastore-preferences` | 1.1.7 | **1.3.0** | 2 minors behind | Apache-2.0 | None known |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | 1.10.2 | **1.11.0** (1.12.0-rc01 pre) | 1 minor behind | Apache-2.0 | None known |
| AGP `com.android.application` (plugin) | 9.1.1 | (verify against Google's releases page at upgrade time) | — | Apache-2.0 | None known |
| Kotlin (plugin) | 2.2.10 | — | — | Apache-2.0 | None known |
| KSP plugin | 2.3.6 | — | — | Apache-2.0 | None known |

Implied transitive dependencies (from BOM/pinned artifacts, to be confirmed by the SBOM at generation time — do not treat as exhaustive):
- Compose BOM 2024.10.00 expands to: `ui`, `ui-graphics`, `ui-text`, `ui-unit`, `ui-geometry`, `foundation`, `foundation-layout`, `animation`, `animation-core`, `runtime`, `runtime-saveable`, `material3` (1.3.x), `material-icons-core`, `ui-tooling-preview` — plus `kotlin-stdlib`, `okio` (Square; Apache-2.0), `androidx.annotation`, `androidx.collection`, `androidx.customview`, `androidx.core` — all Apache-2.0 family.
- Room 2.7.0 → `androidx.sqlite:sqlite-framework`, `room-common`, `room-ktx`, `androidx.collection`, KSP-generated code.
- DataStore 1.1.7 → `datastore-core-okio`/`datastore-core`, `datastore-preferences-core`, `kotlinx-collections-immutable? (no — androidx.collection)`, `okio`.
- Coroutines-android → coroutines-core.
- Activity-compose → activity, activity-ktx, core-ktx (1.15/1.16-era at those pins), savedstate.
- Desugaring → runtime-only core library backport.
- Gradle wrapper: new untracked `gradle-wrapper.jar` (see DEP-06).

**Findings:**
- **DEP-01 (P2): Compose BOM 2024.10.00 is >2 years stale** (latest verified 2026.12.00). Upgrade should be its own RC task with UI regression passes; also unblocks `ui-test-junit4` 1.13.x for Compose tests.
- **DEP-02 (P3):** Room 2.7.0 vs 2.8.5; DataStore 1.1.7 vs 1.3.0; activity 1.10.1 vs 1.13.1; lifecycle 2.8.7 vs 2.11.1; desugar 2.0.4 vs 2.1.5; coroutines 1.10.2 vs 1.11.0 — batch upgrade, run suites 1–3 + 6 as the regression gate.
- **DEP-03 (P3):** Test-stack dependencies (Section 1.4) are not yet declared anywhere.
- **DEP-04 (P3):** No dependency-verification (`gradle/verification-metadata.xml`) — with zero tests and no CI there is no checksum pinning; recommend enabling Gradle dependency verification when CI lands.
- **DEP-05 (P2):** `exportSchema = true` on both Room databases but no `room.schemaLocation` KSP argument configured → schemas are not exported, breaking future migration testing and schema review (auditor note: likely a KSP warning today, silent loss of the audit trail).
- **DEP-06 (P2):** Untracked `gradle/wrapper/gradle-wrapper.jar` added in the working tree; CI must run `gradle/actions/wrapper-validation` before it is committed (supply-chain control).
- CVE posture statement: I can verify only that the pinned artifacts are mainstream Apache-2.0 AndroidX/JetBrains releases with no widely known CVE identifiers attributed to them as of this audit; no vulnerability database lookup was performed (no network access to CVE sources from this sandbox), and **no CVE numbers are asserted**. The CycloneDX SBOM + `dependency-review` plan below is the durable mechanism for this.

### 2.4 License audit

| Dependency | License | Compatible with Apache-2.0 project? |
|---|---|---|
| Compose BOM + all Compose artifacts, activity, lifecycle, Room, DataStore, coroutines, desugar, AGP, Kotlin, KSP, core-ktx, sqlite | Apache-2.0 | Yes |
| `okio` (transitive via Compose/DataStore) | Apache-2.0 | Yes |
| Robolectric (`org.robolectric:*`, including AOSP-derived `android-all` jars) | Apache-2.0 (AOSP portions Apache-2.0) | Yes (test-scope only, never shipped) |
| **JUnit 4** | **EPL-1.0** | Yes as a **test-scope** dependency: JUnit is linked at test execution time only and is not redistributed inside the APK; EPL-1.0 obligations do not transfer to ColorDroid distribution. Record it in `THIRD_PARTY.md` when added (LIC-02, P3). |
| Truth, Turbine | Apache-2.0 | Yes |
| Espresso, AndroidX test | Apache-2.0 | Yes |
| GPL/LGPL transitives | None identified in the declared set; Robolectric's native sqlite bundling historically draws from sqlite (public domain) and platform libraries (Apache-2.0) — **UNVERIFIED at jar level**; confirm via SBOM at generation time (LIC-03, P3) |

- **LIC-01 (P3, process):** `THIRD_PARTY.md` (lines 3–5, 29–44) mandates recording every dependency's upstream URL, SHA, license path under `licenses/`, etc. before importing. Once test deps and the SBOM land, `licenses/` and `THIRD_PARTY.md` must be populated to satisfy the project's own import checklist.
- No code has been copied from the AGPL-3.0 Droidmony reference or any other listed research source (grep confirms no Droidmony/Shizuku imports; `THIRD_PARTY.md:11–18` records them as reference-only).

### 2.5 Privacy

| Check | Result | Evidence |
|---|---|---|
| Data collection / analytics / telemetry | **None — verified** | No analytics/crash-reporting dependency in the catalog; no network stack; no INTERNET permission (2.1); no remote endpoints in code |
| Local-only claim | **Holds** | Weather screen explicitly refuses to fabricate data and documents that INTERNET is not declared (`WeatherScreen.kt:51–61`) |
| DataStore contents sensitivity | Low | Only UI preferences: theme/mode/booleans/grid/icon size (`DataStoreSettingsRepository.kt:45–53`) |
| Room contents sensitivity | Moderate (user content) | Workspace layout + **note bodies/titles** (`NoteEntity`, `NotesRepository.kt:43–51`) are personal user content stored unencrypted at `/data/data/.../colordroid_notes.db`; acceptable for local-only, but see backup exclusions |
| Backup | `allowBackup="false"` covers legacy adb backup and auto-backup | Gap: add `android:dataExtractionRules` (SEC-06) so cloud-backup/device-to-device-migration behavior is explicit even if `allowBackup` is ever revisited |
| Media/file access | Consent-based only | MediaStore queries + SAF trees + photo-picker preference (`GalleryRepository.kt:25–33`, `FilesRepository.kt:24–32`); no location, no contacts |
| **PRIV-01 (P3):** exported `MainActivity` receives arbitrary `Intent` extras | Accepted: `onNewIntent` ignores the intent entirely (MainActivity.kt:45–49) | No data read → no leakage; keep it that way when wiring TEST-03's fix |

### 2.6 SBOM plan (recommendation; nothing executed)

- **Plugin:** `org.cyclonedx:cyclonedx-gradle-plugin` version **3.6.1** (latest on Gradle Plugin Portal, verified 2027-01-01; org.cyclonedx, Apache-2.0). Apply to the root project with `plugins { id("org.cyclonedx.bom") version "3.6.1" apply false }` and `apply(plugin = "org.cyclonedx.bom")` per module (or `apply false` + per-module `alias` once cataloged).
- **Task:** `gradlew :app:cyclonedxBom` (default task; produces CycloneDX JSON + XML with component hashes, licenses, and dependency graph; `schemaVersion` 1.6).
- **CI integration (for the coordinator's workflow step):** after the build job, run `./gradlew :app:cyclonedxBom`, copy `app/build/reports/cyclonedx-bom.json` (exact default filename to confirm at first run) to `docs/security/SBOM.json`, and commit it as a build artifact (not source). Create the missing `docs/security/` directory at the same time (it does not exist today — verified).
- **Companion controls:** `gradle/actions/wrapper-validation` (DEP-06), GitHub `actions/dependency-review` on PRs diffing against the SBOM, and optional `gradle/verify-dependency-verification` task once `verification-metadata.xml` (DEP-04) exists.
- Refresh cadence: regenerate SBOM on every dependency bump (DEP-02) and at each RC tag.

---

## FINDINGS REGISTER

| ID | Severity | File : line | Finding | Recommended correction | Verification criteria |
|---|---|---|---|---|---|
| **TEST-01** | **P0** | `app/.../data/repository/PackageManagerAppRepository.kt:29, 92–109` vs `app/.../launcher/LauncherApp.kt:39–46` | Source does not compile: repository constructs `LauncherApp(id=, label=, packageName=, activityName=, icon=, category=, isSystemApp=, isInstalledApp=)` but the only `LauncherApp` declaration has `(label, packageName, componentName, icon, category, isSystemApp)`; import `com.colordroid.app.launcher.asLauncherImageBitmap` is not defined anywhere | Align the two: either extend `LauncherApp` with `id/activityName/isInstalledApp` and add the `Drawable.asLauncherImageBitmap(size)` extension, or port the repository to the existing model. Owner: build engineer/app team | `gradlew :app:compileDebugKotlin` succeeds (I did not run builds) |
| **TEST-02** | **P1** | `app/.../launcher/LauncherRoot.kt:56, 220–231`; `MainActivity.kt:38–43` | No ViewModel factory: default `viewModel()` cannot construct the 3-parameter `LauncherViewModel`; `LauncherDependencies` is dead code → runtime crash on launch and no test entry point | Install a `ViewModelProvider.Factory` (via `viewModelFactory`/`CreationExtras`) in `MainActivity` that wires `LauncherDependencies`; makes the app testable end-to-end | `MainActivityInstrumentedTest` (compile) + first Compose UI test can obtain the ViewModel |
| **TEST-03** | **P1** | `MainActivity.kt:45–49` | `onNewIntent` does nothing: the "Home intent collapses overlay" behavior is only a comment; `onHomeIntentReceived` is unreachable from the OS path | Route the intent to the ViewModel (e.g. store the ViewModel and call `onHomeIntentReceived()`), then unit-test both branches | ViewModel test asserting overlay collapse + page reset; manual home-button test |
| **TEST-04** | **P2** | `LauncherViewModel.kt:208–212, 223–224` | Search filter reads `_searchQuery.value` inside the combine transform, so typing does not refresh `filteredApps` until an unrelated flow emits; `copyResolving(app)` is a no-op (dead code) | Add `_searchQuery` to the `combine`; implement or delete `copyResolving` | Suite 3 test: `setSearchQuery("mus")` → `uiState.filteredApps` updates without other emissions |
| **TEST-05** | **P2** | `NotesRepository.kt:53–69`; `NotesScreen.kt:118–123` | Note search is client-side filtering; no SQL projection exists (task-expected "search projection" absent); note-save failure swallowed at UI (SEC-C10) | Add a `@Query` LIKE search bound with parameters; assert in suite 6; surface save failures | Suite 6 tests; DB never scans whole table for large corpora |
| **TEST-06** | **P2** | `RoomWorkspaceRepository.kt:163–173 vs 187–203` | Inconsistent folder-cascade semantics: `removeItem` deletes an emptied folder, `removeAppFromFolder` never does — folders can linger empty depending on removal path | Decide and document the contract; add regression tests for both paths | Suites 1/3 cover both removal paths with matching expectations |
| **SEC-01** | **P2** | `PackageManagerAppRepository.kt:56–65` | Receiver registered without `RECEIVER_EXPORTED`/`RECEIVER_NOT_EXPORTED` on API 33+; exemption for protected system broadcasts (all four actions are protected) is **UNVERIFIED** against the exact framework rule | Use `ContextCompat.registerReceiver(..., RECEIVER_NOT_EXPORTED)` on 33+, plain on older; assert delivery in suite 4 | Robolectric test: broadcast → `packageChanges` emission; no SecurityException on all API levels |
| **SEC-02** | **P3** | 21 sites (table 2.2) | Broad `runCatching` swallowing, notably SEC-C1/C9/C13 (silent empty lists) and SEC-C10 (silent note-save loss) | Debug-only logging + user-visible failure for C10; return types already exist elsewhere | Suites 4/6 include failure-path assertions |
| **SEC-03** | **P3** | `MainActivity` manifest entry; `MainActivity.kt` | Exported launcher activity is required and correctly minimal (HOME/DEFAULT filter, singleTask); intent extras ignored | None (justification recorded) | Manifest lint: exported component with clean filter |
| **SEC-04** | **P3** | `DataStoreSettingsRepository.kt:58, 76–78` | `themePreset` not validated on read or write (unlike themeMode/iconSize/gridColumns) | Validate against known preset ids at read time with default fallback | Suite 2 expected-fail test turned green after fix |
| **SEC-05** | **P3** | `FilesRepository.kt:113–120` | Share intent grant flag only on inner intent; deprecated `Environment.getExternalStorageDirectory` (line 92); no traversal surface (SAF-bounded) | Add grant flag to chooser intent; use `StorageManager`/`Context.getExternalFilesDirs` for volumes | Suite 8 intent assertions |
| **SEC-06** | **P3** | `AndroidManifest.xml:5` | `allowBackup="false"` set, but no `dataExtractionRules` | Add rules that keep backups disabled explicitly for cloud/device-transfer | Manifest lint + PRIV verification |
| **DEP-01** | **P2** | `gradle/libs.versions.toml:13` | Compose BOM 2024.10.00 vs latest 2026.12.00 (>2 y stale) | Bump in a dedicated RC pass with UI regression (needs TEST suites first) | SBOM regenerated; suites 9–10 pass |
| **DEP-02** | **P3** | `gradle/libs.versions.toml:16–23` | Room/DataStore/activity/lifecycle/coroutines/desugar 1–3 minors behind latest stable (exact deltas in 2.3) | Batch upgrade gated on suites 1–3 and 6 | `gradlew test` green post-upgrade |
| **DEP-03** | **P3** | `app/build.gradle.kts:56–75` | No test dependencies declared | Add the stack from 1.4 (owner: build engineer) | `gradlew :app:testDebugUnitTest` exists and runs |
| **DEP-04** | **P3** | repo root | No `gradle/verification-metadata.xml` | Enable dependency verification with CI | `gradlew --verify-metadata`? (task: `gradlew verifyDependencyVerification` semantics — confirm at enablement) |
| **DEP-05** | **P2** | `LauncherDatabase.kt:46–47`; `NotesRepository.kt:71`; no `room.schemaLocation` in any `.kts` | `exportSchema = true` but schema location not configured → schemas not exported, migration testing impossible | Configure KSP arg `room.schemaLocation` = `app/schemas` (and `notes` schemas path), commit generated JSON | `app/schemas/` populated after next KSP run |
| **DEP-06** | **P2** | `gradle/wrapper/gradle-wrapper.jar` (untracked, new) | Wrapper binary added without validation gate | CI: `gradle/actions/wrapper-validation` before merge; commit the validated jar | Workflow step present (coordinator) |
| **LIC-01** | **P3** | `THIRD_PARTY.md` | Project's own import checklist (URL, SHA, license text under `licenses/`) not yet executed for the AndroidX stack or upcoming test deps | Populate `licenses/` + `THIRD_PARTY.md` rows when deps are declared | Checklist rows complete |
| **LIC-02** | **P3** | test stack (Section 1.4) | JUnit 4 is EPL-1.0 — fine as test-scope-only; must never appear as an APK dependency | Keep `testImplementation` scope only; record in THIRD_PARTY.md | SBOM shows junit4 with scope `test` only |
| **LIC-03** | **P3** | Robolectric `android-all` / native sqlite bundling | AOSP-derived artifacts Apache-2.0; jar-level license review UNVERIFIED | Confirm licenses via generated SBOM at first CI run | SBOM license fields reviewed |
| **PRIV-01** | **P3** | whole app | Local-only claim verified: zero permissions, no analytics/network deps, no logging of user data, consent-based media/file access; note bodies stored unencrypted locally (acceptable for local-only) | Keep; add `dataExtractionRules` (SEC-06) | PRIV checklist re-run at RC |

---

## Report footer

**Files inspected** (read-only): `app/src/main/AndroidManifest.xml`; `app/build.gradle.kts`; `designsystem/build.gradle.kts`; `gradle/libs.versions.toml`; `gradle.properties`; `settings.gradle.kts`; `app/src/main/java/com/colordroid/app/` — `MainActivity.kt`, `data/LauncherDatabase.kt`, `data/LauncherRoleManager.kt`, `data/dao/WorkspaceDao.kt`, `data/entity/*` (5 entities), `data/repository/AppRepository.kt`, `RoomWorkspaceRepository.kt`, `DataStoreSettingsRepository.kt`, `PackageManagerAppRepository.kt`, `launcher/LauncherViewModel.kt`, `LauncherRoot.kt`, `LauncherApp.kt`, `WorkspaceModels.kt`, `aqua/AquaCapsule.kt`, `notes/NotesRepository.kt`, `gallery/GalleryRepository.kt`, `files/FilesRepository.kt`, `settings/SystemControls.kt`, `weather/WeatherScreen.kt` (excerpt), `music/MusicScreen.kt` (excerpt), `gallery/GalleryScreen.kt` (excerpt), `files/FilesScreen.kt` (excerpt), `notes/NotesScreen.kt` (excerpt); `tests/README.md`; `.github/workflows/README.md`; `THIRD_PARTY.md`; `LICENSE`; plus repo-wide greps for tests, logging, secrets, WebView, runCatching, and `room.schemaLocation`. Dependency-version ground truth fetched live from Google Maven and Maven Central/Gradle Plugin Portal metadata (2027-01-01).

**Changes made:** none (strict read-only; no file in the repo was modified, created, or deleted; no gradle or CI files touched).

**Tests executed:** none (no builds, no test runs — per task constraints and per TEST-01 the module would not compile anyway).

**Remaining issues:** everything in the findings register; the P0/P1 set is TEST-01 (source doesn't compile — blocks all test work), TEST-02 (no ViewModel factory), TEST-03 (dead home-intent handler), plus build-engineer-owned DEP-05/DEP-06 and the >2-year Compose BOM gap (DEP-01). Web search was unavailable in this sandbox (billing error 402), so CVE database lookups were not possible — CVE posture is asserted only as "no widely known CVEs, none fabricated"; the SBOM + dependency-review plan is the durable mechanism.

**Evidence summary:** zero-test inventory proven by directory absence + zero grep matches; 21 catch-sites enumerated with verdicts; manifest claims (zero permissions, no extra components, allowBackup=false) verified line-by-line; every pinned dependency compared against live repository metadata with exact latest-stable versions; LauncherApp/LauncherViewModel/Main Activity inconsistencies quoted at exact lines; version catalog test-stack recommendation verified against live artifact metadata.

**Completion status:** ✅ COMPLETE (Parts 1 and 2 both delivered; report written to `C:\Users\AlbKe\AppData\Local\Temp\opencode\cos_audit_test_security.md`).
