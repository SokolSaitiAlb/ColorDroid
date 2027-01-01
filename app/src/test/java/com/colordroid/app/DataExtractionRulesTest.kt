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

package com.colordroid.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

/**
 * SEC-06: the manifest wires @xml/data_extraction_rules so the API 31+
 * extraction rules keep app data EXCLUDED from cloud backups and
 * device-to-device transfers (matching the allowBackup=false posture).
 * This suite parses the AAPT-compiled resource and pins the contract.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DataExtractionRulesTest {

    private fun parseRules(): Triple<List<String>, Map<String, Int>, List<String>> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val parser = context.resources.getXml(R.xml.data_extraction_rules)
        val sections = mutableListOf<String>()
        val excludesPerSection = mutableMapOf<String, Int>()
        val includes = mutableListOf<String>()
        var section: String? = null
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType != XmlPullParser.START_TAG) continue
            when (parser.name) {
                "cloud-backup", "device-transfer" -> {
                    section = parser.name
                    sections.add(parser.name)
                }
                "exclude" -> {
                    val current = section
                    assertThat(current).isNotNull()
                    assertThat(parser.getAttributeValue(null, "domain")).isNotEmpty()
                    assertThat(parser.getAttributeValue(null, "path")).isNotEmpty()
                    excludesPerSection[current!!] = (excludesPerSection[current] ?: 0) + 1
                }
                "include" -> includes.add(parser.name)
            }
        }
        return Triple(sections, excludesPerSection, includes)
    }

    @Test
    fun dataExtractionRules_isWellFormedXml() {
        // getXml + a complete pull-parse throws on malformed XML.
        val (sections, _, _) = parseRules()
        assertThat(sections).isNotEmpty()
    }

    @Test
    fun dataExtractionRules_excludesAllDomainsForCloudBackupAndDeviceTransfer() {
        val (sections, excludes, includes) = parseRules()

        assertThat(sections).containsExactly("cloud-backup", "device-transfer").inOrder()
        // Both sections exclude every storage domain — nothing is opted in.
        assertThat(excludes.keys).containsExactly("cloud-backup", "device-transfer")
        excludes.values.forEach { count -> assertThat(count).isEqualTo(5) }
        // The posture is exclusion-only: no include rule may creep in.
        assertThat(includes).isEmpty()
    }
}
