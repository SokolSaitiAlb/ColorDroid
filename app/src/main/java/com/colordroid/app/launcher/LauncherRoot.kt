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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import android.view.HapticFeedbackConstants
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.colordroid.app.aqua.buildLauncherActivityState
import com.colordroid.app.data.LauncherDatabase
import com.colordroid.app.data.repository.DataStoreSettingsRepository
import com.colordroid.app.data.repository.PackageManagerAppRepository
import com.colordroid.app.data.repository.RoomWorkspaceRepository
import com.colordroid.app.theme.ThemeEngine
import com.colordroid.designsystem.theme.ColorDroidTheme
import kotlinx.coroutines.delay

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

    // APP-03: real haptic feedback on overlay open/close, gated on the
    // user's haptics setting. (View.performHapticFeedback takes
    // HapticFeedbackConstants; the compose HapticFeedbackRequest overload
    // does not exist in the pinned Compose BOM.)
    val view = LocalView.current
    var hadOverlay by remember { mutableStateOf(false) }
    LaunchedEffect(overlay, state.settings.hapticsEnabled) {
        val opening = overlay != LauncherViewModel.LauncherOverlay.None
        when {
            opening && !hadOverlay -> {
                if (state.settings.hapticsEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                }
                hadOverlay = true
            }
            !opening && hadOverlay -> {
                if (state.settings.hapticsEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                }
                hadOverlay = false
            }
        }
    }

    // ---- ARCH-20: AquaCapsule state (ColorDroid's own activity state) -----
    // Driven by the hoisted Clock state (APP-10): running timer or
    // stopwatch. This is NOT a notification-listener surface. A one-second
    // ticker only runs while an activity is actually live.
    val timerTargetMs by viewModel.timerTargetMs.collectAsState()
    val stopwatchStart by viewModel.stopwatchStart.collectAsState()
    val stopwatchElapsedMs by viewModel.stopwatchElapsedMs.collectAsState()
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    val clockActivityLive = timerTargetMs != null || stopwatchStart != null
    LaunchedEffect(clockActivityLive) {
        while (clockActivityLive) {
            nowMs = System.currentTimeMillis()
            delay(1_000)
        }
    }
    // Hidden while any overlay is open: the capsule is a home-surface element.
    val capsuleState = if (overlay == LauncherViewModel.LauncherOverlay.None) {
        buildLauncherActivityState(
            timerTargetMs = timerTargetMs,
            stopwatchStart = stopwatchStart,
            stopwatchElapsedMs = stopwatchElapsedMs,
            nowMs = nowMs,
        )
    } else {
        null
    }

    // Theme wiring (register DS-07/ARCH-11): persisted themeMode drives the
    // dark variant; wallpaperAwareColors opt-in drives Material You dynamic
    // color; the token scheme is the fallback. LocalColorDroidColors stays in
    // sync via ColorDroidColorScheme.fromMaterial3 (designsystem DS-07 API).
    ColorDroidTheme(
        darkTheme = ThemeEngine.resolveDarkTheme(state.settings.themeMode),
        colorScheme = ThemeEngine.colorScheme(state.settings),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            HomeScreen(
                state = state,
                viewModel = viewModel,
                activityState = capsuleState,
                onOpenDrawer = { viewModel.openOverlay(LauncherViewModel.LauncherOverlay.AppDrawer) },
                onOpenSearch = { viewModel.openOverlay(LauncherViewModel.LauncherOverlay.Search) },
                onOpenSettings = { viewModel.openOverlay(LauncherViewModel.LauncherOverlay.Settings) },
                onOpenFolder = { folderId ->
                    viewModel.openOverlay(LauncherViewModel.LauncherOverlay.Folder(folderId))
                },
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

            AnimatedOverlay(
                visible = overlay == LauncherViewModel.LauncherOverlay.ThemeSettings,
                enter = { slideInVertically(initialOffsetY = { -it }, animationSpec = tween()) },
                exit = { slideOutVertically(targetOffsetY = { -it }, animationSpec = tween()) },
            ) {
                com.colordroid.app.theme.ThemeSettingsScreen(
                    state = state,
                    viewModel = viewModel,
                    onClose = viewModel::closeOverlay,
                )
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
                com.colordroid.app.clock.ClockScreen(
                    viewModel = viewModel,
                    onClose = viewModel::closeOverlay,
                )
            }

            AnimatedOverlay(
                visible = overlay == LauncherViewModel.LauncherOverlay.Weather,
                enter = { fadeIn(animationSpec = tween()) },
                exit = { fadeOut(animationSpec = tween()) },
            ) {
                com.colordroid.app.weather.WeatherScreen(
                    manualLocation = state.settings.manualWeatherLocation,
                    onManualLocationChange = viewModel::setManualWeatherLocation,
                    onClose = viewModel::closeOverlay,
                )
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

    /**
     * Application-scope Room cache (ARCH-03): one [LauncherDatabase] per
     * process, so Activity recreation never rebuilds the database.
     */
    @Volatile
    private var database: LauncherDatabase? = null

    fun database(context: android.content.Context): LauncherDatabase =
        database ?: synchronized(this) {
            database ?: LauncherDatabase.build(context.applicationContext).also { database = it }
        }

    fun buildViewModel(
        database: LauncherDatabase,
        context: android.content.Context,
    ): LauncherViewModel = LauncherViewModel(
        appRepository = PackageManagerAppRepository(context),
        workspaceRepository = RoomWorkspaceRepository(database),
        settingsRepository = DataStoreSettingsRepository(context),
    )
}
