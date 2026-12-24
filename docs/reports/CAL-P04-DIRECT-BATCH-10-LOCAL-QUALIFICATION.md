# CAL-P04-DIRECT-BATCH-10-LOCAL-QUALIFICATION

- **Order:** `CAL-P04-DIRECT-BATCH-10-LOCAL-QUALIFICATION` (Version 1.0.0)
- **Date:** 2026-12-24
- **Assigned & Actual Executor:** Gemini Helium — Extra High, Google Antigravity (fresh session; exact internal runtime model identifier not separately exposed by runtime introspection tools; not invented; zero delegation)
- **Deputy Technical Director & Architecture Authority:** GPT-6.2
- **Independent R1 Source Reviewer:** Gemini Neon — Extra High (accepted frozen R1 at `76b1d393366aec41ee2894c702b54dcb279d746a`)
- **Authorization:** `D-45/B10` — **CONSUMED** (single guarded offline Gradle invocation; zero retries)
- **Technical Verdict:** **`PASS` (host-JVM & Android lint qualification)** — `exit 0`, `1,484/1,484` tests passed across `89/89` fresh JUnit XML reports, `0` failures/errors/skips, `0` Kotlin compiler warnings or errors across all `14/14` in-process compiler tasks (zero recurrence of the four Batch 09 `KeyEvent.ACTION_MULTIPLE` deprecation warnings), and both fresh final Debug and Release lint variants `0` errors / `0` fatals (`RestrictedApi`, `MonochromeLauncherIcon`, `MissingApplicationIcon`, `NewApi` all `0`; documented historical `OldTargetApi=1` per variant only)
- **Independent Evidence Reconciliation:** `PENDING` (no self-acceptance claimed)
- **P04 Status:** `PARTIAL`
- **Production Release Verdict:** `NO-GO`

---

## A. Executor Identity and Verified Environment

- **OS:** Microsoft Windows `NT 10.0.26300.0`
- **Shell:** Windows PowerShell `5.1.26100.10248` (`Desktop` edition)
- **Toolchain (cached offline, unchanged):** Temurin JDK `17.0.18` (`JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-17.0.18.8-hotspot`), Gradle `8.9` (`GRADLE_USER_HOME=D:\Development\Caches\Gradle`), AGP `8.7.3`, Kotlin Gradle Plugin `2.1.0`, Android SDK `D:\Development\Android\Sdk` (`compileSdk 35`, `targetSdk 35`, `minSdk 24`, build-tools `34.0.0`).
- **Workspace & access:** Sole approved workspace `D:\Job\calculator` (single worktree), direct local Git read/write, authenticated GitHub CLI (`mohamedelsayedarmy95`, `ADMIN`, `visibility: PRIVATE`, Actions `enabled=false`, `0` workflows, `0` runs).
- **Authorship disclosure:** This fresh session has zero authorship of Opus `9e59744d...`, Sol R1 `f6e7b45a...`, or Neon's R1 review `76b1d393...`. A prior separate Helium session authored the historical `B08C-F01` test-only fix (`7dcece61...`) and executed Batch 09 (`8e8df90c...`). No independent acceptance of this qualification evidence is claimed.
- **Delegation:** `NONE`.
- **Scope boundary:** Host-JVM unit tests and Android static lint only. Zero source/test modifications, zero retries, zero dependency changes/downloads, zero APK/AAB/device/emulator/CI operations, zero expenditure.

---

## B. Exact Git and Authorization Identities

Guarded fast-forward-only synchronization (`git merge --ff-only 42000402e0b4109bf2c0f151a94e1407731deeb3`) from local `c183200c16284f3389eee20372ee5747c4160fc6` (`160d0cb0289300ddb810e5e2b0c6023635032025`) verified and applied three docs-only commits (`4b227261...`, `76b1d393...`, `42000402...`) touching five documentation files (`docs/continuity/CALCULATOR_CONTINUE_CHAT.md`, `docs/quality/VERIFICATION_STANDARD.md`, `docs/reports/CAL-P04-B10-SOURCE-ACCEPTANCE-D45-RENEWAL.md`, `docs/reports/CAL-P04-SOVEREIGN-INTEGRATED-CLOSURE-01-R1-INDEPENDENT-ACCEPTANCE.md`, `docs/roadmap/MASTER_ROADMAP.md`).

| Identity / Record | Commit / Blob / SHA-256 |
|---|---|
| Repository | `https://github.com/mohamedelsayedarmy95/SuperPower-Calculator` (`PRIVATE`, `ADMIN`) |
| Active branch | `engineering/p04-direct-batch-01` |
| Authorized launch `HEAD` / tree | `42000402e0b4109bf2c0f151a94e1407731deeb3` / `b0710f16b080aff9898d60faaefa3271677a02d8` |
| Binding D-45/B10 renewal doc | `docs/reports/CAL-P04-B10-SOURCE-ACCEPTANCE-D45-RENEWAL.md` · blob `0588e8c7f16087479a84050fe36f5c2fdad9c6e0` · `6,462` B · SHA-256 `a209d7487c22b7234e3eb3e42ecb090b2562a6382ff7f7a5003d9e91735c59d3` |
| Launch continuity blob | `1c95bc3f93df10677e45292db6e819fed730a2fb` |
| Independent R1 acceptance commit / tree | `76b1d393366aec41ee2894c702b54dcb279d746a` / `4db5c57ca4d5b25f8a4b5c026efab34cec5004a9` (report blob `f0426e20f76bf34eb965bd27ba8d3a18721d3fa7`) |
| Frozen R1 source commit / tree | `f6e7b45a5305db46c026e94aa950516b3d290cd7` / `33d1a8b4a11b7cc98cf2c2ea7811c02bef8cee32` |
| Sol R1 publication commit / tree | `c183200c16284f3389eee20372ee5747c4160fc6` / `160d0cb0289300ddb810e5e2b0c6023635032025` |
| Original integrated Opus source / tree | `9e59744dd2a0e16db32c7fc8ee47063094304653` / `ccb53146329146a76e29d4b29769414db278781e` |
| Previous executed Batch 09 launch / tree | `8e8df90c8690c88869606a480324e63d49f5d390` / `090324662b01c4bc60e0fe5880a45a8815c28296` |
| Protected remote `main` / tree | `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0` / `9732cad41ebc09024fc87b28b205dd4346c8e7fe` (local `main` untouched at `ef224d324b62174a05e760a270fd298725c5cfae`) |
| Linear ancestry verified | `main` → `8e8df90` → `9e59744` → `f6e7b45` → `c183200` → `76b1d39` → `4200040` (`0` non-doc changes between `f6e7b45` and `4200040`) |
| `D-45/B10` state | `AUTHORIZED / UNUSED` at preflight → **`CONSUMED`** at sole guarded Gradle launch |
| `D-45/B09` state | **`CONSUMED`** (unchanged; Batch 09 remains historical strict `FAIL` on zero-warning gate only) |

---

## C. Preflight Disposition (`PASS`, `0` Gradle Invocations)

- **Repository & GitHub:** Exact launch `HEAD`/tree, clean index/worktree, single worktree, zero `.git` locks or merge/rebase states, private visibility, `0` workflows, `0` Actions runs, Actions `enabled: false`, remote `main` unchanged, zero competing `java`/`javaw`/`gradle`/`kotlin`/`kotlinc`/`studio64`/`git` processes.
- **Dependencies & toolchain:** `598/598` cached SHA-256 pins across `354` components (`0` missing, `0` mismatched; exact match to historical pin locations; `1` untouched older unpinned alternate `com.android.tools.build:transform-api:2.0.0-deprecated-use-gradle-api` never substituted or whitelisted), `6` lockfiles unchanged, `21` build/verification paths unchanged since `feb62fa7...`, zero global init scripts, zero injection environment variables, zero processor outputs.
- **Init-script guards:** `gradle/no-cache-cleanup.init.gradle.kts` (blob `2c559a921b2c94ed6b3f7205f57e404c2a1ec620`, SHA-256 `fc99acf4d8dd245c225671c8ee947ec6f67a9c0d1fa785606048c5fd96c39fa5`), `tmp/mission06-observe.init.gradle` (SHA-256 `6a0886f8f83d6223ed3e90920bbc9a1b0140ec1012e5d37b0a0428120d43b545`).
- **Protected inventory (`42/42`) & historical APK:** `40` paths byte-identical to Batch 09 (including the four legacy files and the two approved `v26` adaptive-icon XMLs); the only `2` deltas are the authorized locale string files, both matching frozen R1 (`f6e7b45a...`) byte-for-byte:
  - `app/src/main/res/values/strings.xml`: `23,542` B (`58215287...`) → `26,509` B (`f40b60056daab1739f00cf428cc132111ddd2e2f25acc6e5337f4a1b863a9e61`).
  - `app/src/main/res/values-ar/strings.xml`: `31,426` B (`0df38e30...`) → `35,843` B (`ddca4b08ec35b481bbedb43a15257c5411f9ccbdf986e3e2cc92fb09a791aee9`).
  - Historical 07B-FINAL APK `app/build/outputs/apk/debug/app-debug.apk`: `9,111,682` B, SHA-256 `924f3087f31d34f036b1d4ef2121c10296e4e91d7cec60c8f68dfb267617f654`.
- **Historical evidence manifests (`5/5`, `495/495` rows):** Verified byte-for-byte (details in §L).
- **Prelaunch disk free:** `C:` `94,362,521,600` B (`87.88 GiB`), `D:` `57,297,002,496` B (`53.36 GiB`).
- **Prelaunch bound records:** `AUTHORITY.json` (`C4D9FA90...`), `DIRECTOR-RENEWAL.md` (`A209D748...`), `PREFLIGHT.json` (`0764CAE4...`), `invocation-plan.json` (`451E5A92...`), `LAUNCH-RECORD.json` (`59225930...`).

---

## D. Harness Preservation and Authorized Delta

- Preserved Batch 09 `guard.ps1` untouched (`5,401` B, SHA-256 `92A0C3F4587969F85D350AC75445D3655CC9B27F9F56645AB1C8574A7B50C8EB`, verified against Batch 09 manifest) and Batch 09 `invocation-plan.json` (`2,993` B, SHA-256 `4D29264A714DB8A7B7E06C21FC7C3A4E3E0D36C1D08742E4E5DE7F6027A4F87C`, verified against Batch 09 manifest).
- New ignored `tmp/p04-direct-batch-10-qualification/guard.ps1` (`5,401` B, LF-only, SHA-256 `85142774328DBD744EE566B92FBB4E6C2E4240DBFC029A236A366497842E9958`): exact **one-line** change recorded in `HARNESS-DIFF.txt` (`D727B2F1...`):
  - `-$evidence = Join-Path $PWD 'tmp/p04-direct-batch-09-qualification'`
  - `+$evidence = Join-Path $PWD 'tmp/p04-direct-batch-10-qualification'`
- Exact reviewed PowerShell 5.1 `StreamWriter` UTF-8 no-BOM merged decoded diagnostic capture (LF-normalized; not byte-identical native subprocess streams) is prospectively authorized in `CAL-P04-B10-SOURCE-ACCEPTANCE-D45-RENEWAL.md`. Atomic single-invocation receipt, exit-code propagation, guard checks, `--continue`, exception handling, and `TEMP`/`TMP` restoration are unchanged.
- `invocation-plan.json` rebound only mission/evidence/authorization/launch identities and expected `1,484`/`89` inventory metadata; command prefix and task array are byte-identical in content to Batch 09.

---

## E. Actual Invocation and Guard Evidence

```powershell
.\gradlew.bat --offline --no-daemon --no-build-cache --no-configuration-cache --dependency-verification=strict --console=plain --info -I gradle/no-cache-cleanup.init.gradle.kts -I tmp/mission06-observe.init.gradle -Dorg.gradle.caching=false -Dorg.gradle.configuration-cache=false -Djava.io.tmpdir=D:\Job\calculator\tmp\os-tmp -Pkotlin.incremental=false -Pkotlin.compiler.execution.strategy=in-process --rerun-tasks --continue :math:contracts:test :math:parser:test :math:engine-exact:test :core:designsystem:testDebugUnitTest :core:designsystem:testReleaseUnitTest :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintDebug :app:lintRelease
```

- **Invocations:** `1` (`single-invocation.receipt` created atomically; `D-45/B10` **`CONSUMED`**; `0` retries).
- **UTC start:** `2026-12-24T16:40:25.3719879Z` · **UTC finish:** `2026-12-24T16:44:27.7080185Z` · **Elapsed:** `242.3360306` s (`BUILD SUCCESSFUL in 4m 1s`).
- **Process exit code:** `0` (`guard_exit_code: 0`, `guard_exception: null`, `temp_restored: true`, `tmp_restored: true`, `receipt_exists: true`, `outcome_exists: true`).
- **Guard markers verified (`3/3`):**
  1. `SuperPower: shared-cache cleanup disabled for this invocation`
  2. `Mission 06: offline=true buildCache=false configurationCacheRequested=false`
  3. `Mission 06: no KAPT/KSP tasks in selected graph`
- **Dependency download hits:** `0`.

---

## F. Complete Actual Test Results

All `89/89` JUnit XML reports are fresh within `[utc_start, utc_finish + 1]`; `0` stale reports excluded; `0` failures, `0` errors, `0` skips.

| Suite | B07 | B08 | B09 | Expected | Discovered | Passed | Failed | Errors | Skipped | Fresh XML |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| `math/contracts/test` | 80 | 82 | 82 | 89 | 89 | 89 | 0 | 0 | 0 | 6/6 |
| `math/parser/test` | 118 | 118 | 118 | 128 | 128 | 128 | 0 | 0 | 0 | 10/10 |
| `math/engine-exact/test` | 598 | 600 | 600 | 611 | 611 | 611 | 0 | 0 | 0 | 27/27 |
| `core/designsystem/testDebugUnitTest` | 4 | 4 | 4 | 4 | 4 | 4 | 0 | 0 | 0 | 1/1 |
| `core/designsystem/testReleaseUnitTest` | 4 | 4 | 4 | 4 | 4 | 4 | 0 | 0 | 0 | 1/1 |
| `app/testDebugUnitTest` | 139 | 0 (`NOT RUN`) | 244 | 324 | 324 | 324 | 0 | 0 | 0 | 22/22 |
| `app/testReleaseUnitTest` | 139 | 0 (`NOT RUN`) | 244 | 324 | 324 | 324 | 0 | 0 | 0 | 22/22 |
| **Total** | **1,082** | **808** | **1,296** | **1,484** | **1,484** | **1,484** | **0** | **0** | **0** | **89/89** |

Per-class counts (`app` identical in Debug & Release = `324` each):
- `:math:contracts` (6 classes, `89`): `BoundContractTest` `14`, `ContractInvariantTest` `21`, `LocalizedContractTest` `7`, `RationalConstructionTest` `14`, `RationalEqualityTest` `12`, `RationalNormalizationTest` `21`.
- `:math:parser` (10 classes, `128`): `BoundParserTest` `6`, `DeepTreeSafetyTest` `5`, `ExprJavaContractTest` `1` (Java: `allConstructorsSnapshotJavaLists`), `HostileUnicodeTest` `15`, `InvalidExpressionTest` `33`, `LocalizedDigitTest` `10`, `ParserBoundaryTest` `9`, `ParserLimitTest` `16`, `PrecedenceShapeTest` `18`, `SourceSpanTest` `15`.
- `:math:engine-exact` (27 classes, `611`): `AdversarialBoundaryTest` `37`, `AssociativityTest` `12`, `BoundExactEngineTest` `18`, `BoundSourceCorrespondenceTest` `5`, `CancellationTest` `6`, `DecimalConversionTest` `18`, `DiagnosticsTest` `18`, `DifferentialOracleTest` `120`, `DivisionByZeroTest` `12`, `EngineLimitTest` `21`, `ExactArithmeticTest` `56`, `LocalizedDigitEngineTest` `11`, `MetamorphicTest` `38`, `NegativeExponentTest` `12`, `OperationEnvelopeTest` `5`, `OracleVectorTest` `1`, `ParenthesesTest` `12`, `PreallocationTest` `8`, `PropertyTest` `120`, `PropertyVectorTest` `1`, `RandomInputRobustnessTest` `2`, `ResourceGovernanceTest` `6`, `SourceCorrespondenceTest` `13`, `TraceIntegrityTest` `15`, `UnarySignTest` `17`, `VerificationFailureTest` `18`, `VerifierBudgetTest` `9`.
- `:core:designsystem` (1 class, `4` per variant): `InstrumentTokensTest` `4`.
- `:app` (22 classes, `324` per variant): `BuildConfigContractTest` `3`, `ManifestContractTest` `3`, `MergedManifestSecurityContractTest` `11`, `ResourceAndThemeContractTest` `16`, `BrandingResourceContractTest` `10`, `IntroPlaybackAcquisitionTest` `8`, `IntroPolicyTest` `36`, `AnsSessionTest` `20`, `BoundEngineAdapterTest` `8`, `CalculationSessionTest` `22`, `ExactEngineAdapterContractTest` `8`, `ExactHistoryCodecTest` `16`, `ExpressionEditTest` `7`, `HistoryCodecTest` `9`, `HistoryEntryImmutabilityTest` `8`, `HistoryPersistenceControllerTest` `41`, `HistoryReuseSessionTest` `15`, `HistoryReuseUiContractTest` `5`, `HistoryStoreTest` `21`, `LeftToRightExpressionTest` `10`, `MemorySessionTest` `38`, `ResultPresentationTest` `9`.

---

## G. Historical and Newly Added Testcase Reconciliation

- **vs Batch 07 (`1,082` occurrences / `68` XML):** `1,082/1,082` exact `(module, task, suite, classname, name)` multiplicities preserved (`0` missing).
- **vs Batch 08 (`808` partial passing occurrences / `42` XML):** `808/808` preserved (`0` missing).
- **vs Batch 09 (`1,296` occurrences / `78` XML):** `1,296/1,296` exact multiplicities preserved (`0` missing), **`+188`** added runner occurrences, **`+11`** fresh XML reports.
- **All `16` unchanged parameterized classes:** Verified exact match against Batch 09 (`RationalEqualityTest`, `RationalNormalizationTest`, `AssociativityTest`, `DecimalConversionTest`, `DiagnosticsTest`, `DifferentialOracleTest`, `DivisionByZeroTest`, `ExactArithmeticTest`, `MetamorphicTest`, `NegativeExponentTest`, `ParenthesesTest`, `PropertyTest`, `UnarySignTest`, `HostileUnicodeTest`, `InvalidExpressionTest`, `PrecedenceShapeTest`).
- **Opus additions (`83` methods, `+141` expected occurrences):** **`83/83` executed and passed** in intended variants (`141/141` occurrences, `0` missing, `0` failing).
- **Sol R1 additions (`25` methods, `+47` expected occurrences):** **`25/25` executed and passed** in intended variants (`47/47` occurrences, `0` missing, `0` failing).
- **Java test (`math/parser`):** `ExprJavaContractTest#allConstructorsSnapshotJavaLists` executed and passed (`1/1`).
- **Three corrected R1 oracles (`6/6` runner occurrences, `0` failures):**
  - `ResourceAndThemeContractTest#editingAPastCalculationIsLabelledAsANewCalculation` (Debug & Release PASS)
  - `HistoryReuseUiContractTest#theEditorSaysWhatWillHappenToThisDraft` (Debug & Release PASS)
  - `LeftToRightExpressionTest#rawOffsetsSurviveDrawing` (Debug & Release PASS)

Full per-method inventory is recorded in `tmp/p04-direct-batch-10-qualification/TESTCASE-RECONCILIATION.json`.

---

## H. Focal Integrated Regression Outcomes

All queried focal families executed cleanly with `0` failures (host-JVM scope only; physical TalkBack/IME/device runtime remains `NOT RUN`):

| Family | Runner occurrences | Failures | Key verified coverage |
|---|---:|---:|---|
| Three corrected oracles | `6` | `0` | `rawOffsetsSurviveDrawing`, `theEditorSaysWhatWillHappenToThisDraft`, `editingAPastCalculationIsLabelledAsANewCalculation` (both app variants) |
| A. Durable history authority | `22` | `0` | Clear+refresh, check refresh after Clear, retry after Clear, initially ineligible bound intent + upgrade, recovery after Clear, disable/re-enable, update queued behind eviction, refresh while creation in flight, confirmed upgrade retained UUID, clear/disable during calculation, pre-upgrade stays in session |
| B. Reentrant lifecycle integrity | `8` | `0` | Host retirement / effective Store, superseding representation attempt, session Clear / disposal, foreign and duplicate completions |
| C. Localized mathematical verification | `12` (`28` total across all 3 localized classes) | `0` | `LocalizedContractTest` (`7`), `LocalizedDigitTest` (`10`), `LocalizedDigitEngineTest` (`11`) incl. forged spans/grouping/source ID, bound-name rejection, raw Arabic-Indic spelling, mixed scripts, legacy rejection |
| D. Schema-2 validation | `36` | `0` | `ExactHistoryCodecTest` (`16/16` per variant) incl. minimum-frame counts, exact minimum fill, typed premise dispositions, canonical rationals, unknown versions, resealed hostile records, schema-1 compatibility + failed/uncertain upgrade tests |
| E. Raw presentation & disclosure | `24` | `0` | CRLF/isolated CR, consecutive/trailing breaks, surrogate selection & diagnostic ranges, raw editor semantics & event boundary, raw history preview semantics, shared save-admission disclosure, EN/AR parity |
| F. Existing accepted foundations | `38` | `0` | `fc01..fc03`, `frozenReplayUsesPreservedImmutableHistoricalPremises`, Hydrogen `f01_windowCallback*` (`8/8`), `B08C-F01` `bf01_bf04` (`2/2`), `b18` (`2/2`), plus `AnsSessionTest` (`40/40`), `MemorySessionTest` (`76/76`), `ExactArithmeticTest` (`56`), `DifferentialOracleTest` (`120`), `PropertyTest` (`120`) |

---

## I. Compiler Diagnostics (Strict Zero-Warning Gate: **`PASS`**)

Full-log sweep across all `602,622` B of `01-final-qualification.log` (not limited to expected lines):

| Category | Count | Details |
|---|---:|---|
| Kotlin compiler errors (`e:`) | **`0`** | None across all 14 tasks |
| Kotlin compiler warnings (`w:`) | **`0`** | None across production or test source sets |
| Recurrence of B09 `ACTION_MULTIPLE` deprecations | **`0`** | Fixed via private test-only `LEGACY_KEY_EVENT_ACTION_MULTIPLE = 2` |
| Additional warning/error lines inside `:compile*Kotlin` tasks | **`0`** | None |
| Other notable warning/error/failure lines | **`0`** | None |
| Historical SDK XML processing notice (separated, non-Kotlin) | `1` | Log line `665`: `Warning: SDK processing. This version only understands SDK XML versions up to 3 but an SDK XML file of version 4 was encountered...` |

---

## J. Debug and Release Lint Results (Both Fresh, `3/3` Reports Each)

| Finding / Metric | Debug | Release | Adjudication |
|---|---:|---:|---|
| Fresh XML / HTML / TXT reports | `3/3` | `3/3` | Complete |
| Errors | **`0`** | **`0`** | Clean |
| Fatals | **`0`** | **`0`** | Clean |
| `RestrictedApi` | **`0`** | **`0`** | Clean |
| `MonochromeLauncherIcon` | **`0`** | **`0`** | Clean |
| `MissingApplicationIcon` | **`0`** | **`0`** | Clean |
| `NewApi` | **`0`** | **`0`** | Clean |
| `OldTargetApi` | `1` (Warning) | `1` (Warning) | Documented historical finding at `app/build.gradle.kts:17:9` (`targetSdk 35`) |
| Other warnings / infos | **`0`** | **`0`** | Clean |

Report identities:
- Debug: `xml` `1,804` B (`93fb8f1d...`), `html` `89,665` B (`49bd2934...`), `txt` `1,290` B (`51300cdd...`).
- Release: `xml` `1,804` B (`93fb8f1d...`), `html` `89,665` B (`49bd2934...`), `txt` `1,290` B (`51300cdd...`).
- Both variants produced fresh reports within `[utc_start, utc_finish + 1]` (distinct HTML mtimes confirming independent generation; XML bytes match Batch 09 because the single historical `OldTargetApi` finding is unchanged). No lint suppression or configuration change was made.

---

## K. Task Graph and Actual Execution Duration

- **Selected graph:** `205` tasks (`+0` / `-0` vs Batch 09 baseline); `0` forbidden tasks.
- **Outcome counts:** `EXECUTED: 160`, `UP-TO-DATE: 17`, `NO-SOURCE: 22`, `SKIPPED: 6` (sum `205`); Gradle reported `158 actionable tasks: 158 executed`.
- **Entry tasks (`9/9` `EXECUTED`):** `:math:contracts:test`, `:math:parser:test`, `:math:engine-exact:test`, `:core:designsystem:testDebugUnitTest`, `:core:designsystem:testReleaseUnitTest`, `:app:testDebugUnitTest`, `:app:testReleaseUnitTest`, `:app:lintDebug`, `:app:lintRelease`.
- **Kotlin compiler completions:** `14/14` tasks using `IN_PROCESS` strategy (`:math:{contracts,parser,engine-exact}:{compileKotlin,compileTestKotlin}`, `:core:designsystem:{compileDebugKotlin,compileDebugUnitTestKotlin,compileReleaseKotlin,compileReleaseUnitTestKotlin}`, `:app:{compileDebugKotlin,compileDebugUnitTestKotlin,compileReleaseKotlin,compileReleaseUnitTestKotlin}`).
- **Wall-clock duration:** `242.3360306` s (`2026-12-24T16:40:25.3719879Z` → `16:44:27.7080185Z`, Gradle summary `BUILD SUCCESSFUL in 4m 1s`).

---

## L. Historical Evidence and Artifact Preservation

Postflight verified:
- **`5/5` historical manifests intact (`495/495` rows, `0` mismatches):**
  - `p04-direct-batch-07-qualification`: `140` rows (`0763a8f1cfdf6daaaebaf90171b2f9f75dbdedfd142e1fd404fecbd7a77568a8`)
  - `p04-direct-batch-07-placeholder-requalification`: `165` rows (`0f92d009ce84b4815aba66126472bbf78aa3abbd44546caf03857bc613df7762`)
  - `p04-direct-batch-07-final-reconciliation`: `8` rows (`320e9cbc32dc14baa4b49b4c1a3e5d0d2524df4810533faedf8c992cafa3bd6b`)
  - `p04-direct-batch-08-qualification`: `72` rows (`2c8d11d2ce771832f2a73249f39fe5e3946f30bc863d89979c0804628389b695`)
  - `p04-direct-batch-09-qualification`: `110` rows (`60e24da57a764d4988e7d504cf54b3f4ddb53fea507d022c0a8d645e9d00afce`), raw log `052c973455ae16ab944b4e6a41475b70c0e6fcc0b754fa26631e8e56938282e9`
- **Dependencies & toolchain:** `598/598` cached pins across `354` components, `6` lockfiles, and toolchain file hashes identical before/after (`1` untouched older unpinned Transform API alternate retained as inventoried).
- **Protected artifacts:** `42/42` tracked protected paths unchanged vs `PROTECTED-BEFORE.json` (4 legacy files, approved branding/v26 XMLs, and the 2 authorized locale files matching frozen R1); historical 07B-FINAL APK unchanged (`9,111,682` B, `924f3087f31d34f036b1d4ef2121c10296e4e91d7cec60c8f68dfb267617f654`); `2` internal lint AARs present (`core/designsystem/build/intermediates/local_aar_for_lint/{debug,release}/out.aar`); zero APK/AAB/distribution outputs generated.
- **Repository & environment:** Zero tracked source/test edits, remote `main` unchanged (`61ee1ba1...`), `0` workflows, `0` Actions runs, `TEMP`/`TMP` restored, zero competing/orphaned build processes.
- **Disk free postflight (vs preflight):** `C:` `94,315,929,600` B (`-46,592,000` B / `-44.43 MiB`); `D:` `57,206,366,208` B (`-90,636,288` B / `-86.44 MiB`). No shared-cache cleanup performed.

---

## M. New Evidence Manifest and Raw Log Identities

Directory: `D:\Job\calculator\tmp\p04-direct-batch-10-qualification\` (`123` files total = `121` manifest rows + `EVIDENCE-MANIFEST.json` + `EVIDENCE-MANIFEST.sha256`). Verified twice via `python -B tmp/p04-direct-batch-10-qualification/manifest.py` and `--verify`.

| Artifact | Bytes | SHA-256 |
|---|---:|---|
| `EVIDENCE-MANIFEST.json` (`121` rows) | `37,512` | `299341CA7C12B84E26F0AC3DF704D1A3F1A25AD876945B350518D59323970D16` |
| `EVIDENCE-MANIFEST.sha256` | `89` | `3BBD2FF6D7619BADEB329FAA15C67698AF2CB2180D7752F9A88FFC3860D66F97` |
| `01-final-qualification.log` | `602,622` | `4990C289F38C24D47D5DF34558FD5025DC4736EA0C38418D45BC640EBC86B84F` |
| `01-final-qualification-meta.json` | `1,599` | `7EB2586E85AB7EB45C0B355AEE3B0AECD11B16DE01D51904A5EB4FF2CE6986DF` |
| `01-final-qualification-outcome.json` | `156` | `1237C0D6A46BCBE8720B86FF0679B4A76AE0372BAF2D7CE69980CE4395791A61` |
| `01-final-qualification-guard-output.txt` | `10,285` | `D581BBEB641454FCD70C6E2624B55A8A294CF832ACED98CB598585E0817C568B` |
| `GUARD-RETURN.json` | `225` | `8E0F9435EA2A7919EB17A410A750898B9AD801B311FC24E94A78AF52ACF0EE40` |
| `AUTHORITY.json` | `3,224` | `C4D9FA90582EB0F949F2D27BCC6BA62675575B78732816DF3599B570D5C9B6E8` |
| `DIRECTOR-RENEWAL.md` | `6,462` | `A209D7487C22B7234E3EB3E42ECB090B2562A6382FF7F7A5003D9E91735C59D3` |
| `PREFLIGHT.json` | `17,188` | `0764CAE432848666A92E86009CDBEAF496B4155F2A55DED0C371DED68DF8548A` |
| `invocation-plan.json` | `4,367` | `451E5A925E21F319D114CEB834C6D8B068F23A777AA9D4530CF94F7F23D3A969` |
| `LAUNCH-RECORD.json` | `2,457` | `592259308C67FED3B28D9D259C9C443D9CFCD671AC9DA01A57A3F3882DE4D0BC` |
| `guard.ps1` | `5,401` | `85142774328DBD744EE566B92FBB4E6C2E4240DBFC029A236A366497842E9958` |
| `HARNESS-DIFF.txt` | `887` | `D727B2F194670A74941E76A90B69343D58475E3F66B85C84141CE8C82AF28BDB` |
| `TASKS-AND-COMPILER.json` | `26,368` | `C2C2BC2EB52A40DF26D936C7FBA9F8CBB22E62FD09D658FBA62EC3CEFBCFDC5C` |
| `TESTCASE-RECONCILIATION.json` | `606,861` | `4D21AA89702D04E50F3A3001360D27B64C407D58EAE278FD6D43FCBD86C8795A` |
| `LINT.json` | `2,599` | `1C6B2FB5C7A9C654994292AC26CB9F1C2F419A727C281052A6D2E7FF9D41CAB2` |
| `POSTFLIGHT.json` | `14,818` | `B661A42615D899DBEF6675B34721B59DF634862705CCE5C19D2C2AC8B4FA016B` |
| `RESULT.json` | `27,764` | `6CD4C1FCED86DDF34B01EB37BAB75D9DCE63FCEE587FF6F5FE1142A7ABAF72D9` |
| `single-invocation.receipt` | `0` | Present (atomic creation marker) |

---

## N. Procedural Notes

- The wrapper command invoking `reconcile.py` followed by an empty `Get-Process` check returned shell exit `1` after printing `Disposition: TECHNICAL PASS` and completing `RESULT.json`/`POSTFLIGHT.json` with zero problems and zero orphan processes (no Gradle retry occurred; `manifest.py` and `manifest.py --verify` both exited `0` cleanly).
- Documentation-only publication follows via one ordinary non-force push on `engineering/p04-direct-batch-01`; the published commit SHA and tree are reported externally after push verification. No PR, merge, tag, release, or `main` change is performed.

---

## O. Technical Verdict and Remaining Limitations

**Technical Verdict: `PASS` (single guarded offline host-JVM and Android lint qualification).** All mandatory Batch 10 execution gates passed (`exit 0`, `9/9` entry tasks `EXECUTED`, `1,484/1,484` tests, `89/89` fresh XML, `0` failures/errors/skips, `1,082` B07 / `808` B08 / `1,296` B09 multisets preserved, `83/83` Opus & `25/25` Sol R1 methods executed and passed, `16/16` parameterized classes unchanged, `0` Kotlin compiler warnings/errors, Debug & Release lint `0` errors/fatals with only historical `OldTargetApi=1` each, `598/598` pins, `6` locks, `495/495` historical manifest rows, `42/42` protected paths and historical APK intact, `0` downloads, `0` CI runs).

**Status invariants and remaining gates:**
- `D-45/B10`: **`CONSUMED`** (zero retries; no second invocation authorized).
- `D-45/B09`: **`CONSUMED`**; Batch 09 remains historical strict **`FAIL` (zero-compiler-warning gate only)**. Batch 08 remains historical **`FAIL`**. Batch 07 initial failure and `D-46` deviation retained.
- Independent evidence reconciliation of `tmp/p04-direct-batch-10-qualification/`: **`PENDING`** (no self-acceptance claimed).
- Retained nonblocking R1 residuals (`GetTextLayoutResult` line/page/API 26+ extras returning false/null on transformed editor, omitted transformed `contentDescription`, stale `SetSelection` callback returning true on Unit handoff, unisolated fifth `onMemoryAdd` reentry test) and all unexecuted runtime obligations (TalkBack, real keyboard/IME, fluent Arabic copy review, physical Android storage/restart/power loss, native intro playback/release latency, launcher icons across API tiers, API 36+ `targetSdk` upgrade, release signing/AAB, performance, `P13`/`P14`) remain **`NOT RUN`**.
- **P04:** **`PARTIAL`** · **Production Release:** **`NO-GO`** · **P05:** **`NOT STARTED`**.
