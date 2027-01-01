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

import android.os.Handler
import android.os.Looper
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import com.colordroid.designsystem.components.ColorDroidText
import kotlinx.coroutines.delay

/** DEV-02: the shared search filter for both the active and archived lists. */
internal fun filterNotes(notes: List<NoteEntity>, query: String): List<NoteEntity> =
    if (query.isBlank()) {
        notes
    } else {
        notes.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.body.contains(query, ignoreCase = true)
        }
    }

/** DEV-04: how long a save-failure banner stays visible before auto-dismissing. */
private const val ERROR_BANNER_TIMEOUT_MS = 5_000L

/**
 * ColorDroid Notes (Phase 4): local-first list, editor, pin and archive
 * toggles, and search. Notes persist in a dedicated Room database; export
 * is deferred to the explicit user action flow.
 *
 * APP-05: delete requires an explicit confirmation, archived notes are
 * reachable through an in-app toggle, and save failures surface as a
 * visible message instead of a silent swallow.
 *
 * DEV-01: every DB write goes through the repository's application-scoped
 * writer ([NotesRepository.createAsync] and friends) — no write is ever
 * launched into a composition-owned coroutine, so closing the editor mid-save
 * can no longer cancel it ("coroutine scope left the composition").
 * DEV-02: search filters the selected section, and the empty states say which
 * section they describe — an exact match in Notes is never reported as
 * "No matches" merely because the Archived section is empty. Unarchiving
 * returns to the Notes section so the note the user just restored is in view.
 * DEV-04: the error banner auto-dismisses and clears on the next success.
 */
@Composable
fun NotesScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { NotesRepository.getInstance(context) }
    val notes by repository.notes.collectAsState(initial = emptyList())
    val archivedNotes by repository.archived.collectAsState(initial = emptyList())
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<NoteEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showArchived by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<NoteEntity?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // The repository's writer callbacks fire on its IO dispatcher; Compose
    // state is marshalled back to the main looper here (DEV-01).
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val showError: (String) -> Unit = { message -> mainHandler.post { errorMessage = message } }

    // DEV-04: the save-failure banner never sticks — it auto-dismisses after
    // a timeout, is replaced by newer errors, and the next successful save
    // clears it immediately (repository onSuccess -> errorMessage = null).
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            delay(ERROR_BANNER_TIMEOUT_MS)
            errorMessage = null
        }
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
                    onError = showError,
                    onUnarchived = { mainHandler.post { showArchived = false } },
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

                val filtered = filterNotes(notes, query)

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        // DEV-02: the message names its section — an empty
                        // Notes section is "no notes", not "no matches".
                        ColorDroidText(
                            if (notes.isEmpty()) "No notes yet" else "No matches for \"$query\"",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                } else {
                    LazyColumn {
                        items(filtered, key = { it.id }) { note ->
                            NoteRow(
                                note = note,
                                repository = repository,
                                onError = showError,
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
            onError = showError,
            onSaved = { mainHandler.post { errorMessage = null } },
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
                    repository.deleteAsync(target) { failure ->
                        showError("Couldn't delete note: ${failure.message}")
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
    onUnarchived: () -> Unit,
    onEdit: (NoteEntity) -> Unit,
) {
    val filtered = filterNotes(notes, query)
    if (filtered.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            // DEV-02: an empty Archived section is "no archived notes" —
            // never "No matches" for a query that nothing existed to match.
            // The device FAIL this fixes: after unarchiving, the user stayed
            // on this (now empty) section and read "No matches for "Phase""
            // for their note sitting one section away.
            ColorDroidText(
                if (notes.isEmpty()) "No archived notes" else "No matches for \"$query\"",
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
                    // DEV-02: unarchiving from this section returns to the
                    // Notes section, where the restored note is now visible.
                    onUnarchived = onUnarchived,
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
    onUnarchived: () -> Unit = {},
) {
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
                        repository.setPinnedAsync(note, checked) { failure ->
                            onError("Couldn't update note: ${failure.message}")
                        }
                    },
                )
                Spacer(modifier = Modifier.width(12.dp))
                ColorDroidText("Archive", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.width(4.dp))
                Switch(
                    checked = note.isArchived,
                    onCheckedChange = { checked ->
                        repository.setArchivedAsync(
                            note = note,
                            archived = checked,
                            onSuccess = { if (!checked) onUnarchived() },
                        ) { failure ->
                            onError("Couldn't update note: ${failure.message}")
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
    onSaved: () -> Unit,
    onDismiss: () -> Unit,
) {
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
                        // message, never a silent swallow. DEV-01: the
                        // write runs in the repository's application scope,
                        // so dismissing this dialog cannot cancel it.
                        if (note == null) {
                            repository.createAsync(
                                title = title,
                                body = body,
                                onSuccess = { onSaved() },
                            ) { failure ->
                                onError("Couldn't save note: ${failure.message}")
                            }
                        } else {
                            repository.updateAsync(
                                note = note.copy(title = title, body = body),
                                onSuccess = { onSaved() },
                            ) { failure ->
                                onError("Couldn't save note: ${failure.message}")
                            }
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
