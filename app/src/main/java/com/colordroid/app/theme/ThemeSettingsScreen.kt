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

package com.colordroid.app.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.colordroid.app.data.repository.IconSize
import com.colordroid.app.data.repository.ThemeMode
import com.colordroid.designsystem.components.ColorDroidText

/**
 * ColorDroid theme settings screen (Phase 2): preset selection, light /
 * dark / system mode, wallpaper-aware color toggle, grid size, icon size,
 * haptics and dock labels. Every control persists through the DataStore
 * settings repository and falls back to defaults when a value is invalid.
 */
@Composable
fun ThemeSettingsScreen(
    state: com.colordroid.app.launcher.LauncherUiState,
    viewModel: com.colordroid.app.launcher.LauncherViewModel,
    onClose: () -> Unit,
) {
    val settings = state.settings

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose, modifier = Modifier.semantics(mergeDescendants = true) {
                    contentDescription = "Close theme settings"
                    role = Role.Button
                }) {
                    Text("Close")
                }
                Spacer(modifier = Modifier.width(8.dp))
                ColorDroidText(
                    text = "Theme",
                    style = MaterialTheme.typography.headlineMedium,
                )
            }

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                item {
                    // APP-15: honest scope statement — presets persist, but
                    // no preset palettes exist yet.
                    ColorDroidText(
                        "Preset palettes arrive with the design-token consolidation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                items(ColorDroidPresets.All, key = { it.id }) { preset ->
                    ThemePresetRow(
                        preset = preset,
                        selected = settings.themePreset == preset.id,
                        onSelect = { viewModel.setThemePreset(preset.id) },
                    )
                }

                item { SectionLabel("Theme mode") }
                items(ThemeMode.entries) { mode ->
                    ThemeModeRow(
                        mode = mode,
                        selected = settings.themeMode == mode,
                        onSelect = { viewModel.setThemeMode(mode) },
                    )
                }

                item {
                    SwitchRow(
                        label = "Wallpaper-aware colors",
                        description = "Material You dynamic color on Android 12+.",
                        checked = settings.wallpaperAwareColors,
                        onCheckedChange = { viewModel.setWallpaperAwareColors(it) },
                    )
                }

                item { SectionLabel("Grid columns") }
                items(listOf(4, 5)) { columns ->
                    RadioRow(
                        label = "$columns columns",
                        selected = settings.gridColumns == columns,
                        onSelect = { viewModel.setGridColumns(columns) },
                    )
                }

                item { SectionLabel("Icon size") }
                items(IconSize.entries) { size ->
                    RadioRow(
                        label = size.name.lowercase().replaceFirstChar { it.uppercase() },
                        selected = settings.iconSize == size,
                        onSelect = { viewModel.setIconSize(size) },
                    )
                }

                item {
                    SwitchRow(
                        label = "Haptic feedback",
                        description = "Short vibration on launcher interactions.",
                        checked = settings.hapticsEnabled,
                        onCheckedChange = { viewModel.setHapticsEnabled(it) },
                    )
                }

                item {
                    SwitchRow(
                        label = "Dock labels",
                        description = "Show app names under dock icons.",
                        checked = settings.dockLabelsVisible,
                        onCheckedChange = { viewModel.setDockLabelsVisible(it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Spacer(modifier = Modifier.height(16.dp))
    ColorDroidText(text = text, style = MaterialTheme.typography.titleMedium)
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
private fun ThemePresetRow(
    preset: ThemePreset,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "${preset.name}: ${preset.description}"
                role = Role.RadioButton
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            ColorDroidText(preset.name, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(2.dp))
            ColorDroidText(preset.description, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Radio(selected = selected, onClick = onSelect)
    }
}

@Composable
private fun ThemeModeRow(
    mode: ThemeMode,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    RadioRow(
        label = mode.name.lowercase().replaceFirstChar { it.uppercase() },
        selected = selected,
        onSelect = onSelect,
    )
}

@Composable
private fun RadioRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                role = Role.RadioButton
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColorDroidText(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(8.dp))
        Radio(selected = selected, onClick = onSelect)
    }
}

@Composable
private fun SwitchRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "$label. $description"
                role = Role.Switch
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            ColorDroidText(label, style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.height(2.dp))
            ColorDroidText(description, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun Radio(selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(20.dp)
            .height(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(50),
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ) {}
    }
}
