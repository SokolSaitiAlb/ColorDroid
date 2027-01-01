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

/**
 * ARCH-20: builds the launcher's AquaCapsule state from ColorDroid's OWN
 * hoisted activity state — the Clock's timer/stopwatch (APP-10). This is
 * explicitly NOT a notification-listener surface: no other app's
 * notifications, no NotificationListenerService, no system dynamic island.
 *
 * Priority: a running timer wins over a running stopwatch (both can be
 * active at once through APP-10's independent state). No active activity
 * returns null, which hides the capsule entirely (empty-state contract).
 */
fun buildLauncherActivityState(
    timerTargetMs: Long?,
    stopwatchStart: Long?,
    stopwatchElapsedMs: Long,
    nowMs: Long,
): ActivityState? {
    if (timerTargetMs != null) {
        val remaining = (timerTargetMs - nowMs).coerceAtLeast(0)
        return ActivityState(
            title = "Timer",
            subtitle = "Remaining: ${formatElapsed(remaining)}" +
                if (remaining == 0L) " - done" else "",
        )
    }
    if (stopwatchStart != null) {
        return ActivityState(
            title = "Stopwatch",
            subtitle = "Elapsed: ${formatElapsed(stopwatchElapsedMs)}",
        )
    }
    return null
}

/** Same display format as the Clock screen's own readout. */
internal fun formatElapsed(ms: Long): String {
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "$hours h $minutes m $seconds s" else "$minutes m $seconds s"
}
