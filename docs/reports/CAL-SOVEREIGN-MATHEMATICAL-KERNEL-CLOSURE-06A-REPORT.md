# CAL-SOVEREIGN-MATHEMATICAL-KERNEL-CLOSURE-06A — Executor Report

**Date:** 2026-12-19 (UTC). **Executor runtime:** `claude-sonnet-5-5` as reported by the harness; HIGH effort was requested and is not separately verifiable from inside the session.
**Executor verdict:** every bounded item R01–R07 has a disposition below; the required test tasks pass. **Independent acceptance: PENDING.** This is not self-acceptance, and it authorizes neither P04 nor any release.

Order: `docs/reports/MISSION-06-INDEPENDENT-REVIEW.md` §3. The Mission 06 report and its verdict are preserved unchanged.

## 1. Identities

| Item | Value |
|---|---|
| Authorized launch | HEAD `5dfc54a2d611d79fcaa91d1510088ab226b0f125`, tree `c749c426f297da53110b5a73bff7cb7dcd7f0d75` |
| Synchronization | guarded `git merge --ff-only` from `bd30c74c30f53f6b1ffdc02f35fa0f521a3dd21f` |
| Source and tests | commit `5f6fff970e247365e503a552cacdf0380b5de2fb`, tree `fc43a063d9e1c8c32f2d46c5b037020be6df463c` |
| Documentation | the commit holding this report; take its identity from the handoff |

## 2. Dispositions

`C`, `P` and `E` are the main and test packages of `:math:contracts`, `:math:parser` and `:math:engine-exact`.

| ID | Disposition | Source | Regression tests |
|---|---|---|---|
| M06-R01 resource governance | Closed. Logical workspace per request (maximum 16,777,216 units, saturating `Long`, checked before allocation) and two active evaluations per `ExactEngine`, refused without queueing | C: `InvocationContext`, `WorkspaceUnits`, `Budget`; E: `ExactEngine`; charges in lexer, tree builder, evaluator, arithmetic, verifier, renderer, trace | `ResourceGovernanceTest`, `ContractInvariantTest`, `ParserBoundaryTest` |
| M06-R02 verification truth | Closed. A source-correspondence check, independent of the lexer and tree builder, is required for full-expression `VERIFIED_EXACT`; a discrepancy is `ERROR` / `VERIFY_MISMATCH` with no value or trace; missing checks mean unchecked | E: `SourceCorrespondence`, `IndependentVerifier`, `ExactEngine`; C: `Verification` | `SourceCorrespondenceTest` (forged trees for precedence, operator, literal, grouping, associativity, sign, span) |
| M06-R03 arithmetic budgets | Closed. Cross sums prechecked to 2 × 8192 + 1 bits; one-bit product ambiguity decided by threshold comparison; the larger power component is raised first | E: `ExactArithmetic` | `PreallocationTest` |
| M06-R04 verifier accounting | Closed. Separate counters for integer operations (10,000) and iterations (100,000), and a 24,578-bit cap checked before building; local exhaustion is unavailable, not mismatch | E: `VerifierWork`, `IndependentVerifier` | `VerifierBudgetTest` |
| M06-R05 formatting | Closed. Exact length (sign, point, whole digits) is checked before any text or scaled integer is built; `ExactDecimal` bounds its places before its own arithmetic | E: `Renderer`; C: `ExactValue` | `PreallocationTest`, `ContractInvariantTest` |
| M06-R06 narrow gaps | Closed. Lookahead whitespace is charged; the public parser bounds `sourceId`; a result without a value refuses both verified dispositions | P: `Lexer`, `ExpressionParser`; C: `MathResult` | `ParserBoundaryTest`, `ContractInvariantTest` |
| M06-R07 process | Seeded random testing rerun and passed (20,000 arbitrary and 5,000 shaped inputs, seed `0x5EED`); not coverage-guided, G5 stays `PARTIAL`. Historical O-3/O-4 deviations stand as recorded. New deviations in §7 | — | `RandomInputRobustnessTest` |

Limits and units: `ENGINE_CONTRACT.md` §12.4–12.6. Versions are now `P03-CONTRACT-2` and `P03-EXACT-2`; the grammar `P03-EBNF-1` is unchanged.

### Behaviour that changed for callers

- A `VerificationRecord` claiming the full expression must contain the source check.
- `maxVerificationOperations` now counts the verifier's integer operations, not its checks.
- One engine refuses a third simultaneous evaluation.
- Two size refusals that were reported as observed are now predicted.
- `ExactDecimal` refuses padding zeros beyond what its denominator allows.
- `Budget` has three new fields, each defaulting to its maximum.

### Existing tests that were adapted

`AdversarialBoundaryTest` (concurrent callers 8 → 2, the admitted number); `EngineLimitTest` (one measurement `OBSERVED` → `PREDICTED`); `VerificationFailureTest` (one more check and operation name, and the source argument); `ContractInvariantTest` (its helper adds the source check).

## 3. Test evidence

Each run used the Mission 06 §5.1 guard: `--offline --no-daemon --no-build-cache --no-configuration-cache --dependency-verification=strict --console=plain --info -I gradle/no-cache-cleanup.init.gradle.kts -I tmp/mission06-observe.init.gradle -Dorg.gradle.caching=false -Dorg.gradle.configuration-cache=false -Djava.io.tmpdir=D:\Job\calculator\tmp\os-tmp -Pkotlin.incremental=false`.

| Run | Tasks | Time (UTC) | Exit | Result |
|---|---|---|---|---|
| Red (unfixed code, new tests) | `--continue` and the three `:math:*:test` | 20:20:22–20:21:21 | 1 | 36 failures: contracts 5 of 67, parser 3 of 104, engine 28 of 566 |
| Full 1 | `--continue --rerun-tasks`, the five tasks | 20:25:56–20:26:58 | 1 | 1 of 566 engine cases failed |
| Full 2 (final) | the same | 20:27:25–20:28:27 | 0 | all pass |

The five tasks: `:math:contracts:test :math:parser:test :math:engine-exact:test :app:testDebugUnitTest :app:testReleaseUnitTest`.

The Full 1 failure was an error in a new test: it expected the trace stage to run out of workspace during decimal output, where formatting is the peak and trace can never be the first to exceed. The test now covers both output forms. The same edit added one comment to `WorkspaceUnits`.

Final counts from the runner XML: contracts 67, parser 104, engine 566 (737 math cases), app 23 per variant; 0 failed, 0 skipped. All 21 Mission 06 category floors are met. The 120 Python differential vectors run inside the engine suite.

**Sensitivity.** The red run shows the new tests failing without the fixes for scope mismatch, admission and preallocation. No mutation campaign was repeated, so slot release was not separately shown to be detected. Some new cases are controls that already passed before the fixes.

Lint, APK and Android runtime: `NOT RUN`; no app input changed.

## 4. Build security (CVE-2026-53914)

D-45 was extended by the launch for this closure only. Kotlin Gradle plugin stays 2.1.0. All three runs printed the observer markers: offline, build cache off, configuration cache not requested, cleanup disabled, no KAPT/KSP task in the graph. Dependency verification was strict and Kotlin incremental compilation off. Pins, lockfiles and verification metadata are unchanged, so the recorded advisory evidence was reused without a new scan; no advisory assessment is claimed beyond it. GHSA/CNA 6.7 and NVD 9.8 stay separate. **Patch and release gate: OPEN.** A later build needs a new disposition.

## 5. Storage and cost

| Measure | Before (20:01–20:19Z) | After (22:02–22:12Z) |
|---|---|---|
| C: free, bytes | 11,897,307,136 | 17,612,365,824 |
| D: free, bytes | 96,426,692,608 | 92,383,371,264 |
| Shared Gradle cache, bytes / files | 6,816,556,374 / 72,843 | 8,411,915,813 / 99,797 |
| Repository folder, bytes | not measured | 92,916,713 |

The three 06A runs wrote 16,790,848 bytes to the shared cache (64 files, under `caches\8.9`, 20:20–20:29Z). Another 1,622,115,665 bytes were written after them, almost all between 21:28 and 21:38Z, when a Gradle 9.3.1 daemon was active. That version is not this project's and this closure did not start it. The rest of the D: change and the C: change are unattributed. Nothing was cleaned or removed. A build from elsewhere that shares this cache without the no-cleanup init script remains the risk recorded in Mission 03.

No download, spend, emulator, device operation or CI. Actions at 22:03Z: disabled, 0 workflows, 0 runs.

## 6. Known limitations

1. Workspace units are an accounting model, not a heap limit. Not counted: JDK internals, garbage, the caller's strings, and the quotients, gcds, negations and partial powers held between two operations.
2. Known-fit witnesses pass at half the default workspace; the actual peak was not measured.
3. Admission is per engine instance. Nothing stops a consumer from creating several; P04 must own one.
4. The source check reads the parser's `Expr` tree and is argued from the grammar, not formally proven. Both routes rely on `BigInteger`.
5. The statement that production verifier limits are not exhausted comes from per-node counting (at most 9,214 operations). The tested witnesses are 1,024 added ones and 2,047 signs, not the decimal-heavy worst case.
6. No coverage-guided fuzzing, MASVS/MASTG review, device run or performance measurement.

## 7. Process deviations in this closure

- The Constitution, repository synchronization and storage policies and the cited mission sections were read before edits. The security baseline and verification standard were only scanned by heading.
- One correction to a new test was made after the first full run (§3).
- Not every new test failed first (§3, sensitivity).

## 8. Publication checks

Explicit paths staged. Before the source commit: the four legacy files matched their recorded SHA-256; nothing under `app/`, `gradle/`, the build scripts, `gradle.properties` or any lockfile differed from the launch; a pattern scan of the staged diff for credentials and personal paths found nothing. No APK, log, cache or `tmp/` file is committed. Push is a non-forced update of `main`; the final remote identity is reported in the handoff.

**Next proposed mission (NOT AUTHORIZED):** independent acceptance of this closure, then P04 Mission 07 after the design-token and working-title decisions.
