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

package com.colordroid.app.notes

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * P1 suite for the notes repository (Phase 0.4, suite 6).
 *
 * Runs against an in-memory [NotesDatabase] injected through the
 * repository's test seam. Asserts CRUD, the pinned-first/newest-first
 * ordering contract, the archived/active flow split, and that save
 * failures propagate to the caller — the UI's runCatching wrap is what
 * surfaces them (APP-05 / N-4), so the repository must never swallow a
 * write error silently.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotesRepositoryTest {

    private lateinit var database: NotesDatabase
    private lateinit var dao: NoteDao
    private lateinit var repository: NotesRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, NotesDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.noteDao()
        repository = NotesRepository(dao)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun newNote(
        title: String,
        body: String = "body of $title",
        pinned: Boolean = false,
    ): Long {
        val id = repository.create(title = title, body = body)
        if (pinned) {
            dao.getNote(id)?.let { repository.setPinned(it, true) }
        }
        return id
    }

    private suspend fun refreshTimestamps(vararg idsAndTimes: Pair<Long, Long>) {
        idsAndTimes.forEach { (id, time) ->
            dao.getNote(id)?.let { dao.update(it.copy(updatedAtMs = time)) }
        }
    }

    // ---- CRUD -----------------------------------------------------------------

    @Test
    fun create_assignsAutoId_andPersistsContent() = runTest {
        val id = repository.create(title = "Groceries", body = "milk, eggs")

        assertThat(id).isGreaterThan(0)
        val stored = dao.getNote(id)
        assertThat(stored?.title).isEqualTo("Groceries")
        assertThat(stored?.body).isEqualTo("milk, eggs")
        assertThat(stored?.isArchived).isFalse()
        assertThat(stored?.isPinned).isFalse()
    }

    @Test
    fun update_editsTitleAndBody() = runTest {
        val id = repository.create(title = "Draft", body = "v1")

        dao.getNote(id)?.let { repository.update(it.copy(title = "Final", body = "v2")) }

        val stored = dao.getNote(id)
        assertThat(stored?.title).isEqualTo("Final")
        assertThat(stored?.body).isEqualTo("v2")
    }

    @Test
    fun delete_removesTheNote() = runTest {
        val id = newNote("Disposable")

        repository.delete(dao.getNote(id)!!)

        assertThat(dao.getNote(id)).isNull()
        assertThat(repository.notes.first()).isEmpty()
    }

    @Test
    fun update_nonExistentNote_isANoOpNotACrash() = runTest {
        val phantom = NoteEntity(id = 98765L, title = "ghost", body = "ghost")

        repository.update(phantom)

        assertThat(dao.getNote(98765L)).isNull()
    }

    // ---- Ordering ----------------------------------------------------------------

    @Test
    fun observeNotes_ordersPinnedFirstThenNewestFirst() = runTest {
        val a = newNote("A")
        val b = newNote("B")
        val c = newNote("C", pinned = true)
        // Deterministic timestamps: two rapid creates can share a
        // millisecond, so the test pins them explicitly.
        refreshTimestamps(a to 1_000L, b to 3_000L, c to 2_000L)

        val order = repository.notes.first().map { it.title }

        // Pinned C first; then unpinned by updatedAtMs DESC: B(3000), A(1000).
        assertThat(order).containsExactly("C", "B", "A").inOrder()
    }

    @Test
    fun observeNotes_emptyDatabase_emitsEmptyList() = runTest {
        assertThat(repository.notes.first()).isEmpty()
    }

    // ---- Archive split flows --------------------------------------------------------

    @Test
    fun archive_movesNoteBetweenActiveAndArchivedFlows() = runTest {
        val a = newNote("Keep")
        val b = newNote("File away")
        refreshTimestamps(a to 1_000L, b to 2_000L)

        repository.setArchived(dao.getNote(b)!!, true)

        assertThat(repository.notes.first().map { it.title }).containsExactly("Keep")
        assertThat(repository.archived.first().map { it.title }).containsExactly("File away")

        repository.setArchived(dao.getNote(b)!!, false)

        assertThat(repository.notes.first().map { it.title }).containsExactly("Keep", "File away")
        assertThat(repository.archived.first()).isEmpty()
    }

    @Test
    fun archived_notesAreExcludedFromTheActiveFlow() = runTest {
        val a = newNote("Active")
        val b = newNote("Archived", pinned = true)
        refreshTimestamps(a to 1_000L, b to 2_000L)
        repository.setArchived(dao.getNote(b)!!, true)

        val active = repository.notes.first()

        // Even a pinned archived note must not leak into the active flow.
        assertThat(active.map { it.title }).containsExactly("Active")
        assertThat(active.first().isArchived).isFalse()
    }

    // ---- Pin / archive timestamp refresh ----------------------------------------------

    @Test
    fun setPinned_refreshesTheTimestamp() = runTest {
        val id = newNote("Pin me")
        refreshTimestamps(id to 1_000L)

        repository.setPinned(dao.getNote(id)!!, true)

        val stored = dao.getNote(id)!!
        assertThat(stored.isPinned).isTrue()
        assertThat(stored.updatedAtMs).isGreaterThan(1_000L)
    }

    @Test
    fun setArchived_refreshesTheTimestamp() = runTest {
        val id = newNote("Archive me")
        refreshTimestamps(id to 1_000L)

        repository.setArchived(dao.getNote(id)!!, true)

        val stored = dao.getNote(id)!!
        assertThat(stored.isArchived).isTrue()
        assertThat(stored.updatedAtMs).isGreaterThan(1_000L)
    }

    // ---- APP-05 / N-4: save failures surface, never silently swallow --------------------

    @Test
    fun saveFailure_afterDatabaseClose_propagatesToCallerForUiSurfacing() = runTest {
        // The UI wraps repository writes in runCatching and surfaces the
        // failure with onError(...) (APP-05). That contract requires the
        // repository to PROPAGATE write errors; this test asserts the
        // exception surfaces as a catchable error state, not a crash and
        // not a silent swallow.
        database.close()

        val thrown = try {
            repository.create(title = "Doomed", body = "unwritable")
            null
        } catch (expected: Exception) {
            expected
        }

        assertThat(thrown).isNotNull()
    }

    // ---- DEV-01: UI writes survive the caller's composition scope --------------------

    // These tests await REAL work on the repository's Dispatchers.IO writer
    // scope, so they use runBlocking (real time) — runTest's virtual clock
    // would elapse any withTimeout instantly without the IO write landing.

    @Test
    fun createAsync_persistsEvenWhenTheCallerScopeIsCancelled() = runBlocking {
        // The device FAIL (T06, bug 1): the save coroutine lived in a
        // rememberCoroutineScope that died with the editor dialog, so the
        // write was cancelled mid-flight. createAsync launches into the
        // repository's own application scope instead — cancelling the caller
        // immediately after the call must NOT cancel the write.
        val callerScope = CoroutineScope(Dispatchers.Default)
        val callerJob = callerScope.launch(start = CoroutineStart.UNDISPATCHED) {
            repository.createAsync(title = "Survivor", body = "kept")
        }

        callerJob.cancelAndJoin()

        withTimeout(5_000) { awaitNoteWithTitle("Survivor") }
        callerScope.cancel()
    }

    @Test
    fun createAsync_reportsWriteFailureThroughOnError_notToTheCaller() = runBlocking {
        // The write failure comes from a DAO whose insert always throws —
        // deterministic (a closed Robolectric in-memory DB can block the
        // second connection instead of throwing on the async path).
        val failingDao = object : NoteDao {
            override fun observeNotes(): Flow<List<NoteEntity>> = flowOf(emptyList())
            override suspend fun getNote(id: Long): NoteEntity? = null
            override suspend fun insert(note: NoteEntity): Long =
                throw IllegalStateException("doomed")

            override suspend fun update(note: NoteEntity) = throw IllegalStateException("doomed")
            override suspend fun delete(note: NoteEntity) = throw IllegalStateException("doomed")
        }
        val doomedRepository = NotesRepository(failingDao)

        val reported = CompletableDeferred<Throwable?>()
        val callerScope = CoroutineScope(Dispatchers.Default)
        val callerJob = callerScope.launch(start = CoroutineStart.UNDISPATCHED) {
            doomedRepository.createAsync(
                title = "Doomed",
                body = "unwritable",
                onError = { reported.complete(it) },
            )
        }
        callerJob.cancelAndJoin()

        val thrown = withTimeout(5_000) { reported.await() }

        assertThat(thrown).isInstanceOf(IllegalStateException::class.java)
        callerScope.cancel()
    }

    @Test
    fun updateAsync_reportsSuccessThroughOnSuccess() = runBlocking {
        val id = newNote("Editable")
        val note = dao.getNote(id)!!

        val saved = CompletableDeferred<Unit>()
        val callerScope = CoroutineScope(Dispatchers.Default)
        val callerJob = callerScope.launch(start = CoroutineStart.UNDISPATCHED) {
            // No suspension in the caller body before updateAsync: the whole
            // point is that the WRITE leaves the caller's scope immediately.
            repository.updateAsync(
                note = note.copy(title = "Edited"),
                onSuccess = { saved.complete(Unit) },
            )
        }
        callerJob.cancelAndJoin()

        withTimeout(5_000) { saved.await() }

        assertThat(dao.getNote(id)?.title).isEqualTo("Edited")
        callerScope.cancel()
    }

    /**
     * Polls the notes flow on real time (each [kotlinx.coroutines.flow.first]
     * re-runs the query), so the assertion never depends on Room's
     * invalidation-tracker re-emission timing under Robolectric.
     */
    private suspend fun awaitNoteWithTitle(title: String): List<NoteEntity> {
        var notes: List<NoteEntity> = emptyList()
        while (notes.none { it.title == title }) {
            notes = repository.notes.first()
            if (notes.none { it.title == title }) {
                delay(50)
            }
        }
        return notes
    }
}
