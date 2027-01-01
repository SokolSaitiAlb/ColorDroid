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

package com.colordroid.designsystem.theme

import android.app.Activity
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.colordroid.designsystem.tokens.ColorDroidColorScheme
import com.colordroid.designsystem.tokens.ColorDroidTokens

/**
 * The [ColorDroidColorScheme] provided by the nearest [ColorDroidTheme].
 *
 * Components read this to obtain token-backed colors instead of hard-coding
 * them, which keeps light/dark theming consistent across every ColorDroid
 * surface.
 */
val LocalColorDroidColors =
  staticCompositionLocalOf<ColorDroidColorScheme> { ColorDroidTokens.Light }

/**
 * The active token-backed color scheme, available inside composition.
 *
 * Usage: `val colors = ColorDroidColorScheme.Current`
 */
val ColorDroidColorScheme.Companion.Current: ColorDroidColorScheme
  @Composable
  @ReadOnlyComposable
  get() = LocalColorDroidColors.current

/**
 * Public accessor for the token→Material3 color-scheme mapping, used by
 * the Phase 2 theme engine so every consumer shares one mapping.
 */
fun ColorDroidColorScheme.toMaterial3Scheme(): ColorScheme = toMaterial3()

/**
 * Maps a [ColorDroidColorScheme] (design tokens) to a Material3
 * [ColorScheme] so that Compose Material primitives consumed by ColorDroid
 * components are backed by the same token values. Every surface role is
 * mapped explicitly so no `surfaceContainer*` read falls back to stock
 * Material3 colors (ARCH-18).
 */
private fun ColorDroidColorScheme.toMaterial3(): ColorScheme =
  ColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    inversePrimary = inversePrimary,
    secondary = secondary,
    onSecondary = onSecondary,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary,
    onTertiary = onTertiary,
    tertiaryContainer = tertiaryContainer,
    onTertiaryContainer = onTertiaryContainer,
    background = background,
    onBackground = onBackground,
    surface = surface,
    onSurface = onSurface,
    surfaceVariant = surfaceVariant,
    onSurfaceVariant = onSurfaceVariant,
    surfaceTint = surfaceTint,
    inverseSurface = inverseSurface,
    inverseOnSurface = inverseOnSurface,
    error = error,
    onError = onError,
    errorContainer = errorContainer,
    onErrorContainer = onErrorContainer,
    outline = outline,
    outlineVariant = outlineVariant,
    scrim = Color.Black,
    surfaceDim = surfaceDim,
    surfaceBright = surfaceBright,
    surfaceContainerLowest = surfaceContainerLowest,
    surfaceContainerLow = surfaceContainerLow,
    surfaceContainer = surfaceContainer,
    surfaceContainerHigh = surfaceContainerHigh,
    surfaceContainerHighest = surfaceContainerHighest,
  )

/**
 * Token-backed shapes exposed through [MaterialTheme.shapes].
 */
val ColorDroidShapes = Shapes(
  small = RoundedCornerShape(ColorDroidTokens.Shape.ExtraSmall),
  medium = RoundedCornerShape(ColorDroidTokens.Shape.Medium),
  large = RoundedCornerShape(ColorDroidTokens.Shape.Large),
)

/**
 * ColorDroid theme entry point.
 *
 * Applies the original ColorDroid token palette (light or dark) through
 * [MaterialTheme], so every component downstream inherits ColorDroid colors,
 * typography and shapes. Call this at the root of your Compose hierarchy.
 *
 * @param darkTheme Force light or dark theme. Defaults to the system theme.
 * @param dynamicColor When true, uses Material You dynamic color on Android
 *   12 (API 31) and higher where it is available, falling back to the
 *   static ColorDroid scheme otherwise. Dynamic color is never mandatory.
 *   Ignored when an explicit [colorScheme] or [tokenScheme] is provided.
 * @param colorScheme Optional explicit Material3 [ColorScheme]. When
 *   provided it is applied to [MaterialTheme] verbatim, and a matching
 *   token scheme is derived for [LocalColorDroidColors] via
 *   [ColorDroidColorScheme.fromMaterial3] so that
 *   `ColorDroidColorScheme.Current` always agrees with
 *   `MaterialTheme.colorScheme` (DS-07).
 * @param tokenScheme Optional explicit [ColorDroidColorScheme]. When
 *   provided it backs [LocalColorDroidColors] and (unless [colorScheme] is
 *   also provided) is mapped to Material3 for [MaterialTheme]. Providing it
 *   bypasses dynamic color.
 * @param content The composable content to theme.
 */
@Composable
fun ColorDroidTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = true,
  colorScheme: ColorScheme? = null,
  tokenScheme: ColorDroidColorScheme? = null,
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current

  // DS-07: an explicit scheme always wins and both views of the colors
  // (MaterialTheme + LocalColorDroidColors) are kept in agreement.
  val effectiveTokenScheme: ColorDroidColorScheme
  val effectiveColorScheme: ColorScheme
  if (tokenScheme != null || colorScheme != null) {
    effectiveTokenScheme = tokenScheme
      ?: ColorDroidColorScheme.fromMaterial3(requireNotNull(colorScheme))
    effectiveColorScheme = colorScheme ?: effectiveTokenScheme.toMaterial3()
  } else {
    // Default path: static token scheme, optionally replaced by dynamic
    // color (dynamic color generators are non-null; no elvis needed).
    val defaultTokenScheme = if (darkTheme) ColorDroidTokens.Dark else ColorDroidTokens.Light
    effectiveTokenScheme = defaultTokenScheme
    effectiveColorScheme = when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      else -> defaultTokenScheme.toMaterial3()
    }
  }

  CompositionLocalProvider(
    LocalColorDroidColors provides effectiveTokenScheme,
    content = {
      MaterialTheme(
        colorScheme = effectiveColorScheme,
        typography = ColorDroidTokens.ColorDroidTypography,
        shapes = ColorDroidShapes,
        content = content,
      )
    },
  )

  // Edge-to-edge system bar treatment: content draws behind the status and
  // navigation bars, which are transparent. Compose layouts use the
  // colorDroid* padding modifiers (in ColorDroidEdgeToEdge) to stay clear
  // of the system bars and the display cutout. Skipped when the theme is
  // hosted outside an Activity (e.g. tooling previews).
  SideEffect {
    val activity = context as? Activity ?: return@SideEffect
    ColorDroidSystemBars.applyTo(activity, darkTheme = darkTheme)
  }
}
