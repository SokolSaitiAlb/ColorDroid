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

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.colordroid.app.data.LauncherRoleManager
import com.colordroid.app.launcher.LauncherDependencies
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

    /**
     * Real factory (ARCH-03): the ViewModel is built once per Activity
     * through [LauncherDependencies]; the launcher database is a cached
     * application-scope singleton so Activity recreation never rebuilds
     * Room.
     */
    private val viewModel: LauncherViewModel by viewModels {
        viewModelFactory {
            initializer {
                val context = this[ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY]
                    ?: error("APPLICATION_KEY missing from CreationExtras")
                LauncherDependencies.buildViewModel(
                    LauncherDependencies.database(context),
                    context,
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LauncherRoot(viewModel = viewModel)

            // ARCH-12: request the home role through the system flow on
            // first composition. A decline never re-prompts on every
            // recomposition — the asked-flag latches for this Activity
            // instance, and a granted role satisfies isRoleHeld afterwards.
            var roleAsked by remember { mutableStateOf(false) }
            val roleLauncher = rememberLauncherForActivityResult(
                contract = LauncherRoleManager.RequestHomeRole,
            ) { _ ->
                roleAsked = true
            }
            LaunchedEffect(Unit) {
                if (!roleAsked &&
                    !LauncherRoleManager.isRoleHeld(this@MainActivity) &&
                    LauncherRoleManager.isRoleAvailable(this@MainActivity)
                ) {
                    roleAsked = true
                    roleLauncher.launch(this@MainActivity)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Home intent: collapse the active overlay before returning to the
        // primary workspace page (ARCH-08) and clear any stale search
        // query (ARCH-10 remainder).
        viewModel.onHomeIntentReceived()
    }
}
