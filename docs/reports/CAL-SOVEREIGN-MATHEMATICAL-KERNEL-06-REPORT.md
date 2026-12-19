# CAL-SOVEREIGN-MATHEMATICAL-KERNEL-06 — Executor Report (P03)

**Verdict: COMPLETE (executor's assessment). Independent acceptance: PENDING.** This is not a release approval and does not authorise P04.

Report date 2026-12-19 (UTC). Sections follow the mission order §26 (20 items); §27–§31 and the generated tables are annexes. Evidence labels: **EXEC** (command executed, exit code and time), **SRC** (repository path and line, or primary source), **INFERRED**, **UNCONFIRMED**, **NOT RUN**.

---

## 1. Model, environment, identity

- Requested label: "Sonnet 5.5 — HIGH Effort". Runtime model ID exposed by the harness: `claude-sonnet-5-5`. Effort setting actually in force: **UNCONFIRMED** (not exposed).
- Claude Code in the desktop app; Windows 11 Pro 10.0.26300; Windows PowerShell 5.1 and Git Bash.
- Temurin JDK 17.0.18+8, Gradle 8.9 wrapper, AGP 8.7.3, Kotlin 2.1.0, JUnit 4.13.2, CPython 3.15.2.
- `GRADLE_USER_HOME=D:\Development\Caches\Gradle`, `ANDROID_HOME=D:\Development\Android\Sdk`, `*_OPTS` empty, no `local.properties`.
- Git identity: the repository's configured author, not reproduced here. It is not a no-reply address; earlier commits in this repository use the same one.
- Working directory `D:\Job\calculator`. Preflight 2026-12-19T17:05:17Z.

## 2. Verdict, open decisions, self-found defects

No required test failed or was skipped and every category floor is met. Four things need an Architecture Authority view; none changes a computed value.

| # | Open item |
|---|---|
| O-1 | Engineering Constitution rule 23 asks for explicit **memory and concurrency budgets**. The ratified mission §9 defines neither and §9.2 promises no hard memory bound. The kernel bounds memory only indirectly (size caps), starts no threads and leaves concurrency to the caller. Rule it acceptable or schedule budgets before a UI calls the engine. |
| O-2 | `SECURITY_BASELINE` names "parser fuzz/resource tests" as the P03 gate. Delivered: seeded random input (20,000 arbitrary and 5,000 grammar-shaped strings) and resource tests. **Coverage-guided fuzzing and MASVS/MASTG review: NOT RUN.** Gate G5 stays open. |
| O-3 | Process deviation: only `AGENTS.md`, the continuity file, the prelaunch report and the mission order were read before implementing. Constitution, anti-vibe, zero-cost, zero-fake, CI-resource, tutor/adaptive architecture, security baseline, threat model (in full) and the Closure-04 report were read afterwards. The Mission 05 smoke report was not read in full. |
| O-4 | Some tests were written after the code and passed on first run (contract invariants, random robustness, large-prime fixtures, default trace-step boundary, declared-state assertion, the `2^1000000` row, legacy arithmetic rows). They are regression guards, not red-then-green evidence. Module bodies were built test-first (red runs B1, B3, B5). |

Self-found defects, all fixed:

1. A caller's `CancellationToken` that throws escaped `evaluate()` as an exception. Failing test first, then fix.
2. `maxAstDepth = 0` admitted a lone literal. Failing test first, then fix.
3. No test noticed when the power-size prediction was removed (mutant M6). Test added; it fails against the mutant.
4. The first draft of `ENGINE_CONTRACT` §12 had one wrong and two imprecise statements; corrected against source.
5. Gaps found on re-reading the order and filled: large-prime fixtures, default trace-step cap, non-production of declared states, the literal `2^1000000` input, legacy arithmetic cases, full-graph advisory query, app lint, theorem proof sketches and budget rationale.

## 3. Synchronisation identities (EXEC)

| Field | Value |
|---|---|
| Path | `D:\Job\calculator` (normalised `D:/Job/calculator`) |
| Remote | `https://github.com/mohamedelsayedarmy95/SuperPower-Calculator.git` |
| Branch | `main` |
| Before | HEAD `9ea339d2b73082c9d8480da41d2e28206129f2a2`, tree `257724d43610990bd7f41606b4d0c0cbbe5c991f` |
| After fast-forward only | HEAD `4b1a41d1e7359149fda59c891dd9cab63aa1a6c1`, tree `77a4e3fa9913c79937c075e5037654bcfccb8aee` |
| Checks | exit 0; previous HEAD is an ancestor; clean tree; four legacy SHA-256 values identical before and after |

## 4. Build-tool security disposition

**Order of gates.** Static gate before the first Gradle invocation (EXEC): no `init.d`, `init.gradle` or `gradle.properties` in the Gradle home or `~/.gradle` (distribution `init.d` holds only its readme); no `buildSrc`, `build-logic`, KAPT, KSP, annotation processor, `includeBuild`, `apply from`, build-cache or configuration-cache setting. Wrapper JAR SHA-256 `498495120a03b9a6ab5d155f5de3c8f0d986a449153702fb80fc80e134484f17` equals the official value. `gradle-wrapper.properties` pins the distribution SHA-256 `d725d707…`; the zip is no longer retained, so the unpacked distribution was not re-hashed (**UNCONFIRMED**).

**Advisory coverage.** The 61 records were fetched 17:06:37Z–17:07:09Z, before the first build at 17:08:11Z: 16 components, 62 entries, 61 distinct IDs, from Mission 04's local list `tmp/m04-verify/m04-osv-advisories.json` (SHA-256 `059bc8f38993a0a013e82f6d71511f46f3ddd88b319872efcbbd6b55cdade638`). Committed documents held only groups, so the historical list was recovered from that uncommitted local file. A fresh OSV `querybatch` of all 354 components in `gradle/verification-metadata.xml` at 18:09:50Z returned the same set, none added or missing.

Per-component reachability, disposition and residual risk: `docs/dependencies/DEPENDENCY_AND_LICENSE_REGISTER.md`, "Mission 06 execution record". Per-advisory severity, vector and date: **Annex A**. Source for each: `https://api.osv.dev/v1/vulns/<ID>`. The two `netty-common` trigger files were verified absent on C: and D:.

**CVE-2026-53914 — BOUNDED_OFFLINE_ACCEPT for Mission 06 only; affected KGP 2.1.0 retained; KAPT trigger excluded by inspected configuration and task graph; required cache/integrity controls observed; residual local supply-chain and other attack paths not universally excluded; patch/release gate OPEN.**

- Affected `<2.4.20-Beta1`. GHSA/CNA **6.7 Medium** `CVSS:3.1/AV:L/AC:H/PR:H/UI:N/S:C/C:H/I:L/A:L`. Indexed NVD **9.8 Critical** `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H`, used for triage.
- Sources: <https://github.com/advisories/GHSA-r937-wjx7-w2jp>, <https://nvd.nist.gov/vuln/detail/CVE-2026-53914>, fix <https://github.com/JetBrains/kotlin/commit/bf51df665b458fda7c3eaf436c4d88dc119d7ec6> (KT-86604).

**Effective flags on every invocation:** `--offline --no-daemon --no-build-cache --no-configuration-cache --dependency-verification=strict --console=plain --info -I gradle/no-cache-cleanup.init.gradle.kts -I tmp/mission06-observe.init.gradle -Dorg.gradle.caching=false -Dorg.gradle.configuration-cache=false -Djava.io.tmpdir=D:\Job\calculator\tmp\os-tmp -Pkotlin.incremental=false`.

Residual: Gradle signature verification stays disabled; a local attacker able to write the workspace or Gradle cache is outside these controls.

## 5. Shared-cache protection (EXEC)

- Tracked `gradle/no-cache-cleanup.init.gradle.kts`, unchanged; its marker "SuperPower: shared-cache cleanup disabled for this invocation" appears in the logs.
- `tmp/mission06-observe.init.gradle` (ignored) matches the order's §5.1 text line for line and fails the build if a KAPT or KSP task is selected.
- Commands ran from Windows PowerShell 5.1 through `tmp/mission06/gradle-guarded.ps1` (ignored), which sets `TEMP`/`TMP` to `tmp\os-tmp`, calls `cmd /c gradlew.bat` with the flags above and restores both variables. Task arguments equal the order's A, B (`--write-locks`) and C (`--rerun-tasks`) commands.
- Gradle `caches`: before the first build (17:07:49Z) 70,106 files / 5,972,274,064 B; at 18:16:17Z 70,593 files / 5,977,226,209 B (+487 files, +4,952,145 B). No new file under `modules-2/files-2.1` since 17:05Z; the growth is inferred to be transform, journal and metadata output. No cache was cleared and no global setting changed.

## 6. Modules

| Module | Main files / lines | Test files / lines | Depends on |
|---|---|---|---|
| `:math:contracts` | 11 / 833 | 4 / 383 | Kotlin stdlib |
| `:math:parser` | 5 / 502 | 7 / 524 | contracts |
| `:math:engine-exact` | 8 / 858 | 22 / 1,859 (includes the Python generator) | contracts, parser |

Line counts are descriptive only. `settings.gradle.kts` gains three `include` lines. The only app changes are two test-wiring lines in `app/build.gradle.kts` (plus their comment) and `BuildConfigContractTest.kt`; `:app` does not depend on the math modules. The one computation path is `ExactEngine.evaluate` (`ExactEngine.kt:40`).

**Forbidden-dependency proof (EXEC, source scan of `math/`):** no Android, AndroidX, Compose, Room, network, SQL, serialization, `Double`, `Float`, `Math.pow`, `eval` or script engine. The only reflective reference in main sources is the `BigInteger` subclass check (`Rational.kt:78`). Main-source `java.*` imports: `BigDecimal`, `BigInteger`, `RoundingMode`, `Collections`, `Locale`.

## 7. Grammar `P03-EBNF-1`

```
expr       ::= add_expr
add_expr   ::= mul_expr (('+' | '-') mul_expr)*
mul_expr   ::= unary_expr (('*' | '/') unary_expr)*
unary_expr ::= ('+' | '-') unary_expr | power_expr
power_expr ::= atom ('^' unary_expr)?
atom       ::= INTEGER | DECIMAL | '(' expr ')'
INTEGER    ::= [0-9]+
DECIMAL    ::= [0-9]+ '.' [0-9]+
```

- **Supported:** integers, decimals, `+ - * / ^`, prefix signs, parentheses. `^` is right-associative and binds tighter than a prefix sign.
- **Unsupported, reported with a span:** names and functions, constants, `% ! =`, `,`, scientific notation, implicit multiplication, grouping separators, locale digits, `.5` and `5.`.
- **Normalisation:** none beyond three one-to-one aliases (`−` U+2212, `×` U+00D7, `÷` U+00F7). Whitespace U+0009–U+000D and U+0020 only.
- **Spans:** half-open UTF-16 offsets into the raw input; 1-based line and column; CR LF is one break; tabs not expanded. Parentheses are recorded on the node they enclose (D-20).
- **Parser:** iterative shunting-yard (`TreeBuilder.kt:35`); node kinds `IntegerLiteral`, `DecimalLiteral`, `UnaryOp`, `BinaryOp`.
- **Exponent semantics:** evaluate the exponent, require denominator 1, require magnitude ≤ 1000 before any `Int` conversion, predict size, square-and-multiply; a negative exponent takes the reciprocal. `0^0` and `0^-n` are `UNDEFINED`; `2^0.5` is `UNSUPPORTED`.

## 8. Canonical rational

`class Rational private constructor(numerator, denominator)` with factories `of(BigInteger, BigInteger)` and `of(Long, Long = 1)` (`Rational.kt:21–71`). Not a data class.

| Invariant | Meaning | Enforced / tested |
|---|---|---|
| R1–R4 | denominator non-zero and positive; coprime; zero is 0/1 | `init`, `Rational.kt:25–30`; `RationalNormalizationTest`, `RationalConstructionTest` |
| R5 | signum lies in {−1, 0, 1} | tautological for `BigInteger`; documented, not offered as evidence |
| R5' | the numerator carries the sign, matching the independently computed sign, including reciprocals and negative powers | `RationalNormalizationTest`, `NegativeExponentTest`, `negativeOddPowerKeepsItsSign` |
| R6, R7 | equality iff components are equal; consistent `hashCode` | `RationalEqualityTest` |

**Bypass proof** (`RationalConstructionTest`): no generated `copy`/`component` method; fields private and final; only synthetic constructors are JVM-public; every declared constructor, invoked reflectively, rejects non-canonical components; `BigInteger` subclasses are refused. Hostile in-process reflection that writes private fields is outside what a JVM class can prevent.

| Theorem | Statement | Proof sketch at | Tests |
|---|---|---|---|
| T1 | one canonical pair per value | `Rational.kt` class comment | normalisation, equality |
| T2 | cross-cancelled product is reduced | `ExactArithmetic.multiply` | arithmetic, property, differential, trace |
| T3 | LCM sum needs one more reduction by g only | `ExactArithmetic.sum` | arithmetic, property, differential, trace |
| T4 | powers of coprime integers are coprime | `ExactArithmetic.power` | negative exponent, boundary, limits |
| T5 | reciprocal stays reduced with positive denominator | `ExactArithmetic.divide` | negative exponent, arithmetic, trace |
| T6 | negative power = reciprocal of positive power | `ExactArithmetic.power` | negative exponent, trace |
| T7 | unary signs compose by parity | `Evaluator.unary` | `UnarySignTest`, trace |
| T8 | finite decimal iff denominator is 2^i·5^j | `Renderer.decimal` | `DecimalConversionTest`, limits |

The sketches are comments, not machine-checked proofs, and tests do not prove them.

**Rendering:** `n` when the denominator is 1, else `n/d` (at most 4,936 characters). A decimal is produced only on request and only when T8 allows; otherwise `UNSUPPORTED`. Never rounded, never switched silently.

## 9. Resource budgets

Production defaults are maxima; a caller may only lower them (`Budget.kt`). "Lowered" means the boundary test uses a reduced budget.

| Budget | Maximum | Enforced | Boundary test | At production maxima |
|---|---|---|---|---|
| input units | 4096 | `ExpressionParser.kt:45`, before lexing | `ParserLimitTest` 4096/4097 | reachable |
| digits per literal | 1024 | lexer | 1024/1025 | reachable |
| exponent magnitude | 1000 | `ExactArithmetic.boundedExponent` | 1000/1001 | reachable |
| tokens | 2048 | lexer | 2048/2049 | reachable |
| parenthesis depth | 64 | `TreeBuilder.open` | 64/65 | reachable |
| tree depth / nodes | 4096 / 4096 | `TreeBuilder.admit`, `nextIndex` | lowered | dominated by the token cap (INFERRED) |
| component bit length | 8192 | prediction before product and power, check after | (1/512)^910 / ^911 | reachable |
| operations | 10,000 | `chargeOperation` | lowered | no witness built; reachability **UNCONFIRMED** |
| iterations | 100,000 | `iterate` | lowered | dominated by input and tree caps (INFERRED) |
| verification checks | 10,000 | `IndependentVerifier.exhausted` | lowered | unreachable: at most 4,097 checks (INFERRED) |
| result units | 8192 | `Renderer.requireFits` | 1/2^8191 as decimal | reachable for decimals only |
| trace steps | 1024 | `TraceAssembler.assemble` | 1024/1025 | reachable |
| trace payload | 65,536 | same, before a step is kept | lowered 36/35, 68/67 | tested with lowered caps only |
| deadline | 5000 ms | every checkpoint and a final one | injected clock, wrap-around | reachable |

- **Deviations from the original numbers:** only the two ratified ones, D-03 (tree depth 4096) and D-33 (payload cap).
- **Clocks and cancellation:** elapsed time is a subtraction of monotonic readings (`InvocationContext.kt:68`); the only wall-clock value is the optional cancellation timestamp supplied by the caller's token. Cancellation is tested before the deadline and before reporting any limit; `ExactEngine.settle` applies both once more before returning.
- **What iterations count:** passes of lexing, parsing, evaluation, decimal-factor and trace loops. Operations count arithmetic nodes and square-and-multiply steps. The verifier has its own counter and shares the deadline and cancellation.
- **Pre-allocation:** a product or power that certainly exceeds the cap is refused before it is built. Addition and subtraction first build cross products of at most about twice the cap (bounded by the operands), because opposite signs can cancel, and then check the result.
- **Not bounded:** individual JDK `BigInteger` calls cannot be interrupted; there is no heap budget (O-1).

## 10. Verification and trace

**Verification record** (`Verification.kt`): disposition, scope, per-check method/operation/span/passed, limitations, assumptions, versions. A `VERIFIED_EXACT` record cannot be constructed without full-expression scope, only passing checks and at least one independent check.

| Outcome | `OPTIONAL` | `REQUIRED` |
|---|---|---|
| all checks pass | value, `VERIFIED_EXACT` | same |
| any check fails | `ERROR` / `VERIFY_MISMATCH`, no value | same |
| verifier budget exhausted | value, `NOT_CHECKED` with diagnostic | `INCONCLUSIVE`, no value |

**Coverage map** (`IndependentVerifier.kt`; negative tests in `VerificationFailureTest`):

| Operation | Runtime check | Failure test |
|---|---|---|
| integer literal | digits re-read by Horner's scheme | `wrongIntegerLiteralIsDetected` |
| decimal literal | digits over 10^places | `wrongDecimalConversionIsDetected` |
| unary minus / plus | integer equation | `droppedNegationIsDetected` (plus shares the code; no dedicated test) |
| add, subtract, multiply | unreduced formula, cross-multiplied | `wrongSum…`, `wrongDifference…`, `wrongProduct…` |
| divide | same, and divisor non-zero | `invertedQuotientIsDetected` |
| power | JDK `pow` after a size bound | `wrongPower…`, `wrongSignOfANegativePower…` |
| canonical published value | equals root and reduced | `publishedValueMustBeTheRootValue` |
| whole result | all of the above | `disagreementThroughTheEngineHidesTheCandidate`, unavailable and broken-verifier tests |

**Scope of the claim.** `VERIFIED_EXACT` covers every value of the parsed tree. It does **not** re-check parsing: the verifier shares the tree and `BigInteger`, and the record says so. Parsing is covered only by development tests (precedence shapes and the Python oracle). This is a check, not a proof.

**Trace** (`Trace.kt`, `TraceAssembler.kt`): step index, rule id and version, operands (value, span, producing step), result, span, conditions, assumptions, verification disposition/method/scope, limitations, exactness. Built only from the evaluator's execution events. A trace is complete or absent. Rules (version 1): `decimal.to-rational`, `T7.unary-plus`, `T7.unary-minus`, `T3.add-lcm`, `T3.subtract-lcm`, `T2.multiply-cross-cancel`, `T5.divide-by-reciprocal`, `T4.power-positive`, `T6.power-negative`, `power.zero-exponent`, `power.zero-base`. Conditions: `DIVISOR_NONZERO`, `BASE_NONZERO`, `EXPONENT_IS_BOUNDED_INTEGER`. Assumption and limitation lists are empty in P03.

- Step values are asserted against hand-written expectations (`TraceIntegrityTest`).
- Payload units: 16 per step, 4 per condition, 4 per operand (plus its estimated length if no earlier step produced it), plus the result's estimated length. It is not a heap measurement.
- Immutability: every list in results, records, steps and diagnostics is a defensive unmodifiable copy (`Immutability.kt`); tests mutate the originals and try to mutate the exposed lists.

## 11. Tests, sensitivity, performance

### 11.1 Final run (EXEC)

`… <flags of item 4> --rerun-tasks :math:contracts:test :math:parser:test :math:engine-exact:test :app:testDebugUnitTest :app:testReleaseUnitTest` — 18:18:40Z–18:19:14Z, **exit 0**, 62/62 tasks executed, no `FAILED` and no compiler warning.

- Math: **696** cases (contracts 62, parser 101, engine 533), 0 failed, 0 skipped.
- App: `testDebugUnitTest` 23/0/0 and `testReleaseUnitTest` 23/0/0 (BuildConfig 3, Manifest 3, merged-manifest security 10, resources and theme 7).
- `:app:lintDebug` (18:11:31Z–18:11:57Z, exit 0): 0 errors, 2 warnings (`OldTargetApi`, `MissingApplicationIcon`), as in Mission 04.

| Category | Floor | Passed | Category | Floor | Passed |
|---|--:|--:|---|--:|--:|
| Rational invariants | 20 | 35 | Resource limits | 15 | 34 |
| Equality/hashCode | 10 | 12 | Cancellation | 5 | 6 |
| Exact arithmetic | 40 | 56 | Source spans | 10 | 14 |
| Decimal conversion | 15 | 18 | Diagnostics | 15 | 18 |
| Precedence | 15 | 18 | Verification failure | 10 | 18 |
| Associativity | 10 | 12 | Trace integrity | 10 | 15 |
| Parentheses | 10 | 12 | Property | 100 | 121 |
| Unary signs | 15 | 17 | Metamorphic | 30 | 38 |
| Negative exponents | 10 | 12 | Adversarial/boundary | 40 | 74 |
| Division by zero, 0^0 | 10 | 12 | Differential Python oracle | 50 | 121 |
| Invalid expressions | 25 | 33 | **Total** | **465** | **696** |

Each case has one primary category, assigned by test class. Counts come from JUnit XML.

### 11.2 Other runs (EXEC)

| Run | Time (Z) | Outcome |
|---|---|---|
| A `:help` | 17:08:11–17:08:36 | exit 0 |
| B1 contracts red / B2 green | 17:20:27 / 17:22:51 | 41 of 45 failed / pass |
| B3 parser red / B4 green | 17:24:44 / 17:25:54 | 100 of 100 failed / pass |
| B5 engine red / B6 green | 17:31:41 / 17:35:24 | 512 of 516 failed / pass |
| B7 `--write-locks` | 17:36:22 | pass |
| B8 self-review red / B9 green | 17:37:23 / 17:38:01 | 2 expected failures / pass |
| B10 app variant red | 17:39:00 | 1 expected failure per variant |
| B11 dependency report | 17:39:57 | exit 0 |
| performance | 17:47:42–17:48:13 | exit 0 |
| earlier full passes | 17:48, 17:54, 17:57–18:00, 18:13, 18:15 | exit 0, as tests were added |

Red and mutant runs used `--continue`. Same-named later runs overwrote some logs.

### 11.3 Targeted fault sensitivity (17:41:31Z–17:47:26Z)

One deliberate fault at a time in mission-owned source; each file restored from its original bytes and hash-checked by the script.

| Mutant | Fault | Failed tests |
|---|---|---|
| M1 | power made left-associative | 15 |
| M2 | prefix sign binds tighter than power | 21 |
| M3 | coprimality guard removed | 1 |
| M4 | zero divisor not detected | 19 |
| M5 | exponent cap off by one | 3 |
| M6 | power-size prediction removed | **0, then 1** after adding `aHopelessPowerIsRefusedBeforeItsFirstMultiplication` |
| M7 | failed verification accepted | 1 |
| M8 | checkpoint ignores cancellation | 4 |
| M9 | trace operand shows the wrong value | 5 |
| M10 | valueless result may carry a trace | 1 |

These are chosen probes, not a mutation score.

### 11.4 Host performance baseline

Java 17.0.18, Windows 11 amd64, 12 processors, max heap 4,112,515,072 B, 2,000 warm-up and 1,000 measured runs, `System.nanoTime`.

| Workload | Trace | State | Median µs | p95 µs | Max µs | Bytes/run |
|---|---|---|--:|--:|--:|--:|
| short arithmetic | none | EXACT | 9.0 | 11.4 | 246.2 | 11,176 |
| short arithmetic | optional | EXACT | 11.3 | 16.1 | 89.5 | 12,744 |
| 1000-term chain | none | EXACT | 1162.0 | 1368.5 | 2664.2 | 3,892,248 |
| 1000-term chain | optional | EXACT | 1300.4 | 1541.8 | 2859.9 | 4,490,192 |
| power near bit limit | none | EXACT | 123.6 | 156.4 | 982.3 | 146,856 |
| power near bit limit | optional | EXACT | 105.4 | 121.3 | 219.8 | 148,270 |
| 100 open parentheses | none | RESOURCE_LIMIT | 8.5 | 10.2 | 21.4 | 14,501 |
| 4096 dense characters | none | RESOURCE_LIMIT | 100.9 | 113.0 | 982.4 | 247,152 |
| non-ASCII symbol | none | ERROR | 1.4 | 2.0 | 13.3 | 856 |

Single host, no thresholds, allocation is a proxy. It says nothing about Android. The harness was an ignored init script and source directory under `tmp/mission06/`.

## 12. Differential and property evidence

- Seed `0x5EED` (24301), `java.util.Random`.
- **Properties:** 10 seeded triples (numerator `nextLong()`, denominator `(nextLong() ushr 1) + 1`) plus 2 edge triples, under 10 laws; SHA-256 of the canonical triples `497c817b09e25e549e5d840542ad9e67ee99af2aaa2f2ca7772b2c833c5c0aff`.
- **Oracle:** `python math/engine-exact/src/test/python/generate_fraction_vectors.py` — 120 random derivations of the grammar, depth ≤ 3, precedence from Python's `ast` (nothing executed), arithmetic from `fractions.Fraction`; 21 rows are undefined; every generated row is kept. Vector file SHA-256 `13c4fa479a3d72101fd01da57bc0bca07f398e696212111ef12b342fc3abb170`. Regenerated at 18:14Z with identical hashes.
- **Mismatches:** 0.
- **Independence:** the oracle shares no code with the engine and re-implements `java.util.Random`, so the property fingerprint is computed twice. Both sides rest on the same gcd-reduction mathematics.
- **Commutativity (D-09):** swapping addends changes neither value nor canonical representation (`MetamorphicTest`, `PropertyTest`).

## 13. Legacy audit mapping

From `docs/audits/INITIAL_BASELINE_AUDIT.md`. The legacy prototype is unchanged; **no legacy defect is claimed fixed**. "P03" below means the new kernel has the stated behaviour, tested. T20, T21 and T23 do not exist in the audit; T9b and T9c appear only as evidence under M-01. `EAT` = `ExactArithmeticTest.kt`.

| ID | Legacy case | Disposition and evidence |
|---|---|---|
| T1 | 2+3 | P03: EAT:68 |
| T2 | 1000×1000+1 | P03: EAT:20 |
| T2b | 1000×1000 (grouped display) | P03 value: EAT:69; display P04 |
| T3 | 2÷3×3 | P03: EAT:19 |
| T4 | 2+5 sin | P05 (functions); pending-operator state P04 |
| T5, T5b | 2+π, 2+π+3 | P05 (constants) |
| T6 | DEG sin/cos/tan | P05 |
| T7 | 0.1+0.2 | P03: EAT:17 |
| T8 | 1÷0 | P03: `DivisionByZeroTest` |
| T9, T9b, T9c | factorials | P05; P03 reports `!` as unsupported (`InvalidExpressionTest`) |
| T10 | keyboard `^ ( )` | Grammar P03 (`ParenthesesTest`, `AssociativityTest`); keyboard P04 |
| T11, T12 | percent | P04 semantics; P03 reports `%` as unsupported |
| T13 | display formatting | P04 (formatting); P03 values are typed, never re-parsed text |
| T14 | memory after reload | P04 |
| T15, T16 | history XSS, corrupt storage | P04; the kernel renders and stores nothing |
| T17 | operator after error | P03 failures carry no value (`ContractInvariantTest`); recovery P04 |
| T18 | keyboard minus | P04; unary minus in the grammar is P03 (`UnarySignTest`) |
| T19 | 200-digit entry | P03 budgets (cap 1024, `AdversarialBoundaryTest`); entry UI P04 |
| T22 | 5−8, ×2 | P03 values: EAT:70–71; chaining state P04 |
| T24 | sin 180° | P05 |
| T25 | 1/x on 0 | P03: `DivisionByZeroTest`; key P04 |
| T26 | log(−1), ln 0, √−1 | P05 |
| T27 | recall formatted value | P04 state |
| T28 | 2^3 | P03: EAT:72 |
| T29 | 2+3+4 | P03 value: EAT:73; display P04 |
| T30 | chaining display | P04 |
| T31 | 10^x, 1/x, x², x³, √ | P03 powers and quotient: EAT:74–76, 72; √ and keys P04/P05 |
| T32 | history cap | P04 |
| T33 | 9999+1+1 | P03: EAT:77 |
| T34 | keyboard | P04 |
| PY-T1–T4 | Python operations | Legacy reference; equivalent arithmetic P03 |
| PY-T5 | Python crash on `abc` | Kernel returns a typed diagnostic (`InvalidExpressionTest`) |

| Finding | Disposition |
|---|---|
| C-01 formatted text as state | P03 portion: typed `Rational` values only. State, history, display: P04 |
| C-02 pending operation lost | P03 parses whole expressions; input state P04, unary functions P05 |
| H-01 keyboard | P04 |
| H-02 stored XSS | P04 (native rendering and validated storage); not a kernel concern |
| H-03 trigonometry | P05 |
| H-04 percent | P04; P03 rejects `%` |
| H-05 no parser | P03 (`:math:parser`) |
| M-01 factorial | P05 |
| M-02 error as operand | P03 value-less failures; recovery P04 |
| M-03, M-04 storage, memory | P04 |
| M-05 web fonts | Not applicable to the native app; kernel has no network |
| M-06 precision | P03 exact values and declared representation; approximate formatting P05 |
| M-07 accessibility | P04, P13 |
| M-08 no input guard | P03 budgets |
| M-09 service worker | Not applicable (web) |
| M-10 no tests | Kernel has tests; legacy still has none |
| M-11 i18n/RTL | P04, P13 |
| L-01, L-03, L-04, L-05, L-07 | P04 |
| L-02, L-08 fonts, marketing | Not applicable to the kernel |
| L-06 Python crash | Legacy script untouched |
| P-01 no `eval` (positive) | Preserved (item 6) |
| P-02, P-03, P-05 no secrets, no network, no account (positive) | Preserved: the kernel has none (item 6) |
| P-04 UI concept inventory (positive) | P04 design input |

## 14. Dependencies

No new external dependency. Runtime: `kotlin-stdlib:2.1.0`, `org.jetbrains:annotations:13.0`; tests add `junit:4.13.2`, `hamcrest-core:1.3` — all already pinned, licences as recorded in the register. Three new `gradle.lockfile` files; `verification-metadata.xml`, app and settings lockfiles and the version catalog unchanged; strict verification passed in every run.

**D-44 (EXEC):** cached `kotlin-gradle-plugin-2.1.0-gradle85.jar` SHA-256 `caafc71157634bf7864f44026f5a63d256881c1cd9711456325266a53bafe728` and `.module` `0a846b51225d2a0443f005316cbb1318591f5855ae6e955f7860c25bee9d2b17` equal the pins; the jar declares `org.jetbrains.kotlin.jvm`. Applied by `pluginManager.apply` with no version and no marker pin.

## 15. Storage

| | 17:05:17Z | 18:16:17Z | Change |
|---|--:|--:|--:|
| C: free (B) | 13,855,432,704 (12.904 GiB) | 11,907,137,536 (11.089 GiB) | −1,948,295,168 |
| D: free (B) | 96,458,358,784 (89.834 GiB) | 96,428,142,592 (89.806 GiB) | −30,216,192 |

Totals: C: 235,956,858,880 B; D: 274,903,068,672 B. Known causes on D: Gradle cache (+4.95 MB) and project build outputs. The C: decrease is **mostly unattributed** (the pagefile, this tool's session files and other applications are possible causes; not established). No download of a tool or dependency, emulator, image or duplicate toolchain.

## 16. Commits and publication

| Commit | Tree | Subject |
|---|---|---|
| `b5c0be310ac7c557dd54509a6c90ba4bf02b0025` | `ba383b41b786` | feat(math): add exact rational values and typed computation contracts |
| `a1dd2c4949d4aec82309fbf90d47bd0659bceaba` | `c63e7fb01011` | feat(math): add bounded iterative expression parser |
| `323ee0df47ffeeceb75a210b1901458a9d4aa4d7` | `ae922bc7ad67` | feat(math): add exact evaluation, verification and trace |
| `5f60475838930234d69e22c820304cc64ead8033` | `aa87e11ea324` | test(app): check BuildConfig against the variant under test |
| `779adde845dab959e99c7ef36920745950ab3923` | `8174db8197d9` | test(math): add large-prime canonicalization and sum fixtures |
| `3e107acab81adceee7b56e6d633e138ecfdd84c5` | `9e865269fba6` | test(math): pin the default trace step cap in every trace mode |
| `8bac1039eac760980b4dc8cafb1c939aa7fcb83a` | `82d5236f51da` | test(math): assert declared-only result states are never produced |
| `a0bced5d21cc3424f13e75eae6c71c39cf5b467d` | `2124a31291f2` | docs(math): record theorem proof sketches and budget rationale |
| `e60d8b1cad41fa71cf95a8818966b24f13c9b609` | `73545c7fc3ee` | test(math): cover the mandatory one-million exponent input |
| `001ec0eed915cbc54184cef492d19c0d3a7e94cb` | `92cf37db8663` | test(math): pin the legacy audit arithmetic as regression cases |

Plus the documentation commit containing this report. Paths were staged explicitly. The first two commits were not built in isolation (their intermediate `settings.gradle.kts` was written directly to the index), and the third is large though single-purpose. Final local and remote HEAD and tree, and the push result, are reported in the external handoff (D-31: a file cannot contain its own commit hash). At 18:16Z the remote was still `4b1a41d1e7359149fda59c891dd9cab63aa1a6c1`.

Legacy blobs at report time equal the baseline: `app.js` `b46e2b26…`, `index.html` `afdb88f1…`, `styles.css` `baae9812…`, `Untitled-1.py` `a4911fb9…`; SHA-256 also unchanged. Manifest and app runtime sources unchanged. Touched files: **Annex I**.

## 17. GitHub Actions (EXEC, 17:55Z)

Repository Actions permission `enabled: false`; 0 workflows; 0 runs; 0 tracked files under `.github`. No workflow was added, enabled or dispatched.

## 18. Open findings, limitations, deferrals

- Open items: O-1 to O-4 (item 2).
- Declared and never produced: states `APPROXIMATE`, `CONDITIONALLY_VALID`, `NO_SOLUTION`, `INFINITE_SOLUTIONS`; diagnostics `ARITH_OVERFLOW_LIMIT`, `VERIFY_INCONCLUSIVE`, `VERIFY_NOT_RUN`, `TRACE_ORIGIN_INVALID`.
- Budgets apply to every intermediate value, so an expression whose intermediate exceeds 8192 bits is refused even if its final value would fit.
- A 1000-term chain allocates about 3.9 MB per evaluation.
- JVM `Error`s such as out-of-memory are not caught.
- Deferred: Arabic-Indic input (P04); functions, constants, angle modes, approximate engine, scientific notation, implicit multiplication (P05); n-ary tree (P06) — F-141 to F-146.
- **API 24 review (SRC, INFERRED):** runtime code uses `BigInteger`, `BigDecimal`, `RoundingMode`, collections, `Locale` and `System.nanoTime`, all present from API 1; `removeAt` is used where `removeLast` would bind to a newer method. No Android lint runs on the JVM modules.
- **Physical Android runtime and performance: NOT RUN.** No device action and no new APK.

## 19. Continuity

`docs/continuity/CALCULATOR_CONTINUE_CHAT.md`, final heading `## CURRENT RESUME HERE`. Last verified remote checkpoint before publication: `4b1a41d1…`; last local commit before the documentation commit: `001ec0ee…`. Starting point: independent review of this report against the pushed commits.

## 20. Next proposed mission (not authorised, not executed)

**CAL-SOVEREIGN-EVERYDAY-CALCULATOR-07 (P04, first slice):** a Compose screen over `ExactEngine` for expression entry and keypad, typed result and diagnostic rendering, evaluation off the main thread with cancellation, TalkBack semantics, and physical-device smoke. History, memory, undo and RTL follow in later slices. Depends on: independent acceptance of Mission 06, a ruling on O-1, the P04 roadmap prerequisites (working-title decision, design tokens) and Director authorisation. The CVE-2026-53914 acceptance covers Mission 06 only, so any later build needs a new disposition first.

---

## Annex A — build-tool advisories per record

Records as retrieved from OSV; components and reachability are in the dependency register.

| Component | Advisory | GitHub severity | CVSS vector(s) as published | Published |
|---|---|---|---|---|
| `guava:32.0.1-jre` | GHSA-xxph-c9ww-hj94 | HIGH | `CVSS:3.1/AV:N/AC:H/PR:N/UI:N/S:U/C:N/I:N/A:H`<br>`CVSS:4.0/AV:N/AC:L/AT:P/PR:N/UI:N/VC:N/VI:N/VA:H/SC:N/SI:N/SA:N` | 2026-10-27 |
| `protobuf-java:3.22.3` | GHSA-735f-pc8j-v9w8 | HIGH | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:H`<br>`CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:N/VI:N/VA:H/SC:N/SI:N/SA:N` | 2024-09-19 |
| `commons-io:2.13.0` | GHSA-78wr-2p64-hpwj | HIGH | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:H`<br>`CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:N/VI:N/VA:H/SC:N/SI:N/SA:N` | 2024-10-03 |
| `netty-codec:4.1.93.Final` | GHSA-3p8m-j85q-pgmj | MODERATE | `CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:N/VI:N/VA:L/SC:N/SI:N/SA:N` | 2025-09-03 |
| `netty-codec:4.1.93.Final` | GHSA-558v-64gr-wgg4 | HIGH | `CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:N/VI:N/VA:H/SC:N/SI:N/SA:N` | 2026-07-22 |
| `netty-codec:4.1.93.Final` | GHSA-mj4r-2hfc-f8p6 | HIGH | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:H` | 2026-05-07 |
| `netty-codec-http:4.1.93.Final` | GHSA-38f8-5428-x5cv | MODERATE | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:L/I:L/A:N` | 2026-05-07 |
| `netty-codec-http:4.1.93.Final` | GHSA-4mp9-239f-g9hg | MODERATE | `CVSS:4.0/AV:N/AC:H/AT:N/PR:N/UI:N/VC:N/VI:N/VA:N/SC:L/SI:L/SA:N` | 2026-07-22 |
| `netty-codec-http:4.1.93.Final` | GHSA-57rv-r2g8-2cj3 | HIGH | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:L/I:L/A:L` | 2026-05-07 |
| `netty-codec-http:4.1.93.Final` | GHSA-5jpm-x58v-624v | MODERATE | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:L` | 2024-03-25 |
| `netty-codec-http:4.1.93.Final` | GHSA-6cqp-g7gg-8hr5 | MODERATE | `CVSS:3.1/AV:N/AC:L/PR:N/UI:R/S:U/C:N/I:H/A:N` | 2026-07-22 |
| `netty-codec-http:4.1.93.Final` | GHSA-6jqx-86gh-f27w | HIGH | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:H` | 2026-07-22 |
| `netty-codec-http:4.1.93.Final` | GHSA-84h7-rjj3-6jx4 | MODERATE | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:L/I:L/A:N` | 2025-12-15 |
| `netty-codec-http:4.1.93.Final` | GHSA-8c42-7qj2-3j46 | MODERATE | `CVSS:3.1/AV:N/AC:H/PR:N/UI:N/S:U/C:H/I:L/A:N` | 2026-08-17 |
| `netty-codec-http:4.1.93.Final` | GHSA-f6hv-jmp6-3vwv | HIGH | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:H` | 2026-05-07 |
| `netty-codec-http:4.1.93.Final` | GHSA-fghv-69vj-qj49 | LOW | not stated | 2025-09-04 |
| `netty-codec-http:4.1.93.Final` | GHSA-gcjf-9mgh-3p7g | MODERATE | `CVSS:3.1/AV:A/AC:L/PR:L/UI:N/S:U/C:N/I:H/A:N` | 2026-07-22 |
| `netty-codec-http:4.1.93.Final` | GHSA-hvcg-qmg6-jm4c | MODERATE | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:L/A:N` | 2026-06-15 |
| `netty-codec-http:4.1.93.Final` | GHSA-jppx-w49h-x2qq | HIGH | `CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:N/VI:N/VA:H/SC:N/SI:N/SA:N` | 2026-07-22 |
| `netty-codec-http:4.1.93.Final` | GHSA-m4cv-j2px-7723 | MODERATE | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:L/A:L` | 2026-05-07 |
| `netty-codec-http:4.1.93.Final` | GHSA-mvh2-crg5-v77c | HIGH | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:H` | 2026-07-22 |
| `netty-codec-http:4.1.93.Final` | GHSA-pwqr-wmgm-9rr8 | HIGH | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:H/A:N` | 2026-03-26 |
| `netty-codec-http:4.1.93.Final` | GHSA-q4f6-jm68-57ww | MODERATE | `CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:N/VI:N/VA:L/SC:N/SI:N/SA:N` | 2026-07-22 |
| `netty-codec-http:4.1.93.Final` | GHSA-v8h7-rr48-vmmv | MODERATE | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:L/A:N` | 2026-05-05 |
| `netty-codec-http:4.1.93.Final` | GHSA-xxqh-mfjm-7mv9 | MODERATE | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:C/C:N/I:L/A:N` | 2026-05-07 |
| `netty-codec-http2:4.1.93.Final` | GHSA-563q-j3cm-6jxm | MODERATE | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:L`<br>`CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:N/VI:N/VA:L/SC:N/SI:N/SA:N` | 2026-06-15 |
| `netty-codec-http2:4.1.93.Final` | GHSA-5x3r-wrvg-rp6q | MODERATE | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:L` | 2026-06-08 |
| `netty-codec-http2:4.1.93.Final` | GHSA-93wv-jw9v-4972 | HIGH | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:H` | 2026-07-31 |
| `netty-codec-http2:4.1.93.Final` | GHSA-c2gf-v879-257j | MODERATE | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:L` | 2026-06-11 |
| `netty-codec-http2:4.1.93.Final` | GHSA-c69g-56f8-xwqj | MODERATE | `CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:N/VI:N/VA:N/SC:L/SI:L/SA:N` | 2026-07-22 |
| `netty-codec-http2:4.1.93.Final` | GHSA-f6hv-jmp6-3vwv | HIGH | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:H` | 2026-05-07 |
| `netty-codec-http2:4.1.93.Final` | GHSA-prj3-ccx8-p6x4 | HIGH | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:H`<br>`CVSS:4.0/AV:N/AC:L/AT:P/PR:N/UI:N/VC:N/VI:N/VA:H/SC:N/SI:N/SA:N` | 2025-08-13 |
| `netty-codec-http2:4.1.93.Final` | GHSA-w9fj-cfpg-grvv | HIGH | `CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:N/VI:N/VA:H/SC:N/SI:N/SA:N` | 2026-03-26 |
| `netty-codec-http2:4.1.93.Final` | GHSA-xpw8-rcwv-8f8p | HIGH | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:H` | 2023-10-10 |
| `netty-common:4.1.93.Final` | GHSA-389x-839f-4rhx | MODERATE | `CVSS:3.1/AV:L/AC:L/PR:L/UI:N/S:U/C:N/I:N/A:H` | 2025-02-10 |
| `netty-common:4.1.93.Final` | GHSA-xq3w-v528-46rv | MODERATE | `CVSS:3.1/AV:L/AC:L/PR:L/UI:N/S:U/C:N/I:N/A:H`<br>`CVSS:4.0/AV:L/AC:L/AT:N/PR:L/UI:N/VC:N/VI:N/VA:H/SC:N/SI:N/SA:N/E:P` | 2024-11-12 |
| `netty-handler:4.1.93.Final` | GHSA-3qp7-7mw8-wx86 | HIGH | `CVSS:3.1/AV:N/AC:H/PR:N/UI:N/S:U/C:H/I:H/A:H` | 2026-06-08 |
| `netty-handler:4.1.93.Final` | GHSA-4g8c-wm8x-jfhw | HIGH | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:H` | 2025-02-10 |
| `netty-handler:4.1.93.Final` | GHSA-6mjq-h674-j845 | MODERATE | `CVSS:3.1/AV:N/AC:L/PR:L/UI:N/S:U/C:N/I:N/A:H` | 2023-06-20 |
| `netty-handler:4.1.93.Final` | GHSA-c4c3-7fpv-j4q5 | CRITICAL | `CVSS:4.0/AV:N/AC:L/AT:P/PR:N/UI:N/VC:H/VI:H/VA:N/SC:N/SI:N/SA:N` | 2026-09-08 |
| `netty-handler:4.1.93.Final` | GHSA-c653-97m9-rcg9 | HIGH | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:N/A:N` | 2026-06-15 |
| `netty-handler:4.1.93.Final` | GHSA-fccg-mwvh-qqg4 | MODERATE | `CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:N/VI:N/VA:L/SC:N/SI:N/SA:N` | 2026-09-08 |
| `netty-handler:4.1.93.Final` | GHSA-x4gw-5cx5-pgmh | HIGH | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:H` | 2026-06-08 |
| `netty-handler-proxy:4.1.93.Final` | GHSA-45q3-82m4-75jr | LOW | `CVSS:4.0/AV:N/AC:L/AT:P/PR:N/UI:N/VC:N/VI:L/VA:N/SC:N/SI:N/SA:N/E:P/CR:X/IR:X/AR:X/MAV:X/MAC:X/MAT:X/MPR:X/MUI:X/MVC:X/MVI:X/MVA:X/MSC:X/MSI:X/MSA:X/S:X/AU:X/R:X/V:X/RE:X/U:X` | 2026-05-07 |
| `commons-compress:1.21` | GHSA-4265-ccf5-phj5 | MODERATE | `CVSS:3.1/AV:L/AC:L/PR:N/UI:R/S:U/C:N/I:N/A:H`<br>`CVSS:4.0/AV:L/AC:L/AT:N/PR:N/UI:A/VC:N/VI:N/VA:H/SC:N/SI:N/SA:N` | 2024-02-19 |
| `commons-compress:1.21` | GHSA-4g9r-vxhx-9pgx | MODERATE | `CVSS:3.1/AV:L/AC:H/PR:N/UI:N/S:C/C:N/I:N/A:H` | 2024-02-19 |
| `httpclient:4.5.6` | GHSA-7r82-7xv7-xcpj | MODERATE | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:L/A:N` | 2021-06-03 |
| `jose4j:0.9.5` | GHSA-3677-xxcr-wjqv | HIGH | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:H` | 2025-12-17 |
| `bcpkix-jdk18on:1.77` | GHSA-4cx2-fc23-5wg6 | MODERATE | `CVSS:4.0/AV:N/AC:L/AT:P/PR:N/UI:N/VC:N/VI:N/VA:L/SC:N/SI:N/SA:N/S:P/R:U/RE:M/U:Amber` | 2025-08-13 |
| `bcpkix-jdk18on:1.77` | GHSA-wg6q-6289-32hp | MODERATE | `CVSS:4.0/AV:N/AC:L/AT:P/PR:N/UI:N/VC:L/VI:N/VA:N/SC:N/SI:N/SA:N/U:Green` | 2026-04-15 |
| `bcprov-jdk18on:1.77` | GHSA-4h8f-2wvx-gg5w | MODERATE | `CVSS:3.1/AV:N/AC:H/PR:N/UI:N/S:U/C:N/I:H/A:N` | 2024-05-03 |
| `bcprov-jdk18on:1.77` | GHSA-574f-3g2m-x479 | CRITICAL | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:N/A:N`<br>`CVSS:4.0/AV:L/AC:L/AT:N/PR:N/UI:N/VC:H/VI:H/VA:N/SC:H/SI:H/SA:N/RE:M/U:Red` | 2026-04-17 |
| `bcprov-jdk18on:1.77` | GHSA-67mf-3cr5-8w23 | MODERATE | `CVSS:4.0/AV:N/AC:L/AT:P/PR:N/UI:N/VC:N/VI:N/VA:L/SC:N/SI:N/SA:N/S:P/R:U/RE:M/U:Amber` | 2025-08-12 |
| `bcprov-jdk18on:1.77` | GHSA-8xfc-gm6g-vgpv | MODERATE | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:L` | 2024-05-14 |
| `bcprov-jdk18on:1.77` | GHSA-9pwp-9qqc-pr26 | CRITICAL | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:N`<br>`CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:H/VI:H/VA:N/SC:N/SI:N/SA:N/U:Amber` | 2026-08-03 |
| `bcprov-jdk18on:1.77` | GHSA-c3fc-8qff-9hwx | MODERATE | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:L/I:L/A:N`<br>`CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:L/VI:N/VA:N/SC:N/SI:N/SA:N/E:P/RE:M/U:Amber` | 2026-04-17 |
| `bcprov-jdk18on:1.77` | GHSA-m44j-cfrm-g8qc | MODERATE | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:L`<br>`CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:N/VI:N/VA:L/SC:N/SI:N/SA:N` | 2024-05-14 |
| `bcprov-jdk18on:1.77` | GHSA-p93r-85wp-75v3 | HIGH | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:N/A:N`<br>`CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:H/VI:H/VA:N/SC:H/SI:H/SA:N/E:U/S:P/AU:Y/U:Red` | 2026-04-17 |
| `bcprov-jdk18on:1.77` | GHSA-qp49-qgx5-5m26 | HIGH | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:H`<br>`CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:N/VI:N/VA:H/SC:N/SI:N/SA:N/U:Amber` | 2026-08-03 |
| `bcprov-jdk18on:1.77` | GHSA-v435-xc8x-wvr9 | MODERATE | `CVSS:3.1/AV:N/AC:H/PR:N/UI:N/S:U/C:H/I:N/A:N` | 2024-05-14 |
| `jdom2:2.0.6` | GHSA-2363-cqg2-863c | HIGH | `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:H` | 2021-07-27 |
| `kotlin-gradle-plugin:2.1.0` | GHSA-r937-wjx7-w2jp | MODERATE | `CVSS:3.1/AV:L/AC:H/PR:H/UI:N/S:C/C:H/I:L/A:L` | 2026-06-26 |

Rows: 62; distinct IDs: 61.

## Annex B — §16 mandatory inputs

| Input | Expected | Test |
|---|---|---|
| `0.1+0.2` `1/3` `2/3*3` `1000*1000+1` | 3/10, 1/3, 2, 1000001 | `ExactArithmeticTest` |
| `2+3*4` `(2+3)*4` `2^3^2` `-2^2` `(-2)^2` `2^-3` | 14, 20, 512, −4, 4, 1/8 | `ExactArithmeticTest` |
| `1/0` | `UNDEFINED ARITH_DIVISION_BY_ZERO` | `DivisionByZeroTest` |
| more than 64 nested parentheses | `LIMIT_NESTING` | `sixtyFiveParenthesesBreachNesting`, `aHundredOpeningParenthesesStopAtTheNestingCap` |
| `2^1000000` | `LIMIT_EXPONENT` | `powerOfOneMillionIsRefused` |
| cancellation during execution | `CANCELLED` | `cancellingAtAnyPollNeverYieldsAValue` |
| `2+` | `ERROR PARSE_INCOMPLETE_EXPR` | `DiagnosticsTest` |
| `sin(1)` | `UNSUPPORTED SEM_UNKNOWN_FUNCTION` | `DiagnosticsTest` |

All passed in the final run.

## Annex C — §17 adversarial outcomes

All passed in the final run. `ABT` = `AdversarialBoundaryTest`.

| Case | Outcome | Test |
|---|---|---|
| 100 open parentheses | `LIMIT_NESTING` | ABT |
| literal 1024 / 1025 digits; 5000 units | exact / `LIMIT_DIGITS` / `LIMIT_INPUT_LENGTH` | ABT |
| `2^999`, `2^1000` | exact | ABT |
| `2^1001`, `2^100000`, `2^(2^100)` | `LIMIT_EXPONENT` | `EngineLimitTest`, ABT |
| `(1/512)^910` / `^911` / `^1000` | exact / `LIMIT_BIT_LENGTH` / `LIMIT_BIT_LENGTH` | ABT |
| `(2/3)^10*(3/2)^10`; `(-2)^-3` | 1; −1/8 | ABT |
| `2^(1/2)`, `2^0.5`; `2^(4/2)` | unsupported; 4 | ABT |
| 65- and 1000-term sums; 100 and 1000 factors | exact | ABT |
| 50 and 201 unary signs; 1000-level power tower; 2000 signs | processed iteratively | ABT, `DeepTreeSafetyTest` |
| 4096 dense characters; 2048/2049 tokens | `LIMIT_TOKENS`; pass/refuse | ABT, `ParserLimitTest` |
| signed fraction of 4,936 and 4,935 characters | rendered whole | `RationalConstructionTest`, ABT |
| decimal at the bound; `1/2^8191` as decimal or fraction | rendered; `LIMIT_RESULT_SIZE`; exact fraction | `EngineLimitTest` |
| `1.` `1..2` `1.2.3` `.1` `2+3 4` empty, blank, lone `/ ^ )` | exact ids and spans | `InvalidExpressionTest` |
| `² √ π ∑`, Arabic-Indic, NBSP, BOM, zero-width, bidi, astral, lone surrogate | rejected with range | `HostileUnicodeTest` |
| aliases `−2 × 3 ÷ 2`; CR LF spans | −3; one break | ABT, `SourceSpanTest` |
| forced mismatch; unavailable; cancel in arithmetic and verification; deadline | as item 10; no value | `VerificationFailureTest`, `CancellationTest`, `EngineLimitTest` |
| 400 requests on 8 threads | identical values and dispositions | `oneEngineServesConcurrentRequests` |

## Annex D — §27 decision register

`✔` = implemented as ratified. Test names are in the math modules.

| D | State | Evidence |
|---|---|---|
| 01 | ✔ | `Rational.kt:21`; `RationalConstructionTest` |
| 02 | ✔ | item 8, R5 and R5' |
| 03 | ✔ | `Budget.kt`; `DeepTreeSafetyTest`, `ParserLimitTest` |
| 04 | ✔ | 8192 retained; 4,936/4,935 and decimal guard tests |
| 05 | ✔ | `inputLengthTakesPrecedenceOverDigitCount`; all digit characters counted |
| 06 | ✔ | `ExactArithmetic.boundedExponent`; `rootLikeExponent…`, `exponentThatReduces…` |
| 07 | ✔ | both components predicted with the lower bound m·(bits−1)+1, exact for powers of two; `EngineLimitTest` |
| 08 | ✔ | `ExactArithmetic.divide`; `NegativeExponentTest` |
| 09 | ✔ | item 12 |
| 10 | ✔ | `MathResult.WithoutValue`; `ContractInvariantTest` |
| 11 | ✔ | declared only; `RandomInputRobustnessTest` |
| 12 | ✔ | `VerificationRecord` invariants; structural check is a separate method |
| 13 | ✔ | logical counters plus monotonic deadline; `EngineLimitTest` clock tests |
| 14 | ✔ | ASCII `--` flags (item 4) |
| 15 | ✔ | path normalised, spelling kept |
| 16 | ✔ | four legacy identities (item 16) |
| 17 | ✔ | two severities recorded separately |
| 18 | ✔ | no earlier ruling existed (the contract asked only for an explicit diagnostic), so `0^0` is `UNDEFINED`; `DivisionByZeroTest` |
| 19 | ✔ | item 7; `HostileUnicodeTest`, `SourceSpanTest` |
| 20 | ✔ | grouping spans on nodes; `SourceSpanTest` |
| 21 | ✔ | explicit stacks; `DeepTreeSafetyTest` |
| 22 | ✔ | non-EOF token cap; lexer boundary separate from parse validity |
| 23 | ✔ | intent followed; literal parity with earlier texts **UNCONFIRMED** |
| 24 | ✔ | guarded fast-forward (item 3) |
| 25 | ✔ | only the authorised build wiring; no version upgrade |
| 26 | ✔ | original list recovered locally and graph re-queried (item 4) |
| 27 | ✔ | resolved through D-44 |
| 28 | ✔ | mismatch `ERROR`; required unavailable `INCONCLUSIVE`; deadline and cancel never succeed |
| 29 | ✔ | lowered test budgets; reachability in item 9 |
| 30 | ✔ | item 1 |
| 31 | ✔ | no self-hash |
| 32 | ✔ | diagnostics keep contract categories, localisation keys, rule versions; scientific grammar deferred |
| 33 | ✔ | payload cap and accounting; `payloadCap…` tests |
| 34 | ✔ | `Immutability.kt`; aliasing tests |
| 35 | ✔ | one `InvocationContext`; separate verifier counter |
| 36 | ✔ | coverage map (item 10) |
| 37 | ✔ | item 11.3 |
| 38 | ✔ | static review and host baseline; device **NOT RUN** |
| 39 | ✔ | static gate, then observation |
| 40 | ✔ | non-strict LCM reduction, bounded decimal workspace (`Renderer.decimal`) |
| 41 | ✔ | implementation follows invariants, not the illustrative signatures |
| 42 | ✔ | one mission; repeated full runs disclosed in 11.2 |
| 43 | ✔ | canonical continuity path used |
| 44 | ✔ | item 14 |
| 45 | ✔ | item 4; release gate **OPEN** |
| 46 | ✔ | 696 cases against 465; partial template not needed |
| 47 | ✔ | item 5 |
| 48 | ✔ | item 4; no invented identifiers |
| 49 | ✔ | item 3 |
| 50 | ✔ | `app/build.gradle.kts`; `BuildConfigContractTest` requires the property |
| 51 | ✔ | no unconditional claim made |
| 52 | ✔ | item 13 uses only audit identifiers |
| 53 | ✔ | unavailable evidence is labelled |

No numeric or design deviation beyond these was taken.

## Annex E — §28 numeric recheck (EXEC, integer arithmetic)

21 floors sum to 465; `0x5EED` = 24301; 2^8192−1 has 2,467 digits; 1024 and 2048 digits need at most 3,402 and 6,804 bits; signed and positive fraction bounds 4,936 and 4,935; `1/2^8191` needs 8,193 characters as a decimal; `2^1000` is 1,001 bits; denominators of `(1/512)^910/911/1000` have 8,191, 8,200 and 9,001 bits; 1,000 factors give 1,999 tokens and nodes at depth 1,000; Euclid's worst case near 8192 bits is about 11,799 steps; `1/8` = 0.125.

## Annex F — §29 threat model

| Threat | Control | Evidence |
|---|---|---|
| resource exhaustion | per-stage caps, size prediction, explicit stacks | Annex C |
| deep recursion | iterative parse, evaluate, verify, trace | long-chain tests |
| invalid value bypass | final `Rational` with constructor invariants | item 8 |
| false precision | exact types, T8, no binary floating point | items 6, 8 |
| Unicode reinterpretation | three aliases only, spans | `HostileUnicodeTest` |
| build-cache execution | caches disabled, KAPT/KSP refused | items 4, 5 |
| cache substitution | strict verification and locks | item 14 |
| skipped variant or weak manifest | both variants, merged-manifest tests | item 11 |
| evidence fabrication | commands, times, counts from logs and XML | item 11 |
| verification laundering | mismatch, unavailable, required and cancel tests | item 10 |

Residual: no hard memory, time or security guarantee. Keystore, network, TLS, permissions, Play privacy, backup, IPC and WebView gates remain future work.

## Annex G — §30 execution

Self-found defects are listed first (item 2). No subagent was used.

## Annex H — §31 parity

The v1 and v2 texts were not available, so sentence parity with them is **UNCONFIRMED**. The table classifies the sections of the executed order (v3.0.1).

| Sections | Disposition | Reference |
|---|---|---|
| 0 (with 0.E) | PRESERVED+ADDITIVE | D-42; labels used throughout |
| 1–3 | EXPLICIT REVIEW CORRECTION | D-24, D-49; reading-order deviation O-3 |
| 4, 5 | EXPLICIT REVIEW CORRECTION | D-39, D-44, D-45, D-47 |
| 6 | PRESERVED | item 6 |
| 7 | PRESERVED+ADDITIVE | D-01, D-02, D-41 |
| 8 | PRESERVED+ADDITIVE | D-11, D-34 |
| 9 | EXPLICIT REVIEW CORRECTION | D-03, D-04, D-33, D-35, D-40 |
| 10–12 | PRESERVED; scientific grammar DEFERRED-PER-PHASE | D-19 to D-22; F-141 to F-146 |
| 13, 14 | PRESERVED+ADDITIVE | D-28, D-36 |
| 15 | PRESERVED+ADDITIVE | D-37, D-38, D-46 |
| 16, 17 | PRESERVED; D-09 correction | items 12, 13; Annexes B, C |
| 18, 19 | EXPLICIT REVIEW CORRECTION | D-44, D-50 |
| 20–22 | PRESERVED; later features DEFERRED-PER-PHASE | item 18 |
| 23–26 | PRESERVED+ADDITIVE | items 16, 19 |
| 27–32 | PRESERVED+ADDITIVE | Annexes D–H |

Verified paths: `README.md`, `docs/continuity/CALCULATOR_CONTINUE_CHAT.md`, `docs/reports/CAL-SOVEREIGN-ANDROID-FOUNDATION-DEVICE-SMOKE-05-REPORT.md`, `docs/roadmap/MASTER_ROADMAP.md`, `gradle/no-cache-cleanup.init.gradle.kts`, `docs/missions/CAL-SOVEREIGN-MATHEMATICAL-KERNEL-06.md` (not edited), this report, and the four legacy files. No path was renamed and no product capability removed.

## Annex I — touched tracked files

Against base `4b1a41d1`, abbreviated blob IDs. This report and the continuity file are left out because a file cannot state its own hash.

| Status | Path | Base blob | Blob at report time |
|---|---|---|---|
| M | `README.md` | 40efae3d1ceb | ad21cb07c479 |
| M | `app/build.gradle.kts` | 0a151d527408 | 2d41214871d3 |
| M | `app/src/test/java/com/superpowercalculator/app/BuildConfigContractTest.kt` | 94870d145d8f | ecbb1fa6832d |
| M | `docs/architecture/ARCHITECTURE_DECISIONS.md` | c7f87769eb1d | c5c7689416fc |
| M | `docs/architecture/MASTER_ARCHITECTURE.md` | 00872dc4c470 | a644e7b75cea |
| M | `docs/dependencies/DEPENDENCY_AND_LICENSE_REGISTER.md` | 661f67ebb507 | bcc97f53ec07 |
| M | `docs/features/FEATURE_REGISTRY.md` | d3f211c05a81 | cf0b6a42e9f0 |
| M | `docs/mathematics/ENGINE_CONTRACT.md` | 84c61b55994c | 3f0b3bc4b65c |
| M | `docs/mathematics/MATHEMATICAL_CORRECTNESS_STANDARD.md` | 4b16c9b77312 | 51f285fde945 |
| M | `docs/quality/VERIFICATION_STANDARD.md` | ccb9512dc876 | 5e6b5eceee8d |
| M | `docs/release/RELEASE_GATES.md` | c20a40d2ccb6 | 8d0ca6355f6f |
| M | `docs/roadmap/MASTER_ROADMAP.md` | 28bff252c7f9 | 437ca068155a |
| M | `docs/security/THREAT_MODEL.md` | 12e116da4684 | 6405c9c78440 |
| A | `math/contracts/build.gradle.kts` | — | bf702d7e9c47 |
| A | `math/contracts/gradle.lockfile` | — | 442de5663dae |
| A | `math/contracts/src/main/kotlin/com/superpowercalculator/math/contracts/Budget.kt` | — | 7a545be0f782 |
| A | `math/contracts/src/main/kotlin/com/superpowercalculator/math/contracts/ComputationRequest.kt` | — | 0234ebe5ae67 |
| A | `math/contracts/src/main/kotlin/com/superpowercalculator/math/contracts/ContractVersions.kt` | — | a8d3c11030bb |
| A | `math/contracts/src/main/kotlin/com/superpowercalculator/math/contracts/Diagnostics.kt` | — | 86ec649ed96f |
| A | `math/contracts/src/main/kotlin/com/superpowercalculator/math/contracts/ExactValue.kt` | — | e3bb0128d604 |
| A | `math/contracts/src/main/kotlin/com/superpowercalculator/math/contracts/Immutability.kt` | — | b5f304779522 |
| A | `math/contracts/src/main/kotlin/com/superpowercalculator/math/contracts/InvocationContext.kt` | — | 6c76b31c69f8 |
| A | `math/contracts/src/main/kotlin/com/superpowercalculator/math/contracts/MathResult.kt` | — | e5befd466e61 |
| A | `math/contracts/src/main/kotlin/com/superpowercalculator/math/contracts/Rational.kt` | — | e11d6d1f7b49 |
| A | `math/contracts/src/main/kotlin/com/superpowercalculator/math/contracts/Trace.kt` | — | 7e877fa4f2a6 |
| A | `math/contracts/src/main/kotlin/com/superpowercalculator/math/contracts/Verification.kt` | — | 30439f7246ee |
| A | `math/contracts/src/test/kotlin/com/superpowercalculator/math/contracts/ContractInvariantTest.kt` | — | 195fe52f58f5 |
| A | `math/contracts/src/test/kotlin/com/superpowercalculator/math/contracts/RationalConstructionTest.kt` | — | 57ad23370d53 |
| A | `math/contracts/src/test/kotlin/com/superpowercalculator/math/contracts/RationalEqualityTest.kt` | — | 4c9ce7a90faf |
| A | `math/contracts/src/test/kotlin/com/superpowercalculator/math/contracts/RationalNormalizationTest.kt` | — | bc3707b5ccb5 |
| A | `math/engine-exact/build.gradle.kts` | — | 799334c1c489 |
| A | `math/engine-exact/gradle.lockfile` | — | 442de5663dae |
| A | `math/engine-exact/src/main/kotlin/com/superpowercalculator/math/engine/exact/Evaluator.kt` | — | 080bac7eb4a9 |
| A | `math/engine-exact/src/main/kotlin/com/superpowercalculator/math/engine/exact/ExactArithmetic.kt` | — | c613548a8818 |
| A | `math/engine-exact/src/main/kotlin/com/superpowercalculator/math/engine/exact/ExactEngine.kt` | — | acef5571900d |
| A | `math/engine-exact/src/main/kotlin/com/superpowercalculator/math/engine/exact/IndependentVerifier.kt` | — | 80bf50463a6e |
| A | `math/engine-exact/src/main/kotlin/com/superpowercalculator/math/engine/exact/Rejections.kt` | — | d5f85f50dcdf |
| A | `math/engine-exact/src/main/kotlin/com/superpowercalculator/math/engine/exact/Renderer.kt` | — | cefa3b8056ad |
| A | `math/engine-exact/src/main/kotlin/com/superpowercalculator/math/engine/exact/TraceAssembler.kt` | — | ef36f27c229e |
| A | `math/engine-exact/src/main/kotlin/com/superpowercalculator/math/engine/exact/Verifier.kt` | — | 2de82401cb1a |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/AdversarialBoundaryTest.kt` | — | f465eada54eb |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/AssociativityTest.kt` | — | b3688bdb22f1 |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/CancellationTest.kt` | — | 606a55c44ef6 |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/DecimalConversionTest.kt` | — | e03972719eae |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/DiagnosticsTest.kt` | — | 38b806c3deb1 |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/DifferentialOracleTest.kt` | — | 9c72b05cfb4e |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/DivisionByZeroTest.kt` | — | ff3365e3e0e5 |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/EngineLimitTest.kt` | — | 368bb1186097 |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/EngineSupport.kt` | — | c02541f40869 |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/ExactArithmeticTest.kt` | — | eebc3f369fac |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/MetamorphicTest.kt` | — | 0a9a3a79c2ad |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/NegativeExponentTest.kt` | — | 29b3a71645c7 |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/OracleVectorTest.kt` | — | 2c6dabe04fef |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/ParenthesesTest.kt` | — | 7cd720897601 |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/PropertyTest.kt` | — | 657b33649e17 |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/PropertyVectorTest.kt` | — | f0fab17e9f21 |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/PropertyVectors.kt` | — | 57ce9a32c4e1 |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/RandomInputRobustnessTest.kt` | — | 80a35352629e |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/TraceIntegrityTest.kt` | — | b2f9d17ee1c7 |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/UnarySignTest.kt` | — | f4342af52a4c |
| A | `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/VerificationFailureTest.kt` | — | fcdb0d3f3600 |
| A | `math/engine-exact/src/test/python/generate_fraction_vectors.py` | — | 0c6fbdad71c2 |
| A | `math/engine-exact/src/test/resources/differential/python-fraction-vectors.tsv` | — | 6511416ef823 |
| A | `math/parser/build.gradle.kts` | — | 67d48b09e6da |
| A | `math/parser/gradle.lockfile` | — | 442de5663dae |
| A | `math/parser/src/main/kotlin/com/superpowercalculator/math/parser/Expr.kt` | — | dd850aa0f148 |
| A | `math/parser/src/main/kotlin/com/superpowercalculator/math/parser/ExpressionParser.kt` | — | 09ad3c136076 |
| A | `math/parser/src/main/kotlin/com/superpowercalculator/math/parser/Lexer.kt` | — | 8a5f5ef88c66 |
| A | `math/parser/src/main/kotlin/com/superpowercalculator/math/parser/SyntaxRejected.kt` | — | 27a125d5052a |
| A | `math/parser/src/main/kotlin/com/superpowercalculator/math/parser/TreeBuilder.kt` | — | bc674e2b5256 |
| A | `math/parser/src/test/kotlin/com/superpowercalculator/math/parser/DeepTreeSafetyTest.kt` | — | 8eb723b0c6dc |
| A | `math/parser/src/test/kotlin/com/superpowercalculator/math/parser/HostileUnicodeTest.kt` | — | eebccb8ff61d |
| A | `math/parser/src/test/kotlin/com/superpowercalculator/math/parser/InvalidExpressionTest.kt` | — | f04f32e925a5 |
| A | `math/parser/src/test/kotlin/com/superpowercalculator/math/parser/ParseSupport.kt` | — | 604cdfa936b0 |
| A | `math/parser/src/test/kotlin/com/superpowercalculator/math/parser/ParserLimitTest.kt` | — | 19822819e409 |
| A | `math/parser/src/test/kotlin/com/superpowercalculator/math/parser/PrecedenceShapeTest.kt` | — | 79c71a30661b |
| A | `math/parser/src/test/kotlin/com/superpowercalculator/math/parser/SourceSpanTest.kt` | — | 7dff93556023 |
| M | `settings.gradle.kts` | 767815f224a3 | 1428695a7280 |
