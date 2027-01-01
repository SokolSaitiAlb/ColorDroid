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

package com.colordroid.app.files

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.StatFs
import android.provider.DocumentsContract

/**
 * SAF-backed file repository (Phase 4).
 *
 * All file access is consent-based through the Storage Access Framework:
 * the user grants a document tree with
 * [android.content.Intent.ACTION_OPEN_DOCUMENT_TREE], and every operation
 * operates within that granted URI. No broad storage permission is
 * requested; `MANAGE_EXTERNAL_STORAGE` is never used.
 */
class FilesRepository(private val context: Context) {

    /** A file or directory inside a granted document tree. */
    data class FileEntry(
        val uri: Uri,
        val name: String,
        val isDirectory: Boolean,
        val sizeBytes: Long,
        val lastModified: Long,
        val mimeType: String,
    )

    /** Reads storage volumes overview (no permission needed). */
    data class StorageVolumeInfo(
        val label: String,
        val totalBytes: Long,
        val availableBytes: Long,
    )

    /** Lists the direct children of the granted tree root. */
    fun listChildren(treeUri: Uri): List<FileEntry> = runCatching {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            // Tree URIs (ACTION_OPEN_DOCUMENT_TREE results) carry a "tree"
            // path segment; getDocumentId would throw for them and the
            // listing would always be empty (found by suite 8).
            DocumentsContract.getTreeDocumentId(treeUri),
        )
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val sizeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)
            val modifiedIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            buildList {
                while (cursor.moveToNext()) {
                    val docId = cursor.getString(idIdx)
                    val mime = cursor.getString(mimeIdx)
                    add(
                        FileEntry(
                            uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId),
                            name = cursor.getString(nameIdx) ?: "",
                            isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR,
                            sizeBytes = cursor.getLong(sizeIdx),
                            lastModified = cursor.getLong(modifiedIdx),
                            mimeType = mime,
                        ),
                    )
                }
            }
        } ?: emptyList()
    }.getOrDefault(emptyList())

    /**
     * Reads the primary storage volume overview through [StorageManager] /
     * [StorageVolume] (SEC-05/ARCH-22: the deprecated
     * `Environment.getExternalStorageDirectory()` call is gone from the
     * modern path; pre-API 30 keeps a legacy primary fallback because
     * [StorageVolume.getDirectory] did not exist yet).
     */
    fun storageOverview(): StorageVolumeInfo = runCatching {
        val storageManager =
            context.getSystemService(Context.STORAGE_SERVICE) as android.os.storage.StorageManager
        val volumes = storageManager.storageVolumes
        val volume = volumes.firstOrNull { it.isPrimary } ?: volumes.firstOrNull()
        if (volume == null) {
            return@runCatching StorageVolumeInfo("Internal storage", 0L, 0L)
        }
        // API 30+ exposes the volume mount point directly; legacy devices
        // only ever exposed the primary path this way.
        val statFile: java.io.File? = if (Build.VERSION.SDK_INT >= 30) {
            volume.directory
        } else {
            @Suppress("DEPRECATION")
            android.os.Environment.getExternalStorageDirectory()
        }
        if (statFile == null) {
            return@runCatching StorageVolumeInfo(volumeLabel(volumes.size), 0L, 0L)
        }
        val stat = StatFs(statFile.path)
        StorageVolumeInfo(
            label = volumeLabel(volumes.size),
            totalBytes = stat.totalBytes,
            availableBytes = stat.availableBytes,
        )
    }.getOrDefault(
        StorageVolumeInfo("Internal storage", 0L, 0L),
    )

    /** Single-volume stays the honest "Internal storage"; multi-volume uses the system label. */
    private fun volumeLabel(volumeCount: Int): String {
        if (volumeCount <= 1) return "Internal storage"
        return if (Build.VERSION.SDK_INT >= 28) {
            val storageManager =
                context.getSystemService(Context.STORAGE_SERVICE) as android.os.storage.StorageManager
            val volume = storageManager.storageVolumes.firstOrNull { it.isPrimary }
            volume?.getDescription(context) ?: "Internal storage"
        } else {
            "Internal storage"
        }
    }

    /** Builds a MIME-aware open intent for the given entry. */
    fun buildOpenIntent(entry: FileEntry): Intent? =
        if (entry.isDirectory) {
            null // directories are browsed in-app, not opened
        } else {
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(entry.uri, entry.mimeType)
                .addFlags(
                    // SEC-05: NEW_TASK lets the overlay-launched screen start
                    // the viewer without requiring an activity context.
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
        }

    /**
     * Builds a share intent for the given entry. SEC-05: the READ grant
     * flag now lives on BOTH the inner SEND intent and the chooser wrapper,
     * so recipients resolved through the chooser get document access
     * regardless of which intent the system resolves against.
     */
    fun buildShareIntent(entry: FileEntry): Intent =
        Intent.createChooser(
            Intent(Intent.ACTION_SEND)
                .setType(entry.mimeType)
                .putExtra(Intent.EXTRA_STREAM, entry.uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
            "Share ${entry.name}",
        ).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
}
