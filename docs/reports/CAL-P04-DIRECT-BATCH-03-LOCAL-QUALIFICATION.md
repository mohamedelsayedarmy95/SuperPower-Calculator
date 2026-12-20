# CAL-P04-DIRECT-BATCH-03-LOCAL-QUALIFICATION — evidence intake

**Date:** 2026-12-20 Cairo. **Executor:** DeepSeek (OpenCode), Director-supplied report. **Intake:** GPT-6.2, source author. **Verdict:** independent reported host-JVM/lint PASS, not device/artifact/main/release acceptance.

DeepSeek (OpenCode), Director-supplied independent report: 983/983 host-JVM cases (68 contracts,112 parser,577 exact,4+4 design-system,109+109 app), 60 fresh XML, 158/158 executed tasks, all 23 new methods in both variants and prior 937-case floor preserved, zero failures/errors/skips, both lint variants zero errors/fatals and two historical warnings, 598/598 SHA-256 pins, all three guards. Exact tested `3a2dd75d79c3915a7b3027f44b6e5d68be2013c3` / `4cde111718b4bd6f753147d1e3ba82347bcc6f26`. GPT-6.2 verified private remote refs/tree, nontruncated 32-path diff against protected main, protected graph/math/design/manifest/legacy/workflows unchanged, zero Actions runs. Local raw XML/logs not accessed by source author. No new APK or device test; D-45 consumed. H02/H03 source PASS by Muse and host regression PASS by DeepSeek. Android IO/lifecycle/restart/IME/accessibility/device remain NOT RUN. No self-acceptance/promotion. [Batch 03 report](../reports/CAL-P04-DIRECT-BATCH-03-LOCAL-QUALIFICATION.md).

## Executor evidence
Clean fast-forward 087f3545ac3cd20250cfe10cbb640cef3cb9b5ca / f7c8bf59b8ca86108ae30eab4bf0e9b0ed2bbb3d to tested candidate; six linear commits. Local main ef224d324b62174a05e760a270fd298725c5cfae, remote main 61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0. Exact Batch 02 guarded invocation unchanged, see [previous report](CAL-P04-DIRECT-BATCH-02-LOCAL-QUALIFICATION.md). Start 18:53:25.1940474Z, exit 0 18:55:58.6546171Z, 2m33s, 14 in-process Kotlin completions. No downloads/compiler warnings/errors or packaging. Initial guard null Trim error before mutation corrected in ignored harness; subsequent preflight/sync PASS.

| Task | Cases | Fail/error/skip | XML | Reported SHA-256 aggregate |
|---|---:|---|---:|---|
| contracts | 68 | 0/0/0 | 4 | 7312b3a8eabecf79cb03f5dd19c444427a6c5c3be5994fac06985486d9b6954e |
| parser | 112 | 0/0/0 | 8 | 3620e4e7516cc908c834a62073219c5550ac0a3e494bab1759ec32f1817c66f7 |
| exact | 577 | 0/0/0 | 24 | af4543be1e52d67bfee8fa570e007e9c3e3ca3a757cd793a1423b0460f9e568c |
| DS debug | 4 | 0/0/0 | 1 | 9f5269e47630fc8bf9f912ad5b92371291fccddf33db1c85c3ba296fb8329341 |
| DS release | 4 | 0/0/0 | 1 | 01672e8779f4226d2125ddccc7621fd75e8e4eeee474810572a874297b1fa0af |
| app debug | 109 | 0/0/0 | 11 | 1ddd4e44e24606d2ac82a6553c5d8d798e3eb35f975558fd0c32dc70906c840a |
| app release | 109 | 0/0/0 | 11 | a329766516692665623d00329c055ed0a81fa73e4b03d9fa3275c42b4b379f0e |
| **Total** | **983** | **0/0/0** | **60** | |

19 HistoryPersistenceControllerTest methods +4 HistoryStoreTest added, both variants; per-file counts unchanged elsewhere. Both lint XML SHA-256 6d57902b46decf145b129d8e99dc5a24fd948f297d3a4579bf892a91fb9c622e; only OldTargetApi and MissingApplicationIcon. 354 components, six pinned locks, zero populated processor configs, no KAPT/KSP, no global init/property/env injection, legacy unchanged, prior evidence unchanged. JDK17.0.18, Gradle8.9, AGP8.7.3, KGP2.1.0, SDK35. Log `tmp/p04-direct-batch-03-qualification/01-final-qualification.log` 1,182,874 B SHA-256 1D49807B1A91CFAAC2B2A4272EC6174FF4ED06C15AB1E3D87479558DA2FBF2D5. Meta C07A605E…, preflight-presync 03971D66…, preflight 78261646…, verification 616C6D6C… (prefixes only). Pre-sync C 9,599,954,944 / D 91,880,472,576 B; pre-build C 9,599,827,968 / D 91,880,112,128 B; post-run C 9,601,216,512 / D 91,874,975,744 B. Historical APK unchanged 9,111,682 B SHA-256 924F3087F31D34F036B1D4EF2121C10296E4E91D7CEC60C8F68DFB267617F654, not candidate artifact.

## Next gate

Proceed with separately scoped structured exact operand contract design/review, not unapproved kernel/grammar/API mutation. Preserve original engine authority, verifier independence, provenance, budgets, cancellation and untrusted history boundary. Carry real Handler/AtomicFile/restart/lifecycle/accessibility/IME and device evidence. P04 PARTIAL, release NO-GO. No new build authority or promotion.
