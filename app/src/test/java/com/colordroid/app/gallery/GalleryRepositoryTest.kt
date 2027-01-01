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

package com.colordroid.app.gallery

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver
import org.robolectric.fakes.BaseCursor

/**
 * P2 suite for the MediaStore-backed gallery repository (Phase 0.4,
 * suite 7).
 *
 * Feeds the repository a fake cursor through ShadowContentResolver and
 * asserts the projection seam exactness, row mapping, URI construction
 * and album grouping. `DATE_ADDED DESC` ordering is enforced by the SQL
 * query itself, not the fake cursor, so the tests feed rows in the
 * order the fake returns them.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GalleryRepositoryTest {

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
    private lateinit var repository: GalleryRepository
    private val imagesUri: Uri =
        MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    private val videosUri: Uri =
        MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        repository = GalleryRepository(context)
    }

    /** A ContentProvider stub returning a fixed cursor for any query. */
    private class StubMediaProvider(private val cursor: Cursor?) : ContentProvider() {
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

    /**
     * Registers the fake cursor for the MediaStore authority. Robolectric
     * installs a default FakeMediaProvider for `content://media`, so the
     * fake must be registered as a provider to be consulted at all
     * (setCursor alone is shadowed by the default provider).
     */
    private fun registerMediaCursor(cursor: Cursor) {
        ShadowContentResolver.registerProviderInternal("media", StubMediaProvider(cursor))
    }

    private fun mediaCursor(vararg rows: Array<Any?>) = FakeCursor(
        android.database.MatrixCursor(
            arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
                MediaStore.MediaColumns.DATE_ADDED,
                MediaStore.MediaColumns.SIZE,
            ),
        ).apply { rows.forEach { addRow(it) } },
    )

    // ---- Projection seam -------------------------------------------------------

    @Test
    fun projection_requestsOnlyTheFiveExpectedColumns() {
        // Privacy contract: no latitude/longitude/exif columns are ever
        // requested from MediaStore.
        val projection = repository.mediaProjection().toList()

        assertThat(projection).containsExactly(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
            MediaStore.MediaColumns.DATE_ADDED,
            MediaStore.MediaColumns.SIZE,
        ).inOrder()
    }

    // ---- Row mapping --------------------------------------------------------------

    @Test
    fun loadImages_mapsCursorRowsToMediaItems() = runTest {
        registerMediaCursor(
            mediaCursor(
                arrayOf(11L, "shot1.png", "Camera", 100L, 2048L),
                arrayOf(12L, "shot2.png", "Screenshots", 200L, 4096L),
            ),
        )

        val items = repository.loadImages()

        assertThat(items).hasSize(2)
        val first = items[0]
        assertThat(first.id).isEqualTo(11L)
        assertThat(first.displayName).isEqualTo("shot1.png")
        assertThat(first.bucketDisplayName).isEqualTo("Camera")
        assertThat(first.dateAdded).isEqualTo(100L)
        assertThat(first.sizeBytes).isEqualTo(2048L)
        assertThat(first.isVideo).isFalse()
        assertThat(first.uri).isEqualTo(Uri.withAppendedPath(imagesUri, "11"))
        assertThat(items[1].uri).isEqualTo(Uri.withAppendedPath(imagesUri, "12"))
    }

    @Test
    fun loadVideos_marksItemsAsVideoAndUsesVideoCollection() = runTest {
        registerMediaCursor(mediaCursor(arrayOf(21L, "clip.mp4", "Camera", 300L, 999999L)),
        )

        val items = repository.loadVideos()

        assertThat(items).hasSize(1)
        val item = items.single()
        assertThat(item.isVideo).isTrue()
        assertThat(item.uri).isEqualTo(Uri.withAppendedPath(videosUri, "21"))
        assertThat(item.uri.path).contains("video")
    }

    @Test
    fun loadImages_nullBucketMapsToNull_notEmptyString() = runTest {
        registerMediaCursor(mediaCursor(arrayOf(31L, "orphan.png", null, 400L, 128L)),
        )

        val items = repository.loadImages()

        assertThat(items.single().bucketDisplayName).isNull()
    }

    @Test
    fun loadImages_whenNoCursorRegistered_returnsEmptyListInsteadOfCrashing() = runTest {
        // No shadow cursor registered: MediaStore.query returns null and
        // the repository degrades to an empty gallery.
        assertThat(repository.loadImages()).isEmpty()
        assertThat(repository.loadVideos()).isEmpty()
    }

    // ---- Album grouping ---------------------------------------------------------------

    @Test
    fun groupByAlbum_nullBucketFallsBackToUnknown() {
        val items = listOf(
            item(id = 1, bucket = null),
            item(id = 2, bucket = null),
            item(id = 3, bucket = "Camera"),
        )

        val albums = repository.groupByAlbum(items)

        assertThat(albums.keys).containsExactly("Unknown", "Camera")
        assertThat(albums.getValue("Unknown")).hasSize(2)
        assertThat(albums.getValue("Camera")).hasSize(1)
    }

    @Test
    fun groupByAlbum_groupsByBucketName() {
        val items = listOf(
            item(id = 1, bucket = "Camera"),
            item(id = 2, bucket = "Screenshots"),
            item(id = 3, bucket = "Camera"),
        )

        val albums = repository.groupByAlbum(items)

        assertThat(albums.getValue("Camera").map { it.id }).containsExactly(1L, 3L)
        assertThat(albums.getValue("Screenshots").map { it.id }).containsExactly(2L)
    }

    private fun item(id: Long, bucket: String?) = GalleryRepository.MediaItem(
        id = id,
        uri = Uri.withAppendedPath(imagesUri, id.toString()),
        displayName = "img$id.png",
        bucketDisplayName = bucket,
        dateAdded = id,
        isVideo = false,
        sizeBytes = 10L,
    )
}

