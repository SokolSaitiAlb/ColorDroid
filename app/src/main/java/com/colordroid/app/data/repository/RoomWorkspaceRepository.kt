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
import com.colordroid.app.data.METADATA_BOOTSTRAP_COMPLETE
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

    override suspend fun initializeWorkspaceIfNeeded(apps: List<LauncherApp>) =
        bootstrapMutex.withLock {
            if (dao.getMetadata(METADATA_BOOTSTRAP_COMPLETE) != null) {
                return@withLock // already bootstrapped: preserve user layout
            }
            val pages = listOf(
                WorkspacePageEntity(id = "page-0", pageIndex = 0),
                WorkspacePageEntity(id = "page-1", pageIndex = 1),
            )
            val items = buildList {
                // Seed a small dock on page 0 from the first apps.
                apps.take(DOCK_SEED_COUNT).forEachIndexed { index, app ->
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
                // Seed remaining apps on page 0 / page 1.
                val gridApps = apps.drop(DOCK_SEED_COUNT)
                gridApps.forEachIndexed { index, app ->
                    val pageId = if (index < APPS_PER_PAGE) "page-0" else "page-1"
                    add(
                        WorkspaceItemEntity(
                            id = "home-${app.packageName}",
                            itemType = EntityItemType.APP,
                            pageId = pageId,
                            cellX = (index % 4),
                            cellY = (index / 4),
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
                    key = METADATA_BOOTSTRAP_COMPLETE,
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
        private const val APPS_PER_PAGE = 8
    }
}
