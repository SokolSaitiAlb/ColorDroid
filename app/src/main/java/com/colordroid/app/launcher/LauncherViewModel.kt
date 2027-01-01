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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.colordroid.app.data.repository.AppRepository
import com.colordroid.app.data.repository.ColorDroidSettings
import com.colordroid.app.data.repository.SettingsRepository
import com.colordroid.app.data.repository.WorkspaceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch

/**
 * Central UI state holder for the ColorDroid launcher (Phase 2).
 *
 * Combines the app list, workspace flows and user settings into a single
 * [LauncherUiState] `StateFlow`, and owns the mutually exclusive overlay
 * state machine plus all launcher actions.
 */
class LauncherViewModel(
    private val appRepository: AppRepository,
    private val workspaceRepository: WorkspaceRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    // ---- Overlay state -----------------------------------------------------

    /** Mutually exclusive overlay states for the launcher root. */
    sealed interface LauncherOverlay {
        object None : LauncherOverlay
        object AppDrawer : LauncherOverlay
        object Search : LauncherOverlay
        object Settings : LauncherOverlay
        object ControlCenter : LauncherOverlay
        object Gallery : LauncherOverlay
        object Files : LauncherOverlay
        object Notes : LauncherOverlay
        object Clock : LauncherOverlay
        object Weather : LauncherOverlay
        object Music : LauncherOverlay
        data class Folder(val folderId: String) : LauncherOverlay
    }

    private val _overlay = MutableStateFlow<LauncherOverlay>(LauncherOverlay.None)
    val overlay: StateFlow<LauncherOverlay> = _overlay.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _currentPageIndex = MutableStateFlow(0)
    val currentPageIndex: StateFlow<Int> = _currentPageIndex.asStateFlow()

    // ---- Combined UI state ---------------------------------------------------

    val uiState: StateFlow<LauncherUiState> =
        combine(
            appRepository.packageChanges,
            workspaceRepository.observePages(),
            workspaceRepository.observeItems(),
            workspaceRepository.observeFolders(),
            settingsRepository.settings,
        ) { _, pages, items, folders, settings ->
            val apps = appRepository.loadAllApps()
            buildUiState(pages, items, folders, apps, settings)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LauncherUiState(),
        )

    init {
        viewModelScope.launch {
            workspaceRepository.initializeWorkspaceIfNeeded(appRepository.loadAllApps())
        }
    }

    // ---- Overlay actions ----------------------------------------------------

    fun openOverlay(target: LauncherOverlay) {
        _overlay.value = target
    }

    fun closeOverlay() {
        _overlay.value = LauncherOverlay.None
    }

    fun onHomeIntentReceived() {
        if (_overlay.value != LauncherOverlay.None) {
            closeOverlay()
        } else {
            _currentPageIndex.value = 0
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setPage(index: Int) {
        _currentPageIndex.value = index.coerceAtLeast(0)
    }

    // ---- App actions ---------------------------------------------------------

    fun launchApp(app: LauncherApp) {
        appRepository.launchApp(app)
    }

    fun openAppDetails(app: LauncherApp) {
        appRepository.openAppDetails(app.packageName)
    }

    fun requestUninstall(app: LauncherApp) {
        appRepository.requestUninstall(app)
    }

    // ---- Workspace actions ---------------------------------------------------

    fun moveItem(itemId: String, cellX: Int, cellY: Int) {
        viewModelScope.launch { workspaceRepository.moveItem(itemId, cellX, cellY) }
    }

    fun renameFolder(folderId: String, title: String) {
        viewModelScope.launch { workspaceRepository.renameFolder(folderId, title) }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            workspaceRepository.deleteFolder(folderId)
            if ((_overlay.value as? LauncherOverlay.Folder)?.folderId == folderId) {
                closeOverlay()
            }
        }
    }

    fun removeItem(itemId: String) {
        viewModelScope.launch {
            workspaceRepository.removeItem(itemId)
            // A stale context menu is dismissed by the overlay reset below.
            if (_overlay.value != LauncherOverlay.None) {
                closeOverlay()
            }
        }
    }

    // ---- Settings actions ----------------------------------------------------

    fun setThemeMode(mode: com.colordroid.app.data.repository.ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setGridColumns(columns: Int) {
        viewModelScope.launch { settingsRepository.setGridColumns(columns) }
    }

    fun setIconSize(size: com.colordroid.app.data.repository.IconSize) {
        viewModelScope.launch { settingsRepository.setIconSize(size) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) }
    }

    fun setDockLabelsVisible(visible: Boolean) {
        viewModelScope.launch { settingsRepository.setDockLabelsVisible(visible) }
    }

    // ---- UI state construction ----------------------------------------------

    private fun buildUiState(
        pages: List<WorkspacePage>,
        items: List<WorkspaceItem>,
        folders: List<WorkspaceFolder>,
        apps: List<LauncherApp>,
        settings: ColorDroidSettings,
    ): LauncherUiState {
        val appMap = apps.associateBy { it.packageName }
        val resolvedItems = items.map { item ->
            val app = item.packageName?.let { pkg -> appMap[pkg] }
            item.copyResolving(app)
        }
        val resolvedFolders = folders.map { folder ->
            val folderApps = apps.filter { app ->
                items.any { it.folderId == folder.id && it.packageName == app.packageName }
            }
            folder.copy(apps = folderApps)
        }
        val filtered = if (_searchQuery.value.isBlank()) {
            apps
        } else {
            apps.filter { it.label.contains(_searchQuery.value, ignoreCase = true) }
        }
        return LauncherUiState(
            pages = pages,
            items = resolvedItems,
            folders = resolvedFolders,
            apps = apps,
            filteredApps = filtered,
            settings = settings,
        )
    }

    private fun WorkspaceItem.copyResolving(app: LauncherApp?): WorkspaceItem = this
}

/**
 * Snapshot of everything the launcher UI renders.
 */
data class LauncherUiState(
    val pages: List<WorkspacePage> = emptyList(),
    val items: List<WorkspaceItem> = emptyList(),
    val folders: List<WorkspaceFolder> = emptyList(),
    val apps: List<LauncherApp> = emptyList(),
    val filteredApps: List<LauncherApp> = emptyList(),
    val settings: com.colordroid.app.data.repository.ColorDroidSettings =
        com.colordroid.app.data.repository.ColorDroidSettings(),
)
