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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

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
     * DEV-01: application-scoped writer. UI code must never own the
     * coroutine a DB write runs in — a `rememberCoroutineScope()` dies with
     * the composition, so a save launched there is cancelled mid-flight the
     * moment the editor closes ("coroutine scope left the composition").
     * Writes go through [createAsync]/[updateAsync]/[deleteAsync]/
     * [setPinnedAsync]/[setArchivedAsync], which launch into THIS scope and
     * return immediately; the suspend API below stays for tests and
     * programmatic callers that need to await the result.
     */
    private val writeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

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

    // ---- DEV-01: fire-and-forget writers used by the UI ---------------------
    //
    // Each launches into [writeScope] (never the caller's composition scope)
    // and returns immediately, so closing the editor mid-save can no longer
    // cancel the write. Errors are delivered to [onError] (from a background
    // thread — the UI posts them to the main looper); success to [onSuccess].

    /** Persists a new note without tying the write to the caller's scope. */
    fun createAsync(
        title: String,
        body: String,
        folderLabel: String? = null,
        onSuccess: (Long) -> Unit = {},
        onError: (Throwable) -> Unit = {},
    ) {
        writeScope.launch {
            try {
                val id = dao.insert(NoteEntity(title = title, body = body, folderLabel = folderLabel))
                onSuccess(id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Throwable) {
                onError(failure)
            }
        }
    }

    /** Persists an edit without tying the write to the caller's scope. */
    fun updateAsync(
        note: NoteEntity,
        onSuccess: () -> Unit = {},
        onError: (Throwable) -> Unit = {},
    ) {
        writeScope.launch {
            try {
                dao.update(note.copy(updatedAtMs = System.currentTimeMillis()))
                onSuccess()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Throwable) {
                onError(failure)
            }
        }
    }

    /** Deletes a note without tying the write to the caller's scope. */
    fun deleteAsync(note: NoteEntity, onError: (Throwable) -> Unit = {}) {
        writeScope.launch {
            try {
                dao.delete(note)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Throwable) {
                onError(failure)
            }
        }
    }

    /** Pins/unpins a note without tying the write to the caller's scope. */
    fun setPinnedAsync(note: NoteEntity, pinned: Boolean, onError: (Throwable) -> Unit = {}) {
        updateAsync(note.copy(isPinned = pinned), onError = onError)
    }

    /**
     * Archives/unarchives a note without tying the write to the caller's
     * scope; [onSuccess] lets the UI react after the write is durable
     * (e.g. leave the Archived section after unarchiving — DEV-02).
     */
    fun setArchivedAsync(
        note: NoteEntity,
        archived: Boolean,
        onSuccess: () -> Unit = {},
        onError: (Throwable) -> Unit = {},
    ) {
        updateAsync(note.copy(isArchived = archived), onSuccess = onSuccess, onError = onError)
    }

    companion object {
        @Volatile
        private var instance: NotesRepository? = null

        fun getInstance(context: Context): NotesRepository =
            instance ?: synchronized(this) {
                instance ?: NotesRepository(context).also { instance = it }
            }
    }
}
