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

package com.colordroid.app.launcher

import com.colordroid.app.data.entity.WorkspaceItemType

/**
 * Domain models for the launcher workspace (pages, items, folders).
 *
 * These are the UI-facing projections of the Room entities; the data layer
 * owns conversion. The UI never touches Room entities directly.
 */

/** A workspace page. */
data class WorkspacePage(
    val id: String,
    val pageIndex: Int,
)

/** Discriminators mirroring [WorkspaceItemType]. */
enum class WorkspaceItemType { APP, FOLDER, WIDGET }

/**
 * An item on a workspace page: app shortcut, folder reference, or
 * reserved widget slot (empty until real widget hosting is implemented).
 */
data class WorkspaceItem(
    val id: String,
    val type: WorkspaceItemType,
    val pageId: String,
    val cellX: Int,
    val cellY: Int,
    val spanX: Int,
    val spanY: Int,
    val position: Int,
    val isDock: Boolean,
    val packageName: String?,
    val folderId: String?,
)

/**
 * A user folder and its resolved, currently-installed app references.
 * Uninstalled references are dropped when resolving.
 */
data class WorkspaceFolder(
    val id: String,
    val title: String,
    val accentColorArgb: Int?,
    val apps: List<LauncherApp>,
)
