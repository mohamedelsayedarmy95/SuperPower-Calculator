# P05-B1 LOCAL QUALIFICATION PROTOCOL

**Document ID:** QUAL-P05-B1-001

**Mission of origin:** CAL-P05-B1-SOVEREIGN-AUTONOMOUS-CLOSURE-02; revised by CAL-P05-B1-SOVEREIGN-PRODUCTION-GUARD-CLOSURE-08

**Status:** BLOCKED FOR REAL LAUNCH. PG-08 author host qualification and the source gate passed. `CAL-P05-B1-SOVEREIGN-CONTROLLED-ACTIVATION-PREPARATION-10` hardened the harness afterwards; [its report](../reports/CAL-P05-B1-SOVEREIGN-CONTROLLED-ACTIVATION-PREPARATION-10.md) is not yet independently accepted. Focused independent acceptance, approved production activation, Director trust-anchor provisioning, extracted distribution disposition, renewed CVE decision and exact stage orders remain pending. [PG-08 closure evidence](../reports/CAL-P05-B1-SOVEREIGN-PRODUCTION-GUARD-CLOSURE-08.md).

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
| Source candidate | commit `4e5fc5fb26d66abc0c61f0b4ef7972be374a616b`, tree `bd5b279955166e389bc1cd0d86016d194085801b` |
| `math/engine-numeric/src` | tree `5fe82cb34e9dc41bee1e4c8e8f57638944e1d960` |
| `math/engine-numeric/audit` | tree `e76a750c00d0836a36be9c93b91ddbec174d77c5` |
| `gradle/qualification` | tree `7e7b8297e1a726d06f32479b9f0416380f44901e` |
| `math/engine-numeric/build.gradle.kts` | blob `dea9c5d007dd40348c91ccab234f9e51114eb875` |
| Last qualified baseline | Batch 10, launch `42000402e0b4109bf2c0f151a94e1407731deeb3`, tree `b0710f16b080aff9898d60faaefa3271677a02d8` |
| Protected `main` | `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0`, tree `9732cad41ebc09024fc87b28b205dd4346c8e7fe` |
| Local checkout on 2026-12-25 | `7f991f7331e00ba6c7cfbfb7e9eb45a3aca4be12`, clean at Sol's inspection; current local status/ancestry must be rechecked |

The source-candidate rows bind the tested PG-08 infrastructure. CAP-10 changed two of those trees; a launch binding must use these, after independent acceptance:

| CAP-10 item | Value |
|---|---|
| `math/engine-numeric/src` (unchanged) | tree `5fe82cb34e9dc41bee1e4c8e8f57638944e1d960` |
| `math/engine-numeric/audit` | tree `7f46a3b200ee47977b76bb52c430fb042152e2d7` |
| `gradle/qualification` | tree `ebbebfb1a3d1a3d900b9a5c9fdfcf52b610474e5` |
| `math/engine-numeric/build.gradle.kts` (unchanged) | blob `dea9c5d007dd40348c91ccab234f9e51114eb875` |

Non-author review of the PG-08 and CAP-10 deltas is pending. Any activation change requires a new reviewed candidate and launch binding. Once activation is reviewed, further changes beyond documentation or the separately authorized seventh lockfile require a new binding. The **launch commit** is the exact commit that the Director's order names. Compared with the source candidate it may change only files under `docs/` and, from stage 4 on, add `math/engine-numeric/gradle.lockfile`. Any other difference is a different candidate, and this protocol must be bound to it again before use.

## 3. Conditions before stage 1

1. A non-author has accepted the focused PG-08 delta and reconciled its host evidence. Review and bind a subsequent activation candidate after the Director provisions the trust anchor and dispositions.
2. A Director's order names the stages, the executor and the launch commit. One order may cover several stages, and each stage can be used once. `D-45/B10` is consumed and covers nothing here.
3. The Director has renewed the disposition of the build-tool advisories, `CVE-2026-53914` first, and has decided on the 14 advisories of the Gradle 8.9 distribution in the register's CAP-10 section, for exactly these Gradle runs. If 8.9 is kept, no other user and no untrusted process may be active on the machine during a stage. The dependency register requires this before any mission starts Gradle.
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

## 5. Qualification guard

The future production entry is `gradle/qualification/p05-b1-guard.ps1` with the exact stage as its only production input. In this candidate the worker remains inactive and the Director certificate pin is unset. The separate substitute mode uses a fixed inert process and isolated mock receipts. Its authority cannot enter production.

| Harness file | SHA-256 |
|---|---|
| `gradle/qualification/p05-b1-guard.ps1` | `94402d48ab675520aa4ff8e48f4697c1cde61f096e68844b5feb300c5df78627` |
| `gradle/qualification/p05-b1-observer.init.gradle` | `b026956668f5246561ef6ba65dc0c36ca651050ff9482f138259c02383914c45` |
| `gradle/qualification/p05-b1-verify-director.ps1` | `bf21ead1251349cfa8aa3d5bb4fc49eca58804dc8dcc48e4e228992fd822ab87` |
| `gradle/qualification/p05-b1-director-sign.ps1` | `98798505e7cc3763bc274855b85543ea43d2961f5bc80d2f0ee4e2bd1af5409b` |
| `gradle/qualification/p05-b1-task-graphs.json` | `9438fa800c7d21c290f3474a189c1a38987bce696860bc794dcd8ccba8c383d5` |
| `math/engine-numeric/audit/qualification_guard.py` | `ab93deccaedd422309cdfa844327f013a78bf9df6423967e6d6ac5ec486c6758` |
| `math/engine-numeric/audit/production_qualification.py` | `a0c50548daea725ed5e95b93f2a202b8c841e58cf8e2c0fbdd6fc7ae3ff141da` |
| `math/engine-numeric/audit/qualification_capture.py` | `28a9c57218520f8b09c0b769aa8fcd1697e61756ae1542288a29b6ad1e0028d0` |
| `math/engine-numeric/audit/qualification_plan.py` | `824a0b1309f99e66a43041f36c77626ffeba19d60289fe183e2a13deefcb7cdd` |
| `math/engine-numeric/audit/stage_transition.py` | `fed028eb43e4099884f54b52561744141bf7f8f4382af71eed5e64b809a34772` |
| `math/engine-numeric/audit/control_package.py` | `3ea8f8f480edeeaf8123cf974b4c697586dbbbdefb4aeb0407de335b36ee982d` |
| `gradle/no-cache-cleanup.init.gradle.kts` | `fc99acf4d8dd245c225671c8ee947ec6f67a9c0d1fa785606048c5fd96c39fa5` |

The adapter preserves `qualification_plan.py`'s exact Gradle argument vector. It prepares the installed Gradle 8.9 launcher and instrumentation-agent arguments with the absolute approved Temurin `java.exe`. No shell or wrapper bootstrap supplies arguments. The wrapper scripts, JAR and properties remain bound. The extracted inventory is signed through the preflight and order. Its matching local fingerprint and the wrapper's ZIP pin do not establish vendor provenance while the original ZIP is absent.

Every future Gradle log must contain the three controls below. A reported download, nonzero exit or missing control fails the stage.

```text
SuperPower: shared-cache cleanup disabled for this invocation
B1: offline=true buildCache=false configurationCacheRequested=false
B1: exact approved task graph; no KAPT/KSP
```

## 5A. Director, preflight and one use

The Director must confirm a dedicated RSA certificate pin through an independently authenticated channel. Non-author review of the activation change pins its exact DER SHA-256. A detached CMS order in `director.json` and `director.p7s` is verified with Windows .NET. The order must be the exact canonical bytes (sorted keys, no white space, no duplicate key, no byte-order mark); the signature is checked over those bytes before they are parsed. The envelope must be a single definite-length DER element of type data, detached, with one signer, one embedded certificate, no unsigned attribute and no counter-signature. Its sole signer must use the pinned certificate, SHA-256 and an RSA key of at least 3072 bits. The validity window is at most 24 hours. Provisioning, custody, signing and revocation are in [the trust procedure](P05-B1-DIRECTOR-TRUST-PROCEDURE.md). The local trust store and caller options do not supply the Director pin. Authorize one mission, stage, account and Windows SID, launch commit/tree, validity window, receipt and unique order ID. Bind the exact canonical plan, preflight, executable argv/environment and guard/observer/cleanup/wrapper/distribution identities to the signed bytes. The two decision records must explicitly cover the extracted Gradle 8.9 inventory, the bounded CVE-2026-53914 offline scope and the Gradle 8.9 distribution advisories. The order itself names only CVE-2026-53914, so the risk decision record it cites must list the others. Nothing in this document supplies a signed order or a risk acceptance.

Each fresh stage folder starts with exactly `plan.json`, `preflight.json`, `director.json` and `director.p7s`. The plan is the strict schema in `qualification_plan.py` in sorted-key compact ASCII JSON. The signed plan digest binds those raw bytes. Preflight schema 1 binds status, workspace, stage, launch commit/tree, `inputSha256`, `executables`, `artifactInputs`, `gitConfigSha256`, `cachedPinsSha256` and `excludedCachedAlternates`. The latter records the known inert unpinned transform-api alternate separately. It does not authorize its selection. Strict dependency verification remains required. The authenticated environment hash covers the approved child environment before adding the plan path and its digest derived from the verified order. This avoids a cyclic plan hash.

Before consuming an order, verify canonical reparse-free paths, the approved Git configuration, clean state, actual tracked and relevant local inputs, both init scripts and no implicit scripts, installed dependencies, native executable paths and options, source/SDK files, disk headroom and no competing build, Git or IDE processes. The observer repeats the effective-init, offline/cache, digest and STRICT checks where the lifecycle allows, then checks the exact task set before actions. The observer's host policy tests do not exercise actual Gradle initialization. Initialization can run implicit scripts before its callbacks, so the pre-launch checks remain mandatory.

Hold the cooperative writer lock through capture. Recheck signed bytes and live inputs before spawning. Persist the exclusive stage receipt before process creation. An existing receipt consumes that stage and the same authorization ID cannot be replayed across stages. Keep separate raw stdout/stderr, exit status, timestamps, partial evidence and a sealed inventory. Never remove a failed receipt or retry under the same order. Only a separately reviewed authorized operator may prepare a new stage. Cooperative locks and path/hash checks do not defeat a hostile privileged process with equivalent local write access.

Stages 4 and 5 each require the production output directory to be absent at launch. Preserve Stage 4 evidence and authorize any necessary preparation of a fresh Stage 5 output location separately. The adapter verifies fresh file timestamps and class/module completeness, writes `output-capture.json` in the existing API24 schema, and writes `output-measurements.json` with sizes, timestamps, per-file digests and the stderr digest. The `compileLogSha256` identifies the raw stdout file. No Stage 4 capture may be reused for Stage 5.

Actual production launch and Gradle observer lifecycle are **NOT RUN**.

## 5B. Preparing an unsigned control package

After activation review, run from the canonical workspace with the same interpreter and account that will launch:

```powershell
C:\Python315\python.exe -I -S -B math\engine-numeric\audit\control_package.py 3 <RISK-DECISION-ID> <DISTRIBUTION-DECISION-ID> 8
```

Replace both placeholders with the Director's real decision identifiers; the tool rejects the placeholders. The last argument is the validity in whole hours (1 to 24). It measures the host, writes `plan.json`, `preflight.json` and an unsigned `director.json` into a new `tmp/p05-b1-qualification/stage-N` folder, and prints an approval summary that is also saved beside that folder. It never overwrites a stage folder, signs, activates or launches. Any change to the workspace or host after preparation invalidates the package at launch.

The task graphs in `gradle/qualification/p05-b1-task-graphs.json` are **predicted, not observed**: stage 3 has 1 task, stage 4 has 16 and stage 5 has 216. The observer stops the build before any task runs when the real graph differs, and that order is then spent. The Director may instead authorize one `--dry-run` discovery per stage after stage 3.

## 5C. Freshness, clocks and timestamps

Output capture requires the creation and modification times of every class file to lie between the spawn start and the child exit, measured by the wall clock. The launcher also measures the same interval with a monotonic clock and refuses capture if the two differ by more than one second.

Observed on this host's NTFS volume on 2026-12-25: 490 of 500 newly written files carried a timestamp earlier than a clock reading taken just before the write (range -0.66 ms to +0.48 ms), because the file system and `time.time_ns()` read different clocks. The window is not widened. A file written within a millisecond of the spawn could therefore be rejected as stale; that fails closed and is very unlikely for compiler output. NTFS name tunneling was not observed in the same test.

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
- A fast-forward is not guaranteed to preserve every ignored path by default. The explicit --no-overwrite-ignore guard is mandatory, as is collision inspection. Verify settings.gradle.kts against the actual pre-sync HEAD blob before merging and the accepted launch blob afterwards; do not require the post-B1 settings identity before synchronization. DG-06 demonstrated ignored, untracked and both file/directory collision refusals in an isolated fixture. Repeat the preflight against the actual incoming paths before authorizing a canonical fast-forward.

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

**Pass:** both commands exit with 0. The first log reports `Ran 157 tests` and `OK`, with nothing skipped. The second log is exactly:

```text
SOURCE_GATE_PASS: 19 files; 161 rows; 1695 reviewed uses; 82 platform members
API_LEVELS_PASS: 923f7e6367759e127679b6b5a4156ee801100e3cc07dc1d99cb811e791e45435
COMPILED_GATE_NOT_RUN; source names alone do not establish API 24 compatibility
```

The CAP-10 author ran these host checks in the existing isolated worktree. Run the authorized pinned Groovy observer policy suite separately and reconcile its 16 cases. Run the Python suite from Windows PowerShell; an MSYS shell is not the launch environment. Independent reconciliation and verification of the eventual canonical launch identity are pending. Manual exact per-use classification still requires non-author review; this does not prove generated references or Android compatibility. The recorded SDK XML digest must be rechecked against the approved local input.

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

### Between stage 4 and stage 5

Stage 5 refuses to start while `math\engine-numeric\build\classes` exists. After the stage 4 evidence is complete and its status is `CAPTURED`, and under an authorization that names this step:

```powershell
C:\Python315\python.exe -I -S -B math\engine-numeric\audit\stage_transition.py
```

It requires the main class files to equal the stage 4 capture, moves the whole class tree on the same volume to `tmp\p05-b1-qualification\stage-4-classes-archive`, re-hashes it and writes `stage-4-classes-archive.json`. It deletes and overwrites nothing and stops if the archive name already exists. It has **not** been run on real output.

### Stage 5: full run

One Gradle run with these arguments. They are those of Batch 10 plus the new test task.

```text
-Pkotlin.compiler.execution.strategy=in-process --rerun-tasks --continue :math:contracts:test :math:parser:test :math:engine-exact:test :math:engine-numeric:test :core:designsystem:testDebugUnitTest :core:designsystem:testReleaseUnitTest :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintDebug :app:lintRelease
```

Use the reviewed PG-08 adapter and distinct Stage 5 authority, receipt, logs and capture. Reconcile the following targets against the historical Batch 10 baseline:

| Value | Batch 10 | This run |
|---|---|---|
| Launch commit and frozen source | Batch 10 identities | exact Director-authorized Stage 5 launch and independently accepted activation candidate from section 2 |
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

These Git blobs are bound to the launch candidate. Stage 1 compares settings against the actual pre-sync HEAD before checking the accepted launch blob. The other stages preserve the bound inputs.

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
