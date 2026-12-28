# DEPENDENCY AND LICENSE REGISTER

**Document ID:** DEP-REG-001  
**Mission:** CAL-SOVEREIGN-FOUNDATION-01; zero-cost/educational dependency constraints consolidated under CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01); P02 foundation dependencies added under CAL-SOVEREIGN-ANDROID-FOUNDATION-03; **upstream provenance, PGP verification, transitive POM licenses, OSV advisories, and JavaPoet override audited under CAL-SOVEREIGN-ANDROID-FOUNDATION-CLOSURE-04 (Mission 04)**  
**Status:** Policy + P02 dependency register updated with Mission 04 evidence. All 598 pinned artifacts (354 components) match local `gradle/verification-metadata.xml` SHA-256 pins and an authoritative upstream cryptographic check (328 SHA-256, 21 PGP `VALIDSIG`, 249 SHA-1). **Distinction enforced:** POM-declared licenses are verified for 81/81 shipped runtime components (all Apache-2.0, 0 OSV advisories), while full distribution-obligation review (shipping `NOTICE`/attribution bundles) remains required before public release at P14; Gradle `<verify-signatures>` remains `false` offline; 16 build-tool-only OSV advisories are tracked for the future API 36+ toolchain upgrade. Future candidates remain `PENDING VERIFICATION`.

---

## 1. Policy

1. **Default deny:** a dependency enters the product only after this register records: purpose, authoritative license text verified from upstream, transitive dependency implications, Android compatibility, maintenance activity, known vulnerability review, binary/method-size impact, performance impact, distribution obligations, replacement strategy, and verification capability.
2. **License status vocabulary:** `VERIFIED_COMPATIBLE`, `VERIFIED_NEEDS_OBLIGATIONS`, `REJECTED`, `PENDING VERIFICATION`.
3. **Copyleft/proprietary caution:** GPL, AGPL, LGPL, proprietary, source-available, SSPL, BUSL, or ambiguous licenses are not approved automatically. Any copyleft/proprietary candidate requires explicit Director approval after distribution analysis (including linking model, source disclosure obligations, notices, and Play distribution compatibility). "Free to use" is not the same as "permissive license".
4. **No paid or metered SDKs/APIs:** no paid math API, paid OCR, paid AI, paid crash/analytics, paid database, or commercial SDK with recurring fees, trials, or billing profiles.
5. **No runtime network for core:** no dependency may add network/tracking permissions or phone-home behavior for core computation. Any future optional network feature requires separate approval and threat-model update.
6. **Supply-chain controls at adoption:** pin exact versions (version catalog), Gradle dependency locking and verification metadata (checksums/signatures), no dynamic/snapshot versions, no unreviewed Gradle plugins, record licenses/notices/SBOM at release, review advisories using free/no-cost sources.
7. **Development-time oracles:** Python tools (e.g., SymPy, mpmath) may be used only as optional development-time verification oracles if licenses allow; they must never become mandatory Android runtime dependencies or required paid services. Any oracle setup must be reproducible in documentation.
8. **Existing web assets:** Google Fonts references already exist in the prototype; they are recorded as legacy findings, not approved native dependencies.
9. **No AI model distribution or paid-service dependency:** no DeepSeek, Nemotron, or other LLM weights/runtime, no downloaded AI models, no external AI/math/OCR APIs, no paid cloud/security/CI GitHub products, and no metered SDKs. Educational/intelligent-tutor features must use deterministic local rules and bundled verified content only (`ZERO_COST_POLICY.md`, `INTELLIGENT_TUTOR_ARCHITECTURE.md`).
10. **No repository artifacts as dependencies:** Git caches, Gradle caches, SDK/emulator files, signing keys, and machine configuration are never committed or treated as product dependencies; existing shared toolchains are reused without relocating or modifying them.

---

## 2. Existing Dependencies / External Resources in Baseline

| Item | Location | Intended purpose | Actual license status | Network/runtime impact | Disposition |
|---|---|---|---|---|---|
| Google Fonts CSS (Space Grotesk, JetBrains Mono) | `index.html:7-9` (preconnect + stylesheet) and `styles.css:5` (`@import` duplicate) | Typography for web prototype | **PENDING VERIFICATION** — font licenses not fetched; commonly published as SIL Open Font License 1.1, but not verified from authoritative source in this mission | External HTTPS requests to `fonts.googleapis.com` / `fonts.gstatic.com`; leaks IP/user-agent; breaks strict offline purity; duplicate loading in HTML and CSS; CSS `@import` blocks rendering until fetched | Legacy web only; do not carry network font loading into Android. If fonts are reused natively, download official font files, verify OFL text/attribution, bundle locally with license notice. Fallback stack exists (`-apple-system`, `BlinkMacSystemFont`, `sans-serif`, `monospace`). |
| Node.js built-ins (`vm`, `fs`) used by audit harness | Temporary harness outside workspace (`%TEMP%\opencode\calc_audit\harness.js`) | Development-time audit only | Node.js license applies to local tool; not shipped | None in product | Test artifact only; not a product dependency; not in workspace |
| Python standard library (`ast`, interpreter) | Used read-only for audit checks | Development-time audit only | PSF license applies to local interpreter; not shipped | None in product | Test artifact only |

No `package.json`, lockfile, Gradle build file, `pom.xml`, or third-party library exists in the workspace baseline.

---

## 2.1 P02 Direct Dependencies (Foundation Build — Mission 04 Provenance Reconciled)

The following direct dependencies are declared in `app/build.gradle.kts` via version catalog `gradle/libs.versions.toml`, resolved offline from the existing shared cache, locked in `app/gradle.lockfile`, and strictly pinned in `gradle/verification-metadata.xml`. Note: **POM-declared license** is distinguished from full distribution-obligation review (`VERIFIED_NEEDS_OBLIGATIONS` before public APK/AAB distribution at P14, because Apache-2.0 requires preserving copyright/license/NOTICE attributions).

| Dependency (GAV) | Version | Classification | Purpose | POM-Declared License | Strongest Upstream Check (Mission 04) | OSV Advisories | Status |
|---|---|---|---|---|---|---|---|
| `androidx.activity:activity-compose` | 1.9.3 | RUNTIME | Compose Activity integration (`ComponentActivity`, `setContent`) | Apache-2.0 | Google Maven SHA-256 | 0 | `VERIFIED_NEEDS_OBLIGATIONS` (Apache-2.0 notice at P14) |
| `androidx.compose.ui:ui` | 1.7.6 (via BOM) | RUNTIME | Core Compose UI toolkit | Apache-2.0 | Google Maven SHA-256 | 0 | `VERIFIED_NEEDS_OBLIGATIONS` (Apache-2.0 notice at P14) |
| `androidx.compose.foundation:foundation-layout` | 1.7.6 (via BOM) | RUNTIME | Layout primitives (`Column`, `Row`, `Box`, modifiers) | Apache-2.0 | Google Maven SHA-256 | 0 | `VERIFIED_NEEDS_OBLIGATIONS` (Apache-2.0 notice at P14) |
| `androidx.compose.material3:material3` | 1.3.1 (via BOM) | RUNTIME | Material 3 components (`Surface`, `Text`, `Typography`, `ColorScheme`) | Apache-2.0 | Google Maven SHA-256 | 0 | `VERIFIED_NEEDS_OBLIGATIONS` (Apache-2.0 notice at P14) |
| `androidx.lifecycle:lifecycle-runtime-ktx` | 2.8.7 (constraint) | RUNTIME | Aligns lifecycle atomic group to fully cached patch (activity-compose pulls 2.8.3 whose cached AARs are incomplete) | Apache-2.0 | Google Maven SHA-256 | 0 | `VERIFIED_NEEDS_OBLIGATIONS` (constraint only) |
| `junit:junit` | 4.13.2 | TEST | JVM unit testing (`testImplementation` only; never shipped in APK) | EPL-1.0 | Maven Central PGP `VALIDSIG` (SHA-256, key `FF6E2C001948C5F2F38B0CC385911F425EC61B51`) + SHA-1 | 0 | `VERIFIED_COMPATIBLE` (test-only) |

**Compose BOM:** `androidx.compose:compose-bom:2024.12.01` (Apache-2.0; Google Maven SHA-256; manages Compose `1.7.6` / Material3 `1.3.1`).

**Buildscript/plugin dependencies (BUILD_TOOL — not shipped in APK):**
- `com.android.application` / `com.android.tools.build:gradle:8.7.3` — Apache-2.0 — Google Maven SHA-256.
- `org.jetbrains.kotlin.android` / `org.jetbrains.kotlin:kotlin-gradle-plugin:2.1.0` — Apache-2.0 — Maven Central SHA-256/SHA-1; **OSV advisory `GHSA-r937-wjx7-w2jp` (`CVE-2026-53914`, MODERATE: Kotlin Build Cache unsafe deserialization — build-time only, historically described as mitigated by offline execution; this is superseded by D-45 below, not a completed mitigation; tracked for upgrade).**
- `org.jetbrains.kotlin.plugin.compose` / `compose-compiler-gradle-plugin:2.1.0` — Apache-2.0 — Maven Central SHA-1 / PGP `VALIDSIG` (`kotlin-compose-compiler-plugin-embeddable:2.1.0`).
- `com.squareup:javapoet:1.13.0` (forced in root `build.gradle.kts` `buildscript.configurations.classpath`) — Apache-2.0 — Maven Central SHA-1 + local SHA-256; 0 OSV advisories. **Dependency path & rationale (verified Mission 04):** `com.android.tools.build:gradle:8.7.3` and `androidx.databinding:databinding-compiler-common:8.7.3` declare `javapoet:1.10.0` (buildscript runtime). Although `javapoet-1.10.0.jar` exists in `modules-2/files-2.1`, Gradle 8.9's offline `MavenRepo` metadata index fails to resolve `javapoet-1.10.0.jar` (`tmp/gradle-help-2.log`, `tmp/gradle-help-debug.log`), whereas `1.13.0` is indexed, ABI-compatible (`1.x` minor increment), Apache-2.0, and buildscript-only. **Disposition:** retain for offline P02 provisional stack; remove during the separately authorized API 36+ AGP upgrade.
- Gradle wrapper `8.9` — Apache-2.0 — Official distribution SHA-256 pinned in `gradle-wrapper.properties` (`d725d707...`); `gradle-wrapper.jar` SHA-256 `498495120A03B9A6AB5D155F5DE3C8F0D986A449153702FB80FC80E134484F17`.

---

## 2.2 P02 Transitive Supply-Chain, License, and Advisory Audit (Mission 04 Closure)

Full local integrity metadata: `gradle/verification-metadata.xml` (**598 artifact entries across 354 components**, strict mode enabled, `<verify-metadata>true</verify-metadata>`, `<verify-signatures>false</verify-signatures>`). Lockfiles: `app/gradle.lockfile`, `settings-gradle.lockfile`.

**Integrity vs authenticity distinction:** Locally generated SHA-256 pins in `gradle/verification-metadata.xml` prove local cache consistency only. Mission 04 independently verified all 598 artifacts against authoritative upstream repositories without downloading any missing build dependencies or weakening verification:

| Classification | Components | Artifacts | Local SHA-256 = Metadata | Upstream SHA-256 | Upstream PGP `VALIDSIG` | Upstream SHA-1 + Local SHA-256 | Unresolved | OSV Advisories |
|---|---:|---:|---:|---:|---:|---:|---:|---|
| **RUNTIME** (shipped in APK) | 81 | 136 | 136 / 136 | 119 | 9 (RSA-3072/SHA-512) | 8 (6 old Google Maven AndroidX + 2 `listenablefuture:1.0`) | **0** | **0** |
| **TEST** (unit/androidTest only) | 7 | 13 | 13 / 13 | 7 | 4 (JUnit 4.13.2 + Compose compiler plugin) | 2 (`hamcrest-core:1.3`) | **0** | **0** |
| **BUILD_TOOL** (AGP/Kotlin/Lint buildscript only) | 266 | 449 | 449 / 449 | 202 | 8 (all 8 Kotlin 1.9.20 artifacts) | 239 (234 also have `.asc` available upstream) | **0** | **16 build-tool components** |
| **Total** | **354** | **598** | **598 / 598** | **328** | **21** | **249** | **0** | **0 runtime/test; 16 build-tool** |

- **Resolution of the 8 previously unresolved Kotlin 1.9.20 artifacts (`BUILD_TOOL` only — not in APK):** Maven Central omits `.sha1`/`.sha256` sidecars for `org.jetbrains.kotlin:{kotlin-stdlib,kotlin-stdlib-jdk7,kotlin-stdlib-jdk8,kotlin-reflect}:1.9.20` (returning HTTP 404), which caused Mission 03's checksum-only script to fail. However, Maven Central publishes authoritative PGP detached signatures (`.asc`, RSA-3072 + SHA-512) for all 8 artifacts. Mission 04 cryptographically verified all 8 local cached files (`gpg --verify`, isolated temp keyring): **8/8 `GOODSIG` / `VALIDSIG`** signed by `Kotlin Release <kt-a@jetbrains.com>` (primary key `2FBA29D08D2E25EE84C132C30729A0AFF8999A87`, signing subkey `6F538074CCEBF35F28AF9B066A0975F8B1127B83`), cross-confirmed identical to the signing key used for `kotlin-stdlib:2.1.0.jar.asc`. In addition, PGP-verified `kotlin-stdlib-1.9.20.module` embeds the exact matching SHA-256 (`28a35bcd...`) and SHA-512 (`13d18c47...`) of `kotlin-stdlib-1.9.20.jar`.
- **SHA-1 assurance caveat:** Upstream SHA-1 matches (`249/598`, of which only `8` are shipped runtime artifacts: `androidx.autofill:1.0.0`, `androidx.interpolator:1.0.0`, `androidx.versionedparcelable:1.1.1` where Google Maven exposes `.sha1` only, and `com.google.guava:listenablefuture:1.0` whose `.asc` key `BDB5FA4FE719D787FB3D3197F6D4A1D411E9D1AE` was not served by the two queried public keyservers) do **not** provide the same collision resistance or publisher-identity assurance as SHA-256 or PGP signatures. Enabling Gradle native `<verify-signatures>true</verify-signatures>` requires an authorized online keyring/metadata update in a future hardening pass.
- **Transitive POM-declared license summary (parsed from all 354 local cached POMs):**
  - **Shipped RUNTIME (`81/81`):** 100% declare Apache License, Version 2.0. Zero GPL, LGPL, AGPL, EPL, CDDL, MPL, or proprietary components in the APK. Distribution obligations (Apache-2.0 `NOTICE` / attribution bundling) remain required before public release (P14).
  - **TEST (`7/7`):** 5 Apache-2.0, 1 EPL-1.0 (`junit:junit:4.13.2`), 1 BSD-3-Clause (`org.hamcrest:hamcrest-core:1.3`). Never shipped in APK.
  - **BUILD_TOOL (`266`):** Predominantly Apache-2.0, BSD-3-Clause, MIT, Bouncy Castle, EDL-1.0; includes build-time-only weak-copyleft/reciprocal components inside AGP/Kotlin toolchains (`trove4j:1.0.20200330` LGPL-2.1, `jna`/`jna-platform:5.6.0` LGPL-2.1/Apache-2.0 dual, `juniversalchardet:1.0.3` MPL-1.1, EE4J/JAXB/Activation/`javax.annotation-api` EPL-2.0 or CDDL+GPLv2+CE, `junit-bom` EPL-2.0) and 5 build-tool parent/metadata POMs lacking `<licenses>` tags (`net.java:jvnet-parent:1/3`, `org.sonatype.oss:oss-parent:7/9`, `org.tensorflow:tensorflow-lite-metadata:0.1.0-rc2`). None are shipped in the APK.
- **Public security advisory audit (`https://api.osv.dev/v1/querybatch`, 2026-12-19, free/public OpenSSF OSV database):**
  - **Shipped RUNTIME (81 components):** **0 advisories.**
  - **TEST (7 components):** **0 advisories.**
  - **BUILD_TOOL (266 components):** **16 build-tool-only components** have recorded OSV advisories (`kotlin-gradle-plugin:2.1.0` `GHSA-r937-wjx7-w2jp`/`CVE-2026-53914` MODERATE; AGP 8.7.3 transitive `netty-* 4.1.93.Final`, `bcprov/bcpkix-jdk18on 1.77`, `commons-compress 1.21`, `commons-io 2.13.0`, `guava 32.0.1-jre`, `protobuf-java 3.22.3`, `httpclient 4.5.6`, `jose4j 0.9.5`, `jdom2 2.0.6`). None enter the APK; builds execute locally offline; all are tracked for resolution during the future authorized AGP/Kotlin upgrade.

---

## 3. Candidate Register (Future Consideration Only)

All candidates below are **not approved** and **not installed**. License fields are deliberately marked PENDING VERIFICATION because authoritative legal texts were not inspected in P00. Where a commonly cited license is mentioned for orientation, it must be verified before any approval.

### 3.1 JVM/Android standard platform

| Candidate | Intended purpose | License status | Android/JVM compatibility | Maintenance/security notes | Size/perf implications | Transitive/dependency notes | Replacement strategy | Independent math verification possible? | Status |
|---|---|---|---|---|---|---|---|---|---|
| Java `BigInteger` | Arbitrary-precision integer arithmetic, exact rational numerators/denominators, combinatorics | **PENDING VERIFICATION** (JDK/runtime license terms; verify Temurin/Android desugaring/runtime terms) | Available on Android API since early levels; behavior/perf differs across Android versions; needs on-device benchmarks | Platform-maintained; no extra library | Core platform; no APK size increase; moderate allocation cost for huge values | None beyond runtime | Platform-runtime or custom limited big integer if needed | Yes — compare against Python big ints / hand values | CANDIDATE — technical evaluation P03 |
| Java `BigDecimal` | Exact decimal handling, high-precision decimal arithmetic, rounding modes, sqrt (API level check needed) | **PENDING VERIFICATION** (same as above) | Android API differences for newer methods (`sqrt`, `stripTrailingZeros` behavior) must be checked at P02 | Platform-maintained | Platform class; slower than primitives | None beyond runtime | Alternative decimal library only after register approval | Yes — differential with Python `decimal`/`fractions` | CANDIDATE — technical evaluation P03 |
| `java.math.MathContext` / `RoundingMode` | Precision/rounding policy primitives | **PENDING VERIFICATION** (runtime) | Standard platform | — | — | — | — | Policy tests | CANDIDATE (with BigDecimal) |

### 3.2 Arbitrary-precision / numeric / math libraries

| Candidate | Intended purpose | License status | Android compatibility | Maintenance/security | Size/perf | Transitive/deps | Replacement | Independent verification | Status |
|---|---|---|---|---|---|---|---|---|---|
| **Apfloat** | Arbitrary-precision floating-point and rational/radix arithmetic | **PENDING VERIFICATION** — inspect upstream LICENSE and artifact metadata | Pure Java likely usable, but Android API compatibility/method count unverified | Maintenance activity/CVE history unverified | APK footprint and performance unverified; likely significant for high precision | Transitive deps unknown | BigDecimal/rational core or another approved library | Yes — dev-time mpmath/SymPy differential if licensed | CANDIDATE — pending license/size/perf review at P03 |
| **Hipparchus** | Linear algebra, optimization, statistics, special functions (Java) | **PENDING VERIFICATION** | Pure Java usability unverified on Android | Maintenance/CVE unverified | Large API surface; use selectively | Transitive deps unknown | Custom bounded algorithms or other approved lib | Yes — property, hand-derived, differential | CANDIDATE — evaluate at P08/P09 only if justified |
| **Symja** | Symbolic CAS (Java) | **PENDING VERIFICATION** — must specifically confirm copyleft/exception terms before any distribution decision | Android compatibility unverified | Maintenance/CVE unverified | Potentially large; startup/perf risk | Transitive deps unknown | Phased in-house symbolic subset or other approved engine | Yes — differential with SymPy dev-time (if licensed) | CANDIDATE — high governance risk until license verified; do not embed without Director approval |
| **SymPy** (dev-time oracle) | Symbolic reference computations, differential testing | **PENDING VERIFICATION** (commonly reported BSD-3-Clause; verify) | Not intended for Android runtime | Active project reportedly; version pin required | Dev machine only | Python dependencies; must be license-reviewed if installed later | Hand-derived expected values; alternative oracle | Oracle itself is not ground truth; cross-check with multiple sources | CANDIDATE — dev-time only, pending license verification; **NOT INSTALLED** |
| **mpmath** (dev-time oracle) | High-precision numeric reference computations | **PENDING VERIFICATION** (commonly reported BSD-3-Clause; verify) | Not intended for Android runtime | Version pin required | Dev machine only | Depends on SymPy optionally? verify actual dependency graph | Python `decimal`/hand values for limited checks | Yes, but oracle errors possible | CANDIDATE — dev-time only, pending license verification; **NOT INSTALLED** |
| **Kotlin standard library / kotlinx.coroutines** | Language runtime, coroutines for cancellation/structured concurrency | **PENDING VERIFICATION** (commonly reported Apache-2.0; verify) | Standard Android/Kotlin stack; versions chosen P02 | JetBrains-maintained; version updates with Kotlin plugin | Standard | Kotlin stdlib bundled by toolchain | Required for chosen Kotlin direction | Coroutine cancellation tests (not math verification) | CANDIDATE — expected foundational dependency of Android phase; versions/license review at P02 |

### 3.3 Android platform libraries

| Candidate | Intended purpose | License status | Transitive implications | Size/perf | Notes | Status |
|---|---|---|---|---|---|---|
| **AndroidX Core / Activity / Lifecycle / ViewModel / Compose UI / Material 3 / Foundation / Runtime** | Native Android UI, lifecycle, UDF state holders | **PENDING VERIFICATION** (commonly reported Apache-2.0; verify POMs/licenses at P02) | Kotlin stdlib, collection, annotation libraries; exact graph to be recorded at P02 | Compose runtime adds APK size; baseline profiles/R8 expected; measure at P02/P13 | Versions must be compatible with installed JDK 17/SDK and official docs; not selected here | CANDIDATE — pending verification at P02 |
| **Room** (runtime/ktx/compiler via KSP) | Structured local persistence (history/notebook) with schema/migrations | **PENDING VERIFICATION** | KSP/annotation processing, SQLite bindings, transitive libs | Small runtime; KSP compile-time; codegen review | Alternatively DataStore/custom validated JSON; decide P02/P04 | CANDIDATE |
| **DataStore (Preferences/Typed)** | Typed key-value settings persistence | **PENDING VERIFICATION** | Coroutines/protobuf (typed) | Small; async | Good for settings; not ideal for large history | CANDIDATE |
| **JUnit 4 / JUnit 5 (JUnit Jupiter)** | JVM unit tests | **PENDING VERIFICATION** (versions have different licenses; verify selected artifact) | Test-only; engine/API modules | Test-only; not shipped in APK | Choose at P02/P03; Android instrumentation uses runner | CANDIDATE |
| **Kotest** | Kotlin test assertions / property-based testing (if property module used) | **PENDING VERIFICATION** | Test-only; multi-platform artifacts | Test-only; not shipped | Alternative: JUnit + kotest-property or custom generators | CANDIDATE |
| **Turbine / MockK / Robolectric etc.** | Optional test utilities | **PENDING VERIFICATION** | Test-only | Test-only | Not approved; only if justified | NOT EVALUATED |

### 3.4 Recognition / OCR candidates (P11 only; no paid APIs)

| Candidate | Intended purpose | License status | Risks / notes | Status |
|---|---|---|---|---|
| Tesseract (local OSS OCR) | Local text/printed math OCR | **PENDING VERIFICATION** | Accuracy for math notation limited; native library size; training data licenses separately verified; offline-only | CANDIDATE — requires P11 feasibility study |
| Google ML Kit Digital Ink / Text Recognition | On-device handwriting/text recognition | **PROPRIETARY / Google Play services terms — PENDING LEGAL REVIEW** | Not open source; may require Play services dependencies, model downloads/updates, data-processing terms; must verify offline availability, permission/privacy, and license compatibility with zero-paid/open policy; do not assume free-of-conditions | CANDIDATE — requires explicit Director approval and privacy/legal review before any integration |
| Android platform handwriting APIs | OS-provided recognition where available | **PENDING VERIFICATION** (platform terms/version availability) | Device/API-level variance | CANDIDATE — explore at P11 |
| Custom on-device model | Local math symbol recognition | Build cost high; license of any datasets/models must be verified | No paid infrastructure | Only if justified by P11 research |

### 3.5 Educational / Tutor / adaptive candidates (P10–P11 only; none selected or approved)

| Candidate | Intended purpose | License/platform status | Constraints | Status |
|---|---|---|---|---|
| Android platform `TextToSpeech` (optional local voices) | Optional read-aloud explanations/prompts for accessibility/learning | **PENDING VERIFICATION** — platform terms/API behavior/available offline voices vary by device | No external service or text upload; verify actual offline voice behavior and privacy before enabling; optional and disabled if unavailable; no paid voice API | CANDIDATE — P10 decision only |
| Local bundled fonts for UI/math notation (if any) | Consistent bilingual/RTL typography without network requests | **PENDING VERIFICATION** — licenses/attribution of any font files must be verified from authoritative source | No runtime font downloads; system fonts fallback; legacy Google Fonts link not approved; bundle license notices | CANDIDATE — P04 decision only |
| Document/worksheet export (future) | Teacher worksheets/answer keys/notebook export | **PENDING VERIFICATION** — evaluate Android platform PDF/print APIs or a third-party library only if actually needed | Strictly local, no hidden network, bounded memory/file validation; no dependency chosen now | CANDIDATE — P10 decision only |
| Deterministic local classification/strategy/explanation/practice code | Tutor and adaptive capabilities | Project-owned implementation once P06/P10/P11 approved; no third-party AI dependency | Pure Kotlin/JVM rules backed by kernel traces; no LLM, no AI SDK, no model download, no paid API, no telemetry | POLICY DIRECTION — not implemented |

**Prohibited outright for educational/adaptive capabilities:** LLM weights or runtimes (including DeepSeek, Nemotron, or any generative model), remote AI/tutoring/OCR APIs, paid speech/translation services, adaptive SDKs with tracking/accounts, and cloud sync/classroom SaaS. No unrestricted conversational capability may be advertised.

### 3.6 Build tooling present locally (inventory, not product dependencies)

| Tool | Observed local version | Notes |
|---|---|---|
| Git | 2.54.0.windows.1 | Installed; workspace not a repo |
| JDK (Eclipse Adoptium Temurin) | 17.0.18+8 (2026-01-20) | `JAVA_HOME` set |
| Android SDK | `D:\Development\Android\Sdk`; cmdline-tools 23.0; platform-tools adb 1.0.41 (37.0.1); platforms android-35/36/36.1/37.0; build-tools 34.0.0/35.0.0/36.0.0/36.1.0/37.0.0; emulator.exe absent in SDK listing | `ANDROID_HOME` set; `ANDROID_SDK_ROOT` unset; adb/sdkmanager not on PATH |
| Android Studio | 2025.3.4 (AI-253.32098.37.2534.15336583) | Installed; `studio64`/`gradle`/`kotlinc` not on PATH |
| Gradle | Not on PATH; cached wrapper distribution `gradle-9.4.1-bin` in user `.gradle\wrapper\dists` | Use project Gradle wrapper at P01/P02; AGP compatibility must be verified then |
| Node.js / npm | v24.15.0 / 11.12.1 | Used for audit harness only |
| Python / pip | 3.15.2 | Used for read-only syntax/runtime audit; no packages installed |
| GitHub CLI | installed (`gh.exe`) | Not authenticated/used for any publication; workspace not a repo |

License texts for these tools were not fetched in P00/P01; their use is as pre-installed local tools (no installation/upgrade performed). Before distributing build outputs, Gradle plugin/tooling licenses may create notice obligations (e.g., Apache-2.0 NOTICE for build plugins if applicable) — verify at P02/P14. Distribution obligations for shipped runtime libraries must be recorded in release notices.

**P01 tool/repository note:** Git 2.54.0.windows.1 and GitHub CLI 2.104.0 (authenticated to the verified Director account) were used only for local baseline/private publication; neither is shipped in the product. Workspace `D:\Job\calculator` is now a local Git repository with private remote `SuperPower-Calculator`, branch `main`. No Gradle/kotlinc/package dependency was installed, no emulator/system image was downloaded, no shared cache/toolchain was modified, and no GitHub Actions workflow or paid feature was used. See `docs/continuity/CALCULATOR_CONTINUE_CHAT.md` §J/§L/§Q and the Mission 02 report.

---

## 4. Evaluation Checklist (To Complete Before Any Approval)

For each candidate, record in this file:

- [ ] Authoritative license text URL/commit/checksum inspected (date, reviewer).
- [ ] Transitive dependency list + licenses (from resolved dependency graph, not guesses).
- [ ] Distribution obligations (NOTICE, attribution, source offer, dynamic-link implications).
- [ ] Android minSdk compatibility and desugaring needs; method/field count; APK size delta measured on release build.
- [ ] Maintenance signals (last release, issue responsiveness, bus factor); no paid-only support required.
- [ ] Security: advisory history reviewed; no known critical/high unresolved; no telemetry/network behavior; permissions added by library manifest audited via merged manifest.
- [ ] Performance benchmark on authorized physical target device class (no emulator).
- [ ] Replacement/mitigation path recorded.
- [ ] Independent verification approach (hand cases, property tests, oracle) recorded.
- [ ] Director approval recorded in continuity Decision Register (especially copyleft/proprietary).

---

## 5. Current Approval State

| Category | Provisional (P02 Foundation — Pending Director Ratification) | Rejected | Pending |
|---|---|---|---|
| Runtime third-party libraries | P02 AndroidX Compose / Activity / Lifecycle / Kotlin stdlib baseline (81 resolved components, all Apache-2.0 POMs, 0 OSV advisories; Apache-2.0 distribution notice review due at P14) | None | BigInteger/BigDecimal technical eval; Apfloat; Hipparchus; Symja; Room/DataStore |
| Paid/commercial/cloud SDKs/APIs | None (prohibited by policy) | Any paid/metered service or trial requiring billing | — |
| Dev-time oracles | None installed | Commercial AI/math APIs | SymPy; mpmath |
| Test libraries | `junit:junit:4.13.2` (EPL-1.0, PGP-verified, test-only) + `hamcrest-core:1.3` (BSD-3-Clause) | — | Kotest; Compose UI test libs |
| Recognition | None | Paid OCR APIs | Tesseract; ML Kit; platform handwriting APIs |
| Educational/adaptive runtime | None; deterministic local rules only when approved | LLM/AI models, external AI APIs, paid speech/translation, tracking SDKs, cloud sync/classroom SaaS | Platform TTS; local fonts; worksheet export (all pending, P04/P10) |
| GitHub repository/CI services | None paid; private repo/local Git uses existing tools | Paid GitHub security/CI/storage products, Actions workflows | Future optional CI only if separately authorized |

**No new dependency download or installation is authorized by this document.** P02 foundation dependencies were resolved strictly offline from the pre-existing local cache; Mission 04 added zero dependencies and made zero financial commitments.

## Mission 06 prelaunch decisions — 2026-12-19 (D-44/D-45/D-48)

- **Plugin reuse:** use `pluginManager.apply("org.jetbrains.kotlin.jvm")` in each new pure JVM module from root's existing KGP 2.1.0 classpath. `gradle/verification-metadata.xml` at `53c24badd8aab5e44748398253f910269dc65481` lines 2135–2142 pins the `gradle85.jar` and module metadata. Upstream Kotlin v2.1.0 source declares the JVM plugin in the same implementation artifact (https://github.com/JetBrains/kotlin/blob/v2.1.0/libraries/tools/kotlin-gradle-plugin/build.gradle.kts#L361-L365). No new marker is required by this mechanism; no new pin, lock or version is claimed. Current local descriptor/hash/resolution NOT RUN; new module locks must be generated only from actual verified resolution.
- **CVE-2026-53914 / GHSA-r937-wjx7-w2jp (CWE-502):** affected KGP `<2.4.20-Beta1`, current 2.1.0 affected; GHSA/CNA 6.7 Medium `CVSS:3.1/AV:L/AC:H/PR:H/UI:N/S:C/C:H/I:L/A:L`; NVD-derived secondary record 9.8 Critical `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H`. Record separately, use 9.8 for conservative triage, no averaging. Direct NVD retrieval did not return readable content. The pre-P04 audit corrected the provenance of the reported 9.8 assessment to NVD-derived secondary corroboration. Sources: https://github.com/advisories/GHSA-r937-wjx7-w2jp and https://nvd.nist.gov/vuln/detail/CVE-2026-53914. Advisory-linked fix https://github.com/JetBrains/kotlin/commit/bf51df665b458fda7c3eaf436c4d88dc119d7ec6 restricts KAPT incremental-cache deserialization (KT-86604). D-45 conditional BOUNDED_OFFLINE_ACCEPT only after actual KAPT trigger exclusion and observed offline/cache/integrity controls per order §4.B/5.1. No patch, no general security waiver; release gate OPEN. Prior offline-only mitigation language is superseded. Actual local controls NOT RUN by Architecture Authority.
- Mission 04's 16 affected build-tool components are historical grouped evidence, not an enumerated 16-ID list. Reconcile actual graph and available primary advisories; do not invent IDs or claim fresh exhaustive scan. Material unresolved exposure still blocks affected execution. No changes to artifact pins, lockfiles, toolchain or dependency versions in prelaunch review.

## Mission 06 execution record — 2026-12-19

**New dependencies:** none. The three new modules resolve `kotlin-stdlib:2.1.0` with `annotations:13.0` at runtime and add `junit:4.13.2` with `hamcrest-core:1.3` for tests, all already pinned. Each has its own `gradle.lockfile`. `gradle/verification-metadata.xml`, the app and settings lockfiles and the version catalog are unchanged; strict verification passed in every invocation; no file was added to the shared `modules-2/files-2.1` cache. Arithmetic is the JDK's `java.math.BigInteger`/`BigDecimal` under the project's own `Rational`; no math library was adopted. OSV `querybatch` for those four coordinates returned no advisory.

**Plugin reuse (D-44), observed:** the cached `kotlin-gradle-plugin-2.1.0-gradle85.jar` (SHA-256 `caafc71157634bf7864f44026f5a63d256881c1cd9711456325266a53bafe728`) and its module file (`0a846b51225d2a0443f005316cbb1318591f5855ae6e955f7860c25bee9d2b17`) equal the pins, and the jar declares `org.jetbrains.kotlin.jvm`.

**Build-tool advisories (D-48):** Mission 04's list was recovered from its local, uncommitted `tmp/m04-verify/m04-osv-advisories.json` (SHA-256 `059bc8f38993a0a013e82f6d71511f46f3ddd88b319872efcbbd6b55cdade638`): 16 components, 62 entries, 61 distinct IDs. All 61 records were retrieved from `https://api.osv.dev/v1/vulns/<ID>`. A fresh `querybatch` of all 354 components pinned in `gradle/verification-metadata.xml` (2026-12-19T18:09:50Z) returned the same 16 components, 62 entries and 61 distinct IDs, with none added or missing. Letters are the GitHub severity (C critical, H high, M moderate, L low). "Not applicable" speaks only for these offline runs; none of these components is shipped in the app, and none is patched.

| Component | Advisories | Reachability in this build | Disposition |
|---|---|---|---|
| `guava:32.0.1-jre` | GHSA-xxph-c9ww-hj94 (H) | Triggered by parsing untrusted data. The build read only repository files and checksum-verified dependencies. | BOUNDED_OFFLINE_ACCEPT |
| `protobuf-java:3.22.3` | GHSA-735f-pc8j-v9w8 (H) | Triggered by parsing untrusted data. The build read only repository files and checksum-verified dependencies. | BOUNDED_OFFLINE_ACCEPT |
| `commons-io:2.13.0` | GHSA-78wr-2p64-hpwj (H) | Triggered by parsing untrusted data. The build read only repository files and checksum-verified dependencies. | BOUNDED_OFFLINE_ACCEPT |
| `netty-codec:4.1.93.Final` | GHSA-3p8m-j85q-pgmj (M), GHSA-558v-64gr-wgg4 (H), GHSA-mj4r-2hfc-f8p6 (H) | Triggered by network input. Every run was `--offline`; no server or client was started. | NOT_APPLICABLE_OFFLINE_BUILD |
| `netty-codec-http:4.1.93.Final` | GHSA-38f8-5428-x5cv (M), GHSA-4mp9-239f-g9hg (M), GHSA-57rv-r2g8-2cj3 (H), GHSA-5jpm-x58v-624v (M), GHSA-6cqp-g7gg-8hr5 (M), GHSA-6jqx-86gh-f27w (H), GHSA-84h7-rjj3-6jx4 (M), GHSA-8c42-7qj2-3j46 (M), GHSA-f6hv-jmp6-3vwv (H), GHSA-fghv-69vj-qj49 (L), GHSA-gcjf-9mgh-3p7g (M), GHSA-hvcg-qmg6-jm4c (M), GHSA-jppx-w49h-x2qq (H), GHSA-m4cv-j2px-7723 (M), GHSA-mvh2-crg5-v77c (H), GHSA-pwqr-wmgm-9rr8 (H), GHSA-q4f6-jm68-57ww (M), GHSA-v8h7-rr48-vmmv (M), GHSA-xxqh-mfjm-7mv9 (M) | Triggered by network input. Every run was `--offline`; no server or client was started. | NOT_APPLICABLE_OFFLINE_BUILD |
| `netty-codec-http2:4.1.93.Final` | GHSA-563q-j3cm-6jxm (M), GHSA-5x3r-wrvg-rp6q (M), GHSA-93wv-jw9v-4972 (H), GHSA-c2gf-v879-257j (M), GHSA-c69g-56f8-xwqj (M), GHSA-f6hv-jmp6-3vwv (H), GHSA-prj3-ccx8-p6x4 (H), GHSA-w9fj-cfpg-grvv (H), GHSA-xpw8-rcwv-8f8p (H) | Triggered by network input. Every run was `--offline`; no server or client was started. | NOT_APPLICABLE_OFFLINE_BUILD |
| `netty-common:4.1.93.Final` | GHSA-389x-839f-4rhx (M), GHSA-xq3w-v528-46rv (M) | Windows denial of service through a planted `\etc\os-release` or `\usr\lib\os-release`; both verified absent on C: and D:. | NOT_APPLICABLE_OFFLINE_BUILD |
| `netty-handler:4.1.93.Final` | GHSA-3qp7-7mw8-wx86 (H), GHSA-4g8c-wm8x-jfhw (H), GHSA-6mjq-h674-j845 (M), GHSA-c4c3-7fpv-j4q5 (C), GHSA-c653-97m9-rcg9 (H), GHSA-fccg-mwvh-qqg4 (M), GHSA-x4gw-5cx5-pgmh (H) | Triggered by network input. Every run was `--offline`; no server or client was started. | NOT_APPLICABLE_OFFLINE_BUILD |
| `netty-handler-proxy:4.1.93.Final` | GHSA-45q3-82m4-75jr (L) | Triggered by network input. Every run was `--offline`; no server or client was started. | NOT_APPLICABLE_OFFLINE_BUILD |
| `commons-compress:1.21` | GHSA-4265-ccf5-phj5 (M), GHSA-4g9r-vxhx-9pgx (M) | Triggered by parsing untrusted data. The build read only repository files and checksum-verified dependencies. | BOUNDED_OFFLINE_ACCEPT |
| `httpclient:4.5.6` | GHSA-7r82-7xv7-xcpj (M) | Triggered by network input. Every run was `--offline`; no server or client was started. | NOT_APPLICABLE_OFFLINE_BUILD |
| `jose4j:0.9.5` | GHSA-3677-xxcr-wjqv (H) | Triggered by network input. Every run was `--offline`; no server or client was started. | NOT_APPLICABLE_OFFLINE_BUILD |
| `bcpkix-jdk18on:1.77` | GHSA-4cx2-fc23-5wg6 (M), GHSA-wg6q-6289-32hp (M) | Triggered by untrusted certificates, directory queries, GOST use or remote timing. The selected tasks sign nothing and contact nothing. | NOT_APPLICABLE_OFFLINE_BUILD |
| `bcprov-jdk18on:1.77` | GHSA-4h8f-2wvx-gg5w (M), GHSA-574f-3g2m-x479 (C), GHSA-67mf-3cr5-8w23 (M), GHSA-8xfc-gm6g-vgpv (M), GHSA-9pwp-9qqc-pr26 (C), GHSA-c3fc-8qff-9hwx (M), GHSA-m44j-cfrm-g8qc (M), GHSA-p93r-85wp-75v3 (H), GHSA-qp49-qgx5-5m26 (H), GHSA-v435-xc8x-wvr9 (M) | Triggered by untrusted certificates, directory queries, GOST use or remote timing. The selected tasks sign nothing and contact nothing. | NOT_APPLICABLE_OFFLINE_BUILD |
| `jdom2:2.0.6` | GHSA-2363-cqg2-863c (H) | Triggered by parsing untrusted data. The build read only repository files and checksum-verified dependencies. | BOUNDED_OFFLINE_ACCEPT |
| `kotlin-gradle-plugin:2.1.0` | GHSA-r937-wjx7-w2jp (M) | CVE-2026-53914, see below. KAPT/KSP absent from configuration and task graph. | BOUNDED_OFFLINE_ACCEPT |

**CVE-2026-53914 — BOUNDED_OFFLINE_ACCEPT for Mission 06 only; affected KGP 2.1.0 retained; KAPT trigger excluded by inspected configuration and task graph; required cache/integrity controls observed; residual local supply-chain and other attack paths not universally excluded; patch/release gate OPEN.** Controls observed on every invocation: `--offline --no-daemon --no-build-cache --no-configuration-cache --dependency-verification=strict -Pkotlin.incremental=false`, and an observer script that fails the build if a KAPT or KSP task is selected. Severities are recorded as in the prelaunch section above (GHSA 6.7 Medium; NVD 9.8 Critical, used for triage).

**Extension for closure 06A (Director launch, 2026-12-19):** the same disposition and controls applied to that closure's three Gradle runs only. Pins, lockfiles and verification metadata are unchanged, so the recorded advisory evidence was reused without a new scan. Patch/release gate remains **OPEN**; any later build needs a new disposition.

**Extension for follow-up 06A-FINAL (Director launch, 2026-12-19):** the same disposition and controls applied to that follow-up's five math-module Gradle runs only. Pins, lockfiles and verification metadata are unchanged and no dependency artifact was added to the cache. Patch/release gate remains **OPEN**; any later build needs a new disposition.

Residual for every row: a local attacker able to write the workspace or the shared Gradle cache is outside these controls, and Gradle signature verification remains disabled. **Release gate: OPEN.**

## Pre-P04 audit (2026-12-19 UTC)

Each of the 598 pinned entries matched local SHA-256 bytes across 354 components. The existing Gradle 8.9 graph, locks, verification pins and declared toolchain were retained. The historical OSV register contains 16 build-tool rows, 62 advisory-component associations and 61 distinct IDs. The Mission 04 runtime/test result is historical. The pre-P04 audit refreshed the material KGP advisory and did not run a new full OSV scan.

For this mission only, the selected offline internal JVM tasks met the conditions for `BOUNDED_OFFLINE_ACCEPT`. The affected KGP is still 2.1.0. Configuration, processor classpaths and the selected task graph excluded KAPT/KSP, and the offline/cache/cleanup guard was observed on every invocation. GHSA/CNA 6.7 was verified directly. NVD 9.8 is carried from secondary evidence in the binding order and used for triage. The patch and release gates remain OPEN. Renew Director disposition before another mission invokes Gradle. [Upstream advisory](https://github.com/advisories/GHSA-r937-wjx7-w2jp). [Pre-P04 evidence](../reports/CAL-SOVEREIGN-PRE-P04-FINAL-AUDIT-REPORT.md).

## P04 first-slice implementation (`CAL-P04-NEON-IMPLEMENTATION-07B`, 2026-12-20)

- **New external dependencies / versions:** **None.** `:core:designsystem` applies `com.android.library`, `org.jetbrains.kotlin.android`, and `org.jetbrains.kotlin.plugin.compose` imperatively from the already-pinned AGP `8.7.3` / KGP `2.1.0` root classpath (zero new plugin marker coordinates).
- **Lockfiles & verification metadata:** Under explicit Director targeted lock-writing authorization, `core/designsystem/gradle.lockfile` was generated offline (`100` locked coordinates; `100/100` already present in `gradle/verification-metadata.xml` and `app/gradle.lockfile`). `gradle/verification-metadata.xml` (`598/598` cached SHA-256 re-verified), `app/gradle.lockfile`, `settings-gradle.lockfile`, and all `:math:*` lockfiles remain byte-unchanged.
- **CVE-2026-53914 (`GHSA-r937-wjx7-w2jp`):** Director-authorized conditional `BOUNDED_OFFLINE_ACCEPT` applied solely to 07B's local offline JVM/lint/internal-debug-APK invocations (KAPT/KSP excluded from configuration and selected task graphs; offline/no-cache/no-incremental/cleanup-guard markers observed on every run). Patch gate, API 36+ upgrade, `<verify-signatures>true</verify-signatures>`, and fresh full OSV scan remain **OPEN / NOT RUN**. [07B report](../reports/CAL-P04-NEON-IMPLEMENTATION-07B-REPORT.md).

## P04 07B-FINAL bounded build disposition (2026-12-20)

No dependency, toolchain or lock graph change. All 598 existing artifact pins matched local bytes and the selected offline tasks excluded KAPT/KSP and annotation processing. The Director's authorization covered only the guarded internal qualification through the single debug APK. It expires at this handoff. CVE-2026-53914 patch, API 36+, Gradle signature enforcement and fresh full advisory review remain open. [Execution evidence](../reports/CAL-P04-NEON-IMPLEMENTATION-07B-FINAL-REPORT.md).

## CAP-10 advisory reconciliation — 2026-12-25 (no disposition granted)

**Status: OPEN. No advisory below is accepted for any future run. A Director decision is required before any Gradle invocation.** Evidence is local under `tmp/p05-b1-cap10-evidence/` (`advisories/summary.json`, `advisories/requests.json`, raw responses, `advisories-supplement/`); its digests are in the CAP-10 report. Only public coordinates, versions and advisory identifiers were sent.

### Pinned components

All 354 components and 598 pins of `gradle/verification-metadata.xml` (SHA-256 `cd26d0c1353c86d2b7eee63fb431ae7b8eaa653b7da68b711f78c91083b4177e`) were queried against OSV at 2026-12-25T20:42Z. No query failed. Result: the same 16 components, now 63 advisory-component associations and 62 distinct IDs (previously 62 and 61). None of the 16 appears in any of the six lockfiles, so none is on a locked runtime or test classpath; that they are build tooling is inferred from this.

One ID is new: `GHSA-cggx-vw4r-j93f` / CVE-2026-12860 on `bcprov-jdk18on:1.77` (GitHub High; NVD 5.3; fixed in 1.85), an RSA PKCS#1 signature verification flaw. Published 2026-08-03, record modified 2026-12-22. Proposed classification: not applicable, because the planned tasks verify and create no signature. None of the previous records is withdrawn or removed. The reachability reasoning of the Mission 06 table is unchanged as a proposal only; its dispositions have expired.

### Gradle 8.9 distribution — not covered by any earlier audit

The distribution is not a component of the verification metadata. GitHub's `gradle/gradle` advisories and OSV `org.gradle:gradle-core:8.9` agree: 14 distinct advisories cover 8.9 by version range (OSV lists two of them twice). Gradle 8.14.9 is outside all 14 ranges.

| Advisory | GitHub severity | Precondition | This build |
|---|---|---|---|
| GHSA-586q-8676-p43g | Critical | precompiled script plugins in `buildSrc` or an included `kotlin-dsl` build | none exists: not applicable |
| GHSA-3cfg-jpcr-gfp3 | Critical | hostile value in a version catalog | only the local, bound `libs.versions.toml`, no imported catalog, no `*/` or `\u`: not applicable |
| GHSA-882j-w269-vr32 | High | `includeModule` content filter | only `includeGroupByRegex` is used: not applicable |
| GHSA-99wf-vhq9-wm2x | High | TestKit | not used: not applicable |
| GHSA-7f7r-77ff-fr6f | High | transitive snapshot dependency | no snapshot pinned, locked or cached: not applicable |
| GHSA-4mf6-7pm2-6wm8 | High | SFTP repository | none: not applicable |
| GHSA-mqwm-5m85-gmcv, GHSA-w78c-w6vf-rw82, GHSA-j5m7-59rp-24f5 | High | repository contact that fails | `--offline`: not applicable |
| GHSA-gqrr-4j89-5267 | High | `org.gradle.daemon.registry.base` set by the project | not set, properties are bound: not applicable |
| GHSA-35pj-rg5r-8rpv | High | first creation of `daemon/8.9` observed by another local user | the directory already exists: precondition not met now |
| GHSA-pcp8-98xm-c6pr | High | stale registry entry and another local user on its port | **needs a hostile local principal**; whether single-use mode skips the registry is unverified |
| GHSA-xwqc-3h47-hg64 | High | local process reaches the daemon's loopback port | **reachable by a local principal while any stage runs** |
| GHSA-mvvg-497x-hmj8 | High | local process wins a worker connection | **reachable by a local principal while workers start (stage 5)** |

The harness cannot exclude a hostile local principal. The choices are a bounded acceptance that requires no other user or untrusted process on the machine during a stage, or an authorized upgrade to 8.14.9 or later. Upgrading Gradle alone leaves the fully supported range of KGP 2.1.0 (up to 8.10).

### CVE-2026-53914 / GHSA-r937-wjx7-w2jp

Retrieved directly on 2026-12-25 from the CVE record, GitHub and NVD: CWE-502, "unsafe deserialization in the build cache metadata", affected before 2.4.20. Scores are recorded separately: JetBrains/GitHub **6.7 Medium** `CVSS:3.1/AV:L/AC:H/PR:H/UI:N/S:C/C:H/I:L/A:L`; NVD's own analysis **9.8 Critical** `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H` (earlier records here called it secondary). CISA SSVC: no known exploitation, not automatable, total technical impact.

The fix commit linked by GitHub (`bf51df665b458fda7c3eaf436c4d88dc119d7ec6`, KT-86604) changes only `kapt-base`, restricting what is deserialized from the KAPT incremental cache. In this build no annotation-processing artifact is pinned or cached, and no KAPT base class is in any of the 187 pinned jars or the distribution jars. With offline, strict verification and unchanged pins, the vulnerable code cannot be loaded at configuration or execution time. This rests on the linked commit being the whole fix. KGP 2.1.0 is **not patched**; a stable fixed line exists (2.4.20 and 2.4.21, documented as supporting Gradle 7.6.3–9.7.0 and AGP 8.5.2–9.3.1).

## CAP-12 advisory refresh — 2026-12-28 (no disposition granted)

Public coordinates only were sent to the OSV database. Full results and the machine-readable
register are summarized in the [CAP-12 report](../reports/CAL-P05-B1-CAP12-FOCUSED-REMEDIATION-REPORT.md);
`gradle/qualification/p05-b1-advisory-register.json` lists the 98 advisories an order now binds.

- Pinned graph: 354 components, 598 pins; 16 affected components and 62 IDs, unchanged. All are build tools.
- **First audit of libraries bundled in the Gradle 8.9 distribution:** 140 third-party JARs, 151 coordinates,
  11 affected (jackson-core, jackson-databind, guava, commons-lang, commons-lang3, eddsa, bcpg, bcprov,
  plexus-utils, JGit, jsoup), 29 IDs. Applicability to this build was not assessed.
- `org.gradle:gradle-core:8.9`: 16 advisories, unchanged.
- No dependency, pin, lockfile or distribution changed. The recommendation to move to Gradle 8.14.9 and
  Kotlin 2.4.21 is in the [decision package](../reports/CAL-P05-B1-CAP12-TOOLCHAIN-DECISION-PACKAGE.md)
  and is not approved.

## Release runtime inventory — 2026-12-29 (review pending)

[SBOM](../release/SBOM-release-runtime.cdx.json): 81 components in `releaseRuntimeClasspath`, all Apache-2.0;
55 ship a file and carry its pinned SHA-256. No shipped artifact contains a NOTICE or LICENSE file, so the
Apache-2.0 text has to be added to the app before release (P14).

Gradle pins the `.module` file rather than the POM for 72 of them. Their cached POMs matched the publisher's
checksum over HTTPS (70 SHA-256, 2 SHA-1) and are recorded in `tools/release/release-pom-pins.json`.
No dependency, pin in `verification-metadata.xml` or lockfile changed.
