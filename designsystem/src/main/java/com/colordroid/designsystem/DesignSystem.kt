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

package com.colordroid.designsystem

import com.colordroid.designsystem.theme.ColorDroidTheme
import com.colordroid.designsystem.tokens.ColorDroidColor
import com.colordroid.designsystem.tokens.ColorDroidColorScheme
import com.colordroid.designsystem.tokens.ColorDroidElevation
import com.colordroid.designsystem.tokens.ColorDroidMotion
import com.colordroid.designsystem.tokens.ColorDroidShape
import com.colordroid.designsystem.tokens.ColorDroidSpacing
import com.colordroid.designsystem.tokens.ColorDroidTokens
import com.colordroid.designsystem.tokens.ColorDroidType

/**
 * ColorDroid design system entry point.
 *
 * Re-exports the canonical design tokens ([ColorDroidTokens] and its
 * sub-objects), the Compose theme ([ColorDroidTheme]) and accessibility
 * helpers so that every module consumes a single, consistent visual
 * identity.
 *
 * Original ColorDroid identity — not derived from OPPO ColorOS.
 */
object DesignSystem {

  /** Design tokens — color, spacing, shape, elevation, motion, typography. */
  val Tokens = ColorDroidTokens

  /** Color roles (light + dark semantic roles). */
  val Color = ColorDroidColor

  /** Theme entry point — wraps MaterialTheme with ColorDroid tokens. */
  val Theme = ColorDroidTheme

  /** Color scheme (light/dark) backed by design tokens. */
  val ColorScheme = ColorDroidColorScheme

  /** Spacing tokens (8 dp grid). */
  val Spacing = ColorDroidSpacing

  /** Shape tokens (corner radii). */
  val Shape = ColorDroidShape

  /** Elevation tokens (levels 0-6). */
  val Elevation = ColorDroidElevation

  /** Motion tokens (durations, easings, springs). */
  val Motion = ColorDroidMotion

  /** Typography tokens (Material 3 type scale). */
  val Type = ColorDroidType
}
