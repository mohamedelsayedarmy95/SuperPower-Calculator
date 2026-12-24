# MATHEMATICAL ENGINE CONTRACT

**Document ID:** MATH-CONTRACT-001  
**Mission:** CAL-SOVEREIGN-FOUNDATION-01; educational extension consolidated under CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** Specification, partly implemented. The P03 exact kernel (Mission 06) implements the subset recorded in §12; every other capability here remains proposed. Normative for P03+ implementations; educational trace extension is phase-gated P06/P10.  
**Module boundary target:** pure Kotlin/JVM (`:math:contracts`, `:math:parser`, engines, planned `:education:contracts`/`:education:explain`); zero imports from `android.*`, Compose, or persistence frameworks.  
**Related:** `MATHEMATICAL_CORRECTNESS_STANDARD.md`, `docs/architecture/INTELLIGENT_TUTOR_ARCHITECTURE.md`, `docs/architecture/ADAPTIVE_EXPERIENCE_ARCHITECTURE.md`.

---

## 1. Contract Purpose

This contract decouples mathematical computation from presentation, persistence, and Android. It replaces the legacy web prototype pattern where display strings (`"1,000,000"`, `"Error"`, `"0.6666666667"`) are stored in the same mutable field as input and re-parsed with `parseFloat`, and where unary results set an internal flag that silently disables `=` (verified audit defects C-01, C-02, H-05).

Two invariants dominate every rule below:

1. **No display string ever becomes numeric state.** Formatting is downstream of computation only.
2. **No result or silence is allowed to overclaim.** Missing solution ≠ `NO_SOLUTION`; numeric approximation ≠ `EXACT`; timeout ≠ wrong answer; unsupported ≠ zero.

---

## 2. Pipeline (Normative Order)

```
MathematicalInput
  → Input Normalization
  → Lexical Analysis
  → Grammar Parsing
  → Abstract Syntax Tree (versioned, with source spans)
  → Semantic Validation
  → Domain & Assumption Validation
  → Resource Budget Validation
  → Engine Selection
  → Computation
  → Result Verification
  → Explanation Trace
  → Structured Result
  → [Presentation adapter formats for UI; not part of engine]
```

Every stage returns either a success value or a structured failure diagnostic. No stage may throw raw host-language exceptions across the contract boundary; unexpected internal exceptions are mapped to result state `ERROR` with an `INTERNAL_ERROR` diagnostic code (without leaking secrets/paths). Cancellation must not be swallowed or mislabeled as an internal failure; fatal process errors must not be converted into successful results.

**End-to-end budget invariant:** the pre-dispatch budget-validation stage is not the first resource guard. Validate request limits and establish a monotonic deadline before normalization, and enforce bounded input, token count, nesting/depth, AST nodes, numeric literal digits/exponents, expansion/output size and cancellation during each applicable stage, including semantic validation, independent verification, trace generation and serialization. Avoid constructing large integers, strings or trees before checking their cost. A timeout/cancellation must not produce an authoritative success payload. Non-cooperative computations require a qualified isolation/termination strategy before adoption.

### Stage requirements

| Stage | Responsibility | Must Reject / Report |
|---|---|---|
| Normalization | Bound input length; Unicode normalization policy; operator aliases (`×`, `÷`, `−`, `π`, `√`, function aliases per locale); whitespace; decimal separator policy driven by explicit input locale, preserving raw literal for trace | Over-length input; ambiguous mixed decimal separators; control characters |
| Lexing | Produce tokens with start/end offsets and token kind; numeric literal grammar (integer, decimal, scientific notation, bases if enabled by mode) | Malformed numbers, unknown characters, illegal code-like text (`eval`, `<script>`) as plain invalid tokens, never executed |
| Parsing | Precedence/associativity per grammar version; parentheses/grouping; function calls; unary operators; implicit multiplication only if grammar explicitly supports it with documented precedence | Unbalanced delimiters, trailing tokens, impossible constructs, nesting beyond `maxDepth` → `RESOURCE_LIMIT`, never stack overflow |
| AST | Typed immutable node model with source spans; supports expressions, assignments/definitions (phase-gated), relations, unit annotations | Unsupported node kinds outside enabled mode |
| Semantic validation | Resolve identifiers (variables/constants/functions) against context; check arity and argument kinds; validate unit syntax | Unknown identifier/function, wrong arity, invalid unit syntax, unsupported operation → `UNSUPPORTED`/`ERROR` diagnostics |
| Domain & assumption validation | Apply angle mode (DEG/RAD/GRAD), real/complex domain, non-zero denominator conditions symbolically where possible, branch rules, variable assumptions | Out-of-domain literal/operation → `UNDEFINED` with reason; unresolved conditions become explicit assumptions or `CONDITIONALLY_VALID` |
| Budget validation | Validate input size, token count, AST depth, numeric precision, iteration count, sampling count, wall-clock deadline, cancellation token before dispatch | Budget exhaustion → `RESOURCE_LIMIT`; user cancellation → `CANCELLED` |
| Engine selection | Query registered engines by capability, value kind, mode, precision request, verification requirements; deterministic selection order; record selected engine/version | No capable engine → `UNSUPPORTED`; ambiguous unsupported combination → structured diagnostic |
| Computation | Interpret AST; enforce budgets inside loops; cooperative cancellation checks; deterministic given contract inputs | Any limit hit returns budget/cancelled state; no partial fabricated result |
| Verification | Run applicable independent checks (exact recomputation, substitution residual, interval check) per phase; never label numerical check as formal proof | Record method + result (`VERIFIED_*`, `CHECK_FAILED`, `NOT_CHECKED`, `INCONCLUSIVE`) |
| Trace | Rule-linked steps where supported, or explicit `TRACE_UNAVAILABLE`; no fabricated explanation | Trace must not misstate transformations or discard conditions |
| Structured result | Immutable envelope with result state, payload/value kinds, assumptions, domain, units, precision, provenance, diagnostics | Presentation receives only this envelope |

---

## 3. Result States

Exactly the controlled result states (additional internal subtypes allowed, wire names stable):

| State | Meaning | Required accompanying data |
|---|---|---|
| `EXACT` | Mathematically exact result under stated domain/assumptions | Exact value representation; domain/assumptions (may be empty); provenance |
| `APPROXIMATE` | Numerical approximation with explicit precision/error basis | Value, precision/tolerance, algorithm/engine id, domain; never shown as exact |
| `CONDITIONALLY_VALID` | Result valid only under listed conditions/assumptions | Value/transformation, explicit condition set, what happens when conditions fail |
| `NO_SOLUTION` | Proven absence of solutions under the explicitly stated domain and problem | Domain, proof/engine justification; forbidden if solver merely failed to find one |
| `INFINITE_SOLUTIONS` | Solution set is infinite (e.g., identity/parametric family) | Parametrization/domain/conditions |
| `UNDEFINED` | Mathematically undefined (division by zero, outside real domain in real mode, indeterminate form) | Reason code, offending subexpression span, domain |
| `INCONCLUSIVE` | Computation could not establish a result (solver didn't converge, incomplete theory, undecidable within scope) | Reason, residual/diagnostic, budget usage; distinct from `NO_SOLUTION` |
| `UNSUPPORTED` | Operation/type/mode outside implemented capability | Capability id/version, reason; UI shows honest unsupported state |
| `RESOURCE_LIMIT` | A budget (size/depth/precision/iterations/time/memory/concurrency) was exceeded | Which budget, limit, observed consumption, partial diagnostics (no fabricated value) |
| `CANCELLED` | User/system cancellation | Stage at cancellation; no result payload |
| `ERROR` | Invalid input, semantic error, storage/contract failure, or internal error | Diagnostic category, message key for localization, source spans; internal details safe |

**Rules:**
- Failure to find a solution must never automatically become `NO_SOLUTION`; default is `INCONCLUSIVE` unless the engine can justify proof under the domain.
- A symbolic unevaluated form (e.g., `Integral(exp(x^2), x)`) may be a valid exact/symbolic payload with state `EXACT` or `UNSUPPORTED` depending on whether the operation's contract requires closed form; status must be explicit.
- `ERROR` must not be stored as a calculable value; subsequent operations on an error require a new valid input, never propagation as if it were a symbol.
- A failed required verification (`CHECK_FAILED`) invalidates the candidate result. Return `ERROR` for an established internal inconsistency or `INCONCLUSIVE` when correctness cannot be established; do not expose the rejected candidate as an authoritative or reusable answer. A required but unavailable/inconclusive verification must also prevent a verified-success claim. Optional verification not performed may accompany an otherwise supported result only with an explicit `NOT_CHECKED` status and no verification badge. A failed derivation check cannot be displayed as a valid step; report the trace limitation separately if the final result has independent support.
- UI strings are localization keys derived from states/diagnostics, never raw engine text concatenated from untrusted input.

---

## 4. Conceptual Kotlin/JVM Interfaces (Specification Only — Not Compiled)

This sketch predates the implementation. The compiled P03 types differ (§12.5) and are authoritative for what exists.

```kotlin
// Package placeholder: proposed, not created.
@JvmInline value class InputText(val value: String)

enum class ResultState {
    EXACT, APPROXIMATE, CONDITIONALLY_VALID, NO_SOLUTION, INFINITE_SOLUTIONS,
    UNDEFINED, INCONCLUSIVE, UNSUPPORTED, RESOURCE_LIMIT, CANCELLED, ERROR
}

enum class AngleMode { DEGREES, RADIANS, GRADIANS }
enum class NumberDomain { REAL, COMPLEX }

data class Assumption(val subject: String, val condition: String, val origin: String)

data class Diagnostic(
    val code: String,              // stable taxonomy id, e.g. MATH_DIVISION_BY_ZERO
    val severity: Severity,        // INFO, WARNING, ERROR
    val span: SourceSpan?,         // AST/source location when available
    val arguments: Map<String, String> = emptyMap()
)

data class PrecisionInfo(
    val exact: Boolean,
    val significantDigits: Int? = null,
    val rounding: String? = null,  // e.g. HALF_EVEN, documented policy
    val absoluteErrorBound: String? = null // decimal string / interval reference if known
)

data class SourceSpan(val start: Int, val end: Int, val sourceId: String)

data class Budget(
    val maxInputChars: Int,
    val maxTokens: Int,
    val maxAstDepth: Int,
    val maxPrecisionDigits: Int,
    val maxIterations: Long,
    val maxSamplingPoints: Int,
    val deadlineMillis: Long,
    val cancellation: CancellationToken
)

interface CancellationToken { fun isCancelled(): Boolean }

data class ComputationRequest(
    val expression: InputText,
    val angleMode: AngleMode,
    val domain: NumberDomain,
    val budget: Budget,
    val context: EngineContext = EngineContext.EMPTY // variables, unit system, precision target
)

data class Provenance(
    val engineId: String,
    val engineVersion: String,
    val grammarVersion: String,
    val contractVersion: String,
    val modeSummary: Map<String, String>,
    val verification: VerificationRecord,
    val timestampUtc: String? // optional; deterministic tests may omit
)

data class VerificationRecord(
    val method: String,            // e.g. EXACT_RECOMPUTATION, SUBSTITUTION_RESIDUAL, NONE
    val status: String,            // e.g. CHECKED_PASS, CHECK_FAILED, NOT_CHECKED, INCONCLUSIVE
    val tolerance: String? = null,
    val limitations: List<String> = emptyList()
    // Never encodes "formally proven" unless a formal proof artifact exists.
)

data class EngineResult(
    val state: ResultState,
    val payload: ResultPayload?,   // sealed hierarchy: ExactValue, SymbolicExpr, ApproxValue, SolutionSet, etc.
    val assumptions: List<Assumption> = emptyList(),
    val diagnostics: List<Diagnostic> = emptyList(),
    val units: UnitExpression? = null,
    val precision: PrecisionInfo,
    val provenance: Provenance,
    val trace: List<TraceStep>? = null // null => TRACE_UNAVAILABLE (explicit in serialization)
)

interface MathEngine {
    val descriptor: EngineDescriptor      // id, version, supported capabilities/domains/kinds, cancellation support
    fun evaluate(request: ComputationRequest): EngineResult
}
```

Serialization/wire schema for notebook/replay is a separate versioned DTO layer mapping to these types; engines do not own transport formats.

---

## 5. Math Input Language Contract (Initial Scope Proposal)

To keep P03 bounded while allowing growth (the grammar P03 actually accepts is §12.2; named constants, function calls and angle modes are deferred):

- **P03 grammar target:** decimal/integer literals, `+ − × ÷ ^` with documented precedence and right-associative exponentiation, unary minus with explicit precedence rule, parentheses, named constants (`π`, `e`) treated by exact/symbolic policy, function calls with validated arity, degree/radian/gradian mode attached to trig semantics, implicit multiplication only if specified and tested (otherwise require explicit `×` with a diagnostic).
- **Explicitly deferred:** assignment/variables persistence (P04), symbolic calculus/solvers (P06), matrices/vectors (P08), unit annotations (P08), programmer bases/bitwise (P09), custom user functions (later approval).
- Unsupported syntax in a phase returns a localized `UNSUPPORTED`/parse diagnostic — never silently guesses.
- Grammar is versioned; parser round-trip/AST snapshots are tested; no host-language evaluation is ever used.

### 5.1 Worked Contract Semantics (Correct Target Behavior)

| Expression | Mode | Required result behavior |
|---|---|---|
| `1000 × 1000 + 1` | default exact | `EXACT 1,000,001`; operator precedence respected; no intermediate rounding/grouping affects value |
| `2 + 5 sin` / `2 + sin(5°)` | DEG | `APPROXIMATE ≈ 2.0871557427…` with tolerance/precision recorded (or exact/symbolic form where implemented), and `=` always works on pending binary operation |
| `2 + π` | default | Exact symbolic `2 + π` or approved approximate form; never "does nothing" |
| `2 ÷ 3 × 3` | exact mode | `EXACT 2`; approximate mode displays full-precision-backed value with approximation label and documented rounding |
| `1 ÷ 0` | real/complex | `UNDEFINED` (DivisionByZero); not `Infinity` |
| `tan(90°)` | DEG exact/symbolic-aware | `UNDEFINED` (singularity) or symbolic complex infinity notation with explicit state; never `1.633124e+16` |
| `cos(90°)` | DEG | `EXACT 0` if exact/trig-special reduction supported; otherwise `APPROXIMATE` with tolerance, never raw `6.123234e-17` shown as exact |
| `√(x²)` | real, symbolic | `|x|` with support/assumption explanation; `x` only if assumption `x ≥ 0` |
| `x/x` | symbolic | simplification allowed only as `1` with condition `x ≠ 0` (or conditional equivalence), not unqualified identity |
| `x² = 4` | real solve | `NO_SOLUTION` forbidden; result `{x = −2, x = 2}` with domain |
| `x² + 1 = 0` | real solve | `NO_SOLUTION` (proven under REAL) with domain; in COMPLEX mode `{−i, i}` |
| `x² + 1 = 0` where solver times out | any | `RESOURCE_LIMIT` or `INCONCLUSIVE`, never `NO_SOLUTION` |
| `sin(2 m)` / `1 m + 1 s` | units | `ERROR`/`UNDEFINED` dimensional mismatch diagnostics; no numeric coercion |
| `∫ e^{x²} dx` | symbolic integrate | Non-elementary: return unevaluated/special-function representation or `UNSUPPORTED` with explanation; never fabricate an elementary antiderivative |

These examples are acceptance targets for P03+ tests, not current capabilities.

---

## 6. Engine Selection and Fallback Policy

1. Selection is deterministic: `(capability, value kinds, mode, domain, precision request, verification requirement)` → highest-priority registered engine.
2. Exact results are preferred when the operation is closed under exact arithmetic and no approximation was requested.
3. Approximate fallback is allowed only when the result state is `APPROXIMATE` (or symbolic unevaluated is acceptable per contract) and the user-facing result/provenance exposes approximation and precision.
4. Silent fallback from requested exact to approximate is prohibited unless configured mode explicitly permits it and the result is labeled.
5. Engine descriptors declare cancellation support and maximum supported precision; callers validate before dispatch. Engines lacking reliable cancellation cannot run unbounded work on the UI process; they must be sandboxed/worker-isolated before production adoption.
6. Engine output is never mutated by presentation; multiple views (plain, fraction, scientific notation, DMS, units) are formatting adapters over the same value.

---

## 7. Calculation Passport and Trace Contract

A **Calculation Passport** is structured provenance attached to each result (proposal; implementation phase P03/P04):

- Input expression snapshot (raw + normalized) and input mode (angle, domain, locale separators).
- Result state and value representation/format variants.
- Assumptions and domain restrictions.
- Units/dimensions and uncertainty (where applicable).
- Engine id/version, grammar version, contract version, app version.
- Precision/rounding info and verification record (method, status, limitations).
- Diagnostics and trace availability.

**Trace requirements:**
- Each step must be rule-linked to an actual transformation performed by the engine with preconditions; no templated fake explanations.
- If trace is absent (e.g., numeric library), emit `TRACE_UNAVAILABLE` honestly.
- Explanation text is localized from structured trace data at the presentation layer, not generated by a language model and not stored as a mathematical proof claim.
- Solution replay re-runs the recorded inputs/versions/budgets; if versions differ, replay marks compatibility/limitations rather than asserting identical result.

### 7.1 Educational Derivation Trace Extension (Planned P06/P10, Normative Direction)

The educational pipeline is `Mathematical Kernel → Problem Classification → Solution Strategy → Structured Mathematical Derivation → Verification Engine → Educational Explanation Engine → Adaptive Presentation`. The following requirements extend the trace contract; they do not create a parallel math engine and are not implemented in P01.

1. **Mandatory transformation envelope:** every trace step identifies at least: `stepIndex`, structured input, structured output, transformation rule identifier/version (and human rule reference when verified), required conditions, assumptions, verification status/method, uncertainty/approximation status, and limitations. A step lacking an actual transformation rule is not emitted.
2. **Origin during solving:** steps are captured while the derivation engine performs the operation. Retrospective prose generation from a final answer is prohibited. If the actual engine cannot emit a trustworthy step for an operation, the contract reports `TRACE_UNAVAILABLE` or a structured limitation for that segment.
3. **Problem classification and strategy:** classification (problem kind/domain/requested target) and chosen solution strategy are explicit structured records with rule/version identifiers. Alternative strategies are listed only when implemented and verified; no fictitious alternative methods.
4. **Verification truthfulness:** verification records identify method, scope, assumptions, tolerance/error basis, and limitations. Numerical substitution/residual/sampling is never labeled formal proof; `NO_SOLUTION` still requires proof under the stated domain; `INCONCLUSIVE` remains distinct.
5. **Explanation consumption:** the Educational Explanation Engine selects/localizes from structured trace data; it never alters a value, rule, condition, or verification status. Reasons and prerequisite-concept explanations must be tied to real rule/content records.
6. **Adaptive presentation:** user profile, academic level, and explanation preference (L0–L6) affect explanation depth and interaction only. For the same input and mathematical context, the mathematical result and essential conditions/assumptions/uncertainty/safety limitations are invariant across profiles and levels. Presentation must not hide an approximation label, domain restriction, or unsupported state.
7. **Local practice/checking (P10/P11):** any hint, student-step check, practice/exam generator, or answer key uses deterministic bounded rules, validated parameters, and independently verified answer keys. Student-entered steps are untrusted input validated against rule/condition records, not executed or fed to dynamic evaluation.
8. **Localization:** English and Arabic explanation strings are keyed to structured steps/rules with tested mathematical bidi/RTL presentation; translation must preserve rule meaning, conditions, and limitations.

---

## 8. Error Taxonomy (Initial Stable Codes)

Proposed categories (P03 finalizes exact strings):

- Input: `INPUT_EMPTY`, `INPUT_TOO_LONG`, `INPUT_ILLEGAL_CHARACTER`, `NUMBER_MALFORMED`, `DELIMITER_UNBALANCED`
- Parse/semantic: `SYNTAX_UNEXPECTED_TOKEN`, `UNKNOWN_IDENTIFIER`, `UNKNOWN_FUNCTION`, `ARITY_MISMATCH`, `OPERATION_UNSUPPORTED`
- Math: `DIVISION_BY_ZERO`, `DOMAIN_OUT_OF_RANGE`, `SINGULARITY`, `DIMENSION_MISMATCH`, `INDETERMINATE_FORM`, `OVERFLOW`, `UNDERFLOW`, `NO_CONVERGENCE`, `NO_SOLUTION_PROVEN`, `INFINITE_SOLUTIONS`
- Resource/control: `BUDGET_INPUT`, `BUDGET_DEPTH`, `BUDGET_PRECISION`, `BUDGET_ITERATIONS`, `BUDGET_TIME`, `BUDGET_MEMORY`, `BUDGET_CONCURRENCY`, `CANCELLED`
- System: `INTERNAL_ERROR`, `PERSISTENCE_INVALID`, `IMPORT_INVALID`, `UNSUPPORTED_PLATFORM_STATE`
- Added by P03: `VERIFICATION` (a check did not run or could not conclude) and `TRACE` (no solution steps)

Each diagnostic has a stable code, severity, optional span, and localization arguments. Messages never include secrets or raw stack traces shown to users.

---

06B bound-profile additions (candidate, NOT RUN): `SEM_UNKNOWN_NAME` → `UNKNOWN_IDENTIFIER` (UNSUPPORTED); `SEM_MISSING_BINDING` → `MISSING_BINDING` (ERROR); `SEM_BINDING_REFERENCE_REQUIRED` → `SYNTAX_UNEXPECTED_TOKEN` (ERROR); `TRACE_BINDING_UNAVAILABLE` → `TRACE` (optional trace unavailable); `TRACE_BINDING_UNSUPPORTED` → `OPERATION_UNSUPPORTED` (required trace UNSUPPORTED). Existing literal taxonomy unchanged. Full scope in [P04 structured contract](P04-STRUCTURED-EXACT-OPERAND-CONTRACT.md).

## 9. Persistence/Replay Boundary Relevant to Engines

- Engines are pure with respect to external I/O; they do not read/write storage, network, clipboard, or Android context.
- Stored history/notebooks store either exact value payloads (versioned schema) or reproducible input+mode+budget+engine-version records — never display-formatted numeric strings as the only numeric truth.
- Deserializing stored values validates schema, types, bounds; invalid records surface `PERSISTENCE_INVALID` and do not crash the UI (legacy T16 showed corrupt localStorage crashed `addToHistory`).

---

## 10. Versioning and Compatibility

- `contractVersion`, `grammarVersion`, and each `engineVersion` are explicit and included in provenance.
- Breaking changes to result payload schema or semantics increment versions and provide migration/read compatibility for stored notebooks.
- Deterministic tests pin expected semantic behavior across versions; changes require documented rationale.

---

## 11. Open Questions Before P03 Implementation

1. Exact/symbolic numeric core selection and licensing (see dependency register) — PROTOTYPE-ONLY custom rational/decimal core may be required first.
2. Scope of implicit multiplication and juxtaposition precedence.
3. Complex-mode UX and exact representation of algebraic numbers (e.g., `√2`, `π` symbolic vs decimal-only phase).
4. Whether trig exact special-angle reduction ships in P03/P04 or is deferred to symbolic engine P06 (until then, trig results must be labeled `APPROXIMATE` with tolerances; singular detection at exact degree multiples may still be required to avoid `tan(90°)` defect).
5. Storage wire schema for exact rationals/symbolic expressions.
6. Mandatory verification level per feature and how `VERIFIED` badges may be shown without overclaiming.
7. Educational specification items pending P06/P10: exact `DerivationStep` schema beyond the §7.1 envelope, rule-ID registry, localization content model, strategy/classification taxonomy, and practice/exam generator contracts (also see `ARCHITECTURE_DECISIONS.md` open questions 9–12). None are implemented or authorized by P01.

---

## 12. P03 Implementation Record (`P03-EBNF-1`, `P03-EXACT-4`, `P03-CONTRACT-4`)

This section records what Mission 06 built and closures 06A and 06A-FINAL corrected (`docs/reports/CAL-SOVEREIGN-MATHEMATICAL-KERNEL-CLOSURE-06A-REPORT.md`, `docs/reports/CAL-SOVEREIGN-MATHEMATICAL-KERNEL-CLOSURE-06A-FINAL-REPORT.md`). The pre-P04 audit tightened parser literal admission, immutable grouping spans and trace references. Where an earlier section is broader, the broader text remains a proposal. A change to accepted input, to a computed value or disposition, or to a result type increments the matching identifier.

### 12.1 Modules and entry point

| Module | Contents | Depends on |
|---|---|---|
| `:math:contracts` | `Rational`, exact values, result types and states, diagnostics, budgets, invocation context, verification and trace types | Kotlin stdlib |
| `:math:parser` | lexer, shunting-yard tree builder, immutable `Expr` tree with source spans | `:math:contracts` |
| `:math:engine-exact` | admission, evaluation, source-correspondence and value verification, rendering, trace assembly | `:math:contracts`, `:math:parser` |

`ExactEngine.evaluate(ComputationRequest): MathResult` is the only computation path. The pipeline is parse, evaluate, verify, render, trace, completion check. It reads no storage, network or Android API. The only state an engine keeps between calls is its count of active evaluations.

One `ExactEngine` runs at most 2 evaluations at once. A further call does not wait: it returns `RESOURCE_LIMIT` / `LIMIT_CONCURRENCY` (`BUDGET_CONCURRENCY`), or `CANCELLED` if cancellation was already requested. The slot is released after success, failure, cancellation or an unexpected exception. The limit belongs to the instance, not the process, so a consumer that needs it must share one engine.

`ExpressionParser.parse` is public and enforces input, workspace, source identifier (1 to 64 characters) and canonical literal component caps. The AST owns immutable grouping lists, ordered from innermost to outermost, including at the JVM boundary.

### 12.2 Grammar `P03-EBNF-1`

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

- `^` is right-associative and binds tighter than a prefix sign: `2^3^2` is 512, `-2^2` is −4, `(-2)^2` is 4, `2^-3` is 1/8.
- Whitespace is U+0009–U+000D and U+0020 only. The only non-ASCII input accepted is three operator aliases: `−` (U+2212), `×` (U+00D7), `÷` (U+00F7). No Unicode normalisation is applied.
- No implicit multiplication, scientific notation, grouping separators, names, constants or functions. A decimal needs digits on both sides of the point.
- Spans are half-open UTF-16 ranges into the raw input with 1-based line and column; CR LF is one line break and tabs are not expanded. Parentheses are recorded on the node they enclose and are not nodes.
- A name followed by `(` is `SEM_UNKNOWN_FUNCTION` (`UNSUPPORTED`); a name otherwise is `LEX_UNEXPECTED_CHAR`. `,` is `SEM_AMBIGUOUS_INPUT` (`ERROR`). `%`, `!` and `=` are `SEM_UNSUPPORTED_OPERATOR` (`UNSUPPORTED`).

### 12.3 Exact semantics

Every value is a `Rational`: coprime `BigInteger` components, positive denominator, sign carried by the numerator, zero as 0/1, each component at most 8192 bits. It renders as `n` when the denominator is 1 and as `n/d` otherwise. No `Double` or `Float` is used.

| Operation | Rule |
|---|---|
| Decimal literal | unscaled digits over 10^scale, then reduced |
| `+`, `−` | T3: over the least common multiple of the denominators |
| `×` | T2: cross-cancel before multiplying |
| `÷` | T5: multiply by the normalised reciprocal; a zero divisor is `UNDEFINED` / `ARITH_DIVISION_BY_ZERO` |
| `^` | T4/T6: integer exponent only, by left-to-right square-and-multiply; a negative exponent takes the reciprocal |

The evaluator visits children left first. The power operation validates the computed exponent before applying power rules. It must be a whole number after reduction (`2^(4/2)` is 4; `2^0.5` is `UNSUPPORTED` / `SEM_NON_INTEGER_EXPONENT`) with magnitude at most 1000. `0^0` is `UNDEFINED` / `ARITH_ZERO_TO_ZERO` and zero to a negative power is `UNDEFINED` / `ARITH_ZERO_TO_NEG`. Sizes are settled from the operands before building:

- the two cross products of `+` and `−` and their sum may reach 2 × 8192 + 1 bits, because cancellation can shrink them;
- a product has `bits(x) + bits(y)` bits or one fewer; when that bit decides, `|x|` is compared with `(2^budget − 1) / |y|` first;
- for a power the larger of numerator and denominator is raised first, so an infeasible component costs no work on the other;
- the exact length of the fraction or decimal text, sign, point and whole digits included, is checked before the text is built.

An `ExactDecimal` refuses a spelling with more decimal places than the bit length of its denominator allows.

The default representation is the canonical fraction. A caller may require a decimal: it exists only when the denominator is 2^i·5^j (T8) and is otherwise `UNSUPPORTED` / `SEM_NON_TERMINATING_DECIMAL`. Nothing is rounded or silently switched to another representation.

### 12.4 Budgets and dispositions

Defaults are the maxima. A caller may only lower them.

| Budget | Maximum | Checked at |
|---|---|---|
| input length (UTF-16 units) | 4096 | before lexing |
| digits per literal | 1024 | lexing |
| tokens | 2048 | lexing |
| parenthesis depth | 64 | parsing |
| tree depth / nodes | 4096 / 4096 | parsing |
| exponent magnitude | 1000 | evaluation |
| bit length of a canonical component | 8192 | parsing and evaluation, predicted or observed |
| operations / loop iterations | 10,000 / 100,000 | operations in evaluation; iterations in lexing through trace, except verification |
| workspace | 16,777,216 logical units | before each allocation it covers, in every stage |
| active evaluations per engine | 2 (fixed) | admission |
| verification integer operations | 10,000 (own counter) | verification |
| verification iterations | 100,000 (own counter) | verification |
| verification integer bits | 24,578 (3 × 8192 + 2) | before the verifier builds an integer |
| result length (units) | 8192 | formatting |
| trace steps / payload units | 1024 / 65,536 | trace |
| deadline | 5000 ms, monotonic | every checkpoint |

**Workspace units** (`WorkspaceUnits`) are byte-equivalent sizes of an accounting model: a small record 48, a reference 8, text 48 + 2 per character, an integer 48 + 1 per 8 bits. Kept items (input, tokens, syntax nodes, values, checks, trace steps, rendered text) stay charged; they are charged before they are built, except computed values, which are built under an envelope and charged before it is released. Numeric work is charged by envelope, `operation(b) = 24 × integer(b)`, held from before the operation starts until its result is charged or dropped:

| Envelope held around | `b` | Units at the production caps |
|---|---|---|
| converting one decimal literal | 4 × its characters | at most 13,440, plus the reduced retained value |
| testing an ambiguous integer spelling under a lowered cap | bit budget + 1, plus temporary threshold text bounded by the bit budget | only when the literal could exceed the lowered cap |
| evaluating one node | 2 × bit budget + 1 | 50,304 |
| one value check, or the canonical check | verification bit cap | 74,880 |
| formatting | bit budget + 4 | 25,728 |
| writing out a decimal, in addition | 4 × its length + bit budget, plus 4 × its text | at most 189,760 |
| sizing one value for the trace | one `integer(bit budget)` only | 1,072 |

Integer admission compares significant digits with the decimal spelling of 2^cap − 1 when bounds from decimal length cannot decide. A predicted refusal gives a proven lower bound on required bits. Decimal conversion may temporarily exceed a caller’s lowered canonical cap. The lexer bounds raw operands to at most 1024 digits and one point, so 4 × the token length is at most 4100 bits, below the 8192-bit factory bound. The parser reduces first and checks both canonical components, reporting the observed larger bit length. Thus `0.5000` fits a two-bit cap, `0.25` requires three, and the denominator 1 makes even zero impossible at a zero-bit cap. Lexer errors and lexical limits are evaluated before parsing. Grouping reserves temporary list storage while charging the retained node, span and immutable snapshot.

Evaluation, verification and formatting envelopes shrink when their corresponding numeric caps are lowered. Verification always runs and its envelope is the widest of the ones every request takes, so a request with default numeric caps needs a little over 75,000 units however small the expression; below that it ends in `BUDGET_MEMORY`, under `OPTIONAL` verification too. The total is checked, with saturating addition, before the charge is taken; exceeding it is `LIMIT_MEMORY` (`BUDGET_MEMORY`). It is **not** a heap limit: object layout, garbage, JDK internals, the caller's own strings and short-lived copies of input text are not counted. The engine starts no threads.

Exceeding a budget gives `RESOURCE_LIMIT` with the limit, the observed or predicted amount, and the stage. A requested cancellation gives `CANCELLED` and takes precedence over every disposition the engine reaches; a deadline that has passed by completion replaces any outcome except a cancellation or an earlier limit, so a late answer is not delivered. No result without a value carries a reusable number or a trace. An unexpected `RuntimeException` becomes `ERROR` / `INTERNAL_ERROR`; JVM `Error`s such as out-of-memory are not caught.

Result states produced: `EXACT`, `UNDEFINED`, `INCONCLUSIVE`, `UNSUPPORTED`, `RESOURCE_LIMIT`, `CANCELLED`, `ERROR`. `APPROXIMATE`, `CONDITIONALLY_VALID`, `NO_SOLUTION` and `INFINITE_SOLUTIONS` are declared and never produced by P03.

Declared because the mission taxonomy requires them, and never produced: `ARITH_OVERFLOW_LIMIT` (oversize values report `LIMIT_BIT_LENGTH`), `VERIFY_INCONCLUSIVE` (the verifier answers pass, mismatch or unavailable), `VERIFY_NOT_RUN` and `TRACE_ORIGIN_INVALID` (steps are built only from execution events).

### 12.5 Public shapes

- `ComputationRequest(expression, budget, verification, trace, representation, cancellation, sourceId)`. There is no angle mode, number domain, variable context or timestamp because nothing in P03 reads one.
- `MathResult` is a sealed hierarchy: only the `Exact`, `Approximate` and `ConditionallyValid` variants can hold a value, and P03 produces only `Exact`. Every result carries its diagnostics, and its metadata carries the budget and versions.
- Diagnostics have a stable code, severity, span, arguments, a localisation key and an English fallback. `DiagnosticCode.contractCategory` maps each code to §8.

### 12.6 Verification: method, coverage and limits

`OPTIONAL` may answer unchecked and says so. `REQUIRED` returns no value without a complete check.

| Outcome | `OPTIONAL` | `REQUIRED` |
|---|---|---|
| source check, every value check and the canonical check passed | value, `VERIFIED_EXACT`, full-expression scope | same |
| any check failed | `ERROR` / `VERIFY_MISMATCH`, no value | same |
| verification budget exhausted, or a required check missing | value, `NOT_CHECKED`, with a diagnostic and the limitation | `INCONCLUSIVE` / `VERIFY_UNAVAILABLE` |

| Operation | How it is checked |
|---|---|
| the tree is the one the text spells | the tree is written back symbol by symbol against the raw text, with each child's allowed position and each node's source range checked (structural check) |
| integer and decimal literals | digits re-read by Horner's scheme (the first digit taken as it is, each later one a counted multiplication and addition), compared by cross-multiplication |
| unary `+`, `−` | direct integer equation |
| `+`, `−`, `×`, `÷` | unreduced textbook formula, compared by cross-multiplication |
| `^` | JDK `BigInteger.pow`, after a size check |
| published value | equals the root value and is canonical (structural check) |

Neither the source check nor the value checks reuse the parser or the evaluator's arithmetic. They do read the parser's tree and rely on `BigInteger`, so a `BigInteger` defect would not be seen. The source check follows from the grammar being unambiguous; it is argued, not formally proven. The verifier shares the request's deadline, cancellation and workspace; exhausting one of its own three counters means unchecked, not wrong. A `VERIFIED_EXACT` record must contain the source check, and a result without a value can carry neither verified disposition.

The operation counter covers every multiplication, addition, subtraction, negation, power and gcd the verifier performs, and the bit cap is applied before each. A legal expression can therefore use up the 10,000 operations: a sum of 1,000 two-digit literals is verified and a sum of 1,001 is not. Such a request is reported unchecked (`OPTIONAL`) or `INCONCLUSIVE` (`REQUIRED`), never as a mismatch.

### 12.7 Trace

`NONE` keeps nothing. `OPTIONAL` drops a trace that would exceed its budgets and says why. `REQUIRED` then returns `RESOURCE_LIMIT`. A trace is complete or absent, never partial. Steps are recorded from the operations the evaluator executed, in order, each with operands, result, rule, conditions, source span and verification state.

| Rule identifier (version 1) | Operation |
|---|---|
| `decimal.to-rational` | decimal literal |
| `T7.unary-plus`, `T7.unary-minus` | sign |
| `T3.add-lcm`, `T3.subtract-lcm` | addition, subtraction |
| `T2.multiply-cross-cancel` | multiplication |
| `T5.divide-by-reciprocal` | division |
| `T4.power-positive`, `T6.power-negative` | power by sign of the exponent |
| `power.zero-exponent`, `power.zero-base` | the two trivial powers |

Integer literals are operands, not steps. An operand reference is either null for a source operand or a nonnegative index strictly before the consuming step. The payload budget counts 16 units per step, 4 per condition, the result's estimated decimal length, and 4 per operand (plus its length when no earlier step produced it). It bounds retained content; it is not a heap measurement.

### 12.8 Display and re-entry

Fraction text is computed lazily and should be requested off the Android main thread. Input limits are stricter than output limits. A canonical signed fraction can be up to 4936 UTF-16 units, against 4096 input units and 1024 digits per literal. Finite exact decimals can also exceed the literal digit cap. The typed value is authoritative. Preserve and display it without truncating or auto-inserting its formatted text. User-pasted text goes through the grammar and input limits. A structured Ans/re-entry mechanism requires its own reviewed contract. See the [pre-P04 regression evidence](../reports/CAL-SOVEREIGN-PRE-P04-FINAL-AUDIT-REPORT.md).

## 13. P04 bound exact profile — 06B source candidate

06B source candidate `034088caf5be7ba05cb037bc383f5830380119d8` / `dd4d7f6732deabbae6c0071ac2726efa599bcd98`; three linear source commits over `5feb43a425ec8af6aa2fe790d05877318b24a943`. 25 source/test/resource paths changed, six new files, no removals. 44 new JUnit methods (12 contracts,6 parser,20 exact engine,6 app), 50 additional runner cases conditional on both app variants, 1033 total expected, **NOT RUN**. Prior actual 983-case evidence remains at 3a2dd75d79c3915a7b3027f44b6e5d68be2013c3 only. No production bound dispatch, Ans/Mem/variable controls, session bank, history/schema mutation, Gradle, CI, APK, device, new dependency or promotion.

The literal entry point remains P03-CONTRACT-4/P03-EBNF-1/P03-EXACT-4 and schema-1 history identity. Explicit `ExactRequestProfile.BOUND` selects P04-CONTRACT-1/P04-EBNF-1/P04-EXACT-1 with immutable `ExactBindingSnapshot`; bound grammar adds typed NAME atoms Ans, Mem, A–Z only. Known absent binding and numeric-only bound request fail explicitly. Same ExactEngine, existing budgets, separate all-slot input workspace charge, one operation per binding occurrence and preflight magnitude checks. Independent source walker checks maximal raw spelling, slot, source span/grouping/precedence, and verifier compares each leaf against captured premise, then existing equations; full bound coverage uses exact check identities, not only count. Checked scope FULL_EXPRESSION_WITH_BINDINGS describes current arithmetic relative to given inputs, not transitive proof of prior provenance. No display-string reentry. Success carries referenced binding evidence only; non-value result has no premise evidence. Bound trace NONE, OPTIONAL explicit unavailable, REQUIRED unsupported. Literal trace remains unchanged. Application adapter supports injected bound snapshots with exact premise/evidence matching and localized diagnostics, but production session still constructs literal requests. See [contract](P04-STRUCTURED-EXACT-OPERAND-CONTRACT.md) §§9–11 and [06B report](../reports/CAL-P04-GITHUB-DIRECT-ENGINEERING-06B-REPORT.md). Independent source and local qualification required before use.

### 13.1 Batch 04 actual local qualification — 2026-12-22

Director-supplied DeepSeek V4.1 Flash 1214 Free (OpenCode, provider opencode, model ID deepseek-v4.1-flash-free) report: single authorized guarded offline Batch 04 invocation PASS at `e56c21b35ec413b97a326f745cf7ef423fb5773d` / `a1ba60b21e99baad6a999fdfa4b4b08864fd54b1`, with Muse Spark source-accepted `034088caf5be7ba05cb037bc383f5830380119d8` / `dd4d7f6732deabbae6c0071ac2726efa599bcd98`. Actual 1033/1033 host-JVM cases (80 contracts,118 parser,597 exact,4+4 design-system,115+115 app), zero failures/errors/skips, 66 fresh XML, 44 new methods/50 additional runner cases, exact prior 983 testcase multiset preserved, 158/158 tasks, 14 in-process Kotlin compiler completions, zero compiler warnings/errors, both lint variants zero errors/fatals and two historical warnings each, 598/598 cached artifact SHA-256 pins, all three guards, no downloads or APK. Started 2026-12-22T17:31:21.4959949Z, exit 0 at 17:34:23.6639697Z, reported 3m1s. Log SHA-256 6FDDFF13AA7C5B9771B009A6F6E81A300BC5113C13780B3FAF56914DFB0E8915. GPT-6.2 verified private remote ref/tree, accepted source tree, nine docs-only paths from source to tested publication, nontruncated full recursive trees, 62-path diff vs unchanged main, protected build/dependency/manifest/legacy/workflow paths unchanged and zero Actions runs. Local raw evidence not independently accessed by intake author. D-45 consumed; no subsequent build authorized.

R1: actual compilation and all 44 new test methods established for this tested graph/identity; no claim beyond it. R2: adapter's premise occurrence validation is not a second independent arithmetic proof; non-premise checked authority rests with trusted engine, and production bound-route trust boundary requires focused review before activation. R3: descriptive/forgeable public origin/record metadata remains non-authenticating; no untrusted history authority. R4: existing unused-wide-slot test's 400-unit limit can fail before unused slot charge, so specific isolation is unproved. R5: adapter test covers MessageKeys, not literal EN/AR text; source strings were independently diff-reviewed, not runtime localization-qualified. R4/R5 remain open test debt. Android IO/lifecycle/restart/IME/accessibility/physical-device evidence NOT RUN; no APK, bound production dispatch, Ans, memory or variables yet. Next separately authorized focused 06B evidence-strengthening/trust-boundary increment, not a fresh full-engine audit: isolate unused-slot workspace charge using paired same-expression controls and add deterministic localized-resource evidence, inspect the real production authority path against approved §10.2 contract without expanding engine trust, preserve all 1033 cases and require review plus separately authorized qualification of actual changes. No 06C activation until applicable closure gates; 06D remains separate.

[Evidence intake](../reports/CAL-P04-DIRECT-BATCH-04-LOCAL-QUALIFICATION.md). No contract semantics changed.

### 13.2 06D empty-memory premise origin — source candidate, 2026-12-23

`BindingOriginKind` gains `EMPTY_MEMORY_ZERO_BASELINE`. It marks the zero that an explicit M+ or M− starts from when memory is empty. The contract accepts it only with the bound version tuple, `NOT_CHECKED` and scope `NONE`, in slot Mem, with the canonical value `0/1`. The two existing kinds keep their rules.

The engine, parser, verifier, budgets and version tuples are unchanged. The engine treats this premise like any other supplied binding, and an absent Mem without it still fails as a missing binding. The app rejects the kind in ordinary calculation evidence, in the live bank and in history. M+ and M− are ordinary bound requests, `Mem+A` and `Mem-A`, with verification `REQUIRED`; their check is relative to the two captured premises.

Source candidate `ee6307b083a43d4a38a7bfea0bafbb0eb300c621` / `870c77e3f4cb021615c227f5ac2af857d24b9c56`. The new contract and engine tests are `NOT RUN`. [Implementation report](../reports/CAL-P04-06D-INTEGRATED-IMPLEMENTATION-REPORT.md).

### 13.3 Localized digit profiles and saved-premise origin — source candidate, 2026-12-24

Two profiles accept the Arabic-Indic digits U+0660–U+0669 beside ASCII `0`–`9`. A profile is chosen by the request and named by its whole version tuple; no lookup falls back to a default.

| Profile | Contract / grammar / engine | Names | Digits |
|---|---|---|---|
| `LITERAL` (`CURRENT`) | P03-CONTRACT-4 / P03-EBNF-1 / P03-EXACT-4 | no | ASCII |
| `BOUND` | P04-CONTRACT-1 / P04-EBNF-1 / P04-EXACT-1 | yes | ASCII |
| `LITERAL_LOCALIZED` | P04-CONTRACT-2 / P04-EBNF-2 / P04-EXACT-2 | no | ASCII and U+0660–U+0669 |
| `BOUND_LOCALIZED` | P04-CONTRACT-3 / P04-EBNF-3 / P04-EXACT-3 | yes | ASCII and U+0660–U+0669 |

`P04-EBNF-2` is `P03-EBNF-1`, and `P04-EBNF-3` is `P04-EBNF-1`, with one change: a digit is `[0-9]` or `[U+0660–U+0669]`. The rest of the grammar is the same.

- One number may mix both kinds of digit. The decimal point is still `.`, with digits on both sides.
- U+066B, U+066C, U+06F0–U+06F9, every other Unicode numeral, and bidi, control and format characters are still refused. No Unicode normalization is applied.
- A digit of either kind written directly after a name joins that name, so `Ans٢` is an unknown name and not `Ans` times two.
- Tokens keep the raw spelling. Offsets, line, column and `sourceId` count raw UTF-16 units. Each digit is one unit, so the raw and converted offsets are the same.
- `LITERAL` and `BOUND` refuse these digits exactly as before. A stored or published tuple keeps its meaning.
- The independent verifier has its own digit table and takes the digit policy from the request, not from the tree or a token. It reads each digit from the raw source. A wrong value from the parser therefore fails verification.
- R1 requires the independent checker to verify raw start and end offsets, source identity, line, column, and grouping spans for both localized profiles. Name permission remains separate. The legacy literal metadata policy is unchanged.
- Budgets, arithmetic, cancellation and the trace rules are unchanged. The localized bound profile follows the bound trace and scope rules.

`BindingOriginKind` gains `HISTORICAL_UNTRUSTED`, for a premise read from saved history. The contract accepts it only with a bound version tuple, `NOT_CHECKED` and scope `NONE`. When a calculation uses such a premise, the result carries a limitation saying that the origin is unverified. The check still covers the arithmetic relative to the captured premises, and nothing more.

This section replaces two statements: the deferral of Arabic-Indic input recorded in ADR-0020, and "the only non-ASCII input accepted is three operator aliases" in §12.2, which now holds for the two ASCII profiles only.

Source candidate `9e59744dd2a0e16db32c7fc8ee47063094304653` / `ccb53146329146a76e29d4b29769414db278781e`. Compilation, lint and all new tests are `NOT RUN`. [ADR-0025](../architecture/ARCHITECTURE_DECISIONS.md) · [Report](../reports/CAL-P04-SOVEREIGN-INTEGRATED-CLOSURE-01-REPORT.md).
