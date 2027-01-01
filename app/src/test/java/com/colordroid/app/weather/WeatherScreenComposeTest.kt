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

package com.colordroid.app.weather

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import com.colordroid.designsystem.theme.ColorDroidTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * W2A-N2: the manual weather location is throttled — typing alone never
 * persists, IME-done commits immediately, and the persisted value
 * pre-populates the field (persisted value wins across restarts). The
 * debounce seam is stretched to 1 hour so the "no write" assertions are
 * deterministic even on a slow test machine; the commit paths are
 * independent of the debounce.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WeatherScreenComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setContent(
        manualLocation: String = "",
        onManualLocationChange: (String) -> Unit = {},
    ) {
        composeRule.setContent {
            ColorDroidTheme(dynamicColor = false) {
                WeatherScreen(
                    manualLocation = manualLocation,
                    onManualLocationChange = onManualLocationChange,
                    onClose = {},
                    locationSaveDebounceMs = 3_600_000L,
                )
            }
        }
    }

    @Test
    fun typingAlone_neverPersists_imeDoneCommits() {
        var saved: String? = null
        setContent(onManualLocationChange = { saved = it })

        val input = composeRule.onNodeWithTag("weather_location_input")
        input.performTextInput("Tir")
        composeRule.waitForIdle()

        // W2A-N2 contract: keystrokes do NOT write DataStore.
        assertThat(saved).isNull()

        input.performTextInput("ana")
        composeRule.waitForIdle()
        assertThat(saved).isNull()

        input.performImeAction()
        composeRule.waitForIdle()

        assertThat(saved).isEqualTo("Tirana")
    }

    @Test
    fun persistedLocation_prePopulatesTheField() {
        setContent(manualLocation = "Berlin")

        // The persisted setting is the field's initial value, so after a
        // restart the persisted value wins.
        composeRule.onNodeWithText("Berlin").assertIsDisplayed()
    }
}
