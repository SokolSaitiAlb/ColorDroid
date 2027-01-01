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

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.colordroid.app.data.repository.ColorDroidSettings
import com.colordroid.app.testing.FakeAppRepository
import com.colordroid.app.testing.FakeSettingsRepository
import com.colordroid.app.testing.FakeWorkspaceRepository
import com.colordroid.app.testing.testApp
import com.colordroid.designsystem.theme.ColorDroidTheme
import com.google.common.truth.Truth.assertThat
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
    private fun uiState(extraDockApp: LauncherApp? = null): LauncherUiState {
        val extraApps = if (extraDockApp != null) listOf(extraDockApp) else emptyList()
        val extraItems = if (extraDockApp != null) {
            listOf(item("dock-${extraDockApp.id}", "page-0", extraDockApp.packageName, isDock = true))
        } else {
            emptyList()
        }
        return LauncherUiState(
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
            ) + extraItems,
            folders = emptyList(),
            currentPageIndex = 0,
            apps = listOf(
                testApp("alpha", label = "Alpha"),
                testApp("beta", label = "Beta"),
                testApp("camera", label = "Camera"),
                testApp("dialer", label = "Dialer"),
                testApp("messages", label = "Messages"),
            ) + extraApps,
            filteredApps = listOf(
                testApp("alpha", label = "Alpha"),
                testApp("beta", label = "Beta"),
                testApp("camera", label = "Camera"),
                testApp("dialer", label = "Dialer"),
                testApp("messages", label = "Messages"),
            ) + extraApps,
            settings = ColorDroidSettings(),
        )
    }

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

    private fun setContent(
        onOpenDrawer: () -> Unit = {},
        extraDockApp: LauncherApp? = null,
        fontScale: Float = 1f,
    ) {
        val viewModel = buildFixture()
        composeRule.setContent {
            ColorDroidTheme(dynamicColor = false) {
                // fontScale > 1f simulates the device's 200% font-size
                // setting through the same Density pipeline (DEV-06).
                val current = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(
                        density = current.density,
                        fontScale = fontScale,
                    ),
                ) {
                    HomeScreen(
                        state = uiState(extraDockApp),
                        viewModel = viewModel,
                        onOpenDrawer = onOpenDrawer,
                        onOpenSearch = {},
                        onOpenSettings = {},
                        onOpenFolder = {},
                    )
                }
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

    // ---- DEV-05: drawer reachable without the swipe gesture ----------------

    @Test
    fun homeScreen_exposesOpenDrawerCustomAccessibilityAction() {
        var drawerRequested = false
        setContent(onOpenDrawer = { drawerRequested = true })

        // The raw pointerInput gesture is invisible to TalkBack; the
        // home-screen root node must carry an explicit "Open app drawer"
        // action somewhere in the tree TalkBack can reach.
        val root = composeRule.onRoot().fetchSemanticsNode()
        val openDrawer = findCustomAction(root, "Open app drawer")
        assertThat(openDrawer).isNotNull()

        // Invoking the exposed action wires straight through to the
        // drawer-opening callback.
        assertThat(openDrawer!!.action()).isTrue()
        assertThat(drawerRequested).isTrue()
    }

    /** Depth-first search of the semantics tree for a custom action. */
    private fun findCustomAction(
        node: androidx.compose.ui.semantics.SemanticsNode,
        label: String,
    ): CustomAccessibilityAction? {
        val local = node.config.getOrNull(SemanticsActions.CustomActions)
            ?.singleOrNull { it.label == label }
        if (local != null) return local
        for (child in node.children) {
            findCustomAction(child, label)?.let { return it }
        }
        return null
    }

    // ---- DEV-06: dock labels stay one line at 200% font scale --------------

    @Test
    fun dock_labelsStaySingleLineAt200PercentFontScale() {
        // Regression guard for the device finding: at 200% font scale the
        // dock label degraded into one character per line. The fix constrains
        // the label to the 56dp icon width with maxLines = 1 + ellipsis, so a
        // long label must render at exactly the same (single-line) height as
        // a short one at the same scale.
        val longLabel = "Extremely Long Application Label Name"
        setContent(
            extraDockApp = testApp("longlabel", label = longLabel),
            fontScale = 2f,
        )

        val longLabelNode = composeRule.onNodeWithText(longLabel).fetchSemanticsNode()
        val shortLabelNode = composeRule.onNodeWithText("Dialer").fetchSemanticsNode()

        assertThat(longLabelNode.boundsInRoot.height)
            .isEqualTo(shortLabelNode.boundsInRoot.height)
    }
}
