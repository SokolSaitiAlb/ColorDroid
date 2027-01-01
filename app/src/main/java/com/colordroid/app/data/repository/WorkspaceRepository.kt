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

import com.colordroid.app.launcher.LauncherApp
import com.colordroid.app.launcher.WorkspaceFolder
import com.colordroid.app.launcher.WorkspaceItem
import com.colordroid.app.launcher.WorkspacePage
import kotlinx.coroutines.flow.Flow

/**
 * Domain contract for launcher workspace persistence: pages, items,
 * folders and first-run bootstrap. Android-specific behavior lives in the
 * data-layer implementation.
 */
interface WorkspaceRepository {

    /** Observes ordered workspace pages. */
    fun observePages(): Flow<List<WorkspacePage>>

    /** Observes ordered workspace items (apps, folders, widget slots). */
    fun observeItems(): Flow<List<WorkspaceItem>>

    /** Observes folders. */
    fun observeFolders(): Flow<List<WorkspaceFolder>>

    /**
     * Runs the idempotent first-run bootstrap inside a Room transaction:
     * creates structural pages, seeds the dock and default apps only on a
     * fresh database, and preserves existing user layouts otherwise.
     *
     * ARCH-15: a call with an empty [apps] snapshot leaves the database
     * untouched (no bootstrap marker), so the next launch retries instead
     * of permanently committing an empty workspace. [gridColumns] is the
     * user-configured launcher column count when available; callers
     * without settings access pass the 4-column default.
     */
    suspend fun initializeWorkspaceIfNeeded(apps: List<LauncherApp>, gridColumns: Int = 4)

    /** Moves an item to new coordinates on the same page. */
    suspend fun moveItem(itemId: String, cellX: Int, cellY: Int)

    /** Adds an app to the workspace at the requested coordinates. */
    suspend fun addAppToWorkspace(app: LauncherApp, pageId: String, cellX: Int, cellY: Int)

    /** Removes a workspace item (never uninstalls the Android package). */
    suspend fun removeItem(itemId: String)

    /** Renames a folder. */
    suspend fun renameFolder(folderId: String, title: String)

    /** Deletes a folder and its references (its workspace item as well). */
    suspend fun deleteFolder(folderId: String)

    /** Adds an app to an existing folder. */
    suspend fun addAppToFolder(app: LauncherApp, folderId: String)

    /** Removes an app from a folder. */
    suspend fun removeAppFromFolder(itemId: String)
}
