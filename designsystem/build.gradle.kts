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

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.compiler)
    // Phase 0.5 dependency inventory (register DEP-01): CycloneDX SBOM.
    // Version registered with `apply false` in the ROOT build.gradle.kts
    // (literal "3.6.1", Auditor C metadata-verified). Output task:
    // `./gradlew :designsystem:cyclonedxBom` → build/reports/cyclonedx/.
    // NOTE: :app must apply the same plugin in its own build file before
    // `:app:cyclonedxBom` exists (app/build.gradle.kts is out of Phase 0.5
    // ownership).
    id("org.cyclonedx.bom")
}

android {
    namespace = "com.colordroid.designsystem"
    compileSdk = 37

    defaultConfig {
        minSdk = 24
    }

    // Java 11 bytecode.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui.tooling.preview)
    // DS-08: WindowInsetsControllerCompat / WindowCompat (androidx.core).
    // Declared explicitly so the edge-to-edge path does not rely on
    // transitivity. Version cannot be added to gradle/libs.versions.toml
    // (root gradle file, out of Wave 2b scope), hence the literal coordinate.
    implementation("androidx.core:core-ktx:1.13.1")
}

// Worker B adds ColorDroid design tokens (color, typography, shape) in
// designsystem/src. No Shizuku, no root, no proprietary OPPO libraries.
