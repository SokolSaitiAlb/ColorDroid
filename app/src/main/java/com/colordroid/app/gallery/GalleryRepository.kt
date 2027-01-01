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

package com.colordroid.app.gallery

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * MediaStore-backed gallery repository (Phase 4).
 *
 * Browses images and videos through the scoped-storage [MediaStore] API.
 * No broad storage permission is requested: media access uses the
 * runtime `READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` grants (Android 13+)
 * or legacy `READ_EXTERNAL_STORAGE`, and the photo picker is preferred
 * for user-driven selection. No cloud upload; all browsing is local.
 */
class GalleryRepository(private val context: Context) {

    /** A MediaStore-backed media item. */
    data class MediaItem(
        val id: Long,
        val uri: android.net.Uri,
        val displayName: String,
        val bucketDisplayName: String?,
        val dateAdded: Long,
        val isVideo: Boolean,
        val sizeBytes: Long,
    )

    /** Queries images from MediaStore, newest first. */
    suspend fun loadImages(): List<MediaItem> = withContext(Dispatchers.IO) {
        queryMedia(isVideo = false)
    }

    /** Queries videos from MediaStore, newest first. */
    suspend fun loadVideos(): List<MediaItem> = withContext(Dispatchers.IO) {
        queryMedia(isVideo = true)
    }

    /** Groups items into albums (buckets). */
    fun groupByAlbum(items: List<MediaItem>): Map<String, List<MediaItem>> =
        items.groupBy { it.bucketDisplayName ?: "Unknown" }

    /**
     * Projection seam (suite 7, Wave 3b): the exact columns the gallery
     * requests from MediaStore, so a test can assert the repository
     * reads only these (no location/exif) columns.
     */
    internal fun mediaProjection(): Array<String> = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
        MediaStore.MediaColumns.DATE_ADDED,
        MediaStore.MediaColumns.SIZE,
    )

    private fun queryMedia(isVideo: Boolean): List<MediaItem> {
        val collection = if (isVideo) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        }
        val projection = mediaProjection()
        return runCatching {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                "${MediaStore.MediaColumns.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val bucketIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
                val dateIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
                val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                buildList {
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idIdx)
                        add(
                            MediaItem(
                                id = id,
                                uri = ContentUris.withAppendedId(collection, id),
                                displayName = cursor.getString(nameIdx) ?: "",
                                bucketDisplayName = cursor.getString(bucketIdx),
                                dateAdded = cursor.getLong(dateIdx),
                                isVideo = isVideo,
                                sizeBytes = cursor.getLong(sizeIdx),
                            ),
                        )
                    }
                }
            } ?: emptyList()
        }.getOrDefault(emptyList())
    }
}


