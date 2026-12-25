# CAL-P05-B1-SOVEREIGN-AUTONOMOUS-CLOSURE-02 — consolidated report

**Date:** 2026-12-25 Cairo. **Engineer:** Claude Opus 5.6 (`claude-opus-5-6`), Claude Code desktop app, Windows 11. Independent reviewer of GPT-6.2's CP-1 to CP-5 until the verdict was published; author of every change after it.

**Result.** The frozen candidate was partially accepted at source scope. The verdict recorded ten findings, N01 to N10. My later inspection found two more, N11 and N12. All twelve are corrected, and none of them had changed a published number. The corrected source candidate is `2101b7cb2705e12bb7654438fb74c4cd0cc21244`.

**Status: SOURCE CANDIDATE, INDEPENDENT ACCEPTANCE PENDING.** The module has never been compiled. No test, gate, lint or Gradle task ran in this mission. I wrote the corrections, so I cannot accept them.

## 1. Who established what

| Kind | Content | Where |
|---|---|---|
| Independent findings | N01 to N10, written before I changed any source | [Verdict](CAL-P05-B1-SOURCE-CORRECTION-01-INDEPENDENT-REVIEW.md) |
| Author's findings | N11 and N12, found in my own inspection of the corrected candidate | Section 5 |
| Authored corrections | Packages 1 to 5 and the record changes published with this report | Sections 4 and 8, AUTHORED — NOT RUN |
| Author's checks | Derivations, reading and a Python model of the kernel | Section 6, not independent |
| Missing | Non-author review, compilation, every run, every device | Section 11 |

## 2. Identities

| Item | Commit | Tree |
|---|---|---|
| Frozen candidate, verified before the review | `fe71657b849f48dd2bbba5a887e26202352a03ca` | `e08cda84c670454d5c7959fb374fffd13831b87a` |
| Verdict | `2756b4fb7c1bc475be70fbd40a26bfa70e907ec1` | `fab9b14615d6c5db15412cae4795d9d89ec97746` |
| Corrected source candidate | `2101b7cb2705e12bb7654438fb74c4cd0cc21244` | `8e2be5f27ee08ba300dd731923ed673f9178e26c` |
| Protected `main`, unchanged | `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0` | `9732cad41ebc09024fc87b28b205dd4346c8e7fe` |
| Local checkout, clean and untouched | `7f991f7331e00ba6c7cfbfb7e9eb45a3aca4be12` | `5a7814221308be898988153e262aed86e141b7fa` |

This report is published in one more commit that changes documents only. A commit cannot contain its own identity, so the handoff message names it.

The facts that GPT-6.2 reported for the frozen candidate all hold: 19 production files, 169 JUnit methods, 11 host tests, 34 classes with 102 members, 143 file associations, 148 external and 84 ambiguous names, six lockfiles, 598 pins, 25 changed paths with 322 other blobs untouched, and no Actions run.

## 3. Reading

Everything on the order's mandatory list was read before the verdict, except one line each of the roadmap (152) and the threat model (198), which my session log shows I missed. I have read both since, and neither affects the verdict. The list: `AGENTS.md`, the continuity record, the twelve governance policies, the P05 architecture with its amendment and ratified clauses, the ratification report, the seven increment reports, CP-1 to CP-5, the threat model and the roadmap. I also read the engine contract, the mathematical correctness standard, the security baseline, the verification standard, the device testing policy, the release gates, the feature registry, the master architecture and the decision records.

**Correction of the verdict.** Its section 3 says that all mathematics and architecture documents were read. That is too broad. Three P04 contracts in those folders were not: `P04-STRUCTURED-EXACT-OPERAND-CONTRACT.md` was read in part, and `P04-06D-EXACT-MEMORY-AND-VARIABLES-SPEC.md` and `P04-SOVEREIGN-INTEGRATED-CLOSURE-01-CONTRACT.md` not at all. None is on the mandatory list, and this mission changes no P04 file. After the verdict I read the Batch 10 report, the closure contract, the root README and the rest of the dependency register. In the other two I searched only for clauses about scientific or approximate values, and found none that concerns the B1 kernel.

## 4. Verdict, findings and corrections

### 4.1 CP-1 to CP-5 (independent verdict, unchanged)

| Package | Verdict |
|---|---|
| CP-1 compiler lowering | ACCEPTED AT SOURCE SCOPE |
| CP-2 API 24 gate | NOT ACCEPTED as a complete R-06 gate |
| CP-3 nonsquare witness | ACCEPTED AT SOURCE SCOPE |
| CP-4 vectors and test seam | PARTIALLY ACCEPTED |
| CP-5 shared root grid and records | ACCEPTED AT SOURCE SCOPE |

### 4.2 New findings and what was done

| Finding | Root cause | Correction | Tests that name it |
|---|---|---|---|
| N01 MEDIUM | The compiled scan skipped every reference whose owner was a module class | It follows inheritance through the module and the pinned Kotlin library, so an inherited platform member needs its own entry | 2 host tests |
| N02 MEDIUM | A name declared by the module was dropped from the source scan everywhere | A name that a library also offers always needs a reviewed row. The watched names come from the SDK tables | 2 host tests |
| N03 MEDIUM | Names were seen only in call positions | Every identifier counts wherever it stands. Nine constructs that show no name need a row as well | 3 host tests |
| N04 LOW | Operators were not scanned | `/` and `%` are admitted only before an integer literal | 1 host test |
| N05 LOW | Class-file handling accepted malformed or incomplete input | Strict parsing, complete class output, build file and Kotlin library bound by digest | 6 host tests |
| N06 LOW | The test seam replaced a candidate before it was rounded | The seam replaces the finished claim. The independent checker is the first code to read it | 3 JUnit tests |
| N07 LOW | Any scheduled working precision was accepted as the claimed one | It must equal the precision of the pass, which is the one that is published | 1 JUnit test |
| N08 LOW | A literal's digits were rebuilt before cheap tests ran | Sign, size, lowest terms and attached evidence come first | 1 JUnit test |
| N09 LOW | Regression tests did not name their finding | They do now | all of them |
| N10 INFO | Comments and records lagged behind the source | Three comments and two duplicate bound checks fixed in package 1; registry, architecture table, roadmap and verification standard updated with this report | none needed |
| N11 INFO | Four pieces of production code had no use | Removed | section 5 |
| N12 LOW | Many ratified rules and values had no test | 40 tests added, nine extended, production code unchanged for it | 42 JUnit tests |

### 4.3 Earlier findings

| Finding | Verdict on the frozen candidate | State after correction, as the author sees it |
|---|---|---|
| A01 compiler lowering | Closed at source scope | Unchanged. What the compiler emits is still unobserved |
| A02 source names | Open: N02, N03, N04 | Corrected, review pending |
| A03 compiled closure | Improved, open: N01, N05, fresh output | Gate corrected, review pending. Fresh output needs a compilation |
| A04 vectors and mismatch mapping | Vectors closed, mapping open for forged intervals (N06) | Corrected, review pending |
| A05 irrationality proof | Closed at source scope | Unchanged |
| A06 error exponent | Closed at source scope | Unchanged |
| A07 early size test | Closed except for literals (N08) | Corrected, review pending |
| A08 roadmap | Closed, drift in N10 | Records updated |
| A09 display text | Closed | Unchanged |
| A10 root grid, parser fallback | Closed | Unchanged |
| A11 threat boundary | Closed as documentation | Constructor visibility will be read in the compiled output |

### 4.4 Ratified clauses

R-01 to R-05 and R-07 were satisfied at source scope in the frozen candidate, and no package changes their rules. **R-06 was not satisfied and is still NOT ACCEPTED.** The corrected gate closes the gaps I found. Acceptance needs a non-author review of the gate and a compiled scan that passes on fresh output.

## 5. Findings made after the verdict

Both were already present in `fe71657b849f48dd2bbba5a887e26202352a03ca`, and the published verdict missed them.

### N11 — Production code without a use

- **Severity / class:** INFO — PROVEN SOURCE DEFECT. **Clause:** `CLEAN_CODE_STANDARD.md` rule 8, no dead code and no unreachable branch.
- **Frozen locations:** `DirectedDecimals.kt:113` (`exactAdd`, no caller); `NumericLedger.kt:19, 100` (`peakUnits`, written and never read); `ScientificParser.kt:135` (a second test for an unmatched parenthesis, which the main loop has already made at line 170); `ScientificParser.kt:52` (an order comparison, although tokens arrive in raw order).
- **Mechanism:** nothing calls, reads or reaches the four pieces. **Counterexample:** no input can show a difference, and that is the defect.
- **Expected / established:** every production line has a purpose / these four have none.
- **Impact:** none on results, diagnostics, credits or limits. They enlarge what a reviewer must read.
- **Remediation:** removed in package 4. **Regression coverage:** two new tests compare the evaluator's parser with the checker's. In the author's model the old and the new parser agree on 271,453 token sequences.
- **Remaining acceptance:** non-author review.

### N12 — Ratified rules and values without a test

- **Severity / class:** LOW — PROVEN SOURCE DEFECT in the tests. **Frozen location:** the six JUnit classes. **Clause:** section 8 of the B1 amendment, which asks for limit vectors by individual counter; `VERIFICATION_STANDARD.md`, negative and boundary cases.
- **Mechanism:** the tests checked results, but often not the rule that produced them, so one rule or ceiling could change and every test would still pass.
- **Counterexamples:** 14 of the 18 default ceilings; the second and later working precisions of P34, P50 and P100; the decimal scale and exponent limits; unary plus; a line break by a lone CR or LF; many single checks of the independent checker.
- **Expected / established:** each ratified value has a test at its boundary / these had none.
- **Impact:** a later mistake could have changed ratified behaviour unnoticed. No wrong result was found.
- **Remediation:** packages 4 and 5 add 40 tests and extend nine. **Regression coverage:** 42 test methods carry the ID.
- **Remaining acceptance:** non-author review and an authorized JUnit run.

## 6. Mathematical and security analysis

### 6.1 Why a published number is right

The rules below are MATHEMATICALLY ESTABLISHED. That the code follows them is SOURCE INSPECTED. Nothing was executed.

1. Lower ends are rounded down and upper ends up. Sums, differences, products, squares, quotients and roots take the extreme corners, so the interval always contains the true value. A quotient needs a divisor interval without zero.
2. A square root is an integer problem. On a decimal grid, `r² ≤ N < (r+1)²` gives both ends.
3. A rounded result is published only if both ends round to the same digits. Half-even rounding never reverses an order, so the true value rounds to those digits too.
4. Otherwise the next scheduled precision is tried. At the end of the schedule the outcome is `INCONCLUSIVE`, never a guess.
5. A square root counts as irrational only with a witness, `r² < n < (r+1)²` for a component of the reduced fraction.
6. The checker reads the raw text with its own parser, recomputes exact values with its own arithmetic, and requires each recorded enclosure to contain the one that it derives itself.

Evaluator and checker share `BigInteger`, `BigDecimal`, the request and the ratified text. A fault there would reach both.

### 6.2 Security

- The public `evaluate` takes no candidate. The test seam is internal to the module.
- A forged claim that the checker disproves ends as `ERROR` under `OPTIONAL` and `REQUIRED` alike. If the checker's own quota runs out first, the outcome is `INCONCLUSIVE` without a value, even under `OPTIONAL`. A cancellation or a hard limit takes precedence and yields no value either.
- For an ordinary request, an exhausted checker quota gives no value under `REQUIRED`. Under `OPTIONAL` it publishes the evaluator's value with the label `NOT_CHECKED`.
- An outcome other than success carries no number that could be reused.
- Every loop the kernel owns charges an iteration and looks for cancellation. Sizes are predicted before memory is taken, and the workspace count returns to zero on every path.
- Production code imports only `java.math` and `:math:contracts`. It uses no file, no network and no generated code, and it looks at a class only to reject foreign subclasses of the two number types.
- Hostile code in the same process, through reflection or changed bytecode, lies outside this boundary (`THREAT_MODEL.md` section 7).

### 6.3 Author's checks

These come from my Python transliteration of the kernel and separate oracles, both kept outside the repository. All are ANALYTICALLY PREDICTED: they show what the source should do, not what compiled Kotlin does.

| Question | Result |
|---|---|
| Expected values in the tests | 7,627 comparisons with the model, no difference |
| Random expressions against exact and high-precision oracles | 24,000 on the frozen source and 19,500 on the corrected one: no violation of containment, rounding, error bound or domain |
| Forged claims | 36,000 on the frozen source, where only N07 was accepted; 20,500 on the corrected one, none accepted |
| Cancellation, deadline and quota at each point | 16,166 interruption points: correct outcome and zero workspace each time |
| Single changes to the numeric core of the model | Of 806, 401 went unnoticed before package 5 and 214 after it. I read the 214 one by one: another path to the same result, a second guard for a rule already enforced, or a small charge that no test pins separately |

### 6.4 Practical limits

- The ratified 10,000 operations go quickly, because exact arithmetic charges every primitive step. In the model a sum of about 300 small integers, 150 unit fractions or 100 square roots nearly uses them up. Longer sums end in `RESOURCE_LIMIT`.
- `sqrt(2)*sqrt(2)-2` stays `INCONCLUSIVE` at every precision. Intervals cannot prove that two roots are the same number.
- I raised no quota. Whether the limits suit a phone must be measured first.

## 7. Decisions taken without asking

| Decision | Reason |
|---|---|
| Leave the local checkout at `7f991f7331e00ba6c7cfbfb7e9eb45a3aca4be12` | Synchronization needs its own authority. I read exports in a temporary folder and published through a guarded script |
| Publish the verdict before any correction | The order requires it, and only that keeps the verdict independent |
| Move the seam instead of adding a second check (N06) | One place, the checker, reads a forged claim. Two would have to agree forever |
| Keep the source scan lexical and make it refuse what it cannot classify | No parser dependency is authorized, and a scan must not pretend to know types |
| Cut the allowlist from 34 classes and 102 members to 24 and 82 | It lists only what the reviewed source needs. Anything else fails until someone reviews it |
| Rewrite the gate's tests together with the gate | None of the eleven old names remains, because the gate's interface changed. Each of the eleven checks is present in the new tests |
| Remove code only where it had no caller or could not be reached (N11) | Results cannot change |
| Report N11 and N12 as misses of my own verdict | They were in the frozen candidate |
| Publish the remaining record changes in one commit | The source authority forbids repeated documentation-only progress commits |
| Assess later blocks and implement none | Outside this order |

## 8. Commits and changed paths

Linear history, no merge, every publication a plain fast-forward:

| Commit | Content | Paths |
|---|---|---:|
| `2756b4fb7c1bc475be70fbd40a26bfa70e907ec1` | Independent verdict | 2 |
| `d4486d22c5e213d8ea111eaa1421db7c8e41ced8` | Package 1: N06, N07, N08, code part of N10 | 10 |
| `34c4b0221d9862f808e0258a7fedf93966162ba9` | Package 2: N01 to N05 | 7 |
| `447d8742b6381dcbc9fa8b9470b1576839c7b41b` | Package 3: N09 and limit tests | 5 |
| `96baee059c7643571438f39f6c0d02b46666d775` | Package 4: N11, N12 | 10 |
| `2101b7cb2705e12bb7654438fb74c4cd0cc21244` | Package 5: N12 continued, tests only | 5 |

With this report, 27 paths differ from the frozen candidate, three of them new:

- **Production, 7 of 19 files:** `DirectedDecimals`, `IndependentArithmetic`, `IndependentSourceProof`, `NumericLedger`, `ScientificEngine`, `ScientificEvidence`, `ScientificParser`.
- **JUnit, 6 files:** all test classes of the module.
- **Audit, 6 files:** gate, gate tests, README and the three reviewed lists.
- **Documents, 8 files:** continuity record, feature registry, master architecture, roadmap and verification standard; new are the verdict, this report and the [qualification protocol](../quality/P05-B1-LOCAL-QUALIFICATION-PROTOCOL.md).

## 9. Test inventory

| Test class | Frozen | Now |
|---|---:|---:|
| `ScientificFoundationTest` | 19 | 25 |
| `ScientificIntervalsTest` | 22 | 26 |
| `ScientificSourceTest` | 31 | 37 |
| `ScientificEvaluatorTest` | 28 | 31 |
| `IndependentCertificateTest` | 34 | 53 |
| `ScientificEngineTest` | 35 | 51 |
| **JUnit methods** | **169** | **223** |
| `test_api24_gate.py`, host tests | 11 | 33 |

All are AUTHORED — NOT RUN. All 169 JUnit names are still there and 54 are new. A full run after Batch 10 should show 1,484 + 223 = 1,707 cases in 95 XML reports. That is a plan to compare against, not a result.

## 10. Protected baseline

- The four legacy files, the six lockfiles, `gradle/verification-metadata.xml` with its 598 pins, the wrapper and all build files are byte-identical to the frozen candidate.
- All 42 paths that Batch 10 protects are identical. No file of `:app`, `:core:designsystem`, `:math:contracts`, `:math:parser` or `:math:engine-exact` changed.
- Ratified architecture, amendment, clauses, increment reports and `main` are unchanged. Actions stay disabled with 0 workflows and 0 runs.

## 11. API 24, open gates and the protocol

What the API 24 evidence cannot show yet:

- The source scan knows names, not types. It cannot tell which overload an operator calls. Only the compiled scan can.
- Inventory and allowlist are predictions of compiler output, made by hand against the source.
- The gate does not examine how the Kotlin library itself uses the platform, nor how a device implements `java.math`. That needs a phone with API 24. The only device on record has API 29.

| Gate | State |
|---|---|
| Non-author review of packages 1 to 5 | PENDING, next |
| Local synchronization | NOT RUN |
| Audit gate, its 33 tests and the source scan | NOT RUN |
| Seventh lockfile | PENDING |
| Gradle, compilation with zero warnings, lint | NOT RUN |
| Compiled API 24 scan (R-06) | NOT RUN |
| JUnit | NOT RUN |
| Physical qualification | PENDING |
| Disposition of `CVE-2026-53914` for the next Gradle run | Must be renewed by the Director |
| D-45/B10 | CONSUMED |
| Full P04 / production release | PARTIAL / NO-GO |

The [qualification protocol](../quality/P05-B1-LOCAL-QUALIFICATION-PROTOCOL.md) is prepared and not executed. Its six stages are synchronization, audit gate, seventh lockfile, first compilation with compiled scan, full run, and physical device. Each stage states what to record, what counts as a failure and how to go back. Each needs its own authority.

## 12. Readiness for later mathematics and physics

An assessment of design only. Nothing here is implemented or authorized. Block names follow the P05 architecture and the roadmap.

| Topic | What B1 gives | What is missing or must be decided | Block |
|---|---|---|---|
| Exponential, logarithm, real powers | Outward-rounded intervals, precision schedule, step certificates | Series with a proven remainder, reduction by powers of two, a certificate for a series, a centred series for `ln` near 1 (F-11). Negative bases with fractional exponents need their own rule | B2 |
| Certified constants | None. `pi` and `e` are recognized and refused | Enclosures computed by the kernel, checked by a second identity and an offline oracle (F-13). A long decimal string is not evidence | B2 |
| Angle semantics | None | Reduce degrees and gradians exactly, as rationals, before π appears. Keep an exact rational multiple of π where the source proves it. The angle unit belongs to request and metadata | B2 |
| Argument reduction | None | A radian argument near 10^E costs about E more digits of π. With 256 digits, a 34-digit result can reach arguments of roughly 10^200. Beyond that the honest outcome is a limit. Degrees lose nothing | B2 |
| Stability at high precision | Lost digits widen the interval and are never hidden | Own formulas for `acos` near 1 and `sinh` near 0 (F-12). Repeated operands are treated as unrelated | B2 |
| Complex numbers | None | Exact rational pairs first, since they have no branches. Then one ratified table of cuts and boundary values for each function (F-14). An enclosure that touches a cut is `INCONCLUSIVE` | B3 |
| Symbolic boundary | Rational or enclosed, nothing between | A tag for rational multiples of π and no further algebra. Identities on enclosures would claim what no certificate proves | B2, P06 |
| Dimensions | None | Seven exponents over the SI base units. They must be rational numbers, because a noise density in V/√Hz needs them. Equal dimension is not equal kind: torque and energy, hertz and becquerel | P08 |
| SI conversion | Exact rational arithmetic, enough for factors that are exact by definition | Factors stored as exact fractions with their source. Those with π wait for B2 | P08 |
| Affine units, temperature | None | Absolute temperature and temperature difference as separate types. Products and powers accept kelvin only | P08 |
| Physical limits | Mathematical domains | Limits such as `T ≥ 0 K` belong to a named model and need their own outcome. `UNDEFINED` must keep its mathematical meaning | P08 |
| Measurement uncertainty | None. An enclosure bounds rounding and is certain; a standard uncertainty is neither | Separate types that never share one `±`. Propagation needs derivatives and correlations, so an input must keep its identity | P08, P09 |
| Provenance of constants | None | A bundled data file with value, unit, uncertainty, source, edition, licence and digest. The edition belongs to the result | P08 |
| Exact and measured quantities | Exact rationals only | Three kinds: exact rational (speed of light), exact but irrational (`h/2π`, an enclosure without uncertainty), measured (gravitational constant) | P08 |
| Reproducibility | Same text, versions and budget give the same digits and certificates. Only the deadline depends on the device | Record the versions of algorithms and constants and the angle unit | B2, P08 |

Three points should shape the B2 contract:

1. **Exact results are a short list.** For one function at a rational argument, classical theorems (Hermite–Lindemann, Niven, Gelfond–Schneider) leave few rational values: `exp`, `ln` and all functions in radians only at the argument 0 or 1, `log10` only at integer powers of ten, and in degrees only 0, ±1/2 and ±1 for `sin` and `cos` and 0 and ±1 for `tan`. The inverse functions in degrees follow the same list. All other values are irrational and can never be a rounding tie. `EXACT_ONLY` can therefore answer by a few fixed rules and refuse the rest with a reason. I state these theorems from general knowledge; the contract must cite and check them.
2. **Series belong on one integer scale.** In my model, using B1's charging rules, one exponential costs 668 credits at 50 working digits when each step is an interval operation, and 206 on a common integer scale. A 100-digit result that needs all three passes would pay 6,288 or 1,700 of the 10,000 credits. π by Machin's formula costs 171 credits at 50 digits and 744 at 256. ANALYTICALLY PREDICTED, not a measurement. No quota change is proposed.
3. **Measure B1 first.** B2 inherits quotas that no device has confirmed.

Recommended order:

1. Close B1: non-author review, protocol stages 1 to 5, then the physical stage.
2. Ratify the B2 contract: exactness table, angle semantics, function grammar with juxtaposition (F-09, F-19), series certificates, charges and the oracle. In the dependency register, `mpmath` is a candidate whose licence is not verified. A second route written with the Python standard library may be enough, as it was for B1.
3. Implement B2 in this order: π, e, `ln 2` and `ln 10`; `exp`, `ln`, `log10` and real powers; trigonometric and inverse functions; hyperbolic functions. Later groups use the earlier ones.
4. B3, B4 and B5 as ratified.
5. Specify P08's quantity types, dimensions and exact conversions early, because they depend only on exact arithmetic. Constants and uncertainty wait for B2 and for a data source whose licence has been checked.

## 13. Deviations, limits of this work and observations

**Expenditure.** None in this mission. The two paid connector credits belong to my previous review and are recorded in the verdict. Connectors whose cost I could not establish stayed unused.

**Procedure.** Package 4 was published before I had repeated two long sweeps of my own model. They ran directly afterwards and found nothing.

**Tools.** Git, the Python standard library, and `javap` and `jmod` from the installed JDK on class files that already existed. I evaluated the gate's search patterns one at a time in my own script. The gate, its tests and all other project code were neither run nor imported. The exports for reading stayed in a temporary folder and were never built.

**Independence.** The ratified clauses R-01 to R-07 were worded by Claude Opus 5.6, the same model as this engineer, and adopted by GPT-6.2. A non-author reviewer should weigh that.

**Observed and left alone, outside this order:**

- `MASTER_ARCHITECTURE.md` section 5 lists `:core:designsystem` as PLANNED. The module has existed since 07B.
- The root `README.md` describes the state of 07B with 879 test cases, not Batch 10.

## 14. Next action

A reviewer who did not write packages 1 to 5 examines `fe71657b849f48dd2bbba5a887e26202352a03ca..2101b7cb2705e12bb7654438fb74c4cd0cc21244`, the gate first, then the seam and the literal checks. If accepted, the Director may name an executor, a launch commit and the first stages of the protocol. Until then the kernel stays an unqualified source candidate, out of the app.
