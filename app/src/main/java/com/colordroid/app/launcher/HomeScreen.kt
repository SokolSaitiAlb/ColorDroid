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
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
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
import android.view.HapticFeedbackConstants
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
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
    activityState: com.colordroid.app.aqua.ActivityState? = null,
) {
    val pageCount = state.pages.size.coerceAtLeast(1)
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val columns = state.settings.gridColumns

    LaunchedEffect(pagerState.currentPage) {
        viewModel.setPage(pagerState.currentPage)
    }

    // ARCH-17: bidirectional page sync — state changes coming from the
    // ViewModel (e.g. home intent resets to page 0) drive the pager too.
    LaunchedEffect(state.currentPageIndex) {
        if (pagerState.currentPage != state.currentPageIndex) {
            pagerState.scrollToPage(state.currentPageIndex)
        }
    }

    // Swipe up anywhere opens the app drawer (gesture inside launcher only;
    // global system gestures remain Android's).
    val density = LocalDensity.current
    val drawerThresholdPx = with(density) { 64.dp.toPx() }
    var totalY = 0f

    // APP-03: real haptic feedback on app launch, gated on the user's
    // haptics setting.
    val view = LocalView.current
    val launchWithHaptics: (LauncherApp) -> Unit = { app ->
        if (state.settings.hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
        viewModel.launchApp(app)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            // DEV-05: TalkBack cannot perform the swipe-up gesture, so the
            // drawer gets an explicit custom accessibility action on the
            // home-screen root node. The gesture stays for sighted users.
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(label = "Open app drawer") {
                        onOpenDrawer()
                        true
                    },
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        totalY += change.positionChange().y
                        change.consume()
                    },
                    onDragEnd = {
                        if (totalY < -drawerThresholdPx) onOpenDrawer()
                        totalY = 0f
                    },
                    onDragCancel = { totalY = 0f },
                )
            },
    ) {
        HomeGrid(
            pageCount = pageCount,
            pagerState = pagerState,
            state = state,
            columns = columns,
            viewModel = viewModel,
            onLaunch = launchWithHaptics,
            onOpenSearch = onOpenSearch,
            onOpenSettings = onOpenSettings,
            onOpenFolder = onOpenFolder,
            onOpenDrawer = onOpenDrawer,
            activityState = activityState,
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
    onLaunch: (LauncherApp) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenDrawer: () -> Unit,
    activityState: com.colordroid.app.aqua.ActivityState? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TopBar(onOpenSearch = onOpenSearch, onOpenSettings = onOpenSettings)

        HorizontalPager(
            state = pagerState,
            // W3B-N1: without weight(1f) the pager consumes all remaining
            // height and the dock composes below the fold.
            modifier = Modifier.weight(1f),
        ) { pageIndex ->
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
                        onLaunch = onLaunch,
                        onOpenFolder = onOpenFolder,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        PageIndicator(pageCount = pageCount)

        Spacer(modifier = Modifier.height(8.dp))

        // ARCH-20: the AquaCapsule lives above the dock, driven by
        // ColorDroid's own hoisted activity state (timer/stopwatch). A null
        // state collapses it to nothing (honest empty state).
        com.colordroid.app.aqua.AquaCapsule(state = activityState)

        Spacer(modifier = Modifier.height(8.dp))

        Dock(state = state, onLaunch = onLaunch)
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
fun AppIcon(app: LauncherApp, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .padding(4.dp)
            .clickable(onClick = onClick)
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
            // DEV-06: at 200% font scale an unconstrained label wrapped one
            // character per line in the dock. One line, ellipsized, and
            // capped at the 56dp icon-box width.
            modifier = Modifier.widthIn(max = 56.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
fun FolderIcon(
    folderId: String,
    state: LauncherUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val folder = state.folders.find { it.id == folderId } ?: return
    Column(
        modifier = modifier
            .padding(4.dp)
            .clickable(onClick = onClick)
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
            // DEV-06: same single-line ellipsis contract as [AppIcon].
            modifier = Modifier.widthIn(max = 56.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
private fun Dock(state: LauncherUiState, onLaunch: (LauncherApp) -> Unit) {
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
                    AppIcon(app = app, onClick = { onLaunch(app) })
                }
            }
        }
    }
}
