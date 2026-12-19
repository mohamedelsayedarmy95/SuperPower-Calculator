# DEPENDENCY AND LICENSE REGISTER

**Document ID:** DEP-REG-001  
**Mission:** CAL-SOVEREIGN-FOUNDATION-01; zero-cost/educational dependency constraints consolidated under CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01); **P02 foundation dependencies verified under CAL-SOVEREIGN-ANDROID-FOUNDATION-03**  
**Status:** Policy + P02 verified dependencies recorded. **Dependencies resolved from cache; integrity pins recorded; upstream provenance and full transitive license/advisory review remain PARTIAL.** All license statuses below reflect P02 verification effort; unresolved items remain `PENDING VERIFICATION`.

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

## 2.1 P02 Verified Direct Dependencies (Installed in Foundation Build)

The following direct dependencies were declared in `app/build.gradle.kts` via version catalog `gradle/libs.versions.toml`, resolved offline from existing cache, locked via `gradle.lockfile`, and verified against authoritative checksums (Google Maven SHA-256 for AndroidX, Maven Central SHA-1 for JUnit). License statuses reflect P02 verification from artifact POMs and upstream project documentation.

| Dependency (GAV) | Version | Purpose | License (verified from POM/project) | Checksum source | Transitive implications | Status |
|---|---|---|---|---|---|---|
| `androidx.activity:activity-compose` | 1.9.3 | Compose Activity integration (ComponentActivity, setContent) | Apache-2.0 | Google Maven SHA-256 | activity, activity-ktx, lifecycle-runtime, lifecycle-viewmodel, lifecycle-viewmodel-savedstate, savedstate, annotation | VERIFIED_COMPATIBLE |
| `androidx.compose.ui:ui` | 1.7.6 (via BOM) | Core Compose UI toolkit | Apache-2.0 | Google Maven SHA-256 | ui-geometry, ui-graphics, ui-text, ui-unit, ui-util, annotation, collection, lifecycle-runtime, runtime, runtime-saveable | VERIFIED_COMPATIBLE |
| `androidx.compose.foundation:foundation-layout` | 1.7.6 (via BOM) | Layout primitives (Column, Row, Box, modifiers) | Apache-2.0 | Google Maven SHA-256 | foundation, animation-core, runtime, ui, ui-geometry, ui-graphics, ui-text, ui-unit, collection | VERIFIED_COMPATIBLE |
| `androidx.compose.material3:material3` | 1.3.1 (via BOM) | Material 3 components (Surface, Text, Typography, ColorScheme) | Apache-2.0 | Google Maven SHA-256 | material-icons-core, material-ripple, compose-bom, foundation, foundation-layout, runtime, ui, ui-graphics, ui-text, ui-unit, annotation | VERIFIED_COMPATIBLE |
| `androidx.lifecycle:lifecycle-runtime-ktx` | 2.8.7 (constraint) | Align lifecycle atomic group to fully cached patch (activity-compose pulls 2.8.3) | Apache-2.0 | Google Maven SHA-256 | lifecycle-runtime, lifecycle-common, lifecycle-common-java8, lifecycle-livedata-core, lifecycle-process, lifecycle-runtime-compose, lifecycle-viewmodel, lifecycle-viewmodel-ktx, lifecycle-viewmodel-savedstate, annotation | VERIFIED_COMPATIBLE (constraint only; not directly used) |
| `junit:junit` | 4.13.2 | JVM unit testing (testImplementation only) | EPL-1.0 | Maven Central SHA-1 + local SHA-256 | hamcrest-core 1.3 (BSD-3-Clause) | VERIFIED_COMPATIBLE (test-only, not in APK) |

**Compose BOM:** `androidx.compose:compose-bom:2024.12.01` (manages Compose 1.7.6 / Material3 1.3.1 versions).

**Kotlin/AGP/Plugin dependencies (buildscript/classpath):**
- `com.android.application` (AGP) 8.7.3 — Apache-2.0 — Google Maven SHA-256
- `org.jetbrains.kotlin.android` 2.1.0 — Apache-2.0 — Gradle Plugin Portal SHA-1 + local SHA-256
- `org.jetbrains.kotlin.plugin.compose` 2.1.0 — Apache-2.0 — Gradle Plugin Portal SHA-1 + local SHA-256
- Gradle wrapper 8.9 — Apache-2.0 — Official distribution SHA-256 verified (`gradle-8.9-wrapper.jar` SHA-256 `498495120A03B9A6AB5D155F5DE3C8F0D986A449153702FB80FC80E134484F17`)

---

## 2.2 P02 Verified Transitive Dependency Summary (Supply-Chain Verification)

Full verification metadata: `gradle/verification-metadata.xml` (598 entries, 354 components).
Lockfiles: `app/gradle.lockfile`, `settings-gradle.lockfile`.

| Category | Components | Artifacts | Verification Result |
|---|---|---|---|
| AndroidX (activity, annotation, compose.*, core, lifecycle, etc.) | ~150 | ~300 | **PASS** — Google Maven SHA-256 matched |
| Kotlin (stdlib, stdlib-jdk7/8, reflect, compiler-embeddable, gradle-plugin, kotlinx.coroutines, etc.) | ~40 | ~80 | **590/598 PASS** — 8 artifacts (`kotlin-stdlib`, `kotlin-stdlib-jdk7`, `kotlin-stdlib-jdk8`, `kotlin-reflect` at 1.9.20: 4 jars + 4 poms) lack official `.sha256`/`.sha1` endpoints on Maven Central (404); recorded as `NO_OFFICIAL_CHECKSUM` limitation. Local SHA-256 matches verification metadata. |
| AGP / Android tools (gradle, builder, aapt2, lint, sdk-common, analytics, utp, etc.) | ~30 | ~60 | **PASS** — Google Maven SHA-256 matched |
| Google libraries (guava, protobuf, grpc, errorprone, dagger, gson, flatbuffers, tink, etc.) | ~30 | ~60 | **PASS** — Google Maven SHA-256 / Maven Central SHA-1 matched |
| Apache / third-party (commons-codec, httpcomponents, commons-compress, etc.) | ~20 | ~40 | **PASS** — Maven Central SHA-1 matched |
| JUnit / Hamcrest | 2 | 4 | **PASS** — Maven Central SHA-1 (JUnit) + local SHA-256 matched |

**Limitation:** 8 transitive Kotlin 1.9.20 artifacts reportedly returned 404 for queried checksum endpoints; absence of other authoritative evidence is not established. They were resolved from the existing shared cache; local file SHA-256 matches the generated verification metadata. No dependency verification was weakened to accommodate them.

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

| Category | Approved | Rejected | Pending |
|---|---|---|---|
| Runtime third-party libraries | None | None | BigInteger/BigDecimal technical eval; Apfloat; Hipparchus; Symja; AndroidX stack |
| Paid/commercial/cloud SDKs/APIs | Prohibited by policy | Any paid/metered service or trial requiring billing | — |
| Dev-time oracles | None installed | Commercial AI/math APIs | SymPy; mpmath |
| Test libraries | None | — | JUnit; Kotest |
| Recognition | None | Paid OCR APIs | Tesseract; ML Kit; platform handwriting APIs |
| Educational/adaptive runtime | None; deterministic local rules only when approved | LLM/AI models, external AI APIs, paid speech/translation, tracking SDKs, cloud sync/classroom SaaS | Platform TTS; local fonts; worksheet export (all pending, P04/P10) |
| GitHub repository/CI services | None paid; private repo/local Git uses existing tools | Paid GitHub security/CI/storage products, Actions workflows (P01) | Future optional CI only if separately authorized |

**No dependency installation is authorized by this document.** Each adoption requires the checklist and Director/Architecture Authority approval within the relevant phase. P01 installed no dependency and made no financial commitment.
