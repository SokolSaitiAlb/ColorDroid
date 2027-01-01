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

// Root build configuration. Plugin versions are centrally managed in
// gradle/libs.versions.toml; plugins are aliased here and applied (apply false)
// so that neither the root project nor any subproject applies them twice.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.ksp) apply false

    // Phase 0.5 (register DEP-01/dependency inventory): CycloneDX SBOM
    // generation for :app and :designsystem. Version is a literal, verified
    // against plugin metadata by Auditor C — deliberately NOT moved into
    // gradle/libs.versions.toml (that catalog is concurrently owned by the
    // Wave 3a test engineer; migrating the literal is a Wave 4 cleanup).
    // Apply sites: :designsystem (applied, Phase 0.5) and :app (pending —
    // app/build.gradle.kts is out of Phase 0.5 ownership; until it applies
    // the plugin, `:app:cyclonedxBom` does not exist and the CI SBOM job
    // only covers :designsystem).
    id("org.cyclonedx.bom") version "3.6.1" apply false
}
