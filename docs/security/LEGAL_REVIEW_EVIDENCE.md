# Legal Review Evidence Package — Artifact-Level License Extraction

**Status:** EVIDENCE PACKAGE ONLY — this document is NOT legal advice. It records what primary
artifacts (jars, POMs, Gradle module metadata) actually contain, as extracted read-only from the
local build caches. The license-interpretation and reuse decision remains with the owner/legal
reviewer.

- **Date:** 2027-01-01
- **Context:** Unblocks the SBOM-L2 license-field discrepancies currently BLOCKED pending owner/legal review (Auditor C requirement: artifact-level evidence, not website mentions).
- **Method:** Jars located in `C:\Users\AlbKe\.gradle\caches\modules-2\files-2.1\...` and
  `C:\Users\AlbKe\.m2\repository\org\robolectric\android-all-instrumented\...` (Robolectric's own
  Maven-fetch location). Every entry name in each jar was scanned for
  `LICENSE|NOTICE|README|COPYING|LEGAL|DISCLAIMER` patterns; matches were extracted to
  `C:\Users\AlbKe\AppData\Local\Temp\opencode\sbom-l2-extract\` (temp only). **No cache file was
  modified.** SHA-256 hashes were computed with `Get-FileHash` (SHA-256) on the untouched cache files.
- **Evidence integrity:** The independently computed SHA-256 of each Gradle-cached jar **exactly
  matches** the hash recorded for that artifact in `docs/security/SBOM.json`, confirming we inspected
  the same bytes the SBOM was built from:
  - `desugar_jdk_libs-2.0.4.jar` → `3bf4004c745f4c3740eea4c5729766b27746236f095c0fc52870e861183cbb9c` (matches SBOM)
  - `robolectric-4.18.1.jar` → `218fcb25bc9629262c157ea44af196d33b963ef15966d28fc87513bcdd7fb8b4` (matches SBOM)
  - `javax.annotation-api-1.3.2.jar` → `e04ba5195bcd555dc95650f7cc614d151e4bcd52d29a10b8aa2197f3ab89ab9b` (matches SBOM)
- **Website corroboration:** live web search was unavailable in this environment (no credits), so no
  website text was fetched. Per Auditor C's rule this is acceptable: artifact text is primary; URLs
  embedded *inside the artifacts themselves* are cited as the vendor's own pointers. Websites may be
  re-consulted later as corroboration only.

## Version note (desugar 2.1.5 vs 2.0.4)

The task brief referenced `desugar_jdk_libs:2.1.5`. The project actually pins **2.0.4**
(`gradle/libs.versions.toml`: `desugarJdkLibs = "2.0.4"`, referenced as
`coreLibraryDesugaring(libs.desugar.jdk.libs)` in `app/build.gradle.kts`), the SBOM records 2.0.4,
and the local Gradle cache contains **only** 2.0.4 (no 2.1.x anywhere under `modules-2`). All
evidence below is therefore for the version that actually ships: **2.0.4**.

---

## 1. com.android.tools:desugar_jdk_libs:2.0.4 — the ship-relevant artifact

**Ship relevance:** this artifact's desugared library classes are compiled into the release APK by
`coreLibraryDesugaring` (D8 desugaring copies needed `java.*`/`sun.*`/`libcore.*` classes into the
APK so minSdk-24 devices can run Java-11+ APIs). Its license therefore attaches to shipped bytes.

- **Coordinates:** `com.android.tools:desugar_jdk_libs:2.0.4`
- **Cache path (jar):** `C:\Users\AlbKe\.gradle\caches\modules-2\files-2.1\com.android.tools\desugar_jdk_libs\2.0.4\a9b91b6b670542e124e3bac0eeb11a94c4fd04ae\desugar_jdk_libs-2.0.4.jar` (5,999,671 bytes)
- **Cache path (POM):** `...\2.0.4\1d60e32615ed836725af587a65c1e40c80a281d9\desugar_jdk_libs-2.0.4.pom` (1,257 bytes)
- **Jar SHA-256:** `3bf4004c745f4c3740eea4c5729766b27746236f095c0fc52870e861183cbb9c`

### What the artifact itself declares (jar contents)

The jar contains **1,429 entries, all bytecode**, under: `desugar/sun`, `java/io`, `java/lang`,
`java/net`, `java/nio`, `java/time`, `java/util`, `jdk/internal`, `libcore/api`,
`libcore/content`, `libcore/util`, `sun/misc`, `sun/nio`, `sun/security`, `sun/util`.

- **No `META-INF/` directory at all** — no `MANIFEST.MF`, no `LICENSE`, no `NOTICE`, no README.
- Entry-name scan for license-like names matched only one file, a false positive:
  `java/nio/charset/IllegalCharsetNameException.class`.
- **Finding: the jar itself carries no embedded license or NOTICE text.** The only artifact-internal
  declarations are the POM fields below.

### POM `<licenses>` block (quoted verbatim from `desugar_jdk_libs-2.0.4.pom`)

```xml
<licenses>
    <license>
      <name>GNU General Public License, version 2, with the Classpath Exception</name>
      <url>https://github.com/google/desugar_jdk_libs/blob/master/LICENSE</url>
      <distribution>repo</distribution>
    </license>
</licenses>
```

Other POM fields: `<name>Small subset of OpenJDK libraries</name>`, `<inceptionYear>2018</inceptionYear>`,
and description: *"This project contains a small subset of OpenJDK libraries simplified for use on
older runtimes. This is not an official Google product."*

### Comparison against the three positions

| Position | Evidence | Result |
|---|---|---|
| (a) "Google's published position: Maven POM carries no license field" (premise from the review thread) | The **local, hash-verified POM does carry a `<licenses>` block** declaring GPL v2 + Classpath Exception | **Premise is factually wrong for this artifact.** The POM itself names GPL-2.0-with-classpath-exception and points to the repo LICENSE. |
| (b) SBOM assertion: `GPL-2.0-with-classpath-exception` (id) | Matches the POM `<license><name>` exactly (name text = the standard GPL-2.0-with-classpath-exception name) | **Consistent.** |
| (c) Widely-published Apache-2.0 claim | Nothing in the artifact supports Apache-2.0: no Apache notice in jar, no Apache URL in POM. The Apache-2.0 label most plausibly comes from conflation with Apache-2.0-licensed Android SDK/tooling artifacts (`com.android.tools.*` build tools are Apache-2.0, but this library is OpenJDK-derived) | **Not supported by the artifact. Treat as a mislabel.** |

### Verdict: CONFIRMED

The SBOM field `GPL-2.0-with-classpath-exception` for `com.android.tools:desugar_jdk_libs:2.0.4` is
correct at artifact level (POM is primary, jar has no contradicting text). Note for the reviewer: the
POM/SPDX position is that the desugared library code is **OpenJDK-derived GPL-2.0 + Classpath
Exception**, which is precisely why it can be statically merged into an APK, but the
GPL-2.0-with-classpath-exception license text and copyright notices should still be carried in the
app's license documentation. Whether and how to do that is an interpretation decision for the owner.

### Companion artifact: com.android.tools:desugar_jdk_libs_configuration:2.0.4

Pulled as a direct dependency of the POM above (`<dependency>…desugar_jdk_libs_configuration:2.0.4`).

- **Cache path (jar):** `...\modules-2\files-2.1\com.android.tools\desugar_jdk_libs_configuration\2.0.4\6335e2dd4aaf0d12698d3a8b0da62792eb303886\desugar_jdk_libs_configuration-2.0.4.jar` (47 entries)
- **Jar SHA-256:** `65ca5e091f76154b0f39337cb15e3087ccdd2691aa320b6f94aa41ec0ec8a6d0`
- **Embedded license (verbatim, top-level `LICENSE` inside the jar — first 30 lines):**

```
Copyright (c) 2016, the R8 project authors.
All rights reserved.

Redistribution and use in source and binary forms, with or without
modification, are permitted provided that the following conditions are met:

* Redistributions of source code must retain the above copyright notice, this
  list of conditions and the following disclaimer.

* Redistributions in binary form must reproduce the above copyright notice,
  this list of conditions and the following disclaimer in the documentation
  and/or other materials provided with the distribution.

* Neither the name of Google Inc. nor the names of its
  contributors may be used to endorse or promote products derived from
  this software without specific prior written permission.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
```

- POM `<licenses>`: `<name>BSD-3-Clause</name>` / `https://opensource.org/licenses/BSD-3-Clause` (verbatim).
- **SBOM asserted:** `BSD-3-Clause` → **CONFIRMED** (embedded LICENSE text is the standard 3-clause BSD text, copyright "the R8 project authors").

---

## 2. org.robolectric:robolectric:4.18.1 and the android-all-instrumented runtimes

Test-scope framework (`testImplementation(libs.robolectric)` in `app/build.gradle.kts`); **not part of
the shipped APK**, but its license fields were SBOM-L2 flagged.

### 2a. org.robolectric:robolectric:4.18.1

- **Cache path (jar):** `C:\Users\AlbKe\.gradle\caches\modules-2\files-2.1\org.robolectric\robolectric\4.18.1\d6f9f8138a0ce9b2bc698ddbae5e2153e81999df\robolectric-4.18.1.jar` (175,404 bytes; 122 entries)
- **Cache path (POM):** `...\4.18.1\c6b9d9d75cd21cb59ef448c0ad984e700ff59fe0\robolectric-4.18.1.pom`
- **Cache path (Gradle module metadata):** `...\4.18.1\53e69d065c8965561bea554d6684eddb2c9c12ac\robolectric-4.18.1.module`
- **Jar SHA-256:** `218fcb25bc9629262c157ea44af196d33b963ef15966d28fc87513bcdd7fb8b4`

**What the artifact itself declares (jar contents):** the jar's non-class entries are only
`META-INF/MANIFEST.MF` (whose entire content is the line `Manifest-Version: 1.0` — nothing else) and
`META-INF/services/*` service registrations. **No LICENSE/NOTICE/README file exists in the jar.**
The Gradle module metadata (`robolectric-4.18.1.module`) contains **no license block at all**.

**POM `<licenses>` block (quoted verbatim from `robolectric-4.18.1.pom`):**

```xml
<licenses>
    <license>
      <name>The MIT License</name>
      <url>https://opensource.org/licenses/MIT</url>
    </license>
</licenses>
```

**SBOM asserted:** `MIT`. **Community publishes:** MIT (the vendor's own POM URL is the canonical
MIT license page).

**Verdict: CONFIRMED.** The SBOM's MIT field for `org.robolectric:robolectric:4.18.1` matches the
artifact's own POM declaration exactly; the jar embeds no contradicting license text.

### 2b. org.robolectric:android-all-instrumented (runtime jars)

Robolectric downloads its Android framework runtimes from Maven Central into
`~\.m2\repository\org\robolectric\android-all-instrumented\` (this repo's Maven-cache location, not
the Gradle modules cache). Six versions are present:

| Artifact version | Jar size | Jar SHA-256 |
|---|---|---|
| `7.0.0_r1-robolectric-r1-i7` | 88,212,080 B | `57dc8d57a5d69adacf3aa4306aefbf147bd1621da347e20f3cf1f41c88a5dd49` |
| `9-robolectric-4913185-2-i7` | 106,130,412 B | `dbb1c88987b54cef3132695a1b4d2f4851ba06286a6fa7d15772f98fd1f0cdf7` |
| `13-robolectric-9030017-i7` | 163,233,590 B | `1c3fd182c03d47626686ca3b39c4ec5bdb0898b1056f4eb8f96f32c6209a5c04` |
| `14-robolectric-10818077-i7` | 151,142,227 B | `3fdac2d463f431c6b8d83b9d0ca739e795de75fffedee648c6761bd4bd864701` |
| `16-robolectric-13921718-i7` | 213,431,622 B | `16f1f751643d1d3d5592008846bbdfc1e57cff15e6ec303d26584de3b6ac25ec` |
| `17-robolectric-16653203-i7` | 248,937,044 B | `a0536dd688c5bd92c78f55c6f6e4e7565ada75534b196a62d9d3668485cdc4e9` |

The project's tests run Robolectric at SDK 24, 28 and 34 (`@Config(sdk = [...])` across
`app/src/test/...`), which map to the `7.0.0_r1`, `9` and `14` jars respectively; the `13`, `16`, `17`
jars are also cached.

**What the jars themselves declare:** an entry-name scan of each jar for
LICENSE/NOTICE/README/COPYING/LEGAL/DISCLAIMER names found **no license or NOTICE file in any of the
six jars**. All matches were bytecode false positives (e.g. `IllegalCharsetNameException.class`,
`IUserNotice.class`) plus one non-license data-asset README (`assets/geoid_height_map/README.md`,
whose entire content is: *"These binary protos are generated at runtime from the text protos in
../../geoid_height_map_assets and using aprotoc."*).

**POM `<licenses>` block (quoted verbatim — identical in all six POMs; shown here from
`android-all-instrumented-14-robolectric-10818077-i7.pom`):**

```xml
<licenses>
    <license>
      <name>Apache 2.0</name>
      <url>http://www.apache.org/licenses/LICENSE-2.0</url>
      <distribution>repo</distribution>
      <comments>While the EULA for the Android SDK restricts distribution of those binaries, the source code is licensed under Apache 2.0 which allows compiling binaries from source and then distributing those versions.</comments>
    </license>
</licenses>
```

Other POM fields: `<name>Google Android 14 instrumented android-all library</name>`,
`<description>Google Android 14 framework jars transformed with Robolectric instrumentation.</description>`,
`<url>https://source.android.com/</url>`, developer `The Android Open Source Projects`, SCM pointing
at `https://android.googlesource.com/platform/manifest.git`.

**SBOM position:** the SBOM contains **no** entry for any `android-all-instrumented` artifact (it
does include `org.robolectric:nativeruntime:4.18.1` and `org.robolectric:nativeruntime-dist-compat:1.0.20`).
So there is no asserted license to confirm for these jars — the finding is an SBOM **coverage gap**,
not a mismatch.

**Verdict: CONFIRMED for the robolectric POM claim (MIT); android-all-instrumented is ABSENT from
the SBOM** — its artifact-declared license is Apache 2.0 (AOSP framework), and its own POM comment
explicitly acknowledges the Android SDK binary-distribution EULA nuance. These jars are test-runtime
only and are not shipped in the APK; the exposure is limited to the test environment, but if the
SBOM's policy is to enumerate test dependencies, these six artifacts (and their Apache-2.0 field)
should be added. Owner decision.

---

## 3. javax.annotation:javax.annotation-api:1.3.2 (the CDDL/GPL-2.0+CE expression)

**Dependency-path evidence (from the artifacts themselves):** `robolectric-4.18.1.pom` declares, in
its `<dependencies>` block (verbatim):

```xml
<dependency>
    <groupId>javax.annotation</groupId>
    <artifactId>javax.annotation-api</artifactId>
    <version>1.3.2</version>
    <scope>compile</scope>
</dependency>
```

i.e. the path is `app (testImplementation) → org.robolectric:robolectric:4.18.1 →
javax.annotation:javax.annotation-api:1.3.2`. No `app/build/reports/dependencies/` report exists in
the working tree, so the POM dependency block is the primary graph evidence. This is a **test
classpath** dependency; it is not shipped in the release APK.

- **Coordinates:** `javax.annotation:javax.annotation-api:1.3.2` (publisher in POM/SBOM: GlassFish Community)
- **Cache path (jar):** `C:\Users\AlbKe\.gradle\caches\modules-2\files-2.1\javax.annotation\javax.annotation-api\1.3.2\934c04d3cfef185a8008e7bf34331b79730a9d43\javax.annotation-api-1.3.2.jar` (26,586 bytes)
- **Cache path (POM):** `...\1.3.2\302fe96ef206b17f82893083b51b479541fa25ab\javax.annotation-api-1.3.2.pom`
- **Jar SHA-256:** `e04ba5195bcd555dc95650f7cc614d151e4bcd52d29a10b8aa2197f3ab89ab9b`

### What the artifact itself declares

**Embedded license file — `META-INF/LICENSE.txt` inside the jar (opening lines through Section 2, verbatim):**

```
COMMON DEVELOPMENT AND DISTRIBUTION LICENSE (CDDL) Version 1.0

1. Definitions.

   1.1. Contributor. means each individual or entity that creates or contributes to the creation of Modifications.

   1.2. Contributor Version. means the combination of the Original Software, prior Modifications used by a Contributor (if any), and the Modifications made by that particular Contributor.

   1.3. Covered Software. means (a) the Original Software, or (b) Modifications, or (c) the combination of files containing Original Software with files containing Modifications, in each case including portions thereof.

   1.4. Executable. means the Covered Software in any form other than Source Code.

   1.5. Initial Developer. means the individual or entity that first makes Original Software available under this License.

   1.6. Larger Work. means a work which combines Covered Software or portions thereof with code not governed by the terms of this License.

   1.7. License. means this document.

   1.8. Licensable. means having the right to grant, to the maximum extent possible, whether at the time of the initial grant or subsequently acquired, any and all of the rights conveyed herein.

   1.9. Modifications. means the Source Code and Executable form of computer software code that is originally released under this License.

   1.10. Original Software. means the Source Code and Executable form of computer software code that is originally released under this License.

   1.11. Patent Claims. means any patent claim(s), now owned or hereafter acquired, including without limitation, method, process, and apparatus claims, in any patent Licensable by grantor.

   1.12. Source Code. means (a) the common form of computer software code in which modifications are made and (b) associated documentation included in or with such code.

   1.13. You. (or .Your.) means an individual or a legal entity exercising rights under, and complying with all of the terms of, this License. For legal entities, .You. includes any entity which controls, is controlled by, or is under common control with You. For purposes of this definition, .control. means (a) the power, direct or indirect, to cause the direction or management of such entity, whether by contract or otherwise, or (b) ownership of more than fifty percent (50%) of the outstanding shares or beneficial ownership of such entity.

2. License Grants.
```

(The full embedded text is the complete CDDL-1.0 license; extracted copy preserved in the temp dir.)

**POM file header (quoted verbatim, the license-terms portion):**

```
    The contents of this file are subject to the terms of either the GNU
    General Public License Version 2 only ("GPL") or the Common Development
    and Distribution License("CDDL") (collectively, the "License").  You
    may not use this file except in compliance with the License.  You can
    obtain a copy of the License at
    https://oss.oracle.com/licenses/CDDL+GPL-1.1
    or LICENSE.txt.  See the License for the specific
    language governing permissions and limitations under the License.

    When distributing the software, include this License Header Notice in each
    file and include the License file at LICENSE.txt.

    GPL Classpath Exception:
    Oracle designates this particular file as subject to the "Classpath"
    exception as provided by Oracle in the GPL Version 2 section of the License
    file that accompanied this code.
```

**POM `<licenses>` block (verbatim):**

```xml
<licenses>
        <license>
            <name>CDDL + GPLv2 with classpath exception</name>
            <url>https://github.com/javaee/javax.annotation/blob/master/LICENSE</url>
            <distribution>repo</distribution>
            <comments>A business-friendly OSS license</comments>
        </license>
</licenses>
```

**SBOM asserted:** expression `(CDDL-1.0 OR GPL-2.0-with-classpath-exception)`.

**Verdict: CONFIRMED (dual license).** The artifact is genuinely dual-licensed: the jar itself
carries the full CDDL-1.0 text in `META-INF/LICENSE.txt`, and the POM header states the recipient
may take the code under **either** CDDL **or** GPL-2.0-only **with the Classpath Exception**. The
SBOM expression is an accurate SPDX rendering of the artifact's own dual-license declaration. Two
notes for the reviewer:
1. The embedded `LICENSE.txt` is CDDL-1.0 only (it does not itself contain the GPL option text);
   the dual option is expressed in the POM header/`<licenses>` block. SPDX's canonical dual-license
   representation remains `(CDDL-1.0 OR GPL-2.0-with-classpath-exception)`.
2. **SBOM scope discrepancy:** this component's SBOM entry carries `cdx:maven:package:test = false`
   (production) although the dependency is reachable only through the test-scope Robolectric chain.
   Whether to re-scope it to test is a tooling/owner decision, not a license-interpretation issue.

---

## Decision matrix for the owner

| Artifact | Declared license (primary artifact) | In shipped APK? | SBOM field | Verdict | Reuse-safe? | Redistribution obligation | Action needed |
|---|---|---|---|---|---|---|---|
| `com.android.tools:desugar_jdk_libs:2.0.4` | GPL-2.0-with-classpath-exception (POM `<licenses>`, hash-verified; jar embeds no license text) | **Yes** (desugared library classes merged into release APK) | `GPL-2.0-with-classpath-exception` | **CONFIRMED** | Yes for inclusion in this APK, per the artifact's own declaration — the Classpath Exception is the mechanism that permits combining with the app. Interpretation is the owner's. | Carry the GPL-2.0-with-classpath-exception license text + copyright notices for the desugar library in the app's third-party documentation; source-availability expectations for the desugared subset should be assessed by the owner/legal. | Owner/legal: accept the GPL-2.0+CE characterization (reject the Apache-2.0 mislabel); decide NOTICE/THIRD_PARTY wording. |
| `com.android.tools:desugar_jdk_libs_configuration:2.0.4` | BSD-3-Clause (POM **and** full BSD text embedded in jar `LICENSE`, © 2016 the R8 project authors) | Data used at build time; not a runtime APK component | `BSD-3-Clause` | **CONFIRMED** | Yes | Preserve copyright + 3-clause notice in documentation if redistributed | None beyond existing THIRD_PARTY practice |
| `org.robolectric:robolectric:4.18.1` | MIT (POM `<licenses>`; jar has no license file; Gradle module metadata has no license block) | No (test-only) | `MIT` | **CONFIRMED** | Yes (test-only) | MIT copyright/permission notice for redistribution of test tooling, if the repo/tests are distributed | None |
| `org.robolectric:android-all-instrumented:*` (6 jars) | Apache 2.0 (POM `<licenses>` with explicit AOSP-EULA comment; jars embed no license/NOTICE files) | No (test-runtime only) | **Absent from SBOM** | **SBOM coverage gap** (artifact says Apache-2.0) | Yes in test environment; distribution of these framework binaries is the nuance the POM comment itself flags | Only if redistributed — owner call; not shipped | Decide whether SBOM should enumerate test-runtime artifacts; if yes, add Apache-2.0 entries |
| `javax.annotation:javax.annotation-api:1.3.2` | Dual: CDDL-1.0 (full text embedded in jar `META-INF/LICENSE.txt`) OR GPL-2.0-only + Classpath Exception (POM header + `<licenses>`) | No (test-only, via Robolectric) | `(CDDL-1.0 OR GPL-2.0-with-classpath-exception)` | **CONFIRMED** | Yes (choose CDDL arm for business-friendly terms; owner choice) | CDDL-1.0 attribution text if the artifact were redistributed; not applicable to the shipped APK | Optionally re-scope SBOM entry to test; choose preferred license arm |

## Findings summary

1. **All three SBOM license fields under dispute are CONFIRMED correct at artifact level** (POM is
   the primary declaration; jars contain no contradicting text; javax.annotation-api additionally
   embeds the full CDDL-1.0 text).
2. **The premise "Google's POM for desugar_jdk_libs carries no license field" is false** for the
   hash-verified local artifact — the POM carries an explicit GPL-2.0-with-classpath-exception
   `<licenses>` block. The widely-published Apache-2.0 claim has no support in any artifact text.
3. **The jars themselves mostly carry no embedded license files**: desugar jar has no META-INF at
   all; the robolectric jar's MANIFEST is one line; the android-all-instrumented jars contain no
   LICENSE/NOTICE. That absence is itself recorded evidence; obligations in those cases derive from
   the POM declarations.
4. **Gaps surfaced (not previously flagged):** `android-all-instrumented` is entirely missing from
   the SBOM; `javax.annotation-api` is marked production (`cdx:maven:package:test=false`) despite
   being test-only; `robolectric-4.18.1.module` (Gradle metadata, which Gradle prefers) carries no
   license block while the POM does.
5. **Nothing in this package was BLOCKED.** No cache files were modified; extraction went to a temp
   directory only; no repository files other than this document were created or changed; no
   staging/commits were made.
