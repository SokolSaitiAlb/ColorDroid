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

package com.colordroid.app.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Item type discriminators for [WorkspaceItemEntity]. */
object WorkspaceItemType {
    const val APP = "app"
    const val FOLDER = "folder"

    /**
     * Reserved for a future widget phase (ADR-003). Rendered as an empty
     * slot until real widget hosting is implemented; never labeled as
     * widget support while the host does not exist.
     */
    const val WIDGET = "widget"
}

/**
 * An item placed on a workspace page (app shortcut, folder, or reserved
 * widget slot) at grid coordinates [cellX]/[cellY] with a [spanX]x[spanY]
 * footprint.
 *
 * Dock items use their own coordinate space ([isDock] = true).
 *
 * Schema constraints (ARCH-14):
 * - [folderId] has a real FK to `workspace_folders.id` with CASCADE
 *   delete, so a folder deletion can never strand item rows.
 * - [pageId] deliberately has **no** FK: layout restore and bootstrap
 *   write items and pages in one transaction whose ordering must not be
 *   constrained by FK evaluation against not-yet-inserted parent rows.
 *   Integrity of pageId is owned by the repository layer instead.
 */
@Entity(
    tableName = "workspace_items",
    foreignKeys = [
        ForeignKey(
            entity = WorkspaceFolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("pageId"),
        Index("folderId"),
    ],
)
data class WorkspaceItemEntity(
    @PrimaryKey val id: String,
    /** One of [WorkspaceItemType]. */
    val itemType: String,
    val pageId: String,
    val cellX: Int,
    val cellY: Int,
    val spanX: Int,
    val spanY: Int,
    /** Stable ordering position within the page/dock. */
    val position: Int,
    /** True when the item lives in the persistent dock row. */
    val isDock: Boolean,
    /** Package name for [WorkspaceItemType.APP] items. */
    val packageName: String?,
    /** Folder id for [WorkspaceItemType.FOLDER] items. */
    val folderId: String?,
)
