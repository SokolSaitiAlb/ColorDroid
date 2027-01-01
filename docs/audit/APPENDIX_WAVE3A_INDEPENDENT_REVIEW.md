# STEP E — Independent Review of Wave 3a (Test Automation) + Coordinator CycloneDX Integration

**Reviewer:** Auditor A session (read-only) · **Task:** task_3539b15f4dfc · **HEAD:** `026f5b9` (unchanged; nothing staged)
**Inputs reviewed:** worker report (`wave3a-test-automation-report.md` = `docs/audit/APPENDIX_WAVE3A_TEST_REPORT.md`), all three test suites + shared fakes in full, the main-source diffs (`WorkspaceItemEntity`, `WorkspaceDao`, `RoomWorkspaceRepository`, `WorkspaceRepository`, `DataStoreSettingsRepository`, `LauncherViewModel` ARCH-08 region), `gradle/libs.versions.toml` test entries, `app/build.gradle.kts` (test wiring + coordinator CycloneDX apply), `app/schemas/*.json`, JUnit XML results, and the on-disk APK/SBOM hashes.

---

## Checklist verdicts

### 1. Tests are REAL: **PASS**

- All three suites read in full: **zero** `@Ignore`/`Assume`/skipped tests, **zero** try/catch-swallowed assertions, no weakened expectations (e.g., no `assertThat(x).isNotNull()` where the register demands a value). Every test ends in a Truth `assertThat` (or Turbine `awaitItem` + assert) on the register contract its name declares.
- Corroboration: `app/build/test-results/testDebugUnitTest/*.xml` shows **16 + 6 + 14 = 36 tests, 0 failures, 0 errors, 0 skipped** — exactly matching the report's table.
- The report also honestly discloses the first-run failures (2) and how each was resolved: one wrong *expectation* corrected to pin the actual write-time clamp contract (`setGridColumns(99) → 5`), and one **real contract gap** (`addAppToFolder` on an unknown folderId threw `SQLiteConstraintException`) fixed with an existence guard in an owned file. That is evidence the suite actually bites.

### 2. Suite 1 asserts the FIXED bootstrap contract: **PASS**

- **ARCH-15 empty-apps guard** (`bootstrap_emptyApps_firstRunLeavesMarkerAbsentAndRetriesLater`, RoomWorkspaceRepositoryTest.kt:107-124): asserts the marker is **null** and tables empty after `initializeWorkspaceIfNeeded(emptyList())`, then that a later non-empty call bootstraps normally (marker present, 6 items).
- **Idempotency on non-empty run** (`bootstrap_secondCallDoesNotReseed`, :91-105): second call with a *different* app list must leave `getItems()` byte-identical and the marker present.
- **Dock=4 + no dock/grid duplication** (`bootstrap_seedsDockAndGrid…`: dock size 4 with cellX 0..3 in order; `bootstrap_noDockGridDuplication`: dock ∩ grid packages empty and every seeded app appears exactly once overall).
- **TEST-06 both cascade semantics documented and pinned** (`removeItem_folderItem_cascadesFolderDeletionWhenFolderEmptied`, `removeItem_folderItem_folderSurvivesWhileFolderItemsRemain`, `removeAppFromFolder_doesNotCascadeFolderDeletion` — the last explicitly comments "pins current behavior until the product decides otherwise", which is exactly what a documented asymmetry test should do).
- **Unknown itemType fallback** (`observeItems_unknownItemTypeFallsBackToApp`): unknown `itemType` row maps to `WorkspaceItemType.APP`.
- **Bonus coverage beyond the checklist:** column-count derivation (5, and 3→fallback-4 with max cellX bounds), 60-app spill onto 3 pages with `cellY ≤ 5`, and `replaceWorkspace` clearing stale folders/folderItems/pages/items (ARCH-14).

### 3. Suite 2 uses the injected-DataStore seam: **PASS**

- `DataStoreSettingsRepository` gained a single constructor param `dataStore: DataStore<Preferences> = context.colorDroidSettingsDataStore` — production default unchanged (the process singleton), tests inject an isolated `PreferenceDataStoreFactory.create` store over a throwaway `preferencesDataStoreFile("test_settings_<nanoTime>")`; the real preference file is never touched.
- `freshStore_returnsDefaults` pins `ColorDroidSettings()` defaults; `invalidPersistedEnumValues_fallBackToDefaults` corrupts the store **directly through the DataStore API** (the right level — setters cannot produce those values) and asserts read-time repair for themeMode/iconSize/gridColumns; `setters_roundTripAllSevenPersistedSettings` covers all eight setters incl. trimming.
- **SEC-04 not hidden:** `themePreset_isPersistedUnvalidated_currentBehaviorGap` pins the gap *by name*, documents why it is deliberately not fixed in this suite, and asserts current behavior — a future validation fix will fail this test visibly. Exactly the "documented, not hidden" standard.

### 4. Suite 3 (ViewModel): **PASS**

- **ARCH-09 initial emission without broadcast** (`uiState_arrivesWithoutAnyPackageBroadcast`): with a fake whose `packageChanges` is a silent SharedFlow that never emits, the test drives `uiState` until non-empty apps (3) arrive, and additionally asserts bootstrap ran exactly once with the loaded list.
- **TEST-04 live filtering** (`setSearchQuery_updatesFilteredApps_withoutTouchingTheAppList`): waits for a state where `filteredApps == ["Alpha"]` after `setSearchQuery("al")` with **no** other emissions (no broadcast, no workspace/settings write), and asserts `apps` is unchanged — stale-filter regression is genuinely guarded, not just assumed.
- Overlay exclusivity (Search→Settings→Folder replace, close→None), open/close query resets, home-intent collapse with query+page reset, home-intent without overlay → page 0, `setPage(-3) → 0`, `setPage(2) → 2`, folder-delete closes **its** overlay while a different overlay stays open, settings round-trips through `uiState`. All real.

### 5. ARCH-14 — schema work: **PASS**

- `WorkspaceItemEntity`: `ForeignKey(entity = WorkspaceFolderEntity, parentColumns=["id"], childColumns=["folderId"], onDelete = CASCADE)` + `Index("pageId")` + `Index("folderId")`. The KDoc documents the deliberate choice that `pageId` has **no** FK (bootstrap/restore write pages+items in one transaction; pageId integrity owned by the repository layer) — a reasonable, documented decision, not an omission.
- `WorkspaceDao`: `replaceWorkspace` now clears **all four** content tables (`clearItems`, `clearAllFolderItems`, `clearFolders`, `clearPages`) and reorders inserts pages→folders→items→folderItems to respect the new FK; `deletePageCascade` added (ARCH-14 page-cascade item). New DAO members are minimal and single-purpose.
- **Schema JSONs exist and match:** `app/schemas/com.colordroid.app.data.LauncherDatabase/1.json` contains `index_workspace_items_pageId`, `index_workspace_items_folderId`, and the `foreignKeys` block with the folderId→workspace_folders CASCADE clause (verified by grep of the generated JSON); `app/schemas/com.colordroid.app.notes.NotesDatabase/1.json` also exported (module-wide `room.schemaLocation` KSP arg) — DEP-05 fully closed.
- 16 room tests + the fresh schema ensure the constraints are live (an FK violation test even caught the `addAppToFolder` bug).

### 6. ARCH-15 code: **PASS**

- `RoomWorkspaceRepository.initializeWorkspaceIfNeeded`: the empty-apps early return (`if (apps.isEmpty()) return@withLock`) sits **before** any page/marker write — the marker is only written after `replaceWorkspace` + `insertMetadata` on a non-empty snapshot.
- Layout derived from columns: `val columns = if (gridColumns == 5) 5 else 4`; grid pages are computed from capacity (`columns * ROWS_PER_PAGE = 24`), row-major packing with `cellX = withinPage % columns`, `cellY = withinPage / columns`; excess apps spill onto `page-N` (tested with 60 apps → 3 pages).
- No dock/grid duplication by construction: `dockApps = apps.take(4)`, `gridApps = apps.drop(4)`; grid insertion cannot re-add docked apps.
- Interface change is minimal and documented: `initializeWorkspaceIfNeeded(apps, gridColumns: Int = 4)` — the Kotlin default keeps every existing caller source-compatible.

### 7. Main-source change scope: **PASS**

- The main sources touched by this wave are exactly the ownership list: `WorkspaceItemEntity`, `WorkspaceDao`, `RoomWorkspaceRepository`, `WorkspaceRepository` (1-line param + doc), `DataStoreSettingsRepository` (seam param), `LauncherViewModel` (ARCH-08 block only).
- `LauncherViewModel`: beyond the previously accepted Wave 2a content, the only new change is `onHomeIntentReceived` (below). The init call still uses the 4-column default (`initializeWorkspaceIfNeeded(appRepository.loadAllApps())`), which the report itself flags as pending wiring (see N-1).
- Designsystem: no Wave 3a fingerprint in the designsystem diffs (those changes are the previously characterized Wave 2b set); test sources add no production-code imports.

### 8. Build files: **PASS**

- Catalog test entries match the verified versions exactly: `junit 4.13.2`, `robolectric 4.18.1`, `kotlinx-coroutines-test 1.10.2`, `truth 1.4.5`, `turbine 1.2.1`, `androidx-test:core 1.7.0`, `androidx-room:room-testing 2.7.0` (plus instrumentation stack `ext-junit 1.3.0`, `runner 1.7.0`, `espresso 3.7.0`, BOM-managed `ui-test-junit4`/`ui-test-manifest`). Main-code entries unchanged by this wave.
- `app/build.gradle.kts`: `testImplementation` stack wired; `testOptions { unitTests { isIncludeAndroidResources = true } }`; `testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"`; `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` present.
- Coordinator CycloneDX apply (item 9): `id("org.cyclonedx.bom")` in the `:app` plugins block **after** the aliases, **without** a version re-pin (root registration governs). The previously documented `:app:cyclonedxBom` gap is now closed; `docs/security/SBOM.json` re-verified on disk: SHA-256 `7F60F1930A26CD200DE5260CFA757E70CAACD7F7AFD96FA4C418BA8FA85DC2C3` — matches the coordinator's claim byte-for-byte.

### 9. (folded into 8) Coordinator CycloneDX apply: **PASS** — see above.

### 10. Process: **PASS**

- `git log` still ends at `026f5b9`; status shows only unstaged modifications + untracked additions; nothing staged.
- No secrets in test fixtures (fakes contain synthetic packages like `pkg.app1`; no real package names, tokens, or device identifiers).
- **No fabricated results:** the cited outputs were independently re-verified — JUnit XMLs show 36/36 green with 0 skipped; the on-disk debug APK hashes to `7A5C9989…1911ECFF`, matching the report; `docs/security/SBOM.json` hashes to the coordinator's value. The JDK 25 / Robolectric claim (green suites on OpenJDK 25 with documented non-fatal conscrypt/Unsafe warnings) is consistent with the Robolectric test XMLs having executed under the local toolchain; platform-level SDK-37 device verification remains a separate register item as before.

---

## New findings

| ID | Sev | Finding |
|---|---|---|
| W3A-N1 | **P3 (register follow-up)** | The ARCH-15 seam is in place but not yet consumed: `LauncherViewModel` still calls `initializeWorkspaceIfNeeded(loadAllApps())` with the default 4 columns, so a user's 5-column setting does not yet drive the seeded layout. The worker flagged it (LauncherViewModel was outside ownership); wiring `state.settings.gridColumns` into the init call belongs to the app-module owner. Until then the 5-column bootstrap path is tested but unreachable in production. |
| W3A-N2 | info | Both Room/DataStore suites pin `@Config(sdk = [34])`. Sensible while Robolectric support for API 37 is immature, but the pin should be revisited (and re-run) when a Robolectric release supports the target API, so tests don't silently diverge from `targetSdk 37` behavior. |
| W3A-N3 | info | Bootstrap layout assumes `ROWS_PER_PAGE = 6` visible rows regardless of actual screen metrics; it is now *derived* from the column count but still hardcodes the row count. Documented in-code; acceptable for a seed layout (user re-layout supersedes it), keep on the P3 radar. |
| W3A-N4 | info | `DataStoreSettingsRepositoryTest` pairs `runTest` with a real `Dispatchers.IO` scope for the DataStore factory. Works and is deterministic enough here (writes are awaited via `settings.first()`), but a test-dispatcher-backed scope would be tighter if flakiness ever appears. |
| W3A-N5 | info | The ARCH-08 fix extends the contract slightly beyond the register wording ("collapses the overlay"): the home intent now also **always** resets to page 0 even when an overlay was open (previously only when none). This matches the register's verification line "Overlay collapses + returns to page 0" and is asserted both ways — recorded so the docs sweep (ARCH-27) describes the final contract correctly. |

---

## Overall verdict: **WAVE 3A ACCEPTED**

All ten checklist items PASS with independently re-verified evidence (test XMLs, hashes, schema JSON, per-file diffs). The 36 tests are real, contract-named, and assert the fixed ARCH-14/15/ARCH-08/TEST-06/SEC-04 behavior; the two first-run failures were resolved honestly, one of them surfacing a genuine FK bug that was fixed in an owned file. No weakened assertions, no swallows, no fabricated results, no out-of-scope edits. Remaining work is non-blocking and already tracked: W3A-N1 (wire `gridColumns` into the bootstrap call), the P2/P3 register backlog unaffected by this wave, and device-side runtime verifications (receiver, gesture, role request) which remain pending as before.

*Reviewer statement: read-only review; no files edited, no builds run, no workers started. Report written to `C:\Users\AlbKe\AppData\Local\Temp\opencode\cos_wave3a_review.md`.*
