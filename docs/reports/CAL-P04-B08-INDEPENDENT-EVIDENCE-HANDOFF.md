# Batch 08 independent evidence handoff

**Review requested.** Reconcile the evidence for the failed Batch 08 run and issue a read-only review verdict. Qualification remains **FAIL**, D-45/B08 **consumed**, P04 **PARTIAL**, and release **NO-GO**. The qualification executor prepared this handoff. Independent reconciliation is **PENDING**. [Published qualification report](CAL-P04-DIRECT-BATCH-08-LOCAL-QUALIFICATION.md).

## Identities to verify

Use the sole workspace `D:\Job\calculator` and private `mohamedelsayedarmy95/SuperPower-Calculator`, branch `engineering/p04-direct-batch-01`. Resume from `D:\Job\calculator\docs\continuity\CALCULATOR_CONTINUE_CHAT.md`.

| Checkpoint | Commit | Tree |
|---|---|---|
| Documentation publication | `30b07a1554d77a1e89f2480f9ebdb68499197c15` | `a5dc695a99d7735c640a4ff0a5de3ade6e50170c` |
| Executed launch | `7d0d2062411e3a2d294bd82ac2ce26b5248c6198` | `5a213426a9705a5923e8039b91f19910eead7f3d` |
| Accepted frozen source | `148322a0138007501df53c7fc3244970615f5eee` | `83e0f2c9947b8e0f15227d20bb554cde5c9c119d` |
| Prospective D-45/B08 renewal | `7a5febad029f6e0c619fda64b2f06b7ba25ebecf` | `785658e3e475f1a6101f2d6974e0d0102a729b0e` |
| Last successful Batch 07 source | `feb62fa73b383e5462dbe9637f454c0147b11c2d` | `6c70b21680e18909c8a88dc2b8f3ec0367506425` |
| Protected remote main | `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0` | `9732cad41ebc09024fc87b28b205dd4346c8e7fe` |

The publication's sole parent is the tested launch. Verify four documentation paths from launch to publication and six documentation paths from frozen source to launch. At handoff preparation both remote refs matched and GitHub reported zero workflows and runs.

## Evidence access and reproducibility

The sealed evidence is under `D:\Job\calculator\tmp\p04-direct-batch-08-qualification`. `EVIDENCE-MANIFEST.json` contains 72 rows and has SHA-256 `2c8d11d2ce771832f2a73249f39fe5e3946f30bc863d89979c0804628389b695`. `01-final-qualification.log` is 582,697 bytes and has SHA-256 `315b87c0db0237746aed4ff899fe7b015743e3abbcf863dfb21e14e45c9ff668`. Raw files are ignored by Git. Review requires read access to these files and the historical baseline. If only the Git publication is available, mark raw-evidence reconciliation **BLOCKED** and identify the inaccessible paths.

From the repository root:

```powershell
python -B tmp/p04-direct-batch-08-qualification/manifest.py --verify
Get-FileHash -Algorithm SHA256 -LiteralPath 'tmp/p04-direct-batch-08-qualification/EVIDENCE-MANIFEST.json','tmp/p04-direct-batch-08-qualification/01-final-qualification.log'
git diff --name-status --no-renames 148322a0138007501df53c7fc3244970615f5eee 7d0d2062411e3a2d294bd82ac2ce26b5248c6198
git diff --name-status --no-renames 7d0d2062411e3a2d294bd82ac2ce26b5248c6198 30b07a1554d77a1e89f2480f9ebdb68499197c15
```

Independently recompute hashes and derive counts from the retained raw reports. Use `fresh-xml/` and `fresh-lint/` instead of the mutable module build directories. Treat the executor's `reconcile.py` as reference material and keep the sealed directory read-only.

| Review item | Primary evidence and expected result |
|---|---|
| Authority and invocation | `DIRECTOR-RENEWAL.md`, `EXECUTION-ORDER.txt`, `AUTHORITY.json`, `LAUNCH-RECORD.json`, `invocation-plan.json`, receipt, invocation metadata/outcome and `GUARD-RETURN.json`. Check renewal blob `76544c7949aded7be2d079e744e7603ce872d584` and the recorded hashes against the [renewal](CAL-P04-B08-SOURCE-ACCEPTANCE-D45-RENEWAL.md) and qualification report. The Director's in-session substitution of Codex GPT-6 family for Sol 6.2 is executor-captured in `AUTHORITY.json`. Seek the original reply from the Director if direct verification is required. Exact runtime model ID was unavailable. One invocation, UTC `00:32:06.8199143Z` through `00:35:20.7956703Z` on 2026-12-24, exit 1. |
| Guards and graph | `PREFLIGHT.json`, `SYNC.txt`, `HARNESS-DIFF.txt` and raw log. Check frozen, launch and published objects and recursive paths, modes and blobs. Verify the three observed guard markers and TEMP/TMP restoration. The graph matched the 205-task Batch 02 inventory. Gradle reported 152 executed actionable tasks and 14 in-process Kotlin compiler completions with zero compiler warning/error emissions. |
| Fresh runner cases | Parse all 42 raw `fresh-xml/**/TEST-*.xml` files and check freshness against the invocation window. Contracts 82, parser 118, exact engine 600, design Debug 4, design Release 4. Total 808 passing with zero failures, errors and skips. Both app variants and their regression tests are **NOT RUN**. |
| Historical multiplicities | Use `tmp/p04-direct-batch-07-placeholder-requalification/fresh-xml/` and its 165-row artifact manifest, SHA-256 `0f92d009ce84b4815aba66126472bbf78aa3abbd44546caf03857bc613df7762`. Compare multisets keyed by module, task/variant, suite, class and testcase name. Of 1,082 prior passing occurrences in 68 reports, 804 recur and 278 have no fresh app result, 139 per variant. The four additions are the two zero-baseline contract cases and two exact-memory engine cases named in `TESTCASE-RECONCILIATION.json`. Preserve the initial Batch 07 failure and historical D-46 authorization deviation. [Batch 07 closure](CAL-P04-B07-D46-FINAL-CLOSURE-REPORT.md). |
| Lint and first failure | Fresh Debug XML, HTML, text and raw log. Three `RestrictedApi` errors in `MainActivity.kt` at `208:18`, `226:22` and `226:39`. Two `MonochromeLauncherIcon` warnings in the v26 launcher definitions and historical `OldTargetApi`. Zero fatal findings. `MissingApplicationIcon` absent in Debug. Final Release lint is **NOT RUN** despite analysis tasks appearing in the log. |
| Preservation | Compare `DEPENDENCIES-BEFORE.json`, `DEPENDENCIES-AFTER.json`, `PROTECTED-BEFORE.json` and `POSTFLIGHT.json`. Six locks and 598 exact pinned paths across 354 components match. One older unpinned Transform API duplicate is disclosed. Verify protected assets, legacy files and the historical APK `app/build/outputs/apk/debug/app-debug.apk`, 9,111,682 bytes, SHA-256 `924f3087f31d34f036b1d4ef2121c10296e4e91d7cec60c8f68dfb267617f654`. Attribute any later local drift to its own checkpoint. |

## Requested reviewer response

Return **ACCEPTED**, **REJECTED**, or **BLOCKED** for evidence reconciliation. Record reviewer identity, exact runtime ID if available, independence and evidence access. List checks performed, discrepancies with paths or lines, and unverified claims. An accepted evidence record still establishes a technical **FAIL**. Hardware key delivery, cold-start focus, accessibility and launcher rendering remain **NOT RUN**.

The [bounded correction draft](CAL-P04-B08-FOCUSED-LINT-CORRECTION-01-DRAFT.md) is for Architecture Authority adjudication and Director approval. This handoff grants no implementation, Gradle, CI, device or publication authority.
