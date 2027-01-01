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

package com.colordroid.app.theme

import androidx.compose.runtime.Immutable

/**
 * ColorDroid theme presets (Phase 2 theme engine).
 *
 * Preset names and palettes are original ColorDroid work; they are not
 * derived from OPPO ColorOS presets. Global icon theming for third-party
 * apps is intentionally out of scope — only ColorDroid's own surfaces and
 * any app opting into themed icons can adopt ColorDroid colors.
 */
@Immutable
data class ThemePreset(
    /** Stable identifier persisted in DataStore. */
    val id: String,
    /** User-visible preset name. */
    val name: String,
    /** Short description shown in the theme picker. */
    val description: String,
)

/** Built-in ColorDroid theme presets. */
object ColorDroidPresets {

    /** Original ColorDroid default: azure accent, light-first surfaces. */
    val ColorDroidDefault = ThemePreset(
        id = "colordroid_default",
        name = "ColorDroid Default",
        description = "Original ColorDroid palette with azure accent.",
    )

    /** Living Dark: deep neutral surfaces tuned for OLED displays. */
    val LivingDark = ThemePreset(
        id = "living_dark",
        name = "Living Dark",
        description = "Deep neutral surfaces tuned for OLED displays.",
    )

    /** Luminous Light: high-contrast light surfaces with cool tints. */
    val LuminousLight = ThemePreset(
        id = "luminous_light",
        name = "Luminous Light",
        description = "High-contrast light surfaces with cool tints.",
    )

    /** Radiant Emerald: teal/green tertiary accents. */
    val RadiantEmerald = ThemePreset(
        id = "radiant_emerald",
        name = "Radiant Emerald",
        description = "Teal and green tertiary accents.",
    )

    /** All presets, in picker order. */
    val All: List<ThemePreset> = listOf(
        ColorDroidDefault,
        LivingDark,
        LuminousLight,
        RadiantEmerald,
    )

    /** Resolves a preset id, falling back to the default preset. */
    fun fromId(id: String): ThemePreset =
        All.find { it.id == id } ?: ColorDroidDefault
}
