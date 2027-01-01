/*
 * Copyright 2027 ColorDroid contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.colordroid.app.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.colordroid.app.data.LauncherDatabase
import com.colordroid.app.data.dao.WorkspaceDao
import com.colordroid.app.data.entity.WorkspaceFolderEntity
import com.colordroid.app.data.entity.WorkspaceItemEntity
import com.colordroid.app.launcher.WorkspaceItemType
import com.colordroid.app.testing.testApp
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * P0 suite for the Room-backed workspace repository (Phase 0.4, suite 1).
 *
 * Asserts the FIXED contract after DEP-05/ARCH-14 (indices + folder FK,
 * `replaceWorkspace` clears all four tables) and ARCH-15 (empty-apps
 * bootstrap never commits a marker; layout derived from the configured
 * column count; no dock/grid duplication), plus the TEST-06 folder
 * cascade contract: `removeItem` cascades an emptied folder while
 * `removeAppFromFolder` deliberately does not — both are asserted.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomWorkspaceRepositoryTest {

    private lateinit var database: LauncherDatabase
    private lateinit var dao: WorkspaceDao
    private lateinit var repository: RoomWorkspaceRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, LauncherDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.workspaceDao()
        repository = RoomWorkspaceRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    // ---- Bootstrap idempotency + ARCH-15 -----------------------------------

    @Test
    fun bootstrap_seedsDockAndGrid_andWritesMarker() = runTest {
        repository.initializeWorkspaceIfNeeded(
            (1..10).map { testApp("app$it", label = "App $it") },
        )

        val marker = dao.getMetadata(LauncherDatabase.METADATA_BOOTSTRAP_COMPLETE)
        assertThat(marker).isNotNull()

        val items = dao.getItems()
        val dockItems = items.filter { it.isDock }
        val gridItems = items.filterNot { it.isDock }
        assertThat(dockItems).hasSize(4)
        assertThat(dockItems.map { it.cellX }).containsExactly(0, 1, 2, 3).inOrder()
        assertThat(gridItems).hasSize(6)
        assertThat(dao.getPages()).hasSize(2)
    }

    @Test
    fun bootstrap_secondCallDoesNotReseed() = runTest {
        repository.initializeWorkspaceIfNeeded(
            (1..10).map { testApp("app$it", label = "App $it") },
        )
        val itemsAfterFirst = dao.getItems()

        // Second call with a different app list must preserve the layout.
        repository.initializeWorkspaceIfNeeded(
            (100..110).map { testApp("app$it", label = "App $it") },
        )

        assertThat(dao.getItems()).isEqualTo(itemsAfterFirst)
        assertThat(dao.getMetadata(LauncherDatabase.METADATA_BOOTSTRAP_COMPLETE)).isNotNull()
    }

    @Test
    fun bootstrap_emptyApps_firstRunLeavesMarkerAbsentAndRetriesLater() = runTest {
        // ARCH-15: an empty app snapshot must never commit an empty
        // workspace, otherwise the idempotency guard would preserve it
        // forever and the launcher could never self-heal.
        repository.initializeWorkspaceIfNeeded(emptyList())

        assertThat(dao.getMetadata(LauncherDatabase.METADATA_BOOTSTRAP_COMPLETE)).isNull()
        assertThat(dao.getItems()).isEmpty()
        assertThat(dao.getPages()).isEmpty()

        // A later launch with a non-empty snapshot bootstraps normally.
        repository.initializeWorkspaceIfNeeded(
            (1..6).map { testApp("app$it") },
        )
        assertThat(dao.getMetadata(LauncherDatabase.METADATA_BOOTSTRAP_COMPLETE)).isNotNull()
        assertThat(dao.getItems()).hasSize(6)
    }

    @Test
    fun bootstrap_noDockGridDuplication() = runTest {
        repository.initializeWorkspaceIfNeeded(
            (1..10).map { testApp("app$it") },
        )

        val items = dao.getItems()
        val dockPackages = items.filter { it.isDock }.mapNotNull { it.packageName }
        val gridPackages = items.filterNot { it.isDock }.mapNotNull { it.packageName }
        assertThat(dockPackages.intersect(gridPackages.toSet())).isEmpty()
        // And every seeded app appears exactly once overall.
        assertThat(items.mapNotNull { it.packageName }.distinct()).hasSize(items.size)
    }

    @Test
    fun bootstrap_usesConfiguredColumnCount() = runTest {
        repository.initializeWorkspaceIfNeeded(
            (1..10).map { testApp("app$it") },
            gridColumns = 5,
        )

        val gridItems = dao.getItems().filterNot { it.isDock }
        assertThat(gridItems).isNotEmpty()
        assertThat(gridItems.map { it.cellX }.max()).isAtMost(4)
        assertThat(gridItems.filter { it.cellX == 4 }).isNotEmpty()
    }

    @Test
    fun bootstrap_unknownColumnCountFallsBackToFour() = runTest {
        repository.initializeWorkspaceIfNeeded(
            (1..10).map { testApp("app$it") },
            gridColumns = 3,
        )

        val gridItems = dao.getItems().filterNot { it.isDock }
        assertThat(gridItems.map { it.cellX }.max()).isAtMost(3)
        assertThat(gridItems.filter { it.cellX == 3 }).isNotEmpty()
    }

    @Test
    fun bootstrap_largeAppListSpillsOntoAdditionalPages() = runTest {
        // 4 dock + 56 grid apps, 4 columns * 6 rows = 24 grid slots per
        // page: the layout must spill onto a third page instead of
        // stacking rows past the visible grid (ARCH-15).
        repository.initializeWorkspaceIfNeeded(
            (1..60).map { testApp("app$it") },
        )

        val gridItems = dao.getItems().filterNot { it.isDock }
        assertThat(gridItems).hasSize(56)
        assertThat(dao.getPages().map { it.id }).containsAtLeast("page-0", "page-1", "page-2")
        assertThat(gridItems.map { it.cellY }.max()).isAtMost(5)
        assertThat(gridItems.map { it.pageId }.distinct()).containsExactly(
            "page-0", "page-1", "page-2",
        )
        // 60 apps, all seeded exactly once.
        assertThat(dao.getItems().mapNotNull { it.packageName }.distinct()).hasSize(60)
    }

    @Test
    fun bootstrap_replacesFoldersAndFolderItemsToo() = runTest {
        // ARCH-14: replaceWorkspace must clear all four content tables.
        dao.insertPages(
            listOf(
                com.colordroid.app.data.entity.WorkspacePageEntity(id = "stale", pageIndex = 0),
            ),
        )
        dao.insertFolder(WorkspaceFolderEntity(id = "stale-folder", title = "Stale", null))
        dao.insertItem(
            WorkspaceItemEntity(
                id = "stale-item",
                itemType = "app",
                pageId = "stale",
                cellX = 0,
                cellY = 0,
                spanX = 1,
                spanY = 1,
                position = 0,
                isDock = false,
                packageName = "stale.pkg",
                folderId = null,
            ),
        )

        repository.initializeWorkspaceIfNeeded(
            (1..6).map { testApp("app$it") },
        )

        assertThat(dao.getFolders()).isEmpty()
        assertThat(dao.getAllFolderItems()).isEmpty()
        assertThat(dao.getItems().map { it.id }).doesNotContain("stale-item")
        assertThat(dao.getPages().map { it.id }).doesNotContain("stale")
    }

    // ---- Mutations ----------------------------------------------------------

    @Test
    fun moveItem_movesKnownItem_andUnknownIdIsNoOp() = runTest {
        repository.initializeWorkspaceIfNeeded((1..6).map { testApp("app$it") })
        val gridItem = dao.getItems().first { !it.isDock }

        repository.moveItem(gridItem.id, cellX = 2, cellY = 3)
        assertThat(dao.getItems().first { it.id == gridItem.id }.cellX).isEqualTo(2)
        assertThat(dao.getItems().first { it.id == gridItem.id }.cellY).isEqualTo(3)

        repository.moveItem("does-not-exist", cellX = 1, cellY = 1)
        assertThat(dao.getItems().first { it.id == gridItem.id }.cellX).isEqualTo(2)
    }

    @Test
    fun addAndRemoveItem_roundTrip_andUnknownRemoveIsNoOp() = runTest {
        repository.initializeWorkspaceIfNeeded((1..6).map { testApp("app$it") })
        val before = dao.getItems().size

        repository.addAppToWorkspace(testApp("extra"), pageId = "page-0", cellX = 0, cellY = 5)
        assertThat(dao.getItems()).hasSize(before + 1)

        val added = dao.getItems().first { it.packageName == "pkg.extra" }
        repository.removeItem(added.id)
        assertThat(dao.getItems()).hasSize(before)

        repository.removeItem("does-not-exist")
        assertThat(dao.getItems()).hasSize(before)
    }

    // ---- TEST-06: folder cascade contract -----------------------------------

    @Test
    fun removeItem_folderItem_cascadesFolderDeletionWhenFolderEmptied() = runTest {
        // Setup: a folder with a workspace reference and no folder_items
        // rows. removeItem on the folder's workspace item deletes the
        // emptied folder (documented cascade path).
        dao.insertFolder(WorkspaceFolderEntity(id = "f1", title = "Tools", null))
        dao.insertItem(
            WorkspaceItemEntity(
                id = "folder-ref",
                itemType = "folder",
                pageId = "page-0",
                cellX = 0,
                cellY = 0,
                spanX = 1,
                spanY = 1,
                position = 0,
                isDock = false,
                packageName = null,
                folderId = "f1",
            ),
        )

        repository.removeItem("folder-ref")

        assertThat(dao.getFolder("f1")).isNull()
    }

    @Test
    fun removeItem_folderItem_folderSurvivesWhileFolderItemsRemain() = runTest {
        dao.insertFolder(WorkspaceFolderEntity(id = "f1", title = "Tools", null))
        dao.insertFolderItems(
            listOf(
                com.colordroid.app.data.entity.FolderItemEntity(
                    id = "fi-1",
                    folderId = "f1",
                    packageName = "pkg.app1",
                    position = 0,
                ),
            ),
        )
        dao.insertItem(
            WorkspaceItemEntity(
                id = "folder-ref",
                itemType = "folder",
                pageId = "page-0",
                cellX = 0,
                cellY = 0,
                spanX = 1,
                spanY = 1,
                position = 0,
                isDock = false,
                packageName = null,
                folderId = "f1",
            ),
        )

        repository.removeItem("folder-ref")

        // folder_items still reference the folder, so it survives.
        assertThat(dao.getFolder("f1")).isNotNull()
    }

    @Test
    fun removeAppFromFolder_doesNotCascadeFolderDeletion() = runTest {
        // TEST-06: the documented asymmetry — removeAppFromFolder never
        // deletes the folder, even when the last app leaves it. This
        // pins current behavior until the product decides otherwise.
        dao.insertFolder(WorkspaceFolderEntity(id = "f1", title = "Tools", null))
        dao.insertFolderItems(
            listOf(
                com.colordroid.app.data.entity.FolderItemEntity(
                    id = "fi-1",
                    folderId = "f1",
                    packageName = "pkg.app1",
                    position = 0,
                ),
            ),
        )

        repository.removeAppFromFolder("fi-1")

        assertThat(dao.getAllFolderItems()).isEmpty()
        assertThat(dao.getFolder("f1")).isNotNull()
    }

    @Test
    fun deleteFolder_removesFolderItsItemsAndWorkspaceReferences() = runTest {
        dao.insertFolder(WorkspaceFolderEntity(id = "f1", title = "Tools", null))
        dao.insertFolderItems(
            listOf(
                com.colordroid.app.data.entity.FolderItemEntity(
                    id = "fi-1",
                    folderId = "f1",
                    packageName = "pkg.app1",
                    position = 0,
                ),
            ),
        )
        dao.insertItem(
            WorkspaceItemEntity(
                id = "folder-ref",
                itemType = "folder",
                pageId = "page-0",
                cellX = 0,
                cellY = 0,
                spanX = 1,
                spanY = 1,
                position = 0,
                isDock = false,
                packageName = null,
                folderId = "f1",
            ),
        )

        repository.deleteFolder("f1")

        assertThat(dao.getFolder("f1")).isNull()
        assertThat(dao.getAllFolderItems()).isEmpty()
        assertThat(dao.getItems()).isEmpty()
    }

    @Test
    fun unknownFolderIdsAreNoOps() = runTest {
        repository.initializeWorkspaceIfNeeded((1..6).map { testApp("app$it") })

        repository.renameFolder("missing", "New name")
        repository.deleteFolder("missing")
        repository.addAppToFolder(testApp("app1"), "missing")

        assertThat(dao.getFolders()).isEmpty()
        assertThat(dao.getAllFolderItems()).isEmpty()
        assertThat(dao.getItems()).hasSize(6)
    }

    // ---- Mapping ------------------------------------------------------------

    @Test
    fun observeItems_unknownItemTypeFallsBackToApp() = runTest {
        repository.initializeWorkspaceIfNeeded((1..6).map { testApp("app$it") })
        dao.insertItem(
            WorkspaceItemEntity(
                id = "weird",
                itemType = "not-a-known-type",
                pageId = "page-0",
                cellX = 0,
                cellY = 5,
                spanX = 1,
                spanY = 1,
                position = 99,
                isDock = false,
                packageName = "pkg.weird",
                folderId = null,
            ),
        )

        val mapped = repository.observeItems().first().first { it.id == "weird" }

        assertThat(mapped.type).isEqualTo(WorkspaceItemType.APP)
    }
}
