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

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * ARCH-20: the launcher-driven capsule state. A running timer or stopwatch
 * (ColorDroid's own hoisted Clock state, APP-10) produces a visible
 * [ActivityState]; no activity produces null, which hides the capsule.
 * The mapping is honest: timer/stopwatch only — never other apps'
 * notifications.
 */
class LauncherActivityStateTest {

    @Test
    fun noActivity_returnsNull_capsuleHidden() {
        val state = buildLauncherActivityState(
            timerTargetMs = null,
            stopwatchStart = null,
            stopwatchElapsedMs = 0L,
            nowMs = 1_000L,
        )

        assertThat(state).isNull()
    }

    @Test
    fun runningTimer_producesTimerStateWithRemaining() {
        val state = buildLauncherActivityState(
            timerTargetMs = 1_000L + 65_000L, // 1 m 5 s remaining
            stopwatchStart = null,
            stopwatchElapsedMs = 0L,
            nowMs = 1_000L,
        )

        assertThat(state).isNotNull()
        assertThat(state!!.title).isEqualTo("Timer")
        assertThat(state.subtitle).isEqualTo("Remaining: 1 m 5 s")
    }

    @Test
    fun expiredTimer_reportsDone_andNeverNegative() {
        val state = buildLauncherActivityState(
            timerTargetMs = 500L, // already past
            stopwatchStart = null,
            stopwatchElapsedMs = 0L,
            nowMs = 1_000L,
        )

        assertThat(state!!.subtitle).isEqualTo("Remaining: 0 m 0 s - done")
    }

    @Test
    fun runningStopwatch_producesStopwatchStateWithElapsed() {
        val state = buildLauncherActivityState(
            timerTargetMs = null,
            stopwatchStart = 1_000L,
            stopwatchElapsedMs = 42_000L,
            nowMs = 1_000L,
        )

        assertThat(state).isNotNull()
        assertThat(state!!.title).isEqualTo("Stopwatch")
        assertThat(state.subtitle).isEqualTo("Elapsed: 0 m 42 s")
    }

    @Test
    fun timerWinsOverStopwatch() {
        val state = buildLauncherActivityState(
            timerTargetMs = 2_000_000L,
            stopwatchStart = 1_000L,
            stopwatchElapsedMs = 42_000L,
            nowMs = 1_000L,
        )

        assertThat(state!!.title).isEqualTo("Timer")
    }
}
