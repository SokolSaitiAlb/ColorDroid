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

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.colordroid.designsystem.theme.ColorDroidTheme

/**
 * A demo/preview screen that exercises every ColorDroid component together.
 *
 * Used by [ColorDroidComponentsDemoLight] and [ColorDroidComponentsDemoDark].
 * Screens in Phase 2+ should compose these same components.
 *
 * NOTE: The icons shown here are Material icon placeholders. Replace them
 * with original ColorDroid icon assets before shipping (see the Phase 1
 * icon asset pipeline).
 */
@Composable
fun ColorDroidComponentsDemo() {
  LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
    item {
      ColorDroidText(
        "ColorDroid Design System",
        style = ColorDroidTextStyle.headlineLarge,
        modifier = Modifier.padding(bottom = 24.dp),
      )
    }

    item { sectionTitle("Buttons") }
    item { buttonRow() }
    item { Spacer(modifier = Modifier.height(24.dp)) }

    item { sectionTitle("Surface & Card") }
    item {
      ColorDroidSurface(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        elevation = 2.dp,
      ) {
        ColorDroidText("Elevated surface", style = ColorDroidTextStyle.bodyMedium)
      }
    }
    item {
      ColorDroidCard(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        onClick = {},
        stateDescription = "Card",
      ) {
        ColorDroidText("Interactive card", style = ColorDroidTextStyle.bodyMedium)
      }
    }
    item { Spacer(modifier = Modifier.height(24.dp)) }

    item { sectionTitle("Typography") }
    item { typographyContent() }
    item { Spacer(modifier = Modifier.height(24.dp)) }

    item { sectionTitle("Icons") }
    item { iconsContent() }
    item { Spacer(modifier = Modifier.height(24.dp)) }

    item { sectionTitle("Interactive state") }
    item { stateRow() }
  }
}

@Composable
private fun sectionTitle(title: String) {
  ColorDroidText(
    title,
    style = ColorDroidTextStyle.titleMedium,
    modifier = Modifier.padding(bottom = 8.dp),
  )
}

@Composable
private fun buttonRow() {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    ColorDroidButton(onClick = {}, variant = ColorDroidButtonVariant.Filled) {
      ColorDroidText("Filled", style = ColorDroidTextStyle.labelLarge)
    }
    ColorDroidButton(onClick = {}, variant = ColorDroidButtonVariant.Tonal) {
      ColorDroidText("Tonal", style = ColorDroidTextStyle.labelLarge)
    }
    ColorDroidButton(onClick = {}, variant = ColorDroidButtonVariant.Outlined) {
      ColorDroidText("Outlined", style = ColorDroidTextStyle.labelLarge)
    }
    ColorDroidButton(onClick = {}, variant = ColorDroidButtonVariant.Text) {
      ColorDroidText("Text", style = ColorDroidTextStyle.labelLarge)
    }
    ColorDroidButton(
      onClick = {},
      enabled = false,
      variant = ColorDroidButtonVariant.Filled,
    ) {
      ColorDroidText("Disabled", style = ColorDroidTextStyle.labelLarge)
    }
  }
}

@Composable
private fun typographyContent() {
  val rows =
    listOf(
      "Display large" to ColorDroidTextStyle.displayLarge,
      "Headline medium" to ColorDroidTextStyle.headlineMedium,
      "Title large" to ColorDroidTextStyle.titleLarge,
      "Body medium" to ColorDroidTextStyle.bodyMedium,
      "Label medium" to ColorDroidTextStyle.labelMedium,
      "Caption small" to ColorDroidTextStyle.labelSmall,
    )
  Column(modifier = Modifier.fillMaxWidth()) {
    rows.forEach { (label, style) ->
      Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ColorDroidText(label, style = ColorDroidTextStyle.bodyMedium)
        Spacer(modifier = Modifier.width(16.dp))
        ColorDroidText(
          "Abcdefghijklmnopqrstuvwxyz",
          style = style,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun iconsContent() {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    ColorDroidIcon(Icons.Default.Home, contentDescription = "Home")
    ColorDroidIcon(Icons.Default.Favorite, contentDescription = "Favorite")
    ColorDroidIcon(Icons.Default.Settings, contentDescription = "Settings")
    ColorDroidIcon(Icons.Default.Info, contentDescription = "Info")
    // Decorative icon: hidden from screen readers.
    ColorDroidIcon(Icons.Default.CheckCircle, contentDescription = null)
  }
}

@Composable
private fun stateRow() {
  var checked by remember { mutableStateOf(false) }
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    ColorDroidText(
      "Enable option",
      style = ColorDroidTextStyle.bodyMedium,
      modifier = Modifier.weight(1f),
    )
    Spacer(modifier = Modifier.width(16.dp))
    Switch(
      checked = checked,
      onCheckedChange = { checked = it },
      // 48 dp touch target on the interactive control itself.
      modifier = Modifier.size(48.dp, 48.dp),
    )
  }
}

// ------------------------------------------------------------------------
// Per-component previews — light theme
// ------------------------------------------------------------------------

@Preview(showBackground = true, name = "ColorDroidSurface - Light")
@Composable
fun PreviewSurfaceLight() {
  ColorDroidTheme(darkTheme = false) {
    ColorDroidSurface(
      modifier = Modifier.size(200.dp, 100.dp),
      elevation = 2.dp,
    ) {
      ColorDroidText("Surface", style = ColorDroidTextStyle.bodyLarge)
    }
  }
}

@Preview(showBackground = true, uiMode = UI_MODE_NIGHT_YES, name = "ColorDroidSurface - Dark")
@Composable
fun PreviewSurfaceDark() {
  ColorDroidTheme(darkTheme = true) {
    ColorDroidSurface(
      modifier = Modifier.size(200.dp, 100.dp),
      elevation = 2.dp,
    ) {
      ColorDroidText("Surface", style = ColorDroidTextStyle.bodyLarge)
    }
  }
}

@Preview(showBackground = true, name = "ColorDroidCard - Light")
@Composable
fun PreviewCardLight() {
  ColorDroidTheme(darkTheme = false) {
    ColorDroidCard(
      modifier = Modifier.size(220.dp, 120.dp),
      onClick = {},
      stateDescription = "Card",
    ) {
      ColorDroidText("Card", style = ColorDroidTextStyle.bodyLarge)
    }
  }
}

@Preview(showBackground = true, uiMode = UI_MODE_NIGHT_YES, name = "ColorDroidCard - Dark")
@Composable
fun PreviewCardDark() {
  ColorDroidTheme(darkTheme = true) {
    ColorDroidCard(
      modifier = Modifier.size(220.dp, 120.dp),
      onClick = {},
      stateDescription = "Card",
    ) {
      ColorDroidText("Card", style = ColorDroidTextStyle.bodyLarge)
    }
  }
}

@Preview(showBackground = true, name = "ColorDroidText scale - Light")
@Composable
fun PreviewTextLight() {
  ColorDroidTheme(darkTheme = false) {
    typographyContent()
  }
}

@Preview(showBackground = true, uiMode = UI_MODE_NIGHT_YES, name = "ColorDroidText scale - Dark")
@Composable
fun PreviewTextDark() {
  ColorDroidTheme(darkTheme = true) {
    typographyContent()
  }
}

@Preview(showBackground = true, name = "ColorDroidIcon - Light")
@Composable
fun PreviewIconLight() {
  ColorDroidTheme(darkTheme = false) {
    iconsContent()
  }
}

@Preview(showBackground = true, uiMode = UI_MODE_NIGHT_YES, name = "ColorDroidIcon - Dark")
@Composable
fun PreviewIconDark() {
  ColorDroidTheme(darkTheme = true) {
    iconsContent()
  }
}

// ------------------------------------------------------------------------
// Full demo screen previews
// ------------------------------------------------------------------------

@Preview(showBackground = true, name = "Components demo - Light")
@Composable
fun ColorDroidComponentsDemoLight() {
  ColorDroidTheme(darkTheme = false) {
    ColorDroidComponentsDemo()
  }
}

@Preview(showBackground = true, uiMode = UI_MODE_NIGHT_YES, name = "Components demo - Dark")
@Composable
fun ColorDroidComponentsDemoDark() {
  ColorDroidTheme(darkTheme = true) {
    ColorDroidComponentsDemo()
  }
}
