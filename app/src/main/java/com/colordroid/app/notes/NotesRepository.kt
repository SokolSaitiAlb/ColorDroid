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

package com.colordroid.app.notes

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Local-first notes persistence (Phase 4).
 *
 * Notes are stored in a dedicated Room database, are never uploaded, and
 * export only through an explicit user action (SAF create-document). No
 * network permission is involved.
 */
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val folderLabel: String? = null,
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAtMs DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getNote(id: Long): NoteEntity?

    @Insert
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Delete
    suspend fun delete(note: NoteEntity)
}

@Database(entities = [NoteEntity::class], version = 1, exportSchema = true)
abstract class NotesDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao

    companion object {
        private const val NAME = "colordroid_notes.db"

        fun build(context: Context): NotesDatabase =
            Room.databaseBuilder(context.applicationContext, NotesDatabase::class.java, NAME)
                .build()
    }
}

/**
 * Domain-facing notes repository over [NotesDatabase].
 *
 * APP-16 / ARCH-26: app-scoped singleton built on the application
 * context, so every consumer shares one Room instance.
 */
class NotesRepository internal constructor(private val dao: NoteDao) {

    /**
     * Test seam (suite 6, Wave 3b): the production entry point keeps
     * building the disk-backed [NotesDatabase] from [context], while
     * tests inject a [NoteDao] backed by an in-memory database through
     * the private constructor.
     */
    constructor(context: Context) : this(NotesDatabase.build(context).noteDao())

    /** Observes non-archived notes, pinned first, newest first. */
    val notes: Flow<List<NoteEntity>> =
        dao.observeNotes().map { list -> list.filter { !it.isArchived } }

    /** Observes archived notes. */
    val archived: Flow<List<NoteEntity>> =
        dao.observeNotes().map { list -> list.filter { it.isArchived } }

    suspend fun create(title: String, body: String, folderLabel: String? = null): Long =
        withContext(Dispatchers.IO) {
            dao.insert(NoteEntity(title = title, body = body, folderLabel = folderLabel))
        }

    suspend fun update(note: NoteEntity) = withContext(Dispatchers.IO) {
        dao.update(note.copy(updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun delete(note: NoteEntity) = withContext(Dispatchers.IO) {
        dao.delete(note)
    }

    suspend fun setPinned(note: NoteEntity, pinned: Boolean) =
        update(note.copy(isPinned = pinned))

    suspend fun setArchived(note: NoteEntity, archived: Boolean) =
        update(note.copy(isArchived = archived))

    companion object {
        @Volatile
        private var instance: NotesRepository? = null

        fun getInstance(context: Context): NotesRepository =
            instance ?: synchronized(this) {
                instance ?: NotesRepository(context).also { instance = it }
            }
    }
}
