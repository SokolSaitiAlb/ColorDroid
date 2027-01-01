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

import androidx.compose.material3.DefaultElevations
import androidx.compose.ui.unit.dp

/**
 * ColorDroid elevation tokens.
 *
 * Original ColorDroid identity — not derived from OPPO ColorOS.
 */
object ColorDroidElevation {

    val None = 0.dp
    val Light = 1.dp
    val Medium = 2.dp
    val High = 4.dp
    val Heavy = 8.dp

    /**
     * Material 3 [DefaultElevations] built from the ColorDroid elevation
     * tokens, for use with Material 3 surfaces (Card, Scaffold, etc.).
     */
    val Default = DefaultElevations(
        default = Light,
        pressed = Medium,
        focused = High,
        hovered = Light,
        dragged = High
    )
}
