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

package com.colordroid.app.clock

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.colordroid.designsystem.components.ColorDroidText
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * ColorDroid Clock (Phase 5): clock, stopwatch and timer in one surface.
 *
 * APP-10: the timer target and stopwatch start/elapsed live in
 * [LauncherViewModel], so closing this overlay never loses a running
 * timer. The UI tick is rate-gated to second boundaries.
 *
 * Alarms are NOT implemented here: setting exact system alarms requires
 * `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` special access and a
 * dedicated scheduling flow, which is deferred to a follow-up iteration
 * with explicit permission UX. Nothing in this screen pretends an alarm
 * is set.
 */
@Composable
fun ClockScreen(
    viewModel: com.colordroid.app.launcher.LauncherViewModel,
    onClose: () -> Unit,
) {
    val stopwatchStart by viewModel.stopwatchStart.collectAsState()
    val stopwatchElapsed by viewModel.stopwatchElapsedMs.collectAsState()
    val timerTargetMs by viewModel.timerTargetMs.collectAsState()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Rate-gated tick: state is only recomposed when the displayed second
    // actually changes, never faster.
    LaunchedEffect(Unit) {
        var lastSecond = -1L
        while (true) {
            val nowMs = System.currentTimeMillis()
            val second = nowMs / 1_000
            if (second != lastSecond) {
                lastSecond = second
                now = nowMs
            }
            kotlinx.coroutines.delay(100L)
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
                        contentDescription = "Close clock"
                        role = Role.Button
                    },
                ) { Text("Close") }
                Spacer(modifier = Modifier.width(8.dp))
                ColorDroidText("Clock", style = MaterialTheme.typography.headlineMedium)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ---- World clock ----
            val zone = ZoneId.systemDefault()
            val localTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(now), zone)
            val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
            val dateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")

            ColorDroidText(
                text = localTime.format(timeFormatter),
                style = MaterialTheme.typography.displaySmall,
            )
            ColorDroidText(
                text = localTime.format(dateFormatter),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(8.dp))

            ColorDroidText(
                text = "Time zone: ${zone.id}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(24.dp))

            // ---- Stopwatch ----
            ColorDroidText("Stopwatch", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            ColorDroidText(
                text = formatElapsed(stopwatchElapsed),
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row {
                Surface(
                    onClick = {
                        if (stopwatchStart == null) viewModel.startStopwatch()
                        else viewModel.stopStopwatch()
                    },
                    modifier = Modifier.semantics(mergeDescendants = true) {
                        contentDescription = if (stopwatchStart == null) "Start stopwatch" else "Stop stopwatch"
                        role = Role.Button
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Box(modifier = Modifier.padding(12.dp)) {
                        Text(
                            if (stopwatchStart == null) "Start" else "Stop",
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = { viewModel.resetStopwatch() },
                    modifier = Modifier.semantics(mergeDescendants = true) {
                        contentDescription = "Reset stopwatch"
                        role = Role.Button
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Box(modifier = Modifier.padding(12.dp)) { Text("Reset") }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ---- Timer ----
            var timerInput by remember { mutableStateOf("") }
            ColorDroidText("Timer", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = timerInput,
                onValueChange = { timerInput = it.filter { ch -> ch.isDigit() } },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { ColorDroidText("Minutes") },
                singleLine = true,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row {
                Surface(
                    onClick = {
                        val minutes = timerInput.toLongOrNull()
                        if (minutes != null && minutes > 0) {
                            viewModel.startTimer(minutes)
                        }
                    },
                    modifier = Modifier.semantics(mergeDescendants = true) {
                        contentDescription = "Start timer"
                        role = Role.Button
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Box(modifier = Modifier.padding(12.dp)) {
                        Text("Start", color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                if (timerTargetMs != null) {
                    val remaining = (timerTargetMs!! - now).coerceAtLeast(0)
                    ColorDroidText(
                        "Remaining: ${formatElapsed(remaining)}" + if (remaining == 0L) " — done" else "",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            ColorDroidText(
                text = "Alarms are deferred: exact-alarm scheduling requires the " +
                    "SCHEDULE_EXACT_ALARM special access and its own permission flow.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatElapsed(ms: Long): String {
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "$hours h $minutes m $seconds s" else "$minutes m $seconds s"
}
