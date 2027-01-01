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

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * DEV-03: gallery thumbnails — cache + fallback logic.
 *
 * The framework `ContentResolver.loadThumbnail` call itself needs real media
 * provider infrastructure (no Robolectric shadow for it), so the production
 * decode seam is device-verified; this suite pins everything around it: the
 * bounded LruCache behavior, the single decode per URI, the null fallback on
 * failure (SecurityException / missing thumbnail), and that failures are not
 * cached.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ThumbnailsTest {

    private fun bitmap(seed: Int): ImageBitmap =
        Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888).apply {
            setPixel(0, 0, seed)
        }.asImageBitmap()

    @Test
    fun load_cachesTheDecodeResult_perKey() = runTest {
        val cache = LruCache<String, ImageBitmap>(Thumbnails.CACHE_SIZE)
        var decodes = 0
        val decoded = bitmap(1)

        val first = Thumbnails.load("content://media/a") {
            decodes++; decoded
        }
        val second = Thumbnails.load("content://media/a") {
            decodes++; decoded
        }

        assertThat(first).isSameInstanceAs(decoded)
        assertThat(second).isSameInstanceAs(first)
        assertThat(decodes).isEqualTo(1)
    }

    @Test
    fun load_decodeFailure_returnsNull_fallbackTile() = runTest {
        val cache = LruCache<String, ImageBitmap>(Thumbnails.CACHE_SIZE)

        val result = Thumbnails.load("content://media/missing") {
            throw SecurityException("no access")
        }

        assertThat(result).isNull()
    }

    @Test
    fun load_failureIsNotCached_andRetriesOnNextVisit() = runTest {
        val cache = LruCache<String, ImageBitmap>(Thumbnails.CACHE_SIZE)
        var attempts = 0
        val recovered = bitmap(2)

        Thumbnails.load("content://media/flaky") {
            attempts++
            if (attempts == 1) throw IllegalStateException("transient") else recovered
        }
        val second = Thumbnails.load("content://media/flaky") {
            attempts++; recovered
        }

        assertThat(attempts).isEqualTo(2)
        assertThat(second).isSameInstanceAs(recovered)
    }

    @Test
    fun load_isBoundedByTheCacheCapacity() = runTest {
        // DEV-03 memory contract: same pattern as the launcher icon cache —
        // a fixed-capacity LruCache, evicting the least-recently-used entry.
        val cache = LruCache<String, ImageBitmap>(2)
        val decoded = mutableListOf<ImageBitmap>()
        suspend fun load(key: String): ImageBitmap? {
            val result = bitmap(key.hashCode())
            decoded.add(result)
            return result
        }

        Thumbnails.load("a", cache) { load("a") }
        Thumbnails.load("b", cache) { load("b") }
        Thumbnails.load("c", cache) { load("c") } // evicts "a"

        var redecoded = 0
        Thumbnails.load("a", cache) { redecoded++; load("a") }
        var cachedHit = 0
        Thumbnails.load("c", cache) { cachedHit++; load("c") }

        assertThat(redecoded).isEqualTo(1) // "a" was evicted
        assertThat(cachedHit).isEqualTo(0) // "c" is still cached
    }

    @Test
    fun load_distinctKeys_decodeIndependently() = runTest {
        val cache = LruCache<String, ImageBitmap>(Thumbnails.CACHE_SIZE)
        val first = bitmap(3)
        val second = bitmap(4)
        val results = listOf(
            Thumbnails.load("content://media/x") { first },
            Thumbnails.load("content://media/y") { second },
        )

        assertThat(results).containsExactly(first, second).inOrder()
    }
}
