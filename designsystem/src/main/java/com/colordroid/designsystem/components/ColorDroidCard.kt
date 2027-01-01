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
import androidx.compose.material3.BorderStroke
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.colordroid.designsystem.Accessibility.minimumTouchTarget
import com.colordroid.designsystem.theme.ColorDroidColorScheme
import com.colordroid.designsystem.tokens.ColorDroidTokens

/**
 * A ColorDroid card: a contained surface with token-backed elevation, shape
 * and container color.
 *
 * When [onClick] is provided the card is interactive: it enforces the
 * 48 dp minimum touch target and exposes accessibility role and state
 * description for screen readers.
 *
 * @param modifier Modifier to apply to the card.
 * @param onClick Optional click handler. When non-null the card is
 *   interactive and reachable by assistive technologies.
 * @param shape Container corner radius. Defaults to
 *   [ColorDroidTokens.Shape.Medium].
 * @param elevation Elevation in dp. Defaults to
 *   [ColorDroidTokens.Elevation.Level1].
 * @param containerColor Card fill color. Defaults to
 *   [ColorDroidColorScheme.Current.surfaceVariant].
 * @param contentPadding Padding applied around the content.
 * @param border Optional border stroke.
 * @param role Accessibility role when interactive.
 * @param stateDescription Optional dynamic state (e.g. "Selected").
 * @param content Content to display inside the card.
 */
@Composable
fun ColorDroidCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  shape: Shape = RoundedCornerShape(ColorDroidTokens.Shape.Medium),
  elevation: Dp = ColorDroidTokens.Elevation.Level1,
  containerColor: Color = ColorDroidColorScheme.Current.surfaceVariant,
  contentPadding: PaddingValues = ColorDroidTokens.Spacing.M,
  border: BorderStroke? = null,
  role: Role = Role.Button,
  stateDescription: String? = null,
  content: @Composable () -> Unit,
) {
  val interactive = onClick != null

  Card(
    modifier = modifier
      .minimumTouchTarget()
      .then(
        if (interactive) {
          androidx.compose.ui.Modifier.semantics {
            role = role
            stateDescription = stateDescription
          }
        } else {
          androidx.compose.ui.Modifier
        }
      ),
    shape = shape,
    elevation = CardDefaults.cardElevation(
      default = elevation,
      hovered = elevation,
      focused = elevation,
      pressed = elevation,
      dragged = elevation,
    ),
    containerColor = containerColor,
    contentPadding = contentPadding,
    border = border,
    onClick = onClick,
    content = content,
    colors = CardDefaults.cardColors(containerColor = containerColor),
  )
}

/** Pre-built corner shapes for cards. */
object ColorDroidCardShape {
  val Default = RoundedCornerShape(ColorDroidTokens.Shape.Medium)
  val Small = RoundedCornerShape(ColorDroidTokens.Shape.Small)
  val Large = RoundedCornerShape(ColorDroidTokens.Shape.Large)
  val Full = RoundedCornerShape(ColorDroidTokens.Shape.Full)
}
