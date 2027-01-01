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

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.colordroid.app.data.repository.ColorDroidSettings
import com.colordroid.app.testing.FakeAppRepository
import com.colordroid.app.testing.FakeSettingsRepository
import com.colordroid.app.testing.FakeWorkspaceRepository
import com.colordroid.app.testing.testApp
import com.colordroid.designsystem.theme.ColorDroidTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * P2 Compose UI baseline for the launcher home screen (Phase 0.4,
 * suite 10).
 *
 * Renders [HomeScreen] with a hand-built [LauncherUiState] against a real
 * [LauncherViewModel] wired to fakes, through the ColorDroid theme
 * (dynamic color off so the token scheme is deterministic under
 * Robolectric). Asserts the baseline contract: the home grid renders app
 * labels for the active page only, dock items render, and the
 * search/settings affordances are present with button semantics.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HomeScreenComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun buildFixture(): LauncherViewModel {
        val appRepository = FakeAppRepository().apply {
            apps = listOf(
                testApp("alpha", label = "Alpha"),
                testApp("beta", label = "Beta"),
                testApp("camera", label = "Camera"),
                testApp("dialer", label = "Dialer"),
                testApp("messages", label = "Messages"),
            )
        }
        val workspaceRepository = FakeWorkspaceRepository()
        val settingsRepository = FakeSettingsRepository()
        return LauncherViewModel(
            appRepository = appRepository,
            workspaceRepository = workspaceRepository,
            settingsRepository = settingsRepository,
        )
    }

    /** Grid items live on the two pages; the dock holds distinct apps. */
    private fun uiState() = LauncherUiState(
        pages = listOf(
            WorkspacePage(id = "page-0", pageIndex = 0),
            WorkspacePage(id = "page-1", pageIndex = 1),
        ),
        items = listOf(
            item("home-alpha", "page-0", "pkg.alpha"),
            item("home-beta", "page-0", "pkg.beta"),
            item("home-camera", "page-1", "pkg.camera"),
            item("dock-dialer", "page-0", "pkg.dialer", isDock = true),
            item("dock-messages", "page-0", "pkg.messages", isDock = true),
        ),
        folders = emptyList(),
        currentPageIndex = 0,
        apps = listOf(
            testApp("alpha", label = "Alpha"),
            testApp("beta", label = "Beta"),
            testApp("camera", label = "Camera"),
            testApp("dialer", label = "Dialer"),
            testApp("messages", label = "Messages"),
        ),
        filteredApps = listOf(
            testApp("alpha", label = "Alpha"),
            testApp("beta", label = "Beta"),
            testApp("camera", label = "Camera"),
            testApp("dialer", label = "Dialer"),
            testApp("messages", label = "Messages"),
        ),
        settings = ColorDroidSettings(),
    )

    private fun item(
        id: String,
        pageId: String,
        packageName: String,
        isDock: Boolean = false,
    ) = WorkspaceItem(
        id = id,
        type = WorkspaceItemType.APP,
        pageId = pageId,
        cellX = 0,
        cellY = 0,
        spanX = 1,
        spanY = 1,
        position = 0,
        isDock = isDock,
        packageName = packageName,
        folderId = null,
    )

    private fun setContent() {
        val viewModel = buildFixture()
        composeRule.setContent {
            ColorDroidTheme(dynamicColor = false) {
                HomeScreen(
                    state = uiState(),
                    viewModel = viewModel,
                    onOpenDrawer = {},
                    onOpenSearch = {},
                    onOpenSettings = {},
                    onOpenFolder = {},
                )
            }
        }
    }

    @Test
    fun homeGrid_rendersAppLabelsOfTheActivePage() {
        setContent()

        composeRule.onNodeWithText("Alpha").assertIsDisplayed()
        composeRule.onNodeWithText("Beta").assertIsDisplayed()
    }

    @Test
    fun homeGrid_doesNotRenderOtherPagesLabelsOnPageZero() {
        setContent()

        // Camera lives on page-1; the baseline pager shows only page 0.
        composeRule.onAllNodesWithText("Camera")
            .assertCountEquals(0)
    }

    @Test
    fun dock_rendersItsItems_andIsDisplayed() {
        setContent()

        // W3B-N1 fixed (coordinator): HomeGrid's HorizontalPager now carries
        // Modifier.weight(1f), so the dock composes inside the viewport.
        // assertIsDisplayed permanently guards the layout fix — if the pager
        // ever reverts to an unweighted fillMaxSize, this test fails again.
        composeRule.onNodeWithText("Dialer").assertIsDisplayed()
        composeRule.onNodeWithText("Messages").assertIsDisplayed()
    }

    @Test
    fun topBar_searchAndSettingsAffordancesArePresent() {
        setContent()

        composeRule.onNodeWithContentDescription("Search").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Settings").assertIsDisplayed()
    }

    @Test
    fun appIcons_exposeOpenSemantics() {
        setContent()

        composeRule.onNodeWithContentDescription("Open Alpha").assertExists()
        composeRule.onNodeWithContentDescription("Open Dialer").assertExists()
    }
}
