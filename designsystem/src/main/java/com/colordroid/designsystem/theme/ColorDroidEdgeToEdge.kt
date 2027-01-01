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
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.LocalConfiguration
import androidx.compose.foundation.LocalWindowInsets
import androidx.compose.foundation.calculateBottomPadding
import androidx.compose.foundation.calculateTopPadding
import androidx.compose.foundation.windowInsetsPadding
import androidx.compose.material3.WindowHeightSizeClass
import androidx.compose.material3.WindowSizeClass
import androidx.compose.material3.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.WindowInsets
import androidx.compose.ui.unit.dp

/**
 * Edge-to-edge system bar treatment for ColorDroid activities.
 *
 * Applied by [ColorDroidTheme] to the hosting Activity's window: content
 * draws behind the status and navigation bars, the bars are transparent,
 * and system-bar icon appearance follows the theme. Bars remain visible —
 * this is edge-to-edge, not immersive/full-screen mode.
 *
 * Use the [colorDroidSystemBarsPadding] and related modifiers in Compose
 * layouts so interactive content stays clear of the system bars and the
 * display cutout.
 */
object ColorDroidSystemBars {

    fun applyTo(activity: Activity, darkTheme: Boolean) {
        val window = activity.window

        // Transparent bars: content draws behind them (edge-to-edge).
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT

        val decorView = window.decorView
        var visibility = decorView.systemUiVisibility
        visibility = visibility or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        visibility = visibility or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        visibility = visibility or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        // Light icons on light surfaces, dark icons on dark surfaces.
        if (!darkTheme) {
            visibility = visibility or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        } else {
            visibility = visibility and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!darkTheme) {
                visibility = visibility or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            } else {
                visibility = visibility and View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR.inv()
            }
        }
        decorView.systemUiVisibility = visibility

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
@Composable
fun Modifier.colorDroidSystemBarsPadding(): Modifier =
    windowInsetsPadding(WindowInsets.systemBars)

/**
 * Padding modifier that avoids the status bar in edge-to-edge layouts.
 */
@Composable
fun Modifier.colorDroidStatusBarPadding(): Modifier =
    windowInsetsPadding(WindowInsets.statusBars)

/**
 * Padding modifier that avoids the navigation bar in edge-to-edge layouts.
 */
@Composable
fun Modifier.colorDroidNavigationBarPadding(): Modifier =
    windowInsetsPadding(WindowInsets.navigationBars)

/**
 * Padding modifier that avoids the display cutout (notch / punch-hole).
 */
@Composable
fun Modifier.colorDroidDisplayCutoutPadding(): Modifier =
    windowInsetsPadding(WindowInsets.displayCutout)

/**
 * Status bar height as [Dp], or 0.dp when there is no status bar inset.
 */
@Composable
fun colorDroidStatusBarHeight(): Dp =
    LocalWindowInsets.current.statusBars.calculateTopPadding()

/**
 * Navigation bar height as [Dp], or 0.dp when there is none.
 */
@Composable
fun colorDroidNavigationBarHeight(): Dp =
    LocalWindowInsets.current.navigationBars.calculateBottomPadding()

/**
 * Display cutout top height as [Dp], or 0.dp when there is no cutout.
 */
@Composable
fun colorDroidDisplayCutoutTop(): Dp =
    LocalWindowInsets.current.displayCutout?.calculateTopPadding() ?: 0.dp

// Material 3 window size class breakpoints (mirrored from
// androidx.compose.material3.window.sizeclass so this module does not
// depend on that artifact):
//   width:  compact < 600dp, medium 600-839dp, expanded >= 840dp
//   height: compact < 480dp, medium 480-899dp, expanded >= 900dp
private const val WidthCompactBreakpoint = 600
private const val WidthExpandedBreakpoint = 840
private const val HeightCompactBreakpoint = 480
private const val HeightExpandedBreakpoint = 900

/**
 * ColorDroid window size class derived from the current
 * [android.content.res.Configuration], so layouts can adapt to compact /
 * medium / expanded display sizes (phones, foldables, tablets, desktop).
 *
 * Thresholds match Material 3's
 * [androidx.compose.material3.window.sizeclass.calculateWindowSizeClass].
 */
@Composable
fun ColorDroidWindowSizeClass(): WindowSizeClass {
    val configuration = LocalConfiguration.current
    val widthSizeClass = when {
        configuration.screenWidthDp < WidthCompactBreakpoint ->
            WindowWidthSizeClass.Compact
        configuration.screenWidthDp < WidthExpandedBreakpoint ->
            WindowWidthSizeClass.Medium
        else -> WindowWidthSizeClass.Expanded
    }
    val heightSizeClass = when {
        configuration.screenHeightDp < HeightCompactBreakpoint ->
            WindowHeightSizeClass.Compact
        configuration.screenHeightDp < HeightExpandedBreakpoint ->
            WindowHeightSizeClass.Medium
        else -> WindowHeightSizeClass.Expanded
    }
    return WindowSizeClass(
        widthSizeClass = widthSizeClass,
        heightSizeClass = heightSizeClass
    )
}

/**
 * Remembers [ColorDroidWindowSizeClass] across recompositions. The value is
 * recomputed automatically when the configuration changes.
 */
@Composable
fun rememberColorDroidWindowSizeClass(): WindowSizeClass =
    remember { ColorDroidWindowSizeClass() }
