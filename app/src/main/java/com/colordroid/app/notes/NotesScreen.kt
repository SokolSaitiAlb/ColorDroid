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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.colordroid.designsystem.components.ColorDroidText

/**
 * ColorDroid Notes (Phase 4): local-first list, editor, pin and archive
 * toggles, and search. Notes persist in a dedicated Room database; export
 * is deferred to the explicit user action flow.
 *
 * APP-05: delete requires an explicit confirmation, archived notes are
 * reachable through an in-app toggle, and save failures surface as a
 * visible message instead of a silent swallow.
 */
@Composable
fun NotesScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { NotesRepository.getInstance(context) }
    val scope = rememberCoroutineScope()
    val notes by repository.notes.collectAsState(initial = emptyList())
    val archivedNotes by repository.archived.collectAsState(initial = emptyList())
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<NoteEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showArchived by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<NoteEntity?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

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
                        contentDescription = "Close notes"
                        role = Role.Button
                    },
                ) { Text("Close") }
                Spacer(modifier = Modifier.width(8.dp))
                ColorDroidText("Notes", style = MaterialTheme.typography.headlineMedium)
            }

            errorMessage?.let { message ->
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Text(
                        message,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { ColorDroidText("Search notes") },
                singleLine = true,
            )

            Spacer(modifier = Modifier.height(8.dp))

            // APP-05: active / archived section toggle.
            Row {
                Surface(
                    onClick = { showArchived = false },
                    shape = RoundedCornerShape(20.dp),
                    color = if (showArchived) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                ) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        ColorDroidText(
                            "Notes (${notes.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (showArchived) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = { showArchived = true },
                    shape = RoundedCornerShape(20.dp),
                    color = if (showArchived) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                ) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        ColorDroidText(
                            "Archived (${archivedNotes.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (showArchived) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (showArchived) {
                ArchivedList(
                    notes = archivedNotes,
                    query = query,
                    repository = repository,
                    onError = { errorMessage = it },
                    onEdit = { editing = it; showEditor = true },
                )
            } else {
                Surface(
                    onClick = { showEditor = true; editing = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {
                            contentDescription = "New note"
                            role = Role.Button
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Box(modifier = Modifier.padding(12.dp)) {
                        ColorDroidText("New note", style = MaterialTheme.typography.titleMedium)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val filtered = if (query.isBlank()) {
                    notes
                } else {
                    notes.filter {
                        it.title.contains(query, ignoreCase = true) ||
                            it.body.contains(query, ignoreCase = true)
                    }
                }

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        ColorDroidText(
                            if (query.isBlank()) "No notes yet" else "No matches for \"$query\"",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                } else {
                    LazyColumn {
                        items(filtered, key = { it.id }) { note ->
                            NoteRow(
                                note = note,
                                repository = repository,
                                onError = { errorMessage = it },
                                onEdit = { editing = note; showEditor = true },
                                onDelete = { pendingDelete = note },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        NoteEditorDialog(
            note = editing,
            repository = repository,
            onError = { errorMessage = it },
            onDismiss = { showEditor = false; editing = null },
        )
    }

    pendingDelete?.let { note ->
        // APP-05: delete requires an explicit confirmation.
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete note?") },
            text = {
                Text(
                    "\"${note.title.ifBlank { "(untitled)" }}\" will be removed " +
                        "permanently. This cannot be undone.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = note
                    pendingDelete = null
                    scope.launch {
                        runCatching { repository.delete(target) }
                            .onFailure { errorMessage = "Couldn't delete note: ${it.message}" }
                    }
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ArchivedList(
    notes: List<NoteEntity>,
    query: String,
    repository: NotesRepository,
    onError: (String) -> Unit,
    onEdit: (NoteEntity) -> Unit,
) {
    val filtered = if (query.isBlank()) {
        notes
    } else {
        notes.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.body.contains(query, ignoreCase = true)
        }
    }
    if (filtered.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            ColorDroidText(
                if (query.isBlank()) "No archived notes" else "No matches for \"$query\"",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    } else {
        LazyColumn {
            items(filtered, key = { it.id }) { note ->
                NoteRow(
                    note = note,
                    repository = repository,
                    onError = onError,
                    onEdit = { onEdit(note) },
                    onDelete = { onError("Delete is available from the active notes list.") },
                )
            }
        }
    }
}

@Composable
private fun NoteRow(
    note: NoteEntity,
    repository: NotesRepository,
    onError: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    Surface(
        onClick = onEdit,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "Note ${note.title}"
                role = Role.Button
            },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            ColorDroidText(note.title.ifBlank { "(untitled)" }, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            ColorDroidText(
                note.body.take(120),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorDroidText("Pin", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.width(4.dp))
                Switch(
                    checked = note.isPinned,
                    onCheckedChange = { checked ->
                        scope.launch {
                            runCatching { repository.setPinned(note, checked) }
                                .onFailure { onError("Couldn't update note: ${it.message}") }
                        }
                    },
                )
                Spacer(modifier = Modifier.width(12.dp))
                ColorDroidText("Archive", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.width(4.dp))
                Switch(
                    checked = note.isArchived,
                    onCheckedChange = { checked ->
                        scope.launch {
                            runCatching { repository.setArchived(note, checked) }
                                .onFailure { onError("Couldn't update note: ${it.message}") }
                        }
                    },
                )
                Spacer(modifier = Modifier.width(12.dp))
                Surface(
                    onClick = onDelete,
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                        Text(
                            "Delete",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteEditorDialog(
    note: NoteEntity?,
    repository: NotesRepository,
    onError: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var title by remember(note) { mutableStateOf(note?.title ?: "") }
    var body by remember(note) { mutableStateOf(note?.body ?: "") }

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        // APP-05: save failures surface as a visible
                        // message, never a silent swallow.
                        scope.launch {
                            runCatching {
                                if (note == null) {
                                    repository.create(title = title, body = body)
                                } else {
                                    repository.update(note.copy(title = title, body = body))
                                }
                            }.onFailure { onError("Couldn't save note: ${it.message}") }
                        }
                        onDismiss()
                    },
                    modifier = Modifier.semantics(mergeDescendants = true) {
                        contentDescription = "Save note"
                        role = Role.Button
                    },
                ) { Text("Save") }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.semantics(mergeDescendants = true) {
                        contentDescription = "Discard note"
                        role = Role.Button
                    },
                ) { Text("Close") }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { ColorDroidText("Title") },
                singleLine = true,
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxSize(),
                placeholder = { ColorDroidText("Write your note…") },
            )
        }
    }
}
