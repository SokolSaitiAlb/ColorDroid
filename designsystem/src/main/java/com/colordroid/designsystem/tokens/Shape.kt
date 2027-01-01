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

import androidx.compose.foundation.shape.CornerRadius
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.percent

/**
 * ColorDroid shape tokens (corner radii).
 *
 * Original ColorDroid identity — not derived from OPPO ColorOS.
 */
object ColorDroidShape {

    val None = CornerRadius(0.dp)
    val ExtraSmall = CornerRadius(4.dp)
    val Small = CornerRadius(8.dp)
    val Medium = CornerRadius(12.dp)
    val Large = CornerRadius(16.dp)
    val ExtraLarge = CornerRadius(24.dp)
    val Full = CornerRadius(50.percent)
}
