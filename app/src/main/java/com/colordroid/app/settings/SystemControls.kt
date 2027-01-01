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

package com.colordroid.app.settings

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

/**
 * Capability detection and system-handoff for the Phase 3 Control Center
 * and settings screens.
 *
 * ColorDroid is an ordinary application: it cannot replace the system
 * Quick Settings shade, cannot silently toggle system radios, and cannot
 * modify protected settings. Every control in this file therefore either
 * (a) works through a supported public Android API, or (b) hands off to
 * the matching Android Settings screen. Nothing here simulates an
 * unavailable control.
 */
object SystemControls {

    // ---- Control availability ------------------------------------------------

    /** Brightness is writable only with WRITE_SETTINGS (special access). */
    fun canSetBrightness(context: Context): Boolean =
        Settings.System.canWrite(context)

    /**
     * APP-12: setTorchMode needs no runtime permission — an ordinary app
     * can toggle the torch once a flash-capable camera exposes it.
     */
    fun canToggleFlashlight(context: Context): Boolean =
        runCatching {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE)
                as android.hardware.camera2.CameraManager
            cameraManager.cameraIdList.any { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrDefault(false)

    /** Wi-Fi/Bluetooth toggles are system-owned on Android 10+; handoff only. */
    fun canToggleWifi(context: Context): Boolean = false

    fun canToggleBluetooth(context: Context): Boolean = false

    /** Rotation lock is writable only with WRITE_SETTINGS. */
    fun canSetRotation(context: Context): Boolean =
        Settings.System.canWrite(context)

    // ---- Supported operations ---------------------------------------------

    /** Current screen brightness (0..255), or null when unreadable. */
    fun getBrightness(context: Context): Int? = runCatching {
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
    }.getOrNull()

    /**
     * Writes the screen brightness through Settings.System (needs
     * WRITE_SETTINGS). Forces manual brightness mode first, since the
     * value has no effect while adaptive brightness is on.
     */
    fun setBrightness(context: Context, value: Int): Boolean {
        if (!canSetBrightness(context)) return false
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                value.coerceIn(0, 255),
            )
            true
        }.getOrDefault(false)
    }

    /** True when auto-rotate (accelerometer rotation) is currently on. */
    fun isAutoRotateOn(context: Context): Boolean = runCatching {
        Settings.System.getInt(
            context.contentResolver,
            Settings.System.ACCELEROMETER_ROTATION,
            0,
        ) == 1
    }.getOrDefault(false)

    /** Toggles auto-rotate through Settings.System (needs WRITE_SETTINGS). */
    fun setAutoRotate(context: Context, enabled: Boolean): Boolean {
        if (!canSetRotation(context)) return false
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                if (enabled) 1 else 0,
            )
            true
        }.getOrDefault(false)
    }

    /**
     * N-3: opens the system brightness panel on the API levels where it
     * exists. `Settings.Panel.ACTION_BRIGHTNESS` is @hide from the SDK
     * (android-37.0's android.jar has only INTERNET_CONNECTIVITY, NFC,
     * WIFI, VOLUME in Settings$Panel), so the stable action string is
     * used directly, guarded to API 29/30 where the panel is wired;
     * everywhere else this falls back to display settings.
     */
    fun openBrightnessPanel(context: Context): Boolean {
        if (Build.VERSION.SDK_INT in Build.VERSION_CODES.Q..Build.VERSION_CODES.R) {
            val opened = runCatching {
                context.startActivity(
                    Intent("android.settings.panel.action.BRIGHTNESS")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                true
            }.getOrDefault(false)
            if (opened) return true
        }
        return openDisplaySettings(context)
    }

    /** Opens the system display settings (API 21+). */
    fun openDisplaySettings(context: Context): Boolean = runCatching {
        context.startActivity(
            Intent(Settings.ACTION_DISPLAY_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    }.getOrDefault(false)

    /**
     * Opens the system internet connectivity panel (API 29+; falls back
     * to the wireless settings screen below).
     */
    fun openInternetPanel(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                context.startActivity(
                    Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                true
            }.getOrDefault(false)
        } else {
            openWirelessSettings(context)
        }

    /** Opens the system wireless settings screen (API 21+). */
    fun openWirelessSettings(context: Context): Boolean = runCatching {
        context.startActivity(
            Intent(Settings.ACTION_WIRELESS_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    }.getOrDefault(false)

    /** Toggles the flashlight through CameraManager.setTorchMode (no
     *  runtime permission required). */
    fun setFlashlight(context: Context, enabled: Boolean): Boolean {
        if (!canToggleFlashlight(context)) return false
        return runCatching {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE)
                as android.hardware.camera2.CameraManager
            val torchId = cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false
            cameraManager.setTorchMode(torchId, enabled)
            true
        }.getOrDefault(false)
    }

    // ---- Settings handoff ---------------------------------------------------

    /** Deep links into Android Settings screens for controls ColorDroid
     *  cannot own directly. Every referenced public constant exists in
     *  android-37.0's android.jar and at minSdk 24; constants that are
     *  @hide or version-gated are expressed as guarded action strings
     *  (never unguarded references).
     *
     *  N-3: notifications use the generic NOTIFICATION_SETTINGS action
     *  (present on devices since API 21); the API-34+
     *  ACTION_ALL_APPS_NOTIFICATION_SETTINGS is used only behind an
     *  SDK_INT guard. */
    object Handoff {
        fun openDisplaySettings(context: Context) = open(context, Settings.ACTION_DISPLAY_SETTINGS)
        fun openSoundSettings(context: Context) = open(context, Settings.ACTION_SOUND_SETTINGS)
        fun openWifiSettings(context: Context) = open(context, Settings.ACTION_WIFI_SETTINGS)
        fun openBluetoothSettings(context: Context) = open(context, Settings.ACTION_BLUETOOTH_SETTINGS)
        fun openNotificationSettings(context: Context): Boolean =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                open(context, Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS)
            } else {
                // android.provider.Settings.ACTION_NOTIFICATION_SETTINGS is
                // @hide from the SDK, but the action resolves on devices
                // since API 21.
                open(context, "android.settings.NOTIFICATION_SETTINGS")
            }
        fun openPrivacySettings(context: Context) = open(context, Settings.ACTION_PRIVACY_SETTINGS)
        fun openBatterySaverSettings(context: Context) = open(context, Settings.ACTION_BATTERY_SAVER_SETTINGS)
        fun openInternalStorageSettings(context: Context) = open(context, Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
        fun openWriteSettingsRequest(context: Context) = open(context, Settings.ACTION_MANAGE_WRITE_SETTINGS)

        private fun open(context: Context, action: String): Boolean = runCatching {
            context.startActivity(
                Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            true
        }.getOrDefault(false)
    }
}
