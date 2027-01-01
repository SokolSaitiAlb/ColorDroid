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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.uiMode.UI_MODE_NIGHT_YES
import androidx.compose.ui.unit.dp
import com.colordroid.designsystem.theme.ColorDroidTheme
import com.colordroid.designsystem.theme.toMaterial3Scheme
import com.colordroid.designsystem.tokens.ColorDroidTokens

/**
 * Theme preview showing all ColorDroid presets applied side by side
 * (Phase 2). Used for design review and as the visual reference for the
 * theme picker.
 */
@Composable
fun ThemePreview() {
    ColorDroidTheme {
        Surface(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                ColorDroidPresets.All.forEach { preset ->
                    PresetCard(preset)
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun PresetCard(preset: ThemePreset) {
    val tokenScheme = when (preset.id) {
        "living_dark" -> ColorDroidTokens.Dark
        else -> ColorDroidTokens.Light
    }
    MaterialTheme(colorScheme = tokenScheme.toMaterial3Scheme()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = preset.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "ThemePreview Light")
@Composable
private fun ThemePreviewLight() {
    ThemePreview()
}

@Preview(showBackground = true, name = "ThemePreview Dark", uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun ThemePreviewDark() {
    ThemePreview()
}
