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

package com.colordroid.app.gallery

import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

/**
 * DEV-03: bounded in-memory thumbnail cache for gallery tiles.
 *
 * Reuses the launcher's bounded icon-cache pattern: a fixed-capacity
 * [LruCache] keyed by the media URI string. Loading is always moved off the
 * main thread ([Dispatchers.IO]); a failed/absent thumbnail resolves to
 * `null` (SecurityException, revoked grant, missing thumbnail) so the caller
 * renders the filename-text fallback tile instead — never a fabricated
 * image.
 *
 * The framework `ContentResolver.loadThumbnail` call itself stays in
 * [GalleryScreen] (device-API seam); this object owns the cache + fallback
 * logic so both are unit-testable without Robolectric media shadows.
 */
internal object Thumbnails {

    /**
     * Cap: 48 entries of small (256x256-ish) bitmaps — bounded memory,
     * same rationale as the launcher icon cache.
     */
    const val CACHE_SIZE = 48

    private val sharedCache = LruCache<String, ImageBitmap>(CACHE_SIZE)

    /**
     * Returns the cached thumbnail for [key], or decodes it once through
     * [decode] (executed on [Dispatchers.IO]). A decode failure returns
     * `null` and is NOT cached, so a transiently failing decode (e.g. a
     * permission grant racing the first render) retries on the next tile
     * visit.
     */
    suspend fun load(
        key: String,
        cache: LruCache<String, ImageBitmap> = sharedCache,
        decode: suspend (String) -> ImageBitmap?,
    ): ImageBitmap? {
        cache.get(key)?.let { return it }
        val bitmap = try {
            withContext(Dispatchers.IO) { decode(key) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            null
        }
        if (bitmap != null) {
            cache.put(key, bitmap)
        }
        return bitmap
    }
}
