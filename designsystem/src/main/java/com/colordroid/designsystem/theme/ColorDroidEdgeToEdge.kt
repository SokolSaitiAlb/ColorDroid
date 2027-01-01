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

package com.colordroid.designsystem.theme

import android.app.Activity
import android.os.Build
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp

/**
 * Edge-to-edge system bar treatment for ColorDroid activities.
 *
 * Applied by [ColorDroidTheme] to the hosting Activity's window: content
 * draws behind the status and navigation bars, the bars are transparent,
 * and system-bar icon appearance follows the theme. Bars remain visible —
 * this is edge-to-edge, not immersive/full-screen mode.
 *
 * Use the system-bar padding modifiers from
 * `androidx.compose.foundation.layout` (exposed here as colorDroid* aliases)
 * so interactive content stays clear of the system bars and the display
 * cutout.
 */
object ColorDroidSystemBars {

    fun applyTo(activity: Activity, darkTheme: Boolean) {
        val window = activity.window

        // Edge-to-edge: content draws behind the system bars.
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // DS-08: transparent bars via the deprecated color setters only on
        // legacy OS levels; on API 35+ the platform enforces edge-to-edge
        // and these setters are both deprecated and ignored.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            @Suppress("DEPRECATION")
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            @Suppress("DEPRECATION")
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
        }

        // DS-08: light icons on light surfaces, dark icons on dark surfaces,
        // through WindowInsetsControllerCompat (androidx.core) instead of
        // the deprecated systemUiVisibility flag path.
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.isAppearanceLightStatusBars = !darkTheme
        insetsController.isAppearanceLightNavigationBars = !darkTheme

        // Default cutout policy: content may extend into the cutout, but the
        // colorDroidDisplayCutoutPadding modifier keeps content clear of it.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
        }
    }
}

/**
 * Padding modifier that avoids the system bars (status + navigation) in
 * edge-to-edge layouts.
 */
fun Modifier.colorDroidSystemBarsPadding(): Modifier =
    this.then(Modifier.systemBarsPadding())

/**
 * Padding modifier that avoids the status bar in edge-to-edge layouts.
 */
fun Modifier.colorDroidStatusBarPadding(): Modifier =
    this.then(Modifier.statusBarsPadding())

/**
 * Padding modifier that avoids the navigation bar in edge-to-edge layouts.
 */
fun Modifier.colorDroidNavigationBarPadding(): Modifier =
    this.then(Modifier.navigationBarsPadding())

/**
 * Padding modifier that avoids the display cutout (notch / punch-hole).
 */
fun Modifier.colorDroidDisplayCutoutPadding(): Modifier =
    this.then(Modifier.displayCutoutPadding())

/**
 * Status bar height as [Dp], or 0.dp when there is no status bar inset.
 */
@androidx.compose.runtime.Composable
fun colorDroidStatusBarHeight(): Dp =
    WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

/**
 * Navigation bar height as [Dp], or 0.dp when there is none.
 */
@androidx.compose.runtime.Composable
fun colorDroidNavigationBarHeight(): Dp =
    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

/**
 * Display cutout top height as [Dp], or 0.dp when there is no cutout.
 */
@androidx.compose.runtime.Composable
fun colorDroidDisplayCutoutTop(): Dp =
    WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()

// Window size class breakpoints (mirrored from
// androidx.compose.material3.window.sizeclass so this module does not
// depend on that artifact):
//   width:  compact < 600dp, medium 600-839dp, expanded >= 840dp
//   height: compact < 480dp, medium 480-899dp, expanded >= 900dp
private const val WidthCompactBreakpoint = 600
private const val WidthExpandedBreakpoint = 840
private const val HeightCompactBreakpoint = 480
private const val HeightExpandedBreakpoint = 900

/** Window size classes, mirroring Material 3's classification. */
object ColorDroidWindowSizeClass {
    const val Compact = 0
    const val Medium = 1
    const val Expanded = 2
}

/**
 * Result of classifying the current window size. Width and height hold
 * [ColorDroidWindowSizeClass] constants (Compact / Medium / Expanded).
 */
data class ColorDroidWindowSizes(val widthSizeClass: Int, val heightSizeClass: Int)

/**
 * Classifies the current window size from the given configuration so
 * layouts can adapt to compact / medium / expanded display sizes (phones,
 * foldables, tablets, desktop).
 *
 * Thresholds match Material 3's
 * [androidx.compose.material3.window.sizeclass.calculateWindowSizeClass].
 */
fun colorDroidWindowSizes(configuration: android.content.res.Configuration): ColorDroidWindowSizes =
    ColorDroidWindowSizes(
        widthSizeClass = when {
            configuration.screenWidthDp < WidthCompactBreakpoint -> ColorDroidWindowSizeClass.Compact
            configuration.screenWidthDp < WidthExpandedBreakpoint -> ColorDroidWindowSizeClass.Medium
            else -> ColorDroidWindowSizeClass.Expanded
        },
        heightSizeClass = when {
            configuration.screenHeightDp < HeightCompactBreakpoint -> ColorDroidWindowSizeClass.Compact
            configuration.screenHeightDp < HeightExpandedBreakpoint -> ColorDroidWindowSizeClass.Medium
            else -> ColorDroidWindowSizeClass.Expanded
        },
    )

/**
 * Remembers the current [ColorDroidWindowSizes] across recompositions. The
 * value is recomputed automatically when the configuration changes (the
 * remember is keyed on [configuration], DS-11).
 *
 * DS-11 note: window metrics (androidx.window's
 * `WindowMetricsCalculator`) would be more precise on multi-window/foldable
 * devices, but that artifact is not part of this module's dependencies, so
 * the classification stays on [android.content.Configuration] screen dp
 * sizes — the same thresholds Material 3 uses for its configuration-based
 * fallback.
 */
@androidx.compose.runtime.Composable
fun rememberColorDroidWindowSizes(): ColorDroidWindowSizes {
    val configuration = LocalConfiguration.current
    return androidx.compose.runtime.remember(configuration) { colorDroidWindowSizes(configuration) }
}
