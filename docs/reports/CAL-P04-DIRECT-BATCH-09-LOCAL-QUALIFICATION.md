# CAL-P04-DIRECT-BATCH-09-LOCAL-QUALIFICATION

- **Order:** `CAL-P04-DIRECT-BATCH-09-LOCAL-QUALIFICATION` (Version 1.0.0)
- **Date:** 2026-12-24
- **Assigned & Actual Executor:** Gemini Helium (extra-high effort) in Google Antigravity, continuing in the same session from `CAL-P04-B08C-F01-FINAL-TEST-CLOSURE` (exact internal runtime model ID not separately exposed by runtime tools; not invented; zero delegation)
- **Deputy Technical Director & Architecture Authority:** GPT-6.2
- **Authorization:** `D-45/B09` — **CONSUMED** (single guarded offline Gradle invocation; zero retries)
- **Disposition:** **`FAIL` — zero-compiler-warning gate only** (4 Kotlin test-only deprecation warning emissions on `KeyEvent.ACTION_MULTIPLE` in `BrandingResourceContractTest.kt`; Gradle exited `0`, `1,296/1,296` tests passed across `78/78` fresh XML reports, both Debug and Release lint passed with zero errors/fatals and only historical `OldTargetApi`)
- **Independent Evidence Reconciliation:** `PENDING` (no self-acceptance claimed)
- **P04 Status:** `PARTIAL`
- **Production Release Verdict:** `NO-GO`

---

## 1. Executor Attestation and Authorship Relationship

- **Environment:** Windows `NT 10.0.26300.0`, Windows PowerShell `5.1.26100.10248` (`pwsh` not on PATH), Python 3, sole workspace `D:\Job\calculator` (single worktree).
- **Repository access:** Direct local Git read/write and authenticated GitHub CLI (`mohamedelsayedarmy95`, `ADMIN`, `visibility: PRIVATE`, Actions `enabled=false`, `0` workflows, `0` runs).
- **Authorship disclosure:** This session/model authored the `B08C-F01` test-only fix at `7dcece61712f335d47f39f00ebef72380d0e8ad2` (publication `85e91177aac5ca97557fadfe94ec0858703fdb82`). GPT-6.2 independently verified that delta at source scope; earlier production code was authored by other models (`6902b911...` Hydrogen, earlier Neon/Opus). No independent acceptance of self-authored work is claimed.
- **Scope limitations:** Host-JVM unit tests and Android static lint only. Zero source/test modifications, zero retries, zero dependency changes/downloads, zero APK/AAB/device/emulator/CI operations.

---

## 2. Synchronization, Authority, and Preflight

Guarded fast-forward-only sync (`git merge --ff-only 8e8df90c8690c88869606a480324e63d49f5d390`) from `85e91177aac5ca97557fadfe94ec0858703fdb82` (`49c856eab738492c52f879ae946163a40323c9a2`) applied exactly four incoming documentation paths (`docs/continuity/CALCULATOR_CONTINUE_CHAT.md`, `docs/quality/VERIFICATION_STANDARD.md`, `docs/reports/CAL-P04-B09-SOURCE-ACCEPTANCE-D45-RENEWAL.md`, `docs/roadmap/MASTER_ROADMAP.md`).

| Identity / Record | Commit / SHA-256 / Value |
|---|---|
| Authorized launch `engineering/p04-direct-batch-01` HEAD / tree | `8e8df90c8690c88869606a480324e63d49f5d390` / `090324662b01c4bc60e0fe5880a45a8815c28296` |
| Launch continuity blob | `5de41892e75a48b86930beff7054726785540145` |
| Renewal record blob / SHA-256 | `5c2382c497933258160c6dfd55fe5de97b0a2de2` / `16eb65b4ed4ea4f30c8f45d46738c4fc7560cb835a100587ccc422e6846f9b7b` |
| Accepted frozen corrected source / tree | `7dcece61712f335d47f39f00ebef72380d0e8ad2` / `0e6accd4485377192cf73de3fd52d3190e10bde8` |
| Independently reviewed production correction / tree | `6902b911b1cc0e1e1a2d8d272f11aa97eb24612e` / `beacaecb551ab97920e66167352bfb8779cb3d4a` |
| Protected remote `main` / tree (unchanged) | `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0` / `9732cad41ebc09024fc87b28b205dd4346c8e7fe` (local `main` untouched at `ef224d3`) |
| `AUTHORITY.json` SHA-256 | `DD426C94169146446C4E49BF09357E4184DE689CF4AAA37406A421968772B43F` |
| `PREFLIGHT.json` SHA-256 | `063E6405B2B36F000FC4FA050B1DB2D9170CC842FAF790012A4A5BDB363700D3` |
| `invocation-plan.json` SHA-256 | `4D29264A714DB8A7B7E06C21FC7C3A4E3E0D36C1D08742E4E5DE7F6027A4F87C` |
| Non-docs delta vs `7dcece61...` | None (docs-only) |
| Non-docs delta vs `6902b911...` | `M app/src/test/java/com/superpowercalculator/app/branding/BrandingResourceContractTest.kt` only |

**Preflight (`PASS`, `0` Gradle invocations prior to launch):**
- Clean index/worktree, single worktree, zero `.git` locks, zero competing `java`/`javaw`/`gradle`/`kotlin`/`kotlinc`/`studio64`/`git` processes, `GRADLE_USER_HOME=D:\Development\Caches\Gradle`, `JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-17.0.18.8-hotspot`, `ANDROID_HOME=D:\Development\Android\Sdk`, Gradle `8.9` installed wrapper marker present (original ZIP absent), AGP `8.7.3`, Kotlin `2.1.0`, `compileSdk 35`, `targetSdk 35`, `minSdk 24`, build-tools `34.0.0`.
- `598/598` cached SHA-256 pins across `354` components (`0` missing, `0` mismatched; `1` untouched older unpinned alternate `com.android.tools.build:transform-api:2.0.0-deprecated-use-gradle-api` never substituted or whitelisted), `6` lockfiles unchanged, `21` build/verification paths unchanged since `feb62fa7...`, zero global init scripts, zero injection env vars, zero processor outputs.
- All `4` historical manifests verified byte-for-byte: `p04-direct-batch-07-qualification` (`140` rows), `p04-direct-batch-07-placeholder-requalification` (`165` rows), `p04-direct-batch-07-final-reconciliation` (`8` rows), and `p04-direct-batch-08-qualification` (`72` rows, SHA-256 `2c8d11d2ce771832f2a73249f39fe5e3946f30bc863d89979c0804628389b695`).
- `42/42` tracked protected paths verified: `40` byte-identical to Batch 08 plus the `2` authorized `v26` adaptive-icon XML updates (`mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml`, `342` B, SHA-256 `71851958be7d87b2a32bd3da5ddad0fc2073098b32bb9eb2b6bc905f89525a16`, matching `6902b911...`), plus historical 07B-FINAL APK (`9,111,682` B, SHA-256 `924f3087f31d34f036b1d4ef2121c10296e4e91d7cec60c8f68dfb267617f654`).
- Init-script guards: `gradle/no-cache-cleanup.init.gradle.kts` (blob `2c559a921b2c94ed6b3f7205f57e404c2a1ec620`, SHA-256 `fc99acf4d8dd245c225671c8ee947ec6f67a9c0d1fa785606048c5fd96c39fa5`), `tmp/mission06-observe.init.gradle` (SHA-256 `6a0886f8f83d6223ed3e90920bbc9a1b0140ec1012e5d37b0a0428120d43b545`).
- Disk free before preflight/launch: `C:` `97,144,803,328` B (initial) / `97,136,050,176` B (preflight); `D:` `62,896,459,776` B (initial) / `62,896,263,168` B (preflight).

---

## 3. Harness Delta, Exact Command, and Single Invocation

- Preserved Batch 08 `guard.ps1` untouched: SHA-256 `061B7C94B1B3BA4F5BBAF87B516E448B205DA455A39A9EB537BC44E7B8CC8583`.
- New ignored Batch 09 `guard.ps1`: SHA-256 `92A0C3F4587969F85D350AC75445D3655CC9B27F9F56645AB1C8574A7B50C8EB` (exact unified diff in `tmp/p04-direct-batch-09-qualification/HARNESS-DIFF.txt`): changed `$evidence` to `tmp/p04-direct-batch-09-qualification`, and replaced PS 7-oriented `*> $log` (which emits UTF-16LE and `NativeCommandError` wrappers in PS 5.1) with raw UTF-8 no-BOM `StreamWriter` capture while preserving `$LASTEXITCODE`, atomic `single-invocation.receipt` creation, all hash/cleanliness/process checks, and `TEMP`/`TMP` restoration in `finally`.
- Authorized command delta: added `--continue` directly after `--rerun-tasks` inside `invocation-plan.json` `tasks`.

```powershell
.\gradlew.bat --offline --no-daemon --no-build-cache --no-configuration-cache --dependency-verification=strict --console=plain --info -I gradle/no-cache-cleanup.init.gradle.kts -I tmp/mission06-observe.init.gradle -Dorg.gradle.caching=false -Dorg.gradle.configuration-cache=false -Djava.io.tmpdir=D:\Job\calculator\tmp\os-tmp -Pkotlin.incremental=false -Pkotlin.compiler.execution.strategy=in-process --rerun-tasks --continue :math:contracts:test :math:parser:test :math:engine-exact:test :core:designsystem:testDebugUnitTest :core:designsystem:testReleaseUnitTest :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintDebug :app:lintRelease
```

- **Invocations:** `1` (`single-invocation.receipt` created atomically; `D-45/B09` **CONSUMED**).
- **UTC start:** `2026-12-24T10:11:17.8114357Z` · **UTC finish:** `2026-12-24T10:15:06.7956646Z` · **Elapsed:** `228.9842289` s (`BUILD SUCCESSFUL in 3m 48s`).
- **Process exit code:** `0` (`guard_exit_code: 0`, `temp_restored: true`, `tmp_restored: true`).
- **Raw log:** `tmp/p04-direct-batch-09-qualification/01-final-qualification.log`, `601,022` B, SHA-256 `052c973455ae16ab944b4e6a41475b70c0e6fcc0b754fa26631e8e56938282e9`.
- **Guard markers verified (`3/3`):** `SuperPower: shared-cache cleanup disabled for this invocation`, `Mission 06: offline=true buildCache=false configurationCacheRequested=false`, `Mission 06: no KAPT/KSP tasks in selected graph`. Zero dependency download lines observed.

---

## 4. Test Execution Matrix and Dual Multiset Reconciliation

All `78/78` XML reports are fresh within `[utc_start, utc_finish + 1]`; `0` stale reports excluded.

| Suite | B07 | B08 | Expected | Discovered | Passed | Failed | Errors | Skipped | Fresh XML |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| `math/contracts/test` | 80 | 82 | 82 | 82 | 82 | 0 | 0 | 0 | 5 |
| `math/parser/test` | 118 | 118 | 118 | 118 | 118 | 0 | 0 | 0 | 9 |
| `math/engine-exact/test` | 598 | 600 | 600 | 600 | 600 | 0 | 0 | 0 | 26 |
| `core/designsystem/testDebugUnitTest` | 4 | 4 | 4 | 4 | 4 | 0 | 0 | 0 | 1 |
| `core/designsystem/testReleaseUnitTest` | 4 | 4 | 4 | 4 | 4 | 0 | 0 | 0 | 1 |
| `app/testDebugUnitTest` | 139 | 0 (`NOT RUN`) | 244 | 244 | 244 | 0 | 0 | 0 | 18 |
| `app/testReleaseUnitTest` | 139 | 0 (`NOT RUN`) | 244 | 244 | 244 | 0 | 0 | 0 | 18 |
| **Total** | **1,082** | **808** | **1,296** | **1,296** | **1,296** | **0** | **0** | **0** | **78** |

- **Vs Batch 07 (`1,082` occurrences / `68` XML):** `1,082/1,082` exact `(module, task, suite, classname, name)` multiplicities preserved (`0` missing), **`278/278` previously missing app occurrences recovered**, `214` added runner occurrences (`109` unique new module/class/method names).
- **Vs Batch 08 (`808` partial passing occurrences / `42` XML):** `808/808` preserved (`0` missing), `488` added runner occurrences (`244` Debug + `244` Release app occurrences, including the `4` Hydrogen `f01_*` methods × `2` variants = `8` occurrences).
- **Focal groups (all `0` failures):**
  - `fc01_*`, `fc02_*`, `fc03_*`, `frozenReplayUsesPreservedImmutableHistoricalPremises`: **`26/26` PASS**.
  - Hydrogen `f01_windowCallback*` (`4` methods × `2` variants): **`8/8` PASS**.
  - `B08C-F01` `bf01_bf04_mainActivityAndOverlayWireExclusiveIsolationWithoutMutatingCalculator`: **`2/2` PASS**.
  - Strengthened `b18_launcherAdaptiveMonochromeAndSplashResourcesResolveStructurally`: **`2/2` PASS**.
- **Per-class `:app` counts (18 classes, identical Debug & Release = `244` each):** `BuildConfigContractTest` `3`, `ManifestContractTest` `3`, `MergedManifestSecurityContractTest` `11`, `ResourceAndThemeContractTest` `13`, `BrandingResourceContractTest` `10`, `IntroPlaybackAcquisitionTest` `8`, `IntroPolicyTest` `36`, `AnsSessionTest` `20`, `BoundEngineAdapterTest` `8`, `CalculationSessionTest` `22`, `ExactEngineAdapterContractTest` `8`, `ExpressionEditTest` `7`, `HistoryCodecTest` `9`, `HistoryEntryImmutabilityTest` `8`, `HistoryPersistenceControllerTest` `19`, `HistoryStoreTest` `13`, `MemorySessionTest` `38`, `ResultPresentationTest` `8`.

---

## 5. Task Graph, Compiler Warnings (**Single Gate Failure**), and Android Lint

- **Task graph:** Exact `205` tasks (`+0` / `-0` vs baseline). All `9` approved entry tasks `EXECUTED`.
- **Outcome counts:** `EXECUTED: 160`, `UP-TO-DATE: 17`, `NO-SOURCE: 22`, `SKIPPED: 6` (sum `205`); Gradle reported `158 actionable tasks: 158 executed` (excludes 2 zero-work tasks from Gradle's actionable counter).
- **Kotlin compiler completions:** `14/14` tasks using `IN_PROCESS` strategy; `0` errors.
- **Kotlin compiler diagnostics (`4` warning emissions — blocks strict `TECHNICAL PASS`):**
  - Pre-existing deprecation references inside Hydrogen's `f01_windowCallbackAdapterAndAndroidKeyMappersPreserveProductionKeyPolicyAndPostTeardownRouting` (`BrandingResourceContractTest.kt`), compiled for the first time in Batch 09 because Batch 08 aborted at `:app:lintDebug` prior to app unit-test compilation:
    - `LOG L5791 [:app:compileReleaseUnitTestKotlin]`: `BrandingResourceContractTest.kt:769:85 'static field ACTION_MULTIPLE: Int' is deprecated. Deprecated in Java.`
    - `LOG L5792 [:app:compileReleaseUnitTestKotlin]`: `BrandingResourceContractTest.kt:835:81 'static field ACTION_MULTIPLE: Int' is deprecated. Deprecated in Java.`
    - `LOG L5821 [:app:compileDebugUnitTestKotlin]`: `BrandingResourceContractTest.kt:769:85 'static field ACTION_MULTIPLE: Int' is deprecated. Deprecated in Java.`
    - `LOG L5822 [:app:compileDebugUnitTestKotlin]`: `BrandingResourceContractTest.kt:835:81 'static field ACTION_MULTIPLE: Int' is deprecated. Deprecated in Java.`
  - Zero warnings in production sources (`:math:*`, `:core:designsystem`, `:app` main Debug/Release). No suppression or edit was made.

### Android Lint (Both Variants Fresh, `3/3` Reports Each: XML/HTML/TXT)

| Rule | Debug | Release | Adjudication |
|---|---:|---:|---|
| `RestrictedApi` | **0** | **0** | **CLEARED** (was 3 errors in B08 Debug) |
| `MonochromeLauncherIcon` | **0** | **0** | **CLEARED** (was 2 warnings in B08 Debug) |
| `MissingApplicationIcon` | **0** | **0** | **CLEARED** in both variants |
| `NewApi` | **0** | **0** | **CLEAN** (API 26 `onPointerCaptureChanged` guard verified by lint) |
| `OldTargetApi` | 1 (Warning) | 1 (Warning) | Historical `app/build.gradle.kts:17:9` (`targetSdk 35`; separately gated API 36+ upgrade) |
| Errors / Fatals / Other Warnings | **0 / 0 / 0** | **0 / 0 / 0** | Clean |

---

## 6. Postflight Preservation, Storage, and Manifest

- **Protected files & historical artifacts:** `42/42` tracked protected files unchanged vs `PROTECTED-BEFORE.json` (including all 4 legacy files byte-for-byte, approved branding assets, and the 2 authorized `v26` XMLs matching `6902b911...`); historical 07B-FINAL APK untouched (`9,111,682` B, `924f3087f31d34f036b1d4ef2121c10296e4e91d7cec60c8f68dfb267617f654`); `2` internal lint AARs recorded (`core/designsystem/build/intermediates/local_aar_for_lint/{debug,release}/out.aar`); no APK/AAB/distribution packaging.
- **Dependencies & toolchain:** `598/598` cached pins across `354` components, `6` lockfiles, and toolchain file hashes identical before/after (`1` untouched older unpinned Transform API alternate retained as inventoried).
- **Historical evidence manifests:** All `4` intact (`140`, `165`, `8`, and Batch 08 `72` rows SHA-256 `2c8d11d2ce771832f2a73249f39fe5e3946f30bc863d89979c0804628389b695`). Batch 08 remains historically `FAIL` (`D-45/B08` consumed); Batch 07 initial failure and `D-46` deviation retained.
- **Git & GitHub:** Worktree clean, remote `main` unchanged (`61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0`), `visibility: PRIVATE`, `0` Actions runs, `0` workflows.
- **Disk free postflight (vs preflight):** `C:` `97,129,820,160` B (`-6,230,016` B); `D:` `62,807,965,696` B (`-88,297,472` B). No shared-cache cleanup performed.
- **Batch 09 evidence manifest:** `tmp/p04-direct-batch-09-qualification/EVIDENCE-MANIFEST.json`, **`110` verified rows**, SHA-256 **`60e24da57a764d4988e7d504cf54b3f4ddb53fea507d022c0a8d645e9d00afce`** (`EVIDENCE-MANIFEST.sha256` stored separately; verified via `python -B tmp/p04-direct-batch-09-qualification/manifest.py --verify`).

---

## 7. Remaining Limitations and Next Gate

- **Single Batch 09 finding:** Strict `TECHNICAL PASS` is withheld solely for the `4` compiler deprecation warning emissions on `KeyEvent.ACTION_MULTIPLE` in `BrandingResourceContractTest.kt:769,835` (test-only; `0` errors; `0` production warnings). Disposition requires Deputy/Director adjudication (either targeted remediation of the deprecated constant in a subsequent authorized change/cycle or explicit acceptance of the test-only deprecation warning).
- **Retained residuals & runtime obligations:** `originalCallback` indirect Activity retention, structural wiring test scope, API 35 signature vs platform-source caveats, non-null platform `KeyEvent` dispatch, and all Android physical-device checks (real `Window.Callback` / hardware keys, API 26+ `onPointerCaptureChanged`, API 24–25/26–32/33+ launcher icon rendering, TalkBack, focus, IME, native playback/release latency, RTL/persistence IO, performance) remain **`NOT RUN`** for P13/P14.
- **Status invariants:** Batch 09 **`FAIL`** (zero-warning gate only; `1,296/1,296` tests & both lint variants passed) · `D-45/B09` **`CONSUMED`** · Batch 08 **`FAIL`** (`D-45/B08` `CONSUMED`) · `P04` **`PARTIAL`** · Release **`NO-GO`**.
- **Next gate:** Independent evidence reconciliation of `tmp/p04-direct-batch-09-qualification/` and GPT-6.2/Director disposition on the 4 test-only `ACTION_MULTIPLE` deprecation warnings. No source fix, retry, Opus mission, or next phase is authorized here.
