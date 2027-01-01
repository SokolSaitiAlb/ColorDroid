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

package com.colordroid.app.data.repository

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.ResolveInfo
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.colordroid.app.launcher.LauncherApp
import com.colordroid.app.data.repository.LauncherShortcut
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * P1 suite for the PackageManager-backed app repository (Phase 0.4,
 * suite 4).
 *
 * Uses Robolectric's shadow PackageManager: resolve infos are registered
 * against the MAIN/LAUNCHER intent and started activities are recorded
 * by the shadow application.
 *
 * Category mapping scope (N-2, auditor-verified): the SDK exposes nine
 * public ApplicationInfo.CATEGORY_* constants (UNDEFINED, GAME, AUDIO,
 * VIDEO, IMAGE, SOCIAL, NEWS, MAPS, PRODUCTIVITY, ACCESSIBILITY).
 * CATEGORY_FINANCE, CATEGORY_HEALTH, CATEGORY_PERSONALIZATION,
 * CATEGORY_EDUCATION and CATEGORY_AUDIO_VISUAL do NOT exist in the
 * android-37.0 public android.jar (@hide) — they cannot be referenced
 * and therefore cannot appear in the mapping table.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PackageManagerAppRepositoryTest {

    private lateinit var context: Context
    private lateinit var repository: PackageManagerAppRepository
    private val mainIntent: Intent =
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        repository = PackageManagerAppRepository(context)
    }

    private fun registerApp(
        packageName: String,
        activityName: String = "$packageName.Main",
        label: String? = null,
        category: Int? = null,
        systemApp: Boolean = false,
    ): ResolveInfo {
        val info = org.robolectric.shadows.ShadowResolveInfo.newResolveInfo(
            label,
            packageName,
            activityName,
        )
        info.activityInfo?.applicationInfo?.let { appInfo ->
            category?.let { appInfo.category = it }
            if (systemApp) appInfo.flags = appInfo.flags or ApplicationInfo.FLAG_SYSTEM
        }
        shadowOf(context.packageManager).addResolveInfoForIntent(mainIntent, info)
        return info
    }

    private fun app(pkg: String, system: Boolean = false) = LauncherApp(
        id = "id-$pkg",
        label = pkg,
        packageName = pkg,
        activityName = "$pkg.Main",
        isSystemApp = system,
    )

    private fun nextStartedActivity() = shadowOf(context as Application).nextStartedActivity

    // ---- Querying -----------------------------------------------------------

    @Test
    fun loadAllApps_excludesSelfPackage() = runTest {
        val selfPackage = context.packageName
        registerApp(packageName = selfPackage, activityName = "$selfPackage.Main")
        registerApp(packageName = "com.other.alpha", label = "Alpha")

        val apps = repository.loadAllApps()

        assertThat(apps.map { it.packageName }).doesNotContain(selfPackage)
        assertThat(apps.map { it.packageName }).containsExactly("com.other.alpha")
    }

    @Test
    fun loadAllApps_deduplicatesByPackageName() = runTest {
        registerApp(packageName = "com.other.alpha", label = "Alpha", activityName = "com.other.alpha.Main")
        registerApp(packageName = "com.other.alpha", label = "Alpha Two", activityName = "com.other.alpha.Alt")
        registerApp(packageName = "com.other.beta", label = "Beta")

        val apps = repository.loadAllApps()

        assertThat(apps).hasSize(2)
        assertThat(apps.map { it.packageName }).containsNoDuplicates()
    }

    @Test
    fun loadAllApps_sortsByLabelCaseInsensitive() = runTest {
        registerApp(packageName = "com.other.b", label = "Banana")
        registerApp(packageName = "com.other.a", label = "apple")
        registerApp(packageName = "com.other.c", label = "Cherry")

        val apps = repository.loadAllApps()

        assertThat(apps.map { it.label }).containsExactly("apple", "Banana", "Cherry").inOrder()
    }

    @Test
    fun loadAllApps_labelFallsBackToActivityNameWhenNoLabelPresent() = runTest {
        // No label on the activity or application: the repository must
        // still produce a usable entry. The platform's loadLabel falls
        // back to the activity component name; the repository's own
        // packageName fallback exists for the case where loadLabel
        // returns null/throws.
        registerApp(packageName = "com.other.nolabel")

        val apps = repository.loadAllApps()

        assertThat(apps).hasSize(1)
        val app = apps.single()
        assertThat(app.label).isEqualTo("com.other.nolabel.Main")
        assertThat(app.packageName).isEqualTo("com.other.nolabel")
    }

    @Test
    fun loadAllApps_usesProvidedLabel() = runTest {
        registerApp(packageName = "com.other.alpha", label = "Alpha")

        val apps = repository.loadAllApps()

        assertThat(apps.single().label).isEqualTo("Alpha")
    }

    @Test
    fun loadAllApps_marksSystemApps() = runTest {
        registerApp(packageName = "com.other.system", systemApp = true)
        registerApp(packageName = "com.other.normal", systemApp = false)

        val apps = repository.loadAllApps().associateBy { it.packageName }

        assertThat(apps.getValue("com.other.system").isSystemApp).isTrue()
        assertThat(apps.getValue("com.other.normal").isSystemApp).isFalse()
    }

    @Test
    fun loadAllApps_mapsAllEightPublicCategoryConstants() = runTest {
        // W3B-N6: CATEGORY_GAME (value 0) is deliberately NOT mapped — it
        // collides with CATEGORY_UNDEFINED, so it now falls through to null
        // like every other unmapped value. Eight constants remain.
        val cases = listOf(
            ApplicationInfo.CATEGORY_AUDIO to "AUDIO",
            ApplicationInfo.CATEGORY_VIDEO to "VIDEO",
            ApplicationInfo.CATEGORY_IMAGE to "IMAGE",
            ApplicationInfo.CATEGORY_SOCIAL to "SOCIAL",
            ApplicationInfo.CATEGORY_NEWS to "NEWS",
            ApplicationInfo.CATEGORY_MAPS to "MAPS",
            ApplicationInfo.CATEGORY_PRODUCTIVITY to "PRODUCTIVITY",
            ApplicationInfo.CATEGORY_ACCESSIBILITY to "ACCESSIBILITY",
        )
        cases.forEachIndexed { index, (category, _) ->
            registerApp(
                packageName = "com.other.cat$index",
                label = "Cat$index",
                category = category,
            )
        }

        val byPackage = repository.loadAllApps().associateBy { it.packageName }

        cases.forEachIndexed { index, (_, expected) ->
            assertThat(byPackage.getValue("com.other.cat$index").category).isEqualTo(expected)
        }
    }

    @Test
    fun loadAllApps_unknownAndUndefinedCategoriesMapToNull() = runTest {
        registerApp(packageName = "com.other.unknown", label = "Unknown", category = 999)
        registerApp(packageName = "com.other.undef", label = "Undef", category = 0)

        val byPackage = repository.loadAllApps().associateBy { it.packageName }

        assertThat(byPackage.getValue("com.other.unknown").category).isNull()
        // W3B-N6 product fix: CATEGORY_UNDEFINED and CATEGORY_GAME share the
        // value 0 in the platform, so an unset category must NOT be bucketed
        // as "GAME" — value 0 deliberately maps to null (uncategorized); the
        // platform itself cannot distinguish the two constants.
        assertThat(byPackage.getValue("com.other.undef").category).isNull()
    }

    // ---- Launch / details / uninstall intents ---------------------------------

    @Test
    fun launchApp_startsExplicitLauncherIntentWithNewTask() {
        val result = repository.launchApp(app("com.other.alpha"))
        val started = nextStartedActivity()

        assertThat(result).isTrue()
        assertThat(started.action).isEqualTo(Intent.ACTION_MAIN)
        assertThat(started.hasCategory(Intent.CATEGORY_LAUNCHER)).isTrue()
        assertThat(started.component?.className).isEqualTo("com.other.alpha.Main")
        assertThat(
            started.flags and Intent.FLAG_ACTIVITY_NEW_TASK,
        ).isEqualTo(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    @Test
    fun openAppDetails_startsDetailsIntentWithPackageUri() {
        val result = repository.openAppDetails("com.other.alpha")
        val started = nextStartedActivity()

        assertThat(result).isTrue()
        assertThat(started.action)
            .isEqualTo(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        assertThat(started.data).isEqualTo(Uri.parse("package:com.other.alpha"))
        assertThat(
            started.flags and Intent.FLAG_ACTIVITY_NEW_TASK,
        ).isEqualTo(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    @Test
    fun requestUninstall_systemAppIsRefusedWithoutAnyIntent() {
        val result = repository.requestUninstall(app("com.other.system", system = true))

        assertThat(result).isFalse()
        assertThat(nextStartedActivity()).isNull()
    }

    @Test
    fun requestUninstall_normalAppStartsSystemDeleteFlow() {
        val result = repository.requestUninstall(app("com.other.normal"))
        val started = nextStartedActivity()

        assertThat(result).isTrue()
        assertThat(started.action).isEqualTo(Intent.ACTION_DELETE)
        assertThat(started.data).isEqualTo(Uri.parse("package:com.other.normal"))
        assertThat(
            started.flags and Intent.FLAG_ACTIVITY_NEW_TASK,
        ).isEqualTo(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    @Test
    fun startActivityFailure_returnsFalseInsteadOfCrashing() {
        // A context whose startActivity always throws exercises the
        // runCatching → false contract of every entry point.
        val throwingContext = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent?) {
                throw ActivityNotFoundException("no handler")
            }
        }
        val failingRepository = PackageManagerAppRepository(throwingContext)

        assertThat(failingRepository.launchApp(app("com.other.alpha"))).isFalse()
        assertThat(failingRepository.openAppDetails("com.other.alpha")).isFalse()
        assertThat(failingRepository.requestUninstall(app("com.other.alpha"))).isFalse()
    }

    // ---- Package-change receiver ----------------------------------------------

    @Test
    fun packageChangeBroadcast_emitsOnPackageChangesFlow() = runTest {
        val emissions = mutableListOf<Unit>()
        val collector = launch {
            repository.packageChanges.collect { emissions.add(it) }
        }
        // Allow callbackFlow to register the receiver before broadcasting.
        delay(100)

        context.sendBroadcast(
            Intent(Intent.ACTION_PACKAGE_ADDED).setData(Uri.parse("package:com.newcomer.app")),
        )
        Robolectric.flushForegroundThreadScheduler()

        withTimeout(5_000) {
            while (emissions.isEmpty()) yield()
        }
        assertThat(emissions).isNotEmpty()
        collector.cancel()
    }

    // ---- Shortcut gating ---------------------------------------------------------

    @Test
    @Config(sdk = [24])
    fun getShortcutsForPackage_belowApi25_returnsEmpty() = runTest {
        val shortcuts = repository.getShortcutsForPackage("com.other.alpha")

        assertThat(shortcuts).isEmpty()
    }

    @Test
    fun getShortcutsForPackage_withoutHostPermission_returnsEmpty() = runTest {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        shadowOf(launcherApps).setHasShortcutHostPermission(false)

        val shortcuts = repository.getShortcutsForPackage("com.other.alpha")

        assertThat(shortcuts).isEmpty()
    }

    @Test
    fun launchShortcut_withoutHostPermission_returnsFalse() {
        val shortcut = LauncherShortcut(
            id = "s1",
            label = "Shortcut",
            packageName = "com.other.alpha",
        )

        assertThat(repository.launchShortcut(shortcut)).isFalse()
    }
}
