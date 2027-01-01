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

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.colordroid.app.data.LauncherDatabase
import com.colordroid.app.data.repository.DataStoreSettingsRepository
import com.colordroid.app.data.repository.PackageManagerAppRepository
import com.colordroid.app.data.repository.RoomWorkspaceRepository
import com.colordroid.app.theme.ThemeEngine
import com.colordroid.designsystem.theme.ColorDroidTheme

/**
 * Root of the ColorDroid launcher UI (Phase 2).
 *
 * Renders [HomeScreen] as the base layer and mutually exclusive overlays
 * (app drawer, search, settings, folder) derived from one sealed
 * [LauncherViewModel.LauncherOverlay] state. Back press collapses the
 * active overlay; the Home intent collapses the overlay before returning
 * to page 0.
 */
@Composable
fun LauncherRoot(viewModel: LauncherViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    val overlay by viewModel.overlay.collectAsState()

    ColorDroidTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            HomeScreen(
                state = state,
                viewModel = viewModel,
                onOpenDrawer = { viewModel.openOverlay(LauncherViewModel.LauncherOverlay.AppDrawer) },
                onOpenSearch = { viewModel.openOverlay(LauncherViewModel.LauncherOverlay.Search) },
                onOpenSettings = { viewModel.openOverlay(LauncherViewModel.LauncherOverlay.Settings) },
                onOpenFolder = { folderId ->
                    viewModel.openOverlay(LauncherViewModel.LauncherOverlay.Folder(folderId))
                },
                onHomeIntent = viewModel::onHomeIntentReceived,
            )

            AnimatedOverlay(
                visible = overlay == LauncherViewModel.LauncherOverlay.AppDrawer,
                enter = { slideInVertically(initialOffsetY = { it }, animationSpec = tween()) },
                exit = { slideOutVertically(targetOffsetY = { it }, animationSpec = tween()) },
            ) {
                AppDrawerScreen(
                    state = state,
                    viewModel = viewModel,
                    onClose = viewModel::closeOverlay,
                )
            }

            AnimatedOverlay(
                visible = overlay == LauncherViewModel.LauncherOverlay.Search,
                enter = { slideInVertically(initialOffsetY = { -it }, animationSpec = tween()) },
                exit = { slideOutVertically(targetOffsetY = { -it }, animationSpec = tween()) },
            ) {
                SearchScreen(
                    state = state,
                    viewModel = viewModel,
                    onClose = viewModel::closeOverlay,
                )
            }

            AnimatedOverlay(
                visible = overlay == LauncherViewModel.LauncherOverlay.Settings,
                enter = { fadeIn(animationSpec = tween()) },
                exit = { fadeOut(animationSpec = tween()) },
            ) {
                com.colordroid.app.settings.SettingsScreen(
                    state = state,
                    viewModel = viewModel,
                    onClose = viewModel::closeOverlay,
                )
            }

            AnimatedOverlay(
                visible = overlay == LauncherViewModel.LauncherOverlay.ControlCenter,
                enter = { slideInVertically(initialOffsetY = { -it }, animationSpec = tween()) },
                exit = { slideOutVertically(targetOffsetY = { -it }, animationSpec = tween()) },
            ) {
                com.colordroid.app.settings.ControlCenterScreen(onClose = viewModel::closeOverlay)
            }

            // ---- ColorDroid apps (Phase 4/5/6 integration) -----------------

            AnimatedOverlay(
                visible = overlay == LauncherViewModel.LauncherOverlay.Gallery,
                enter = { fadeIn(animationSpec = tween()) },
                exit = { fadeOut(animationSpec = tween()) },
            ) {
                com.colordroid.app.gallery.GalleryScreen(onClose = viewModel::closeOverlay)
            }

            AnimatedOverlay(
                visible = overlay == LauncherViewModel.LauncherOverlay.Files,
                enter = { fadeIn(animationSpec = tween()) },
                exit = { fadeOut(animationSpec = tween()) },
            ) {
                com.colordroid.app.files.FilesScreen(onClose = viewModel::closeOverlay)
            }

            AnimatedOverlay(
                visible = overlay == LauncherViewModel.LauncherOverlay.Notes,
                enter = { fadeIn(animationSpec = tween()) },
                exit = { fadeOut(animationSpec = tween()) },
            ) {
                com.colordroid.app.notes.NotesScreen(onClose = viewModel::closeOverlay)
            }

            AnimatedOverlay(
                visible = overlay == LauncherViewModel.LauncherOverlay.Clock,
                enter = { fadeIn(animationSpec = tween()) },
                exit = { fadeOut(animationSpec = tween()) },
            ) {
                com.colordroid.app.clock.ClockScreen(onClose = viewModel::closeOverlay)
            }

            AnimatedOverlay(
                visible = overlay == LauncherViewModel.LauncherOverlay.Weather,
                enter = { fadeIn(animationSpec = tween()) },
                exit = { fadeOut(animationSpec = tween()) },
            ) {
                com.colordroid.app.weather.WeatherScreen(onClose = viewModel::closeOverlay)
            }

            AnimatedOverlay(
                visible = overlay == LauncherViewModel.LauncherOverlay.Music,
                enter = { fadeIn(animationSpec = tween()) },
                exit = { fadeOut(animationSpec = tween()) },
            ) {
                com.colordroid.app.music.MusicScreen(onClose = viewModel::closeOverlay)
            }

            AnimatedOverlay(
                visible = overlay is LauncherViewModel.LauncherOverlay.Folder,
                enter = { scaleIn(initialScale = 0.85f, animationSpec = tween()) },
                exit = { scaleOut(targetScale = 0.85f, animationSpec = tween()) },
            ) {
                val folderId = (overlay as? LauncherViewModel.LauncherOverlay.Folder)?.folderId
                if (folderId != null) {
                    FolderScreen(
                        folderId = folderId,
                        state = state,
                        viewModel = viewModel,
                        onClose = viewModel::closeOverlay,
                    )
                }
            }

            BackHandler(enabled = overlay != LauncherViewModel.LauncherOverlay.None) {
                viewModel.closeOverlay()
            }
        }
    }
}

/**
 * Generic overlay wrapper handling mutual exclusion and animation for a
 * single overlay surface.
 */
@Composable
private fun AnimatedOverlay(
    visible: Boolean,
    enter: () -> androidx.compose.animation.EnterTransition,
    exit: () -> androidx.compose.animation.ExitTransition,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = enter(),
        exit = exit(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f)),
        ) {
            content()
        }
    }
}

/**
 * Default factory wiring used by the launcher's host Activity.
 */
object LauncherDependencies {
    fun buildDatabase(context: android.content.Context) = LauncherDatabase.build(context)

    fun buildViewModel(
        database: LauncherDatabase,
        context: android.content.Context,
    ): LauncherViewModel = LauncherViewModel(
        appRepository = PackageManagerAppRepository(context),
        workspaceRepository = RoomWorkspaceRepository(database),
        settingsRepository = DataStoreSettingsRepository(context),
    )
}
