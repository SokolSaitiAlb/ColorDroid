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

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import android.content.ActivityNotFoundException
import android.widget.Toast
import com.colordroid.designsystem.components.ColorDroidText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * ColorDroid Files (Phase 4): storage overview plus SAF-based browsing of
 * a user-granted document tree. Destructive actions are out of scope for
 * the read-only browsing baseline; open and share hand off through MIME-
 * aware intents.
 */
@Composable
fun FilesScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { FilesRepository(context) }
    var grantedTree by remember { mutableStateOf<android.net.Uri?>(null) }
    var entries by remember { mutableStateOf<List<FilesRepository.FileEntry>>(emptyList()) }
    // ARCH-22: the overview (StatFs block-device reads) is computed off the
    // main thread in a side effect — never during composition. null while
    // the measurement is in flight.
    var volume by remember { mutableStateOf<FilesRepository.StorageVolumeInfo?>(null) }
    LaunchedEffect(repository) {
        volume = withContext(Dispatchers.IO) { repository.storageOverview() }
    }

    val treePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        grantedTree = uri
        entries = uri?.let { repository.listChildren(it) } ?: emptyList()
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.semantics(mergeDescendants = true) {
                        contentDescription = "Close files"
                        role = Role.Button
                    },
                ) { Text("Close") }
                Spacer(modifier = Modifier.width(8.dp))
                ColorDroidText("Files", style = MaterialTheme.typography.headlineMedium)
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (val measured = volume) {
                null -> StorageOverviewCard(
                    FilesRepository.StorageVolumeInfo("Internal storage", 0L, 0L),
                    statusLine = "Measuring storage…",
                )
                else -> StorageOverviewCard(measured)
            }

            Spacer(modifier = Modifier.height(16.dp))

            val tree = grantedTree
            if (tree == null) {
                Surface(
                    onClick = { treePicker.launch(null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {
                            contentDescription = "Choose a folder to browse"
                            role = Role.Button
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        ColorDroidText(
                            "Browse a folder",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        ColorDroidText(
                            "ColorDroid uses Android's scoped-storage consent flow. " +
                                "Choose a folder and ColorDroid can browse inside it.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            } else {
                if (entries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        ColorDroidText("Folder is empty", style = MaterialTheme.typography.bodyLarge)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(entries, key = { it.uri.toString() }) { entry ->
                            FileRow(
                                entry = entry,
                                repository = repository,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StorageOverviewCard(
    volume: FilesRepository.StorageVolumeInfo,
    statusLine: String? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            ColorDroidText(volume.label, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            if (statusLine != null) {
                ColorDroidText(
                    statusLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val usedBytes = (volume.totalBytes - volume.availableBytes).coerceAtLeast(0)
                ColorDroidText(
                    "${formatBytes(usedBytes)} used of ${formatBytes(volume.totalBytes)} " +
                        "(${formatBytes(volume.availableBytes)} free)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun FileRow(
    entry: FilesRepository.FileEntry,
    repository: FilesRepository,
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (entry.isDirectory) {
                    // Sub-directory browsing follows in a later iteration;
                    // the consented root listing is the Phase 4 baseline.
                } else {
                    // APP-17: a missing viewer app is surfaced honestly; other
                    // failures stay in a generic catch without pretending
                    // anything launched.
                    repository.buildOpenIntent(entry)?.let { intent ->
                        try {
                            context.startActivity(intent)
                        } catch (e: ActivityNotFoundException) {
                            Toast.makeText(context, "No app can open this", Toast.LENGTH_SHORT)
                                .show()
                        }
                    }
                }
            }
            .semantics(mergeDescendants = true) {
                contentDescription = "${entry.name}, ${if (entry.isDirectory) "folder" else "file"}"
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            ColorDroidText(entry.name, style = MaterialTheme.typography.bodyLarge)
            ColorDroidText(
                if (entry.isDirectory) "Folder" else formatBytes(entry.sizeBytes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_000_000_000 -> "${"%.1f".format(bytes / 1_000_000_000.0)} GB"
    bytes >= 1_000_000 -> "${"%.1f".format(bytes / 1_000_000.0)} MB"
    bytes >= 1_000 -> "${"%.1f".format(bytes / 1_000.0)} KB"
    else -> "$bytes B"
}
