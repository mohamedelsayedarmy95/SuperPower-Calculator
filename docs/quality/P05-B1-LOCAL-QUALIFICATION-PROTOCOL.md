# P05-B1 LOCAL QUALIFICATION PROTOCOL

**Document ID:** QUAL-P05-B1-001

**Mission of origin:** CAL-P05-B1-SOVEREIGN-AUTONOMOUS-CLOSURE-02; revised by CAL-P05-B1-SOVEREIGN-BLOCKER-CLOSURE-04

**Status:** BLOCKED FOR LAUNCH — RC-01/02/03/04 correction candidate is published, non-author review pending; actual local guard/observer integration and KGP disposition not accepted. NOT EXECUTED. Bound to the corrected source candidate below; all expected numeric execution counts are predictions. This document authorizes nothing.

---

## 1. Purpose

This protocol qualifies the B1 numeric kernel (`:math:engine-numeric`) on the development laptop. It answers three questions:

1. Does the source compile without a warning, and do its complete, independently recounted scientific test inventory passes?
2. Do the compiled classes use only reviewed platform members (R-06)?
3. Do the 1,484 test cases of Batch 10 still pass?

It cannot answer how the kernel behaves on a device, how fast it is or how much heap it needs. It also does not replace the review of the source by someone other than its author.

## 2. What is qualified

| Item | Value |
|---|---|
| Workspace | `D:\Job\calculator`, the only workspace |
| Remote | `origin`, private repository `mohamedelsayedarmy95/SuperPower-Calculator` |
| Branch | `engineering/p04-direct-batch-01` |
| Source candidate | commit `b27c377952d932d8c6c0920e4b27804f2710a046`, tree `fdb27f367ee0051ffd1cf0e8b2b2dc760bee01c3` |
| `math/engine-numeric/src` | tree `5fe82cb34e9dc41bee1e4c8e8f57638944e1d960` |
| `math/engine-numeric/audit` | tree `5c747824892e783590fdb4eb8f8e53705c90cef1` |
| `math/engine-numeric/build.gradle.kts` | blob `dea9c5d007dd40348c91ccab234f9e51114eb875` |
| Last qualified baseline | Batch 10, launch `42000402e0b4109bf2c0f151a94e1407731deeb3`, tree `b0710f16b080aff9898d60faaefa3271677a02d8` |
| Protected `main` | `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0`, tree `9732cad41ebc09024fc87b28b205dd4346c8e7fe` |
| Local checkout on 2026-12-25 | `7f991f7331e00ba6c7cfbfb7e9eb45a3aca4be12`, clean at Sol's inspection; current local status/ancestry must be rechecked |

The identities in this table bind the corrected source candidate, which is not yet accepted by a non-author. A change outside documentation or the separately authorized seventh lockfile requires a new binding and review. The **launch commit** is the exact commit that the Director's order names. Compared with the source candidate it may change only files under `docs/` and, from stage 4 on, add `math/engine-numeric/gradle.lockfile`. Any other difference is a different candidate, and this protocol must be bound to it again before use.

## 3. Conditions before stage 1

1. A reviewer who did not write RC-01–RC-04 has accepted the corrected source delta; a non-author has reviewed the actual corrected local guard/observer and their stage-vector, task-graph and one-use receipt enforcement.
2. A Director's order names the stages, the executor and the launch commit. One order may cover several stages, and each stage can be used once. `D-45/B10` is consumed and covers nothing here.
3. The Director has renewed the disposition of the build-tool advisories, `CVE-2026-53914` first, for exactly these Gradle runs. The dependency register requires this before any mission starts Gradle.
4. The work costs nothing. It uses installed tools only: no download, no paid service, no GitHub Actions, no emulator, and no device before stage 6.

## 4. Rules for every stage

- Work in Windows PowerShell 5.1 in `D:\Job\calculator`, with `GRADLE_USER_HOME` set to `D:\Development\Caches\Gradle`, Gradle 8.9 from the wrapper, Temurin JDK 17.0.18 and the installed Python 3 (3.15.2 on 2026-12-25).
- Write evidence to a new folder, `tmp/p05-b1-qualification/stage-N`. Git ignores `tmp/`. Never write into the folder of an earlier qualification.
- Record the same facts before and after: HEAD, tree, branch, `git status --porcelain=v1 --untracked-files=all`, free bytes on C: and D:, the two remote branch heads, and the Actions state (0 runs, 0 workflows, disabled).
- The tracked/untracked working tree must be clean at the start. Inspect ignored paths separately for collisions, provenance and executable inputs; if any check fails, stop and report without modifying user work.
- Never use `git stash`, `reset`, `clean`, `rebase`, a forced push or `gradlew clean`.
- Do not start Gradle while a `java`, `javaw`, `gradle`, `kotlin`, `kotlinc`, `studio64` or `git` process runs. Report the process. Do not stop it.
- Before each Gradle run, both drives need at least 2 GiB free. Batch 10 used 46,592,000 bytes on C: and 90,636,288 bytes on D:.
- Keep raw logs unedited.
- Never change source, tests, allowlist, lockfiles or pins to make a stage pass.

## 5. Gradle command

Every Gradle run starts with this prefix, unchanged since Batch 09. `<arguments>` differs by stage.

```powershell
.\gradlew.bat --offline --no-daemon --no-build-cache --no-configuration-cache --dependency-verification=strict --console=plain --info -I gradle/no-cache-cleanup.init.gradle.kts -I tmp/mission06-observe.init.gradle '-Dorg.gradle.caching=false' '-Dorg.gradle.configuration-cache=false' '-Djava.io.tmpdir=D:\Job\calculator\tmp\os-tmp' '-Pkotlin.incremental=false' <arguments>
```

Nobody types it by hand. The historical Batch 10 guard is not by itself sufficient: forwarding caller-controlled @Tasks after checking plan hashes does not bind the actual invocation (IR03-P2). Its local source and the observer must be inspected and a corrected guard independently reviewed before launch. The guard MUST use an argument vector derived only from the stage's sealed plan; no free-form task or flag parameter, no shell interpolation, no appended arguments, no environment-supplied Gradle arguments. Every stage has an independent one-use authority, plan, preflight, receipt and output directory. See section 5A. The original guard and init scripts are evidence, not authorization.

| Harness file | SHA-256 |
|---|---|
| `tmp/p04-direct-batch-10-qualification/guard.ps1` | `85142774328dbd744ee566b92fbb4e6c2e4240dbfc029a236a366497842e9958` |
| `gradle/no-cache-cleanup.init.gradle.kts` | `fc99acf4d8dd245c225671c8ee947ec6f67a9c0d1fa785606048c5fd96c39fa5` |
| `tmp/mission06-observe.init.gradle` | `6a0886f8f83d6225ed3e90920bbc9a1b0140ec1012e5d37b0a0428120d43b545` |

Every log must contain these three lines:

```text
SuperPower: shared-cache cleanup disabled for this invocation
Mission 06: offline=true buildCache=false configurationCacheRequested=false
Mission 06: no KAPT/KSP tasks in selected graph
```

A log line that reports a download fails the stage. If an artifact is missing, report its exact coordinate and stop. Never drop `--offline` or strict verification to get past it.

## 5A. Exact invocation and task-graph contract (IR03-P2)

The new host-only `math/engine-numeric/audit/qualification_plan.py` defines the exact prefix and ordered stage suffixes for stages 3, 4 and 5 and validates a complete plan. Its tests are authored, NOT RUN. It is not a Gradle launcher and is not integrated with the local historical guard.

Before any stage, the Director's distinct authority must identify stage, executor, launch commit and tree, plan SHA-256, preflight SHA-256, corrected guard/observer hashes and applicable renewed KGP disposition. The plan binds the same exact stage and launch identity, canonical workspace, wrapper path/hash, environment fingerprint, argument vector, reviewed exact task graph, and unique receipt path. Its bytes must be the bytes approved by the Director; never regenerate an approved plan with a different vector. The guard must reject any mismatch before a Gradle process starts. Compare the historical guard and observer against actual local bytes; check all Gradle user/project init sources, environment/ORG_GRADLE_PROJECT_* settings, wrapper, build files, local.properties and ignored inputs. Do not expose environment secrets in evidence: record reviewed keys and securely compute a digest over effective values.

Required integration: obtain arguments exclusively from the validated plan, pass the literal array to the existing process invocation (no caller @Tasks, no command string evaluation), create a receipt atomically with exclusive creation immediately before spawn; no reuse after receipt even if launch fails. Validate that the receipt path belongs to the new stage directory, is not a symlink/reparse point, and that all planned input identities still match. Configure the separately reviewed observer to compare the actual ordered-independent task-path set against the sealed exact set in taskGraph.whenReady, before task actions; reject any unplanned/missing task, KAPT/KSP, dynamic additions or unauthorized init script. This graph gate is not a substitute for pre-launch configuration security. If the exact graph cannot be prepared from existing evidence and reviewed source, the stage stays blocked rather than using a dry run without authority. Test rejection of changed flag, reordered/substituted suffix, wrong stage or launch, altered plan digest, wrong graph, and repeated receipt before release of the actual guard. Preserve receipt and partial logs on every post-receipt failure. No execution is authorized by this specification.

## 6. Stages

Expected values are predictions from reading the source, the scripts and earlier logs. None of them has been observed for this module.

### Stage 1: synchronize the workspace

This follows `GOV-SYNC-001`. Fetch, then check ancestry and incoming paths before anything moves.

```powershell
git fetch origin engineering/p04-direct-batch-01
```

```powershell
git merge-base --is-ancestor HEAD <launch commit>
```

```powershell
git diff --name-status --no-renames HEAD <launch commit>
# Also compare accepted source candidate to launch and inspect all untracked/ignored paths.
```

```powershell
git merge --ff-only --no-overwrite-ignore <launch commit>
```

- Stop if remote branch or main differs from the authority, HEAD is not an ancestor, or any incoming path conflicts with a file or directory on disk that is not tracked by HEAD. Inspect both ancestor and descendant path collisions, case-insensitive Windows aliases and reparse points. Record untracked and ignored paths using Git plus filesystem inspection; a clean porcelain status alone is insufficient. Preserve evidence and stop on any conflict, including ignored files. No deletion or stash.
- A fast-forward is not guaranteed to preserve every ignored path by default. The explicit --no-overwrite-ignore guard is mandatory, as is collision inspection. Verify settings.gradle.kts against the actual pre-sync HEAD blob before merging and the accepted launch blob afterwards; do not require the post-B1 settings identity before synchronization. Regression of the synchronization procedure must demonstrate a synthetic ignored-path collision stops the merge; no local execution is authorized here.

**Pass:** HEAD and tree equal the launch commit, the status is empty, and every identity in sections 2 and 7 matches. The four legacy files have the same SHA-256 as before.

### Stage 2: audit gate without Gradle

```powershell
New-Item -ItemType Directory tmp\p05-b1-qualification\stage-2
```

```powershell
cmd.exe /d /c "python -B -m unittest discover -s math/engine-numeric/audit -p test_*.py > tmp\p05-b1-qualification\stage-2\host-tests.log 2>&1"
```

```powershell
cmd.exe /d /c "python -B math/engine-numeric/audit/api24_gate.py --api-versions D:\Development\Android\Sdk\platforms\android-36\data\api-versions.xml --api-sha256 923f7e6367759e127679b6b5a4156ee801100e3cc07dc1d99cb811e791e45435 > tmp\p05-b1-qualification\stage-2\source-scan.log 2>&1"
```

**Pass:** both commands exit with 0. The first log reports `Ran 49 tests` and `OK`, with nothing skipped. The second log is exactly:

```text
SOURCE_GATE_PASS: 19 files; 161 rows; 1695 reviewed uses; 82 platform members
API_LEVELS_PASS: 923f7e6367759e127679b6b5a4156ee801100e3cc07dc1d99cb811e791e45435
COMPILED_GATE_NOT_RUN; source names alone do not establish API 24 compatibility
```

This stage, only after actual successful execution and independent reconciliation, proves the gate's host fixtures and contextual inventory match the reviewed source. Manual exact per-use classification still requires non-author review; this does not prove generated references or Android compatibility. The recorded SDK XML digest must be rechecked against the approved local input.

### Stage 3: seventh lockfile

One Gradle run with these arguments:

```text
--write-locks :math:engine-numeric:dependencies
```

The `dependencies` task resolves every configuration of this one module. The three existing math lockfiles were written the same way (`tmp/mission06/B11-deps.log`).

- **Expected file:** `math/engine-numeric/gradle.lockfile` with 19 coordinates, identical to the lockfiles of the other three math modules. The module has the same plugin and the same JUnit version, and a lockfile does not list project dependencies.
- **Check:** `git hash-object math/engine-numeric/gradle.lockfile` prints `442de5663dae31573d83108f18103c7dab66e02f`. The file has 2,982 bytes in Git and 3,005 on disk, because Gradle writes Windows line endings.
- The run also rewrites `settings-gradle.lockfile` with the same content. Its time stamp changes and its blob does not.
- On 2026-12-25 all 19 coordinates were pinned, and their 38 pinned files were in the local cache with the pinned SHA-256.

**Pass:** exit code 0, the three log lines of section 5, no download, the expected blob, every blob of section 7 unchanged, and exactly one new path in `git status`.

Stop if the blob differs or if another file changes. Do not edit the lockfile. Do not use `--write-verification-metadata`, `--update-locks` or `--refresh-dependencies`. In an earlier mission the first lock run of a new module failed strict verification, because it asked for metadata files that were not pinned. If that happens here, the author aligns the versions and nobody adds a pin.

After review, commit the lockfile with the record of this stage and nothing else. Commit and push need their own line in the order. That commit, or a later one that changes only `docs/`, is the launch commit of stages 4 and 5.

### Stage 4: first compilation and compiled scan

`math\engine-numeric\build\classes` must not exist. If it does, stop and find out what created it.

One Gradle run with these arguments:

```text
-Pkotlin.compiler.execution.strategy=in-process --rerun-tasks :math:engine-numeric:compileKotlin :math:engine-numeric:compileTestKotlin
```

**Pass for the compilation:** exit code 0, the three log lines, five Kotlin compilations (main code of the four math modules, test code of this one), and no compiler warning or error in main or test code. One warning fails the stage, as it did in Batch 09.

Then scan the classes that this run produced. Before any other process can alter them, the reviewed guard must record the complete output inventory and provenance from the fresh compilation. All paths and hashes below come from reviewed installed inputs, never a download or an inferred hash:

```powershell
$runtime = 'D:\Development\Caches\Gradle\caches\modules-2\files-2.1\org.jetbrains.kotlin\kotlin-stdlib\2.1.0\85f8b81009cda5890e54ba67d64b5e599c645020\kotlin-stdlib-2.1.0.jar'
```

```powershell
$apiVersions = 'D:\Development\Android\Sdk\platforms\android-36\data\api-versions.xml'
$apiSha256 = '923f7e6367759e127679b6b5a4156ee801100e3cc07dc1d99cb811e791e45435'
$sdkJar = 'D:\Development\Android\Sdk\platforms\android-36\android.jar'
# $sdkSha256: actual approved installed SDK jar hash, never a guessed value.
# $annotations: actual pinned annotations-13.0.jar path, verified before launch.
# $capture and $captureSha256: trusted stage-4 output capture and its actual digest.
cmd.exe /d /c "python -B math/engine-numeric/audit/api24_gate.py --classes math/engine-numeric/build/classes/kotlin/main --runtime $runtime --annotations $annotations --api-versions $apiVersions --api-sha256 $apiSha256 --sdk-jar $sdkJar --sdk-sha256 $sdkSha256 --output-manifest $capture --output-manifest-sha256 $captureSha256 > tmp\p05-b1-qualification\stage-4\compiled-scan.log 2>&1"
```

**Pass for the scan:** exit code 0 and a last line that starts with `COMPILED_REFERENCE_PASS`. A reviewer explains every `NOT_USED` line or has the entry removed in a new candidate. The number of classes is not predicted.

Keep the actual launch commit/tree, start time, compile log and exclusive receipt, every production output file's relative path/size/time/SHA-256, SDK XML and jar hashes, pinned runtime and annotations hashes, and the printed SOURCE_CLASS_SEAL_SHA256. Require empty output before the run and fresh outputs afterwards. The trusted capture JSON schema 1 has exactly: schema, sourceIdentities (the reviewed manifest files map), buildFile (reviewed blob), apiSha256, sdkSha256, runtimeSha256, annotationsSha256, launchCommit, launchTree, compileLogSha256, compileReceiptSha256, outputs (relative path -> SHA-256, including every .class and the nonempty META-INF/*.kotlin_module file). Preserve the raw capture and bind its SHA-256 into the scan. The pinned annotations-13.0.jar SHA-256 is ace2a10dc8e2d5fd34925ecac03e4988b2c0f851650c94b8cef49ba1bd111478 (existing pin). Do not synthesize SDK or capture hashes. The capture's freshness and completeness depend on the independently reviewed actual guard and evidence, not the digest alone. The scanner checks structural classfile attributes and exact reference resolution, not general JVM bytecode verification or Kotlin metadata decoding.

Read two more things in the compiled output with the installed `javap`:

- which constructors and methods a Java caller can see although Kotlin marks them internal, compared with section 7 of the threat model;
- whether each generated method (accessor, bridge, enum helper) refers only to members that the scan listed.

### Stage 5: full run

One Gradle run with these arguments. They are those of Batch 10 plus the new test task.

```text
-Pkotlin.compiler.execution.strategy=in-process --rerun-tasks --continue :math:contracts:test :math:parser:test :math:engine-exact:test :math:engine-numeric:test :core:designsystem:testDebugUnitTest :core:designsystem:testReleaseUnitTest :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintDebug :app:lintRelease
```

The preflight and reconciliation scripts of Batch 10 are copied to the new folder and bound to new values. Only these values change:

| Value | Batch 10 | This run |
|---|---|---|
| Launch commit and frozen source | Batch 10 identities | launch commit of this stage and source candidate `b27c3779…` |
| Entry tasks | 9 | 10 |
| Test cases and XML files | 1,484 in 89 | 1,709 in 95 |
| Kotlin compilations | 14 | 16 |
| Lockfiles | 6 | 7 |
| Pins and components | 598 and 354 | unchanged |
| Build files | 21, all unchanged | 23. The two new ones belong to the numeric module, and `settings.gradle.kts` has one new line, the include |
| Protected paths | 42 | the same 42, unchanged. The author compared them on 2026-12-25 |
| Task graph | 205 tasks | the same 205, and every additional task belongs to `:math:engine-numeric` |
| Earlier evidence | 495 manifest rows | 616 rows, because the 121 rows of Batch 10 join them |

The Batch 10 manifest has SHA-256 `299341ca7c12b84e26f0ac3df704d1a3f1a25ad876945b350518d59323970d16`.

Expected result by suite:

| Suite | Batch 10 | Expected cases | Expected XML files |
|---|---:|---:|---:|
| `:math:contracts:test` | 89 | 89 | 6 |
| `:math:parser:test` | 128 | 128 | 10 |
| `:math:engine-exact:test` | 611 | 611 | 27 |
| `:math:engine-numeric:test` | none | 225 | 6 |
| `:core:designsystem`, debug and release | 4 + 4 | 4 + 4 | 1 + 1 |
| `:app:testDebugUnitTest` | 324 | 324 | 22 |
| `:app:testReleaseUnitTest` | 324 | 324 | 22 |
| **Total** | **1,484** | **1,709** | **95** |

The 225 numeric cases are plain `@Test` methods, none parameterized: `IndependentCertificateTest` 53, `ScientificEngineTest` 53, `ScientificSourceTest` 37, `ScientificEvaluatorTest` 31, `ScientificIntervalsTest` 26, `ScientificFoundationTest` 25.

**Pass:** all of the following hold.

- Exit code 0, the three log lines, no download, no compiler warning or error in 16 compilations.
- 1,709 cases pass, with no failure, error or skip. Every XML file is younger than the start of the run.
- The Batch 10 cases are all there, with the same names and the same number of occurrences.
- Both lint variants are fresh, with no error and no fatal finding. The only finding is the historical `OldTargetApi`, once per variant.
- Every test named in section 8 is found in the XML and passed.
- The compiled scan, run again on the new classes with its own trusted fresh output capture and receipt/log hashes, passes. Full seals intentionally differ when their provenance differs. Compare the complete per-output SHA-256 map and stable reviewed source/SDK/runtime identities against stage 4; investigate any byte difference before acceptance. Never reuse stage-4 capture as stage-5 evidence.
- Lockfiles, pins, protected paths, earlier manifests and the historical APK are unchanged.

### Stage 6: physical device

This stage follows `QUAL-DEV-001` and needs a separate order after stages 1 to 5 have passed. No emulator can stand in for it.

- **Minimum version.** Only a device with API 24 can confirm the minimum version, because old Android versions have their own `java.math` implementation. The only device with recorded evidence so far is a HONOR JSN-L22 with API 29. Without an API 24 device this item stays `BLOCKED`.
- **Test vehicle.** The kernel is not connected to the app, so there is nothing to install yet. Either block B4 brings an instrumented test, or a reviewed script turns the test classes into a dex file with the installed `d8` and runs them with `app_process`. The second way has not been tried.
- **To record.** Everything `QUAL-DEV-001` section 3 asks for, plus the results of the 225 numeric tests, time and peak heap of the largest accepted expressions, the time from a cancellation to the end of the calculation, and one run with Arabic as the device language.
- One device does not prove the others.

## 7. Protected identities

These Git blobs must be the same before and after every stage.

| File | Blob |
|---|---|
| `app/gradle.lockfile` | `3432ab2cb4b8c85da7e85722a04e784bcc6ab1a0` |
| `core/designsystem/gradle.lockfile` | `78656b776930609f465d67dc1b4de5cee0f7a294` |
| `math/contracts/gradle.lockfile` | `442de5663dae31573d83108f18103c7dab66e02f` |
| `math/parser/gradle.lockfile` | `442de5663dae31573d83108f18103c7dab66e02f` |
| `math/engine-exact/gradle.lockfile` | `442de5663dae31573d83108f18103c7dab66e02f` |
| `settings-gradle.lockfile` | `709a43f74f807462af96e6fa3dee48a1b4f9d7cb` |
| `gradle/verification-metadata.xml` | `b6564678de3370c41a4413c9295e68d1c9244891` |
| `gradle/libs.versions.toml` | `5321c60d67b5ceaaf5442caa8555c0dd194d7257` |
| `gradle/wrapper/gradle-wrapper.properties` | `68e8816d71c98108f09712e252a7df785202e889` |
| `gradle/wrapper/gradle-wrapper.jar` | `2c3521197d7c4586c843d1d3e9090525f1898cde` |
| `build.gradle.kts` | `35bda2b3ffcf5cdab938a45e7047ab2fcdd1df38` |
| `gradle.properties` | `00d21e04a8a4f34a01d672f75a01fa4e51091319` |
| `settings.gradle.kts` | `96238b619ebdb459982f1d48b44f2148d88357d7` |
| `app.js` | `b46e2b2686b41ab1fe43cc4d67701f3a878b29e6` |
| `index.html` | `afdb88f1969cd40ca3cf2ec951b163eef69f9e64` |
| `styles.css` | `baae9812cc176f458670acedc2c305cad096997b` |
| `Untitled-1.py` | `a4911fb9afef5d5bd417e57e19f69953941d05b2` |

Compare with `git hash-object <file>`. The lockfiles and the pin file have Windows line endings on disk, and this command applies the repository's text rules. The 598 pins are compared with the cached artifacts as in Batch 10.

The root build scripts can change compiler options from outside the module. That is why they are bound here: the audit gate does not look at them.

## 8. Tests to confirm by name

A total can hide a missing test. The report of stage 5 lists the result of each of these.

| Property | Tests |
|---|---|
| Cancellation wins over every other outcome | `everyInterruptionPointEndsWithoutAValue`, `immediateCancellationBeatsInputAndDeadlineLimits`, `cancellationPrecedesMalformedSyntaxAndInputLimit`, `cancellationAfterParseDiscardsPassBeforeArithmetic`, `cancellationBeforeIndependentCheckOverridesCandidate`, `cancellationAtLastCheckpointRejectsPreviouslyComputedResult`, `cancellationOverridesPreviouslyObservedHardFailure`, `lateCancellationAndDeadlineOutrankAProvenMismatch` |
| The deadline ends a calculation without a value | `deadlineZeroFailsBeforeSyntax`, `deadlineCountsTheTimeSinceTheStart`, `deadlineAfterPrimitiveDiscardsResultAndReleasesReservation`, `deadlineAtLastCheckpointRejectsPreviouslyComputedResult`, `firstHardLimitSurvivesLaterDeadline`, `publicEntryUsesTheSystemClock` |
| Ratified ceilings hold at the boundary | `budgetRejectsRaisedCaps`, `ledgerQuotasAdmitTheirCeilingAndRejectOneMore`, `eachEvaluatorQuotaIsReportedByItsOwnName`, `exactReducedComponentLimitBoundaryVectors`, `exponentAndComponentBoundariesHoldForBothSigns`, `decimalLimitsHoldAtTheirBoundaries`, `workspaceUnitsFollowTheRatifiedModel`, `zeroWorkspaceAndOutputHaveBoundedValueFreeFailure` |
| Size is predicted before allocation | `predictedTemporaryLimitPrecedesAllocation`, `integerPredictionsFollowTheRatifiedBounds`, `predictionsCoverTheAlignedOperands` |
| The checker's own limits never look like a mismatch | `eachCheckerQuotaOnlyMakesTheCheckUnavailable`, `verifierQuotaIsUnavailableNotMismatchOrSharedFailure`, `verifierIterationQuotaIsUnavailableAndPreservesSharedLedger`, `verifierBitQuotaIsUnavailableNotMismatch`, `partialVerifierQuotasDoNotMasqueradeAsMismatch`, `sharedWorkspaceFailureIsTerminalForVerifier`, `requestLimitsBindTheCheckerToo` |
| A false claim is never published or called unavailable | `forgedEvidenceIsAMismatchUnderBothPolicies`, `forgedIntervalsAreMismatchesUnderBothPolicies`, `forgedRoundingClaimsAreMismatchesUnderBothPolicies`, `claimForAnotherScheduledPrecisionIsAMismatch`, `verifiedPublicationUsesOwnedEvidenceNotCallerList`, `verifiedPowerStepsAreCopiedExactlyOnce`, `disprovedLiteralClaimIsNotReportedAsUnchecked`, `eachPresetAcceptsOnlyItsOwnSchedule`, `unexpectedInternalExceptionIsNeverCheckUnavailable`, `verifierUnavailableRequiredCannotIssueValue`, `verifierUnavailableOptionalIssuesExplicitlyUncheckedValueWithoutRetry` |

These tests use a controlled clock and a scripted cancellation signal, except the one for the system clock. They show the order of outcomes. They do not measure how long a real cancellation takes.

## 9. Result of a stage

Use the statuses of `VERIFICATION_STANDARD.md`. A failed stage is `FAIL`, and its cause is named:

| Cause | Example | Authority used | What follows |
|---|---|---|---|
| Not launched | dirty tree, moved branch, low disk space, competing process | no, status `BLOCKED` | remove the cause and start again under the same order |
| Environment | Gradle cannot start, an artifact is missing offline | yes | report the exact cause, download nothing |
| Compile error or warning | any `e:` or `w:` line | yes | back to the author, new candidate |
| Audit gate | `GATE_FAIL`, or a `NOT_USED` line nobody can explain | yes | back to the author. Never add an entry only to pass |
| Numeric tests | one of the 225 cases fails, errors, is skipped or is missing | yes | find the root cause first. An expected value changes only with independent proof |
| Regression | a Batch 10 case is missing or does not pass | yes | stop work on P05 until it is explained |
| Accounting | everything passes, but the counts differ from section 6 | yes | explain each difference. Correct a wrong prediction here, never in the evidence |
| Evidence | missing log, overwritten file, changed earlier manifest | yes | the run cannot be accepted |
| Interruption | power loss, closed window, killed process | yes | keep the partial evidence. What did not run is `NOT RUN` |

A Gradle stage is used up at exclusive receipt creation immediately before attempted spawn, whatever happens afterwards. No stage is repeated without a new order. Pre-receipt failures never spawn Gradle. The stage contract and actual local guard integration must be reviewed first.

## 10. Stopping and going back

- Stop at the first failed check. Later stages do not start.
- Stage 1 needs no undo. If a later stage fails, leave the checkout where it is. Never move the branch back.
- If stage 3 produces an unexpected lockfile, move that file into the evidence folder and confirm that the status is empty again. If the run changed an existing lockfile, copy the changed file into the evidence folder first. Then restore that one file with `git restore`, and only after a reviewer has confirmed that this run alone changed it.
- Leave build output in place until the evidence has been accepted. Git ignores it.
- Write one manifest per stage with the path, size and SHA-256 of every evidence file. Do not touch it afterwards.

## 11. What may be claimed

| After | May be claimed | Still open |
|---|---|---|
| Stage 1 | the workspace holds the launch commit | everything else |
| Stage 2 | the reviewed lists match the source, and the gate passes its own tests | R-06 |
| Stage 3 | the module's dependencies are locked without a new pin | compilation |
| Stage 4 | the source compiles without a warning, and its classes use only reviewed members up to API 24 | test results |
| Stage 5 | 1,709 cases pass on the host JVM, after independent reconciliation of the evidence | device behaviour, speed, heap use, release |
| Stage 6 | the kernel works on the tested devices | every other device |

No stage approves a release. Full P04 stays `PARTIAL` and production release stays `NO-GO` until their own gates close.

## 12. Sources

`GOV-SYNC-001`, `STORAGE_AND_TOOLCHAIN_POLICY.md` sections 3 and 4, `QUAL-DEV-001`, `VERIFICATION_STANDARD.md`, `DEPENDENCY_AND_LICENSE_REGISTER.md`, `math/engine-numeric/audit/README.md`, `P05-B1-RATIFICATION-CLARIFICATIONS.md`, and `docs/reports/CAL-P04-DIRECT-BATCH-10-LOCAL-QUALIFICATION.md`.
