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
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
    // Phase 0.5 (register DEP-01/§16): CycloneDX SBOM for the app module.
    // Generated at CI time; documented prerequisite now satisfied.
    id("org.cyclonedx.bom")
}

android {
    namespace = "com.colordroid.app"
    compileSdk = 37

    defaultConfig {
        // Owner-specified application identity (register §6): the
        // published applicationId is distinct from the code namespace,
        // which stays com.colordroid.app so all package references
        // (e.g. com.colordroid.app.data.LauncherRoleManager) are
        // unchanged.
        applicationId = "com.albkestrel.Coloros"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Java 11 bytecode; Java 11+ API desugaring lets the app run on minSdk 24.
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
    }

    // Robolectric unit tests need the merged app resources (DEP-03).
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }

    // DEP-05 / ARCH-14: export Room schemas so future migration tests
    // have the versioned JSON history under app/schemas/.
    ksp {
        arg("room.schemaLocation", "$projectDir/schemas")
    }

    // No signing config: debug builds use the Android debug keystore.
    // Release signing must be configured in a local, non-committed signing file.
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    ksp(libs.androidx.room.compiler)

    implementation(project(":designsystem"))

    debugImplementation(libs.androidx.compose.ui.tooling)

    // ---- Test stack (DEP-03, Phase 0.4) ----
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.truth)
    testImplementation(libs.turbine)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.room.testing)
    // Wave 3b, suites 9-10 (coordinator-granted 2027-01-01, msg_4096d8144b27):
    // Compose UI testing under Robolectric needs these on the UNIT-test
    // classpath; BOM-managed, no version literals, no catalog edits.
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.compose.ui.test.manifest)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
