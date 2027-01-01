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

package com.colordroid.designsystem.tokens

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * A complete color scheme for one theme (light or dark). Every color is a
 * design-token role; component implementations must not hard-code colors.
 */
data class ColorDroidColorScheme(
  val primary: Color,
  val onPrimary: Color,
  val primaryContainer: Color,
  val onPrimaryContainer: Color,
  val secondary: Color,
  val onSecondary: Color,
  val secondaryContainer: Color,
  val onSecondaryContainer: Color,
  val tertiary: Color,
  val onTertiary: Color,
  val tertiaryContainer: Color,
  val onTertiaryContainer: Color,
  val surface: Color,
  val surfaceVariant: Color,
  val surfaceDim: Color,
  val surfaceBright: Color,
  val surfaceContainerLowest: Color,
  val surfaceContainerLow: Color,
  val surfaceContainer: Color,
  val surfaceContainerHigh: Color,
  val surfaceContainerHighest: Color,
  val onSurface: Color,
  val onSurfaceVariant: Color,
  val background: Color,
  val onBackground: Color,
  val error: Color,
  val onError: Color,
  val errorContainer: Color,
  val onErrorContainer: Color,
  val outline: Color,
  val outlineVariant: Color,
  val surfaceTint: Color,
  val inverseSurface: Color,
  val inverseOnSurface: Color,
  val inversePrimary: Color,
) {
  companion object {
    /**
     * Builds a [ColorDroidColorScheme] field-by-field from a Material3
     * [ColorScheme]. Used when a caller supplies an explicit Material3
     * scheme to [com.colordroid.designsystem.theme.ColorDroidTheme]: the
     * derived token scheme keeps `ColorDroidColorScheme.Current` in exact
     * agreement with `MaterialTheme.colorScheme`.
     */
    fun fromMaterial3(scheme: ColorScheme): ColorDroidColorScheme = ColorDroidColorScheme(
      primary = scheme.primary,
      onPrimary = scheme.onPrimary,
      primaryContainer = scheme.primaryContainer,
      onPrimaryContainer = scheme.onPrimaryContainer,
      secondary = scheme.secondary,
      onSecondary = scheme.onSecondary,
      secondaryContainer = scheme.secondaryContainer,
      onSecondaryContainer = scheme.onSecondaryContainer,
      tertiary = scheme.tertiary,
      onTertiary = scheme.onTertiary,
      tertiaryContainer = scheme.tertiaryContainer,
      onTertiaryContainer = scheme.onTertiaryContainer,
      surface = scheme.surface,
      surfaceVariant = scheme.surfaceVariant,
      surfaceDim = scheme.surfaceDim,
      surfaceBright = scheme.surfaceBright,
      surfaceContainerLowest = scheme.surfaceContainerLowest,
      surfaceContainerLow = scheme.surfaceContainerLow,
      surfaceContainer = scheme.surfaceContainer,
      surfaceContainerHigh = scheme.surfaceContainerHigh,
      surfaceContainerHighest = scheme.surfaceContainerHighest,
      onSurface = scheme.onSurface,
      onSurfaceVariant = scheme.onSurfaceVariant,
      background = scheme.background,
      onBackground = scheme.onBackground,
      error = scheme.error,
      onError = scheme.onError,
      errorContainer = scheme.errorContainer,
      onErrorContainer = scheme.onErrorContainer,
      outline = scheme.outline,
      outlineVariant = scheme.outlineVariant,
      surfaceTint = scheme.surfaceTint,
      inverseSurface = scheme.inverseSurface,
      inverseOnSurface = scheme.inverseOnSurface,
      inversePrimary = scheme.inversePrimary,
    )
  }
}

/**
 * ColorDroid design tokens — the single source of truth for visual values.
 *
 * These tokens establish the original ColorDroid visual identity. They are
 * independently designed and are not derived from OPPO ColorOS.
 *
 * Components, themes and screens read from [ColorDroidTokens] instead of
 * hard-coding colors, spacing, typography, elevation, shape or motion values.
 */
object ColorDroidTokens {

  // ========================================================================
  // Geometry
  // ========================================================================

  /** Minimum accessible touch target for every interactive element (48 dp). */
  val MinimumTouchTargetDp: Dp = 48.dp

  object Spacing {
    val Xxxs: Dp = 2.dp
    val Xxs: Dp = 4.dp
    val Xs: Dp = 8.dp
    val S: Dp = 12.dp
    val M: Dp = 16.dp
    val L: Dp = 24.dp
    val Xl: Dp = 32.dp
    val Xxl: Dp = 48.dp
    val Xxxl: Dp = 64.dp
  }

  object Elevation {
    val Level0: Dp = 0.dp
    val Level1: Dp = 1.dp
    val Level2: Dp = 2.dp
    val Level3: Dp = 3.dp
    val Level4: Dp = 4.dp
    val Level5: Dp = 6.dp
    val Level6: Dp = 8.dp
    val Level7: Dp = 12.dp
    val Level8: Dp = 16.dp
    val Level9: Dp = 24.dp
  }

  object Shape {
    /** No corner radius. */
    val None: Dp = 0.dp
    /** Small corners (chips, small controls). */
    val ExtraSmall: Dp = 4.dp
    val Small: Dp = 8.dp
    /** Default component corner radius. */
    val Medium: Dp = 12.dp
    val Large: Dp = 16.dp
    val ExtraLarge: Dp = 24.dp
    /** Fully rounded (pills, avatars). */
    val Full: Dp = 28.dp
  }

  // ========================================================================
  // Motion
  // ========================================================================

  object Motion {
    val DurationInstant: Duration = 0.milliseconds
    val DurationExtraFast: Duration = 75.milliseconds
    val DurationFast: Duration = 150.milliseconds
    val DurationNormal: Duration = 250.milliseconds
    val DurationSlow: Duration = 375.milliseconds
    val DurationExtraSlow: Duration = 525.milliseconds

    val EasingLinear = LinearEasing
    val EasingStandard = FastOutSlowInEasing
    val EasingAccelerate = FastOutLinearInEasing
    val EasingDecelerate = LinearOutSlowInEasing

    /**
     * A gentle spring with no bouncy overshoot, suitable for card/surface
     * transitions that should feel settled quickly.
     */
    val EasingSpring: SpringSpec<Float> =
      spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
  }

  // ========================================================================
  // Color
  // ========================================================================

  /**
   * Original ColorDroid color roles. Each role has a light and dark value
   * defined in [ColorDroidTokens.Color] (light) and [ColorDroidTokens.Dark]
   * (dark).
   *
   * Contrast table (WCAG 2.1 relative-luminance ratios, recomputed after
   * the DS-04/05/06 token fixes):
   *
   * | Pair (light)                                  | Ratio  | AA target |
   * |-----------------------------------------------|--------|-----------|
   * | OnSurface on Surface                          | 17.0:1 | 4.5:1 ✔   |
   * | OnSurface on SurfaceVariant                   | 15.9:1 | 4.5:1 ✔   |
   * | OnSurface on surfaceContainerLow..Highest/Dim | 13.2–15.8:1 | 4.5:1 ✔ |
   * | OnSurfaceVariant on SurfaceVariant            | 8.2:1  | 4.5:1 ✔   |
   * | OnSurfaceVariant on surfaceContainerHigh(est) | 7.2–7.5:1 | 4.5:1 ✔ |
   * | OnPrimary on Primary                          | 5.2:1  | 4.5:1 ✔   |
   * | OnSecondary on Secondary                      | 5.4:1  | 4.5:1 ✔   |
   * | OnTertiary on Tertiary (DS-05)                | 5.7:1  | 4.5:1 ✔   |
   * | OnError on Error                              | 5.2:1  | 4.5:1 ✔   |
   * | OnPrimaryContainer on PrimaryContainer        | 9.5:1  | 4.5:1 ✔   |
   * | OnSecondaryContainer on SecondaryContainer    | 10.4:1 | 4.5:1 ✔   |
   * | OnTertiaryContainer on TertiaryContainer      | 7.8:1  | 4.5:1 ✔   |
   * | OnErrorContainer on ErrorContainer            | 8.7:1  | 4.5:1 ✔   |
   * | Outline vs Surface (UI component boundary)    | 4.1:1  | 3:1 ✔     |
   *
   * | Pair (dark)                                   | Ratio  | AA target |
   * |-----------------------------------------------|--------|-----------|
   * | OnSurface on Surface                          | 15.3:1 | 4.5:1 ✔   |
   * | OnSurface on SurfaceVariant                   | 13.6:1 | 4.5:1 ✔   |
   * | OnSurface on surfaceContainerLow..Highest/Bright | 8.7–14.5:1 | 4.5:1 ✔ |
   * | OnSurfaceVariant on SurfaceVariant            | 9.6:1  | 4.5:1 ✔   |
   * | OnSurfaceVariant on surfaceContainerHigh(est) | 7.0–8.3:1 | 4.5:1 ✔ |
   * | OnPrimary on Primary                          | 5.7:1  | 4.5:1 ✔   |
   * | OnSecondary on Secondary                      | 6.7:1  | 4.5:1 ✔   |
   * | OnTertiary on Tertiary                        | 6.3:1  | 4.5:1 ✔   |
   * | OnError on Error                              | 6.7:1  | 4.5:1 ✔   |
   * | OnPrimaryContainer on PrimaryContainer (DS-04)| 7.0:1  | 4.5:1 ✔   |
   * | OnSecondaryContainer on SecondaryContainer (DS-04) | 7.5:1 | 4.5:1 ✔ |
   * | OnTertiaryContainer on TertiaryContainer (DS-04)   | 6.3:1 | 4.5:1 ✔ |
   * | OnErrorContainer on ErrorContainer (DS-04)    | 10.9:1 | 4.5:1 ✔   |
   * | Outline vs Surface (UI component boundary)    | 5.5:1  | 3:1 ✔     |
   *
   * [OutlineVariant] is decorative only: it separates non-essential
   * dividers and does not carry legibility requirements (it is below 3:1
   * against the surface by design).
   */
  object Color {
    // ------------------------------------------------------------------
    // Brand (original ColorDroid blue identity)
    // ------------------------------------------------------------------
    val Primary = Color(0xFF2E6FAE)
    val OnPrimary = Color(0xFFFFFFFF)
    val PrimaryContainer = Color(0xFFD7EEFD)
    val OnPrimaryContainer = Color(0xFF0B3A6E)

    val Secondary = Color(0xFF7A5C9E)
    val OnSecondary = Color(0xFFFFFFFF)
    val SecondaryContainer = Color(0xFFEFE8FA)
    val OnSecondaryContainer = Color(0xFF3A2B5F)

    val Tertiary = Color(0xFF17736A) // DS-05: darkened from 0xFF1E8A7A (white 4.22:1).
    // Final pair: OnTertiary = 0xFFFFFFFF on Tertiary = 0xFF17736A → 5.68:1 (AA 4.5:1 ✔).
    val OnTertiary = Color(0xFFFFFFFF)
    val TertiaryContainer = Color(0xFFD4F4EE)
    val OnTertiaryContainer = Color(0xFF0B5248)

    // ------------------------------------------------------------------
    // Surface / background
    // ------------------------------------------------------------------
    val Surface = Color(0xFFFFFFFF)
    val SurfaceVariant = Color(0xFFF6F7F9)
    // ARCH-18: full surface-container ladder, azure-tinted from the
    // canonical palette family. OnSurface/OnSurfaceVariant on every tier
    // exceed 4.5:1 (see the contrast table above).
    val SurfaceDim = Color(0xFFDCE3EB)
    val SurfaceBright = Color(0xFFFFFFFF)
    val SurfaceContainerLowest = Color(0xFFFFFFFF)
    val SurfaceContainerLow = Color(0xFFF4F7FA)
    val SurfaceContainer = Color(0xFFEEF3F7)
    val SurfaceContainerHigh = Color(0xFFE8EEF4)
    val SurfaceContainerHighest = Color(0xFFE2E9F0)
    val OnSurface = Color(0xFF1C1C1E)
    val OnSurfaceVariant = Color(0xFF4A4A52)
    val Background = Color(0xFFFFFFFF)
    val OnBackground = Color(0xFF1C1C1E)

    // ------------------------------------------------------------------
    // State layers
    // ------------------------------------------------------------------
    val Hover = Color(0xFFD9E6F4)
    val Focus = Color(0xFFBFD9EE)
    val Pressed = Color(0xFFA8C8E4)
    val Dragged = Color(0xFF90B9DB)

    // ------------------------------------------------------------------
    // Feedback
    // ------------------------------------------------------------------
    val Error = Color(0xFFC43E2E)
    val ErrorContainer = Color(0xFFF9E5E1)
    val OnError = Color(0xFFFFFFFF)
    val OnErrorContainer = Color(0xFF7A1A10)
    val Success = Color(0xFF2E8A57)
    val Warning = Color(0xFFD99A2C)
    val Info = Color(0xFF2E6FAE)

    // ------------------------------------------------------------------
    // Borders
    // ------------------------------------------------------------------
    // DS-06: raised from 0xFFC6C6CE (1.6:1) so interactive component
    // boundaries meet the 3:1 non-text contrast requirement (4.1:1 here).
    val Outline = Color(0xFF7C7C86)
    // Decorative only: dividers and non-essential separators (below 3:1
    // against surface by design — see the contrast table above).
    val OutlineVariant = Color(0xFFE5E5EA)

    // ------------------------------------------------------------------
    // Inverse (used when a surface of the opposite theme appears inline)
    // ------------------------------------------------------------------
    val InverseSurface = Color(0xFF1C1C1E)
    val InverseOnSurface = Color(0xFFF6F7F9)
    val InversePrimary = Color(0xFF8BB9DA)
  }

  /** Light-theme color scheme backed by [ColorDroidTokens.Color]. */
  val Light = ColorDroidColorScheme(
    primary = Color.Primary,
    onPrimary = Color.OnPrimary,
    primaryContainer = Color.PrimaryContainer,
    onPrimaryContainer = Color.OnPrimaryContainer,
    secondary = Color.Secondary,
    onSecondary = Color.OnSecondary,
    secondaryContainer = Color.SecondaryContainer,
    onSecondaryContainer = Color.OnSecondaryContainer,
    tertiary = Color.Tertiary,
    onTertiary = Color.OnTertiary,
    tertiaryContainer = Color.TertiaryContainer,
    onTertiaryContainer = Color.OnTertiaryContainer,
    surface = Color.Surface,
    surfaceVariant = Color.SurfaceVariant,
    surfaceDim = Color.SurfaceDim,
    surfaceBright = Color.SurfaceBright,
    surfaceContainerLowest = Color.SurfaceContainerLowest,
    surfaceContainerLow = Color.SurfaceContainerLow,
    surfaceContainer = Color.SurfaceContainer,
    surfaceContainerHigh = Color.SurfaceContainerHigh,
    surfaceContainerHighest = Color.SurfaceContainerHighest,
    onSurface = Color.OnSurface,
    onSurfaceVariant = Color.OnSurfaceVariant,
    background = Color.Background,
    onBackground = Color.OnBackground,
    error = Color.Error,
    onError = Color.OnError,
    errorContainer = Color.ErrorContainer,
    onErrorContainer = Color.OnErrorContainer,
    outline = Color.Outline,
    outlineVariant = Color.OutlineVariant,
    surfaceTint = Color.Primary,
    inverseSurface = Color.InverseSurface,
    inverseOnSurface = Color.InverseOnSurface,
    inversePrimary = Color.InversePrimary,
  )

  /** Dark-theme color scheme backed by [ColorDroidTokens.Color]. */
  val Dark = ColorDroidColorScheme(
    primary = Color(0xFF8BB9DA),
    onPrimary = Color(0xFF103A5B),
    primaryContainer = Color(0xFF1F4A73),
    // DS-04: distinct dark-theme on-container value (was aliasing the light
    // PrimaryContainer). 7.0:1 against PrimaryContainer 0xFF1F4A73.
    onPrimaryContainer = Color(0xFFCCE3F5),
    secondary = Color(0xFFB9A8DA),
    onSecondary = Color(0xFF2E224A),
    secondaryContainer = Color(0xFF4A3A6E),
    // DS-04: distinct dark-theme on-container value (was aliasing the light
    // SecondaryContainer). 7.5:1 against SecondaryContainer 0xFF4A3A6E.
    onSecondaryContainer = Color(0xFFE6DCF6),
    tertiary = Color(0xFF6FC7B8),
    onTertiary = Color(0xFF0E3A32),
    tertiaryContainer = Color(0xFF1D5A4E),
    // DS-04: distinct dark-theme on-container value (was aliasing the light
    // TertiaryContainer). 6.3:1 against TertiaryContainer 0xFF1D5A4E.
    onTertiaryContainer = Color(0xFFC6EDE4),
    surface = Color(0xFF121214),
    surfaceVariant = Color(0xFF1E1E22),
    // ARCH-18: full surface-container ladder, azure-tinted from the
    // canonical dark palette. OnSurface/OnSurfaceVariant on every tier
    // exceed 4.5:1 (see the contrast table above).
    surfaceDim = Color(0xFF0C0D10),
    surfaceBright = Color(0xFF3A3F48),
    surfaceContainerLowest = Color(0xFF0C0D10),
    surfaceContainerLow = Color(0xFF16181D),
    surfaceContainer = Color(0xFF1C1F25),
    surfaceContainerHigh = Color(0xFF262A31),
    surfaceContainerHighest = Color(0xFF31363E),
    onSurface = Color(0xFFE8E8EA),
    onSurfaceVariant = Color(0xFFC4C4CE),
    background = Color(0xFF0F0F11),
    onBackground = Color(0xFFE8E8EA),
    error = Color(0xFFF08578),
    onError = Color(0xFF3A0E08),
    errorContainer = Color(0xFF5A1A12),
    // DS-04: distinct dark-theme value (was aliasing the light
    // OnErrorContainer 0xFF7A1A10, a dark tone unusable on the dark
    // errorContainer). 10.9:1 against errorContainer 0xFF5A1A12.
    onErrorContainer = Color(0xFFF9E5E1),
    // DS-06: raised from 0xFF4A4A52 (2.6:1 vs dark surface) to 5.5:1.
    outline = Color(0xFF8A8A94),
    // Decorative only: dividers and non-essential separators.
    outlineVariant = Color(0xFF2A2A2F),
    surfaceTint = Color(0xFF8BB9DA),
    inverseSurface = Color(0xFFF6F7F9),
    inverseOnSurface = Color.OnSurface,
    inversePrimary = Color.Primary,
  )

  // ========================================================================
  // Typography (scalable via sp units; respects system font scale)
  // ========================================================================

  /**
   * Original ColorDroid typography scale. All sizes are in [sp] so they scale
   * with the user's system font-size setting.
   */
  val ColorDroidTypography = Typography(
    displayLarge = TextStyle(
      fontFamily = FontFamily.Default,
      fontSize = 32.sp,
      fontWeight = FontWeight.Medium,
      lineHeight = 40.sp,
      letterSpacing = (-0.02).em,
    ),
    displayMedium = TextStyle(
      fontFamily = FontFamily.Default,
      fontSize = 28.sp,
      fontWeight = FontWeight.Medium,
      lineHeight = 36.sp,
      letterSpacing = (-0.02).em,
    ),
    displaySmall = TextStyle(
      fontFamily = FontFamily.Default,
      fontSize = 24.sp,
      fontWeight = FontWeight.Medium,
      lineHeight = 32.sp,
    ),
    headlineLarge = TextStyle(
      fontFamily = FontFamily.Default,
      fontSize = 20.sp,
      fontWeight = FontWeight.SemiBold,
      lineHeight = 28.sp,
    ),
    headlineMedium = TextStyle(
      fontFamily = FontFamily.Default,
      fontSize = 18.sp,
      fontWeight = FontWeight.SemiBold,
      lineHeight = 26.sp,
    ),
    headlineSmall = TextStyle(
      fontFamily = FontFamily.Default,
      fontSize = 16.sp,
      fontWeight = FontWeight.SemiBold,
      lineHeight = 24.sp,
    ),
    titleLarge = TextStyle(
      fontFamily = FontFamily.Default,
      fontSize = 16.sp,
      fontWeight = FontWeight.Medium,
      lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
      fontFamily = FontFamily.Default,
      fontSize = 14.sp,
      fontWeight = FontWeight.Medium,
      lineHeight = 20.sp,
    ),
    titleSmall = TextStyle(
      fontFamily = FontFamily.Default,
      fontSize = 12.sp,
      fontWeight = FontWeight.Medium,
      lineHeight = 18.sp,
    ),
    bodyLarge = TextStyle(
      fontFamily = FontFamily.Default,
      fontSize = 16.sp,
      fontWeight = FontWeight.Normal,
      lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
      fontFamily = FontFamily.Default,
      fontSize = 14.sp,
      fontWeight = FontWeight.Normal,
      lineHeight = 22.sp,
    ),
    bodySmall = TextStyle(
      fontFamily = FontFamily.Default,
      fontSize = 12.sp,
      fontWeight = FontWeight.Normal,
      lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
      fontFamily = FontFamily.Default,
      fontSize = 14.sp,
      fontWeight = FontWeight.Medium,
      lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
      fontFamily = FontFamily.Default,
      fontSize = 12.sp,
      fontWeight = FontWeight.Medium,
      lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
      fontFamily = FontFamily.Default,
      fontSize = 10.sp,
      fontWeight = FontWeight.Medium,
      lineHeight = 14.sp,
    ),
  )
}
