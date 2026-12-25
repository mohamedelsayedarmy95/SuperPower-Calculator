# FEATURE TRUTH REGISTRY

**Document ID:** FEAT-REG-001  
**Mission:** CAL-SOVEREIGN-FOUNDATION-01; Mission 02 planned Tutor/educational/adaptive capabilities added under CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01); P02 Android foundation added under CAL-SOVEREIGN-ANDROID-FOUNDATION-03; **P02 statuses reconciled under CAL-SOVEREIGN-ANDROID-FOUNDATION-CLOSURE-04 (Mission 04)**  
**Baseline inspected:** 2026-12-19. P02 added the native Android foundation. Mission 04 closed local build/security checks. Mission 05 passed the corrected APK smoke on one physical device.
**Purpose:** Record what actually exists versus what is claimed, inferred, broken, dead, or planned. This registry implements the Zero Fake Features Policy (`docs/governance/ZERO_FAKE_FEATURES_POLICY.md`).

---

## 1. Controlled Status Definitions

| Status | Definition |
|---|---|
| `VERIFIED` | Sufficient reproducible runtime evidence for the stated scope, including relevant boundary/negative behavior, with limitations recorded. Never implies universal mathematical completeness. |
| `SOURCE_IMPLEMENTED` | Code exists and was inspected; runtime evidence is absent or insufficient for higher classification. |
| `PARTIAL` | Some scoped behavior is evidenced working while other required behavior fails, is unreachable, or is incomplete. Failures stated explicitly. |
| `BROKEN` | Evidenced behavior contradicts intended/claimed behavior in normal use or produces incorrect results in the scoped happy path. |
| `PLACEHOLDER` | Non-functional or missing implementation behind an apparent affordance/mechanism; silent failure or stub. |
| `UNSUPPORTED` | No user-accessible implementation exists for the capability. |
| `PLANNED` | Roadmap-intended capability with no implementation; appearing in vision/roadmap only. |
| `NOT_TESTED` | Implementation may exist but no runtime test was run (specify why). |
| `BLOCKED` | Implementation/verification cannot proceed due to a recorded prerequisite or prohibition. |

**Evidence key:** `SRC` = source inspection; `HARNESS-Tx` = Node VM harness test ID from `docs/audits/INITIAL_BASELINE_AUDIT.md` §5; `PY-Tx` = Python piped CLI tests; `STATIC-Tx` = read-only shell scan. Browser rendering/TalkBack/device tests were `NOT RUN` and are never implied by harness results.

---

## 2. Summary Table

### 2.1 P02 Android Foundation Capabilities

| ID | Foundation Capability | Status | Primary evidence & explicit limitations |
|---|---|---|---|
| A-001 | Native Android `:app` module (Kotlin, Jetpack Compose, Gradle Kotlin DSL) | `VERIFIED` | SRC, clean offline BUILD (`60/60` tasks), 23 JVM tests; no calculator product features |
| A-002 | Clean offline Gradle build (Gradle 8.9, AGP 8.7.3, Kotlin 2.1.0, Compose 1.7.6) | `VERIFIED` | `gradlew.bat --offline --no-daemon -I tmp/no-cache-cleanup.init.gradle.kts :app:clean :app:assembleDebug` (`60/60` tasks executed, exit 0); bit-for-bit repeatability `NOT QUALIFIED`; internal API 35 baseline only |
| A-003 | Dependency verification, locking & upstream provenance (`598` artifacts / `354` components) | `PARTIAL` | `598/598` match local SHA-256 pins & upstream checks (`328` SHA-256, `21` PGP `VALIDSIG` incl. all 8 Kotlin 1.9.20, `249` SHA-1); `81/81` runtime Apache-2.0 (`0` runtime/test OSV advisories); `PARTIAL` because Gradle `<verify-signatures>` is `false` offline, `16` build-tool OSV advisories remain tracked, and P14 Apache-2.0 distribution notices are pending |
| A-004 | Automated JVM contracts for build config, manifests, resources, backup and theme | `VERIFIED` | Pre-P04 local run passed 24 per variant, 0 failed or skipped. Includes variant-specific BuildConfig assertions and nine merged-manifest negative fixtures. |
| A-005 | Android Lint (0 errors, 2 documented warnings) | `VERIFIED` | `:app:lintDebug` — 0 errors, 2 warnings (`OldTargetApi` for `targetSdk 35`, `MissingApplicationIcon`) |
| A-006 | Effective manifest & backup security baseline (0 `INTERNET`/dangerous permissions, narrow component/permission allowlist, 9-domain backup exclusion, `allowBackup=false`, `usesCleartextTraffic=false`, `debuggable` debug-only) | `VERIFIED` | Source + merged debug/release + packaged APK (`aapt2 dump xmltree` incl. compiled `backup_rules.xml` & `data_extraction_rules.xml`) + `MergedManifestSecurityContractTest` (incl. 8 negative fixtures); runtime OS/OEM backup enforcement on untested Android versions `NOT RUN` |
| A-007 | Minimal Compose UI foundation (Material3, insets, scroll, tested palette contrast) | `PARTIAL` | JVM resource/theme tests and Mission 05 render smoke passed. TalkBack, RTL, font scale and orientation remain open. |
| A-008 | Bounded physical-device smoke of the Mission 04 debug APK | `VERIFIED` | Mission 05 passed install, launch, render, resume and bounded crash-log review on HONOR JSN-L22 API 29. Orientation `NOT QUALIFIED`. P03 Android runtime and the wider G8 device matrix `NOT RUN`. [Mission 05 report](../reports/CAL-SOVEREIGN-ANDROID-FOUNDATION-DEVICE-SMOKE-05-REPORT.md). |
| A-009 | Provisional application identifier `com.superpowercalculator.app` | `VERIFIED` | ADR-0018, `BuildConfigContractTest`, merged debug/release & packaged APK manifests (provisional pending Director ratification) |
| A-010 | Rebuilt corrected debug APK artifact (`8,709,870` B, SHA-256 `00B3D3A41F8CAD877B36D2B74C08B2F7A8991B3588B322F41617BFABE0F5E7DA`) | `VERIFIED` | Explicit `apksigner verify --verbose --print-certs` exit `0` (APK Signature Scheme v2, `CN=Android Debug` RSA-2048); **debug signing only** (release signing & AAB `NOT RUN`) |

### 2.3 P03 Exact Kernel Capabilities (Mission 06)

Host-JVM library behaviour only. `P03-EXACT-4 / P03-CONTRACT-4` passed 757 math cases in the [pre-P04 audit](../reports/CAL-SOVEREIGN-PRE-P04-FINAL-AUDIT-REPORT.md). Bounded P03 source acceptance is recorded in [independent review](../reports/PRE-P04-INDEPENDENT-ACCEPTANCE.md); app integration remains pending. See [Engine Contract §12](../mathematics/ENGINE_CONTRACT.md#12-p03-implementation-record-p03-ebnf-1-p03-exact-4-p03-contract-4).

| ID | Capability | Status | Primary evidence & explicit limitations |
|---|---|---|---|
| K-001 | Exact integer and rational arithmetic (`+ − × ÷`, integer powers), exact decimal literals, exact decimal rendering when it terminates | `VERIFIED` | Unit, property and differential tests; no approximate arithmetic, no functions; components capped at 8192 bits |
| K-002 | Lexer and parser for grammar `P03-EBNF-1` with source spans and diagnostics | `VERIFIED` | Unit, adversarial and seeded robustness tests; no coverage-guided fuzzing; no functions, constants, implicit multiplication or scientific notation |
| K-003 | Resource budgets, logical workspace, two-evaluation admission per engine, cancellation and deadline | `VERIFIED` | Boundary tests with lowered budgets, latches and an injected clock; workspace is an accounting model, not a heap limit; admission is per engine instance; JVM `Error`s are not caught; Android runtime `NOT RUN` |
| K-004 | Runtime verification record for each result, including that the tree is the one the text spells | `VERIFIED` | Forged-tree, mismatch, required-check and budget tests; relies on the parser's tree and `BigInteger`; not a proof |
| K-005 | Execution trace of rule-linked steps | `VERIFIED` | Trace fidelity and budget tests; data only, no explanation text or UI |

### 2.4 P04 First-Slice Native Instrument Calculator (`CAL-P04-NEON-IMPLEMENTATION-07B`, 2026-12-20)

Source commit `092d56e25ba26b04d04cc4e98cd110e899802044` (`8c6c0fa26252af7d1a55247e8e45fb657b61eebf`). All host-JVM tests (865 executed cases across `:math:*`, `:core:designsystem`, and `:app` debug/release) and `lintDebug`/`lintRelease` (0 errors, 2 historical warnings) passed; internal debug QA APK built and inspected. Physical-device rendering, TalkBack, Arabic fluent review, latency/memory benchmarks, and Android runtime remain **`NOT RUN`**, so no item below is promoted to full Android `VERIFIED`. Full record: [07B report](../reports/CAL-P04-NEON-IMPLEMENTATION-07B-REPORT.md).

| ID | Capability | Status | Primary evidence & explicit limitations |
|---|---|---|---|
| C-001 | `:core:designsystem` Instrument light/dark palette (28 roles × 2 themes), typography, metrics, and outlined controls | `PARTIAL` | 4+4 JVM tests (`InstrumentTokensTest`: 56 opaque ARGB tokens, all 36 light + 36 dark contrast pairs, ≥48 dp touch targets, 0 ms reduced motion); visual rendering & device contrast `NOT RUN` |
| C-002 | Native raw UTF-16 expression editor (4096 cap, atomic bidi/control rejection, surrogate-safe backspace, validated diagnostic underline) | `PARTIAL` | `ExpressionEditTest`, `CalculationSessionTest`; on-device IME/hardware-keyboard behavior `NOT RUN` |
| C-003 | Fixed-order LTR supported keypad (`( ) ^ ⌫ 7–9 ÷ 4–6 × 1–3 − 0 . +`) with 4→3→2→1 column reflow and primary Calculate/Cancel | `PARTIAL` | `ExpressionEditTest`, `ResultPresentationTest`; physical touch targets & TalkBack traversal `NOT RUN` |
| C-004 | Exact fraction-first readout (stacked fraction / integer / linear decimal), explicit `Show decimal` / `Show fraction` engine requests | `PARTIAL` | `ExactEngineAdapterContractTest`, `CalculationSessionTest` over real `ExactEngine` (`0.1+0.2`, `2/3`, `-2^2`, `(-2)^2`, `2^-3`, `1000×1000+1`, `2÷3×3`); visual layout `NOT RUN` |
| C-005 | Truthful independent check disclosure (`Checked` / `Not checked`), `Check details`, `Require a check`, and `Calculate with an optional check` | `PARTIAL` | `ExactEngineAdapterContractTest`, `CalculationSessionTest` (fail-closed `REQUIRED`, `VERIFY_MISMATCH` edit lock, verifier-budget exhaustion); device UI `NOT RUN` |
| C-006 | Full Result Reader (`LazyColumn` byte-faithful canonical slices up to 8192 chars incl. 4933-char witness) and explicit exact `Copy result` | `PARTIAL` | `ResultPresentationTest`, `ExactEngineAdapterContractTest`; Android clipboard runtime & scroll perf `NOT RUN` |
| C-007 | Bounded 2-worker zero-queue scheduler (`SynchronousQueue` + `AbortPolicy`), 5-field latest-wins reducer, rotation/background retirement, in-memory-only `CalculatorViewModel` | `PARTIAL` | `CalculationSessionTest` (real executor latch concurrency + stale race suite); Android process-death runtime `NOT RUN` |
| C-008 | Exhaustive typed EN/AR diagnostics (11 `ResultState`, 16 `LimitKind`, all `DiagnosticCode`), 6-form Arabic plurals, `Input rules`, and `Limit details` | `PARTIAL` | `ExactEngineAdapterContractTest`, `ResourceAndThemeContractTest` (exact EN/AR string & plural parity), `lintDebug`/`lintRelease`; fluent Arabic & TalkBack review `NOT RUN` |

### 2.5 P04 Brand Identity and Bounded Native Startup Intro (`CAL-SOVEREIGN-BRAND-IDENTITY-INTEGRATION-01` + `CAL-P04-INTEGRATED-DEFECT-CLOSURE-01`, 2026-12-23)

Corrected frozen source candidate `122584eab1b4f9aac56a364845227947ce2ccdb4` / `59a2357f97b7aef61aa6947a53d511e5a454e5eb` (building over `25ed42b1...` with all 6 findings from Claude Sonnet 5.6's integrated review & GPT-6.2 adjudication closed: B-F02 HIGH, B-F01/B-F03/A-F01/B-F04 MEDIUM, B-F05 LOW). Static asset/XML/EN-AR/source checks completed; Gradle compilation, Android Lint, all newly authored JVM unit tests (`93` methods since `feb62fa7...`), APK build, and physical-device playback/isolation/launcher rendering remain **`NOT RUN`**. Full records: [brand identity report](../reports/CAL-SOVEREIGN-BRAND-IDENTITY-INTEGRATION-01-REPORT.md), [defect closure report](../reports/CAL-P04-INTEGRATED-DEFECT-CLOSURE-01-REPORT.md).

| ID | Capability | Status | Primary evidence & explicit limitations |
|---|---|---|---|
| B-001 | Approved visual identity, 5-density legacy icons, API 26 adaptive icon, API 33 monochrome vector silhouette, and API 31+ `#040B1A` splash themes | `SOURCE_IMPLEMENTED` | Static XML/PNG/SHA-256 verification and local static mask/size previews; `MissingApplicationIcon` lint clearance and physical launcher rendering `NOT RUN` |
| B-002 | Native bounded cold-launch cinematic intro (`MediaPlayer` + `TextureView`, portrait/landscape MP4s, `350 ms` prep / `4,000 ms` absolute monotonic deadlines, fail-open teardown) | `SOURCE_IMPLEMENTED` | Static source & desktop `ffprobe`/`ffmpeg` decode checks, authored `IntroPolicyTest` (`b01`..`b16`); Android compilation, JVM test run, and hardware decoder runtime `NOT RUN` |
| B-003 | Immediate Skip / Back dismissal, reduced-motion non-animated startup, LTR artwork lock in RTL locales, and EN/AR copy parity | `SOURCE_IMPLEMENTED` | Static EN/AR parity check (`243` strings, `5` plurals) and authored `BrandingResourceContractTest` (`b17`..`b20`); Android RTL, keyboard, and TalkBack qualification `NOT RUN` |
| B-004 | Non-packaged master brand artwork (`1254×1254`) and `512×512` Google Play store icon derivative under `docs/design/assets/branding/` | `SOURCE_IMPLEMENTED` | Byte-identical master relocation (`CBF0F915...`) and verified `512×512` PNG derivative; Google Play store review/submission not claimed |

### 2.6 P05 B1 Numeric Kernel (source candidate, 2026-12-25)

Module `:math:engine-numeric`, DG-06 author candidate `f15a45559d93c4e1fa9ade0a632a4289ab78dfa7` / `b624de2fb8fc4a56cb0fe3b51a11a9b48145c739`. Its source gate and 90 host audit, plan, substitute guard and Git fixture tests passed. The 225 project JUnit methods, compilation, compiled references and device checks remain NOT RUN. R-06 independent acceptance is pending. The app does not use the module. [Closure evidence](../reports/CAL-P05-B1-DEFINITIVE-GATE-CLOSURE-06.md) · [Qualification protocol](../quality/P05-B1-LOCAL-QUALIFICATION-PROTOCOL.md).

| ID | Capability | Status | Primary evidence & explicit limitations |
|---|---|---|---|
| N-001 | Lexer and parser for grammar `P05-EBNF-1`: decimal literals with an optional exponent such as `1.5e3`, `+ − × ÷ ^`, parentheses and `sqrt` | `SOURCE_IMPLEMENTED` | SRC, authored `ScientificSourceTest`. Other functions, constants, percent and factorial are recognized and answered with `UNSUPPORTED` |
| N-002 | Arithmetic, integer powers and square roots: exact where possible, otherwise an outward-rounded enclosure with a result of 16, 34, 50 or 100 significant digits | `SOURCE_IMPLEMENTED` | SRC, authored `ScientificFoundationTest`, `ScientificIntervalsTest` and `ScientificEvaluatorTest`. No exponential, logarithmic or trigonometric function, no complex numbers |
| N-003 | Independent check of the source text, every evaluation step and the displayed digits | `SOURCE_IMPLEMENTED` | SRC, authored `IndependentCertificateTest` with forged claims. A mismatch never yields a value. If the check exhausts its own budget, `REQUIRED` gives no value and `OPTIONAL` labels it `NOT_CHECKED`. Not a formal proof; relies on `java.math` like the evaluator |
| N-004 | Resource budgets, logical workspace, cancellation and deadline for one request | `SOURCE_IMPLEMENTED` | SRC, authored `ScientificEngineTest`. The workspace is an accounting model, not a heap limit; heap peaks on a device `NOT RUN` |
| N-005 | API 24 audit gate for this module (`math/engine-numeric/audit`) | `SOURCE_IMPLEMENTED` | Host tooling, 33 authored tests. The source scan and the compiled scan are `NOT RUN`, so R-06 is not accepted |

Mission 04 recorded corrected-APK smoke as blocked during that mission. Mission 05 closed that specific check. The legacy and planned entries retain their recorded dispositions.

### 2.2 Legacy Web Prototype + Python Script Features (Unchanged from P00/P01)

| ID | Feature | Status | Primary evidence |
|---|---|---|---|
| F-001 | Binary arithmetic (+, −, ×, ÷) | PARTIAL | SRC, HARNESS T1/T8/T22 |
| F-002 | Chained operations / expression evaluation / precedence | BROKEN | HARNESS T2/T3/T29/T30/T33 |
| F-003 | Decimal input & display number formatting | PARTIAL | SRC, HARNESS T13/T23 |
| F-004 | Power operator (x^y) | PARTIAL | SRC, HARNESS T28; keyboard `^` broken (T10) |
| F-005 | Percent | PARTIAL | HARNESS T11/T12 |
| F-006 | Scientific unary functions (sin, cos, tan, log, ln, √, 1/x, x², x³, 10ˣ) | PARTIAL | HARNESS T4/T6/T24–T26/T31 |
| F-007 | Inverse trigonometry (asin, acos, atan) | UNSUPPORTED | SRC only (unreachable functions in `app.js`) |
| F-008 | Factorial | PARTIAL | SRC, HARNESS T9/T9b/T9c |
| F-009 | Constants π and e | PARTIAL | SRC, HARNESS T5/T5b/T34 |
| F-010 | Angle mode switching (DEG/RAD/GRAD) | UNSUPPORTED | SRC; no control exists |
| F-011 | Parentheses / full expression parsing | UNSUPPORTED | SRC; shortcuts modal lists `(` `)` falsely |
| F-012 | Sign toggle / direct negative entry | UNSUPPORTED | SRC; HARNESS T18 |
| F-013 | Memory (MC/MR/M+/M−) | PARTIAL | SRC, HARNESS T14 |
| F-014 | History (record/list/recall/clear/persist, cap 100) | PARTIAL | SRC, HARNESS T15/T27/T32 |
| F-015 | Light/dark theme toggle and persistence | SOURCE_IMPLEMENTED | SRC only (`app.js:181-191`, `148-175`) |
| F-016 | Keyboard shortcuts | BROKEN | HARNESS T10/T34; SRC `KEYBOARD_MAP` |
| F-017 | Shortcuts help dialog | PARTIAL | SRC; HARNESS T10 demonstrates false advertised items |
| F-018 | Clipboard copy of result/expression | SOURCE_IMPLEMENTED | SRC `app.js:779-806`; browser API NOT RUN |
| F-019 | Toast and status notifications | SOURCE_IMPLEMENTED | SRC; harness observed node creation/timers only |
| F-020 | LocalStorage persistence | PARTIAL | SRC, HARNESS T14/T16 |
| F-021 | PWA / service worker offline caching | PLACEHOLDER | SRC `app.js:953-959`; `/sw.js` does not exist |
| F-022 | Responsive layout, themes, animations, reduced-motion/contrast/print CSS | SOURCE_IMPLEMENTED | SRC CSS; browser rendering NOT RUN |
| F-023 | Accessibility (ARIA, focus styles, keyboard, live region, dialog) | PARTIAL | SRC; browser/TalkBack NOT RUN |
| F-024 | Internationalization / Arabic / RTL / bidi | UNSUPPORTED | SRC; hardcoded English, `lang="en"` |
| F-025 | Error handling, recovery, global error listeners | PARTIAL | HARNESS T8/T9/T17/T25/T26; SRC |
| F-026 | History panel / FAB / badge UI | SOURCE_IMPLEMENTED | SRC; visual NOT RUN |
| F-027 | Memory indicator display | PARTIAL | SRC, HARNESS T14 |
| F-028 | Standalone Python arithmetic CLI (`Untitled-1.py`) | PARTIAL | PY-T1..T5 |
| F-029 | Node test export (`module.exports`) | BROKEN | SRC; `node -e require(...)` → `ReferenceError: document is not defined` |
| F-030 | External Google Fonts typography | SOURCE_IMPLEMENTED | SRC (`index.html:7-9`, `styles.css:5`); network load NOT RUN |
| F-031 | No dynamic code execution (`eval`/`Function`) | VERIFIED | STATIC-T1; full source read |
| F-032 | Dead/unreachable implementation fragments | UNSUPPORTED | SRC (see detail) |

---

## 3. Detailed Feature Entries (Legacy Web Prototype + Python Script)

### F-001 — Binary Arithmetic (`+`, `−`, `×`, `÷`)
- **Description:** Immediate-execution four-function arithmetic via `OPERATOR_ACTIONS`.
- **Source location:** `app.js:45-61`, `269-324`, `378-434`; keypad `index.html:103-155`.
- **Intended behavior:** Compute `a op b`, reject division by zero and non-finite results, show result, append history.
- **Actual observed behavior:** `2 + 3 =` → `5` (T1); `5 − 8 =` → `-3`, then `× 2 =` → `-6` (T22); `1 ÷ 0 =` → display `Error`, toast "Calculation error", timer auto-clear (T8); `2 ÷ 3 =` → `0.6666666667`, then `× 3 =` → `2.0000000001` (T3, C-01 defect). Subtraction/add results with thousands separators break subsequent operations (T2/T33).
- **Dependencies:** DOM buttons, `State.currentInput`, `formatNumber`, `Intl.NumberFormat`.
- **Mathematical correctness:** Binary double only; display rounding to max 10 fraction digits then re-parsed on next operation; mathematically wrong for chained ops; division by zero caught generically (message not shown); `-0` formatter artifact.
- **Security considerations:** No eval; error path uses timers to reset state; see F-014 stored DOM XSS sink.
- **Known limitations:** No negative operand entry; no precedence/expression buffer; no exact/rational/fraction handling; division by zero diagnostic generic.
- **Test evidence:** HARNESS T1, T3, T8, T22, T33 (Node VM; not browser).
- **Status:** `PARTIAL`
- **Recommended disposition:** Do not port. Replace with pure Kotlin engine contract + exact/numeric policies in P03; add regression tests for T2/T3/T33.

### F-002 — Chained Operations / Expression Evaluation / Precedence
- **Description:** Left-to-right immediate execution on operator press; display expression line.
- **Source location:** `app.js:326-434`, `735-748`.
- **Intended behavior:** Per UX, chained calculator math with correct running result; shortcuts modal implies parentheses support.
- **Actual observed behavior:** `1000 × 1000 + 1 =` → `2`; intermediate expression shows `1,000 + ` while previous value is `1,000,000` (T2, T30). `2 + 3 + 4 =` → `9` but mid-expression shows `3 + ` (T29). `2 + π + 3 =` → `6.1415926536` (2 lost; T5b). `9999 + 1 =` then `+ 1 =` → `11` (T33). Unary function or constant after binary operator defeats `=` and chaining (T4, T5). No parentheses or precedence engine exists.
- **Dependencies:** Mutable `State`, `setOperator`, `calculate`, `handleScientificFunction`, `formatNumber`.
- **Mathematical correctness:** Critical defects C-01/C-02. Left-to-right immediate evaluation is standard for basic calculators but must use unformatted full-precision internal values; expression display must reflect actual accumulator.
- **Security considerations:** None direct beyond state corruption.
- **Known limitations:** No expression parser, AST, parentheses, operator precedence, or grouping; constants/unary ops broken in operand position.
- **Test evidence:** HARNESS T2, T3, T4, T5, T5b, T29, T30, T33.
- **Status:** `BROKEN`
- **Recommended disposition:** Replace architecture in P03; contract tests for all T-cases as regression baseline.

### F-003 — Decimal Input & Display Formatting
- **Description:** Digit/decimal entry (`inputNumber`) and `formatNumber` display formatting with locale grouping, 12-decimal rounding, 10-fraction-digit Intl cap, scientific notation thresholds (`>=1e10` or `<1e-6`), error/infinity handling.
- **Source location:** `app.js:363-376`, `750-767`; decimal key `index.html:152`.
- **Intended behavior:** Readable locale-aware output, scientific notation for extremes.
- **Actual observed behavior:** `formatNumber(1234567890.123456)` → `1,234,567,890.123456`; `1e10` → `1e+10`; `1e-7` → `1e-7`; `-0` → `-0`; `0.1+0.2` → `0.3`; `1/3` → `0.3333333333`; `1234.567890123456` → `1,234.5678901235`; `999999999.999999` → `999,999,999.999999`; `1e-6` → `0.000001` (T13). Grouped output is stored back into `State.currentInput` and re-parsed with `parseFloat` (C-01).
- **Dependencies:** `Intl.NumberFormat`, `Math.round`.
- **Mathematical correctness:** Binary double; `Math.round(num*1e12)` exceeds safe-integer precision for large magnitudes; max 10 fraction digits hides user decimals; `-0` displayed; no significant-figure/uncertainty support; locale-dependent grouping causes numeric corruption when re-parsed.
- **Security considerations:** Locale-dependent formatting leaking into computation state; no injection (DOM uses textContent for display).
- **Known limitations:** No scientific-notation input; no precision indicator; no exact decimal capture.
- **Test evidence:** HARNESS T3, T13, T19, T23.
- **Status:** `PARTIAL`
- **Recommended disposition:** Replace with non-mutating formatting adapter over typed values; never store formatted strings as numeric state.

### F-004 — Power Operator (x^y)
- **Description:** Function-bar "xʸ" button and `pow` scientific handler invoke `setOperator('power')`; keypad lacks dedicated power key. `SCIENTIFIC_FUNCTIONS.pow` unused.
- **Source location:** `index.html:94`; `app.js:45-61`, `332-338`, `378-393`, `659-675`.
- **Intended behavior:** Raise previous operand to current operand.
- **Actual observed behavior:** `2 pow 3 =` → `8` (T28). Keyboard `^` logs `Unknown action: pow` and does nothing (T10). `State.expression` shows wrong left operand on chaining (same as F-002). Guard `if (State.operator && !State.waitingForOperand) calculate()`.
- **Dependencies:** `OPERATOR_ACTIONS.power` (Math.pow).
- **Mathematical correctness:** Binary double; domain semantics of negative base/non-integer exponent or `0^0` rely on JS `Math.pow` without diagnostics; approximation never labeled.
- **Security considerations:** None direct.
- **Known limitations:** Keyboard `^` broken; no exact powers; no root/nth-root syntax.
- **Test evidence:** HARNESS T28 (pass), T10 (keyboard fail).
- **Status:** `PARTIAL`
- **Recommended disposition:** Rebuild as parser operator with explicit precedence/associativity and exact/numeric policies.

### F-005 — Percent
- **Description:** Unary percent divides current input by 100.
- **Source location:** `app.js:75`, `353`, `handleAction` case `percent`; `index.html:98,139`.
- **Intended behavior:** Standard calculator percent semantics not defined in code; implemented as `x/100`.
- **Actual observed behavior:** `50 %` → `0.5` (T12). `200 + 10 % =` leaves `0.1`; `=` ignored because unary set `waitingForOperand=true`; pending `+` not applied (T11). Even if applied, it would compute `200 + 0.1 = 200.1`, not additive percentage `220`.
- **Dependencies:** `SCIENTIFIC_FUNCTIONS.percent`, shared handler.
- **Mathematical correctness:** Semantics must be explicitly specified (unary /100 vs calculator `a ± b%` contextual). Current behavior silently surprises in expressions.
- **Security considerations:** None direct.
- **Known limitations:** No contextual percent; history expression `"10%"` with result `0.1`; breaks pending binary operations.
- **Test evidence:** HARNESS T11, T12.
- **Status:** `PARTIAL`
- **Recommended disposition:** Specify percent semantics in P04 with documented rules and tests; fix operand flow.

### F-006 — Scientific Unary Functions
- **Description:** sin, cos, tan, log (base 10), ln, sqrt, reciprocal `1/x`, square `x²`, cube `x³`, `10^x`; implemented through `SCIENTIFIC_FUNCTIONS` + `handleScientificFunction`.
- **Source location:** `app.js:63-82`, `326-361`; `index.html:88-99,116-153`.
- **Intended behavior:** Apply function to current input in active angle mode; reject NaN/Infinity with "Math error"; append history.
- **Actual observed behavior:** Working happy paths: DEG `sin 30°` → `0.5` (T6), `sin 5°` → `0.0871557427` (T4), `2 10^x` → `100`, `1/x` of 4 → `0.25`, `12 x²` → `144`, `2 x³` → `8`, `√9` → `3` (T31). Defects: `cos 90°` → `6.123234e-17`; `tan 90°` → `1.633124e+16`; `sin 180°` → `1.224647e-16` (T6, T24). Domain errors (`log -1`, `ln 0`, `sqrt -1`, `1/0`) → `Error`, toast `Math error`, timer auto-clear; not recorded in history (T25, T26). Unary applied after pending binary operator sets `waitingForOperand=true`, so `=` returns early; chaining loses left operand (T4).
- **Dependencies:** `Math.*`, angle conversion helpers `toRadians`/`toDegrees`, `State.angleMode`, `formatNumber`, shared `setTimeout(clearAll,1500)`.
- **Mathematical correctness:** Binary double artifacts at exact special angles; `tan(90°)` finite wrong value is critical math inaccuracy; no precision/error labeling; DEG hardcoded effectively (no UI to switch); `expr` history names functions generically (`reciprocal(5)` etc.) not mathematical notation.
- **Security considerations:** No eval; unbounded input digits accepted but operations constant-time; user work auto-erased after errors.
- **Known limitations:** No complex mode; no exact values; no inverse trig controls; no hyperbolic functions; no error-code diagnostics; unreachable functions see F-007/F-032.
- **Test evidence:** HARNESS T4, T6, T24, T25, T26, T31.
- **Status:** `PARTIAL`
- **Recommended disposition:** Replace in P04/P05 with contract engines: exact special-angle handling (or explicit approximation labeling), domain diagnostics, no destructive auto-clear.

### F-007 — Inverse Trigonometry (`asin`, `acos`, `atan`)
- **Description:** Implementations exist in `SCIENTIFIC_FUNCTIONS` and `handleAction` switch cases, but no button, no `data-func`, and no `KEYBOARD_MAP` entry reaches them.
- **Source location:** `app.js:67-69`, `305-307`.
- **Intended behavior:** If exposed, compute inverse trig with angle-mode conversion.
- **Actual observed behavior:** Unreachable through UI; no runtime test possible through controls. Code path would convert via `toDegrees` (DEG/RAD/GRAD logic exists).
- **Dependencies:** `toDegrees`, `State.angleMode`.
- **Mathematical correctness:** Domain `[-1,1]` unchecked explicitly (NaN flows to error handler if reachable); branch ranges not documented in product.
- **Security considerations:** Dead code increases review surface.
- **Known limitations:** No UI access; no hyperbolic/inverse hyperbolic functions.
- **Test evidence:** SRC only.
- **Status:** `UNSUPPORTED`
- **Recommended disposition:** Remove unreachable fragments in legacy or implement properly as part of P04 scientific functions after spec; do not advertise.

### F-008 — Factorial
- **Description:** `factorial(n)` returns NaN for negative or non-integer or >170, else loop product; triggered by `x!` button and `factorial` action.
- **Source location:** `app.js:74`, `339-343`, `855-861`; `index.html:95,136`.
- **Intended behavior:** Compute exact factorial for supported integers; error otherwise.
- **Actual observed behavior:** `170!` → `7.257416e+306` (finite double; not exact) (T9c). `5.5!` → display `Error`, history entry `{expression:"5.5!", result:"Error"}` recorded; `171!` similarly `Error` recorded (T9/T9b). Unlike other unary functions, factorial branch lacks NaN/Infinity check: no toast, no auto-clear, history receives Error.
- **Dependencies:** `factorial`, `formatNumber`, history.
- **Mathematical correctness:** Binary double exceeds exact integer precision well before 170!; displays approximation as plain result; invalid inputs produce a stored "Error" history row; no explicit upper-bound diagnostic.
- **Security considerations:** Loop bounded ≤170 iterations; history pollution with Error rows.
- **Known limitations:** No Gamma extension; no arbitrary precision; no domain error message.
- **Test evidence:** HARNESS T9, T9b, T9c.
- **Status:** `PARTIAL`
- **Recommended disposition:** Reimplement with exact BigInteger + domain errors; quarantine invalid results from history.

### F-009 — Mathematical Constants π and e
- **Description:** Inserts `String(Math.PI)` / `String(Math.E)` into `currentInput`; available on function bar and keypad (`π`, `e`), keyboard `p`/`e`.
- **Source location:** `app.js:80-81`, `329-331`; `index.html:96-97,137-138`.
- **Intended behavior:** Insert constants as operands in calculations.
- **Actual observed behavior:** Standalone insertion displays full raw double string `3.141592653589793` / `2.718281828459045`. As second operand after operator: `2 + π =` leaves `3.141592653589793` and `=` does nothing; `2 + π + 3 =` yields `6.1415926536` (2 lost) (T5, T5b). History records stringified double or unicode `π`/`e` labels inconsistently. Keyboard `e` works (inserts constant); `p` works (T34).
- **Dependencies:** `SCIENTIFIC_FUNCTIONS.pi/e`, `Math.PI/E`.
- **Mathematical correctness:** Constants approximated as binary doubles and displayed with 15–17 digits without approximation labeling; flow breaks pending op because `waitingForOperand=true` set on insertion.
- **Security considerations:** None direct.
- **Known limitations:** No symbolic π exactness; no Euler constant selection; constants unusable reliably in compound expressions.
- **Test evidence:** HARNESS T5, T5b, T34.
- **Status:** `PARTIAL`
- **Recommended disposition:** Treat as typed constants in parser; exact/symbolic handling per P03/P05; fix operand state machine (contract eliminates flag bug).

### F-010 — Angle Mode Switching (DEG/RAD/GRAD)
- **Description:** `State.angleMode` supports `'DEG'`, `'RAD'`, `'GRAD'`; `toRadians`/`toDegrees` implement conversions; display shows current mode label.
- **Source location:** `app.js:20`, `154`, `747`, `839-853`; `index.html:81`.
- **Intended behavior:** User-selectable angle unit applied to trig functions and persisted.
- **Actual observed behavior:** No button/control/shortcut changes the mode. Always `DEG` from default or persisted storage. Mode label is a static `<span>`; `loadPersistedState` honors stored value but users cannot intentionally change it.
- **Dependencies:** `State.angleMode`, localStorage.
- **Mathematical correctness:** Trig evaluated in degrees by default; RAD/GRAD code paths exist but are unreachable from UI; stored tampered angle mode affects trig silently.
- **Security considerations:** Tampered localStorage can alter mode; low.
- **Known limitations:** No UI toggle; no indication in history of angle mode used; no DMS support.
- **Test evidence:** SRC; HARNESS used DEG only.
- **Status:** `UNSUPPORTED`
- **Recommended disposition:** Implement explicit angle-mode control + provenance in P04; test RAD/GRAD/DEG boundaries.

### F-011 — Parentheses / Full Expression Parsing
- **Description:** None implemented. Keypad has no `(`/`)` keys; `KEYBOARD_MAP` maps `'('`/`')'` to actions `'('`/`')'` which `handleAction` does not handle; shortcuts modal advertises `(` and `)` as "Parenthesis".
- **Source location:** `app.js:97-98`, `269-324` default branch; `index.html:214-215`.
- **Intended behavior:** Advertised help implies grouping support.
- **Actual observed behavior:** Keyboard `(` and `)` produce `console.warn("Unknown action:", "(")` and no change (T10). No parser/AST exists anywhere in codebase.
- **Dependencies:** None (absent).
- **Mathematical correctness:** Without grouping/precedence, compound scientific expressions cannot be represented; all evaluation is immediate binary/unary state machine.
- **Security considerations:** Absence of eval is positive; no parser attack surface yet.
- **Known limitations:** Major functional gap vs scientific calculator positioning; false advertising in help modal.
- **Test evidence:** HARNESS T10; SRC.
- **Status:** `UNSUPPORTED`
- **Recommended disposition:** Remove false shortcuts from legacy or mark unavailable; implement bounded parser/AST per ENGINE_CONTRACT in P03.

### F-012 — Sign Toggle / Direct Negative Entry
- **Description:** No `±` button; `KEYBOARD_MAP['-']` maps to subtraction operator; negative values only arise from subtraction results.
- **Source location:** `index.html:103-155` (no sign key); `app.js:90`, `backspace` handles negative results partially (`app.js:439`).
- **Intended behavior:** Standard calculator allows entering negative operands.
- **Actual observed behavior:** Pressing `-` at start sets operator subtract with previousInput `"0"` and expression `0 − ` (T18); cannot enter `-5` directly as first operand. `backspace` can delete `-3` to `0` but normal input cannot create it.
- **Dependencies:** `setOperator`, `parseFloat` on formatted strings.
- **Mathematical correctness:** Negative literals cannot be typed; exponent entry no; restricts valid calculations.
- **Security considerations:** None.
- **Known limitations:** Missing sign toggle; no unary minus grammar support.
- **Test evidence:** HARNESS T18; SRC.
- **Status:** `UNSUPPORTED`
- **Recommended disposition:** Implement unary minus with defined precedence and `±` control in P04.

### F-013 — Memory Functions (MC, MR, M+, M−)
- **Description:** Memory stored in `State.memory`, persisted; four keypad buttons.
- **Source location:** `app.js:468-503`; `index.html:106-109`.
- **Intended behavior:** Clear, recall, add current value, subtract current value; indicator visible; value persists.
- **Actual observed behavior:** Logic works in VM harness: after loading persisted memory 42 and adding, memory becomes 42, indicator text `M: 42` (T14). Recall sets `currentInput = formatNumber(memory)`, which can include grouping commas and then be mis-parsed later (C-01; e.g., memory 1,000,000 recalled then `+ 1 =` would yield `2`). On page load, persisted memory is loaded but `updateMemoryIndicator()` is never called, so indicator remains hidden until the next memory action (T14). `memoryAdd` uses `parseFloat(currentInput) || 0`, silently treating `"Error"`/NaN as 0.
- **Dependencies:** `State.memory`, `formatNumber`, `localStorage`, `updateMemoryIndicator`.
- **Mathematical correctness:** Formatted-string recall defect; memory persists across clearAll (typical) but not visually shown on load; double precision only.
- **Security considerations:** Persisted in localStorage unvalidated; corrupt/string memory coerces (T16).
- **Known limitations:** No memory list/stack; no indicator restore; recall precision loss on grouped values.
- **Test evidence:** HARNESS T14, T16, T27 (recall pattern).
- **Status:** `PARTIAL`
- **Recommended disposition:** Reimplement typed memory in P04 with validated persistence and exact value storage.

### F-014 — History (Record/List/Recall/Clear/Persist)
- **Description:** Up to 100 entries `{id, expression, result, timestamp}`, stored newest-first, rendered via `innerHTML`, click/keyboard recall, clear button, badge count.
- **Source location:** `app.js:509-577`; `index.html:158-170,174-180`.
- **Intended behavior:** Record calculations (last 100), allow recalling a past result, clear history, persist across reloads.
- **Actual observed behavior:** Cap verified: 120 additions → length 100, newest `x119`, oldest `x20` (T32). Recall of grouped result `"1,000,000"` then `+ 1 =` yields `2` (T27). XSS sink: `entry.result` and `entry.id` concatenated raw into `innerHTML`/`aria-label`; harness T15 injected `<img src=x onerror=alert(1)>` raw while expression was escaped. Corrupt stored history (string) loads without error then crashes `addToHistory` with `TypeError` (T16). `escapeHtml` escapes `& < >` via div innerHTML; safe for text context only. `formatNumber` stores result as already-formatted string.
- **Dependencies:** `State.history`, `localStorage`, DOM `innerHTML`, `formatNumber`.
- **Mathematical correctness:** Stored results are display strings; recall re-enters display string; grouped values break arithmetic (C-01). Invalid factorial stored `Error` rows (T9).
- **Security considerations:** High-severity unsafe DOM insertion sink (TM-W01); unvalidated storage; no CSP.
- **Known limitations:** No edit/undo/redo, no search, no timestamps displayed in UI, no export, no value-type preservation; `persistState` `slice(-100)` keeps oldest 100 if loaded array exceeds 100 (minor edge); numeric-float IDs.
- **Test evidence:** HARNESS T15, T16, T27, T32; SRC.
- **Status:** `PARTIAL`
- **Recommended disposition:** Do not port DOM/localStorage design; rebuild validated typed history in P04 per ADR-0010; add regression security tests.

### F-015 — Light/Dark Theme Toggle and Persistence
- **Description:** Click `themeToggle` cycles `light`/`dark`, sets `data-theme` on `<html>`, persists, shows toast; CSS variables define both palettes.
- **Source location:** `app.js:181-191`, `148-175`; `styles.css:8-103`; `index.html:60-68`.
- **Intended behavior:** Accessible toggle switching color theme and restoring preference.
- **Actual observed behavior:** Code path present; not runtime-exercised in browser. Toggle is a `<div aria-label="Toggle theme">` with click handler only — not focusable, no keyboard activation, no role/button semantics. Theme stored as arbitrary string accepted from storage. No system `prefers-color-scheme` initialization; no AMOLED variant.
- **Dependencies:** `themeToggle`, `document.documentElement`, localStorage, CSS variables.
- **Mathematical correctness:** N/A.
- **Security considerations:** Low; no untrusted HTML.
- **Known limitations:** Non-semantic control (a11y); visual contrast not measured; browser test NOT RUN.
- **Test evidence:** SRC only.
- **Status:** `SOURCE_IMPLEMENTED`
- **Recommended disposition:** Rebuild as accessible Compose toggle with system theme + explicit persisted setting in P04.

### F-016 — Keyboard Shortcuts
- **Description:** Global `keydown` handler maps keys via `KEYBOARD_MAP` and invokes `handleAction` or toggles panels/modal.
- **Source location:** `app.js:84-104`, `621-676`; `index.html:186-228`.
- **Intended behavior:** Enter digits/operators, scientific functions, navigation, and question-mark help.
- **Actual observed behavior (harness):**
  - Working mappings: `+` sets add (`0 + `), `-` sets subtract (T18), `*` sets multiply (T34), `/` maps divide (source), `s/c/t/l/n/r/p/e/!` reach scientific handling (but digits absent so compound use broken), `h` toggles history, `?` toggles shortcuts, `Escape` clear, `Backspace` delete, `Enter`/`=` equals.
  - **Digits `0`–`9` do nothing**: mapped to action strings `'0'..'9'`, routed to `handleAction` which has no digit cases → `console.warn("Unknown action:", "5")`; input stays `0` (T10, T34).
  - Decimal `.` is not in `KEYBOARD_MAP` at all → no effect (T34).
  - `^` maps to `'pow'`, but `handleAction` expects `'power'`; logs `Unknown action: pow` (T10).
  - `(` and `)` log `Unknown action` (T10).
  - `KEYBOARD_MAP['00']` is unreachable nonsense; `findKeyElement` never animates because queried actions differ for digits.
  - Shortcuts modal advertises digits, decimal (`.`, not listed in shortcuts grid but implied), parentheses, power as functional — false.
- **Dependencies:** `KEYBOARD_MAP`, `findKeyElement`, `handleAction`, `document.addEventListener`.
- **Mathematical correctness:** Keyboard-driven calculation effectively cannot enter numbers; advertised scientific shortcuts untruthful.
- **Security considerations:** Guards `INPUT`/contenteditable target; global handler prevents default on mapped keys; no eval. No focus-trap issues beyond dialog.
- **Known limitations:** Broken mappings above; no modifier handling; case sensitivity (`S` vs `s`); no accessibility alternative.
- **Test evidence:** HARNESS T10, T18, T34.
- **Status:** `BROKEN`
- **Recommended disposition:** Do not port; implement tested keyboard map in P04 with parity tests against all visible actions; remove false claims from legacy modal.

### F-017 — Shortcuts Help Dialog
- **Description:** `<dialog id="shortcutsModal">` opened by clicking "? Shortcuts" hint or pressing `?`; shows grid of shortcuts; close button and backdrop click close.
- **Source location:** `index.html:187-230`; `app.js:602-615`, `214-221`.
- **Intended behavior:** Accurate discoverable help for keyboard shortcuts.
- **Actual observed behavior:** Dialog code present; harness didn't run DOM interaction. Grid lists `0-9 Numbers`, `(`,`)` Parenthesis, `^ Power` which do not work (T10/T34). Escape native dialog close does not update `State.shortcutsOpen` (no `cancel` handler), desyncing next toggle; focus returns not explicitly managed. No `aria-labelledby` linked to heading.
- **Dependencies:** `<dialog>` API, `showModal/close`, CSS.
- **Mathematical correctness:** N/A (help content is false in three rows — truthfulness defect).
- **Security considerations:** None direct.
- **Known limitations:** Inaccurate content; state desync on Escape; browser visual/interaction NOT RUN.
- **Test evidence:** SRC; HARNESS T10/T34 for the false claims.
- **Status:** `PARTIAL`
- **Recommended disposition:** Fix content or mark features unsupported immediately if prototype is ever shown; rebuild accessible help sheet in P04.

### F-018 — Clipboard Copy (Result/Expression)
- **Description:** Clicking result or expression copies text via `navigator.clipboard.writeText` with `execCommand('copy')` textarea fallback; toast confirms.
- **Source location:** `app.js:779-806`, `227-228`; `index.html:75-76`.
- **Intended behavior:** Copy displayed value/expression on click.
- **Actual observed behavior:** Source-inspected only; browser clipboard behavior NOT RUN. `copyResult` silently does nothing for `'0'` and `'Error'` (no feedback). `copyExpression` builds `expressionDisplay.textContent + currentInput` (could include trailing operator/format). Fallback uses deprecated API; no error toast if both fail.
- **Dependencies:** `navigator.clipboard`, DOM selection/execCommand.
- **Mathematical correctness:** Copies display strings, not canonical exact value (acceptable for UX but no "copy exact value" distinction).
- **Security considerations:** User-initiated clipboard write; no read; no sensitive data classification.
- **Known limitations:** Browser test NOT RUN; silent no-op for 0/Error; clipboard permissions may reject.
- **Test evidence:** SRC only.
- **Status:** `SOURCE_IMPLEMENTED`
- **Recommended disposition:** Rebuild native clipboard copy in P04 with exact/display variants and clear feedback.

### F-019 — Toast and Status Notifications
- **Description:** `showToast(message, type)` appends `.toast` div with textContent, role alert, auto-remove timer, click dismiss; status line updates with 2 s reset timer.
- **Source location:** `app.js:812-833`, `867-875`; `index.html:82,184`; CSS toast styles.
- **Intended behavior:** Non-blocking feedback for errors/actions.
- **Actual observed behavior:** Harness observed toast nodes created for errors/actions and timers registered; visual animation/accessibility NOT RUN in browser. `removeToast` relies on `animationend`; under `prefers-reduced-motion` animation duration 0.01 ms still fires normally; if animationend never fires (e.g., interrupted), toast may remain. `updateStatus` timers check text equality to avoid stale overwrite (reasonable).
- **Dependencies:** DOM, CSS animations, timers.
- **Mathematical correctness:** N/A.
- **Security considerations:** Uses `textContent` (safe from HTML injection); messages fixed/localized English only.
- **Known limitations:** English-only; visual/timing untested in browser; persistent toast if CSS animation disabled via devtools/user stylesheet.
- **Test evidence:** HARNESS observed creation; SRC.
- **Status:** `SOURCE_IMPLEMENTED`
- **Recommended disposition:** Rebuild with Compose Snackbar semantics and accessibility live announcements in P04.

### F-020 — LocalStorage Persistence
- **Description:** Saves `{theme, angleMode, memory, history (last 100)}` under `calcura-state` on every history/memory/theme change; loads on startup.
- **Source location:** `app.js:148-175`, `114`.
- **Intended behavior:** Restore preferences, memory, history across sessions.
- **Actual observed behavior:** JSON round-trip works for valid data. No schema/type validation: loading `{memory:"100", history:"not-an-array"}` sets string memory and string history; later `addToHistory` throws `TypeError` (T16). `loadPersistedState` does not call `updateMemoryIndicator` (T14). Theme/angle values arbitrary. `persistState` slice(-100) keeps oldest 100 if loaded history >100 (edge; cap normally 100 via addToHistory). Storage exceptions caught with console.warn (e.g., quota/private mode) but UI never informs user that persistence failed.
- **Dependencies:** `window.localStorage`, `JSON`, `State`.
- **Mathematical correctness:** Persisted numeric results are formatted strings (grouping), feeding C-01 on recall; persisted memory formatting too.
- **Security considerations:** Untrusted storage content flows into unescaped innerHTML (F-014/T15); no encryption (local-only prototype); origin-scoped.
- **Known limitations:** No migration/versioning; silent failure; corrupt data crashes; browser storage semantics NOT RUN.
- **Test evidence:** HARNESS T14, T15, T16.
- **Status:** `PARTIAL`
- **Recommended disposition:** Replace with validated versioned native persistence (ADR-0010).

### F-021 — PWA / Service Worker Offline Caching
- **Description:** Registers `/sw.js` on window load if `navigator.serviceWorker` exists; catches and silently ignores failure. No `manifest.json`, icons, or service worker file exists in workspace.
- **Source location:** `app.js:949-959`.
- **Intended behavior:** Claimed only by code presence; no UI claim, but implies PWA intent.
- **Actual observed behavior:** `/sw.js` does not exist (verified directory listing: 4 files only); registration would reject and be swallowed; nothing is cached for offline use. Browser execution NOT RUN.
- **Dependencies:** Browser Service Worker API; missing `/sw.js`.
- **Mathematical correctness:** N/A.
- **Security considerations:** Silent catch hides errors; root-absolute path breaks under subpath hosting; a future SW must be served/registered securely and with cache versioning; no CSP.
- **Known limitations:** Entire feature placeholder/missing.
- **Test evidence:** SRC; filesystem inventory.
- **Status:** `PLACEHOLDER`
- **Recommended disposition:** Remove code from legacy or implement properly under a future approved web mission; Android offline requirement is native, not SW-based.

### F-022 — Responsive Layout, Themes, Animations, Accessibility CSS Modes
- **Description:** CSS (1,355 lines) includes color variables/light+dark, glassmorphism/ambient orbs/particles/noise, rounded keypad grid, history panel slide, FAB, toasts, modal, responsive breakpoints at 640px/480px, `prefers-reduced-motion`, `prefers-contrast: high`, print styles, `focus-visible` styles for keys/func buttons/FAB/theme? (theme-toggle not focusable).
- **Source location:** `styles.css` (entire); `index.html` structure.
- **Intended behavior:** Premium responsive visual design; reduced motion; high contrast; print.
- **Actual observed behavior:** Source inspection only; no browser rendering/screenshot/responsive test performed (NOT RUN). CSS includes external `@import` Google Fonts (F-030) and multiple infinite animations (orbs, grid drift, noise, particles, breathing logo, pulse dot, glare sweep, memory pulse) that run continuously unless reduced-motion media applies. Focus-visible rules exist for some controls; theme toggle is a div. `@media print` hides decorative elements.
- **Dependencies:** Modern CSS (`dialog`, backdrop-filter likely, CSS variables, gradients, custom fonts).
- **Mathematical correctness:** N/A; display max width could clip long numbers? Display result uses overflow rules need visual verification (not tested).
- **Security considerations:** External CSS import; inline style attribute injected in history template (`style="animation-delay"`, numeric index only — safe); inline styles in JS particle/liveRegion.
- **Known limitations:** Visual quality, actual responsiveness, contrast ratios, reduced-motion behavior, print rendering, and layout with long numbers NOT TESTED at runtime. "Premium" and "Precision Engine" subjective/unverified.
- **Test evidence:** SRC only; browser tests NOT RUN.
- **Status:** `SOURCE_IMPLEMENTED`
- **Recommended disposition:** Extract audited design tokens/principles as reference for Compose design system in P04; do not port CSS/DOM verbatim.

### F-023 — Accessibility (ARIA, Focus, Keyboard, Live Region, Dialog)
- **Description:** Various ARIA labels/titles on buttons, dialog, history items (`role=button`, `tabindex=0`), hidden live region announcing "Calcura ready...", `focus-visible` styles, reduced motion/high contrast CSS.
- **Source location:** `index.html` passim; `app.js:569-597`, `602-615`, `684-711`, `918-933`; CSS focus/reduced-motion/high-contrast sections.
- **Intended behavior:** Screen-reader and keyboard access, discoverable labels.
- **Actual observed behavior (source findings):**
  - Theme toggle is a non-focusable `<div>` with click only (`index.html:60-68`) — keyboard/screen-reader activation barrier.
  - FAB `aria-expanded` not set initially (set only on toggle); history panel show/hide uses CSS class only (no `hidden`/focus management/inert).
  - Keyboard number keys broken (F-016), so keyboard-only operation is impossible.
  - Result updates are not announced via live region (result display has only aria-label; live region announces only initial ready text).
  - Shortcuts dialog lacks `aria-labelledby`, focus return handling, and Escape state sync.
  - Shortcuts advertised include non-functional keys (truthfulness/a11y issue).
  - Some button accessible names duplicate symbol + hint (e.g., "sin Sine") — verbose but functional; context menu disabled globally on card (can impair assistive workflows).
  - History list rendered with innerHTML; keyboard handlers reattached on each render (no leaks since elements replaced).
  - High contrast & reduced-motion media queries exist; actual behavior NOT RUN; contrast ratios not computed/measured.
  - TalkBack/ChromeVox, Switch Access, 200% text zoom, RTL: NOT RUN.
- **Dependencies:** DOM/ARIA/`<dialog>`, CSS media queries.
- **Mathematical correctness:** N/A.
- **Security considerations:** Raw result in `aria-label` (T15) also injects markup via innerHTML.
- **Known limitations:** Partial a11y; untested with assistive tech; violates premium accessibility target.
- **Test evidence:** SRC only (except a11y-relevant T10/T15); no assistive-tech runtime.
- **Status:** `PARTIAL`
- **Recommended disposition:** Full accessibility acceptance criteria in P04/P13; Compose semantics, TalkBack tests on device.

### F-024 — Internationalization / Arabic / RTL / Bidi
- **Description:** Stated `<html lang="en">`; all UI strings hardcoded English in HTML/JS; number formatting uses `Intl.NumberFormat(undefined, ...)` (browser locale) while input parsing assumes `parseFloat` dot decimals; layout uses left/right physical properties (no logical properties found in scanned CSS; full RTL audit not performed).
- **Source location:** `index.html:2` and all text; `app.js` toast/status strings; `formatNumber` `app.js:763`; CSS.
- **Intended behavior (target product):** English + Arabic, RTL, correct bidi math rendering.
- **Actual observed behavior:** No localization resources; no Arabic strings; no `dir` attribute/rtl CSS; `Intl` grouping in locales with `.` thousands or `,` decimal can produce output strings that `parseFloat` misreads even worse; e.g., in de-DE `1.000.000` parses as `1`; in ar-EG Arabic-Indic digits `parseFloat` would return NaN. Browser locale behavior NOT RUN.
- **Dependencies:** browser `Intl`, `parseFloat`.
- **Mathematical correctness:** Locale-dependent formatting feeding numeric state is a correctness hazard (C-01 generalization).
- **Security considerations:** None beyond correctness.
- **Known limitations:** Entire i18n/RTL requirement unimplemented.
- **Test evidence:** SRC; locale behavior reasoning (not runtime-browser tested).
- **Status:** `UNSUPPORTED`
- **Recommended disposition:** Design localization & bidi math architecture in P04; parse per explicit input locale; never use formatted output as input.

### F-025 — Error Handling, Recovery, Global Listeners
- **Description:** Try/catch in operator actions; `handleScientificFunction` checks NaN/Infinity (except factorial branch); `window` error/unhandledrejection listeners show generic toast; timers call `clearAll` after 1.5 s on scientific/operator errors; `Error` text stored in `currentInput`.
- **Source location:** `app.js:58`, `344-357`, `404-417`, `939-947`; `863-865`.
- **Intended behavior:** Present math errors and recover gracefully without crashing.
- **Actual observed behavior:** Division by zero and domain errors show `Error` + toast; auto-clear timers registered (T8, T25, T26). `throwError` message "Division by zero" is swallowed by generic catch toast "Calculation error". `"Error"` is accepted by `setOperator` producing `Error + ` (T17) and `memoryAdd` coerces via `||0`. Factorial errors bypass checks and pollute history (T9). Global error listeners log to console and show toast but do not recover state; timers are blind to subsequent user actions (a pending auto-clear from an earlier error could clear a new entry within 1.5 s if user types fast). Silent `localStorage`/service-worker failures (console.warn/catch only).
- **Dependencies:** global timers, `Error` string state, try/catch.
- **Mathematical correctness:** Error state is a string in numeric field; no distinction between undefined, invalid input, unsupported, resource limit; auto-clear destroys user's next input potentially.
- **Security considerations:** Console logging of error object could include details (local only); no crash of page; error toast textContent safe.
- **Known limitations:** No error codes/localization; no non-destructive recovery; inconsistent guards.
- **Test evidence:** HARNESS T8, T9, T17, T25, T26, T12; SRC.
- **Status:** `PARTIAL`
- **Recommended disposition:** Replace with structured result states per ENGINE_CONTRACT; remove destructive timers; add typed tests.

### F-026 — History Panel / FAB / Badge UI
- **Description:** Slide-in panel toggled by FAB; badge count (`99+` cap); clear button; empty-state text.
- **Source location:** `app.js:561-596`; `index.html:158-180`; CSS.
- **Intended behavior:** Accessible history drawer with count and clear.
- **Actual observed behavior:** Source inspection only; no browser interaction test. `updateHistoryBadge` shows count or hides; `clearHistory` doesn't close panel; `toggleHistory` sets `aria-expanded` dynamically but not initially; panel remains in DOM/tab order? CSS probably transforms off-screen; keyboard focus could enter hidden panel (not tested). `renderHistory` adds per-render listeners; `historyList.scrollTop=0` on open.
- **Dependencies:** DOM events, CSS classes, `renderHistory`.
- **Mathematical correctness:** N/A (data correctness in F-014).
- **Security considerations:** innerHTML sink (F-014).
- **Known limitations:** No browser test; accessibility semantics incomplete.
- **Test evidence:** SRC only.
- **Status:** `SOURCE_IMPLEMENTED`
- **Recommended disposition:** Rebuild accessible history UI in P04.

### F-027 — Memory Indicator Display
- **Description:** `memoryIndicator` span shows `M: value` when memory ≠ 0.
- **Source location:** `app.js:496-503`; `index.html:80`.
- **Intended behavior:** Persistent visible indication of stored memory, restored on load.
- **Actual observed behavior:** Shown only after memory action; loading persisted memory 42 leaves indicator hidden (`hidden` true) until a memory action calls `updateMemoryIndicator` (T14). Text uses `formatNumber` grouped display; long values could overflow (visual not tested).
- **Dependencies:** `memoryIndicator`, `State.memory`.
- **Mathematical correctness:** Display only.
- **Security considerations:** None.
- **Known limitations:** Load-state bug; no keyboard discoverability needed (status).
- **Test evidence:** HARNESS T14.
- **Status:** `PARTIAL`
- **Recommended disposition:** Fix/validate on load in legacy if touched; native rebuild in P04.

### F-028 — Standalone Python Arithmetic CLI (`Untitled-1.py`)
- **Description:** 19-line script prompting two floats and an operator string, supporting `+ - * /`; division-by-zero handled as string result; invalid operator handled; prints `Result: ...`.
- **Source location:** `Untitled-1.py:1-19`.
- **Intended behavior:** Simple command-line four-function calculator.
- **Actual observed behavior:** Piped tests: `2 3 +` → exit 0 `Result: 5.0`; `1 0 /` → exit 0 `Result: Error: Division by zero`; `2 3 ^` → exit 0 `Result: Invalid operation`; `7 2 *` → exit 0 `Result: 14.0`; `abc 3 +` → exit 1 with uncaught `ValueError: could not convert string to float: 'abc'` traceback (PY-T1..T5). Not referenced by `index.html`/`app.js`; no persistence/graphing/history; binary float.
- **Dependencies:** Python 3 standard runtime only.
- **Mathematical correctness:** Float semantics (e.g., 0.1+0.2 binary), no domain issues beyond division; no unary minus prompt support (negative numbers can be entered as floats like `-3` since float accepts sign at prompt — yes `float("-3")` works); no exponent input validation for operator.
- **Security considerations:** Interactive stdin only; no file/network/exec; crashes on invalid numeric input (availability/UX, not RCE).
- **Known limitations:** No error handling for non-numeric input; English prompts; not integrated; not a scientific calculator.
- **Test evidence:** PY-T1..T5 (actual command in audit §5).
- **Status:** `PARTIAL`
- **Recommended disposition:** Preserve untouched as legacy artifact; not part of Android product; optionally archive in P01.

### F-029 — Node Test Export (`module.exports`)
- **Description:** Bottom of `app.js` exports `State`, `calculate`, `formatNumber`, `toRadians`, `toDegrees`, `factorial` when `module` exists.
- **Source location:** `app.js:961-974`.
- **Intended behavior:** Enable Node-based testing.
- **Actual observed behavior:** `node -e "require('D:/Job/calculator/app.js')"` fails with `ReferenceError: document is not defined` because top-level `document.addEventListener('DOMContentLoaded', initializeApp)` executes and `window.addEventListener` follows; exports unreachable without DOM stubs. No test files exist.
- **Dependencies:** Node globals (`module`), DOM top-level side effects.
- **Mathematical correctness:** N/A.
- **Security considerations:** None.
- **Known limitations:** Testability broken; no automated suite.
- **Test evidence:** Actual `node -e require(...)` output recorded in audit.
- **Status:** `BROKEN`
- **Recommended disposition:** Do not rely on it; native project establishes JVM test suites per verification standard in P02/P03.

### F-030 — External Google Fonts Typography
- **Description:** Loads `Space Grotesk` and `JetBrains Mono` from Google Fonts via `<link>` preconnect + stylesheet in HTML (lines 7–9) and duplicate CSS `@import` (`styles.css:5`); CSS font stacks fall back to system fonts.
- **Source location:** `index.html:7-9`, `styles.css:5,56-58`.
- **Intended behavior:** Premium typography.
- **Actual observed behavior:** Source inspection only; actual network requests/failures NOT RUN. Creates runtime third-party network dependency, privacy leak (IP/user-agent), duplicate fetch, offline font fallback (system fonts). No SRI/integrity (Google Fonts dynamic CSS generally doesn't support static SRI) and no CSP.
- **Dependencies:** Internet access to fonts.googleapis.com/fonts.gstatic.com.
- **Mathematical correctness:** N/A.
- **Security considerations:** Privacy/third-party supply-chain exposure (TM-W03).
- **Known limitations:** Offline font-dependent visuals degrade; font license obligations not verified in P00 (see dependency register).
- **Test evidence:** SRC; static scan V-08 flagged URLs only.
- **Status:** `SOURCE_IMPLEMENTED`
- **Recommended disposition:** Do not port network font loading; bundle verified-license fonts locally or use platform typography in Android.

### F-031 — No Dynamic Code Execution (`eval` / `Function`)
- **Description:** Verified absence of `eval()`, `new Function`, string timers, `document.write`, `exec`, `child_process`, `subprocess`, `os.system` in the inspected web/Python files; arithmetic is hardcoded JavaScript functions.
- **Source location:** Entire `app.js`, `index.html`, `Untitled-1.py`; grep result in audit.
- **Intended behavior:** Security baseline property.
- **Actual observed behavior:** Static scan returned `NO_DYNAMIC_EXEC_PATTERNS`; full manual read confirms no dynamic code execution of input.
- **Dependencies:** None.
- **Mathematical correctness:** Positive: no code-injection execution path; negative: no general expression parser exists at all.
- **Security considerations:** Preserve this property in native architecture (ADR-0008); no WebView/JS bridge for math.
- **Known limitations:** Scan covers inspected files only; future changes require re-scan.
- **Test evidence:** STATIC-T1 (audit §4); manual full-source read.
- **Status:** `VERIFIED`
- **Recommended disposition:** Keep as mandatory policy; add static analysis gate in P03/P12.

### F-032 — Dead / Unreachable / Placeholder Implementation Fragments
- **Description:** Fragments not reachable or not effective through product UI/UX: `SCIENTIFIC_FUNCTIONS.asin/acos/atan` + `handleAction` cases (no buttons/keys); `SCIENTIFIC_FUNCTIONS.pow` unused; `OPERATORS.power/modulo` unused (`modulo` action absent); `KEYBOARD_MAP['00']` impossible key; `State.isAnimating` never used; `findKeyElement` lookups mostly null for keyboard actions; `/sw.js` missing; CSS/JS animations for particles etc. functional but decorative.
- **Source location:** `app.js:50-51,54,59-60,67-69,74,88,100,305-307,332-338,659-675,953-959`; grep references.
- **Intended behavior:** N/A.
- **Actual observed behavior:** Source inspection; e.g., grep shows `modulo` only defined in constants, no handler/button; `asin` only in function map/action switch.
- **Dependencies:** None.
- **Mathematical correctness:** Misleads reviewers/maintainers; unused inverse trig math not validated in UI.
- **Security considerations:** Dead code enlarges audit surface; silent SW catch hides missing asset.
- **Known limitations:** Not exhaustive static dead-code analysis (no tool installed); manual review only.
- **Test evidence:** SRC; HARNESS T10 (pow/parentheses) and `node require` failure.
- **Status:** `UNSUPPORTED`
- **Recommended disposition:** Do not port; remove/mark honestly if legacy ever maintained; native build enforces zero fake features.

---

## 4. Roadmap Capability Gap Register (Target Product — Not Implemented)

All entries below are **PLANNED** roadmap capabilities or **UNSUPPORTED** in every existing artifact. None may be shown as functional until implemented, tested, and accepted per phase gates.

| ID | Capability | Current status | Target phase | Notes / truth constraint |
|---|---|---|---|---|
| F-101 | Full expression parser, AST, parentheses, precedence | PARTIAL (kernel only, K-002) | P03–P04 | Not reachable from the app. In the legacy prototype it is unsupported and falsely advertised in the shortcuts modal |
| F-102 | Exact integer/rational/decimal arithmetic; fractions; multiple result representations | PARTIAL (kernel only, K-001) | P03–P04 | Not reachable from the app. Legacy is binary double only |
| F-103 | Arbitrary-precision arithmetic & precision controls | SOURCE_IMPLEMENTED (kernel part only, N-002) | P03/P05 | Not compiled and not reachable from the app. Results of 16 to 100 digits for arithmetic, integer powers and square roots. No library was added |
| F-104 | Scientific functions complete (inverse/hyperbolic, RAD/GRAD control, domain/branch semantics) | PLANNED | P04–P05 | Only the square root exists in source (N-002). Legacy partial and inaccurate at special angles |
| F-105 | Complex numbers | PLANNED | P05 | None exists |
| F-106 | Variables, reuse, undo/redo, editable history | PARTIAL | P04 | Candidate only: undo/redo and typed session history host-JVM PASS; optional saved-history integration host-JVM/lint PASS (983), device pending. Session-only exact memory and variables (06D) have host-JVM evidence at Batch 09 (1,296 cases). Editing a past calculation as a new draft and saving named values (schema 2) are implemented in source at `9e59744d`, `NOT RUN`, independent review pending. No main promotion. |
| F-107 | Equation solving (single/multiple/systems), inequalities | PLANNED | P06 | None exists; failure must return INCONCLUSIVE not NO_SOLUTION |
| F-108 | Symbolic algebra: simplify, expand, factor, polynomials, manipulation | PLANNED | P06 | None exists; engine/license decision pending |
| F-109 | Calculus: derivatives, integrals, limits, series, supported ODEs | PLANNED | P06 | None exists; non-elementary handling required |
| F-110 | 2D/3D graphing, parametric/polar/implicit, intersections, extrema, sliders, export | PLANNED | P07 | None exists |
| F-111 | Linear algebra/matrices/vectors/determinants/eigenvalues/optimization | PLANNED | P08 | None exists |
| F-112 | Units, dimensions, constants, dimensional guardian, universal conversion | PLANNED | P08 | None exists; currency must never claim live unverified rates |
| F-113 | Physics laboratory (mechanics/EM/thermo/waves/optics/relativity/etc.) | PLANNED | P08 | None exists; scope/safety limitations required |
| F-114 | Engineering laboratory (electrical/mechanical/civil/etc.) | PLANNED | P09 | None exists; no certified-engineering claims |
| F-115 | Statistics, probability, distributions, regression, hypothesis tests, Monte Carlo | PLANNED | P09 | None exists |
| F-116 | Programmer calculator (bases, bitwise, IEEE 754, Unicode utilities) | PLANNED | P09 | None exists |
| F-117 | Scientific notebook, reproducible records, Sliders/What-If, export/import | PLANNED | P10 | None exists |
| F-118 | Local educational explanations, step-by-step traces, error localization, multi-method solver | PLANNED | P06/P10/P11 | No fake AI/steps; traces only from real engine rules |
| F-119 | Camera/handwriting math recognition (local-only) | PLANNED | P11 | License/privacy feasibility unresolved; no paid OCR/AI APIs |
| F-120 | Calculation Passport, verification engine, multi-method verification, provenance UI | PLANNED | P03/P10/P12 | Verification labels only when real checks exist; the kernel record (K-004) has no UI and no passport |
| F-121 | Modes (Everyday/Scientific/Professional/Research/Learning/Programmer/Lab/Notebook) | PLANNED | P04+ | Modes expose only implemented capabilities |
| F-122 | Android native app, themes (light/dark/AMOLED), tablets/foldables, accessibility, i18n (English/Arabic RTL) | PLANNED | P02–P04, P13 | Only the P02 foundation screen exists; legacy lacks i18n |
| F-123 | Offline local scientific intelligence (no paid AI) | PLANNED | P10–P11 | Deterministic local parsing/explanation only; no generative fake AI |
| F-124 | Scientific Dependency Graph, Reverse Physics Solver, Proof-Carrying Solutions | PLANNED | P08/P10 | Differentiators proposed; only claim what is implemented and verified |
| F-125 | Currency conversion | PLANNED (deferred) | Post-P08 if approved | Never stale/unverified data as live rates; no paid API |

### 4.0 Deferred Out of P03 (Mission 06)

| ID | Capability | Current status | Target phase | Notes / truth constraint |
|---|---|---|---|---|
| F-141 | Arabic-Indic digit input | PARTIAL | P04 | U+0660–U+0669 implemented in source at `9e59744d` through two new version tuples; the older profiles still reject them. Tests `NOT RUN`, independent review pending, keyboard and drawing on a device `NOT RUN`. Other numerals and separators stay rejected. |
| F-142 | Named constants, functions, angle modes | PLANNED | P05 | A call shape is reported `UNSUPPORTED` today |
| F-143 | Approximate-value entry point and numeric engine | SOURCE_IMPLEMENTED (kernel part only, N-001 to N-004) | P05 | Not compiled and not reachable from the app. B1 has its own result types; the approximate type of the P03 contract is still never produced |
| F-144 | Scientific notation | SOURCE_IMPLEMENTED (kernel part only, N-001) | P05 | Accepted by grammar `P05-EBNF-1`. The grammars the app uses still reject it |
| F-145 | Implicit multiplication | PLANNED | P05 | Currently rejected; needs a new grammar version |
| F-146 | n-ary syntax tree | PLANNED | P06 | Only if symbolic work shows it is useful |

### 4.1 Planned Tutor, Educational, and Adaptive Capability Expansion (P01 — refines F-118/F-121/F-123)

All entries below are **PLANNED only** (docs/architecture/roadmap), **not implemented, not authorized for implementation in P01, and not exposed in any UI**. They expand F-118, F-121, and F-123; they do not create separate competing math engines or duplicate implementation claims.

| ID | Capability | Current status | Target phase | Planned behavior / truth constraint |
|---|---|---|---|---|
| F-126 | Intelligent Tutor as first-class product pillar | PLANNED | P06/P10 | Pipeline `Kernel → Problem Classification → Solution Strategy → Structured Derivation → Verification → Explanation → Adaptive Presentation`; every transformation carries input, output, rule, conditions, assumptions, verification status, limitations; no fabricated steps; numeric checks never labeled proofs |
| F-127 | Quick Answer, Step-by-Step, and Deep Explanation presentation modes | PLANNED | P10 | Modes select explanation depth from real kernel/trace data; unsupported depth is labeled unavailable; no fake explanations |
| F-128 | Interactive Teacher mode and Hint Mode | PLANNED | P10 | Guided hints/interaction from verified rule records; hints do not alter results/verification; concise Teacher Mode never drops essential conditions/safety limitations |
| F-129 | Check My Solution with student-entered steps | PLANNED | P10 | Student input treated as untrusted; checked against real rule/condition records; reports genuine mismatch/unsupported/inconclusive honestly; no false acceptance |
| F-130 | Multiple Methods / alternative solution strategies | PLANNED | P06/P10 | Listed only when genuinely implemented and independently verified; no invented alternative methods |
| F-131 | Visual Learning with relevant graphs | PLANNED | P07/P10 | Only verified graphing capabilities from P07; no decorative/fake plots; accessibility/text alternatives; sampling limits disclosed |
| F-132 | Practice Mode (local exercise generation) | PLANNED | P10 | Deterministic bounded generation with validated parameters and independently verified answer keys; explicit scope; local-only progress |
| F-133 | Exam Practice Mode | PLANNED | P10/P11 | Locally generated/presented practice sets within verified scope; no official exam-equivalence claim, no paid content/API, no guaranteed exam outcomes |
| F-134 | Full-screen expandable learning workspace and timeline | PLANNED | P10 | Large expandable/full-screen solution area, scrollable solution timeline, structured notation, expandable rule-linked steps with reasons, rule references, assumptions/conditions, verification, alternative methods, graphs, student-entered steps, English/Arabic explanations |
| F-135 | Three independent presentation dimensions | PLANNED | P10 | User profile (Everyday, Student, Teacher, University, Engineer, Scientist, Programmer, Custom); academic level (Elementary, Preparatory/Middle, Secondary, Undergraduate, Postgraduate, Advanced, Custom); explanation preference L0–L6; same input/context yields consistent mathematical results; essential conditions/uncertainty/safety limitations never omitted; profiles are not security roles |
| F-136 | Teacher Mode planned capabilities | PLANNED | P10 | Concise solution presentation, alternative methods, worksheet/answer-key generation, difficulty/multiple-version configuration, step-visibility configuration, common-mistake guidance, supported solution grading, classroom presentation, PDF export, local question bank, custom formula library, interactive graph/physics demonstrations, exam-preparation tools — only as individually implemented/verified; no student data collection or cloud service |
| F-137 | Student Mode planned capabilities | PLANNED | P10 | Detailed steps, reasons, prerequisite concepts, interactive hints, step-by-step participation, mistake detection, supported solution checking, local progress, adaptive difficulty only when deterministic/verified, practice generation, visual math, physics explanations, notebook support, local progress summaries, optional local TTS only if offline behavior verified; no accounts/trackers/telemetry/external AI |
| F-138 | Adaptive explanation selection and local learning progress | PLANNED | P10/P11 | Validated local preferences/progress only; no account/cloud sync/trackers/external AI; deterministic bounded selection rules; child/student privacy and Google Play audience/Families requirements verified from official sources before any release |
| F-139 | Local deterministic scientific intelligence and practice adaptation | PLANNED | P11 | Local rule-backed problem interpretation/supported word-problem guidance/practice adaptation within bounded verified scope; no DeepSeek/Nemotron/LLM weights or downloads, no paid AI/OCR/math APIs; no unrestricted conversational claims |
| F-140 | Bilingual educational explanations and RTL math presentation | PLANNED | P10 | English and Arabic explanations tied to structured rule/step records; tested bidi math/RTL parity; translation must preserve rule meaning, conditions, assumptions, and limitations |

---

### 4.2 P04 native candidate checkpoint (not a legacy status or main promotion)

Source `ca8b971c62f4f3d15362b3376e98cba930c5381e` / `7c441513a622cfb077fdcb82db7b3f3b6f97d21e`, [05 report](../reports/CAL-P04-GITHUB-DIRECT-ENGINEERING-05-REPORT.md). Prior 937-case evidence historical; [Batch 03](../reports/CAL-P04-DIRECT-BATCH-03-LOCAL-QUALIFICATION.md) 983 host-JVM cases at `3a2dd75d79c3915a7b3027f44b6e5d68be2013c3` only.

| Native capability | Status | Evidence boundary |
|---|---|---|
| Undo/redo and session history | PARTIAL | Earlier host-JVM PASS, device controls and current integration not qualified. |
| Codec and pure store | PARTIAL | Earlier host-JVM PASS, Android storage runtime and 05 regression pending. |
| Optional saved history load/save/clear/disable | PARTIAL | Muse source PASS; DeepSeek batch 03 983 host-JVM/lint PASS; Android restart/IO/UX pending. |
| Structured exact binding engine foundation | PARTIAL | Muse Spark independent 06B source ACCEPTED; DeepSeek Batch 05 1036 host-JVM/lint PASS at a871edb; R4/R5 closed in tested scopes; 06C activates bound profile in app source only, independent review/qualification pending. |
| Ans and frozen session-history replay | PARTIAL | Director §10.2 satisfied; Batch 07 reported/reconciled 1082 PASS, W01–W03/F01 closed in host-JVM/lint scope, publication independently ACCEPTED at feb62fa under D-46; device NOT RUN. |
| Exact memory and variables A to Z (06D), session only | PARTIAL | Source candidate `ee6307b083a43d4a38a7bfea0bafbb0eb300c621` / `870c77e3f4cb021615c227f5ac2af857d24b9c56`; 47 new test methods, compilation, lint and device all `NOT RUN`; independent source review pending. [Report](../reports/CAL-P04-06D-INTEGRATED-IMPLEMENTATION-REPORT.md). |
| Edit a past calculation, session and saved | PARTIAL | Source `9e59744dd2a0e16db32c7fc8ee47063094304653` / `ccb53146329146a76e29d4b29769414db278781e`; tests `NOT RUN`, review and device pending. The past record never changes. [Report](../reports/CAL-P04-SOVEREIGN-INTEGRATED-CLOSURE-01-REPORT.md). |
| Durable exact values, schema 2 with confirmed upgrade from schema 1 | PARTIAL | Same source; tests `NOT RUN`, Android storage and restart `NOT RUN`. Not encrypted or authenticated; older builds cannot read it. |
| Arabic-Indic input F-141 | PARTIAL | Same source; tests `NOT RUN`, keyboard, drawing and TalkBack `NOT RUN`. |
| Search, sort, export or sharing of history; saved Mem or variables | PLANNED | Outside this mission. No control is shown. |

---

## 5. Registry Integrity Notes

- Every existing visible control was mapped: function bar (12 controls: sin, cos, tan, log, ln, sqrt, pow, factorial, pi, e, percent, backspace) and keypad (40 controls incl. digits, operators, memory, AC/CE, backspace, equals, scientific shortcuts). All are accounted for in F-001–F-032; the only user-visible controls lacking a distinct working behavior are the advertised keyboard shortcuts documented in F-016/F-017.
- P01 added F-126–F-140 as planned Tutor/educational/adaptive capabilities only. They refine F-118/F-121/F-123 and have **no implementation, controls, assets, or runtime evidence**. Legacy F-001–F-032 statuses are unchanged because the four legacy files were preserved untouched.
- No legacy or roadmap feature is classified `VERIFIED` except the negative security property F-031 (no dynamic code execution in inspected files). Foundation (A-) and kernel (K-) entries are library or build evidence, not product features.
- Legacy harness evidence covers JavaScript logic in Node VM with stub DOM. Legacy browser and accessibility runs remain `NOT RUN`.
- Update rule: any status change requires added evidence in `docs/quality/VERIFICATION_STANDARD.md` or its successor test records and an update to this registry + continuity document. Planned entries never become `VERIFIED` through documentation, compilation, or a passing mock test.
