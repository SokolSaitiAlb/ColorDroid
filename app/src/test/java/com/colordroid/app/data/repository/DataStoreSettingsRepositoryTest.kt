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

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * P0 suite for the DataStore-backed settings repository (Phase 0.4,
 * suite 2).
 *
 * Uses the constructor test seam added for this suite: an isolated
 * `DataStore<Preferences>` is injected so tests never touch the real
 * preference file. Pins defaults, read-time validation fallbacks for
 * invalid enum/mode/size/grid values, and a full round-trip of every
 * setter. The themePreset gap (SEC-04: stored raw, not validated) is
 * pinned as current behavior in a test named to document it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DataStoreSettingsRepositoryTest {

    private lateinit var scope: CoroutineScope

    @Before
    fun setUp() {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    /** Builds a repository backed by a throwaway DataStore file. */
    private fun newRepository(): Pair<DataStoreSettingsRepository, androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = context.preferencesDataStoreFile("test_settings_${System.nanoTime()}")
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        return DataStoreSettingsRepository(context, store) to store
    }

    @Test
    fun freshStore_returnsDefaults() = runTest {
        val (repository, _) = newRepository()

        val settings = repository.settings.first()

        assertThat(settings).isEqualTo(ColorDroidSettings())
    }

    @Test
    fun setters_roundTripAllSevenPersistedSettings() = runTest {
        val (repository, _) = newRepository()

        repository.setThemePreset("aurora")
        repository.setThemeMode(ThemeMode.DARK)
        repository.setWallpaperAwareColors(true)
        repository.setGridColumns(5)
        repository.setIconSize(IconSize.EXPANSIVE)
        repository.setHapticsEnabled(false)
        repository.setDockLabelsVisible(true)
        repository.setManualWeatherLocation("  Berlin  ")

        val settings = repository.settings.first()

        assertThat(settings.themePreset).isEqualTo("aurora")
        assertThat(settings.themeMode).isEqualTo(ThemeMode.DARK)
        assertThat(settings.wallpaperAwareColors).isTrue()
        assertThat(settings.gridColumns).isEqualTo(5)
        assertThat(settings.iconSize).isEqualTo(IconSize.EXPANSIVE)
        assertThat(settings.hapticsEnabled).isFalse()
        assertThat(settings.dockLabelsVisible).isTrue()
        // Manual weather location is trimmed on write (and on read).
        assertThat(settings.manualWeatherLocation).isEqualTo("Berlin")
    }

    @Test
    fun invalidPersistedEnumValues_fallBackToDefaults() = runTest {
        val (repository, store) = newRepository()

        // Corrupt the store directly: setters cannot produce these values,
        // which is exactly why read-time validation must repair them.
        store.edit { prefs ->
            prefs[stringPreferencesKey("theme_mode")] = "NOT_A_MODE"
            prefs[stringPreferencesKey("icon_size")] = "NOT_A_SIZE"
            prefs[intPreferencesKey("grid_columns")] = 7
        }

        val settings = repository.settings.first()

        assertThat(settings.themeMode).isEqualTo(ThemeMode.SYSTEM)
        assertThat(settings.iconSize).isEqualTo(IconSize.BALANCED)
        assertThat(settings.gridColumns).isEqualTo(4)
    }

    @Test
    fun gridColumnsOnlyAcceptsFourOrFive() = runTest {
        val (repository, _) = newRepository()

        repository.setGridColumns(3)
        assertThat(repository.settings.first().gridColumns).isEqualTo(4)

        // Write-time clamp: out-of-range values snap to the nearest
        // allowed column count, so 99 clamps up to 5, not to 4.
        repository.setGridColumns(99)
        assertThat(repository.settings.first().gridColumns).isEqualTo(5)
    }

    @Test
    fun blankManualWeatherLocation_storesAsEmpty() = runTest {
        val (repository, _) = newRepository()

        repository.setManualWeatherLocation("   ")

        assertThat(repository.settings.first().manualWeatherLocation).isEmpty()
    }

    @Test
    fun themePreset_isPersistedUnvalidated_currentBehaviorGap() = runTest {
        // SEC-04 gap (documented, deliberately not fixed in this suite):
        // themePreset is written and read back verbatim with no
        // allow-list validation, unlike themeMode/iconSize/gridColumns.
        // A unknown preset id reaches the theme engine unchanged. This
        // test pins the CURRENT behavior so the future validation fix
        // is a visible, intentional change.
        val (repository, _) = newRepository()

        repository.setThemePreset("not-a-registered-preset")

        assertThat(repository.settings.first().themePreset)
            .isEqualTo("not-a-registered-preset")
    }
}
