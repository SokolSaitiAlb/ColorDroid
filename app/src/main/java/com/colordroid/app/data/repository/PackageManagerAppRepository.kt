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

package com.colordroid.app.data.repository

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.colordroid.app.launcher.LauncherApp
import com.colordroid.app.launcher.asLauncherImageBitmap
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

/**
 * PackageManager-backed [AppRepository] implementation (Phase 2).
 *
 * Queries launchable activities through the MAIN/LAUNCHER intent filter,
 * decodes icons off the main thread, registers a non-exported
 * package-change receiver, and launches apps through explicit component
 * intents. All Android integration stays in this data-layer class.
 */
class PackageManagerAppRepository(
    private val context: Context,
) : AppRepository {

    private val packageManager: PackageManager = context.packageManager

    private val packageChangeFlow = callbackFlow {
        val packageChangeReceiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                trySend(Unit)
            }
        }
        val filter = IntentFilter()
        filter.addAction(Intent.ACTION_PACKAGE_ADDED)
        filter.addAction(Intent.ACTION_PACKAGE_REMOVED)
        filter.addAction(Intent.ACTION_PACKAGE_CHANGED)
        filter.addAction(Intent.ACTION_PACKAGE_REPLACED)
        filter.addDataScheme("package")
        val appContext = context.applicationContext
        ContextCompat.registerReceiver(
            appContext,
            packageChangeReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        awaitClose { appContext.unregisterReceiver(packageChangeReceiver) }
    }

    override val packageChanges: Flow<Unit> = packageChangeFlow

    override suspend fun loadAllApps(): List<LauncherApp> = withContext(Dispatchers.IO) {
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos: List<ResolveInfo> = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(
                    mainIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(mainIntent, 0)
            }
        } catch (_: Exception) {
            emptyList() // transient query failure is not cached
        }

        val selfPackageName = context.packageName
        resolveInfos
            .asSequence()
            .filter { it.activityInfo != null }
            .mapNotNull { info ->
                val packageName = info.activityInfo.packageName
                if (packageName == selfPackageName) return@mapNotNull null
                LauncherApp(
                    id = "$packageName/${info.activityInfo.name}",
                    label = try {
                        info.loadLabel(packageManager)?.toString() ?: packageName
                    } catch (_: Exception) {
                        packageName
                    },
                    packageName = packageName,
                    activityName = info.activityInfo.name ?: "",
                    icon = runCatching {
                        info.loadIcon(packageManager).asLauncherImageBitmap(ICON_DECODE_SIZE)
                    }.getOrNull(),
                    category = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        // ApplicationInfo.category exists only on API 26+;
                        // below O the field is absent (lint NewApi) and the
                        // platform reports no category — map to null.
                        info.activityInfo.applicationInfo?.category?.let { category ->
                            mapCategory(category)
                        }
                    } else {
                        null
                    },
                    isSystemApp = info.activityInfo.applicationInfo?.flags
                        ?.and(android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0,
                    isInstalledApp = true,
                )
            }
            .distinctBy { it.packageName }
            .sortedWith(
                compareBy(
                    { it.label.lowercase() },
                    { it.packageName },
                ),
            )
            .toList()
    }

    override suspend fun findApp(packageName: String): LauncherApp? =
        loadAllApps().find { it.packageName == packageName }

    override fun launchApp(app: LauncherApp): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(app.packageName, app.activityName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    override fun openAppDetails(packageName: String): Boolean = runCatching {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.parse("package:$packageName"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    override fun requestUninstall(app: LauncherApp): Boolean {
        if (app.isSystemApp) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_DELETE)
                .setData(Uri.parse("package:${app.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    override suspend fun getShortcutsForPackage(packageName: String): List<LauncherShortcut> =
        withContext(Dispatchers.IO) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return@withContext emptyList()
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE)
                as? LauncherApps ?: return@withContext emptyList()
            if (!launcherApps.hasShortcutHostPermission()) return@withContext emptyList()
            runCatching {
                val query = LauncherApps.ShortcutQuery()
                    .setPackage(packageName)
                    .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST)
                launcherApps.getShortcuts(query, Process.myUserHandle())
                    .orEmpty()
                    .map { shortcut ->
                        LauncherShortcut(
                            id = shortcut.id,
                            label = shortcut.shortLabel?.toString() ?: shortcut.id,
                            packageName = packageName,
                        )
                    }
            }.getOrDefault(emptyList())
        }

    override fun launchShortcut(shortcut: LauncherShortcut): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE)
            as? LauncherApps ?: return false
        if (!launcherApps.hasShortcutHostPermission()) return false
        return runCatching {
            launcherApps.startShortcut(
                shortcut.packageName,
                shortcut.id,
                null,
                null,
                Process.myUserHandle(),
            )
            true
        }.getOrDefault(false)
    }

    private fun IntentFilter() = android.content.IntentFilter()

    private fun mapCategory(category: Int): String? = when (category) {
        // ApplicationInfo.category is 0 (CATEGORY_UNDEFINED) below API 26,
        // so a null mapping there is acceptable and expected.
        // N-2: the mapping set matches what android-37.0's
        // android.jar exposes. CATEGORY_FINANCE, CATEGORY_HEALTH,
        // CATEGORY_PERSONALIZATION, CATEGORY_EDUCATION and
        // CATEGORY_AUDIO_VISUAL do not exist in this compileSdk stub
        // (javap) so they cannot be referenced without breaking the build.
        // W3B-N6: CATEGORY_UNDEFINED and CATEGORY_GAME share the value 0 in
        // the platform, so a GAME branch would bucket every uncategorized
        // app as a game. Deliberate product decision: value 0 maps to null
        // (uncategorized); the platform itself cannot distinguish them.
        android.content.pm.ApplicationInfo.CATEGORY_AUDIO -> "AUDIO"
        android.content.pm.ApplicationInfo.CATEGORY_IMAGE -> "IMAGE"
        android.content.pm.ApplicationInfo.CATEGORY_SOCIAL -> "SOCIAL"
        android.content.pm.ApplicationInfo.CATEGORY_VIDEO -> "VIDEO"
        android.content.pm.ApplicationInfo.CATEGORY_PRODUCTIVITY -> "PRODUCTIVITY"
        android.content.pm.ApplicationInfo.CATEGORY_NEWS -> "NEWS"
        android.content.pm.ApplicationInfo.CATEGORY_MAPS -> "MAPS"
        android.content.pm.ApplicationInfo.CATEGORY_ACCESSIBILITY -> "ACCESSIBILITY"
        else -> null
    }

    private companion object {
        /** Icon decode size in dp for launcher icons. */
        const val ICON_DECODE_SIZE = 64
    }
}
