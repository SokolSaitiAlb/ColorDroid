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

    /** Flashlight toggles through CameraManager.setTorchMode (CAMERA). */
    fun canToggleFlashlight(context: Context): Boolean =
        context.checkSelfPermission(android.Manifest.permission.CAMERA)
            == android.content.pm.PackageManager.PERMISSION_GRANTED

    /** Wi-Fi/Bluetooth toggles are system-owned on Android 10+; handoff only. */
    fun canToggleWifi(context: Context): Boolean = false

    fun canToggleBluetooth(context: Context): Boolean = false

    /** Rotation lock is writable only with WRITE_SETTINGS. */
    fun canSetRotation(context: Context): Boolean =
        Settings.System.canWrite(context)

    // ---- Supported operations ---------------------------------------------

    /** Opens the system brightness panel (no permission needed). */
    fun openBrightnessPanel(context: Context): Boolean = runCatching {
        context.startActivity(
            Intent(Settings.Panel.ACTION_BRIGHTNESS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    }.getOrDefault(false)

    /** Opens the system internet connectivity panel (no permission needed). */
    fun openInternetPanel(context: Context): Boolean = runCatching {
        context.startActivity(
            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    }.getOrDefault(false)

    /** Toggles the flashlight through CameraManager (CAMERA permission). */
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
     *  cannot own directly. */
    object Handoff {
        fun openDisplaySettings(context: Context) = open(context, Settings.ACTION_DISPLAY_SETTINGS)
        fun openSoundSettings(context: Context) = open(context, Settings.ACTION_SOUND_SETTINGS)
        fun openWifiSettings(context: Context) = open(context, Settings.ACTION_WIFI_SETTINGS)
        fun openBluetoothSettings(context: Context) = open(context, Settings.ACTION_BLUETOOTH_SETTINGS)
        fun openNotificationSettings(context: Context) = open(context, Settings.ACTION_NOTIFICATION_SETTINGS)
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
