# CAL-P04-DIRECT-BATCH-04-LOCAL-QUALIFICATION — evidence intake

**Date:** 2026-12-22 Cairo. **Executor:** DeepSeek V4.1 Flash 1214 Free (OpenCode; provider opencode; model ID deepseek-v4.1-flash-free), Director-supplied report. **Intake:** GPT-6.2, 06B source author. **Disposition:** independent reported host-JVM/compilation/lint PASS for exact tested candidate, not independent self-acceptance, device/artifact/promotion/release approval.

Director-supplied DeepSeek V4.1 Flash 1214 Free (OpenCode, provider opencode, model ID deepseek-v4.1-flash-free) report: single authorized guarded offline Batch 04 invocation PASS at `e56c21b35ec413b97a326f745cf7ef423fb5773d` / `a1ba60b21e99baad6a999fdfa4b4b08864fd54b1`, with Muse Spark source-accepted `034088caf5be7ba05cb037bc383f5830380119d8` / `dd4d7f6732deabbae6c0071ac2726efa599bcd98`. Actual 1033/1033 host-JVM cases (80 contracts,118 parser,597 exact,4+4 design-system,115+115 app), zero failures/errors/skips, 66 fresh XML, 44 new methods/50 additional runner cases, exact prior 983 testcase multiset preserved, 158/158 tasks, 14 in-process Kotlin compiler completions, zero compiler warnings/errors, both lint variants zero errors/fatals and two historical warnings each, 598/598 cached artifact SHA-256 pins, all three guards, no downloads or APK. Started 2026-12-22T17:31:21.4959949Z, exit 0 at 17:34:23.6639697Z, reported 3m1s. Log SHA-256 6FDDFF13AA7C5B9771B009A6F6E81A300BC5113C13780B3FAF56914DFB0E8915. GPT-6.2 verified private remote ref/tree, accepted source tree, nine docs-only paths from source to tested publication, nontruncated full recursive trees, 62-path diff vs unchanged main, protected build/dependency/manifest/legacy/workflow paths unchanged and zero Actions runs. Local raw evidence not independently accessed by intake author. D-45 consumed; no subsequent build authorized.

## Identity and preflight

Executor reports canonical D:/Job/calculator, engineering/p04-direct-batch-01, clean guarded fast-forward from 3a2dd75d79c3915a7b3027f44b6e5d68be2013c3 / 4cde111718b4bd6f753147d1e3ba82347bcc6f26 to tested publication, exit 0, 17:30:49.1104037Z–17:30:49.4387251Z. Eight linear commits; 38-path local delta; exact 25-path source delta (19 modified,6 added,0 deleted); source-to-publication nine docs-only paths; 62 paths vs main, no deletions reported. Local main ef224d324b62174a05e760a270fd298725c5cfae / 7556895946c08535f5c1f0d8c774988f019f8ddf; remote main 61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0 / 9732cad41ebc09024fc87b28b205dd4346c8e7fe unchanged. Executor reports Actions disabled, zero workflows/runs; intake separately verified zero runs and no workflow paths, not account-wide settings. Harness-only corrections before invocation: local main tree check, prior XML count 60, removal of overstrict original Gradle ZIP presence requirement (historically absent, .ok present), chronological git log --reverse. Both final preflights passed. These are reported harness changes, not a new archive-integrity claim or source modification.

## Invocation

```text
.\gradlew.bat --offline --no-daemon --no-build-cache --no-configuration-cache --dependency-verification=strict --console=plain --info -I gradle/no-cache-cleanup.init.gradle.kts -I tmp/mission06-observe.init.gradle -Dorg.gradle.caching=false -Dorg.gradle.configuration-cache=false -Djava.io.tmpdir=D:\Job\calculator\tmp\os-tmp -Pkotlin.incremental=false -Pkotlin.compiler.execution.strategy=in-process --rerun-tasks :math:contracts:test :math:parser:test :math:engine-exact:test :core:designsystem:testDebugUnitTest :core:designsystem:testReleaseUnitTest :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintDebug :app:lintRelease
```

Single execution, no retry, 158/158 tasks, no daemon compiler strategy, no compiler warnings/errors, no downloads/processors/assemble/package/install/bundle tasks. All three guards reported present.

| Suite | Cases | Fail/error/skip | XML | Reported aggregate SHA-256 |
|---|---:|---|---:|---|
| contracts | 80 | 0/0/0 | 5 | f9be9542cfb28d41fbf19e4277b96cf3dcc4399010610c8e3408973c0e278716 |
| parser | 118 | 0/0/0 | 9 | ab828daa3664353eade32faf41b5951622b20dcda3ddcee3026b106c53a661a0 |
| exact | 597 | 0/0/0 | 26 | 5294d3adb0d0097bae3da3782e791858336fe67b747802cdbb560ead0baa7027 |
| DS debug | 4 | 0/0/0 | 1 | 9b5586ca6b9402cfdb59189661932d92baa8f539e86a34c215fb3007867cd6fb |
| DS release | 4 | 0/0/0 | 1 | d5bbf8c2b7b148192e53bac1a375d6cbecbab404dd30ea78d5b87b243e7b8bd0 |
| app debug | 115 | 0/0/0 | 12 | 96c1e5f5932355b08705382d65970166071b73ab12273db438f44ced4772ad51 |
| app release | 115 | 0/0/0 | 12 | ae692a69f4c44f1ddf7c3504f68d9d57d0d3ba213b30247bbcfa7811e5a1329d |
| **Total** | **1033** | **0/0/0** | **66** | 184,550 XML bytes |

All new methods matched by exact FQCN/method: 12 BoundContractTest, 6 BoundParserTest, 15 BoundExactEngineTest, 5 BoundSourceCorrespondenceTest, 6 BoundEngineAdapterTest per app variant (44 distinct,50 runner cases). Fresh test-case multiset equals prior 983 plus 50, including parameterized multiplicity; 60 prior XML preserved in baseline snapshot. All 66 fresh XML mtime >= invocation start reported. Both lint variants 0 errors/fatals, two historic warnings OldTargetApi/MissingApplicationIcon, SHA-256 6d57902b46decf145b129d8e99dc5a24fd948f297d3a4579bf892a91fb9c622e.

## Local evidence and safeguards (executor-reported)

354 dependency components, 598/598 cached pins, zero missing/mismatch, one duplicate cache key noted, six pinned lockfiles, 0 populated processor configs, annotationProcessors.json empty objects. 21 protected build/dependency/guard/wrapper/lock files unchanged, no global init/property/env injection. Existing JDK17.0.18 Temurin, Gradle8.9 .ok marker, AGP8.7.3, KGP2.1.0, SDK android-35/build tools35.0.0. Prior evidence Batch01 (7), Batch02 (7), Batch03 (8) file trees unchanged. Historical APK unchanged 9,111,682 B SHA-256 924F3087F31D34F036B1D4EF2121C10296E4E91D7CEC60C8F68DFB267617F654, not candidate artifact. One worktree, clean status, no stashes, Git locks or concurrent matching processes; legacy bytes preserved. Pre-sync C 32,845,983,744/D 86,802,931,712 B; pre-build C 32,844,996,608/D 86,802,714,624 B; post-run C 32,840,011,776/D 86,796,541,952 B. Build delta C −4,984,832 B/D −6,172,672 B.

Evidence directory: `tmp/p04-direct-batch-04-qualification/` (ignored, remains local). Reported identities:

| File | Bytes | SHA-256 |
|---|---:|---|
| 01-final-qualification.log | 1186922 | 6fddff13aa7c5b9771b009a6f6e81a300bc5113c13780b3faf56914dfb0e8915 |
| 01-final-qualification-meta.json | 1490 | e078b38277f20dd840de818ae0851b9cbb46a8110e49e8bc14189eed92c4c804 |
| preflight-presync.json | 27391 | 621f0e910f292a35e44c0e1af78df84cf4a8070686d730a0a5c53cb3d6675f0a |
| preflight.json | 34164 | d1b06ae534851a7e43b9fa7c39df52c1b569bf0b596b6321e095587bdba4fb5e |
| baseline-snapshot.json | 183132 | 42cf8931aa57d9bf747c3e51d514f8c051ecad7a3a471f4648a9002d25ed859a |
| verification.json | 67195 | 0115c9a774aab1e37200a87d4891f2ad1624de17b20b806c19077f61739cea03 |
| fast-forward.txt | 4452 | fd8504b5d5a9202e7f86ea1e94798b8b409ecb6bd90a5e5cae4bbc9bcb151d60 |
| 01-final-qualification-guard-output.txt | 10286 | 3143a62c066aa64c21912ed4695153926b6cca8ecb0283ee957ef376ba0e463f |
| executor-identity.json | 266 | 61ef28b73e94e4b51679e48d87651ebfc95530435ae4f8b2b1d7234b67a378df |
| guard.ps1 | 2595 | b583f5c669fb57ff1087355d3e7bd24088fddf14102ff29f0853ddf5fe1ab8a2 |
| preflight.py | 34163 | 6c7f217c7b56656d81d7fc7ef0138ecaaada8cc94b02acc4a324de7ac42c6f8c |
| verify.py | 30221 | 83770e3e9b08f5f1498ace01d1ec57e5c8f0d63fb155f95c5df9e00568ebee86 |

## Residuals and next action

R1: actual compilation and all 44 new test methods established for this tested graph/identity; no claim beyond it. R2: adapter's premise occurrence validation is not a second independent arithmetic proof; non-premise checked authority rests with trusted engine, and production bound-route trust boundary requires focused review before activation. R3: descriptive/forgeable public origin/record metadata remains non-authenticating; no untrusted history authority. R4: existing unused-wide-slot test's 400-unit limit can fail before unused slot charge, so specific isolation is unproved. R5: adapter test covers MessageKeys, not literal EN/AR text; source strings were independently diff-reviewed, not runtime localization-qualified. R4/R5 remain open test debt. Android IO/lifecycle/restart/IME/accessibility/physical-device evidence NOT RUN; no APK, bound production dispatch, Ans, memory or variables yet. Next separately authorized focused 06B evidence-strengthening/trust-boundary increment, not a fresh full-engine audit: isolate unused-slot workspace charge using paired same-expression controls and add deterministic localized-resource evidence, inspect the real production authority path against approved §10.2 contract without expanding engine trust, preserve all 1033 cases and require review plus separately authorized qualification of actual changes. No 06C activation until applicable closure gates; 06D remains separate.

No source/test/tracked documentation modification by local executor. Intake author publishes docs only; D-45 consumed; no new qualification, APK, device, CI, spending, 06C/06D implementation or main promotion. P04 PARTIAL, release NO-GO.
