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

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * DEV-02: exact-match search must return the note.
 *
 * The device FAIL (T06, bug 3) looked like a broken filter but the evidence
 * dumps proved the filter itself matched: the searches ran against the
 * ARCHIVED section (empty after unarchiving) while the note sat in Notes.
 * The fix keeps one shared, unit-tested filter for both sections and makes
 * the empty states name their section, so an empty section can never again
 * be reported as "No matches". This suite pins the filter contract.
 */
class NotesFilterTest {

    private val note = NoteEntity(
        id = 1L,
        title = "Phase",
        body = "Created on Pixel 8a during T06 validation.",
    )

    @Test
    fun exactTitleMatch_returnsTheNote() {
        val result = filterNotes(listOf(note), "Phase")

        assertThat(result).containsExactly(note)
    }

    @Test
    fun titleMatch_isCaseInsensitive() {
        val result = filterNotes(listOf(note), "phase")

        assertThat(result).containsExactly(note)
    }

    @Test
    fun bodySubstringMatch_returnsTheNote() {
        val result = filterNotes(listOf(note), "T06")

        assertThat(result).containsExactly(note)
    }

    @Test
    fun nonMatch_returnsEmpty() {
        val result = filterNotes(listOf(note), "zzz no match")

        assertThat(result).isEmpty()
    }

    @Test
    fun blankQuery_returnsAllNotes() {
        val other = NoteEntity(id = 2L, title = "Other", body = "b")

        val result = filterNotes(listOf(note, other), "   ")

        assertThat(result).containsExactly(note, other)
    }

    @Test
    fun emptyList_returnsEmpty_evenWithQuery() {
        assertThat(filterNotes(emptyList(), "Phase")).isEmpty()
    }
}
