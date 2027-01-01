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

package com.colordroid.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.colordroid.app.data.entity.FolderItemEntity
import com.colordroid.app.data.entity.WorkspaceFolderEntity
import com.colordroid.app.data.entity.WorkspaceItemEntity
import com.colordroid.app.data.entity.WorkspaceMetadataEntity
import com.colordroid.app.data.entity.WorkspacePageEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data access for launcher workspace pages, items, folders and metadata.
 */
@Dao
interface WorkspaceDao {

    // ---- Pages ------------------------------------------------------------

    @Query("SELECT * FROM workspace_pages ORDER BY pageIndex")
    fun observePages(): Flow<List<WorkspacePageEntity>>

    @Query("SELECT * FROM workspace_pages ORDER BY pageIndex")
    suspend fun getPages(): List<WorkspacePageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPages(pages: List<WorkspacePageEntity>)

    @Query("DELETE FROM workspace_pages WHERE id = :pageId")
    suspend fun deletePage(pageId: String)

    @Query("DELETE FROM workspace_pages")
    suspend fun clearPages()

    /** Deletes a page and every item placed on it (ARCH-14 cascade). */
    @Transaction
    suspend fun deletePageCascade(pageId: String) {
        clearItemsForPage(pageId)
        deletePage(pageId)
    }

    // ---- Items ------------------------------------------------------------

    @Query("SELECT * FROM workspace_items ORDER BY position")
    fun observeItems(): Flow<List<WorkspaceItemEntity>>

    @Query("SELECT * FROM workspace_items ORDER BY position")
    suspend fun getItems(): List<WorkspaceItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<WorkspaceItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: WorkspaceItemEntity)

    @Update
    suspend fun updateItem(item: WorkspaceItemEntity)

    @Query("DELETE FROM workspace_items WHERE id = :itemId")
    suspend fun deleteItem(itemId: String)

    @Query("DELETE FROM workspace_items")
    suspend fun clearItems()

    @Query("DELETE FROM workspace_items WHERE pageId = :pageId")
    suspend fun clearItemsForPage(pageId: String)

    // ---- Folders ----------------------------------------------------------

    @Query("SELECT * FROM workspace_folders ORDER BY title")
    fun observeFolders(): Flow<List<WorkspaceFolderEntity>>

    @Query("SELECT * FROM workspace_folders WHERE id = :folderId")
    suspend fun getFolder(folderId: String): WorkspaceFolderEntity?

    @Query("SELECT * FROM workspace_folders ORDER BY title")
    suspend fun getFolders(): List<WorkspaceFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: WorkspaceFolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolders(folders: List<WorkspaceFolderEntity>)

    @Query("DELETE FROM workspace_folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: String)

    @Query("DELETE FROM workspace_folders")
    suspend fun clearFolders()

    // ---- Folder items -----------------------------------------------------

    @Query("SELECT * FROM folder_items WHERE folderId = :folderId ORDER BY position")
    suspend fun getFolderItems(folderId: String): List<FolderItemEntity>

    @Query("SELECT * FROM folder_items ORDER BY position")
    suspend fun getAllFolderItems(): List<FolderItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolderItems(items: List<FolderItemEntity>)

    @Query("DELETE FROM folder_items WHERE id = :itemId")
    suspend fun deleteFolderItem(itemId: String)

    @Query("DELETE FROM folder_items WHERE folderId = :folderId")
    suspend fun clearFolderItems(folderId: String)

    @Query("DELETE FROM folder_items")
    suspend fun clearAllFolderItems()

    // ---- Metadata ---------------------------------------------------------

    @Query("SELECT * FROM workspace_metadata WHERE `key` = :key")
    suspend fun getMetadata(key: String): WorkspaceMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMetadata(entry: WorkspaceMetadataEntity)

    // ---- Transactions -----------------------------------------------------

    /**
     * Atomically replaces the whole workspace contents. Used for
     * first-run bootstrap and for layout restore.
     *
     * ARCH-14: clears all four content tables (items, folder items,
     * folders, pages) — not just items+pages — so a restore can never
     * leave stale folder rows behind. Deletion order respects the
     * items→folders FK and insert order re-creates parents first.
     */
    @Transaction
    suspend fun replaceWorkspace(
        pages: List<WorkspacePageEntity>,
        items: List<WorkspaceItemEntity>,
        folders: List<WorkspaceFolderEntity>,
        folderItems: List<FolderItemEntity>,
    ) {
        clearItems()
        clearAllFolderItems()
        clearFolders()
        clearPages()
        insertPages(pages)
        insertFolders(folders)
        insertItems(items)
        insertFolderItems(folderItems)
    }
}
