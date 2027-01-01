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

package com.colordroid.app.aqua

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.colordroid.designsystem.ColorDroidAccessibility
import com.colordroid.designsystem.components.ColorDroidText

/**
 * ColorDroid Aqua Dynamics-inspired contextual activity surface (Phase 6).
 *
 * A compact, in-app/launcher-embedded capsule that presents ColorDroid's
 * own activity state (timer, stopwatch, music browsing) with expand and
 * collapse interaction. It does NOT read other apps' notifications, does
 * NOT use NotificationListenerService, and does NOT replace the system
 * dynamic island, lock screen, or notification shade.
 */
data class ActivityState(
    val title: String,
    val subtitle: String,
)

/**
 * Compact contextual capsule. Collapsed shows title only; expanded shows
 * title + subtitle and respects reduced motion.
 */
private const val CAPTURE_MOTION_BASE_MS = 220

@Composable
fun AquaCapsule(
    state: ActivityState?,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { androidx.compose.runtime.mutableStateOf(false) }

    // DS-09: every transition duration goes through the motion engine, so
    // reduced motion collapses the animations to zero instead of the raw
    // tween() default.
    val durationMs = ColorDroidMotionEngine.transitionDuration(CAPTURE_MOTION_BASE_MS)

    AnimatedVisibility(
        visible = state != null,
        enter = fadeIn(tween(durationMs)) + expandVertically(tween(durationMs)),
        exit = fadeOut(tween(durationMs)) + shrinkVertically(tween(durationMs)),
    ) {
        Surface(
            onClick = { expanded = !expanded },
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = "Activity: ${state?.title}"
                    role = Role.Button
                },
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ColorDroidText(
                        text = state?.title ?: "",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                }
                AnimatedVisibility(
                    visible = expanded && state != null,
                    enter = fadeIn(tween(durationMs)) + expandVertically(tween(durationMs)),
                    exit = fadeOut(tween(durationMs)) + shrinkVertically(tween(durationMs)),
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(4.dp))
                        ColorDroidText(
                            text = state?.subtitle ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Motion engine primitives for Phase 6: consistent durations derived from
 * the design system's motion tokens, with reduced-motion awareness so
 * transitions collapse when the user disables animations.
 */
object ColorDroidMotionEngine {

    @Composable
    fun transitionDuration(baseMs: Int): Int {
        val reduced = ColorDroidAccessibility.shouldReduceMotion()
        return if (reduced) 0 else baseMs
    }
}
