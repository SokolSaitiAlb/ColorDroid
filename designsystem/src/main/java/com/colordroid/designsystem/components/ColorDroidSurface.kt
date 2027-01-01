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

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import com.colordroid.designsystem.theme.Current
import com.colordroid.designsystem.tokens.ColorDroidColorScheme
import com.colordroid.designsystem.tokens.ColorDroidTokens
import androidx.compose.ui.unit.dp

/**
 * A ColorDroid surface that applies token-backed elevation, shape and color.
 *
 * Use [ColorDroidSurface] to group content on a distinct elevation layer.
 * Elevation, shape and color all come from [ColorDroidTokens] and the active
 * [ColorDroidTheme], preserving the original ColorDroid identity.
 *
 * @param modifier Modifier to apply to the surface.
 * @param shape Container corner radius. Defaults to
 *   [ColorDroidTokens.Shape.Medium].
 * @param elevation Elevation in dp. Defaults to
 *   [ColorDroidTokens.Elevation.Level1].
 * @param color Surface color. Defaults to
 *   [ColorDroidColorScheme.Current.surface].
 * @param contentPadding Padding applied around the content.
 * @param content Content to display inside the surface.
 */
@Composable
fun ColorDroidSurface(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(ColorDroidTokens.Shape.Medium),
  elevation: Dp = ColorDroidTokens.Elevation.Level1,
  color: Color = ColorDroidColorScheme.Current.surface,
  contentPadding: PaddingValues = PaddingValues(0.dp),
  content: @Composable () -> Unit,
) {
  Surface(
    modifier = modifier,
    shape = shape,
    shadowElevation = elevation,
    color = color,
  ) {
    Box(Modifier.padding(contentPadding)) { content() }
  }
}

/** Pre-built corner shapes for surfaces. */
object ColorDroidSurfaceShape {
  val Default = RoundedCornerShape(ColorDroidTokens.Shape.Medium)
  val Small = RoundedCornerShape(ColorDroidTokens.Shape.Small)
  val Large = RoundedCornerShape(ColorDroidTokens.Shape.Large)
  val Full = RoundedCornerShape(ColorDroidTokens.Shape.Full)
}
