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

package com.colordroid.app.data

import android.app.Activity
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.result.contract.ActivityResultContract

/**
 * Default-launcher role management through the supported Android flow
 * ([RoleManager] ROLE_HOME request).
 *
 * ColorDroid never claims the home role silently: the request shows the
 * system chooser and the user decides. When the role is unavailable
 * (non-launcher build, restricted profile, or a platform without
 * [RoleManager]) the launcher falls back gracefully and the app still
 * runs as an ordinary application.
 */
object LauncherRoleManager {

    /** Returns true when the device exposes the ROLE_HOME role at all. */
    fun isRoleAvailable(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
            ?: return false
        return roleManager.isRoleAvailable(RoleManager.ROLE_HOME)
    }

    /** Returns true when ColorDroid is currently the default home app. */
    fun isRoleHeld(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
            ?: return false
        return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
    }

    /**
     * Builds the system role-request intent. Returns null when the role
     * is not available; callers must handle the null case with a fallback
     * (e.g. deep link to default-app settings).
     */
    fun createRequestIntent(context: Context): Intent? {
        // Explicit API-29 guard (lint NewApi): isRoleAvailable already checks
        // SDK_INT >= Q, but lint cannot see through the helper.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        if (!isRoleAvailable(context)) return null
        val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
            ?: return null
        return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
    }

    /**
     * Fallback for devices without [RoleManager]: open the default-home
     * settings screen so the user can choose ColorDroid manually.
     */
    fun createSettingsFallbackIntent(): Intent =
        Intent(android.provider.Settings.ACTION_HOME_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /**
     * Result contract for the role request, used with
     * [androidx.activity.result.ActivityResultLauncher]. Always succeeds;
     * the caller re-checks [isRoleHeld] after completion.
     */
    object RequestHomeRole : ActivityResultContract<Activity?, Boolean>() {
        override fun createIntent(context: Context, input: Activity?): Intent =
            createRequestIntent(context)
                ?: createSettingsFallbackIntent()

        override fun parseResult(resultCode: Int, intent: Intent?): Boolean =
            resultCode == Activity.RESULT_OK
    }
}
