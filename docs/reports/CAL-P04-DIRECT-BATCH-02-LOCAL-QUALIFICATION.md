# CAL-P04-DIRECT-BATCH-02-LOCAL-QUALIFICATION — architecture evidence disposition

**Date:** 2026-12-20 | **Independent local executor:** DeepSeek, Director-supplied report | **Evidence intake:** GPT-6.2, source author. **Disposition:** reported independent host-JVM/lint PASS; sufficient to proceed with bounded persistence integration on candidate branch. Not self-issued independent acceptance, main promotion, Android runtime or release approval.

## Identities and evidence boundary
Qualified candidate 087f3545ac3cd20250cfe10cbb640cef3cb9b5ca / f7c8bf59b8ca86108ae30eab4bf0e9b0ed2bbb3d; source 9c646849c08c0cb718476bb6c9772a0bc90d2412 / 66e559cc3bf5b50527da4291c57819b3a4342e56. Branch engineering/p04-direct-batch-01. Remote main 61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0 / 9732cad41ebc09024fc87b28b205dd4346c8e7fe. Local main reportedly ef224d324b62174a05e760a270fd298725c5cfae. GPT-6.2 independently retrieved private remote refs, exact commit/tree, full nontruncated candidate and main trees and verified 21 changed paths (14 source/test, 7 docs), no protected math/design-system/manifest/build/dependency/lock/legacy/workflow changes, zero workflow files and Actions runs. Read actual storage/adapter source and test declaration counts (22 session, 9 codec, 9 store). Local raw logs/XML, commands, disk/process state and SDK metadata are executor-reported, not independently accessed by GPT-6.2.

## Executor evidence
Clean candidate fast-forward, previous evidence retained, 598/598 cached artifact hashes across 354 components, six lockfiles and processor/global-init/injection guards passed. Fresh guarded offline invocation:
```text
.\gradlew.bat --offline --no-daemon --no-build-cache --no-configuration-cache --dependency-verification=strict --console=plain --info -I gradle/no-cache-cleanup.init.gradle.kts -I tmp/mission06-observe.init.gradle -Dorg.gradle.caching=false -Dorg.gradle.configuration-cache=false -Djava.io.tmpdir=D:\Job\calculator\tmp\os-tmp -Pkotlin.incremental=false -Pkotlin.compiler.execution.strategy=in-process --rerun-tasks :math:contracts:test :math:parser:test :math:engine-exact:test :core:designsystem:testDebugUnitTest :core:designsystem:testReleaseUnitTest :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintDebug :app:lintRelease
```
Started 2026-12-20T15:24:13.6897248Z; exit 0 at 15:26:58.5048205Z. BUILD SUCCESSFUL in 2m44s, 158/158 executed, three mandatory markers, 14 in-process compiler completions, zero downloads or compiler warnings/errors. No package/assemble/install/bundle, no KAPT/KSP. Log tmp/p04-direct-batch-02-qualification/01-final-qualification.log SHA-256 D0C7367B1F1AD2133FA58B10EF280CD98CE363B4560B982952E6F5A1CEDCEC35.

| Task | Cases | Failures/errors/skips | XML files | Reported group SHA-256 |
|---|---:|---|---:|---|
| math contracts | 68 | 0/0/0 | 4 | 15962fb19c342c25076e468b9e10f8f1fe47a83d0399ed61785dc201f89a83da |
| math parser | 112 | 0/0/0 | 8 | 29b799bfb3369b01ea479c4019ff7483700e60cc889ca1a5585a407d58b33eb1 |
| math exact | 577 | 0/0/0 | 24 | e08f9067c078b1f72b99caca2c1b4a64b95d0e09eab2c6fa9ff4f34d959f6a35 |
| design-system debug | 4 | 0/0/0 | 1 | 7d996607f95286fa79833bab47980c4e2134215d751040034d130922783271cf |
| design-system release | 4 | 0/0/0 | 1 | 6ae418f9a092656416520ce3cf2d91f57ebbac2fb0bb2c0cd8471b1bf3dd4baa |
| app debug | 86 | 0/0/0 | 10 | 6da4cba88a05c96c7edc8df8f0e1f491598366a50ad9e190d8030bd9057e2ea5 |
| app release | 86 | 0/0/0 | 10 | e766d42538719a1b375ef7ca05b16e436ce72c6125eeabbbf2f909c650159c78 |
| **Total** | **937** | **0/0/0** | **58** | |

All 19 added methods passed both variants (899+38). Lint both variants zero errors/fatals, historical OldTargetApi and MissingApplicationIcon only; reported digest 6d57902b46decf145b129d8e99dc5a24fd948f297d3a4579bf892a91fb9c622e. C free 12,497,592,320 → 12,429,574,144 B; D free 92,311,568,384 → 92,307,517,440 B. No cache-wide attribution. No tracked modification or publication by executor. Prior evidence files reportedly unchanged. D-45 conditional authorization consumed/expired; no new permission here.

## Review disposition
Independent executor found no proven blocking defects. H01 source and reducer regression PASS; physical focus unverified. Codec and pure HistoryStore host-JVM PASS, including malformed input, bounded streams, opt-in, stale tokens, corruption retention, readback and deletion failure. AndroidHistoryFile compile/lint PASS only; not executed. No storage product capability yet: no caller/UI or actual persistent opt-in. No claim of authenticated/encrypted historical records or current calculation authority; unkeyed digest only detects accidental damage. Preserve off-main bounded work, single-owner and original-token semantics.

Carry into next increment: distinguish precondition IO failure from actual changed bytes in user-visible failure mapping (current fail-closed behavior not a blocker); add zero-progress stream, thrown deletion failures and unsupported schema/engine mapping coverage. Do not open separate audit/build solely for these gaps. Android AtomicFile sidecar/interruption/fsync/deletion, process death, accessibility/IME/focus and device rendering remain NOT RUN. No guarantee against out-of-owner TOCTOU or power loss. Existing historical APK 9,111,682 bytes SHA-256 924F3087F31D34F036B1D4EF2121C10296E4E91D7CEC60C8F68DFB267617F654 unchanged, not bound to current candidate. Do not install it to validate this work.

## Next bounded source task
CAL-P04-GITHUB-DIRECT-ENGINEERING-05: actual production integration of opt-in local history. Establish single IO owner across host recreation, bounded dispatch with explicit busy/failure states, durable UUID identity, load/enable/save/clear/disable ordering and originating operation-token preservation. No auto-overwrite on corruption; confirmed destructive opt-out; truthful persistence status/readback; never elevate loaded historical data to present math authority. Test delayed completion, stale callbacks, clear/disable races, lifecycle and opt-in semantics; carry above negative fixtures. No new dependency, manifest or kernel change unless separately authorized. Nemotron reviews focused integration; DeepSeek qualifies integrated candidate under separately renewed guard. No main promotion, device install or build authorized by this intake. Phone/USB available per Director; propose P04 integrated device smoke only after qualified artifact and explicit approval, P13/P14 mandatory. 
