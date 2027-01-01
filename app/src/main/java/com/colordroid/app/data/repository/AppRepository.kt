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

package com.colordroid.app.data.repository

import com.colordroid.app.launcher.LauncherApp
import kotlinx.coroutines.flow.Flow

/**
 * Domain contract for discovering, listing and launching installed
 * applications. Android-specific behavior lives in the data-layer
 * implementation.
 */
interface AppRepository {

    /** Flow of package-add/remove/replace/change notifications. */
    val packageChanges: Flow<Unit>

    /**
     * Queries all launchable activities and returns a stable, sorted list
     * of [LauncherApp]. The running ColorDroid package is excluded.
     */
    suspend fun loadAllApps(): List<LauncherApp>

    /** Finds a single installed app by package name, or null. */
    suspend fun findApp(packageName: String): LauncherApp?

    /**
     * Launches the given app through its launcher activity. Returns
     * false when the intent cannot be built or started.
     */
    fun launchApp(app: LauncherApp): Boolean

    /** Opens the system application-details screen for [packageName]. */
    fun openAppDetails(packageName: String): Boolean

    /**
     * Requests uninstall through Android's official ACTION_DELETE flow
     * (system owns the confirmation UI). System apps are never
     * uninstallable through this call.
     */
    fun requestUninstall(app: LauncherApp): Boolean

    /**
     * Discovers launcher shortcuts for the exact package (API 25+ and
     * only when the launcher holds shortcut-host permission). Returns an
     * empty list when unsupported.
     */
    suspend fun getShortcutsForPackage(packageName: String): List<LauncherShortcut>

    /** Launches a discovered shortcut, or false when unsupported. */
    fun launchShortcut(shortcut: LauncherShortcut): Boolean
}

/**
 * A launcher shortcut discovered through [android.content.pm.LauncherApps].
 */
data class LauncherShortcut(
    val id: String,
    val label: String,
    val packageName: String,
)
