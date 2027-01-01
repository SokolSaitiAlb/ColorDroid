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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.colordroid.designsystem.components.ColorDroidText

/**
 * ColorDroid Control Center (Phase 3): an in-app quick-control panel —
 * NOT a replacement for the system Quick Settings shade.
 *
 * Every control reports its real capability state:
 *  - Available: the operation is backed by a supported public Android API.
 *  - Handoff: the control opens the matching Android Settings screen.
 *  - Unavailable: the operation requires privileges an ordinary app does
 *    not hold, and the control is shown as unavailable rather than
 *    simulated.
 */
@Composable
fun ControlCenterScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    var torchOn by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose, modifier = Modifier.semantics(mergeDescendants = true) {
                    contentDescription = "Close control center"
                    role = Role.Button
                }) { Text("Close") }
                Spacer(modifier = Modifier.width(8.dp))
                ColorDroidText(
                    text = "Control Center",
                    style = MaterialTheme.typography.headlineMedium,
                )
            }

            ColorDroidText(
                text = "ColorDroid's Control Center is an in-app panel. It does " +
                    "not replace the Android Quick Settings shade.",
                style = MaterialTheme.typography.bodySmall,
            )

            ControlTile(
                label = "Brightness",
                status = if (SystemControls.canSetBrightness(context)) {
                    ControlStatus.AVAILABLE
                } else {
                    ControlStatus.HANDOFF
                },
                actionLabel = if (SystemControls.canSetBrightness(context)) {
                    "Adjust"
                } else {
                    "Open Android brightness"
                },
                onClick = { SystemControls.openBrightnessPanel(context) },
            )

            ControlTile(
                label = "Wi-Fi",
                status = ControlStatus.HANDOFF,
                actionLabel = "Open Android Wi-Fi settings",
                onClick = { SystemControls.Handoff.openWifiSettings(context) },
            )

            ControlTile(
                label = "Bluetooth",
                status = ControlStatus.HANDOFF,
                actionLabel = "Open Android Bluetooth settings",
                onClick = { SystemControls.Handoff.openBluetoothSettings(context) },
            )

            ControlTile(
                label = "Flashlight",
                status = if (SystemControls.canToggleFlashlight(context)) {
                    ControlStatus.AVAILABLE
                } else {
                    ControlStatus.UNAVAILABLE
                },
                actionLabel = if (SystemControls.canToggleFlashlight(context)) {
                    if (torchOn) "Turn off" else "Turn on"
                } else {
                    "Requires camera permission"
                },
                onClick = {
                    if (SystemControls.canToggleFlashlight(context)) {
                        torchOn = SystemControls.setFlashlight(context, !torchOn)
                    }
                },
            )

            ControlTile(
                label = "Rotation",
                status = if (SystemControls.canSetRotation(context)) {
                    ControlStatus.AVAILABLE
                } else {
                    ControlStatus.HANDOFF
                },
                actionLabel = "Open Android display settings",
                onClick = { SystemControls.Handoff.openDisplaySettings(context) },
            )
        }
    }
}

enum class ControlStatus { AVAILABLE, HANDOFF, UNAVAILABLE }

@Composable
private fun ControlTile(
    label: String,
    status: ControlStatus,
    actionLabel: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "$label: ${status.name.lowercase()}"
                role = Role.Button
            },
        shape = RoundedCornerShape(16.dp),
        color = when (status) {
            ControlStatus.AVAILABLE -> MaterialTheme.colorScheme.primaryContainer
            ControlStatus.HANDOFF -> MaterialTheme.colorScheme.surfaceContainerHigh
            ControlStatus.UNAVAILABLE -> MaterialTheme.colorScheme.surfaceContainerLowest
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                ColorDroidText(label, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(2.dp))
                ColorDroidText(
                    text = when (status) {
                        ControlStatus.AVAILABLE -> "Available"
                        ControlStatus.HANDOFF -> "Opens Android Settings"
                        ControlStatus.UNAVAILABLE -> "Unavailable in ColorDroid"
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.size(width = 8.dp, height = 8.dp)) {}
        }
    }
}
