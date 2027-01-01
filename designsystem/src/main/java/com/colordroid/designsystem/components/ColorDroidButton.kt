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

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.colordroid.designsystem.minimumTouchTarget
import com.colordroid.designsystem.theme.Current
import com.colordroid.designsystem.tokens.ColorDroidColorScheme
import com.colordroid.designsystem.tokens.ColorDroidTokens

/**
 * Variant of [ColorDroidButton]. All variants share the same token-backed
 * color roles and the 48 dp minimum touch target.
 */
enum class ColorDroidButtonVariant {
  /** Filled container, high emphasis. */
  Filled,
  /** Tonal container, medium emphasis. */
  Tonal,
  /** Transparent container with a stroke outline. */
  Outlined,
  /** Transparent container, lowest emphasis. */
  Text,
}

/**
 * Size of [ColorDroidButton]. All sizes keep the 48 dp minimum touch
 * target; size changes content density (padding and text weight) rather
 * than shrinking the touch area below 48 dp.
 */
enum class ColorDroidButtonSize {
  Small,
  Default,
  Large,
}

/**
 * Token-backed defaults for a [ColorDroidButton], sourced from the active
 * [ColorDroidColorScheme]; no colors are hard-coded here.
 */
object ColorDroidButtonColorsDefaults {
  @Composable
  fun defaults(variant: ColorDroidButtonVariant, scheme: ColorDroidColorScheme): ButtonColors =
    when (variant) {
      ColorDroidButtonVariant.Filled -> ButtonDefaults.buttonColors(
        containerColor = scheme.primary,
        contentColor = scheme.onPrimary,
        disabledContainerColor = scheme.outlineVariant,
        disabledContentColor = scheme.onSurfaceVariant,
      )
      ColorDroidButtonVariant.Tonal -> ButtonDefaults.filledTonalButtonColors(
        containerColor = scheme.secondaryContainer,
        contentColor = scheme.onSecondaryContainer,
        disabledContainerColor = scheme.outlineVariant,
        disabledContentColor = scheme.onSurfaceVariant,
      )
      ColorDroidButtonVariant.Outlined -> ButtonDefaults.outlinedButtonColors(
        contentColor = scheme.primary,
        disabledContentColor = scheme.onSurfaceVariant,
      )
      ColorDroidButtonVariant.Text -> ButtonDefaults.textButtonColors(
        contentColor = scheme.primary,
        disabledContentColor = scheme.onSurfaceVariant,
      )
    }
}

/**
 * A ColorDroid button in one of four variants ([ColorDroidButtonVariant]).
 *
 * Colors, shape and elevation are derived from [ColorDroidTokens] and the
 * active ColorDroid theme. Every variant enforces the 48 dp minimum touch
 * target and exposes accessibility role and state description.
 *
 * @param onClick Click handler.
 * @param modifier Modifier to apply.
 * @param enabled Whether the button is enabled.
 * @param variant Visual variant.
 * @param size Content density (does not reduce touch target below 48 dp).
 * @param label Button content (typically [ColorDroidText]).
 * @param icon Optional leading icon.
 * @param shape Container corner radius.
 * @param interactionSource Optional interaction source.
 * @param role Accessibility role.
 * @param stateDescription Optional dynamic state (e.g. "Selected").
 * @param colors Token-backed button colors.
 */
@Composable
fun ColorDroidButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  variant: ColorDroidButtonVariant = ColorDroidButtonVariant.Filled,
  size: ColorDroidButtonSize = ColorDroidButtonSize.Default,
  icon: (@Composable RowScope.() -> Unit)? = null,
  shape: Shape = RoundedCornerShape(ColorDroidTokens.Shape.Medium),
  interactionSource: MutableInteractionSource? = null,
  role: Role = Role.Button,
  stateDescription: String? = null,
  colors: ButtonColors = ColorDroidButtonColorsDefaults.defaults(variant, ColorDroidColorScheme.Current),
  label: @Composable RowScope.() -> Unit,
) {
  val contentPadding = when (size) {
    ColorDroidButtonSize.Small ->
      PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ColorDroidButtonSize.Default ->
      PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ColorDroidButtonSize.Large ->
      PaddingValues(horizontal = 20.dp, vertical = 16.dp)
  }

  Button(
    onClick = onClick,
    modifier = modifier
      .minimumTouchTarget()
      .semantics {
        this.role = role
        if (stateDescription != null) this.stateDescription = stateDescription
      },
    enabled = enabled,
    colors = colors,
    shape = shape,
    interactionSource = interactionSource,
    contentPadding = contentPadding,
  ) {
    Row(
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      icon?.invoke(this)
      label()
    }
  }
}
