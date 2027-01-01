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

package com.colordroid.app.gallery

import android.Manifest
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * W2A-N1: API 34+ partial photo access. The requested permission list and
 * the grant-resolution branches are pinned here (device-level grant
 * behavior is owner-side verification). The full-grant path is unchanged;
 * the partial "user-selected" grant resolves to a distinct, valid-but-
 * limited state.
 */
class GalleryPermissionsTest {

    private fun grants(vararg pairs: Pair<String, Boolean>) = pairs.toMap()

    // ---- requested list ---------------------------------------------------

    @Test
    fun requestedPermissions_pre33_isLegacyStorage() {
        assertThat(requestedMediaPermissions(24).toList())
            .containsExactly(Manifest.permission.READ_EXTERNAL_STORAGE)
        assertThat(requestedMediaPermissions(32).toList())
            .containsExactly(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    @Test
    fun requestedPermissions_api33_isGranularMedia() {
        assertThat(requestedMediaPermissions(33).toList()).containsExactly(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
        ).inOrder()
    }

    @Test
    fun requestedPermissions_api34Plus_addsPartialAccessPermission() {
        assertThat(requestedMediaPermissions(34).toList()).containsExactly(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        ).inOrder()
        assertThat(requestedMediaPermissions(37).toList())
            .contains(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
    }

    // ---- access resolution ------------------------------------------------

    @Test
    fun fullGrant_resolvesToFullAccess() {
        val access = resolveMediaAccess(
            34,
            grants(
                Manifest.permission.READ_MEDIA_IMAGES to true,
                Manifest.permission.READ_MEDIA_VIDEO to true,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED to false,
            ),
        )

        assertThat(access).isEqualTo(MediaAccess.FULL)
    }

    @Test
    fun partialGrant_resolvesToPartialAccess() {
        // API 34's "Select photos" grant: only the user-selected permission
        // is granted; the granular media permissions are denied.
        val access = resolveMediaAccess(
            34,
            grants(
                Manifest.permission.READ_MEDIA_IMAGES to false,
                Manifest.permission.READ_MEDIA_VIDEO to false,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED to true,
            ),
        )

        assertThat(access).isEqualTo(MediaAccess.PARTIAL)
    }

    @Test
    fun nothingGranted_resolvesToNone() {
        val access = resolveMediaAccess(
            34,
            grants(
                Manifest.permission.READ_MEDIA_IMAGES to false,
                Manifest.permission.READ_MEDIA_VIDEO to false,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED to false,
            ),
        )

        assertThat(access).isEqualTo(MediaAccess.NONE)
    }

    @Test
    fun partialPermissionOnApi33_isNotPartial() {
        // The user-selected permission only exists from API 34; on 33 the
        // partial grant cannot be the resolution.
        val access = resolveMediaAccess(
            33,
            grants(
                Manifest.permission.READ_MEDIA_IMAGES to false,
                Manifest.permission.READ_MEDIA_VIDEO to false,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED to true,
            ),
        )

        assertThat(access).isEqualTo(MediaAccess.NONE)
    }

    @Test
    fun legacyGrantOnPre33_resolvesToFull() {
        val access = resolveMediaAccess(
            28,
            grants(Manifest.permission.READ_EXTERNAL_STORAGE to true),
        )

        assertThat(access).isEqualTo(MediaAccess.FULL)
    }

    @Test
    fun legacyDenialOnPre33_resolvesToNone() {
        val access = resolveMediaAccess(
            28,
            grants(Manifest.permission.READ_EXTERNAL_STORAGE to false),
        )

        assertThat(access).isEqualTo(MediaAccess.NONE)
    }
}
