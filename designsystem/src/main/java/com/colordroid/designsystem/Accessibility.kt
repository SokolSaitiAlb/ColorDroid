/*
 * Copyright 2026 ColorDroid Project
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

import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.colordroid.designsystem.tokens.ColorDroidTokens

/**
 * ColorDroid accessibility standards.
 *
 * These helpers and guidelines encode the Phase 1 accessibility baseline:
 * 48 dp minimum touch targets, WCAG AA contrast, content descriptions,
 * roles and state descriptions, reduced motion, and scalable text.
 *
 * All ColorDroid components should use these helpers so that interactive
 * elements are consistent and accessible by default.
 */
object ColorDroidAccessibility {

  // ------------------------------------------------------------------------
  // Contrast (WCAG 2.1 AA)
  // ------------------------------------------------------------------------

  /** Minimum contrast ratio for normal text (< 18 pt / < 24 px): 4.5:1. */
  const val ContrastRatioNormalText: Float = 4.5f

  /** Minimum contrast ratio for large text (>= 18 pt bold or >= 24 pt): 3:1. */
  const val ContrastRatioLargeText: Float = 3.0f

  /** WCAG AAA reference ratio for normal text: 7:1. */
  const val ContrastRatioNormalTextAaa: Float = 7.0f

  /** WCAG AAA reference ratio for large text: 4.5:1. */
  const val ContrastRatioLargeTextAaa: Float = 4.5f

  /**
   * Guideline: text and icons intended to be legible must meet at least
   * [ContrastRatioNormalText] against their background, or
   * [ContrastRatioLargeText] for large text. UI components and graphical
   * objects must meet at least 3:1 against adjacent colors.
   *
   * The [ColorDroidTokens.Color] palette is chosen so that:
   * - [ColorDroidTokens.Color.OnSurface] on [ColorDroidTokens.Color.Surface]
   *   exceeds 4.5:1 in light theme.
   * - [ColorDroidTokens.Color.OnSurface] on [ColorDroidTokens.Color.Surface]
   *   exceeds 4.5:1 in dark theme.
   * - [ColorDroidTokens.Color.OnPrimary] on [ColorDroidTokens.Color.Primary]
   *   exceeds 4.5:1 in both themes.
   *
   * Always verify custom color pairings with a contrast checker before
   * shipping.
   */

  // ------------------------------------------------------------------------
  // Touch targets
  // ------------------------------------------------------------------------

  /** Minimum touch-target size for every interactive element (48 dp). */
  val MinimumTouchTargetDp: Dp = ColorDroidTokens.MinimumTouchTargetDp

  /**
   * Guideline: every interactive element (button, icon button, card,
   * list item, switch, checkbox, link) must have a touch target of at
   * least 48 dp x 48 dp. Where the visual element is smaller, expand the
   * touch area with padding rather than shrinking the visual.
   */

  // ------------------------------------------------------------------------
  // Reduced motion
  // ------------------------------------------------------------------------

  /**
   * True when the user has requested reduced motion (system "remove
   * animations" / disabled animation scales, DS-09).
   *
   * Reads all three animation scales from [Settings.Global]:
   * [Settings.Global#ANIMATOR_DURATION_SCALE],
   * [Settings.Global#WINDOW_ANIMATION_SCALE] and
   * [Settings.Global#TRANSITION_ANIMATION_SCALE]. The result is backed by
   * Compose [androidx.compose.runtime.State] and recomposes live when any
   * of the settings changes (a [ContentObserver] is registered for the
   * lifetime of the composition). A value of 0 on any scale means the user
   * has requested reduced motion.
   */
  @Composable
  fun shouldReduceMotion(): Boolean {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val reduced = remember(resolver) { mutableStateOf(readAnimationScales(resolver)) }
    DisposableEffect(resolver) {
      val observer =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
          override fun onChange(selfChange: Boolean, uri: Uri?) {
            reduced.value = readAnimationScales(resolver)
          }
        }
      val uris = listOf(
        Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
        Settings.Global.getUriFor(Settings.Global.WINDOW_ANIMATION_SCALE),
        Settings.Global.getUriFor(Settings.Global.TRANSITION_ANIMATION_SCALE),
      )
      uris.forEach { resolver.registerContentObserver(it, false, observer) }
      reduced.value = readAnimationScales(resolver)
      onDispose { resolver.unregisterContentObserver(observer) }
    }
    return reduced.value
  }

  /**
   * Reduced motion is requested when any of the three system animation
   * scales is 0 (fully disabled).
   */
  private fun readAnimationScales(resolver: android.content.ContentResolver): Boolean =
    Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f ||
      Settings.Global.getFloat(resolver, Settings.Global.WINDOW_ANIMATION_SCALE, 1f) == 0f ||
      Settings.Global.getFloat(resolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f) == 0f

  /**
   * Returns [normalMs] unless reduced motion is requested, in which case
   * returns 0 so animations skip. Use for the [duration] of any
   * [androidx.compose.animation.AnimationSpec].
   */
  @Composable
  fun reducedMotionDuration(normalMs: Long): Long =
    if (shouldReduceMotion()) 0 else normalMs

  /**
   * Guideline: honor the system animation scale. When the user has turned
   * animations off, transitions should be instantaneous and no
   * perpetual/looping animations should run.
   */

  // ------------------------------------------------------------------------
  // Scalable text
  // ------------------------------------------------------------------------

  /**
   * Guideline: all text sizes must be expressed in [sp] (never hard-coded
   * pixels) and typography tokens must come from
   * [ColorDroidTokens.ColorDroidTypography], so text scales with the
   * user's system font-size setting
   * (`androidx.compose.ui.platform.LocalDensity.current.fontScale`).
   * Layouts must remain usable when font size is increased.
   */

  // ------------------------------------------------------------------------
  // Semantics: content descriptions, roles, state descriptions
  // ------------------------------------------------------------------------

  /**
   * Guideline: every interactive or meaningful element must expose an
   * appropriate [contentDescription]. Purely decorative elements must pass
   * `null` (or empty) so screen readers skip them.
   *
   * - [Role.Button] for buttons and icon buttons.
   * - [Role.Checkbox] / [Role.Switch] / [Role.RadioButton] for controls with
   *   checked/unchecked state.
   * - [Role.Text] / [Role.Heading] for static text.
   * - [Role.ListItem] for selectable list rows.
   *
   * Use [stateDescription] to communicate dynamic state such as
   * "Selected", "On", "Off", "Expanded" or "Collapsed".
   */
}

/**
 * Enforces the [ColorDroidTokens.MinimumTouchTargetDp] (48 dp) minimum
 * touch target on the element this modifier decorates.
 */
fun Modifier.minimumTouchTarget(minSize: Dp = ColorDroidTokens.MinimumTouchTargetDp): Modifier =
  this.sizeIn(minWidth = minSize, minHeight = minSize)
