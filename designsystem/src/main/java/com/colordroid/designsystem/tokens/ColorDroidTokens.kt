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
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Duration
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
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
)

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
    val EasingSpring =
      Spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
  }

  // ========================================================================
  // Color
  // ========================================================================

  /**
   * Original ColorDroid color roles. Each role has a light and dark value
   * defined in [ColorDroidTokens.Light] and [ColorDroidTokens.Dark].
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

    val Tertiary = Color(0xFF1E8A7A)
    val OnTertiary = Color(0xFFFFFFFF)
    val TertiaryContainer = Color(0xFFD4F4EE)
    val OnTertiaryContainer = Color(0xFF0B5248)

    // ------------------------------------------------------------------
    // Surface / background
    // ------------------------------------------------------------------
    val Surface = Color(0xFFFFFFFF)
    val SurfaceVariant = Color(0xFFF6F7F9)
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
    val Outline = Color(0xFFC6C6CE)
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
    onPrimaryContainer = Color.PrimaryContainer,
    secondary = Color(0xFFB9A8DA),
    onSecondary = Color(0xFF2E224A),
    secondaryContainer = Color(0xFF4A3A6E),
    onSecondaryContainer = Color.SecondaryContainer,
    tertiary = Color(0xFF6FC7B8),
    onTertiary = Color(0xFF0E3A32),
    tertiaryContainer = Color(0xFF1D5A4E),
    onTertiaryContainer = Color.TertiaryContainer,
    surface = Color(0xFF121214),
    surfaceVariant = Color(0xFF1E1E22),
    onSurface = Color(0xFFE8E8EA),
    onSurfaceVariant = Color(0xFFC4C4CE),
    background = Color(0xFF0F0F11),
    onBackground = Color(0xFFE8E8EA),
    error = Color(0xFFF08578),
    onError = Color(0xFF3A0E08),
    errorContainer = Color(0xFF5A1A12),
    onErrorContainer = Color.OnErrorContainer,
    outline = Color(0xFF4A4A52),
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
    captionLarge = TextStyle(
      fontFamily = FontFamily.Default,
      fontSize = 14.sp,
      fontWeight = FontWeight.Normal,
      lineHeight = 20.sp,
    ),
    captionMedium = TextStyle(
      fontFamily = FontFamily.Default,
      fontSize = 12.sp,
      fontWeight = FontWeight.Normal,
      lineHeight = 16.sp,
    ),
    captionSmall = TextStyle(
      fontFamily = FontFamily.Default,
      fontSize = 10.sp,
      fontWeight = FontWeight.Normal,
      lineHeight = 14.sp,
    ),
  )
}
