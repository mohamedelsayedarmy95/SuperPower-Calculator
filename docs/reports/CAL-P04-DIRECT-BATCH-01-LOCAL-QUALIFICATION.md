# CAL-P04-DIRECT-BATCH-01-LOCAL-QUALIFICATION — independent executor evidence intake
**Date:** 2026-12-20 Cairo. **Local independent qualifier:** DeepSeek (OpenCode), as identified by Director handoff. **Source implementer/evidence intake:** GPT-6.2. **Disposition:** LOCAL QUALIFICATION PASS (reported by independent executor); no self-issued source acceptance, Director promotion or release approval. Physical QA remains deferred.

## Immutable candidate and scope
- Qualified candidate `a57e92c33c581a0c5238de1d326677f68595a5c5` / `6af41a730d1c4cfe9756b598a8fb478a84433a4a`, branch `engineering/p04-direct-batch-01`, workspace D:\Job\calculator.
- Protected remote main `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0` / `9732cad41ebc09024fc87b28b205dd4346c8e7fe`. Local main reportedly remains `ef224d324b62174a05e760a270fd298725c5cfae`; candidate branch checked out clean, aligned to origin. Do not assume local main is synchronized; preserve it until authorized reconciliation.
- GPT-6.2 independently retrieved private repository metadata, exact two refs, candidate commit/tree and full nontruncated base/candidate trees. 13 differing paths, nine source/test and four docs, match handoff; no math, design-system, manifest, build, dependency, lock, legacy or workflow changes. Zero workflow files and Actions runs. Actual 21 test declarations in CalculationSessionTest checked against reported count. Local execution, logs/XML bytes, disk, process checks, artifact hashes and disabled Actions settings are executor evidence, not observations on the laptop by GPT-6.2.

## Reported preflight and execution
598/598 cached artifact digests matched across 354 components; all six locks matched; no populated annotation processor/KAPT/KSP configs or tasks; no global init or injection settings reported. Existing Temurin 17.0.18+8, Gradle 8.9, AGP 8.7.3, KGP 2.1.0, SDK 35; Gradle archive ZIP absent, archive hash NOT RUN. Existing observer and cleanup-guard SHA-256 matched. Legacy digests unchanged.
One guarded invocation started 2026-12-20T14:27:41.7738368Z:
```text
.\gradlew.bat --offline --no-daemon --no-build-cache --no-configuration-cache --dependency-verification=strict --console=plain --info -I gradle/no-cache-cleanup.init.gradle.kts -I tmp/mission06-observe.init.gradle -Dorg.gradle.caching=false -Dorg.gradle.configuration-cache=false -Djava.io.tmpdir=D:\Job\calculator\tmp\os-tmp -Pkotlin.incremental=false -Pkotlin.compiler.execution.strategy=in-process --rerun-tasks :math:contracts:test :math:parser:test :math:engine-exact:test :core:designsystem:testDebugUnitTest :core:designsystem:testReleaseUnitTest :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintDebug :app:lintRelease
```
Exit 0, 2m 11s, 158/158 actionable tasks, all three mandatory markers, 14 in-process Kotlin completions, no download/KAPT/KSP/assembly/package/install/bundle tasks. Scoped TEMP/TMP restored. No tracked modification, push, commit, merge, or device operation. Existing 07B-FINAL APK unchanged, SHA-256 924F3087F31D34F036B1D4EF2121C10296E4E91D7CEC60C8F68DFB267617F654; it does **not** contain the newly qualified source. D-45 conditional disposition ended with this run, not a patch or general waiver.

## Fresh executor XML evidence
| Task | Cases | Failures/errors/skips | XML files | Group SHA-256 |
|---|---:|---|---:|---|
| math contracts | 68 | 0/0/0 | 4 | 99c2d592e084abd0f4280b6b8c5e4cd65684556bde67a9ae5ff9a6b7616afe12 |
| math parser | 112 | 0/0/0 | 8 | f77554ef49b39e15104c5e76d8119e61c61c2a60a0b1d9367656ea679638e173 |
| math engine-exact | 577 | 0/0/0 | 24 | 49483fdb95dd17ba380e13bcfb6b1a7a1b992d263e3f2c5f52de8608f371e548 |
| design-system debug | 4 | 0/0/0 | 1 | dee04a1f6689cf5592f2e3a2c3ca5728e75d47cc0ffd3e8511813c60f65a310c |
| design-system release | 4 | 0/0/0 | 1 | 3a84359f0a6e4e1c06c6b165ee34dee78142331272b2840d52eb453059bf783e |
| app debug | 67 | 0/0/0 | 8 | 7c6cd60cbd31f9a1ba451597983b80cd38237b39b3226b64ee46c780221888e1 |
| app release | 67 | 0/0/0 | 8 | deb843acca35746f89aa0adfa21fa2bd630a63de81209a7e7e8a7b39d5f6d1b1 |
| **Total** | **899** | **0/0/0** | **54** | |

All 54 XML files fresh per executor. All ten added methods passed in both variants (21 CalculationSessionTest cases each). 879 historical baseline + 20 runner cases. Both app lint variants zero errors, only existing OldTargetApi and MissingApplicationIcon warnings, same reported digest 6d57902b46decf145b129d8e99dc5a24fd948f297d3a4579bf892a91fb9c622e.
Raw log: tmp/p04-direct-batch-01-qualification/01-final-qualification.log SHA-256 1305EF826E9C867588ED187C1C6E7B09428C14F0F8BDA85FF84ED031F42A4509. Local ignored evidence directory contains preflight.py/json, guard.ps1, final log/meta, verify.py, verification.json. No raw files uploaded to Git. C free 14,655,459,328 → 14,649,585,664 bytes (−5,873,664); D free 92,316,807,168 → 92,312,289,280 bytes (−4,517,888). No cache-wide attribution.

## Independent local source review and open observation
DeepSeek reports no blocking source defect in Undo/Redo or typed in-memory History and reviewed all ten tests. Record **H01 LOW — OPEN**, source-corroborated by GPT-6.2: CalculatorScreen.kt:223–224 sets lastOpener to EDITOR before recall is accepted; CalculationSession.kt:onRecallHistory may return early for wrong overlay, missing ID, unsupported versions or rejected edit. Rejected recall leaves History open but later Back may target editor focus rather than History opener. This is a focus-routing contract defect, not observed physical behavior; no known result-authority or security impact. Correct in a subsequent bounded candidate increment, with acceptance-sensitive recall callback and regression test; no standalone rebuild or reopening of passing qualification. Any source change must get its own subsequent actual qualification. Device rendering, focus, IME, Arabic fluency and accessibility remain NOT RUN.

## Handoff
Treat the exact qualified source checkpoint as the stable basis for next P04 source increment (bounded history codec), not a fully accepted phase. Durable storage, Ans, memory, variables, Arabic-Indic input still unimplemented. No promotion of main or self-acceptance. Keep existing candidate branch and independently qualify coherent subsequent changes; Director retains promotion authority. DeepSeek proved suitable for this local evidence run; no Codex/Sonnet usage reported. No new builds authorized by this record.
