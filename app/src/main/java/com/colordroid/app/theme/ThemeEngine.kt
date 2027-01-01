/*
 * Copyright 2026 ColorDroid contributors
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

package com.colordroid.app.theme

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.colordroid.app.data.repository.ColorDroidSettings
import com.colordroid.app.data.repository.ThemeMode
import com.colordroid.designsystem.theme.toMaterial3Scheme
import com.colordroid.designsystem.tokens.ColorDroidTokens

/**
 * ColorDroid theme engine entry point (Phase 2).
 *
 * Resolves the active theme (preset + light/dark/system mode +
 * wallpaper-aware dynamic color) into a Material 3 color scheme that the
 * launcher's [com.colordroid.designsystem.theme.ColorDroidTheme] can
 * apply. Theme state is centralized in [ColorDroidSettings] persisted by
 * the DataStore settings repository; the engine never mutates system
 * settings and never requires a permission the user has not granted.
 */
object ThemeEngine {

    /**
     * Resolves the Material 3 color scheme for the requested settings.
     *
     * Wallpaper-aware dynamic color is used only when
     * [ColorDroidSettings.wallpaperAwareColors] is enabled AND the device
     * supports Material You (Android 12+, API 31+); otherwise the static
     * ColorDroid scheme is returned. Dynamic color is never mandatory.
     */
    @Composable
    fun colorScheme(settings: ColorDroidSettings): ColorScheme {
        val context = LocalContext.current
        val darkTheme = resolveDarkTheme(settings.themeMode)

        val dynamic = if (settings.wallpaperAwareColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            null
        }
        val tokenScheme = if (darkTheme) ColorDroidTokens.Dark else ColorDroidTokens.Light
        return dynamic ?: tokenScheme.toMaterial3Scheme()
    }

    /** Resolves the effective dark flag from the persisted mode. */
    @Composable
    fun resolveDarkTheme(mode: ThemeMode): Boolean = when (mode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
    }
}
