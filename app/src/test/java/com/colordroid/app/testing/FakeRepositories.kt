/*
 * Copyright 2027 ColorDroid contributors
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

package com.colordroid.app.testing

import com.colordroid.app.data.repository.AppRepository
import com.colordroid.app.data.repository.ColorDroidSettings
import com.colordroid.app.data.repository.IconSize
import com.colordroid.app.data.repository.LauncherShortcut
import com.colordroid.app.data.repository.SettingsRepository
import com.colordroid.app.data.repository.ThemeMode
import com.colordroid.app.data.repository.WorkspaceRepository
import com.colordroid.app.launcher.LauncherApp
import com.colordroid.app.launcher.WorkspaceFolder
import com.colordroid.app.launcher.WorkspaceItem
import com.colordroid.app.launcher.WorkspacePage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Builds a [LauncherApp] without an icon for tests. */
fun testApp(
    id: String,
    label: String = id,
    packageName: String = "pkg.$id",
): LauncherApp = LauncherApp(
    id = id,
    label = label,
    packageName = packageName,
    activityName = "$packageName.MainActivity",
)

/**
 * App repository fake. [packageChanges] is a silent shared flow: it never
 * emits unless a test emits on [broadcastPackageChange], which is exactly
 * what lets the ViewModel tests prove the first UI state arrives without
 * any package broadcast (ARCH-09).
 */
class FakeAppRepository : AppRepository {

    private val _packageChanges = MutableSharedFlow<Unit>(replay = 0, extraBufferCapacity = 16)
    override val packageChanges: Flow<Unit> = _packageChanges

    var apps: List<LauncherApp> = emptyList()

    fun broadcastPackageChange() {
        _packageChanges.tryEmit(Unit)
    }

    override suspend fun loadAllApps(): List<LauncherApp> = apps

    override suspend fun findApp(packageName: String): LauncherApp? =
        apps.firstOrNull { it.packageName == packageName }

    override fun launchApp(app: LauncherApp): Boolean = true

    override fun openAppDetails(packageName: String): Boolean = true

    override fun requestUninstall(app: LauncherApp): Boolean = true

    override suspend fun getShortcutsForPackage(packageName: String): List<LauncherShortcut> =
        emptyList()

    override fun launchShortcut(shortcut: LauncherShortcut): Boolean = false
}

/**
 * Workspace repository fake backed by in-memory state flows. Records the
 * bootstrap calls so tests can assert when the initializer ran.
 */
class FakeWorkspaceRepository : WorkspaceRepository {

    private val _pages = MutableStateFlow<List<WorkspacePage>>(emptyList())
    private val _items = MutableStateFlow<List<WorkspaceItem>>(emptyList())
    private val _folders = MutableStateFlow<List<WorkspaceFolder>>(emptyList())

    override fun observePages(): Flow<List<WorkspacePage>> = _pages.asStateFlow()
    override fun observeItems(): Flow<List<WorkspaceItem>> = _items.asStateFlow()
    override fun observeFolders(): Flow<List<WorkspaceFolder>> = _folders.asStateFlow()

    var initializeCallCount = 0
        private set
    var lastInitializedApps: List<LauncherApp>? = null
        private set
    var lastInitializedGridColumns: Int? = null
        private set

    override suspend fun initializeWorkspaceIfNeeded(apps: List<LauncherApp>, gridColumns: Int) {
        initializeCallCount++
        lastInitializedApps = apps
        lastInitializedGridColumns = gridColumns
    }

    override suspend fun moveItem(itemId: String, cellX: Int, cellY: Int) {
        _items.value = _items.value.map {
            if (it.id == itemId) it.copy(cellX = cellX, cellY = cellY) else it
        }
    }

    override suspend fun addAppToWorkspace(app: LauncherApp, pageId: String, cellX: Int, cellY: Int) {
        _items.value = _items.value + WorkspaceItem(
            id = "added-${app.packageName}",
            type = com.colordroid.app.launcher.WorkspaceItemType.APP,
            pageId = pageId,
            cellX = cellX,
            cellY = cellY,
            spanX = 1,
            spanY = 1,
            position = _items.value.size,
            isDock = false,
            packageName = app.packageName,
            folderId = null,
        )
    }

    override suspend fun removeItem(itemId: String) {
        _items.value = _items.value.filterNot { it.id == itemId }
    }

    override suspend fun renameFolder(folderId: String, title: String) {
        _folders.value = _folders.value.map {
            if (it.id == folderId) it.copy(title = title) else it
        }
    }

    override suspend fun deleteFolder(folderId: String) {
        _folders.value = _folders.value.filterNot { it.id == folderId }
        _items.value = _items.value.filterNot { it.folderId == folderId }
    }

    override suspend fun addAppToFolder(app: LauncherApp, folderId: String) = Unit

    override suspend fun removeAppFromFolder(itemId: String) = Unit
}

/** Settings repository fake whose settings snapshot is a plain StateFlow. */
class FakeSettingsRepository(
    initial: ColorDroidSettings = ColorDroidSettings(),
) : SettingsRepository {

    private val _settings = MutableStateFlow(initial)
    override val settings: Flow<ColorDroidSettings> = _settings.asStateFlow()

    override suspend fun setThemePreset(presetId: String) {
        _settings.value = _settings.value.copy(themePreset = presetId)
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    override suspend fun setWallpaperAwareColors(enabled: Boolean) {
        _settings.value = _settings.value.copy(wallpaperAwareColors = enabled)
    }

    override suspend fun setGridColumns(columns: Int) {
        _settings.value = _settings.value.copy(gridColumns = columns)
    }

    override suspend fun setIconSize(size: IconSize) {
        _settings.value = _settings.value.copy(iconSize = size)
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        _settings.value = _settings.value.copy(hapticsEnabled = enabled)
    }

    override suspend fun setDockLabelsVisible(visible: Boolean) {
        _settings.value = _settings.value.copy(dockLabelsVisible = visible)
    }

    override suspend fun setManualWeatherLocation(location: String) {
        _settings.value = _settings.value.copy(manualWeatherLocation = location)
    }
}
