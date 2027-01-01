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

package com.colordroid.app.settings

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.colordroid.app.data.repository.ThemeMode
import com.colordroid.app.launcher.LauncherViewModel
import com.colordroid.designsystem.components.ColorDroidText

/**
 * ColorDroid settings home (Phase 3): category navigation into theme,
 * display, sound, apps & notifications, privacy, storage, battery and
 * about. Every control is either backed by a supported ColorDroid
 * preference or hands off to the matching Android Settings screen —
 * nothing simulates an unavailable system control.
 */
@Composable
fun SettingsScreen(
    state: com.colordroid.app.launcher.LauncherUiState,
    viewModel: com.colordroid.app.launcher.LauncherViewModel,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val settings = state.settings

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.semantics(mergeDescendants = true) {
                        contentDescription = "Close settings"
                        role = Role.Button
                    },
                ) { Text("Close") }
                Spacer(modifier = Modifier.width(8.dp))
                ColorDroidText(
                    text = "ColorDroid Settings",
                    style = MaterialTheme.typography.headlineMedium,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SettingsCategory("ColorDroid apps") {
                    AppLaunchButton("Gallery") { viewModel.openOverlay(LauncherViewModel.LauncherOverlay.Gallery) }
                    AppLaunchButton("Files") { viewModel.openOverlay(LauncherViewModel.LauncherOverlay.Files) }
                    AppLaunchButton("Notes") { viewModel.openOverlay(LauncherViewModel.LauncherOverlay.Notes) }
                    AppLaunchButton("Clock") { viewModel.openOverlay(LauncherViewModel.LauncherOverlay.Clock) }
                    AppLaunchButton("Weather") { viewModel.openOverlay(LauncherViewModel.LauncherOverlay.Weather) }
                    AppLaunchButton("Music") { viewModel.openOverlay(LauncherViewModel.LauncherOverlay.Music) }
                    AppLaunchButton("Control Center") { viewModel.openOverlay(LauncherViewModel.LauncherOverlay.ControlCenter) }
                }

                SettingsCategory("Theme") {
                    ColorDroidText("Preset: ${settings.themePreset}", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsHandoffButton("Open theme settings") {
                        viewModel.openOverlay(LauncherViewModel.LauncherOverlay.ThemeSettings)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ThemeModeRow("System", settings.themeMode == ThemeMode.SYSTEM) { viewModel.setThemeMode(ThemeMode.SYSTEM) }
                    ThemeModeRow("Light", settings.themeMode == ThemeMode.LIGHT) { viewModel.setThemeMode(ThemeMode.LIGHT) }
                    ThemeModeRow("Dark", settings.themeMode == ThemeMode.DARK) { viewModel.setThemeMode(ThemeMode.DARK) }
                    Spacer(modifier = Modifier.height(8.dp))
                    HapticSwitch("Haptic feedback", settings.hapticsEnabled) { viewModel.setHapticsEnabled(it) }
                }

                SettingsCategory("Display") {
                    ColorDroidText(
                        "Brightness, wallpaper and display-size controls are owned by Android.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsHandoffButton("Open Android display settings") {
                        SystemControls.Handoff.openDisplaySettings(context)
                    }
                    SettingsHandoffButton("Request write-settings access") {
                        SystemControls.Handoff.openWriteSettingsRequest(context)
                    }
                }

                SettingsCategory("Sound") {
                    ColorDroidText(
                        "System volume and ringtones are owned by Android.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsHandoffButton("Open Android sound settings") {
                        SystemControls.Handoff.openSoundSettings(context)
                    }
                }

                SettingsCategory("Apps & notifications") {
                    SettingsHandoffButton("Open Android notification settings") {
                        SystemControls.Handoff.openNotificationSettings(context)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    SettingsHandoffButton("Open Android privacy settings") {
                        SystemControls.Handoff.openPrivacySettings(context)
                    }
                }

                SettingsCategory("Battery & storage") {
                    SettingsHandoffButton("Open Android battery settings") {
                        SystemControls.Handoff.openBatterySaverSettings(context)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    SettingsHandoffButton("Open Android storage settings") {
                        SystemControls.Handoff.openInternalStorageSettings(context)
                    }
                }

                SettingsCategory("About ColorDroid") {
                    ColorDroidText(
                        "ColorDroid is an independent, no-root Android experience. " +
                            "It cannot replace the Android SystemUI, lock screen, or " +
                            "notification shade. Licensed under Apache-2.0.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SettingsCategory(title: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            ColorDroidText(title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun ThemeModeRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    // APP-03: selectable() carries the selection state and the radio
    // role through the standard accessibility path (no manual semantics).
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onSelect,
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColorDroidText(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (selected) "Selected" else "",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun HapticSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                role = Role.Switch
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColorDroidText(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(8.dp))
        androidx.compose.material3.Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AppLaunchButton(label: String, onClick: () -> Unit) {
    SettingsHandoffButton(label, onClick)
}

@Composable
private fun SettingsHandoffButton(label: String, onClick: () -> Unit) {    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = label
                role = Role.Button
            },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Box(modifier = Modifier.padding(12.dp)) {
            ColorDroidText(label, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
