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

package com.colordroid.app.weather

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.colordroid.designsystem.components.ColorDroidText
import kotlinx.coroutines.delay

/** W2A-N2: debounce window before a keystroke change is persisted. */
private const val LOCATION_SAVE_DEBOUNCE_MS = 500L

/**
 * ColorDroid Weather (Phase 5).
 *
 * NO weather data is invented. A network weather provider requires:
 *  1. An approved data source with documented attribution.
 *  2. The `INTERNET` permission (currently NOT declared in the manifest).
 *  3. Optional location permission (opt-in only).
 *
 * Until an approved provider is integrated, this surface shows an honest
 * "provider not configured" state rather than fabricated conditions.
 *
 * APP-07: the manual location persists through the settings repository.
 */
@Composable
fun WeatherScreen(
    manualLocation: String,
    onManualLocationChange: (String) -> Unit,
    onClose: () -> Unit,
    /**
     * Test seam: override the debounce window so tests can prove that
     * keystrokes alone never persist. Production uses the 500 ms default.
     */
    locationSaveDebounceMs: Long = LOCATION_SAVE_DEBOUNCE_MS,
) {
    var locationText by remember { mutableStateOf(manualLocation) }
    // W2A-N2: writes to DataStore are throttled — debounced after typing
    // stops, plus immediate commit on IME done or focus loss. The persisted
    // value still wins across restarts (initial value).
    var locationFocused by remember { mutableStateOf(false) }

    fun commitLocation() {
        if (locationText != manualLocation) {
            onManualLocationChange(locationText)
        }
    }

    LaunchedEffect(locationText) {
        if (locationText != manualLocation) {
            delay(locationSaveDebounceMs)
            onManualLocationChange(locationText)
        }
    }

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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.semantics(mergeDescendants = true) {
                        contentDescription = "Close weather"
                        role = Role.Button
                    },
                ) { Text("Close") }
                Spacer(modifier = Modifier.width(8.dp))
                ColorDroidText("Weather", style = MaterialTheme.typography.headlineMedium)
            }

            Spacer(modifier = Modifier.height(24.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    ColorDroidText(
                        "No weather source configured",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ColorDroidText(
                        "ColorDroid does not display invented weather data. A provider " +
                            "requires an approved, attributed source and the INTERNET " +
                            "permission, which is not yet declared. Conditions, hourly " +
                            "and daily forecasts will appear here once a source is wired.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            ColorDroidText("Manual location (saved for when a provider is wired)", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = locationText,
                onValueChange = { locationText = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weather_location_input")
                    .onFocusChanged { state ->
                        // Commit immediately when the field loses focus.
                        if (locationFocused && !state.isFocused) {
                            commitLocation()
                        }
                        locationFocused = state.isFocused
                    },
                placeholder = { ColorDroidText("e.g. Tirana") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { commitLocation() }),
            )

            Spacer(modifier = Modifier.height(16.dp))

            ColorDroidText(
                text = "Location-based weather is opt-in: the location permission is " +
                    "requested only when the user enables location weather.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
