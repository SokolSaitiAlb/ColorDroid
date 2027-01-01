# Wave 3a — Test Automation Engineer report (Phase 0.4)

Repo: `C:\Users\AlbKe\orca\ColorDroid` · branch `main` · nothing staged or committed.

## Test results (verification gate 2)

`.\gradlew.bat :app:testDebugUnitTest` — **BUILD SUCCESSFUL. 36 tests, 36 passed, 0 failed, 0 skipped** (verified from `app/build/test-results/testDebugUnitTest/*.xml`):

| Suite | File | Tests | Failures | Skipped |
|---|---|---|---|---|
| Room repository (P0) | `app/src/test/java/com/colordroid/app/data/repository/RoomWorkspaceRepositoryTest.kt` | 16 | 0 | 0 |
| DataStore settings (P0) | `app/src/test/java/com/colordroid/app/data/repository/DataStoreSettingsRepositoryTest.kt` | 6 | 0 | 0 |
| Launcher ViewModel (P0) | `app/src/test/java/com/colordroid/app/launcher/LauncherViewModelTest.kt` | 14 | 0 | 0 |
| Shared fakes | `app/src/test/java/com/colordroid/app/testing/FakeRepositories.kt` | — | — | — |

First run had 2 failures, both resolved honestly:
1. `gridColumnsOnlyAcceptsFourOrFive` — my wrong expectation: the setter clamps at write time (`coerceIn(4,5)`), so `setGridColumns(99)` → 5, not 4. Test corrected to pin actual contract.
2. `unknownFolderIdsAreNoOps` — a real contract gap: `addAppToFolder` on an unknown folderId threw `SQLiteConstraintException` (FK violation) instead of no-op. Fixed with a folder-existence guard in `RoomWorkspaceRepository.addAppToFolder` (owned file).

## JDK 25 / Robolectric verdict

**Robolectric 4.18.1 WORKS on OpenJDK 25.0.4.1** (Android Studio JBR). All Robolectric suites (Room + DataStore) ran green; android-all bootstrap downloaded and initialized fine. No suites BLOCKED. Non-fatal JDK 25 warnings observed (documented, no action needed): conscrypt `System::load` restricted-method warning and `sun.misc.Unsafe::arrayBaseOffset` deprecation from datastore protobuf. `org.gradle.jvmargs` stayed at `-Xmx2048m` — no bump needed.

## DEP-05 / ARCH-14 fixes (main sources, minimal diff)

- `WorkspaceItemEntity.kt`: added `ForeignKey(folderId → workspace_folders.id, CASCADE)` + `Index("pageId")` + `Index("folderId")`. **Documented choice:** `pageId` deliberately has NO FK — bootstrap/layout-restore write pages+items in one transaction; an FK on pageId would create parent-row ordering hazards. pageId integrity is owned by the repository layer.
- `WorkspaceDao.kt`: `replaceWorkspace` now clears **all four** content tables (items, folder_items, folders, pages) and reorders inserts (pages → folders → items → folderItems) to respect the new FK. Added `insertFolders`, `clearFolders`, `clearAllFolderItems`, `clearItemsForPage`, and `deletePageCascade` (ARCH-14 register item: page deletion now cascades its items).
- KSP `arg("room.schemaLocation", "$projectDir/schemas")` configured for :app.
- **Schema JSONs generated and verified:** `app/schemas/com.colordroid.app.data.LauncherDatabase/1.json` (7,624 B; verified contains `index_workspace_items_pageId`, `index_workspace_items_folderId`, and the folderId FK CASCADE clause) and `app/schemas/com.colordroid.app.notes.NotesDatabase/1.json` (module-wide KSP arg also exports the Notes schema — DEP-05 fully closed).

## ARCH-15 fix (RoomWorkspaceRepository.kt)

- Empty-apps first run: **early return WITHOUT writing `METADATA_BOOTSTRAP_COMPLETE`** — bootstrap is retried next launch (tested).
- Layout derived from configured columns: new interface param `initializeWorkspaceIfNeeded(apps, gridColumns: Int = 4)` (5→5, anything else→4; tested for 5 and fallback).
- Grid spill: `ROWS_PER_PAGE = 6`; pages beyond `page-1` are created as `page-N` when apps exceed capacity (tested with 60 apps → 3 pages, `cellY ≤ 5`).
- No dock/grid duplication: dock = `apps.take(4)`, grid = `apps.drop(4)` (tested).
- **Contract extension note:** the `gridColumns` param required a 1-line signature change in `WorkspaceRepository.kt` (interface). `LauncherViewModel` still calls with the default (4) — wiring the real `settings.gridColumns` into the call lives in LauncherViewModel, which is outside my file ownership; the seam is in place.

## ARCH-08 register fix (LauncherViewModel.kt)

`onHomeIntentReceived` previously reset page 0 only when NO overlay was open; register ARCH-08 verification requires "Overlay collapses + returns to page 0". Now always: clears query, closes overlay, resets `_currentPageIndex` to 0. Both paths asserted in suite 3.

## Suite 2 test seam (DataStoreSettingsRepository.kt)

Constructor gained `dataStore: DataStore<Preferences> = context.colorDroidSettingsDataStore` — single param, production default unchanged. Suite 2 injects isolated DataStore files (no real preference file touched). Suite 2 pins the SEC-04 gap in `themePreset_isPersistedUnvalidated_currentBehaviorGap` (themePreset round-trips unvalidated; no validation change made here, per task).

## DEP-03 test stack

Catalog (`gradle/libs.versions.toml`, test entries only): junit 4.13.2, robolectric 4.18.1, kotlinx-coroutines-test 1.10.2, truth 1.4.5, turbine 1.2.1, androidx.test:core 1.7.0, androidx.room:room-testing 2.7.0, androidx.test.ext:junit 1.3.0, androidx.test:runner 1.7.0, espresso-core 3.7.0, BOM-managed ui-test-junit4 + ui-test-manifest. `app/build.gradle.kts`: test deps wired, `testOptions.unitTests.isIncludeAndroidResources = true`, `testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"`. androidTest deps are wired but no instrumentation sources were written (suites 1–3 are unit-only per task).

## Exact final command outputs

- `:app:compileDebugKotlin` → `BUILD SUCCESSFUL in 14s` (15 tasks up-to-date)
- `:app:testDebugUnitTest` → `BUILD SUCCESSFUL in 8s` (36/36 green)
- `:app:assembleDebug` → `BUILD SUCCESSFUL in 22s`; APK SHA-256 `7A5C9989764ACA6C3AA7A32109BE2E3EE1F8DEA2E975CCEB10ACB7251911ECFF` (differs from the coordinator's earlier `00DC…` hash because main sources legitimately changed with the ARCH-14/15/08 fixes)

## Files touched (complete list)

Modified: `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/src/main/.../data/entity/WorkspaceItemEntity.kt`, `app/src/main/.../data/dao/WorkspaceDao.kt`, `app/src/main/.../data/repository/RoomWorkspaceRepository.kt`, `app/src/main/.../data/repository/WorkspaceRepository.kt` (1-line param), `app/src/main/.../data/repository/DataStoreSettingsRepository.kt` (seam), `app/src/main/.../launcher/LauncherViewModel.kt` (ARCH-08 only). New: `app/schemas/**` (generated), `app/src/test/**` (3 suites + fakes). No staging, no commits, no other Git operations performed. `app/src/main/**` was touched only within the task's stated DEP-05/ARCH-14/15/ARCH-08-fix exception.
