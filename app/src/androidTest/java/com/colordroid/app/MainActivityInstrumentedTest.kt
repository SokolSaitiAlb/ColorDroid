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

package com.colordroid.app

import android.content.Context
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.core.app.ApplicationProvider
import com.colordroid.app.data.LauncherRoleManager
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumentation smoke test for the launcher entry point (Phase 0.4,
 * suite 11).
 *
 * Phase 0.6 status: NO device/emulator is attached to this machine, so
 * this suite is compiled only (`:app:compileDebugAndroidTestKotlin`)
 * and is NOT executed. It must never be reported as run until a device
 * is available.
 *
 * The assertions are deliberately light: MainActivity must start, reach
 * composition with its ARCH-03 ViewModel factory, and the role-manager
 * smoke path (available/held queries) must not crash.
 */
@RunWith(AndroidJUnit4::class)
class MainActivityInstrumentedTest {

    @Test
    fun mainActivity_launchesThroughCompositions() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                // Reaching onActivity proves onCreate + setContent ran
                // with the ARCH-03 factory ViewModel in place.
                assertTrue(activity != null)
            }
        }
    }

    @Test
    fun roleManagerSmoke_queriesDoNotCrash() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Both queries are guarded fallbacks on unsupported platforms;
        // the smoke contract is only that they never throw.
        val available = LauncherRoleManager.isRoleAvailable(context)
        val held = LauncherRoleManager.isRoleHeld(context)

        // A smoke test cannot assume a device state; only mutual sanity:
        // a held role must imply an available role.
        if (held) {
            assertTrue(available)
        }
    }
}
