/*
 * Copyright 2027 ColorDroid contributors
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

package com.colordroid.app.launcher

import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.shape.CornerRadius
import androidx.compose.ui.drawscope.DrawScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import com.colordroid.designsystem.theme.ColorDroidColorScheme

/**
 * A launcher app model: label, package name, component name, icon and category.
 *
 * The icon is converted to a [BitmapPainter] once at discovery time so that
 * Compose UI stays free of Android framework [Drawable] handling. Packages
 * without a usable icon fall back to the ColorDroid brand mark, which is an
 * original ColorDroid asset — not derived from OPPO ColorOS.
 */
data class LauncherApp(
  val label: String,
  val packageName: String,
  val componentName: ComponentName?,
  val icon: Drawable?,
  val category: String = DrawerCategory.Other.id,
  val isSystemApp: Boolean = false,
) {
  /** Painter used to render this app's icon in Compose UI. */
  val iconPainter: Painter = icon?.let { it.toBitmap() }.let { BitmapPainter(it) } ?: BrandMarkPainter
}

/** Converts a framework [Drawable] to an Android [Bitmap] for Compose rendering. */
private fun Drawable.toBitmap(): Bitmap {
  val width = intrinsicWidth.coerceAtLeast(1)
  val height = intrinsicHeight.coerceAtLeast(1)
  val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
  Canvas(bitmap).apply {
    drawable.setBounds(0, 0, width, height)
    drawable.draw(this)
  }
  return bitmap
}

/**
 * Fallback brand mark for packages without a usable icon.
 *
 * Original ColorDroid mark — not derived from OPPO ColorOS.
 */
private object BrandMarkPainter : Painter() {
  override val intrinsicSize: Size = Size(48f, 48f)

  override fun draw(DrawScope scope, alpha: Float) {
    val center = Offset(scope.size.width / 2, scope.size.height / 2)
    val radius = minOf(scope.size.width, scope.size.height) * 0.45f
    scope.drawRoundRect(
      color = ColorDroidColorScheme.Current.primary.copy(alpha = alpha),
      size = scope.size,
      cornerRadius = CornerRadius(radius * 0.5f),
    )
    scope.drawCircle(
      center = center,
      radius = radius,
      color = ColorDroidColorScheme.Current.onPrimary.copy(alpha = alpha),
    )
  }
}
