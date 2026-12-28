# CAL-P05-B1-CAP10-FOCUSED-REMEDIATION-12: author report

**Date:** 2026-12-28 Cairo. **Author:** Claude Sonnet 5.6 (`claude-sonnet-5-6`), Claude Code in the desktop app, Windows 11 Pro. **Supervising authority:** GPT-6.2. **Final authority:** Project Director.

**Verdict: F01–F09 REMEDIATED AT SOURCE AND HOST SCOPE. INDEPENDENT ACCEPTANCE PENDING. ACTIVATION DISABLED. NO GRADLE RUN.**

Nothing here is self-accepted. F03 and F08 are assessments: they describe exposure and grant no exception.

## ملخص للمدير

- أُصلحت الملاحظات التسع في أداة التأهيل، مع اختبارات تفشل قبل الإصلاح وتنجح بعده.
- نجحت الاختبارات على النسخة المجمّدة: 187 اختبار Python في PowerShell وفي Git Bash، و16 حالة Groovy، وفحص المصدر مقابل SDK.
- لم يُشغَّل Gradle إطلاقاً، ولم يُنشأ مفتاح أو شهادة، والإنتاج معطّل.
- **خطر يحتاج قرارك:** أي حساب محلي مصادَق عليه يستطيع الكتابة في مجلد Gradle المشترك، ومنه سجل الـdaemon.
- التوصية في [حزمة القرارات](CAL-P05-B1-CAP12-TOOLCHAIN-DECISION-PACKAGE.md): الانتقال إلى Gradle 8.14.9 مع Kotlin 2.4.21.

## 1. Identities

| Item | Commit / tree |
|---|---|
| Start (remote engineering head) | `0efd6ab55d1b8cae3bb5a8bc78f7ca3c91909132` / `757b0b678bbea10d570c0e896a46830011d41c15` |
| Tested candidate | `568f20eac11039346851afc6bc3ec0923f0acfce` / `934d247074553f2368bc180d9ba7f7595761b187` |
| Protected `main` | `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0` |
| Canonical checkout (clean, untouched) | `7f991f7331e00ba6c7cfbfb7e9eb45a3aca4be12` |

Commits after the tested candidate change only `docs/`. Work was done in the existing worktree `tmp/p05-b1-dg06-candidate`.

## 2. Limits of this work

- The model identity is what the client reports. No subagent or other model did any of the work. The conversation was compacted during the mission.
- Before editing, the binding documents and the affected sources were read; `tmp/p05-b1-cap12-evidence/reading-coverage.md` records the coverage. The architecture, engine contract and correctness documents were not read, because no mathematical or module source changed.
- Some failing runs are weak evidence, and are not counted as proof of the defect:
  - F04: the hidden-manifest case failed for the wrong reason, because the test's exclude pattern did not hide the file. The pattern was corrected before the green run.
  - F05: the bounded-file test first failed only because the function did not exist.
  - F07: the first failing run was a signature error. The behavioral evidence is `f07-red-old-module.log`, which runs the old module.

## 3. Findings

Logs are in `tmp/p05-b1-cap12-evidence`.

| ID | Root cause | Remediation | Failing run | Passing run |
|---|---|---|---|---|
| F01 | The verifier parsed the CMS envelope and checked selected fields, so other structures passed | It rebuilds the one envelope the reviewed signer emits and compares bytes before checking the signature | `f01-red`: 10 mutations accepted (the 8 reviewed cases and 2 more) | `f01-green`, `f01-existing-authority` 13/13 |
| F02 | A log line of `contracts:compileTestKotlin` was read as proof that downstream compiles use class directories. They use JARs | Stage 4 prediction corrected from 16 to 25 tasks | `f02-red` | `f02-green` |
| F04 | Only build-configuration names among ignored files were refused | Allow-list of ignored locations; concealed index flags refused; `.git/info/exclude` bound | `f04-f09-red`: 32 failures, 3 test setup errors | `f04-f09-green-2` 88/88 |
| F05 | The signing helper signed whatever file it was given | Strict schema, types, canonical bytes, record digests, expiry re-check, exact confirmation; content shown before signing | `f05-red-3`: 36 failures | `f05-green` 10/10 |
| F06 | An order carried decision names with no bound content, and the graph file was read unchecked | Three Director-written records bound by digest to scope, toolchain, register and stages; bounded graph reading | `f06-red-ids`, `f06-red-graph` | `f06-green-3` |
| F07 | The Stage 4 archive step trusted the files beside it | It requires the signed Stage 4 order, receipt, sealed files and capture | `f07-red-old-module` | `f07-green-3` 9/9; a tenth case was added later and passes in the frozen runs |
| F09 | Preflight equality compared parsed values, so different types could compare equal | Canonical-byte comparison | `f04-f09-red` | `f04-f09-green-2` |

**Behavior change to review (F01):** an equivalent envelope from another signing tool, for example one naming `sha256WithRSAEncryption` or omitting the digest NULL parameter, is now rejected.

### F02: what is and is not established

Batch 10 log lines 3528 and 4649 show downstream compiles transforming `contracts.jar` and `parser.jar`, and the installed Kotlin plugin resolves a test compile's friend path through the JAR task. Stage 3 (1 task) and Stage 5 (216: 205 observed and 11 added) are unchanged. **All three remain `PREDICTED_NOT_OBSERVED`.** Only an authorized Gradle run can observe them.

### F03: CVE-2026-53914 / GHSA-r937-wjx7-w2jp

Scanned, including nested archives, with no error: 293 distribution archives (83,240 classes), 243 pinned archives (187 JAR, 56 AAR; 172,086 classes) and 51 archives in canonical build state (`toolchain-archive-scan.json`).

| Question | Answer |
|---|---|
| Is an affected version present? | Yes: KGP 2.1.0 (fixed from 2.4.20) |
| Are the classes changed by the fix commit (`KaptContext`, KAPT incremental cache) in any scanned archive? | No |
| Is the KAPT compiler available offline? | No `kotlin-annotation-processing` artifact is pinned or cached |
| Is KAPT applied? | No build file, catalog or lockfile names KAPT or KSP |
| Other deserializers in the Kotlin plugin | KAPT classpath snapshots (need the KAPT plugin); `TestReportService`, which reads `build/test-results/kotlin-test-tasks-state.bin` and is registered for test tasks only by the multiplatform JVM, JS and native factories (no such file exists); two `defaultReadObject` methods; primitive reads |
| Evidence class | STATIC/BYTECODE PROOF for this configuration; not a runtime proof |

The 187 and 188 counts reconcile: 187 pinned JARs match by digest, and one more cached JAR shares a pinned name with a different digest (the recorded inert `transform-api` alternate).

**Superseded:** the unsealed 2026-12-25 statement that the distribution holds no KAPT classes. `kotlin-compiler-embeddable-1.9.23.jar` holds six KAPT-named diagnostic and utility classes; none is changed by the fix. No CVE exception is granted or implied.

### F08: shared Gradle user home

Observed (`f08-acl.log`): `Authenticated Users` hold Modify on `D:\Development\Caches\Gradle` and everything inspected under it, inherited from the drive root, including `daemon\8.9\registry.bin`, the distribution and the dependency cache. Four local accounts are enabled. No user-home `gradle.properties` or init script exists. Nothing was changed.

| Advisory | Needs | Here |
|---|---|---|
| GHSA-35pj-rg5r-8rpv (registry creation race) | another user reads the registry | The registry is readable and writable at any time, not only during creation |
| GHSA-pcp8-98xm-c6pr (stale registry entry) | a local user on a dead daemon's port | Needs a hostile local account; a writable registry makes the entry itself forgeable (**INFERRED**) |
| GHSA-xwqc-3h47-hg64 (daemon port) | a local process while a daemon listens | Reachable during any stage |
| GHSA-mvvg-497x-hmj8 (worker connection) | a local process while workers start | Reachable when workers fork (stage 5) |

`--no-daemon` still starts a single-use daemon, which the client locates through the registry (`f08-daemon-registry.log`, bytecode).

**Advisories.** Queried 2026-12-28 with public coordinates only:

| Set | Result |
|---|---|
| Pinned graph (354 components, 598 pins) | 16 affected, 62 IDs, unchanged from 2026-12-25; all build tools |
| 140 third-party JARs bundled in the distribution (151 coordinates) | 11 affected, 29 IDs; not audited before |
| `org.gradle:gradle-core:8.9` | 16 advisories, unchanged |
| Register `p05-b1-advisory-register.json` | 109 associations, 98 advisories |

Coordinates of JARs without their own `pom.properties` come from file names (marked per entry). Libraries shaded inside other JARs cannot be identified this way. Applicability of each bundled advisory to this build was **not** assessed.

## 4. Qualification of the tested candidate

Clean tree, `568f20ea`. Python 3.15.2, git 2.54.0, Temurin 17.0.18, Groovy 3.0.21 from the installed Gradle 8.9.

| Run | Result |
|---|---|
| Python suite, Windows PowerShell | 187 run, 187 distinct identities, 0 failures, errors or skips |
| Python suite, Git Bash | 187, the same identity set |
| Groovy observer policy | 16/16 |
| SDK source gate | `SOURCE_GATE_PASS: 19 files; 161 rows; 1695 reviewed uses; 82 platform members`; `API_LEVELS_PASS` |
| Preservation | 616 historical rows, DG-06 27, PG-08 33, CAP-10 179 + 11, recovery 11: all match. 598 pins, 6 lockfiles, 19 main sources, 225 authored JUnit methods, 4 legacy files and the 9,111,682-byte APK unchanged |

The 30 tests above the previous 157 are the CAP-12 regression tests.

**Evidence manifest:** `tmp/p05-b1-cap12-evidence/sealed-evidence-manifest.json`, 230 rows, SHA-256 `9de8513b84df137783a86fb0fd3f50d3ca7ee36d7f7a7ce0022990cd89b24533`.

**NOT RUN:** Gradle in any form, compilation, the 225 B1 JUnit cases, compiled API 24 scan, javap review, device tests, the interactive signing path, and the Stage 4 transition on real output.

## 5. Debt

| ID | Item | Trigger | Status |
|---|---|---|---|
| TD-CAP10-01 | Order did not bind the Gradle advisory decision | — | CLOSED by F06 |
| TD-CAP10-02 | Interactive signing path has no end-to-end test (its parts now do) | first ceremony | OPEN |
| TD-CAP10-03 | Task graphs unobserved | stages 3–5 | OPEN |
| TD-CAP10-04 | Ignored build state not inventoried | — | CLOSED by F04 (measured and bound) |
| TD-CAP12-01 | Shared Gradle user home writable by any authenticated account | before any Gradle run | OPEN, Director decision |
| TD-CAP12-02 | Serialized build state is bound by digest but trusted as found; a fresh clone avoids it | before qualification | OPEN |
| TD-CAP12-03 | The register generator and its inputs are in ignored local evidence, not in the repository | next register change | OPEN |

## 6. Focused review brief (recommended reviewer: Neon, non-author)

Review `0efd6ab..568f20ea`. Please try to disprove these, rather than confirm them:

1. Can any envelope other than the reviewed signer's pass `p05-b1-verify-director.ps1`? Is the narrowing in section 3 acceptable?
2. Can an input that affects a build hide from `workspace_state` (ignored paths, index flags, excludes, reparse points, case aliases)?
3. Can the signing helper sign an order, or records, whose meaning differs from what it displays?
4. Can a record written for another toolchain, stage, register or distribution be accepted?
5. Can the Stage 4 archive step accept a chain that was not produced under a signed order?
6. Re-derive the 25-task Stage 4 list independently.
7. Check the F03 absence claims against the archives, and the F08 bytecode reading.
8. Reconcile 187 test identities, the manifest and the preservation results.

GPT-6.2 adjudicates. The Director has final authority.
