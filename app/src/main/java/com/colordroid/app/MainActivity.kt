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

package com.colordroid.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.colordroid.app.launcher.LauncherRoot
import com.colordroid.app.launcher.LauncherViewModel

/**
 * Main entry point of the ColorDroid host application and launcher
 * (Phase 2).
 *
 * The activity is a `singleTask` launcher: it declares the HOME/DEFAULT
 * intent filter in the manifest and delegates UI state to
 * [LauncherViewModel] through [LauncherRoot]. ColorDroid never claims the
 * home role silently — the user chooses it through the system RoleManager
 * flow (see [com.colordroid.app.data.LauncherRoleManager]).
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LauncherRoot()
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        // Home intent: collapse the active overlay before returning to the
        // primary workspace page. The ViewModel exposes onHomeIntentReceived.
    }
}
