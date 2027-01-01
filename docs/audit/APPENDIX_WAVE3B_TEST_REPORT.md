# Wave 3b — Remaining test suites (4–8, 9–11) report

Repo: `C:\Users\AlbKe\orca\ColorDroid` · branch `main` · nothing staged or committed.

## Verification gates (exact final outputs)

- `.\gradlew.bat :app:testDebugUnitTest` → `BUILD SUCCESSFUL` — **101 tests, 101 passed, 0 failed, 0 skipped** (verified from the 10 XML reports in `app/build/test-results/testDebugUnitTest/`).
- `.\gradlew.bat :app:compileDebugAndroidTestKotlin` → `BUILD SUCCESSFUL` (suite 11 compiles; **NOT executed** — no device, Phase 0.6 BLOCKED as registered).
- `.\gradlew.bat :app:assembleDebug` → `BUILD SUCCESSFUL`.
- JAVA_HOME = Android Studio JBR (OpenJDK 25.0.4.1); Robolectric 4.18.1 on JDK 25 remains green across all suites.

## Per-suite results

| # | Suite (file, all under `app/src/test/java/com/colordroid/app/…`) | Priority | Tests | Status |
|---|---|---|---|---|
| 4 | `data/repository/PackageManagerAppRepositoryTest.kt` | P1 | 17 | PASS — self-exclusion, dedupe/distinctBy, case-insensitive sort, label fallback (platform falls back to the activity name), system-app marking, all 9 public CATEGORY_* mappings, unknown→null + UNDEFINED==GAME alias pinned, launch/details/uninstall intent shapes, startActivity-throwing context → false (no crash), package broadcast → packageChanges emission, shortcut gating (API<25 empty via `@Config(sdk=[24])`, no-host-permission empty, launchShortcut false) |
| 5 | `data/LauncherRoleManagerTest.kt` | P1 | 14 | PASS — ShadowRoleManager: below-Q (sdk 28) all-false/null; Q+ available/held transitions; `createRequestIntent` null when unavailable, system role-request intent (role-name extra via guarded @hide literal `android.intent.extra.ROLE_NAME` per the Wave 2a decision) when available; `createSettingsFallbackIntent` = ACTION_HOME_SETTINGS + NEW_TASK; `RequestHomeRole.createIntent` fallback path (HOME_SETTINGS, never a competing launcher) and RESULT_OK/RESULT_CANCELED parse semantics |
| 6 | `notes/NotesRepositoryTest.kt` | P1 | 11 | PASS — CRUD, ordering (pinned DESC, updatedAt DESC with pinned timestamps), empty-db, archive split flows both directions, archived-pinned never leaks into active flow, pin/archive timestamp refresh, save-failure after `db.close()` propagates to the caller (asserted error state, not a crash) — the APP-05/N-4 surfacing contract |
| 7 | `gallery/GalleryRepositoryTest.kt` | P2 | 7 | PASS — projection seam exactness (5 columns only, no location/exif), row mapping via fake provider cursor, uri construction (images + video collections), null-bucket → null (and `groupByAlbum` null → "Unknown"), album grouping, no-cursor → empty list not crash |
| 8 | `files/FilesRepositoryTest.kt` | P2 | 5 | PASS — `buildOpenIntent` (directory → null; file → ACTION_VIEW + type + FLAG_GRANT_READ), `buildShareIntent` (chooser around SEND; grant on inner intent; **SEC-05 pinned**: chooser wrapper has NO grant flag), SAF listing via fake documents provider (row mapping, directory detection, doc URIs), unregistered → empty list. **`storageOverview()` NOT RUN** by design: StatFs device-bound (documented in suite KDoc) |
| 9 | `aqua/AquaActivityStateTest.kt` | P2 | 6 | PASS — ActivityState contract; AquaCapsule collapsed (title only) / click-expand (subtitle appears) / null-state hides the capsule entirely; through ColorDroidTheme (dynamicColor=false) under `createComposeRule` + Robolectric |
| 10 | `launcher/HomeScreenComposeTest.kt` | P2 | 5 | PASS — grid renders page-0 app labels, page-1 labels absent on page 0, dock items render, Search/Settings affordances displayed, "Open X" app semantics; ColorDroidTheme under createComposeRule + Robolectric, real LauncherViewModel wired to fakes |
| 11 | `app/src/androidTest/java/com/colordroid/app/MainActivityInstrumentedTest.kt` | P1 | — | COMPILE-ONLY PASS (`compileDebugAndroidTestKotlin`); never executed, no device — MainActivity launch + role smoke |

Existing suites 1–3 all remain green (Room 16, DataStore 6, ViewModel 14).

## Production changes (named + justified)

1. **`app/build.gradle.kts` (coordinator-granted, msg_4096d8144b27)** — the exact two lines added to the `testImplementation` block:
   - `testImplementation(libs.androidx.compose.ui.test.junit4)`
   - `testImplementation(libs.androidx.compose.ui.test.manifest)`
   Both BOM-managed, no version literals, no catalog edits. **`testImplementation` was used for both** (not debugImplementation); the compiler accepted it. No other build-file changes.
2. **`notes/NotesRepository.kt`** — seam: private constructor now takes the `NoteDao` (`internal constructor(dao)`), the public `constructor(context: Context)` keeps the existing disk-backed behavior. Justification: suite 6 needs an in-memory DB; singleton `getInstance` untouched.
3. **`gallery/GalleryRepository.kt`** — seam: `internal fun mediaProjection()` extracted (exact same 5 columns) and used by `queryMedia`. Justification: suite 7 asserts projection exactness (privacy contract).
4. **`files/FilesRepository.kt` — test-exposed PRODUCT BUG FIX (not a seam):** `listChildren` called `DocumentsContract.getDocumentId(treeUri)` on a tree URI, which always throws `IllegalArgumentException` (`Invalid URI: …/tree/…`) — swallowed by `runCatching`, so SAF listing returned empty on every real device. Fixed with `DocumentsContract.getTreeDocumentId(treeUri)`. Caught precisely because suite 8 drove the real DocumentsContract path.

## Test-infrastructure findings (for the STEP E reviewer)

- Robolectric's default `FakeMediaProvider` intercepts all `content://media` queries, so `ShadowContentResolver.setCursor` alone is ineffective for MediaStore suites; the fakes are registered with `ShadowContentResolver.registerProviderInternal(authority, stubProvider)` instead (documented in suite 7/8 KDocs).
- `BaseCursor` throws `UnsupportedOperationException` for non-overridden methods — the fakes override `close()` because the repositories call `cursor.use { }`, and `getString` returns `String?` because MediaStore rows may hold null.
- `ApplicationInfo.CATEGORY_UNDEFINED` and `CATEGORY_GAME` are both `0` in the SDK; an unset category maps to "GAME". Pinned as documented behavior in suite 4 (the repository's `?: null` fallback applies only to unknown values).
- **Suspected Wave 2a layout issue (NOT fixed — HomeScreen is not owned by this wave):** in `HomeGrid`, the unweighted `HorizontalPager` content consumes all remaining Column height, so the dock is composed but positioned below the fold in the test viewport (`assertIsDisplayed` fails while `assertExists` passes; grid items display fine). Worth a device check / weight fix by the UI owner.

## Not fabricated / honest gaps

- Suite 8 `storageOverview()`: NOT RUN (device-bound StatFs), documented in-suite.
- Suite 11: compiled, never run (no device).
- No staging, no commits, no other Git operations performed.
