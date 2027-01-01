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

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * A launcher app model: label, package name, component name, icon and category.
 *
 * The icon is converted to an [ImageBitmap] once at discovery time so that
 * Compose UI stays free of Android framework [Drawable] handling. Packages
 * without a usable icon have a null [icon] and are rendered with a neutral
 * placeholder by the caller.
 */
data class LauncherApp(
  val id: String,
  val label: String,
  val packageName: String,
  val activityName: String,
  val icon: ImageBitmap? = null,
  val category: String? = null,
  val isSystemApp: Boolean = false,
  val isInstalledApp: Boolean = false,
)

/**
 * Converts a framework [Drawable] to a Compose [ImageBitmap] drawn at the
 * given square [size] (pixels). Returns null when conversion fails
 * (for example a zero-size drawable or a draw error).
 */
fun Drawable.asLauncherImageBitmap(size: Int): ImageBitmap? {
  val side = size.coerceAtLeast(1)
  return try {
    val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, side, side)
    draw(canvas)
    bitmap.asImageBitmap()
  } catch (_: Exception) {
    null
  }
}
