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

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * DataStore-backed [SettingsRepository] implementation (Phase 2).
 *
 * All persisted values are validated at read time; invalid values fall
 * back to defaults so a corrupted or legacy preference never crashes the
 * launcher.
 */
private val Context.colorDroidSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "colordroid_settings",
)

class DataStoreSettingsRepository(
    private val context: Context,
) : SettingsRepository {

    private object Keys {
        val ThemePreset = stringPreferencesKey("theme_preset")
        val ThemeMode = stringPreferencesKey("theme_mode")
        val WallpaperAwareColors = booleanPreferencesKey("wallpaper_aware_colors")
        val GridColumns = intPreferencesKey("grid_columns")
        val IconSize = stringPreferencesKey("icon_size")
        val HapticsEnabled = booleanPreferencesKey("haptics_enabled")
        val DockLabelsVisible = booleanPreferencesKey("dock_labels_visible")
    }

    override val settings: Flow<ColorDroidSettings> =
        context.colorDroidSettingsDataStore.data.map { prefs ->
            ColorDroidSettings(
                themePreset = prefs[Keys.ThemePreset] ?: ColorDroidSettings().themePreset,
                themeMode = prefs[Keys.ThemeMode]?.let { value ->
                    runCatching { ThemeMode.valueOf(value) }.getOrNull()
                } ?: ThemeMode.SYSTEM,
                wallpaperAwareColors = prefs[Keys.WallpaperAwareColors]
                    ?: ColorDroidSettings().wallpaperAwareColors,
                gridColumns = prefs[Keys.GridColumns]
                    ?.takeIf { it == 4 || it == 5 }
                    ?: ColorDroidSettings().gridColumns,
                iconSize = prefs[Keys.IconSize]?.let { value ->
                    runCatching { IconSize.valueOf(value) }.getOrNull()
                } ?: IconSize.BALANCED,
                hapticsEnabled = prefs[Keys.HapticsEnabled] ?: ColorDroidSettings().hapticsEnabled,
                dockLabelsVisible = prefs[Keys.DockLabelsVisible]
                    ?: ColorDroidSettings().dockLabelsVisible,
            )
        }

    override suspend fun setThemePreset(presetId: String) = context.colorDroidSettingsDataStore.edit {
        it[Keys.ThemePreset] = presetId
    }

    override suspend fun setThemeMode(mode: ThemeMode) = context.colorDroidSettingsDataStore.edit {
        it[Keys.ThemeMode] = mode.name
    }

    override suspend fun setWallpaperAwareColors(enabled: Boolean) =
        context.colorDroidSettingsDataStore.edit {
            it[Keys.WallpaperAwareColors] = enabled
        }

    override suspend fun setGridColumns(columns: Int) = context.colorDroidSettingsDataStore.edit {
        it[Keys.GridColumns] = columns.coerceIn(4, 5)
    }

    override suspend fun setIconSize(size: IconSize) = context.colorDroidSettingsDataStore.edit {
        it[Keys.IconSize] = size.name
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) =
        context.colorDroidSettingsDataStore.edit {
            it[Keys.HapticsEnabled] = enabled
        }

    override suspend fun setDockLabelsVisible(visible: Boolean) =
        context.colorDroidSettingsDataStore.edit {
            it[Keys.DockLabelsVisible] = visible
        }
}
