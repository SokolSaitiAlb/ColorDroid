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

package com.colordroid.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.colordroid.app.data.dao.WorkspaceDao
import com.colordroid.app.data.entity.FolderItemEntity
import com.colordroid.app.data.entity.WorkspaceFolderEntity
import com.colordroid.app.data.entity.WorkspaceItemEntity
import com.colordroid.app.data.entity.WorkspaceMetadataEntity
import com.colordroid.app.data.entity.WorkspacePageEntity

/**
 * Room database for launcher workspace persistence (Phase 2).
 *
 * Schema v1: pages, items (apps/folders/widget slots), folders, folder
 * items and bootstrap metadata. Migrations must be added when the schema
 * changes; exported schemas live under `app/schemas/`.
 */
@Database(
    entities = [
        WorkspacePageEntity::class,
        WorkspaceItemEntity::class,
        WorkspaceFolderEntity::class,
        FolderItemEntity::class,
        WorkspaceMetadataEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class LauncherDatabase : RoomDatabase() {

    abstract fun workspaceDao(): WorkspaceDao

    companion object {
        const val DATABASE_NAME = "colordroid_launcher.db"

        /** Stable key for the first-run bootstrap marker. */
        const val METADATA_BOOTSTRAP_COMPLETE = "workspace_bootstrap_complete"

        fun build(context: Context): LauncherDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                LauncherDatabase::class.java,
                DATABASE_NAME,
            ).build()

        /** In-memory database for tests and previews. */
        fun inMemory(context: Context): LauncherDatabase =
            Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                LauncherDatabase::class.java,
            ).build()
    }
}
