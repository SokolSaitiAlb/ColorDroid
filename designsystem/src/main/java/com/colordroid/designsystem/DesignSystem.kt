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

import com.colordroid.designsystem.tokens.ColorDroidTokens

/**
 * ColorDroid design system entry point.
 *
 * Re-exports the canonical design tokens ([ColorDroidTokens] and its
 * sub-objects), the Compose theme ([ColorDroidTheme]) and accessibility
 * helpers so that every module consumes a single, consistent visual
 * identity.
 *
 * Every token has exactly one definition: all re-exports here point at the
 * [ColorDroidTokens] objects (DS-01/DS-02); there are no parallel token
 * families in this module.
 *
 * Original ColorDroid identity — not derived from OPPO ColorOS.
 */
object DesignSystem {

  /** Design tokens — color, spacing, shape, elevation, motion, typography. */
  val Tokens = ColorDroidTokens

  /** Color roles (canonical blue palette; light values + dark scheme). */
  val Color = ColorDroidTokens.Color

  // The Compose theme entry point is ColorDroidTheme (com.colordroid.designsystem.theme);
  // it is a @Composable function and cannot be re-exported as a value here.

  /** Spacing tokens (8 dp grid). */
  val Spacing = ColorDroidTokens.Spacing

  /** Shape tokens (corner radii). */
  val Shape = ColorDroidTokens.Shape

  /** Elevation tokens (levels 0-9). */
  val Elevation = ColorDroidTokens.Elevation

  /** Motion tokens (durations, easings, springs). */
  val Motion = ColorDroidTokens.Motion

  /** Typography tokens (Material 3 type scale). */
  val Type = ColorDroidTokens.ColorDroidTypography
}
