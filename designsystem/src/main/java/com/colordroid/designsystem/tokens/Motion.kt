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

package com.colordroid.designsystem.tokens

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import kotlin.time.milliseconds

/**
 * ColorDroid motion tokens (durations and easings).
 *
 * Original ColorDroid identity — not derived from OPPO ColorOS.
 */
object ColorDroidMotion {

    val DurationInstant = 0.milliseconds
    val DurationShort = 150.milliseconds
    val DurationMedium = 300.milliseconds
    val DurationLong = 500.milliseconds
    val DurationSlow = 800.milliseconds

    val EasingLinear: Easing = LinearEasing
    val EasingStandard: Easing = FastOutSlowInEasing
}
