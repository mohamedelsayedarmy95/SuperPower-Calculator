# MATHEMATICAL CORRECTNESS STANDARD

**Document ID:** MATH-STD-001  
**Mission:** CAL-SOVEREIGN-FOUNDATION-01; educational/adaptive correctness consolidated under CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** Normative standard. No scientific engine exists; the P03 exact-arithmetic kernel (Mission 06) is the only implemented computation and is not yet used by the app.  
**Scope:** Every computation, transformation, display, explanation, and verification claim in the Android product, and the disposition of the legacy web prototype. Related: `ENGINE_CONTRACT.md` §7.1, `docs/architecture/INTELLIGENT_TUTOR_ARCHITECTURE.md`, `docs/architecture/ADAPTIVE_EXPERIENCE_ARCHITECTURE.md`.

---

## 1. Principle

A scientific computing tool earns trust only when it distinguishes what it knows exactly, what it approximates, what it assumes, and what it does not know. The standard is therefore:

> **No result may claim more certainty, precision, domain validity, or verification than the evidence supports.**

The legacy prototype violates this standard in verified ways: `2 ÷ 3 × 3` displays `2.0000000001` because formatted display text is re-parsed as state; `tan(90°)` displays `1.633124e+16` instead of undefined; `cos(90°)` displays `6.123234e-17`; `sin(180°)` displays `1.224647e-16`. These are recorded in the audit, not repaired in this foundation mission.

---

## 2. Representation Policy (Normative Requirements)

### 2.1 Value Kinds

Every mathematical value shall have an explicit kind, at minimum:

| Kind | Meaning | Requirement |
|---|---|---|
| Exact integer | Arbitrary-size integer where input/operation permits | No overflow wraparound; explicit resource limits |
| Exact rational | p/q with q ≠ 0 | Canonical reduced form; division by zero is `UNDEFINED`, never Infinity/NaN leak |
| Exact decimal literal | Decimal written by user | Captured without binary-float distortion (e.g., `0.1` is not silently the binary double 0.10000000000000000555…) |
| Symbolic | Expression tree with free/bound variables and assumptions | No evaluation that silently changes domain; unevaluated form is a legitimate result |
| Approximate real | Floating/decimal with explicit precision and error basis | Never labeled exact; precision and rounding mode recorded |
| Complex | Re/Im parts under a declared branch convention | Branch cuts documented per function; real-only mode returns out-of-domain state instead of silently going complex |
| Quantity with unit | Numeric/symbolic magnitude + dimension | Operations check dimensional compatibility |
| Uncertain quantity | Value/interval + uncertainty distribution or interval | Propagation method recorded; correlated inputs handled explicitly or flagged |
| Boolean/relational | Equation/inequality truth or solution-conditioned relation | Domain and solution set semantics explicit |

`NaN` and `Infinity` are host-level failure artifacts, not user-facing mathematical answers. Indeterminate forms (`0/0`, `0·∞`, `∞−∞`, etc.) must return `UNDEFINED` with a diagnostic or be resolved symbolically with limits where appropriate. Overflow/underflow in approximate engines must be reported as overflow/underflow (or `APPROXIMATE` with scale) — never silently wrapped or shown as finite precision.

### 2.2 Precision and Rounding

1. Exact results are computed exactly and displayed exactly (or with explicit truncation indicator when display width requires; the stored value remains exact).
2. Display formatting is a pure view transformation. The internal value is never reconstructed from a formatted, rounded, or locally grouped string (prevents C-01/C-02).
3. Rounding must be explicit: define rounding mode (e.g., round-half-even) and significant-digit limit; do not rely on ad-hoc `Math.round(x*1e12)/1e12` scaling that overflows the 53-bit integer range.
4. Significant figures and measurement uncertainty are tracked for scientific/engineering workflows; `1.20` vs `1.2` precision distinction must not be destroyed silently where uncertainty is meaningful.
5. Trailing artifacts (e.g., binary-double noise) must not be presented as measurement precision; either compute exactly or clearly mark approximation and error bound.
6. Locale grouping and decimal separators are rendering/input concerns; they never affect stored numeric value.

---

## 3. Domain, Branch, and Assumption Rules

Every function and transformation declares its real/complex domain, branch choices, and required conditions.

| Situation | Required behavior |
|---|---|
| `1/0`, `x/0` | `UNDEFINED` with reason (DivisionByZero); not `Infinity` unless an explicit extended-real mode is requested and labeled |
| `sqrt(x)` real mode, `x < 0` | `UNDEFINED (RealDomain)` or complex result only in complex mode with explicit labeling |
| `sqrt(x²)` real mode | `|x|`; cannot simplify to `x` without `x ≥ 0` assumption |
| `ln(x)`, `log_b(x)` real mode | Defined only for `x > 0` (base > 0, ≠ 1); outside domain returns domain error/symbolic condition |
| `tan(π/2 + kπ)`; `sec`, `csc`, `cot` singularities | `UNDEFINED`; exact angle detection or symbolic representation must precede float evaluation; `tan(90°)` must not silently return a huge finite float |
| `sin(π)`, `cos(90°)`, `sin(180°)` | Exact/structural angle reduction where appropriate → exact 0 within exact/symbolic mode; approximate engine must report error tolerance or snap only under a documented rule |
| `asin(x)` etc. | Real domain `[-1,1]`; outside → domain error or complex branch explicitly |
| `0^0`, negative base with non-integer exponent, `pow(0, negative)` | Explicit convention/domain diagnostic; no silent host `Math.pow` quirks |
| `x/x`, `(x²−1)/(x−1)` cancellation | Cancellation valid only with `x ≠ 0` / `x ≠ 1`; must not discard removable singularities without recording the condition or returning conditional simplification |
| `√(x²)=x` | Conditional on `x ≥ 0`; otherwise `|x|` |
| `ln(e^x)=x` | Real-domain conditions; branch issues for complex logs |
| Equations squared during solving | Must check candidate roots in original equation; record extraneous roots rejected |
| `x² = 4` | Solution set `{−2, 2}`; not just principal root |
| `x² = −1` real mode | `NO_SOLUTION` for real mode only if proven under stated domain; in complex mode `{−i, i}` (or `{±i}`) |
| `x = x + 1` | Contradiction → `NO_SOLUTION` (for all x) with reasoning; distinguish from "not found" |
| `0·x = 0` | Infinite solution set → `INFINITE_SOLUTIONS` (or `CONDITIONALLY_VALID` as appropriate with domain) |
| Inequality `1/x > 0` | Solution `x > 0`; denominator domain condition included |
| `1/x = 0` | No solution in reals/complexes (proven) → `NO_SOLUTION` only with proof/engine reasoning; otherwise `INCONCLUSIVE` |
| `d/dx |x|` at 0 | Undefined (non-differentiable); piecewise handling with domain |
| `∫ e^{−x²} dx` | Non-elementary antiderivative; may return special function (`√π/2 erf(x)`) or `UNSUPPORTED`/symbolic unevaluated form — never fabricate an elementary answer |
| `∫ e^{x²} dx` | Non-elementary; return special function or unevaluated integral with explicit status |
| Definite improper integrals | Report convergence/divergence and handle principal values explicitly; divergent → `UNDEFINED`/divergence diagnostic, not a finite number |
| Infinite series | Convergence radius/conditions explicit; divergent series never summed numerically as if convergent |
| Limits | One-sided vs two-sided vs at infinity; nonexistent limit → `UNDEFINED`/`INCONCLUSIVE` with reason |
| Units: `1 m + 1 s`, `sin(2 m)` | Incompatible dimensions → structured error (`DIMENSION_MISMATCH`) |
| Angle mode | DEG/RAD/GRAD chosen explicitly by user and attached to trig evaluation/result provenance; never silently assumed |
| Physical constants/units | Source/version cited (e.g., NIST CODATA / BIPM SI as verified at implementation time); uncertainty included |
| Currency | No stale/unverified data labeled live; offline rate tables must show date/source/limitations if ever added |

---

## 4. Numerical Analysis Standards

When approximate computation is used:

1. **Algorithm documentation:** every numeric routine records algorithm name, convergence criteria, tolerance, max iterations, failure modes, and expected error behavior (NIST DLMF or peer-reviewed/literature references to be verified at implementation time; DLMF link not fetched in this mission).
2. **Conditioning and stability:** document conditioning; avoid catastrophic cancellation where practical; use stable forms (e.g., quadratic formula with sign-aware computation, `expm1`/`log1p` equivalents, range reduction for trig). Catastrophic cancellation (e.g., `(1 − cos x)/x²` near zero) must not silently produce noise.
3. **Convergence:** iterative methods (Newton, bisection, fixed-point, series, numerical integration, ODE solvers) report convergence status and residual/error estimate. Non-convergence returns `INCONCLUSIVE` or `RESOURCE_LIMIT`, never a made-up root.
4. **Multiple/conditional solutions:** solver results carry domain, completeness claim, and conditions. Principal roots are labeled principal; complete solution sets are not inferred from one branch.
5. **Extraneous solutions:** any transformation that is not an equivalence (squaring, multiplying by variable expression, taking log of both sides) must either avoid them or verify candidates in the original domain and record rejection.
6. **Matrix operations:** singular matrix inversion/determinant consistency checks; `det = 0` → singular/undefined inverse, not garbage; ill-conditioning reported with condition estimate where feasible; eigenvalue methods report convergence and residual.
7. **Reproducibility:** deterministic algorithms given same inputs, precision, mode, and platform arithmetic rules; any nondeterminism documented. Version engine identifiers so results can be replayed.
8. **Boundary values:** `0`, `-0`, subnormals, overflow thresholds, exact integers near 2^53 in float engines, huge/tiny exponents, degrees/radians conversions at special angles (`90°`, `180°`, `π/2`) are explicit test classes.
9. **No display-driven rounding:** e.g., `0.1 + 0.2` in exact decimal/rational mode is exactly `3/10` → displays `0.3` as an exact result; in an explicit binary-float mode, it must be marked approximate and must not pretend binary noise is exact. Chained operations use full internal precision, not displayed digits.
10. **Uncertainty propagation:** when uncertainty is entered, propagation method (first-order/interval/Monte Carlo with seed and sample count) is recorded; correlated uncertainty is not silently treated as independent.

---

## 5. Verification Standard (What "Verified" Means)

Mathematical verification has levels; the result provenance must state which was performed:

| Level | Meaning | Examples | Limitations to record |
|---|---|---|---|
| Hand-derived / specification case | Expected value derived independently before running implementation | `sin(30°) = 1/2` in DEG; `2/3 × 3 = 2`; `0.1 + 0.2 = 0.3` exact | Covers only tested cases |
| Algebraic/identity check | Symbolic or structural proof for a transformation rule under stated assumptions | `(a+b)² = a²+2ab+b²`; `√(x²) = |x|` for real x | Rule conditions must be explicit |
| Exact cross-engine check | Independent exact computation (e.g., BigInteger/rational recomputation) | Rational sum/product comparison | Depends on oracle independence |
| Numerical residual/substitution | Substitute approximate root into original equation; compute residual | Newton root of polynomial; ODE residual | Numerical check is not a formal proof; tolerance documented |
| Interval/enclosure check | Rigorous bounding arithmetic where implemented | Certified root enclosure | Only where interval implementation is itself verified |
| Differential oracle (dev-time) | Compare against independent tool (e.g., SymPy/mpmath if approved and licensed) | Large random/structured case sets | Oracle bugs/version/domain differences; not shipped at runtime unless approved |
| Property / metamorphic | `sin(−x) = −sin(x)`, `log(ab)=log a+log b` (domain-respecting), parser round-trip | Broad input sampling | Properties only as strong as stated invariants |
| Formal proof | Machine-checked proof assistant output | Future optional mission | None claimed until actually produced |

**Prohibited:** calling a numeric residual "proof"; calling self-generated expected values "independent verification"; badging results "Verified" when only unit tests passed on a subset; using the same flawed algorithm as both implementation and oracle.

**Current legacy prototype verification status:** `FAIL` for scientific correctness. Only a small set of arithmetic happy paths works (`2 + 3 = 5`, `0.1 + 0.2 = 0.3` after display rounding, `sin 30° = 0.5`, etc.); chained operations, constants in expressions, percent, special angles, and keyboard input have confirmed defects (see audit T1–T34).

---

### 5.0 What `VERIFIED_EXACT` means in the P03 kernel

First the parsed tree is matched against the raw text, so that a parsing error cannot pass as a verified answer. Then each node's value is restated by a second route (unreduced integer equations checked by cross-multiplication; JDK exponentiation for powers) and the published value is checked for canonical form. It is the "exact cross-engine check" level above, with limited independence: the value checks read the parser's tree, which the source check has matched to the text, and both routes use `BigInteger`. The development-time differential oracle is Python's `fractions` module, which reduces by GCD as the engine does. Neither is a formal proof. Coverage by operation: `ENGINE_CONTRACT.md` §12.6.

---

## 5.1 Educational and Adaptive Presentation Correctness (Planned, Normative)

Educational capability never lowers the correctness bar and never becomes an alternative source of mathematical truth (`ENGINE_CONTRACT.md` §7.1):

1. **Kernel/provenance authority:** explanations, hints, step checks, diagrams, and practice feedback derive from the actual kernel result, structured derivation steps, verification record, assumptions, and conditions. An explanation layer must never “fix”, override, or replace a kernel result with prose or an LLM-generated answer.
2. **Faithful transformations:** each displayed step must match a real transformation with input, output, rule, conditions, assumptions, verification status, and limitations. A final answer alone does not justify invented intermediate steps; unsupported trace depth is labeled honestly (`TRACE_UNAVAILABLE`/limitation). Numeric sampling or substitution is never presented as formal proof.
3. **Profile/level invariance:** for the same input and mathematical context, all user profiles (Everyday, Student, Teacher, University, Engineer, Scientist, Programmer, Custom), academic levels (Elementary, Preparatory/Middle, Secondary, Undergraduate, Postgraduate, Advanced, Custom), and explanation levels L0–L6 must present the same mathematical result and the same essential domain, branch, assumption, uncertainty, unit, and safety conditions. Shorter presentations may omit optional depth only.
4. **No fake depth or AI:** no fabricated alternate methods, prerequisite concepts, explanations, hints, practice items, or conversational claims. DeepSeek, Nemotron, or other LLMs are not bundled, downloaded, or called for educational output; restricted conversational ability is not advertised.
5. **Solution checking and hints:** student-entered steps are untrusted input checked against actual rule/condition records and verified derivations. A check reports the located mistake/limitation and does not mark an invalid step accepted; hints reveal only supported content and never alter the verification state. Check My Solution must distinguish “not equivalent within supported scope” from “unsupported/inconclusive”.
6. **Practice/exam practice:** generated exercises use validated parameters, deterministic bounded generation, independently verified answer keys, and explicit scope. No question/answer pair is generated without a verified answer; grading reports exactness/conditions accurately. Exam Practice Mode does not claim official exam equivalence.
7. **Dimensional/physical correctness in explanations:** physics/engineering explanations preserve units, dimensions, assumptions, uncertainty, and safety/scope limitations; no certified-engineering or safety-critical assurance is implied.
8. **Bilingual parity:** English and Arabic explanations express the same rule, conditions, assumptions, and verification state; RTL/bidi notation must not reverse or visually corrupt operators, signs, or numbers. Translation defects are correctness defects.

---

## 6. Required Test Classes for Future Scientific Features

Before any scientific engine ships:

1. Hand-derived golden cases per function/operator (positive, negative, zero, boundary, domain edges, exact special values).
2. Precision tests: exactness labeling, rounding, chained operations from full-precision state, very large/small numbers, `-0`, significant figures.
3. Domain tests: real vs complex modes, branch cuts, singularities, `tan(90°)`, `log(0)`, `sqrt(-1)`, `asin(2)`.
4. Algebraic equivalence tests: simplification/expansion identity under assumptions; condition preservation tests (`x/x`, `(x²−1)/(x−1)`).
5. Equation solver tests: no solution, infinite solutions, multiple roots, extraneous roots, conditional solutions, non-convergence → `INCONCLUSIVE`, singular systems.
6. Numerical stability tests: ill-conditioned inputs, convergence boundaries, iteration limits, divergent integrals/series.
7. Unit tests: dimensional mismatch, conversion round-trips, constants with uncertainty; currency not marked live without source.
8. Metamorphic/property tests and differential oracle runs with recorded versions.
9. Fuzz tests for parser/format/import safety and deterministic structured errors.
10. Resource-budget tests proving cancellation/timeout/limit produce `RESOURCE_LIMIT`/`CANCELLED` without corrupting UI state.
11. Educational/tutor tests once P06/P10 authorize them: every displayed step matches a real rule-linked derivation record; unsupported trace returns honest limitation; same input/context across all profiles/levels yields identical result and essential conditions; L0–L6 never omit domain/assumption/uncertainty/safety conditions; hint/check/practice feedback and answer keys verified independently; English/Arabic bidi parity; no invented alternative methods or LLM output.

Every test record must state command/tool, version, date, input, expected (with source), observed, verdict, and limitations.

---

## 7. References

- NIST Digital Library of Mathematical Functions (https://dlmf.nist.gov/) — **NOT INSPECTED** in this mission; proposed authoritative reference for special functions/branch cuts.
- NIST Fundamental Physical Constants (https://physics.nist.gov/cuu/Constants/) — **NOT INSPECTED**; proposed source for constants/uncertainties.
- BIPM (https://www.bipm.org/) — **NOT INSPECTED**; proposed source for SI definitions/units.
- SymPy documentation (https://docs.sympy.org/) — **NOT INSPECTED**; candidate development-time oracle only, pending license verification.

All external references above remain uninspected. Observed examples in this document (`tan(90°)`, `2÷3×3`, etc.) come from the local Node VM harness results recorded in `docs/audits/INITIAL_BASELINE_AUDIT.md`; P01 added no computational code and no new runtime test claims.
