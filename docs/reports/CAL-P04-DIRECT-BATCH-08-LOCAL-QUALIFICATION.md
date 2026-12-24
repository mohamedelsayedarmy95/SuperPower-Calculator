# CAL-P04-DIRECT-BATCH-08-LOCAL-QUALIFICATION

**Disposition — FAIL.** The single authorized Gradle invocation exited 1 at `:app:lintDebug`. All 808 fresh math and design-system runner occurrences passed. App debug and release unit tests and the final release lint report are **NOT RUN**. P04 remains **PARTIAL** and release remains **NO-GO**.

## Executor and authorization

OpenAI Codex, based on GPT-6, ran in Codex Desktop on Windows build 26300 with PowerShell 7.7.0. Exact runtime model ID unavailable. The Director explicitly authorized Codex for this invocation after the order named Sol 6.2. The executor had local read/write access and authenticated GitHub viewer permission `ADMIN` on the private repository. The executor acted as qualification engineer and made no implementation changes in this mission. No delegation. Host-JVM and static lint are the scope of the evidence.

The prospective [D-45/B08 renewal](CAL-P04-B08-SOURCE-ACCEPTANCE-D45-RENEWAL.md) was preserved before launch. Renewal commit/tree `7a5febad029f6e0c619fda64b2f06b7ba25ebecf` / `785658e3e475f1a6101f2d6974e0d0102a729b0e`. Renewal blob `76544c7949aded7be2d079e744e7603ce872d584`, SHA-256 `ecbcfc3379e9a1755e6d4a47803085914dce3b73420ac5f3a63a15ff897f775d`. Supplied order SHA-256 `4eca7be3957c38aaeffab9047e1ae489d26b7744ad4264542ab9fb29d340f698`. `AUTHORITY.json` and `LAUNCH-RECORD.json` bind the Director's executor disposition, plan, source, and guards before launch. D-45/B08 **CONSUMED**, one Gradle invocation. The historical Batch 07 failure and D-46 missing-renewal deviation remain in the [Batch 07 intake](CAL-P04-B07-D46-FINAL-CLOSURE-REPORT.md).

## Preflight and source binding

| Gate | Evidence before Gradle |
|---|---|
| G01/G02 | Private `mohamedelsayedarmy95/SuperPower-Calculator`, verified origin, sole `D:\Job\calculator` worktree, branch `engineering/p04-direct-batch-01`, clean index/worktree and no competing build or Git operation observed. |
| G03 | Guarded fast-forward from `454d93f71a2178d8f317b5b91e2d3592ca7a75a9` / `065c608a66f68ee9421799e3de6ae6f35d98705f`. Four incoming documentation paths. |
| G04 | Tested launch `7d0d2062411e3a2d294bd82ac2ce26b5248c6198` / `5a213426a9705a5923e8039b91f19910eead7f3d`. Recursive type, mode and blob comparison against accepted `148322a0138007501df53c7fc3244970615f5eee` / `83e0f2c9947b8e0f15227d20bb554cde5c9c119d` found six documentation paths. Launch continuity blob `496ebe26f2619fea80e95a7607eb6caec5b44049`. |
| G05/G06 | Existing Temurin 17.0.18+8, Gradle 8.9 installed wrapper, AGP 8.7.3, Kotlin 2.1.0, SDK 35, minSdk 24, build-tools 34.0.0. Cache, init, injection and project temporary paths inspected. Installed wrapper marker present, original distribution ZIP absent. C: had 98,269,650,944 free bytes and D: 63,707,975,680 immediately before execution preflight. |
| G07 | Six lockfiles and 598 SHA-256 pins across 354 components matched the same cached paths used for the successful Batch 07 baseline. Zero missing pins or mismatched pinned paths. One older unpinned cached Transform API JAR with the same artifact name and different bytes was inventoried. Strict verification remained active and no substitution or cache edit was made. |
| G08 | Successful Batch 07 harness copied with Batch 08 evidence directory, clean candidate and preflight bindings. Command, pinned task arguments, one-use receipt, temp restoration, observer and cleanup semantics retained. Original harness SHA-256 `ebb0688fab5cbc5a3f70a188e84f4342edd142a741a8ab35ae5ddd11a001d365`, actual harness `061b7c94b1b3ba4f5bbaf87b516e448b205da455a39a9eb537bc44e7b8cc8583`. Observer `6a0886f8f83d6223ed3e90920bbc9a1b0140ec1012e5d37b0a0428120d43b545`. Cleanup guard blob `2c559a921b2c94ed6b3f7205f57e404c2a1ec620`, SHA-256 `fc99acf4d8dd245c225671c8ee947ec6f67a9c0d1fa785606048c5fd96c39fa5`. |
| G09/G10 | Parsed 1,082 passing occurrences from the successful Batch 07 requalification's 68 raw reports. Verified the three historical evidence manifests and historical 07B-FINAL APK. |
| G11/G12 | Zero Actions runs and workflows, no workflow paths, verified private repository and unchanged main `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0` / `9732cad41ebc09024fc87b28b205dd4346c8e7fe`. Prospective renewal and executor substitution captured before launch. |

## Invocation and result

`tmp/p04-direct-batch-08-qualification/guard.ps1` took the exact plan arguments with name `01-final-qualification`. `TEMP` and `TMP` were scoped to `D:\Job\calculator\tmp\os-tmp` and restored. Gradle reused `D:\Development\Caches\Gradle`.

```powershell
.\gradlew.bat --offline --no-daemon --no-build-cache --no-configuration-cache --dependency-verification=strict --console=plain --info -I gradle/no-cache-cleanup.init.gradle.kts -I tmp/mission06-observe.init.gradle -Dorg.gradle.caching=false -Dorg.gradle.configuration-cache=false -Djava.io.tmpdir=D:\Job\calculator\tmp\os-tmp -Pkotlin.incremental=false -Pkotlin.compiler.execution.strategy=in-process --rerun-tasks :math:contracts:test :math:parser:test :math:engine-exact:test :core:designsystem:testDebugUnitTest :core:designsystem:testReleaseUnitTest :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintDebug :app:lintRelease
```

UTC start `2026-12-24T00:32:06.8199143Z`, end `2026-12-24T00:35:20.7956703Z`, 193.975756 s, exit **1**. Raw UTF-8 `01-final-qualification.log` is 582,697 bytes, SHA-256 `315b87c0db0237746aed4ff899fe7b015743e3abbcf863dfb21e14e45c9ff668`.

The selected graph matched the 205-task inventory from Batch 02. Gradle reported 152 executed actionable tasks. The task inventory records the emitted per-task states and the planned tasks with no outcome after the abort. All 14 Kotlin compiler completions used `IN_PROCESS`, with zero Kotlin warning/error emissions. All three markers appeared.

- `SuperPower: shared-cache cleanup disabled for this invocation`
- `Mission 06: offline=true buildCache=false configurationCacheRequested=false`
- `Mission 06: no KAPT/KSP tasks in selected graph`

The failed Debug lint gate prevented both app unit-test tasks and `:app:lintReportRelease` / `:app:lintRelease` from completing. Release lint analysis tasks appeared in the log, with no fresh final report. No dependency download, KAPT/KSP, distribution packaging, device operation or retry was observed.

## Fresh unit-test evidence

| Task | Expected | Discovered | Passed | Failed | Errors | Skipped | XML |
|---|---:|---:|---:|---:|---:|---:|---:|
| Math contracts | 82 | 82 | 82 | 0 | 0 | 0 | 5 |
| Math parser | 118 | 118 | 118 | 0 | 0 | 0 | 9 |
| Math exact engine | 600 | 600 | 600 | 0 | 0 | 0 | 26 |
| Design system Debug | 4 | 4 | 4 | 0 | 0 | 0 | 1 |
| Design system Release | 4 | 4 | 4 | 0 | 0 | 0 | 1 |
| App Debug | 240 | NOT RUN | — | — | — | — | 0 |
| App Release | 240 | NOT RUN | — | — | — | — | 0 |
| **Total** | **1,288** | **808** | **808** | **0** | **0** | **0** | **42** |

Exact module/variant/suite/class/method multiplicities match every one of the **804** historical occurrences in the executed suites. The **278** historical app occurrences lack Batch 08 evidence. Stale app reports were excluded. The four additional passing cases were `zeroBaselineOriginIsConstructibleOnlyAsBoundUnchecked`, `zeroBaselinePremiseIsCanonicalZeroInMemoryOnly`, `emptyMemoryBaselineIsAnOrdinaryCheckedPremiseOnlyWhenSupplied` and `memoryOperandsKeepExactFractionsAndCancelToCanonicalZero`. They establish the named zero-origin, memory-premise and exact arithmetic contracts at JVM scope. App controller/history, memory/variable integration, branding and startup regression suites, including all `fc01_*`, `fc02_*`, `fc03_*` occurrences and `frozenReplayUsesPreservedImmutableHistoricalPremises`, remain **NOT RUN**.

## Android lint

Debug produced three errors, zero fatal findings and three warnings in fresh XML, HTML and text. Release's final reports are **NOT RUN**.

| Rule | Debug location | Classification and impact |
|---|---|---|
| `RestrictedApi` (Error) | `MainActivity.kt:208:18`, `226:22`, `226:39` | New. Lint flags the override declaration and the superclass dispatch expression. First blocking failure. |
| `MonochromeLauncherIcon` (Warning) | `mipmap-anydpi-v26/ic_launcher.xml:2:1` and `ic_launcher_round.xml:2:1` | New. Lint reports a missing monochrome tag for both the adaptive icon and adaptive round icon. Architecture adjudication pending. |
| `OldTargetApi` (Warning) | `app/build.gradle.kts:17:9` | Historical target-SDK 35 warning. |
| `MissingApplicationIcon` | Debug XML | Absent in the fresh Debug report. Release status is unknown. |

The exact RestrictedApi message for the three Debug findings was “ComponentActivity.dispatchKeyEvent can only be called from within the same library group prefix (referenced groupId=`androidx.core` with prefix androidx from groupId=`SuperPowerCalculator`).” The fresh lint XML carries full diagnostics and positions.

## Preservation and handoff

The tested source and all 598 dependency pins, six lockfiles, verification metadata, launcher and brand assets, four legacy files and the prior Batch 07 evidence manifests passed the postflight checks. The historical 07B-FINAL APK stayed 9,111,682 bytes, SHA-256 `924f3087f31d34f036b1d4ef2121c10296e4e91d7cec60c8f68dfb267617f654`. Free bytes after execution were 98,266,234,880 on C: and 63,679,094,784 on D:, down 3,416,064 and 28,880,896 respectively. These are volume-wide observations. GitHub postflight reported zero Actions runs and workflows and the same main.

Local evidence `tmp/p04-direct-batch-08-qualification/`. `EVIDENCE-MANIFEST.json` has **72 verified rows**, SHA-256 `2c8d11d2ce771832f2a73249f39fe5e3946f30bc863d89979c0804628389b695`. `EVIDENCE-MANIFEST.sha256` records its separate digest. `RESULT.json`, `TESTCASE-RECONCILIATION.json`, `TASKS-AND-COMPILER.json` and raw reports support independent reconciliation. Verify locally with `python -B tmp/p04-direct-batch-08-qualification/manifest.py --verify`.

Recommend an Architecture Authority disposition limited to the observed startup key-dispatch restriction and the two new launcher warnings. Any correction or requalification requires separate Director authority. Source-review residuals remain open as recorded, including the unwired host helpers, direct Android/Compose key mapping coverage, nested resource retirement coverage and callback-count discrepancy. Device media, input/focus, accessibility, RTL and IME, lifecycle and persistence IO, performance and launcher rendering remain **NOT RUN**. P13 physical and P14 signed-candidate smoke are separately gated. Independent evidence reconciliation and Director acceptance remain pending.
