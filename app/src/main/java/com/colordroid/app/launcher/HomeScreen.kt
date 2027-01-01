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

package com.colordroid.app.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.colordroid.designsystem.components.ColorDroidText

/**
 * ColorDroid home screen (Phase 2): wallpaper background, configurable
 * app grid across horizontal pages, persistent dock, page indicator and
 * top-level launcher affordances (search, settings).
 *
 * All colors, typography, and shapes come from the ColorDroid design
 * tokens via [com.colordroid.designsystem.theme.ColorDroidTheme].
 */
@Composable
fun HomeScreen(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onHomeIntent: () -> Unit,
) {
    val pageCount = state.pages.size.coerceAtLeast(1)
    val pagerState = rememberPagerState(pageCount = pageCount)
    val columns = state.settings.gridColumns

    LaunchedEffect(pagerState.currentPage) {
        viewModel.setPage(pagerState.currentPage)
    }

    // Swipe up anywhere opens the app drawer (gesture inside launcher only;
    // global system gestures remain Android's).
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { dragAmount ->
                        if (dragAmount.y < -160f) onOpenDrawer()
                    },
                )
            },
    ) {
        HomeGrid(
            pageCount = pageCount,
            pagerState = pagerState,
            state = state,
            columns = columns,
            viewModel = viewModel,
            onOpenFolder = onOpenFolder,
            onOpenDrawer = onOpenDrawer,
        )
    }
}

@Composable
private fun HomeGrid(
    pageCount: Int,
    pagerState: androidx.compose.foundation.pager.PagerState,
    state: LauncherUiState,
    columns: Int,
    viewModel: LauncherViewModel,
    onOpenFolder: (String) -> Unit,
    onOpenDrawer: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TopBar(onOpenSearch = onOpenSearch, onOpenSettings = onOpenSettings)

        HorizontalPager(state = pagerState) { pageIndex ->
            val pageId = state.pages.getOrNull(pageIndex)?.id
            val pageItems = state.items.filter { it.pageId == pageId && !it.isDock }

            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
            ) {
                items(pageItems, key = { it.id }) { item ->
                    LauncherIcon(
                        item = item,
                        state = state,
                        onLaunch = { app -> viewModel.launchApp(app) },
                        onOpenFolder = onOpenFolder,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        PageIndicator(pageCount = pageCount)

        Spacer(modifier = Modifier.height(8.dp))

        Dock(state = state, viewModel = viewModel)
    }
}

@Composable
private fun TopBar(onOpenSearch: () -> Unit, onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LauncherPill(label = "Search", onClick = onOpenSearch)
        Spacer(modifier = Modifier.width(8.dp))
        LauncherPill(label = "Settings", onClick = onOpenSettings)
    }
}

@Composable
private fun LauncherPill(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .height(48.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                role = Role.Button
            },
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            ColorDroidText(
                text = label,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun LauncherIcon(
    item: WorkspaceItem,
    state: LauncherUiState,
    onLaunch: (LauncherApp) -> Unit,
    onOpenFolder: (String) -> Unit,
) {
    when (item.type) {
        WorkspaceItemType.APP -> {
            val app = state.apps.find { it.packageName == item.packageName }
            if (app != null) {
                AppIcon(app = app, onClick = { onLaunch(app) })
            }
        }
        WorkspaceItemType.FOLDER -> {
            item.folderId?.let { folderId ->
                FolderIcon(
                    folderId = folderId,
                    state = state,
                    onClick = { onOpenFolder(folderId) },
                )
            }
        }
        // Widget slots are reserved for a future phase (ADR-003); they render
        // as empty cells until real widget hosting exists.
        WorkspaceItemType.WIDGET -> Unit
    }
}

@Composable
private fun AppIcon(app: LauncherApp, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .padding(4.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "Open ${app.label}"
                role = Role.Button
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconBox(app.icon)
        Spacer(modifier = Modifier.height(4.dp))
        ColorDroidText(
            text = app.label,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun IconBox(bitmap: ImageBitmap?) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null, // label carries meaning
                modifier = Modifier.size(56.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
            )
        }
    }
}

@Composable
private fun FolderIcon(
    folderId: String,
    state: LauncherUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val folder = state.folders.find { it.id == folderId } ?: return
    Column(
        modifier = modifier
            .padding(4.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "Open folder ${folder.title}"
                role = Role.Button
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            ColorDroidText(
                text = folder.apps.size.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        ColorDroidText(
            text = folder.title,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun PageIndicator(pageCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        repeat(pageCount) { index ->
            Box(
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .size(width = 24.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(
                        if (index == 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
            )
        }
    }
}

@Composable
private fun Dock(state: LauncherUiState, viewModel: LauncherViewModel) {
    val dockItems = state.items.filter { it.isDock }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            dockItems.forEach { item ->
                val app = state.apps.find { it.packageName == item.packageName }
                if (app != null) {
                    AppIcon(app = app, onClick = { viewModel.launchApp(app) })
                }
            }
        }
    }
}
