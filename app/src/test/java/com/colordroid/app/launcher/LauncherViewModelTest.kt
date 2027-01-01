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

package com.colordroid.app.launcher

import com.colordroid.app.data.repository.ColorDroidSettings
import com.colordroid.app.testing.FakeAppRepository
import com.colordroid.app.testing.FakeSettingsRepository
import com.colordroid.app.testing.FakeWorkspaceRepository
import com.colordroid.app.testing.testApp
import com.google.common.truth.Truth.assertThat
import app.cash.turbine.test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * P0 suite for the launcher ViewModel (Phase 0.4, suite 3).
 *
 * Uses fakes only — no Android framework, no Robolectric. Asserts the
 * ARCH-09 contract (initial emission arrives without any package
 * broadcast; search query is a real flow source so filteredApps is never
 * stale), the mutually exclusive overlay state machine, ARCH-08/10 home
 * intent behavior, page coercion and the settings round-trip.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModelTest {

    /** Swaps the main dispatcher for an eager test dispatcher. */
    class MainDispatcherRule :
        TestWatcher() {
        private val dispatcher = UnconfinedTestDispatcher()

        override fun starting(description: Description) {
            Dispatchers.setMain(dispatcher)
        }

        override fun finished(description: Description) {
            Dispatchers.resetMain()
        }
    }

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class Fixture {
        val appRepository = FakeAppRepository().apply {
            apps = listOf(
                testApp("alpha", label = "Alpha"),
                testApp("beta", label = "Beta"),
                testApp("camera", label = "Camera"),
            )
        }
        val workspaceRepository = FakeWorkspaceRepository()
        val settingsRepository = FakeSettingsRepository()
        val viewModel = LauncherViewModel(
            appRepository = appRepository,
            workspaceRepository = workspaceRepository,
            settingsRepository = settingsRepository,
        )
    }

    private fun createFixture(): Fixture = Fixture()

    // ---- ARCH-09: initial emission without a package broadcast --------------

    @Test
    fun uiState_arrivesWithoutAnyPackageBroadcast() = runTest {
        val fixture = createFixture()

        fixture.viewModel.uiState.test {
            // The stateIn placeholder is empty; the first real state is
            // built from the initial app load and must not wait for a
            // package broadcast that never happens.
            var state = awaitItem()
            while (state.apps.isEmpty()) {
                state = awaitItem()
            }
            assertThat(state.apps).hasSize(3)
            assertThat(state.filteredApps).hasSize(3)

            // No broadcast was ever emitted, and the bootstrap ran once
            // with the loaded app list.
            assertThat(fixture.workspaceRepository.initializeCallCount).isEqualTo(1)
            assertThat(fixture.workspaceRepository.lastInitializedApps).hasSize(3)
        }
    }

    // ---- Overlay state machine ----------------------------------------------

    @Test
    fun overlays_areMutuallyExclusive_openingOneReplacesAnother() = runTest {
        val fixture = createFixture()
        val vm = fixture.viewModel

        vm.openOverlay(LauncherViewModel.LauncherOverlay.Search)
        assertThat(vm.overlay.value).isEqualTo(LauncherViewModel.LauncherOverlay.Search)

        vm.openOverlay(LauncherViewModel.LauncherOverlay.Settings)
        assertThat(vm.overlay.value).isEqualTo(LauncherViewModel.LauncherOverlay.Settings)

        vm.openOverlay(LauncherViewModel.LauncherOverlay.Folder("f1"))
        assertThat(vm.overlay.value)
            .isEqualTo(LauncherViewModel.LauncherOverlay.Folder("f1"))

        vm.closeOverlay()
        assertThat(vm.overlay.value).isEqualTo(LauncherViewModel.LauncherOverlay.None)
    }

    @Test
    fun openAndCloseOverlay_resetSearchQuery() = runTest {
        val fixture = createFixture()
        val vm = fixture.viewModel

        vm.setSearchQuery("stale")
        vm.openOverlay(LauncherViewModel.LauncherOverlay.Search)
        assertThat(vm.searchQuery.value).isEmpty()

        vm.setSearchQuery("stale-again")
        vm.closeOverlay()
        assertThat(vm.searchQuery.value).isEmpty()
        assertThat(vm.overlay.value).isEqualTo(LauncherViewModel.LauncherOverlay.None)
    }

    // ---- ARCH-08/10: home intent ---------------------------------------------

    @Test
    fun onHomeIntent_collapsesOverlay_resetsQueryAndPage() = runTest {
        val fixture = createFixture()
        val vm = fixture.viewModel

        vm.openOverlay(LauncherViewModel.LauncherOverlay.Search)
        vm.setSearchQuery("cam")
        vm.setPage(2)

        vm.onHomeIntentReceived()

        assertThat(vm.overlay.value).isEqualTo(LauncherViewModel.LauncherOverlay.None)
        assertThat(vm.searchQuery.value).isEmpty()
        assertThat(vm.currentPageIndex.value).isEqualTo(0)
    }

    @Test
    fun onHomeIntent_withoutOverlay_returnsToPageZero() = runTest {
        val fixture = createFixture()
        val vm = fixture.viewModel

        vm.setPage(3)
        vm.onHomeIntentReceived()

        assertThat(vm.overlay.value).isEqualTo(LauncherViewModel.LauncherOverlay.None)
        assertThat(vm.currentPageIndex.value).isEqualTo(0)
    }

    // ---- ARCH-09/TEST-04: live filtering --------------------------------------

    @Test
    fun setSearchQuery_updatesFilteredApps_withoutTouchingTheAppList() = runTest {
        val fixture = createFixture()
        val vm = fixture.viewModel

        vm.uiState.test {
            var state = awaitItem()
            while (state.apps.isEmpty()) {
                state = awaitItem()
            }
            val appsBefore = state.apps

            vm.setSearchQuery("al")

            // Wait for the recomputed state driven by the search query.
            state = awaitItem()
            while (state.filteredApps == appsBefore) {
                state = awaitItem()
            }
            assertThat(state.filteredApps.map { it.label }).containsExactly("Alpha")
            // The full app list is untouched: only filteredApps changed.
            assertThat(state.apps).isEqualTo(appsBefore)
            assertThat(vm.overlay.value).isEqualTo(LauncherViewModel.LauncherOverlay.None)
        }
    }

    @Test
    fun setSearchQuery_blankQuery_restoresAllApps() = runTest {
        val fixture = createFixture()
        val vm = fixture.viewModel

        vm.uiState.test {
            var state = awaitItem()
            while (state.apps.isEmpty()) {
                state = awaitItem()
            }
            vm.setSearchQuery("cam")
            state = awaitItem()
            while (state.filteredApps.size != 1) {
                state = awaitItem()
            }
            vm.setSearchQuery("")
            state = awaitItem()
            while (state.filteredApps.size != 3) {
                state = awaitItem()
            }
            assertThat(state.filteredApps).hasSize(3)
        }
    }

    // ---- Page coercion --------------------------------------------------------

    @Test
    fun setPage_negativeIndexIsCoercedToZero() = runTest {
        val fixture = createFixture()

        fixture.viewModel.setPage(-3)

        assertThat(fixture.viewModel.currentPageIndex.value).isEqualTo(0)
    }

    @Test
    fun setPage_validIndexIsKept() = runTest {
        val fixture = createFixture()

        fixture.viewModel.setPage(2)

        assertThat(fixture.viewModel.currentPageIndex.value).isEqualTo(2)
    }

    // ---- Folder overlay ---------------------------------------------------------

    @Test
    fun deleteFolder_closesItsOverlay() = runTest {
        val fixture = createFixture()
        val vm = fixture.viewModel

        vm.openOverlay(LauncherViewModel.LauncherOverlay.Folder("f1"))
        assertThat(vm.overlay.value).isEqualTo(LauncherViewModel.LauncherOverlay.Folder("f1"))

        vm.deleteFolder("f1")

        assertThat(vm.overlay.value).isEqualTo(LauncherViewModel.LauncherOverlay.None)
    }

    @Test
    fun deleteFolder_otherOverlayStaysOpen() = runTest {
        val fixture = createFixture()
        val vm = fixture.viewModel

        vm.openOverlay(LauncherViewModel.LauncherOverlay.Search)
        vm.deleteFolder("f1")

        assertThat(vm.overlay.value).isEqualTo(LauncherViewModel.LauncherOverlay.Search)
    }

    // ---- Settings round-trip ------------------------------------------------------

    @Test
    fun hapticsSetting_roundTripsThroughUiState() = runTest {
        val fixture = createFixture()
        val vm = fixture.viewModel

        vm.uiState.test {
            var state = awaitItem()
            while (state.apps.isEmpty()) {
                state = awaitItem()
            }
            assertThat(state.settings.hapticsEnabled).isTrue()

            vm.setHapticsEnabled(false)
            state = awaitItem()
            while (state.settings.hapticsEnabled) {
                state = awaitItem()
            }
            assertThat(state.settings.hapticsEnabled).isFalse()

            vm.setHapticsEnabled(true)
            state = awaitItem()
            while (!state.settings.hapticsEnabled) {
                state = awaitItem()
            }
            assertThat(state.settings.hapticsEnabled).isTrue()
        }
    }

    @Test
    fun gridColumnsSetting_reachesUiState() = runTest {
        val fixture = createFixture()
        val vm = fixture.viewModel

        vm.uiState.test {
            var state = awaitItem()
            while (state.apps.isEmpty()) {
                state = awaitItem()
            }
            assertThat(state.settings.gridColumns).isEqualTo(4)

            vm.setGridColumns(5)
            state = awaitItem()
            while (state.settings.gridColumns != 5) {
                state = awaitItem()
            }
            assertThat(state.settings.gridColumns).isEqualTo(5)
        }
    }

    @Test
    fun defaultSettingsSnapshot_inUiStateMatchesContractDefaults() = runTest {
        val fixture = createFixture()

        fixture.viewModel.uiState.test {
            var state = awaitItem()
            while (state.apps.isEmpty()) {
                state = awaitItem()
            }
            assertThat(state.settings).isEqualTo(ColorDroidSettings())
        }
    }
}
