/*
 * Copyright 2026 ColorDroid contributors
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

import com.colordroid.app.data.LauncherDatabase
import com.colordroid.app.data.dao.WorkspaceDao
import com.colordroid.app.data.entity.FolderItemEntity
import com.colordroid.app.data.entity.WorkspaceFolderEntity
import com.colordroid.app.data.entity.WorkspaceItemEntity
import com.colordroid.app.data.entity.WorkspaceItemType as EntityItemType
import com.colordroid.app.data.entity.WorkspacePageEntity
import com.colordroid.app.launcher.LauncherApp
import com.colordroid.app.launcher.WorkspaceFolder
import com.colordroid.app.launcher.WorkspaceItem
import com.colordroid.app.launcher.WorkspaceItemType
import com.colordroid.app.launcher.WorkspacePage
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Room-backed [WorkspaceRepository] implementation (Phase 2).
 *
 * Bootstrap is idempotent, guarded by a mutex, runs inside a Room
 * transaction, and only seeds default content on a fresh database
 * (marked by [METADATA_BOOTSTRAP_COMPLETE]); existing user layouts are
 * always preserved.
 */
class RoomWorkspaceRepository(
    private val database: LauncherDatabase,
) : WorkspaceRepository {

    private val dao: WorkspaceDao = database.workspaceDao()
    private val bootstrapMutex = Mutex()

    // ---- Observation -------------------------------------------------------

    override fun observePages(): Flow<List<WorkspacePage>> =
        dao.observePages().map { rows -> rows.map { it.toDomain() } }

    override fun observeItems(): Flow<List<WorkspaceItem>> =
        dao.observeItems().map { rows -> rows.map { it.toDomain() } }

    override fun observeFolders(): Flow<List<WorkspaceFolder>> =
        dao.observeFolders().map { rows ->
            rows.map { folder ->
                WorkspaceFolder(
                    id = folder.id,
                    title = folder.title,
                    accentColorArgb = folder.accentColorArgb,
                    apps = emptyList(),
                )
            }
        }

    // ---- Bootstrap ---------------------------------------------------------

    override suspend fun initializeWorkspaceIfNeeded(apps: List<LauncherApp>, gridColumns: Int) =
        bootstrapMutex.withLock {
            if (dao.getMetadata(LauncherDatabase.METADATA_BOOTSTRAP_COMPLETE) != null) {
                return@withLock // already bootstrapped: preserve user layout
            }
            // ARCH-15: an empty app snapshot must never commit an empty
            // workspace. Leave the database and the marker untouched so
            // bootstrap is retried on the next launch.
            if (apps.isEmpty()) {
                return@withLock
            }
            val columns = if (gridColumns == 5) 5 else 4
            // Dock gets the first apps; the grid starts after them, so an
            // app never appears in both the dock and the grid.
            val dockApps = apps.take(DOCK_SEED_COUNT)
            val gridApps = apps.drop(DOCK_SEED_COUNT)
            val appsPerPage = columns * ROWS_PER_PAGE
            val gridPageCount = (gridApps.size + appsPerPage - 1) / appsPerPage
            val pages = (0 until maxOf(2, gridPageCount)).map { index ->
                WorkspacePageEntity(id = "page-$index", pageIndex = index)
            }
            val items = buildList {
                // Seed a small dock on page 0 from the first apps.
                dockApps.forEachIndexed { index, app ->
                    add(
                        WorkspaceItemEntity(
                            id = "dock-${app.packageName}",
                            itemType = EntityItemType.APP,
                            pageId = "page-0",
                            cellX = index,
                            cellY = 0,
                            spanX = 1,
                            spanY = 1,
                            position = index,
                            isDock = true,
                            packageName = app.packageName,
                            folderId = null,
                        ),
                    )
                }
                // Seed the remaining apps across the grid pages, packed
                // row-major with the configured column count so layouts
                // larger than two screens keep spilling onto new pages
                // instead of stacking past the visible grid (ARCH-15).
                gridApps.forEachIndexed { index, app ->
                    val page = index / appsPerPage
                    val withinPage = index % appsPerPage
                    add(
                        WorkspaceItemEntity(
                            id = "home-${app.packageName}",
                            itemType = EntityItemType.APP,
                            pageId = "page-$page",
                            cellX = withinPage % columns,
                            cellY = withinPage / columns,
                            spanX = 1,
                            spanY = 1,
                            position = index,
                            isDock = false,
                            packageName = app.packageName,
                            folderId = null,
                        ),
                    )
                }
            }
            dao.replaceWorkspace(
                pages = pages,
                items = items,
                folders = emptyList(),
                folderItems = emptyList(),
            )
            dao.insertMetadata(
                com.colordroid.app.data.entity.WorkspaceMetadataEntity(
                    key = LauncherDatabase.METADATA_BOOTSTRAP_COMPLETE,
                    value = "1",
                ),
            )
        }

    // ---- Mutations ---------------------------------------------------------

    override suspend fun moveItem(itemId: String, cellX: Int, cellY: Int) {
        val item = dao.getItems().find { it.id == itemId } ?: return
        dao.updateItem(item.copy(cellX = cellX, cellY = cellY))
    }

    override suspend fun addAppToWorkspace(app: LauncherApp, pageId: String, cellX: Int, cellY: Int) {
        dao.insertItem(
            WorkspaceItemEntity(
                id = UUID.randomUUID().toString(),
                itemType = EntityItemType.APP,
                pageId = pageId,
                cellX = cellX,
                cellY = cellY,
                spanX = 1,
                spanY = 1,
                position = dao.getItems().count(),
                isDock = false,
                packageName = app.packageName,
                folderId = null,
            ),
        )
    }

    override suspend fun removeItem(itemId: String) {
        val item = dao.getItems().find { it.id == itemId } ?: return
        dao.deleteItem(itemId)
        // Cascade: removing a folder reference deletes the folder when empty.
        if (item.folderId != null) {
            val remaining = dao.getFolderItems(item.folderId!!)
            if (remaining.isEmpty()) {
                dao.deleteFolder(item.folderId!!)
            }
        }
    }

    override suspend fun renameFolder(folderId: String, title: String) {
        val folder = dao.getFolder(folderId) ?: return
        dao.insertFolder(folder.copy(title = title))
    }

    override suspend fun deleteFolder(folderId: String) {
        dao.clearFolderItems(folderId)
        dao.deleteFolder(folderId)
        // Remove any workspace item referencing the deleted folder.
        dao.getItems().filter { it.folderId == folderId }.forEach { dao.deleteItem(it.id) }
    }

    override suspend fun addAppToFolder(app: LauncherApp, folderId: String) {
        // Unknown folder id is a no-op: inserting a folder item would
        // violate the folderId FK instead of failing softly.
        if (dao.getFolder(folderId) == null) return
        val items = dao.getFolderItems(folderId)
        dao.insertFolderItems(
            listOf(
                FolderItemEntity(
                    id = UUID.randomUUID().toString(),
                    folderId = folderId,
                    packageName = app.packageName,
                    position = items.size,
                ),
            ),
        )
    }

    override suspend fun removeAppFromFolder(itemId: String) {
        dao.deleteFolderItem(itemId)
    }

    // ---- Mapping -----------------------------------------------------------

    private fun WorkspaceItemEntity.toDomain(): WorkspaceItem = WorkspaceItem(
        id = id,
        type = when (itemType) {
            EntityItemType.APP -> WorkspaceItemType.APP
            EntityItemType.FOLDER -> WorkspaceItemType.FOLDER
            EntityItemType.WIDGET -> WorkspaceItemType.WIDGET
            else -> WorkspaceItemType.APP
        },
        pageId = pageId,
        cellX = cellX,
        cellY = cellY,
        spanX = spanX,
        spanY = spanY,
        position = position,
        isDock = isDock,
        packageName = packageName,
        folderId = folderId,
    )

    private fun WorkspacePageEntity.toDomain(): WorkspacePage =
        WorkspacePage(id = id, pageIndex = pageIndex)

    companion object {
        private const val DOCK_SEED_COUNT = 4

        /**
         * Visible grid rows per page assumed by the seed layout. Excess
         * apps spill onto additional `page-N` rows instead of stacking
         * past the screen (ARCH-15).
         */
        private const val ROWS_PER_PAGE = 6
    }
}
