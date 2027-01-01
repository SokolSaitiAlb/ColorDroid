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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import android.content.Intent
import androidx.core.net.toUri
import com.colordroid.designsystem.components.ColorDroidText

/**
 * ColorDroid Gallery (Phase 4): MediaStore-based image and video browsing
 * with album grouping. Uses the runtime media permission when needed and
 * prefers the Android photo picker for user-driven selection. No cloud
 * upload; basic non-destructive viewing only.
 */
@Composable
fun GalleryScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { GalleryRepository(context) }
    var images by remember { mutableStateOf<List<GalleryRepository.MediaItem>>(emptyList()) }
    var videos by remember { mutableStateOf<List<GalleryRepository.MediaItem>>(emptyList()) }
    var selectedTab by remember { mutableStateOf(0) }
    var selectedAlbum by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        images = repository.loadImages()
        videos = repository.loadVideos()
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
                activeList.isEmpty() -> EmptyState("No ${tabs[selectedTab].lowercase()} found")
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

@Composable
private fun MediaTile(item: GalleryRepository.MediaItem) {
    val context = LocalContext.current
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

private fun openWithViewer(context: android.content.Context, item: GalleryRepository.MediaItem) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(item.uri, if (item.isVideo) "video/*" else "image/*")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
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
