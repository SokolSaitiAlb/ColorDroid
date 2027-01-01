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

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Icon
import com.colordroid.designsystem.theme.Current
import com.colordroid.designsystem.tokens.ColorDroidColorScheme

/**
 * A ColorDroid icon with accessibility semantics.
 *
 * Pass a [contentDescription] for meaningful icons so screen readers can
 * announce them. Pass `null` (the default is not null here, but callers
 * may pass `null`) for decorative icons so they are excluded from the
 * semantics tree.
 *
 * Color defaults to [ColorDroidColorScheme.Current.onSurface].
 *
 * Note: this is a presentational icon. Interactive icons should be wrapped
 * in a touch-target-enforcing container (e.g. [ColorDroidButton] with
 * `icon = { ... }` or an `IconButton` with
 * `com.colordroid.designsystem.Accessibility.minimumTouchTarget`) so the
 * touch target reaches at least 48 dp.
 *
 * @param imageVector Vector drawable to render.
 * @param contentDescription Accessibility label, or null for decorative.
 * @param tint Icon tint color.
 * @param modifier Modifier to apply.
 * @param size Icon size in dp (24 dp default).
 */
@Composable
fun ColorDroidIcon(
  imageVector: ImageVector,
  contentDescription: String? = null,
  tint: Color = ColorDroidColorScheme.Current.onSurface,
  modifier: Modifier = Modifier,
  size: Dp = 24.dp,
) {
  Icon(
    imageVector = imageVector,
    contentDescription = contentDescription,
    tint = tint,
    modifier = modifier.size(size),
  )
}

/**
 * A ColorDroid icon painted from a [Painter] (e.g. an image asset), with
 * the same accessibility conventions as [ColorDroidIcon] with an
 * [ImageVector].
 */
@Composable
fun ColorDroidIcon(
  painter: Painter,
  contentDescription: String? = null,
  tint: Color = ColorDroidColorScheme.Current.onSurface,
  modifier: Modifier = Modifier,
  size: Dp = 24.dp,
) {
  Icon(
    painter = painter,
    contentDescription = contentDescription,
    tint = tint,
    modifier = modifier.size(size),
  )
}
