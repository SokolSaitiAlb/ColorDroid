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

import androidx.compose.ui.graphics.Color

/**
 * ColorDroid color tokens.
 *
 * Original ColorDroid identity — not derived from OPPO ColorOS and not
 * derived from any OPPO proprietary palette.
 *
 * Colors are expressed as ARGB [Int] tokens. Consume them from Compose UI
 * code with [Color](androidx.compose.ui.graphics.Color)'s `Color(Int)`
 * constructor, e.g. `Color(ColorDroidColor.Primary)`.
 */
object ColorDroidColor {

    // ---- Brand palette ----
    val BrandPrimary = 0xFF6366F1
    val BrandSecondary = 0xFFF59E0B
    val BrandAccent = 0xFF10B981

    // ---- Semantic tokens (light theme) ----
    val Primary = 0xFF6366F1
    val OnPrimary = 0xFFFFFFFF
    val PrimaryContainer = 0xFFE0E7FF
    val OnPrimaryContainer = 0xFF1E1B4B

    val Secondary = 0xFFC084FC
    val OnSecondary = 0xFFFFFFFF
    val SecondaryContainer = 0xFFF5F3FF
    val OnSecondaryContainer = 0xFF5B21B6

    val Tertiary = 0xFF10B981
    val OnTertiary = 0xFFFFFFFF
    val TertiaryContainer = 0xFFCCFBF1
    val OnTertiaryContainer = 0xFF115E59

    val Error = 0xFFF87171
    val OnError = 0xFFFFFFFF
    val ErrorContainer = 0xFFFEE2E2
    val OnErrorContainer = 0xFF450A0A

    // ---- Surface / structure ----
    val Background = 0xFFFFFFFF
    val OnBackground = 0xFF111827
    val Surface = 0xFFFFFFFF
    val OnSurface = 0xFF111827
    val SurfaceVariant = 0xFFF3F4F6
    val OnSurfaceVariant = 0xFF1F2937
    val Outline = 0xFFE5E7EB
    val Scrim = 0xFF000000
    val InverseSurface = 0xFF111827
    val InverseOnSurface = 0xFFF3F4F6
    val InversePrimary = 0xFF818CF8

    // ---- Disabled ----
    val SurfaceDisabled = 0xFFF3F4F6
    val OnSurfaceDisabled = 0xFF9CA3AF

    // ---- Semantic tokens (dark theme) ----
    val DarkPrimary = 0xFF818CF8
    val DarkOnPrimary = 0xFF312E81
    val DarkPrimaryContainer = 0xFF4F46E5
    val DarkOnPrimaryContainer = 0xFFE0E7FF

    val DarkSecondary = 0xFFD8B4FE
    val DarkOnSecondary = 0xFF5B21B6
    val DarkSecondaryContainer = 0xFF7C3AED
    val DarkOnSecondaryContainer = 0xFFF5F3FF

    val DarkTertiary = 0xFF6EE7B7
    val DarkOnTertiary = 0xFF065F46
    val DarkTertiaryContainer = 0xFF10B981
    val DarkOnTertiaryContainer = 0xFFCCFBF1

    val DarkError = 0xFFFCA5A5
    val DarkOnError = 0xFF450A0A
    val DarkErrorContainer = 0xFFEF4444
    val DarkOnErrorContainer = 0xFFFEE2E2

    val DarkBackground = 0xFF0B0C10
    val DarkOnBackground = 0xFFE5E7EB
    val DarkSurface = 0xFF111827
    val DarkOnSurface = 0xFFF3F4F6
    val DarkSurfaceVariant = 0xFF1F2937
    val DarkOnSurfaceVariant = 0xFFE5E7EB
    val DarkOutline = 0xFF374151
    val DarkScrim = 0xFF000000
    val DarkInverseSurface = 0xFFF3F4F6
    val DarkInverseOnSurface = 0xFF111827
    val DarkInversePrimary = 0xFF6366F1
    val DarkSurfaceDisabled = 0xFF1F2937
    val DarkOnSurfaceDisabled = 0xFF4B5563
}
