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

import kotlinx.coroutines.flow.Flow

/**
 * Domain contract for ColorDroid user preferences persisted through
 * DataStore. Values are validated at read time; invalid persisted values
 * fall back to defaults.
 */
interface SettingsRepository {

    /** Observes the full settings snapshot. */
    val settings: Flow<ColorDroidSettings>

    /** Theme preset identifier (Phase 2 theme engine). */
    suspend fun setThemePreset(presetId: String)

    /** Light / dark / system theme mode. */
    suspend fun setThemeMode(mode: ThemeMode)

    /** Wallpaper-aware dynamic color toggle. */
    suspend fun setWallpaperAwareColors(enabled: Boolean)

    /** Launcher grid column count (4 or 5). */
    suspend fun setGridColumns(columns: Int)

    /** Icon presentation scale. */
    suspend fun setIconSize(size: IconSize)

    /** Haptic feedback toggle. */
    suspend fun setHapticsEnabled(enabled: Boolean)

    /** Dock label visibility toggle. */
    suspend fun setDockLabelsVisible(visible: Boolean)

    /** Persisted manual weather location (plain trimmed string). */
    suspend fun setManualWeatherLocation(location: String)
}

/** Theme modes supported by the Phase 2 theme engine. */
enum class ThemeMode { LIGHT, DARK, SYSTEM }

/** Launcher icon presentation scales. */
enum class IconSize { COMPACT, BALANCED, EXPANSIVE }

/** A validated snapshot of user preferences. */
data class ColorDroidSettings(
    val themePreset: String = "colordroid_default",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val wallpaperAwareColors: Boolean = false,
    val gridColumns: Int = 4,
    val iconSize: IconSize = IconSize.BALANCED,
    val hapticsEnabled: Boolean = true,
    val dockLabelsVisible: Boolean = false,
    val manualWeatherLocation: String = "",
)
