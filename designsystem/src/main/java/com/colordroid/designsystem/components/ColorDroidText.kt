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

package com.colordroid.designsystem.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import com.colordroid.designsystem.theme.Current
import com.colordroid.designsystem.tokens.ColorDroidColorScheme
import com.colordroid.designsystem.tokens.ColorDroidTokens

/**
 * A ColorDroid text element that renders with token-backed typography and
 * color.
 *
 * All typography is sourced from [ColorDroidTokens.ColorDroidTypography]
 * (applied through [MaterialTheme.typography] by [ColorDroidTheme]) and all
 * sizes are in [sp], so text scales with the user's system font-size
 * setting. Color defaults to [ColorDroidColorScheme.Current.onSurface].
 *
 * @param text The text to display.
 * @param style Text style. Defaults to `MaterialTheme.typography.bodyMedium`
 *   (backed by [ColorDroidTokens.ColorDroidTypography]).
 * @param color Text color. Defaults to on-surface.
 * @param modifier Modifier to apply.
 * @param softWrap Whether to wrap at soft breaks.
 * @param maxLines Maximum number of lines.
 * @param overflow How to visualize overflow.
 * @param textAlign Text alignment.
 */
@Composable
fun ColorDroidText(
  text: String,
  style: TextStyle = MaterialTheme.typography.bodyMedium,
  color: Color = ColorDroidColorScheme.Current.onSurface,
  modifier: Modifier = Modifier,
  softWrap: Boolean = true,
  maxLines: Int = Int.MAX_VALUE,
  overflow: TextOverflow = TextOverflow.Ellipsis,
  textAlign: TextAlign? = null,
) {
  Text(
    text = text,
    style = style,
    color = color,
    modifier = modifier,
    softWrap = softWrap,
    maxLines = maxLines,
    overflow = overflow,
    textAlign = textAlign,
  )
}

/**
 * Convenience access to the token-backed typography scale. Prefer these
 * over hard-coded text styles so every screen shares the same scale and
 * font-scaling behavior.
 *
 * Example: `ColorDroidText("Hello", style = ColorDroidTextStyle.titleLarge)`
 */
object ColorDroidTextStyle {
  val displayLarge: TextStyle = ColorDroidTokens.ColorDroidTypography.displayLarge
  val displayMedium: TextStyle = ColorDroidTokens.ColorDroidTypography.displayMedium
  val displaySmall: TextStyle = ColorDroidTokens.ColorDroidTypography.displaySmall
  val headlineLarge: TextStyle = ColorDroidTokens.ColorDroidTypography.headlineLarge
  val headlineMedium: TextStyle = ColorDroidTokens.ColorDroidTypography.headlineMedium
  val headlineSmall: TextStyle = ColorDroidTokens.ColorDroidTypography.headlineSmall
  val titleLarge: TextStyle = ColorDroidTokens.ColorDroidTypography.titleLarge
  val titleMedium: TextStyle = ColorDroidTokens.ColorDroidTypography.titleMedium
  val titleSmall: TextStyle = ColorDroidTokens.ColorDroidTypography.titleSmall
  val bodyLarge: TextStyle = ColorDroidTokens.ColorDroidTypography.bodyLarge
  val bodyMedium: TextStyle = ColorDroidTokens.ColorDroidTypography.bodyMedium
  val bodySmall: TextStyle = ColorDroidTokens.ColorDroidTypography.bodySmall
  val labelLarge: TextStyle = ColorDroidTokens.ColorDroidTypography.labelLarge
  val labelMedium: TextStyle = ColorDroidTokens.ColorDroidTypography.labelMedium
  val labelSmall: TextStyle = ColorDroidTokens.ColorDroidTypography.labelSmall
}
