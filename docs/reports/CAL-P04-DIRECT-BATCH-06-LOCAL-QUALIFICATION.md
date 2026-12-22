# CAL-P04-DIRECT-BATCH-06-LOCAL-QUALIFICATION — evidence intake

**Date:** 2026-12-22 Cairo. **Executor:** DeepSeek V4.1 Flash 1214 Free (Director-supplied report). **Intake:** GPT-6.2, source author. **Disposition:** reported host-JVM PASS, compile/lint zero errors; new warnings open. No self-acceptance or release.

Director-supplied DeepSeek V4.1 Flash 1214 Free (opencode/deepseek-v4.1-flash-free, no delegation) reports Batch 06 single guarded offline host-JVM/lint invocation exit 0 at `f73d7777b4f12532fd2b1086ad6d1a9069228dd6` / `0043bb8519bb8f6e2fbbdec55870301f64ea3088`. 1076/1076 tests, zero failures/errors/skips, 68 fresh XML, exact prior 1036 multiset plus 40 runner cases (19 AnsSessionTest methods and one additive ResultPresentationTest method in both variants), 158/158 tasks, 14 in-process Kotlin compiler completions, BUILD SUCCESSFUL in 2m59s, three guards, 598/598 cached SHA-256 pins, six locks, no downloads or APK. Two new compiler warning emissions (one underlying CapturedAns copy visibility issue); both lint variants zero errors/fatals and four warnings (two historical, two new). D-45 consumed/expired, no retry. GPT-6.2 independently verified remote ref/tree, private visibility, unchanged main and zero Actions runs; nontruncated recursive blob/mode comparisons confirm 12 app paths versus Batch 05, nine docs-only paths from frozen source `75d9afc44d07327cbfc0c22c41d80ad8151e7e75` / `74b82d8b13768d7e33854fa0dcbb32528435ff12` to tested publication, no file deletions. Local raw artifacts not independently accessed.

## Preflight and execution

Executor reports nine authorized identities verified, linear fast-forward, clean worktree, protected local/remote main unchanged, 74 paths versus main, Actions disabled/0 workflows/runs, 21 protected files and four legacy files unchanged, 354 components/598 artifacts all matched, six locks, no KAPT/KSP declarations/locks/outputs, prior Batch01–05 evidence unchanged. Baseline 1036 cases/66 XML bound to Batch 05. GPT-6.2 separately verified remote main 61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0, remote branch/tree/private/zero runs and no workflow paths. Local state and disabled setting executor-reported. Single authorized nine-task guarded invocation through guard.ps1, offline/no-daemon/no-cache/strict verification/in-process flags; exact raw command and UTC timestamps not provided. Exit 0, 2m59s BUILD SUCCESSFUL, 158/158 tasks, 14 compiler completions. Three required guards and matching guard hashes reported. No retry.

| Suite | Cases | XML |
|---|---:|---:|
| contracts | 80 | 5 |
| parser | 118 | 9 |
| exact | 598 | 26 |
| DS debug | 4 | 1 |
| DS release | 4 | 1 |
| app debug | 136 | 13 |
| app release | 136 | 13 |
| Total | 1076 | 68 |

All passed, zero failures/errors/skips as reported. Exact 1036 baseline retained; 19 AnsSessionTest methods and ResultPresentationTest.speechNamesOnlyTheExactStandaloneAnsTokenWithoutRewritingInvalidNames each executed in both variants. Two new compiler emissions at CalculationSession.kt:137:24. Both lint variants 0 errors/fatals, four warnings each (OldTargetApi, MissingApplicationIcon, PluralsCandidate, UnusedResources). Identical reported lint SHA-256 15D1358AB07104FA2FB601E881C892DA744642AE08A48C11F498CE4B16E06A87.

## Reported evidence

Local ignored directory tmp/p04-direct-batch-06-qualification/. Preflight, baseline snapshot, guard script/output, invocation metadata/log, executor identity, FF record and verification script/result retained, full manifest not supplied.

| File | Bytes if supplied | SHA-256 |
|---|---:|---|
| 01-final-qualification.log | 1190112 | 3FECEEA2B286D65FC943CE72F35477E8C49D4671324B7F14DA31881919339384 |
| verification.json | not supplied | 5A5A6753FEC03EF51E15A7A1967DDC466D47EA2B10A3BDED0D6094FCBE2074D3 |
| 01-final-qualification-guard-output.txt | not supplied | 157A0198F820CF5ADC308346F1D86584353C1CBA8A35FF1BC3F98EEA93004ED8 |
| baseline-snapshot.json | not supplied | 3DBE0B96542BC9C2316CE8F4BB8370EED7000C4C9B8D2EA494912B6A2FDCF285 |

Historical APK unchanged 9111682 B SHA-256 924F3087F31D34F036B1D4EF2121C10296E4E91D7CEC60C8F68DFB267617F654, not candidate artifact. C free 59717001216→60031516672 B (+314515456); D free 86231130112→86158651392 B (−72478720). Observed difference only. Final clean workspace reported, no tracked edits beyond FF, no commit/push/PR/merge/CI/device/emulator/dependency/download/retry.

## Warning disposition

Open focused warning findings: W01 CAL-P04-06C — CalculationSession.kt:137:24 CapturedAns internal constructor exposes generated copy(), two compiler emissions; unintended construction surface and Kotlin compatibility risk, not proven production authority bypass. Inspect actual callers, enforce compatible constructor/copy visibility or explicit immutable value semantics without weakening equality/authority. W02 — PluralsCandidate at EN strings.xml:244 (AR:260), check_details_scope_bound count-bearing fixed string; correct with appropriate EN/AR plural resources and pluralStringResource, preserve scope/count and test parity/format. W03 — UnusedResources at EN strings.xml:192 (AR:208), calc_history_recall replaced by calc_history_replay in two screen call sites; reconcile after full reference check, no dummy use/suppression, no deletion without required authorization. Existing OldTargetApi and MissingApplicationIcon remain historical. Owner GPT-6.2; propose bounded correction before dependent 06D, separately authorized, focused independent review and renewed D-45 qualification; no source changes in intake.

Relevant source definitions/call sites independently checked by intake author. No fixes or further execution.

## Residuals and next gate

Muse Spark's original ACCEPTED WITH CONDITIONS remains historical; Director clarification satisfied, Batch 06 reported execution success but warning regression remains open. R2/R3 and direct coverage residuals (listener reentrancy, synchronous dispatcher, first check-recovery mint, malformed disposition construction) retained. No Android runtime locale/layout/TalkBack/IME/IO/restart/memory/device, signed artifact or release claim. P04 PARTIAL, release NO-GO. Exact UTC invocation timestamps, per-suite XML hashes, complete artifact manifest and per-method matrix not supplied in report; intake limitation, not fabricated evidence.
