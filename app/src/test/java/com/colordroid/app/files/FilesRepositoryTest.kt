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

package com.colordroid.app.files

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver
import org.robolectric.fakes.BaseCursor

/**
 * P2 suite for the SAF-backed files repository (Phase 0.4, suite 8).
 *
 * Intent builders are tested directly; SAF listing runs against a fake
 * cursor on the shadow ContentResolver. `storageOverview()` is NOT RUN
 * in this suite on purpose: it reads real block-device statistics
 * (StatFs on the host storage path), which is device-bound behavior the
 * Robolectric environment cannot meaningfully fake.
 *
 * SEC-05 fixed: `buildShareIntent` now attaches the READ grant flag to the
 * chooser wrapper as well as the inner SEND intent, and `buildOpenIntent`
 * carries FLAG_ACTIVITY_NEW_TASK. The tests assert the fixed contract.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FilesRepositoryTest {

    /** Fake cursor that delegates to a MatrixCursor but extends BaseCursor. */
    private class FakeCursor(private val delegate: Cursor) : BaseCursor() {
        override fun getCount(): Int = delegate.count
        override fun getPosition(): Int = delegate.position
        override fun move(offset: Int): Boolean = delegate.move(offset)
        override fun moveToPosition(position: Int): Boolean = delegate.moveToPosition(position)

        override fun moveToFirst(): Boolean = delegate.moveToFirst()
        override fun moveToLast(): Boolean = delegate.moveToLast()
        override fun moveToNext(): Boolean = delegate.moveToNext()
        override fun moveToPrevious(): Boolean = delegate.moveToPrevious()
        override fun isFirst(): Boolean = delegate.isFirst
        override fun isLast(): Boolean = delegate.isLast
        override fun isBeforeFirst(): Boolean = delegate.isBeforeFirst
        override fun isAfterLast(): Boolean = delegate.isAfterLast
        override fun getColumnIndex(columnName: String?): Int = delegate.getColumnIndex(columnName)
        override fun getColumnIndexOrThrow(columnName: String?): Int =
            delegate.getColumnIndexOrThrow(columnName)

        override fun getColumnName(columnIndex: Int): String = delegate.getColumnName(columnIndex)
        override fun getColumnNames(): Array<String> = delegate.columnNames
        override fun getColumnCount(): Int = delegate.columnCount
        override fun getString(columnIndex: Int): String? = delegate.getString(columnIndex)
        override fun getLong(columnIndex: Int): Long = delegate.getLong(columnIndex)
        override fun close() {
            delegate.close()
        }
    }

    private lateinit var context: Context
    private lateinit var repository: FilesRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        repository = FilesRepository(context)
    }

    /** A ContentProvider stub returning a fixed cursor for any query. */
    private class StubDocumentsProvider(private val cursor: Cursor?) : ContentProvider() {
        override fun onCreate(): Boolean = true
        override fun query(
            uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?,
        ): Cursor? = cursor

        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, args: Array<out String>?): Int = 0
        override fun update(
            uri: Uri,
            values: ContentValues?,
            selection: String?,
            args: Array<out String>?,
        ): Int = 0
    }

    /** Registers the fake SAF cursor under the fake documents authority. */
    private fun registerDocumentsCursor(authority: String, cursor: Cursor) {
        ShadowContentResolver.registerProviderInternal(authority, StubDocumentsProvider(cursor))
    }

    private fun entry(
        name: String = "report.pdf",
        isDirectory: Boolean = false,
        mimeType: String = "application/pdf",
        sizeBytes: Long = 1234L,
    ) = FilesRepository.FileEntry(
        uri = Uri.parse("content://com.example.docs/document/doc-$name"),
        name = name,
        isDirectory = isDirectory,
        sizeBytes = sizeBytes,
        lastModified = 42L,
        mimeType = mimeType,
    )

    // ---- buildOpenIntent --------------------------------------------------------

    @Test
    fun buildOpenIntent_directoryReturnsNull() {
        val dir = entry(name = "Documents", isDirectory = true, mimeType = "vnd.android.document/directory")

        assertThat(repository.buildOpenIntent(dir)).isNull()
    }

    @Test
    fun buildOpenIntent_fileIsViewIntentWithGrantRead() {
        val file = entry()

        val intent = repository.buildOpenIntent(file)

        assertThat(intent).isNotNull()
        assertThat(intent!!.action).isEqualTo(Intent.ACTION_VIEW)
        assertThat(intent.data).isEqualTo(file.uri)
        assertThat(intent.type).isEqualTo("application/pdf")
        assertThat(
            intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION,
        ).isEqualTo(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        // SEC-05: the overlay-launched screen can start the viewer without
        // an activity context.
        assertThat(
            intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK,
        ).isEqualTo(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    // ---- buildShareIntent ----------------------------------------------------------

    @Test
    fun buildShareIntent_isChooserAroundSendIntent() {
        val file = entry(name = "photo.jpg", mimeType = "image/jpeg")

        val chooser = repository.buildShareIntent(file)

        assertThat(chooser.action).isEqualTo(Intent.ACTION_CHOOSER)
        val inner = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertThat(inner).isNotNull()
        assertThat(inner!!.action).isEqualTo(Intent.ACTION_SEND)
        assertThat(inner.type).isEqualTo("image/jpeg")
        assertThat(
            inner.getParcelableExtra<Uri>(Intent.EXTRA_STREAM),
        ).isEqualTo(file.uri)
        // Grant must live on the inner intent (the one recipients see).
        assertThat(
            inner.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION,
        ).isEqualTo(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        // SEC-05 fixed: the chooser wrapper itself now carries the grant
        // flag too, so recipients resolved against it keep document access.
        assertThat(
            chooser.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION,
        ).isEqualTo(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    // ---- SAF listing via shadow ContentResolver -------------------------------------

    @Test
    fun listChildren_mapsDocumentRows() {
        val treeUri = DocumentsContract.buildTreeDocumentUri("com.example.provider", "primary:Docs")
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            DocumentsContract.getTreeDocumentId(treeUri),
        )
        val cursor = FakeCursor(
            android.database.MatrixCursor(
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                    DocumentsContract.Document.COLUMN_SIZE,
                    DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                ),
            ).apply {
                addRow(arrayOf("doc-a", "Notes", "vnd.android.document/directory", 0L, 1L))
                addRow(arrayOf("doc-b", "readme.txt", "text/plain", 100L, 2L))
            },
        )
        registerDocumentsCursor("com.example.provider", cursor)

        val entries = repository.listChildren(treeUri)

        assertThat(entries).hasSize(2)
        val (first, second) = entries
        assertThat(first.name).isEqualTo("Notes")
        assertThat(first.isDirectory).isTrue()
        assertThat(first.mimeType).isEqualTo("vnd.android.document/directory")
        assertThat(first.sizeBytes).isEqualTo(0L)
        assertThat(first.uri).isEqualTo(
            DocumentsContract.buildDocumentUriUsingTree(treeUri, "doc-a"),
        )
        assertThat(second.name).isEqualTo("readme.txt")
        assertThat(second.isDirectory).isFalse()
        assertThat(second.sizeBytes).isEqualTo(100L)
        assertThat(second.uri).isEqualTo(
            DocumentsContract.buildDocumentUriUsingTree(treeUri, "doc-b"),
        )
    }

    @Test
    fun listChildren_whenNothingIsRegistered_returnsEmptyListInsteadOfCrashing() {
        val treeUri = DocumentsContract.buildTreeDocumentUri("com.example.provider", "primary:Empty")

        assertThat(repository.listChildren(treeUri)).isEmpty()
    }

    // ---- storageOverview: intentionally NOT RUN ---------------------------------------
    // storageOverview() reads StatFs statistics for the host storage
    // path; Robolectric cannot fake block-device geometry meaningfully,
    // so this suite pins no assertion for it (auditor C: skip on JVM).
}
