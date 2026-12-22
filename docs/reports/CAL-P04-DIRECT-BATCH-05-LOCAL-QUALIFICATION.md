# CAL-P04-DIRECT-BATCH-05-LOCAL-QUALIFICATION — evidence intake

**Date:** 2026-12-22 Cairo. **Executor:** DeepSeek V4.1 Flash 1214 Free (OpenCode), Director-supplied report. **Intake:** GPT-6.2, focused-test author. **Disposition:** independent reported local qualification PASS for exact tested graph; not source-author self-acceptance, product or release approval.

Director-supplied DeepSeek V4.1 Flash 1214 Free (OpenCode; provider opencode, model deepseek-v4.1-flash-free, no delegation) Batch 05 report: PASS for single guarded offline invocation at `a871edb09ac42fbd79a4426a79edd3c244191e31` / `3f2f06e4e2da834214e587d2e29bd5c9b6f45f04`. Muse Spark independently accepted focused source `3377c6caf73f8a913f869f2ec744a707f1252d18` / `810c7a589b4b2307ce53c1abe5367ead33448e29`. 1036/1036 host-JVM cases, zero failure/error/skip, exact prior 1033 multiset plus three new runner cases (R4 once, R5 once per app variant), 66 fresh XML, 158/158 tasks, 14 in-process Kotlin completions, zero compiler warnings/errors, both lint variants zero errors/fatals and two historical warnings each, 598/598 cached SHA-256 pins, six lockfiles, three required guards. UTC 2026-12-22T19:36:57.5362084Z–19:39:34.7121554Z, measured 157.175947s, exit 0, no retry. Raw log 1184526 B, SHA-256 FFFD6C89680466B4179DA157FCED80F2C01A2AD49D5F9D43AF08219FDB3EFEC9. GPT-6.2 verified private remote ref/tree, focused source tree, four linear commits over tested Batch 04 with 12 changed paths (two tests and ten docs), unchanged remote main, zero Actions runs. Raw local evidence remains executor-reported; intake author did not execute or independently read local raw logs/XML. Received report text SHA-256 dc353d187cc4b40cfbca1d333a88ffbbaacba3b3ce61fb0e49206212a248be4e (24561 bytes). D-45 consumed/expired.

## Identity and preflight

Reported clean canonical D:/Job/calculator fast-forward from e56c21b35ec413b97a326f745cf7ef423fb5773d / a1ba60b21e99baad6a999fdfa4b4b08864fd54b1 to tested publication, 19:36:30.1152001Z–19:36:30.2316463Z, exit 0. Four linear commits: 8f8c27e6, 3377c6ca, 094376a5, a871edb0. Two additive test files (+46/+60, zero deletions); production unchanged. Executor reports 21/21 protected files, 4 legacy files unchanged, 66 paths vs remote main, local main ef224d324b62174a05e760a270fd298725c5cfae / 7556895946c08535f5c1f0d8c774988f019f8ddf unchanged; protected remote main 61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0 / 9732cad41ebc09024fc87b28b205dd4346c8e7fe unchanged. Both preflights passed. Pre-mutation fast-forward wrapper failed on empty-string comparison before invoking merge, then one guarded FF succeeded. Post-run verify.py initially failed due to mistyped pinned index.html hash, reported corrected against preserved baseline CF207967… without weakening or file modification. No Gradle retry. These harness dispositions are reported, not independently inspected.

## Invocation and actual reported outcomes

```text
.\gradlew.bat --offline --no-daemon --no-build-cache --no-configuration-cache --dependency-verification=strict --console=plain --info -I gradle/no-cache-cleanup.init.gradle.kts -I tmp/mission06-observe.init.gradle -Dorg.gradle.caching=false -Dorg.gradle.configuration-cache=false -Djava.io.tmpdir=D:\Job\calculator\tmp\os-tmp -Pkotlin.incremental=false -Pkotlin.compiler.execution.strategy=in-process --rerun-tasks :math:contracts:test :math:parser:test :math:engine-exact:test :core:designsystem:testDebugUnitTest :core:designsystem:testReleaseUnitTest :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintDebug :app:lintRelease
```

| Suite | Cases | XML | Fail/error/skip | Reported aggregate SHA-256 |
|---|---:|---:|---|---|
| contracts | 80 | 5 | 0/0/0 | 788539ab9bade46a25557f651c03bc965377d7149462db533c9d89b60f3e6dc5 |
| parser | 118 | 9 | 0/0/0 | 6618f9f162d7542e7ddc80840fdd439dad140919b5236ceac901e9046a449bc0 |
| exact | 598 | 26 | 0/0/0 | f885556dc5f097efbe1bc8432f64218a2d3584f80e0f7839cc3048fc0b4821ca |
| DS debug | 4 | 1 | 0/0/0 | a2a9e2c7a98738506158d0e8f23f72de59531f9176eb625b02dcd4855ab9d119 |
| DS release | 4 | 1 | 0/0/0 | 411fbba4f6301e849b1396227451c69d5c97dca58cac9479a17e65d29d590492 |
| app debug | 116 | 12 | 0/0/0 | 9c2d743d3bfab703cfe9f9e0ae80c3efc5b866f62dd8937f52541c243a381092 |
| app release | 116 | 12 | 0/0/0 | edf6f39ecf730d91a61f74f885df0e49964e06eb57e8a33775d4ac604a23775e |
| Total | 1036 | 66 | 0/0/0 | |

All 66 XML fresh, filename set identical to Batch 04. R4 BoundExactEngineTest.unusedWideSlotsAloneCanExhaustWorkspaceBeforeEvaluation executed once, pass, 0.009s; class XML 16 cases, 3044 B, SHA f466d42f72fb4cefb01048021b5e929938b06597f8fc2e48f079b5a36e4c3598. R5 ResourceAndThemeContractTest.boundDiagnosticMappingsResolveToApprovedEnglishAndArabicResourceText executed once per app variant, pass, 0.031s each; debug class XML 8 cases/1560 B SHA bbb466b92b03715c48adafc09fbaeb778514232ab0629cd316752a8aa4c233ab; release 8 cases/1562 B SHA 5e0b929d8cd6bedf95124e0a38cdd32c944bc7ca48360239cc75554421b49d91. Prior 1033 testcase multiset plus exactly three runner cases, no lost/renamed/duplicate/skipped baseline. Both lint variants zero error/fatal and two historical warnings OldTargetApi, MissingApplicationIcon, SHA 6d57902b46decf145b129d8e99dc5a24fd948f297d3a4579bf892a91fb9c622e. All three required guard markers, no KAPT/KSP, downloads, packaging/assemble/install/bundle, device or extra execution. 354 dependency components, 598/598 cached pins, six unchanged locks, zero populated processors. JDK17.0.18 Temurin, Gradle8.9, AGP8.7.3, KGP2.1.0, SDK35/build tools35.0.0. Extracted Gradle distribution/.ok only, original archive absent. Prior 34 evidence files unchanged; historical APK 9111682 B SHA 924F3087F31D34F036B1D4EF2121C10296E4E91D7CEC60C8F68DFB267617F654 unchanged, not this candidate. C/D pre-sync free 32234864640/86798786560 B; pre-Gradle 32232296448/86798675968 B; post-run 32225452032/86796152832 B. Reported sole worktree, clean, no concurrent writers, zero Actions, no tracked edits beyond guarded FF.

## Reported local evidence manifest

Directory `tmp/p04-direct-batch-05-qualification/`; 12 files, 1628080 B. Local ignored artifacts not uploaded.

| File | Bytes | SHA-256 |
|---|---:|---|
| executor-identity.json | 266 | F5D4C4FA59AB932CDDFF722425C403E6014BA0A8FD526D774E3A58EEAB678990 |
| guard.ps1 | 2595 | 58C13F645B749312C5BEEC66636ED0E78BCBD290631920D78D8450AC3C7CBD2B |
| preflight.py | 43301 | 4AE2BF364326301C77DD9E831D41363946B697E27FD7DB4370E5121E1ED2A231 |
| baseline-snapshot.json | 193923 | BFC7D2138403B14AAF34B754258FBD20E5B3FE1B878E36D5FA935B2F39D1421B |
| preflight-presync.json | 32797 | 38BA65864232718A6AECAADE56772D7933F9626C28A475AA65C3D0AD15287D0B |
| fast-forward.txt | 1816 | 20D910003DC1A08722CD2104B07E04EE1783FE5096CE87C4E75CBC59A7902330 |
| preflight.json | 33986 | 69C3FCD8212B88761EE5652BDA3B530763A9556578B331019300130BE98A7B8F |
| 01-final-qualification-meta.json | 1490 | C9870736CDBD2FD23230B049A7D4164C3A366662AD5E27DD0B6343CB8143EC18 |
| 01-final-qualification.log | 1184526 | FFFD6C89680466B4179DA157FCED80F2C01A2AD49D5F9D43AF08219FDB3EFEC9 |
| 01-final-qualification-guard-output.txt | 20570 | 566982491860E2EF252617A24F66E998340C5F11815EDE17372023300380813A |
| verify.py | 43352 | 9D877166290494986F4E11F50083D464EC06B0C43D68B2CEF57D179760DD7B47 |
| verification.json | 69458 | E5B1B2CFBDEC18CCBD36CDE04E9B7BB46E5F8EE77863F49ED680F5D783DD38C0 |

## Disposition and next gate

R4 CLOSED in tested host-JVM scope: paired controls isolate unused-slot logical workspace charges, predicted MEMORY at INPUT and evidence exclusion; no heap/RSS guarantee. R5 CLOSED in tested JVM source-resource mapping scope: five DiagnosticCode→MessageKey→R.string→EN/AR XML rows passed both variants; Android locale switching/rendering/TalkBack/accessibility not qualified. R2/R3 current trust disposition independently accepted, not eliminated: closed production engine authority, descriptive origins/records are not authentication; activation must be independently reviewed under §10.2. No production bound route or user-visible Ans/memory/variables yet. Android IO, lifecycle/restart, IME, accessibility, physical device and signed artifact remain NOT RUN. Original Gradle ZIP absent; no archive integrity claim. P04 PARTIAL, release NO-GO.

Next separate Director launch of 06C against §10.2; recover actual production paths, scope and allowlist, implement closed Ans minting/logical intent/frozen snapshot/replay/persistence guards and truthful scope-aware UI, then independently review actual implementation and qualify with separately renewed D-45. No 06D, main promotion or release authorization. No new build performed by intake author.
