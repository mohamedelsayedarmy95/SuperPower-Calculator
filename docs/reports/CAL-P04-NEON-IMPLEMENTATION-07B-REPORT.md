# CAL-P04-NEON-IMPLEMENTATION-07B — Execution Report

## 1. Verdict and Identities

**Executor verdict: `COMPLETE` within the bounded P04 first-slice host-JVM and internal debug QA APK scope.** Independent source acceptance, visual/accessibility review, physical-device qualification, full P04 completion, and release approval remain **PENDING / NOT RUN**.

- **Executor:** Antigravity (Neon, high reasoning effort), acting directly as UI/UX & native Android implementation lead. No delegation to Sol/Codex or Claude.
- **Canonical workspace:** `D:\Job\calculator` | **Branch:** `main` | **Remote:** private `mohamedelsayedarmy95/SuperPower-Calculator`.
- **Execution date:** 2026-12-20 (Cairo / UTC).
- **Director authorizations exercised:**
  1. Launch order `docs/missions/CAL-P04-NEON-IMPLEMENTATION-07B.md` pinned to Approved HEAD `4de42c62f9573ce5c64ee52427614179c3ebfd47` / Approved Tree `04c3c647815a1371d4417738bd0469dbab814da5`, approving the Instrument design direction, visual tokens, provisional working title (`SuperPower Calculator`), bounded first implementation slice, conditional internal build-security disposition (`BOUNDED_OFFLINE_ACCEPT`), and one internal debug QA APK build.
  2. Explicit targeted lock-writing authorization granted by the Director during preflight **solely for `core/designsystem/gradle.lockfile`** (strictly offline, reusing only already-pinned external artifacts, with zero changes to `gradle/verification-metadata.xml`, `app/gradle.lockfile`, `settings-gradle.lockfile`, or `math/*/gradle.lockfile`).

| Checkpoint | Commit SHA | Tree SHA |
|---|---|---|
| Local `main` before sync (07A design candidate) | `be81131032bfdc005a82e824e217480c42849942` | `00ddab0cfeb52c1124c44c381e0c924374d3aa8e` |
| Approved launch HEAD (fast-forward target) | `4de42c62f9573ce5c64ee52427614179c3ebfd47` | `04c3c647815a1371d4417738bd0469dbab814da5` |
| Commit 1 — P04 first-slice source, lockfile & tests | `092d56e25ba26b04d04cc4e98cd110e899802044` | `8c6c0fa26252af7d1a55247e8e45fb657b61eebf` |
| Commit 2 — Documentation, ADR & continuity evidence | *Recorded by Git / `git ls-remote origin refs/heads/main`* | *Not self-embedded* |

## 2. Guarded Preflight and Synchronization

1. **Private repository visibility & Actions check (before fetch and sync):**
   - `gh repo view mohamedelsayedarmy95/SuperPower-Calculator --json nameWithOwner,visibility,isPrivate,defaultBranchRef,url` → `visibility=PRIVATE`, `isPrivate=true`, `defaultBranchRef=main`.
   - `gh api repos/mohamedelsayedarmy95/SuperPower-Calculator/actions/{permissions,workflows,runs}` → `{"enabled":false,"sha_pinning_required":false}`, `0` workflows, `0` workflow runs.
2. **Guarded fast-forward synchronization:**
   - Verified clean worktree/index on `main`, `origin` URL sanitized, `git ls-remote --exit-code origin refs/heads/main` matched `4de42c62f9573ce5c64ee52427614179c3ebfd47`.
   - `git fetch origin main`, verified `origin/main` tree `04c3c647815a1371d4417738bd0469dbab814da5`, confirmed ancestry (`git merge-base --is-ancestor HEAD origin/main` exit `0`), inspected incoming commit (3 documentation files), and ran `git merge --ff-only origin/main`.
3. **Preserved legacy files (re-verified before and after all builds):**
   - `app.js` `7A548B87CB77E70BB617AADB79E04D46CE479BF02EB06079E808F8885E332D8D`
   - `index.html` `CF207967EF0B3BD2C47F5EE02C0038274977EA196D5D5A7D045B3007BE24279C`
   - `styles.css` `29F288F215EE2D484712F608A24C20C69D9E47CFBA60869562B3E00E12FCEBFA`
   - `Untitled-1.py` `16C6F8075E9B6F426778F2BC912BDB96267826912E10E0D985739F22914A6804`

## 3. Source Diff, Allowlist Compliance, and Scope Decisions

Commit 1 (`092d56e25ba26b04d04cc4e98cd110e899802044`) modifies/creates **27 files** with **0 secret-pattern hits**:

- **Build & module graph (4 files):**
  - `settings.gradle.kts` — included `:core:designsystem`.
  - `core/designsystem/build.gradle.kts` — Android library module applying already-pinned `com.android.library`, `org.jetbrains.kotlin.android`, and `org.jetbrains.kotlin.plugin.compose` imperatively (reusing root buildscript AGP 8.7.3 & KGP 2.1.0 without new plugin markers or verification-metadata edits); transitive constraints align AndroidX versions to the exact `:app` pinned closure; `dependencyLocking { lockAllConfigurations() }`.
  - `core/designsystem/gradle.lockfile` — **Director-authorized targeted lockfile** for `:core:designsystem` (`100` locked coordinates; `100/100` already present in `gradle/verification-metadata.xml` and `app/gradle.lockfile`).
  - `app/build.gradle.kts` — linked `project(":core:designsystem")`, `project(":math:contracts")`, and `project(":math:engine-exact")` (strict dependency direction: `:app` does not depend directly on `:math:parser`).
- **`:core:designsystem` (5 files):**
  - `core/designsystem/src/main/AndroidManifest.xml` (empty `<manifest />` — zero permissions/components).
  - `core/designsystem/src/main/kotlin/com/superpowercalculator/designsystem/CalculatorTokens.kt` (all 28 Light + 28 Dark opaque Instrument ARGB tokens, sRGB luminance/contrast helper, typography, spacing/touch/motion metrics).
  - `core/designsystem/src/main/kotlin/com/superpowercalculator/designsystem/CalculatorTheme.kt` (`InstrumentTheme`, `LocalInstrumentColors`, `LocalInstrumentTypography`, `LocalReducedMotion`, selection colors).
  - `core/designsystem/src/main/kotlin/com/superpowercalculator/designsystem/CalculatorControls.kt` (outlined keys, primary action button, 48 dp text actions, dark result well, status cards with non-color geometric indicators, vector Backspace icon — zero math or persistence dependency).
  - `core/designsystem/src/test/kotlin/com/superpowercalculator/designsystem/InstrumentTokensTest.kt` (opacity check for all 56 tokens, all 36 light + 36 dark contrast pairs, touch-target and reduced-motion invariants).
- **`:app` runtime & resources (13 files):**
  - `app/src/main/java/com/superpowercalculator/app/MainActivity.kt` — edge-to-edge host, soft keyboard hidden at launch (`SOFT_INPUT_STATE_ALWAYS_HIDDEN`), `ViewModelProvider` session wiring, `onStop()` retirement hook, reduced-motion probe, user-triggered plain-text clipboard copy with localized success/failure reporting.
  - `app/src/main/java/com/superpowercalculator/app/ui/theme/Theme.kt` — bridges `SuperpowerCalculatorTheme` to `InstrumentTheme`.
  - `app/src/main/java/com/superpowercalculator/app/calculator/ExpressionEdit.kt` — immutable `ExpressionDraft`, 4096 UTF-16 preflight cap, atomic rejection of bidi/invisible controls while preserving ASCII whitespace and visible unsupported characters, surrogate-safe deletion, `validateDiagnosticSpan`, fixed `KeypadKey` ordering.
  - `app/src/main/java/com/superpowercalculator/app/calculator/ExactEngineAdapter.kt` — single `CalculatorEngine` seam over `ExactEngine`, 5-field `RequestIdentity`, `AtomicCancellationToken`, off-main lazy exact-text capture with post-format cancellation check, version-tuple guard (`P03-CONTRACT-4 / P03-EBNF-1 / P03-EXACT-4`), fail-closed `REQUIRED` check guard, exhaustive mapping of all 11 `ResultState` values, all 16 `LimitKind` values, all `DiagnosticCode` values, and trace-mapping boundary.
  - `app/src/main/java/com/superpowercalculator/app/calculator/ResultPresentation.kt` — inline-fit check without digit shrinking, byte-faithful canonical line slicing keeping `-`/`/`/`. ` attached where width permits, keypad column reflow (4→3→2→1 preserving ≥48 dp cells), deterministic speech tokenization and long-value segmentation.
  - `app/src/main/java/com/superpowercalculator/app/calculator/CalculationSession.kt` — `BoundedCalculationExecutor` (2 fixed daemon workers, `SynchronousQueue`, `AbortPolicy`, zero queue, never CallerRuns), main-serialized `CalculationSessionController` enforcing strict 5-field latest-wins publication, explicit edit/cancel/clear/format/retry/rotation/dispose transitions.
  - `app/src/main/java/com/superpowercalculator/app/calculator/CalculatorViewModel.kt` — in-memory-only Activity-scoped lifecycle owner (zero `SavedStateHandle`, `Bundle`, `SharedPreferences`, or disk state).
  - `app/src/main/java/com/superpowercalculator/app/calculator/CalculatorUiText.kt` — typed `@StringRes` resolution for every diagnostic, limit, stage, measurement, and keypad label plus presentation-only bidi isolation helper.
  - `app/src/main/java/com/superpowercalculator/app/calculator/CalculatorScreen.kt` — responsive Instrument UI (Compact Portrait, Short Landscape, Medium, Expanded, Large-text/narrow reflow), raw UTF-16 `BasicTextField` with `VisualTransformation.None` and `errorInk` diagnostic underline/caret indicator, hardware Enter/`=` evaluation, LTR math inside RTL Arabic chrome, stacked fractions with merged spoken semantics, contextual `InputRules`, `CheckDetails`, `FullResultReader` (`LazyColumn`), and `LimitDetails` views with `BackHandler`, Escape support, heading focus, and focus restoration.
  - `app/src/main/res/values/strings.xml` and `app/src/main/res/values-ar/strings.xml` — paired EN/AR strings and `<plurals>` (all 6 Arabic quantity forms) incorporating 07A Clarification 3 wording (`تحقّق مستقل`, `لم يُتحقَّق من النتيجة`, `اشترط التحقق`, `عرض النتيجة كاملة`).
  - **Documented 2-file scope decision (§3):** `app/src/main/res/values/colors.xml` (`#F3F1EB`) and `app/src/main/res/values-night/colors.xml` (`#111A1A`) were updated so the native Android launch `windowBackground` matches the approved Instrument `canvas` token (`#FFF3F1EB` / `#FF111A1A`) with zero cold-start color mismatch.
- **`:app` unit tests (5 files):**
  - `app/src/test/java/com/superpowercalculator/app/ResourceAndThemeContractTest.kt` — updated intentionally for EN/AR string & 6-form plural parity and Instrument window-background matching while preserving all 9-domain backup exclusion, manifest reference, and foundation contrast tests.
  - `app/src/test/java/com/superpowercalculator/app/calculator/ExpressionEditTest.kt`
  - `app/src/test/java/com/superpowercalculator/app/calculator/ExactEngineAdapterContractTest.kt`
  - `app/src/test/java/com/superpowercalculator/app/calculator/ResultPresentationTest.kt`
  - `app/src/test/java/com/superpowercalculator/app/calculator/CalculationSessionTest.kt`
- **Protected files verified byte-unchanged:** `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/superpowercalculator/app/ui/FoundationScreen.kt` (retained unused/unreachable), `app/src/main/java/com/superpowercalculator/app/ui/theme/FoundationPalette.kt`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/verification-metadata.xml`, `gradle/wrapper/**`, `app/gradle.lockfile`, `settings-gradle.lockfile`, all `:math:*` source/tests/lockfiles, all historical reports/missions, and all four legacy prototype files.

## 4. Implemented vs. Deferred Feature Truth

| Capability | Status in 07B | Evidence / Boundary |
|---|---|---|
| Instrument `:core:designsystem` tokens, theme, controls, 72 contrast pairs | `PARTIAL` (`SOURCE_IMPLEMENTED` + host-JVM verified) | 4+4 JVM tests pass; rendered device contrast/fonts `NOT RUN` |
| Exact expression editor (raw UTF-16, 4096 cap, bidi/control rejection, surrogate-safe delete, diagnostic span validation) | `PARTIAL` (host-JVM verified) | `ExpressionEditTest` + `CalculationSessionTest`; IME/device typing `NOT RUN` |
| Fixed LTR supported keypad (`( ) ^ ⌫ 7-9 ÷ 4-6 × 1-3 − 0 . +`) with responsive reflow & Calculate/Cancel | `PARTIAL` (host-JVM verified) | `ResultPresentationTest` + `ExpressionEditTest`; physical touch/TalkBack `NOT RUN` |
| Exact fraction-first readout, explicit finite-decimal switch, Check status & Check Details, Require a check | `PARTIAL` (host-JVM verified) | `ExactEngineAdapterContractTest` + `CalculationSessionTest` over real `ExactEngine`; visual rendering `NOT RUN` |
| Full Result Reader (`LazyColumn` byte-faithful canonical slices, up to 8192 chars incl. 4933-char witness) & exact Copy result | `PARTIAL` (host-JVM verified) | `ResultPresentationTest` + `ExactEngineAdapterContractTest`; Android clipboard runtime `NOT RUN` |
| Bounded 2-worker zero-queue scheduler, 5-field latest-wins reducer, rotation/background retirement, in-memory-only session | `PARTIAL` (host-JVM verified) | `CalculationSessionTest` incl. real `BoundedCalculationExecutor` latch test; Android process-death runtime `NOT RUN` |
| EN/AR resource strings & 6-form Arabic plurals, Input Rules, Limit Details | `PARTIAL` (host-JVM parity verified) | `ResourceAndThemeContractTest` + `lintDebug`/`lintRelease`; fluent Arabic & physical TalkBack review `NOT RUN` |
| History, undo/redo, persistence, Ans, memory, variables, Arabic-Indic input (F-141), percent, scientific functions (P05), CAS/traces (P06), graphing (P07), units/physics (P08), engineering/stats/programmer (P09), Tutor/notebook (P10–P11) | `PLANNED` / `DEFERRED` | Deliberately absent from first slice; zero fake buttons or placeholder routes |

## 5. Build-Security Disposition, Guarded Invocations, and Test Evidence

### 5.1 Conditional Internal Build Disposition (`BOUNDED_OFFLINE_ACCEPT`)

- **Toolchain & trust preflight:** Temurin JDK `17.0.18+8`, Gradle `8.9` extracted distribution with `.ok` marker (original ZIP absent → archive hash `NOT RUN`), `gradle-wrapper.jar` SHA-256 `498495120A03B9A6AB5D155F5DE3C8F0D986A449153702FB80FC80E134484F17`, AGP `8.7.3` (`gradle-8.7.3.jar` SHA-256 `ABB4F9E9...`), KGP `2.1.0` (`kotlin-gradle-plugin-2.1.0-gradle85.jar` SHA-256 `CAAFC711...`), `598/598` pinned artifacts across `354` components in `gradle/verification-metadata.xml` matched local cached SHA-256.
- **Environment & trigger exclusion:** Zero global `init.d` scripts; `GRADLE_OPTS`, `JAVA_TOOL_OPTIONS`, `_JAVA_OPTIONS` unset; `\etc\os-release` and `\usr\lib\os-release` absent on `C:` and `D:`; zero KAPT/KSP declarations or tasks in any selected graph; `TEMP`/`TMP` scoped to `D:\Job\calculator\tmp\os-tmp` and restored in `finally`.
- **CVE-2026-53914 (`GHSA-r937-wjx7-w2jp`):** KGP `2.1.0` remains affected (GHSA 6.7 Medium; NVD 9.8 Critical used conservatively for triage). Applied `BOUNDED_OFFLINE_ACCEPT` for this mission's internal offline JVM/lint/debug-APK invocations only. Patch gate, API 36+ upgrade, Gradle signature verification (`<verify-signatures>false</verify-signatures>`), and fresh full OSV scan remain **OPEN / NOT RUN**.

### 5.2 Guarded Command Prefix and Execution Log

Every Gradle invocation used:
```powershell
.\gradlew.bat --offline --no-daemon --no-build-cache --no-configuration-cache --dependency-verification=strict --console=plain --info -I gradle/no-cache-cleanup.init.gradle.kts -I tmp/mission06-observe.init.gradle '-Dorg.gradle.caching=false' '-Dorg.gradle.configuration-cache=false' '-Djava.io.tmpdir=D:\Job\calculator\tmp\os-tmp' '-Pkotlin.incremental=false'
```
Every run printed all three mandatory markers: `Mission 06: offline=true buildCache=false configurationCacheRequested=false`, `SuperPower: shared-cache cleanup disabled for this invocation`, and `Mission 06: no KAPT/KSP tasks in selected graph`.

| Run | Arguments | Outcome & notes | Local log SHA-256 (`tmp/p04-neon-07b/`) |
|---|---|---|---|
| 0 | `:help` | Exit `0` (36 s) | `00-help.log` `45b7917a4abf51ad5496b97aec27549b0e0084f2b35ec34cafca797c1e45437c` |
| 1 | `--write-locks :core:designsystem:testDebugUnitTest :core:designsystem:testReleaseUnitTest` | First attempt failed strict verification on 6 older transitive metadata files (`activity:1.8.2` etc.); added transitive constraints aligning `:core:designsystem` to pinned `:app` versions → Exit `0` (32 s), generated `core/designsystem/gradle.lockfile` (100/100 pinned coords) | `01-designsystem-locks.log` `6e8ad18c8ae80e8535df497459c5eea1c9e2b9790d3afe1acc5aca2e720fe044` |
| 2 | `--rerun-tasks` full suite + lint | Caught 1 missing `ColumnScope` receiver (compile), then caught 3 genuine issues (dispatch ordering race before `dispatcher.submit`, key horizontal border/focus padding, latch entry ordering) → fixed at root cause | `02-full-tests-and-lint.log` `7962465fcf34b19544f870af1bdb6f3814a26c8d5799f0ef1fb6f540732deec7` |
| 3 | `--rerun-tasks` full suite + lint | Exit `0` (158 tasks); lint reported 4 `PluralsCandidate` + 7 `UnusedResources` → upgraded to genuine EN/AR `<plurals>` and cleaned unused resources | `03-final-tests-and-lint.log` `dbd8dc3e7fd284ae454297d7d5e19303aa5303ee8854d6685e91e0df6766d35e` |
| 4 | `:app:assembleDebug` (pre-plural polish) | Exit `0` (62 tasks) | `04-assemble-debug-apk.log` `d141bcbafbf88d4f756a70fbad8e31bf13e302d9d3ea529bc5a34935e7c15091` |
| 5 (Final) | `--rerun-tasks :math:contracts:test :math:parser:test :math:engine-exact:test :core:designsystem:testDebugUnitTest :core:designsystem:testReleaseUnitTest :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintDebug :app:lintRelease :app:assembleDebug` | **Exit `0`**, `179/179` actionable tasks executed (1 m 34 s), **0 compile errors/warnings** | `05-final-qualification.log` `9f08c35750d1e8510de34e03ab67206e2905f57ab5a752b7da5e116426f4dc6a` |

### 5.3 Fresh Final JUnit XML Counts and Digests (Run 5)

Local summary: `tmp/p04-neon-07b/final-xml-summary.json` (SHA-256 `a6befaa57c07bf24b92ee71f00b6e27c7b05ef7ef14e2a712ffc83994ada7a03`, excluded from Git).

| Task | Tests | Failed / Errors / Skipped | XML files | XML group SHA-256 |
|---|---:|---|---:|---|
| `:math:contracts:test` | 68 | 0 / 0 / 0 | 4 | `76c418cad968eb4d697ae57514eaa6f96418907a895e5bf7075a2e64e447290d` |
| `:math:parser:test` | 112 | 0 / 0 / 0 | 8 | `5a9c2e3d1ff2d9f99effdb7253b21d983b8fced9938f2a3b6eaaa83773efcaf1` |
| `:math:engine-exact:test` | 577 | 0 / 0 / 0 | 24 | `c79a7180e1d7cabaf483e6dc6ffb354ce36e9f589ed0d6e119f794bbedb3055c` |
| `:core:designsystem:testDebugUnitTest` | 4 | 0 / 0 / 0 | 1 | `d1107a9a8e69556b146a5950a080e0606956e8e28989c5e517f6c0800c396db1` |
| `:core:designsystem:testReleaseUnitTest` | 4 | 0 / 0 / 0 | 1 | `835764516eed1c51d6e20743f82a863cb07d0beaf6df3318c5ad0d55a3838dd2` |
| `:app:testDebugUnitTest` | 50 | 0 / 0 / 0 | 8 | `c53506e67fe9d40542d586f34bb0295b67f2d3e5fa0eb8b7031e90eb3c4c0271` |
| `:app:testReleaseUnitTest` | 50 | 0 / 0 / 0 | 8 | `5773a5f652528f4377a8d1843420753f942bfc47bd9337499facb9a4cc18d04e` |
| **Total executed runner cases** | **865** | **0 / 0 / 0** | **54** | *120 Python oracle vectors & 25,000 seeded inputs kept separate* |

### 5.4 Lint Reports (Run 5)

- `:app:lintDebug`: **0 errors**, **2 warnings** (`OldTargetApi` for `targetSdk 35`, `MissingApplicationIcon`) — zero new warnings introduced.
- `:app:lintRelease`: **0 errors**, **2 warnings** (`OldTargetApi`, `MissingApplicationIcon`) — zero new warnings introduced.

## 6. Dependency Graph, Manifest Security, and Internal QA APK Audit

- **Dependency graph:** `:app` → `:core:designsystem`, `:math:contracts`, `:math:engine-exact`; `:math:engine-exact` → `:math:parser`, `:math:contracts`; `:math:parser` → `:math:contracts`. Zero new external dependencies, zero new versions, zero changes to `gradle/verification-metadata.xml` or `app/gradle.lockfile`. All 100 coordinates in `core/designsystem/gradle.lockfile` are a strict subset of the existing audited closure (`81` Apache-2.0 shipped runtime components, `0` runtime/test OSV advisories per historical Mission 04/06 record).
- **Merged & packaged manifest audit:** Verified by `MergedManifestSecurityContractTest` (both debug and release variants, 11/11 tests incl. 9 negative fixtures) and `aapt2 dump xmltree` on the final packaged debug APK:
  - `package="com.superpowercalculator.app"`, `minSdkVersion=24`, `targetSdkVersion=35`, `allowBackup=false`, `usesCleartextTraffic=false`, `supportsRtl=true`, `debuggable=true` in debug APK and absent in merged release manifest.
  - Zero `INTERNET` or dangerous permissions; zero `<service>` or `<activity-alias>`; exact allowlisted components only (`MainActivity`, `androidx.startup.InitializationProvider`, `androidx.profileinstaller.ProfileInstallReceiver`).
  - Compiled backup exclusions: `res/xml/backup_rules.xml` (`9` exclude domains, `0` includes) and `res/xml/data_extraction_rules.xml` (`18` exclude entries across `cloud-backup` and `device-transfer`, `0` includes).
- **Authorized internal debug QA APK (not installed, not pushed to Git):**
  - Path: `D:\Job\calculator\app\build\outputs\apk\debug\app-debug.apk`
  - Size: `9,111,682` bytes
  - SHA-256: `4FFD91AA196BF4F812B0AFDC0FE8EAF0A4D28C59562EB14D32CD5E5FB564CCE5`
  - Signature (`apksigner verify --verbose --print-certs`, exit `0`): `Verifies`, APK Signature Scheme v2 (`v1/v3/v3.1/v4: false`), 1 signer `CN=Android Debug` (RSA-2048, cert SHA-256 `a02c43eae8734044d3f85d4bc094da5b074fad989e1b354414fa11462b0e2be4`). Debug signing only; release signing & AAB `NOT RUN`.

## 7. Storage and Runtime Evidence Boundaries

- **Disk before work (preflight):** `C:` free `17,048,350,720` B (`15.88 GiB`); `D:` free `92,376,764,416` B (`86.03 GiB`).
- **Disk after Run 5 final build & APK audit:** `C:` free `20,227,641,344` B (`18.84 GiB`, host-level delta `+3.18 GiB`, unattributed OS/host activity); `D:` free `92,335,030,272` B (`86.00 GiB`, delta `-41.73 MiB` for build outputs, local logs, and `app-debug.apk`). Shared Gradle cache cleanup was disabled on every invocation (`SuperPower: shared-cache cleanup disabled for this invocation`).
- **Explicitly `NOT RUN` in 07B:** physical-device installation or ADB execution, visual screenshot/contrast inspection, Compose instrumented UI tests (Compose UI test artifacts absent offline), TalkBack / Switch Access / hardware-keyboard runtime testing, fluent Arabic linguistic review, startup/input/compute latency and PSS memory benchmarks, API 24 runtime, orientation qualification, release signing/AAB, and fresh full OSV scan.

## 8. Physical-Device Qualification Protocol (Proposed for Separate Director Authorization)

Execute only after independent source acceptance of 07B and explicit Director authorization for physical-device testing (preserving existing device rotation/locale settings; never mutating global rotation settings without explicit consent):

1. **Pre-install check:** Confirm connected physical target (e.g. HONOR JSN-L22, API 29, arm64-v8a; record model/OS/ABI/patch with redacted serial), verify exact APK SHA-256 `4FFD91AA196BF4F812B0AFDC0FE8EAF0A4D28C59562EB14D32CD5E5FB564CCE5` and `apksigner` exit `0`, install via `adb install -r` without clearing unrelated data.
2. **Core exact workflows (EN & AR, Light & Dark):** Verify launch with OS keyboard closed; enter and evaluate `0.1+0.2` → `3/10` (stacked fraction) → `Show decimal` → `0.3` → `Copy result`; `2/3` → `Show decimal` (`SEM_NON_TERMINATING_DECIMAL` + `Show fraction` recovery); `-2^2` (`-4`), `(-2)^2` (`4`), `2^-3` (`1/8`), `2^0.5`, `1/0`, `0^0`, `0^-1`, `1000×1000+1` (`1000001`), `2÷3×3` (`2`); `-(512^910)/(511^910)` (Full Result Reader + whole canonical Copy + paste refusal >4096 UTF-16 units); `sin(1)`, `5%`, `.5`, `1.`, `1,5`, Arabic-Indic `١٢`, and bidi-control paste rejection; open/close `Input rules`, `Check details`, and `Limit details` via Back button and hardware/system Back.
3. **Responsive, scaling, RTL, and accessibility:** Test portrait/landscape (observing current device posture without altering global rotation settings unless authorized), split-screen where supported, font scale default / 1.5× / 2.0× (verify ≥48 dp targets, zero clipped text/values, keypad reflow), TalkBack traversal & announcements in EN and AR (fraction numerator/denominator, `Read expression` custom action, polite single status announcements), and reduced-motion (`ANIMATOR_DURATION_SCALE=0`).
4. **Lifecycle, privacy & timing:** Background/resume during active and committed states, process-death clean-empty relaunch check, package-scoped `logcat` audit (zero CRASH/FATAL, zero raw expressions/results/clipboard text in logs), plus optional cold/warm launch and PSS memory measurements per `docs/design/P04-NEON-EXPERIENCE-SPEC.md` §8.

## 9. Risks, Rollback, and Open Decisions

- **Open risks/gates:** CVE-2026-53914 (`KGP 2.1.0`) patch gate OPEN; `targetSdk 35` requires separately authorized API 36+ (`AGP >= 8.9.1`, `Gradle >= 8.11.1`) upgrade for Google Play; Gradle native `<verify-signatures>` remains `false` offline; Arabic copy requires fluent math-literate review + physical TalkBack verification; original Mission 03 device rotation settings remain `UNKNOWN`.
- **Rollback trigger & procedure:** If independent review or physical-device qualification finds a blocking architectural or runtime defect, revert Commit 1 and Commit 2 via ordinary forward `git revert` (never force-push or rewrite history), preserving the accepted P03 kernel, P04 design spec, and historical evidence.
- **Next gate:** Stop here for Architecture Authority (GPT-6.2) independent source review and Director authorization of physical-device qualification (and later full P04 continuation: edit undo/redo, validated local history/persistence, Ans/memory/variables, and reviewed Arabic-Indic input F-141).
