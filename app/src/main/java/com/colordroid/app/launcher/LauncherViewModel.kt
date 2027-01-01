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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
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
        object ThemeSettings : LauncherOverlay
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

    // ---- Combined UI state (ARCH-09) -----------------------------------------

    /**
     * The app list is re-loaded on every package change. The `onStart`
     * unit emission guarantees one initial load, so the first ui state is
     * never built from an empty app list.
     */
    private val appsFlow =
        appRepository.packageChanges
            .onStart { emit(Unit) }
            .map { appRepository.loadAllApps() }

    /** Pages, items, folders and the active page index in one emission. */
    private val workspaceFlow = combine(
        workspaceRepository.observePages(),
        workspaceRepository.observeItems(),
        workspaceRepository.observeFolders(),
        _currentPageIndex,
    ) { pages, items, folders, pageIndex ->
        WorkspaceSnapshot(pages, items, folders, pageIndex)
    }

    val uiState: StateFlow<LauncherUiState> =
        combine(
            appsFlow,
            workspaceFlow,
            settingsRepository.settings,
            _searchQuery,
        ) { apps, workspace, settings, searchQuery ->
            buildUiState(
                pages = workspace.pages,
                items = workspace.items,
                folders = workspace.folders,
                currentPageIndex = workspace.currentPageIndex,
                apps = apps,
                searchQuery = searchQuery,
                settings = settings,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LauncherUiState(),
        )

    init {
        viewModelScope.launch {
            // W3A-N1: bootstrap layout must follow the user's grid setting
            // (repository default is 4; the 5-column path was unreachable).
            val gridColumns = settingsRepository.settings.first().gridColumns
            workspaceRepository.initializeWorkspaceIfNeeded(appRepository.loadAllApps(), gridColumns)
        }
    }

    // ---- Overlay actions ----------------------------------------------------

    fun openOverlay(target: LauncherOverlay) {
        // ARCH-10: opening an overlay always starts from a clean slate.
        _searchQuery.value = ""
        _overlay.value = target
    }

    fun closeOverlay() {
        // ARCH-10: closing the overlay resets the search query so a stale
        // query can never leak into the next overlay session.
        _searchQuery.value = ""
        _overlay.value = LauncherOverlay.None
    }

    fun onHomeIntentReceived() {
        // ARCH-08 + ARCH-10: the home intent collapses the overlay, clears
        // any stale search query and always returns the workspace to
        // page 0 (register verification: "Overlay collapses + returns to
        // page 0").
        _searchQuery.value = ""
        _overlay.value = LauncherOverlay.None
        _currentPageIndex.value = 0
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setPage(index: Int) {
        _currentPageIndex.value = index.coerceAtLeast(0)
    }

    // ---- Clock state (APP-10) ----------------------------------------------
    // Timer and stopwatch live in the ViewModel so closing the Clock
    // overlay never loses a running timer.

    private val _timerTargetMs = MutableStateFlow<Long?>(null)
    val timerTargetMs: StateFlow<Long?> = _timerTargetMs.asStateFlow()

    private val _stopwatchStart = MutableStateFlow<Long?>(null)
    val stopwatchStart: StateFlow<Long?> = _stopwatchStart.asStateFlow()

    private val _stopwatchElapsedMs = MutableStateFlow(0L)
    val stopwatchElapsedMs: StateFlow<Long> = _stopwatchElapsedMs.asStateFlow()

    /** Starts the stopwatch with a second-boundary rate-gated ticker. */
    fun startStopwatch() {
        if (_stopwatchStart.value != null) return
        _stopwatchStart.value = System.currentTimeMillis()
        viewModelScope.launch {
            var lastSecond = -1L
            while (_stopwatchStart.value != null) {
                val start = _stopwatchStart.value ?: break
                val nowMs = System.currentTimeMillis()
                val second = nowMs / 1_000
                // Rate gate: only push a new value when the displayed
                // second actually changes, never more often than needed.
                if (second != lastSecond) {
                    lastSecond = second
                    _stopwatchElapsedMs.value = nowMs - start
                }
                delay(100)
            }
        }
    }

    fun stopStopwatch() {
        _stopwatchStart.value = null
    }

    fun resetStopwatch() {
        _stopwatchStart.value = null
        _stopwatchElapsedMs.value = 0
    }

    fun startTimer(minutes: Long) {
        if (minutes > 0) {
            _timerTargetMs.value = System.currentTimeMillis() + minutes * 60_000
        }
    }

    fun clearTimer() {
        _timerTargetMs.value = null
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

    fun setThemePreset(presetId: String) {
        viewModelScope.launch { settingsRepository.setThemePreset(presetId) }
    }

    fun setWallpaperAwareColors(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setWallpaperAwareColors(enabled) }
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

    fun setManualWeatherLocation(location: String) {
        viewModelScope.launch { settingsRepository.setManualWeatherLocation(location) }
    }

    // ---- UI state construction ----------------------------------------------

    private fun buildUiState(
        pages: List<WorkspacePage>,
        items: List<WorkspaceItem>,
        folders: List<WorkspaceFolder>,
        currentPageIndex: Int,
        apps: List<LauncherApp>,
        searchQuery: String,
        settings: ColorDroidSettings,
    ): LauncherUiState {
        val appMap = apps.associateBy { it.packageName }
        // ARCH-19 (light-touch): items pass straight through — the old
        // copyResolving no-op is gone.
        val resolvedItems = items
        // Folder resolution via one map built per emission (ARCH-09/19):
        // no O(n²) nested loop.
        val itemsByFolder = items.filter { it.folderId != null }.groupBy { it.folderId!! }
        val resolvedFolders = folders.map { folder ->
            val folderApps = itemsByFolder[folder.id].orEmpty()
                .mapNotNull { item -> item.packageName?.let(appMap::get) }
            folder.copy(apps = folderApps)
        }
        val filtered = if (searchQuery.isBlank()) {
            apps
        } else {
            apps.filter { it.label.contains(searchQuery, ignoreCase = true) }
        }
        return LauncherUiState(
            pages = pages,
            items = resolvedItems,
            folders = resolvedFolders,
            currentPageIndex = currentPageIndex,
            apps = apps,
            filteredApps = filtered,
            settings = settings,
        )
    }
}

/** Snapshot of pages, items, folders and the active page index. */
private data class WorkspaceSnapshot(
    val pages: List<WorkspacePage>,
    val items: List<WorkspaceItem>,
    val folders: List<WorkspaceFolder>,
    val currentPageIndex: Int,
)

/**
 * Snapshot of everything the launcher UI renders.
 */
data class LauncherUiState(
    val pages: List<WorkspacePage> = emptyList(),
    val items: List<WorkspaceItem> = emptyList(),
    val folders: List<WorkspaceFolder> = emptyList(),
    val currentPageIndex: Int = 0,
    val apps: List<LauncherApp> = emptyList(),
    val filteredApps: List<LauncherApp> = emptyList(),
    val settings: com.colordroid.app.data.repository.ColorDroidSettings =
        com.colordroid.app.data.repository.ColorDroidSettings(),
)
