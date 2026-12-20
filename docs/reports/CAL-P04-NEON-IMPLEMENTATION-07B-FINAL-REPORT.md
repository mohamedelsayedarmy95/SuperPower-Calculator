# CAL-P04-NEON-IMPLEMENTATION-07B-FINAL — Focused closure report

**Executor evidence** N01–N03 corrected and qualified on the host. N04 recorded below. The new internal debug APK passed inspection. Independent source acceptance and separate Director authorization for device testing are pending.

## Launch and source freeze

Soul (Codex) executed the Director's explicit reassignment from Neon directly, without delegation. The repository's original Neon-only order remains historical. The sole clean local worktree was `D:\Job\calculator` on `main`. GitHub reported private visibility, Actions disabled, and zero workflows and runs before fetch. Git and GitHub matched the pinned ref, its tree and its parent. After `git fetch --no-tags origin refs/heads/main`, one approved three-file documentation commit fast-forwarded from `c853763f3bf09f18ca231e115f2448143174752f` / `094fec06ee7e80ef713531e4008fa9a9b15639a9` to `920cd4bc1a3a58aa57efffeaeae5a0f09d4e49af` / `e0342c612c2a5f166f8c9765d15d72b269b8c1cf`. All four legacy files matched their original Git blobs and continuity §D.1 SHA-256s.

Frozen source is `7a996eb4ff016bb07e32e3f7546f66dfee1d9905`, tree `79f1953449079dee26e5895a94f749e2d3774cca`, directly descended from the approved launch. Exactly nine source/test paths changed within the calculator and design-system control allowlist. The math modules and tests, four legacy files, accepted design spec/assets, manifests and XML resources, build and toolchain files, dependency and lock graph, verification pins, and historical reports retained their launch identities. The evidence commit follows the source commit. Its publication identity is recorded by Git and the Director handoff.

## N01–N04 dispositions

| Finding | Correction and evidence |
|---|---|
| N01 — verification policy and representation | The shared Calculate/Enter/IME action retains the last explicit format and verification policy for the unchanged raw draft, including Busy, Cancelled and host retirement. An accepted text change resets the defaults. The named optional recovery remains the explicit downgrade path, and mismatch still requires editing. [Reducer](../../app/src/main/java/com/superpowercalculator/app/calculator/CalculationSession.kt#L295), [dispatch](../../app/src/main/java/com/superpowercalculator/app/calculator/CalculationSession.kt#L571), [actual budget and retry cases](../../app/src/test/java/com/superpowercalculator/app/calculator/CalculationSessionTest.kt#L161). |
| N02 — exact text overflow | Compose UI 1.7.6 `TextMeasurer` uses the rendered style, density, font resolver and LTR layout. Inline fit uses actual one-line layout and intrinsic width per component. The stacked bar spans the wider component. The lazy reader uses measured glyph width for line capacity, preserves contiguous ranges and provides a horizontal viewport on every line for overflow. Inline text also has a scroll fallback. Key reflow measures its glyphs and icon, includes focus/padding allowances and keeps the click target around the focus inset. The exact-copy path is unchanged. Deterministic tests inject measured widths and reconstruct the real 4,933-character witness. [Inline](../../app/src/main/java/com/superpowercalculator/app/calculator/CalculatorScreen.kt#L887), [keypad](../../app/src/main/java/com/superpowercalculator/app/calculator/CalculatorScreen.kt#L1278), [reader](../../app/src/main/java/com/superpowercalculator/app/calculator/CalculatorScreen.kt#L1714), [test](../../app/src/test/java/com/superpowercalculator/app/calculator/ResultPresentationTest.kt#L51). |
| N03 — IME and announcements | IME offsets publish atomically with accepted UTF-16 text and selection. Keypad edits, rejection, Clear, dispatch and host stop retire the input binding. Stale callbacks cannot restore rejected text or attach composition to a different buffer. Dispatch snapshots only accepted text and settles the composition. Editing, Clear, dispatch and host retirement clear obsolete announcement authority. A current result or refusal produces one event, and stale worker completion produces none. The semantic node uses the event identity with a nonzero footprint. [Input](../../app/src/main/java/com/superpowercalculator/app/calculator/CalculationSession.kt#L247), [status](../../app/src/main/java/com/superpowercalculator/app/calculator/CalculatorScreen.kt#L256), [association tests](../../app/src/test/java/com/superpowercalculator/app/calculator/CalculationSessionTest.kt#L330). |
| N04 — prior packaging count | Original 07B authorized one internal debug APK build. Its execution report §5.2 records two `:app:assembleDebug` invocations, Runs 4 and 5. The second exceeded the order. Both were reported as internal with no installation. The deviation stands without retroactive authorization or an assertion of incident or compromise. This follow-up selected `:app:assembleDebug` once after freeze and executed `:app:packageDebug` once. [Original report](CAL-P04-NEON-IMPLEMENTATION-07B-REPORT.md), [independent review](P04-IMPLEMENTATION-INDEPENDENT-REVIEW-07B.md). |

The baseline RED used the real ExactEngine with one verifier operation. Ordinary Calculate after required inconclusive incorrectly returned an `Exact` outcome. The Busy witness also observed `FRACTION` in place of `DECIMAL`, and a new dispatch retained the old exact announcement. All three failed on the approved source and passed after correction. The existing long-result runner witness and layout tests now exercise the measured-input contract. IME and accessibility tests establish reducer provenance and event lifecycle on the JVM.

## Build-security evidence

This launch allowed `BOUNDED_OFFLINE_ACCEPT` for the selected local tasks only. KGP 2.1.0 remains affected by CVE-2026-53914. The current GitHub advisory shows 6.7 Medium / affected versions below 2.4.20-Beta1. Direct NVD returned no readable detail. The prior NVD-derived 9.8 assessment remains the conservative triage basis. The linked fix concerns KAPT cache deserialization, and no patch is claimed here. [GitHub advisory](https://github.com/advisories/GHSA-r937-wjx7-w2jp), [dependency register](../dependencies/DEPENDENCY_AND_LICENSE_REGISTER.md).

Before Gradle, 598/598 cached artifact SHA-256 pins across 354 components matched. All six existing locks matched pinned coordinates, with zero populated processor configurations. Build declarations, scoped cache locations, environment injection options and executable init entry points were inspected. No KAPT/KSP plugins, processing task or KAPT cache use was observed. Temurin 17.0.18+8, the existing installed Gradle 8.9 distribution and install marker, the verified wrapper JAR, AGP 8.7.3, Android SDK 35 and the existing debug signing certificate were checked. Original Gradle distribution archive hash was `NOT RUN` because the ZIP is absent. The exact Mission 06 observer matched its order, and the tracked cleanup guard retained its launch bytes.

Every invocation used this prefix (PowerShell).

```powershell
.\gradlew.bat --offline --no-daemon --no-build-cache --no-configuration-cache --dependency-verification=strict --console=plain --info -I gradle/no-cache-cleanup.init.gradle.kts -I tmp/mission06-observe.init.gradle '-Dorg.gradle.caching=false' '-Dorg.gradle.configuration-cache=false' '-Djava.io.tmpdir=D:\Job\calculator\tmp\os-tmp' '-Pkotlin.incremental=false'
```

The log for every invocation contains `Mission 06: offline=true buildCache=false configurationCacheRequested=false`, `SuperPower: shared-cache cleanup disabled for this invocation`, and `Mission 06: no KAPT/KSP tasks in selected graph`. TEMP and TMP were invocation-scoped and restored. Gradle `--no-daemon` allowed a single-use JVM. Early focused compilation used the pinned Kotlin compiler's default worker daemon. The passing focused run and the final run explicitly used `-Pkotlin.compiler.execution.strategy=in-process`, with the final log confirming in-process compilation. Build and configuration caches and Kotlin incremental compilation stayed disabled. No new artifact, pin, lock write, SDK/tool download, CI, emulator, or paid service was used.

| Log basename in `tmp/p04-neon-07b-final` | Task arguments | Outcome | Log SHA-256 |
|---|---|---|---|
| `00-help` | `:help` | Exit 0. Guarded configuration preflight. | `f044c925a90b023327903afd1acfd264309b7fcf0f3c378c0bb6d12230dd600b` |
| `01-task-graph` | `--dry-run, all final JVM and lint tasks` | Exit 0. Selected graph preflight. No packaging task. | `ac425d5ee90ad65b45c81f9b47cc253a0e60135523c43c4ffd8967f5029dc416` |
| `02-red` | `:app:testDebugUnitTest --tests *CalculationSessionTest` | Exit 1. Eight cases ran, three reproduced defects in the approved source. | `bd3ab1b31d217421ac68c268bbbcfc60cf644f0105513be34a67ef140f914da4` |
| `03-focused` | `:app:testDebugUnitTest --tests *CalculationSessionTest --tests *ResultPresentationTest` | Exit 1. Kotlin rejected the nested implicit Box scope. Captured its width before entering the Column. | `1559a04db31b7740af53fc5ed2694e5dd6e1779700514165472ab852cdd9c181` |
| `04-focused` | `Same two suites as 03` | Exit 1. The existing adapter witness still called the old fit API. Converted it to measured inputs and kept the full value assertion. | `fdb609ffcea895d0e3ee1421e079f6a57029bb09a65973ea4d3097646220d442` |
| `05-focused` | `App debug JVM for CalculationSessionTest, ResultPresentationTest and ExactEngineAdapterContractTest` | Exit 0. All 26 focused cases passed, with in-process Kotlin compilation. | `2ff8725beed7fb842a6e008e4782a430809dcc1a80fea007cb3d6d5093b94768` |
| `06-final-qualification` | `Full task list below, frozen source` | Exit 0. Fresh full qualification and sole debug APK build. In-process Kotlin compilation. | `88cfdfc3a45355141caa79947e4d1931c5cf405fa6178f02bb48e707089b7ac2` |

Final task arguments (after the guarded prefix):

```text
-Pkotlin.compiler.execution.strategy=in-process --rerun-tasks :math:contracts:test :math:parser:test :math:engine-exact:test :core:designsystem:testDebugUnitTest :core:designsystem:testReleaseUnitTest :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintDebug :app:lintRelease :app:assembleDebug
```

## Fresh qualification

Final execution recorded 179 actionable tasks: 179 executed. Fresh XML includes every historical suite and **879 runner cases** across seven JVM tasks. This preserves the 865-case floor and adds seven cases to each app variant. The 120 oracle vectors and 25,000 seeded loop inputs remain separate from runner counts. Group SHA-256 uses XML files sorted by filename, hashing each UTF-8 filename, one NUL byte and its raw file bytes.

| Task | Tests | Failures / errors / skipped | XML files | Group SHA-256 |
|---|---:|---|---:|---|
| `:math:contracts:test` | 68 | 0 / 0 / 0 | 4 | `67dcc86b24efc180516b569d31071db27d65932b281521680f0ee8c3fca70668` |
| `:math:parser:test` | 112 | 0 / 0 / 0 | 8 | `70cea8e848c48cdd484c54d74afd63480a2a842cbad3a1c849310353366b46cd` |
| `:math:engine-exact:test` | 577 | 0 / 0 / 0 | 24 | `78db2ebbb3f1e600a63890f70396cd73b7c332e8342c1fa2e54878710c022cde` |
| `:core:designsystem:testDebugUnitTest` | 4 | 0 / 0 / 0 | 1 | `8307f75da0cb5a42347af87b1c04330ae74a405d48d37317dbaaa7349b050d37` |
| `:core:designsystem:testReleaseUnitTest` | 4 | 0 / 0 / 0 | 1 | `e4d9350e9567e9f4b9653a79ec9da0003cb5c5e6ac12c15e842d83d373010254` |
| `:app:testDebugUnitTest` | 57 | 0 / 0 / 0 | 8 | `7aeb117959d66659b2b6662b1715beaacfc01751fa1cc1881223181cc8a06e25` |
| `:app:testReleaseUnitTest` | 57 | 0 / 0 / 0 | 8 | `0ac05f31e7ef6a536692519323f4e2ba1d9f9b62bbf1f7dce8f3edaba943d7d3` |
| **Total** | **879** | **0 / 0 / 0** | **54** | |

Both lint variants reported zero errors and the two existing warnings `OldTargetApi` and `MissingApplicationIcon`. Evidence indexes, RED XML, and guarded logs remain in the ignored project evidence directory.

## Internal APK and device gate

- **Artifact** `D:\Job\calculator\app\build\outputs\apk\debug\app-debug.apk`, 9,111,682 bytes. SHA-256 `924F3087F31D34F036B1D4EF2121C10296E4E91D7CEC60C8F68DFB267617F654`. The guarded invocation began at `2026-12-20T08:35:27.7651690+00:00` from the committed clean source/tree above. The package and XML reports were freshly written during the invocation. The changed DEX contains the calculator session controller. The APK and logs are excluded from publication.
- **Signature** Existing local build-tools 35.0.0 `apksigner verify --verbose --print-certs` passed. One v2 Android Debug signer, certificate SHA-256 `a02c43eae8734044d3f85d4bc094da5b074fad989e1b354414fa11462b0e2be4`. Release signing and AAB are `NOT RUN`.
- **Manifest and backup rules** `aapt2 dump xmltree` verified package `com.superpowercalculator.app`, API 24 minimum / 35 target, debug signature context, `allowBackup=false`, `usesCleartextTraffic=false`, RTL support, the existing component and signature-permission allowlist, no INTERNET or dangerous permission, and 9 legacy plus 18 cloud/device-transfer exclusion entries with zero includes. All three compiled XML files matched the prior qualified APK byte-for-byte. Both merged-variant manifest contracts ran in the JVM suite.
- **Prior APK** `4FFD91AA196BF4F812B0AFDC0FE8EAF0A4D28C59562EB14D32CD5E5FB564CCE5` is preserved under `tmp/p04-neon-07b-final/prior-07b-app-debug.apk` and superseded for the next gate by the artifact above. Both artifacts remain outside Git. The next gate still requires Architecture Authority review and a separate Director device order.

For the device gate, verify the new SHA-256, then follow the earlier physical-device protocol with added checks for calculate/Enter/IME policy parity, RTL and scaled inline/reader overflow, accessible horizontal scroll and fraction bar width, same-length keypad replacement while composing, rejected paste, and TalkBack status after edit/background. Physical device, ADB, runtime IME/TalkBack, visual rendering, Arabic fluency, orientation, API24 runtime and performance remain `NOT RUN`. Patch, API36+, Gradle signature enforcement and a fresh full advisory scan remain open. Release remains ineligible.

## Storage and handoff

| Checkpoint | C: free bytes | D: free bytes |
|---|---:|---:|
| Intake | 20,021,063,680 | 92,334,522,368 |
| Before final qualification | 19,979,718,656 | 92,320,821,248 |
| After APK and XML inspection | 19,975,536,640 | 92,317,597,696 |

The scoped evidence includes the preserved 9,111,682-byte prior artifact, new debug APK, and project-local reports/logs. Drive deltas are host observations. Shared-cache cleanup remained disabled and a full shared-cache size scan was not run. Technical rollback, if authorized, is an ordinary revert of the two closure commits. Hold implementation beyond this slice, all device operations and release for their separate gates.
