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

package com.colordroid.app.aqua

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.colordroid.designsystem.theme.ColorDroidTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * P2 suite for the Aqua capsule (Phase 0.4, suite 9).
 *
 * Asserts the [ActivityState] contract and the [AquaCapsule] collapsed /
 * expanded semantics including null-state hiding, through the real
 * ColorDroid theme (dynamic color off so Robolectric renders the static
 * token scheme deterministically).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AquaActivityStateTest {

    @get:Rule
    val composeRule = createComposeRule()

    // ---- ActivityState contract (pure JVM) -----------------------------------

    @Test
    fun activityState_carriesTitleAndSubtitle() {
        val state = ActivityState(title = "Timer", subtitle = "05:00 remaining")

        assertThat(state.title).isEqualTo("Timer")
        assertThat(state.subtitle).isEqualTo("05:00 remaining")
    }

    @Test
    fun activityState_isAValueObject() {
        val a = ActivityState("Timer", "05:00")
        val b = ActivityState("Timer", "05:00")

        assertThat(a).isEqualTo(b)
        assertThat(a.copy(subtitle = "04:59").subtitle).isEqualTo("04:59")
    }

    // ---- AquaCapsule with an active state --------------------------------------

    @Test
    fun capsule_collapsed_showsTitleOnly_andExposesButtonSemantics() {
        composeRule.setContent {
            ColorDroidTheme(dynamicColor = false) {
                AquaCapsule(state = ActivityState("Timer", "05:00 remaining"))
            }
        }

        // The capsule surface carries an accessible description and title.
        composeRule.onNodeWithContentDescription("Activity: Timer")
            .assertExists()
        composeRule.onNodeWithText("Timer").assertIsDisplayed()

        // Collapsed: the subtitle is not visible yet.
        composeRule.onNodeWithText("05:00 remaining").assertDoesNotExist()
    }

    @Test
    fun capsule_clickExpands_andShowsSubtitle() {
        composeRule.setContent {
            ColorDroidTheme(dynamicColor = false) {
                AquaCapsule(state = ActivityState("Timer", "05:00 remaining"))
            }
        }

        composeRule.onNodeWithContentDescription("Activity: Timer").performClick()

        composeRule.onNodeWithText("05:00 remaining").assertIsDisplayed()
    }

    @Test
    fun capsule_nullState_hidesTheCapsuleEntirely() {
        composeRule.setContent {
            ColorDroidTheme(dynamicColor = false) {
                AquaCapsule(state = null)
            }
        }

        composeRule.onNodeWithContentDescription("Activity: Timer")
            .assertDoesNotExist()
        composeRule.onNodeWithText("Timer").assertDoesNotExist()
    }

    @Test
    fun capsule_exactlyOneCapsulePerState() {
        composeRule.setContent {
            ColorDroidTheme(dynamicColor = false) {
                AquaCapsule(state = ActivityState("Stopwatch", "00:42"))
            }
        }

        composeRule.onAllNodesWithContentDescription("Activity: Stopwatch")
            .assertCountEquals(1)
    }
}
