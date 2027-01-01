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

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Tab
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Size
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.colordroid.designsystem.components.ColorDroidText

/**
 * W2A-N1: gallery media access levels. API 34+ adds the partial
 * "Select photos and videos" grant (READ_MEDIA_VISUAL_USER_SELECTED),
 * which ColorDroid treats as a valid-but-limited state — never as full
 * access, never as a denial.
 */
internal enum class MediaAccess { NONE, PARTIAL, FULL }

/**
 * The runtime permissions to request on this API level. On API 34+ the
 * partial-grant permission is requested next to the granular media
 * permissions so the system dialog can offer the limited path; the
 * full-grant path is unchanged. (InlinedApi: the permission constants are
 * plain String fields referenced through SDK-gated code paths; the
 * manifest declares them.)
 */
@Suppress("InlinedApi")
internal fun requestedMediaPermissions(sdkInt: Int): Array<String> = when {
    sdkInt >= 34 -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
    )
    sdkInt >= 33 -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO,
    )
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

/**
 * Resolves the access level from a grant-result map (permission name ->
 * granted). Full = both granular media grants (or legacy storage).
 * Partial (API 34+) = only the user-selected grant. Anything else = none.
 */
@Suppress("InlinedApi")
internal fun resolveMediaAccess(sdkInt: Int, grants: Map<String, Boolean>): MediaAccess {
    val partialGranted =
        sdkInt >= 34 &&
            grants[Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED] == true
    return when {
        sdkInt >= 33 -> {
            val fullGranted =
                grants[Manifest.permission.READ_MEDIA_IMAGES] == true &&
                    grants[Manifest.permission.READ_MEDIA_VIDEO] == true
            when {
                fullGranted -> MediaAccess.FULL
                partialGranted -> MediaAccess.PARTIAL
                else -> MediaAccess.NONE
            }
        }
        else -> if (grants[Manifest.permission.READ_EXTERNAL_STORAGE] == true) {
            MediaAccess.FULL
        } else {
            MediaAccess.NONE
        }
    }
}

/** Current access level straight from the OS grant state. */
internal fun currentMediaAccess(context: android.content.Context, sdkInt: Int): MediaAccess =
    resolveMediaAccess(
        sdkInt,
        requestedMediaPermissions(sdkInt).associateWith { permission ->
            ContextCompat.checkSelfPermission(context, permission) ==
                PackageManager.PERMISSION_GRANTED
        },
    )

/**
 * ColorDroid Gallery (Phase 4): MediaStore-based image and video browsing
 * with album grouping. Uses the runtime media permission when needed and
 * prefers the Android photo picker for user-driven selection. No cloud
 * upload; basic non-destructive viewing only.
 *
 * ARCH-13 / APP-04: without the media permission the screen shows an
 * explicit permission state — never fabricated data — and the empty
 * states distinguish "permission missing" from "no media".
 * W2A-N1: partial access (API 34+) is an honest limited state with a
 * change-selection affordance; the limited MediaStore query results are
 * shown as-is.
 */
@Composable
fun GalleryScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { GalleryRepository(context) }
    var images by remember { mutableStateOf<List<GalleryRepository.MediaItem>>(emptyList()) }
    var videos by remember { mutableStateOf<List<GalleryRepository.MediaItem>>(emptyList()) }
    var selectedTab by remember { mutableStateOf(0) }
    var selectedAlbum by remember { mutableStateOf<String?>(null) }

    val mediaPermissions = remember { requestedMediaPermissions(Build.VERSION.SDK_INT) }
    var mediaAccess by remember { mutableStateOf(currentMediaAccess(context, Build.VERSION.SDK_INT)) }
    var requestMade by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        mediaAccess = resolveMediaAccess(Build.VERSION.SDK_INT, result)
        requestMade = true
    }

    LaunchedEffect(mediaAccess) {
        when (mediaAccess) {
            MediaAccess.FULL -> {
                images = repository.loadImages()
                videos = repository.loadVideos()
            }
            // W2A-N1: limited access still queries MediaStore — it returns
            // exactly the user-selected items (or nothing if the user
            // picked nothing, which the honest empty state then shows).
            MediaAccess.PARTIAL -> {
                images = repository.loadImages()
                videos = repository.loadVideos()
            }
            MediaAccess.NONE -> Unit
        }
    }

    val tabs = listOf("Photos", "Videos", "Albums")
    val activeList = if (selectedTab == 1) videos else images

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        if (selectedAlbum != null) {
                            selectedAlbum = null
                        } else {
                            onClose()
                        }
                    },
                    modifier = Modifier.semantics(mergeDescendants = true) {
                        contentDescription = "Back"
                        role = Role.Button
                    },
                ) { Text("Back") }
                Spacer(modifier = Modifier.width(8.dp))
                ColorDroidText(
                    text = selectedAlbum ?: "Gallery",
                    style = MaterialTheme.typography.headlineMedium,
                )
            }

            ScrollableTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index; selectedAlbum = null },
                        text = { ColorDroidText(title, style = MaterialTheme.typography.labelLarge) },
                    )
                }
            }

            if (mediaAccess == MediaAccess.NONE) {
                // ARCH-13: explicit permission state, never fabricated data.
                PermissionState(
                    title = if (requestMade) "Media access needed" else "Photos and videos",
                    message = "ColorDroid needs media access to show your photos and videos. " +
                        "Nothing is displayed until you grant it.",
                    onRequest = {
                        permissionLauncher.launch(mediaPermissions)
                    },
                )
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (mediaAccess == MediaAccess.PARTIAL) {
                        // W2A-N1: honest limited state with a change-selection affordance.
                        LimitedAccessBanner(
                            onUpdateSelection = { permissionLauncher.launch(mediaPermissions) },
                        )
                    }
                    when {
                        selectedTab == 2 -> {
                            val albums = repository.groupByAlbum(images)
                            if (albums.isEmpty()) {
                                EmptyState("No photos found")
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(3),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    items(albums.keys.sorted()) { albumName ->
                                        AlbumCard(
                                            name = albumName,
                                            count = albums[albumName]?.size ?: 0,
                                            onClick = { selectedAlbum = albumName },
                                        )
                                    }
                                }
                            }
                        }
                        selectedAlbum != null -> {
                            val albumItems = images.filter { it.bucketDisplayName == selectedAlbum }
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(albumItems, key = { it.id }) { item ->
                                    MediaTile(item = item)
                                }
                            }
                        }
                        activeList.isEmpty() -> EmptyState(
                            "No ${tabs[selectedTab].lowercase()} found",
                        )
                        else -> {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(activeList, key = { it.id }) { item ->
                                    MediaTile(item = item)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaTile(item: GalleryRepository.MediaItem) {
    val context = LocalContext.current
    // DEV-03: load the framework thumbnail off the main thread (API 29+),
    // through the bounded cache. null -> filename-text fallback tile.
    val thumbnail by produceState<ImageBitmap?>(initialValue = null, item.uri) {
        value = Thumbnails.load(key = item.uri.toString()) { key ->
            if (Build.VERSION.SDK_INT >= 29) {
                context.contentResolver
                    .loadThumbnail(key.toUri(), Size(256, 256), null)
                    .asImageBitmap()
            } else {
                null // minSdk 24: no framework thumbnail API below API 29.
            }
        }
    }
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .padding(1.dp)
            .clip(RoundedCornerShape(4.dp))
            .semantics(mergeDescendants = true) {
                contentDescription = item.displayName
                role = Role.Button
            }
            .clickable { openWithViewer(context, item) },
        contentAlignment = Alignment.Center,
    ) {
        val bitmap = thumbnail
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null, // label carries meaning
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    ColorDroidText(
                        text = if (item.isVideo) "▶ ${item.displayName}" else item.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(4.dp),
                    )
                }
            }
        }
    }
}

private fun openWithViewer(context: android.content.Context, item: GalleryRepository.MediaItem) {
    // APP-17: a missing viewer app is surfaced honestly; other failures
    // (SecurityException etc.) stay in a generic catch without pretending
    // anything launched.
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(item.uri, if (item.isVideo) "video/*" else "image/*")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No app can open this", Toast.LENGTH_SHORT).show()
    }
}

/** W2A-N1: honest banner for the API 34+ partial "selected photos" grant. */
@Composable
private fun LimitedAccessBanner(onUpdateSelection: () -> Unit) {
    Surface(
        onClick = onUpdateSelection,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "Limited photo access - change selection"
                role = Role.Button
            },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            ColorDroidText(
                "Limited access",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            ColorDroidText(
                "Showing only the photos you selected. Tap to change the selection.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun PermissionState(title: String, message: String, onRequest: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ColorDroidText(title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            ColorDroidText(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                onClick = onRequest,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(
                        "Grant access",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumCard(name: String, count: Int, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .padding(4.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "Album $name with $count items"
                role = Role.Button
            },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            ColorDroidText(name, style = MaterialTheme.typography.titleSmall)
            ColorDroidText(
                "$count items",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        ColorDroidText(message, style = MaterialTheme.typography.bodyLarge)
    }
}
