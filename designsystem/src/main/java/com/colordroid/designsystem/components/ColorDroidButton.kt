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
import androidx.compose.foundation.layout.Alignment
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.colordroid.designsystem.Accessibility.minimumTouchTarget
import com.colordroid.designsystem.theme.ColorDroidColorScheme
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
 * Token-backed colors for a [ColorDroidButton]. All colors are sourced
 * from the active [ColorDroidColorScheme]; no colors are hard-coded here.
 */
@Immutable
data class ColorDroidButtonColors(
  val containerColor: Color,
  val contentColor: Color,
  val borderColor: Color? = null,
  val disabledContainerColor: Color,
  val disabledContentColor: Color,
  val disabledBorderColor: Color? = null,
)

object ColorDroidButtonColors {
  fun defaults(variant: ColorDroidButtonVariant, scheme: ColorDroidColorScheme): ButtonColors {
    return when (variant) {
      ColorDroidButtonVariant.Filled -> ButtonDefaults.filledButtonColors(
        containerColor = scheme.primary,
        contentColor = scheme.onPrimary,
        disabledContainerColor = scheme.outlineVariant,
        disabledContentColor = scheme.onSurfaceVariant,
      )
      ColorDroidButtonVariant.Tonal -> ButtonDefaults.tonalButtonColors(
        containerColor = scheme.secondaryContainer,
        contentColor = scheme.onSecondaryContainer,
        disabledContainerColor = scheme.outlineVariant,
        disabledContentColor = scheme.onSurfaceVariant,
      )
      ColorDroidButtonVariant.Outlined -> ButtonDefaults.outlinedButtonColors(
        containerColor = Color.Transparent,
        contentColor = scheme.primary,
        borderColor = scheme.outline,
        disabledContainerColor = Color.Transparent,
        disabledContentColor = scheme.onSurfaceVariant,
        disabledBorderColor = scheme.outlineVariant,
      )
      ColorDroidButtonVariant.Text -> ButtonDefaults.textButtonColors(
        containerColor = Color.Transparent,
        contentColor = scheme.primary,
        disabledContainerColor = Color.Transparent,
        disabledContentColor = scheme.onSurfaceVariant,
      )
    }
  }
}

/**
 * A ColorDroid button in one of four variants ([ColorDroidButtonVariant]).
 *
 * Colors, shape and elevation are derived from [ColorDroidTokens] and the
 * active [ColorDroidTheme]. Every variant enforces the 48 dp minimum touch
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
  label: @Composable RowScope.() -> Unit,
  icon: @Composable RowScope.() -> Unit? = null,
  shape: Shape = RoundedCornerShape(ColorDroidTokens.Shape.Medium),
  interactionSource: MutableInteractionSource? = null,
  role: Role = Role.Button,
  stateDescription: String? = null,
  colors: ButtonColors = ColorDroidButtonColors.defaults(variant, ColorDroidColorScheme.Current),
) {
  val contentPadding = when (size) {
    ColorDroidButtonSize.Small ->
      ButtonDefaults.ContentPadding(horizontal = 12.dp, vertical = 8.dp)
    ColorDroidButtonSize.Default ->
      ButtonDefaults.ContentPadding(horizontal = 16.dp, vertical = 12.dp)
    ColorDroidButtonSize.Large ->
      ButtonDefaults.ContentPadding(horizontal = 20.dp, vertical = 16.dp)
  }

  Button(
    modifier = modifier.minimumTouchTarget(),
    onClick = onClick,
    enabled = enabled,
    colors = colors,
    shape = shape,
    interactionSource = interactionSource,
    role = role,
    stateDescription = stateDescription,
    contentPadding = contentPadding,
  ) {
    Row(
      modifier = androidx.compose.ui.Modifier,
      modifier = Modifier,
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      icon?.invoke()
      label()
    }
  }
}
