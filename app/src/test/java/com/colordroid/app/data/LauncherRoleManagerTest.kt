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

package com.colordroid.app.data

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * P1 suite for the default-launcher role flow (Phase 0.4, suite 5).
 *
 * Uses Robolectric's [org.robolectric.shadows.ShadowRoleManager]. Asserts
 * the graceful-fallback contract: below API 29 (Q) no role surface
 * exists at all, and the request contract falls back to the system
 * default-home settings screen (never to a competing launcher's screen
 * and never to a silent claim of the home role).
 */
@RunWith(RobolectricTestRunner::class)
class LauncherRoleManagerTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    // ---- Below Q: no RoleManager surface --------------------------------------

    @Test
    @Config(sdk = [28])
    fun isRoleAvailable_belowQ_isFalse() {
        assertThat(LauncherRoleManager.isRoleAvailable(context)).isFalse()
    }

    @Test
    @Config(sdk = [28])
    fun isRoleHeld_belowQ_isFalse() {
        assertThat(LauncherRoleManager.isRoleHeld(context)).isFalse()
    }

    @Test
    @Config(sdk = [28])
    fun createRequestIntent_belowQ_isNull() {
        assertThat(LauncherRoleManager.createRequestIntent(context)).isNull()
    }

    // ---- Q and above: ShadowRoleManager ----------------------------------------

    @Test
    @Config(sdk = [34])
    fun isRoleAvailable_falseWhenRoleNotRegistered() {
        assertThat(LauncherRoleManager.isRoleAvailable(context)).isFalse()
    }

    @Test
    @Config(sdk = [34])
    fun isRoleAvailable_trueWhenRoleRegistered() {
        shadowOf(
            context.getSystemService(Context.ROLE_SERVICE) as android.app.role.RoleManager,
        ).addAvailableRole(android.app.role.RoleManager.ROLE_HOME)

        assertThat(LauncherRoleManager.isRoleAvailable(context)).isTrue()
    }

    @Test
    @Config(sdk = [34])
    fun isRoleHeld_followsShadowRoleHolderState() {
        val roleManager = context.getSystemService(Context.ROLE_SERVICE)
            as android.app.role.RoleManager
        val shadow = shadowOf(roleManager)
        shadow.addAvailableRole(android.app.role.RoleManager.ROLE_HOME)

        assertThat(LauncherRoleManager.isRoleHeld(context)).isFalse()

        shadow.addHeldRole(android.app.role.RoleManager.ROLE_HOME)

        assertThat(LauncherRoleManager.isRoleHeld(context)).isTrue()
    }

    @Test
    @Config(sdk = [34])
    fun createRequestIntent_nullWhenRoleUnavailable() {
        assertThat(LauncherRoleManager.createRequestIntent(context)).isNull()
    }

    @Test
    @Config(sdk = [34])
    fun createRequestIntent_returnsSystemRoleRequestWhenAvailable() {
        shadowOf(
            context.getSystemService(Context.ROLE_SERVICE) as android.app.role.RoleManager,
        ).addAvailableRole(android.app.role.RoleManager.ROLE_HOME)

        val intent = LauncherRoleManager.createRequestIntent(context)

        assertThat(intent).isNotNull()
        // It must be the system role-request flow, not the settings
        // fallback and not an intent into a competing launcher. The
        // role-name extra key is a @hide constant; guarded literal per
        // the coordinator's Wave 2a decision.
        assertThat(intent!!.getStringExtra("android.intent.extra.ROLE_NAME"))
            .isEqualTo(android.app.role.RoleManager.ROLE_HOME)
    }

    // ---- Fallback intent --------------------------------------------------------

    @Test
    fun createSettingsFallbackIntent_opensHomeSettingsWithNewTask() {
        val intent = LauncherRoleManager.createSettingsFallbackIntent()

        assertThat(intent.action).isEqualTo(Settings.ACTION_HOME_SETTINGS)
        assertThat(
            intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK,
        ).isEqualTo(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    // ---- Result contract ---------------------------------------------------------

    @Test
    @Config(sdk = [34])
    fun requestHomeRole_createIntent_fallsBackToHomeSettingsWhenRoleUnavailable() {
        val intent = LauncherRoleManager.RequestHomeRole.createIntent(context, null)

        assertThat(intent.action).isEqualTo(Settings.ACTION_HOME_SETTINGS)
    }

    @Test
    @Config(sdk = [34])
    fun requestHomeRole_createIntent_usesRoleRequestWhenAvailable() {
        shadowOf(
            context.getSystemService(Context.ROLE_SERVICE) as android.app.role.RoleManager,
        ).addAvailableRole(android.app.role.RoleManager.ROLE_HOME)

        val intent = LauncherRoleManager.RequestHomeRole.createIntent(context, null)

        assertThat(intent.getStringExtra("android.intent.extra.ROLE_NAME"))
            .isEqualTo(android.app.role.RoleManager.ROLE_HOME)
    }

    @Test
    fun requestHomeRole_parseResult_okMeansAccepted() {
        assertThat(
            LauncherRoleManager.RequestHomeRole.parseResult(Activity.RESULT_OK, null),
        ).isTrue()
    }

    @Test
    fun requestHomeRole_parseResult_nonOkMeansDeclined() {
        assertThat(
            LauncherRoleManager.RequestHomeRole.parseResult(Activity.RESULT_CANCELED, null),
        ).isFalse()
        assertThat(
            LauncherRoleManager.RequestHomeRole.parseResult(Activity.RESULT_FIRST_USER, null),
        ).isFalse()
    }

    // ---- SDK constant sanity --------------------------------------------------------

    @Test
    fun qIsApi29() {
        // Documents the platform assumption the below-Q guards rely on.
        assertThat(Build.VERSION_CODES.Q).isEqualTo(29)
    }
}
