# MASTER ARCHITECTURE — CALCULATOR / CALCURA

**Document ID:** ARCH-MASTER-001  
**Mission:** CAL-SOVEREIGN-FOUNDATION-01  
**Date:** 2026-12-19  
**Status:** PROPOSED TARGET ARCHITECTURE — foundation specification only. No Android application, Gradle module, or runtime dependency has been created.  
**Authorities:** Project Director (product and final decision), GPT-6.2 (Architecture Authority / independent review)  
**Implementing agent of record for this document:** DeepSeek (OpenCode)

---

## 1. Purpose and Scope

This document specifies the target architecture for a native Android-first scientific computing platform. It is deliberately a specification, not an implementation. Its purpose is to make the next missions (P01–P04) bounded, testable, and safe, and to prevent repeating the structural defects verified in the existing web prototype.

The existing workspace `D:\Job\calculator` contains only a browser prototype (`index.html`, `styles.css`, `app.js`) and a standalone Python arithmetic script (`Untitled-1.py`). The audit in `docs/audits/INITIAL_BASELINE_AUDIT.md` found critical state/correctness defects, no expression parser, untruthful keyboard shortcuts, unsafe DOM insertion from stored history results, and a missing service worker. The target architecture therefore replaces the computation core entirely while preserving user-owned legacy files in place until an approved migration.

**What this document does not authorize:** creating modules, adding dependencies, writing Android code, initializing Git, or spending money. Those require separate Director-approved missions.

---

## 2. Architectural Drivers

| Driver | Consequence for the Architecture |
|---|---|
| Mathematical correctness is priority #1 | Pure-Kotlin computation core with explicit value semantics (exact/symbolic/approximate), independent verification hooks, no display-string round-tripping into numeric state |
| Scientific reliability and explicit assumptions | Result objects carry assumptions, domain restrictions, precision/basis, units, and verification status |
| Zero fake features and evidence integrity | Engine capabilities are registered with verified status; UI renders only qualified capabilities or clearly labeled unsupported states |
| Offline computation, zero recurring cost | No mandatory backend, account, internet permission, telemetry, ads, or paid SDK for core functionality |
| Privacy and security by design | Minimal permissions, private local storage, validated persistence, no dynamic code execution, bounded parsing, no network by default |
| Premium UX, accessibility, i18n | Compose design system with tokens, TalkBack/keyboard support, English/Arabic + RTL/Unicode math layout readiness, responsive tablets/foldables |
| Long-term maintainability | Modular monolith, unidirectional data flow, immutable state, explicit contracts, module boundaries introduced only when justified |
| Resource safety on mobile | Budget-aware execution, cancellation, bounded recursion/iterations, worker isolation where cancellation is unreliable |

---

## 3. System Context

```
┌──────────────────────────────────────────────────────────────────────────────┐
│ Android app (single APK/AAB, offline-first, no mandatory backend)            │
│                                                                              │
│  Presentation (Jetpack Compose, immutable UI state, UDF)                    │
│      │ intents/actions                              ▲ state / results       │
│      ▼                                              │                        │
│  Application layer (use cases, ViewModels, coordinators, budgets)           │
│      │ domain calls                                 ▲ structured results     │
│      ▼                                              │                        │
│  Mathematical Domain Contracts (pure Kotlin/JVM, no Android imports)        │
│      │                                                                       │
│      ├── Expression pipeline: Normalizer → Lexer → Parser → AST →           │
│      │   Semantic/Domain/Assumption Validation → Budget Check → Engine       │
│      │   Selection → Compute → Verify → Trace → Structured Result            │
│      │                                                                       │
│      ├── Arithmetic engines: exact/rational, arbitrary-precision decimal,   │
│      │   numerical (transcendental), complex; later symbolic/calculus,      │
│      │   solvers, linear algebra, statistics, units/dimensions, physics     │
│      │                                                                       │
│      └── Verification oracle interface (development/test + runtime checks)  │
│                                                                              │
│  Infrastructure adapters                                                    │
│      ├── Persistence (history, settings, notebooks) — local private storage │
│      ├── Clipboard, sharing/export (user initiated)                         │
│      ├── Optional local recognition adapter (future, approved phase only)   │
│      └── Platform time/logging (privacy-safe; no telemetry)                 │
└──────────────────────────────────────────────────────────────────────────────┘
```

No server component exists. No cloud database, sync service, AI API, or paid API is part of this architecture. Optional future capabilities (local OCR, unit data updates) must remain local or explicitly user-initiated and Director-approved; none are assumed.

---

## 4. Layer and Dependency Rules

1. **Presentation → Application → Domain Contracts ← Engine implementations.**
2. **Infrastructure adapters implement interfaces declared by the domain/application layer** (dependency inversion). Android APIs never leak into `:math-*` modules.
3. Mathematical contract and engine modules are **pure Kotlin/JVM** (`kotlin("jvm")`), runnable and testable without an Android emulator.
4. **Allowed flow:** presentation depends on application; application depends on domain contracts; engine modules depend on domain contracts and shared value types. Engine modules must not depend on presentation/application/Android. Domain contracts must not depend on engine implementations. No cycles.
5. **Module creation rule:** do not create empty modules to match a diagram. Introduce a module when it owns real functionality, has independent tests, or establishes a necessary dependency boundary. For P02/P03 the expected minimal set is small (see §5).
6. **Display/formatting is pure presentation.** Numeric values are never round-tripped through formatted strings (directly prevents audit finding C-01).
7. A mathematical "capability registry" (internal metadata) enumerates what the parser and engines support with verification status; the UI must not expose unsupported operations as if functional.

---

## 5. Proposed Module Catalog (Not Created)

Names are provisional pending Architecture Authority approval. Every item below is a plan, not an existing directory.

| Proposed module | Type | Responsibility | When justified |
|---|---|---|---|
| `:app` | Android application | DI wiring, navigation host, application lifecycle, single Activity, theme host | P02 |
| `:core:designsystem` | Android library | Compose tokens (color/type/spacing/shape), theme (light/dark/AMOLED), reusable accessible controls, previews | P04 (earliest P02 if needed) |
| `:core:model` | Pure Kotlin | Shared immutable domain value types (Expression, ScalarValue, ResultEnvelope, Diagnostic, Assumptions, Unit, Precision) if not kept in contracts | P03 |
| `:math:contracts` | Pure Kotlin/JVM | Stable interfaces: parser, evaluator, engine, result states, error taxonomy, budget/cancellation contract, verification/provenance, engine capability descriptors | P03 |
| `:math:parser` | Pure Kotlin/JVM | Input normalization (Unicode operators, locale decimal separators per config), lexer, Pratt/precedence-climbing parser, versioned AST, depth/size limits, diagnostics with source spans | P03 |
| `:math:engine-exact` | Pure Kotlin/JVM | Exact integer/rational arithmetic and decimal representation policy behind contracts | P03–P04 |
| `:math:engine-numeric` | Pure Kotlin/JVM | Approximate numeric functions (roots, exp/log, trig with domain/branch policy), precision/rounding rules | P04–P05 |
| `:math:verify` | Pure Kotlin/JVM | Independent-check strategies allowed by phase (interval/residual checks, exact cross-checks), explicit verification status; never mislabels numeric evidence as proof | P03+ |
| `:math:algebra` / `:math:calculus` / `:math:solvers` | Pure Kotlin/JVM | Symbolic manipulation, differentiation, integration, equation solving, systems — split only when code justifies | P06+ |
| `:math:linalg` / `:math:stats` / `:math:units` | Pure Kotlin/JVM | Linear algebra, statistics/probability, dimensional analysis/units — introduced per feature mission | P08–P09 |
| `:feature:calculator` | Android library/feature | Everyday/scientific keypad UI, expression editor, result card, assumptions/passport display | P04 |
| `:feature:history` | Android library/feature | Editable history with undo/redo, persistence, recall into expression | P04 |
| `:feature:graphing` | Android library/feature | 2D/3D graph lab, sampling budgets, rendering (P07+) | P07 |
| `:feature:notebook` | Android library/feature | Reproducible notebook entries, replay, export/import | P10 |
| `:data:persistence` | Android library | Room/DataStore-backed validated storage implementing domain repositories | P02/P04 |
| `:platform:*` | Android library | Thin adapters (clipboard, file export, optional local recognition) | when needed |

Anti-goals: no module per screen; no separate module for a single function; no microservices; no remote API layer; no analytics/telemetry modules.

---

## 6. Mathematical Execution Architecture

The normative contract is `docs/mathematics/ENGINE_CONTRACT.md`. Summary:

```
Input text (already bounded)
  → Normalization (Unicode, locale, whitespace; pure, logged in trace)
  → Lexing (tokens with spans; rejects illegal code-like constructs)
  → Parsing (bounded recursion; AST with source spans; grammar version)
  → Semantic Validation (symbols, arity, known operators/functions, unit syntax)
  → Domain & Assumption Validation (real/complex mode, angle mode, non-zero denominators, branch ranges)
  → Resource Budget Validation (size, depth, precision, iterations, deadline, cancellation)
  → Engine Selection (exact → symbolic → numeric fallback with explicit policy; capability lookup)
  → Computation (cooperative cancellation; budget checks in loops; no raw host-language eval)
  → Result Verification (independent checks where supported; records method + limitations)
  → Explanation Trace (rule-linked steps or explicit "no trace available")
  → Structured Result (state, value or symbolic form, assumptions, units, precision, provenance, diagnostics)
  → Presentation (formatting only; locale/RTL-aware; no state mutation of numeric value)
```

Engine selection must never silently downgrade correctness expectations: if an exact engine is required by user mode but unavailable, return `UNSUPPORTED` or `APPROXIMATE` explicitly rather than an unlabeled float. `INCONCLUSIVE` is distinct from `NO_SOLUTION`.

### 6.1 Value Model Requirements (P03 design target)

- **Exact integers and rationals** (arbitrary precision) for exact arithmetic; division by zero → `UNDEFINED` with reason, never Infinity blindly.
- **Exact decimal representation of written decimal literals** (e.g., `0.1` as rational 1/10 or decimal kind) or documented alternative approved at P03.
- **Algebraic/symbolic expressions** for CAS phases.
- **Approximate reals** with explicit precision metadata and error/interval representation where feasible.
- **Complex numbers** as a distinct value type with branch-cut conventions for functions.
- **Units and dimensions** attached to quantities; incompatible operation → structured error (not silent numeric).
- **Uncertainty** attached where user provides measurement uncertainty or statistical estimate.
- **Undefined/NaN/Infinity** are explicit result states, never silently formatted as numbers.

---

## 7. Presentation and Interaction Architecture

- **Jetpack Compose**, single-Activity app, unidirectional data flow: UI emits intents → ViewModel/use-case layer → immutable `UiState` → Compose renders. No mutable global singleton state like `State.currentInput`.
- **Modes** (interface complexity is progressive): Everyday, Scientific, Professional/Research, Learning, Programmer, Physics/Engineering Lab, Scientific Notebook. Mode controls visible tool surfaces, not hidden capability claims. Features absent from a phase are not rendered as fake controls.
- **Structured expression editing**: expression model/AST-backed editor with cursor-aware tokens, not a plain string with fragile substring parsing on each key.
- **Layout/Design System**: design tokens derived only after Director approval of branding; light, dark, optional AMOLED; responsive for compact/medium/expanded widths, foldables, tablets, portrait/landscape; restrained animation with `prefers-reduced-motion` equivalent (Android animator duration scale / accessibility settings respected).
- **Accessibility**: minimum touch targets ≥ 48dp, semantic roles for all controls, TalkBack labels (concise, localized, not raw symbols alone), focus order, keyboard navigation on external keyboards, live-region equivalents for result announcements, high-contrast support, no reliance on color alone, scalable fonts, test requirements in `docs/quality/VERIFICATION_STANDARD.md`.
- **Internationalization**: no hardcoded user strings in composables; resource-based localization; English + Arabic initially targeted per Director order, with RTL layout mirroring and bidirectional isolation for mathematical spans (Unicode isolates/algorithmically tested rendering); number/format input parsing aware of locale decimal separators and Unicode digits where approved.
- **No redesign of existing web prototype in P00**; native design system starts in P04.

---

## 8. Persistence Architecture

- **Local only** by default: private app storage. No account, no cloud sync, no remote database.
- Candidate technologies (not approved yet): Room for structured history/notebooks; DataStore for typed preferences. Final choice pending P02/P04 design review and license verification.
- **Stored data is untrusted input on read**: explicit schema version, validation, size limits, migration path, safe rendering (Compose text, no HTML/WebView).
- History supports view, recall (as exact value or expression reference — never re-parsed display string), edit, delete, undo/redo, clear-all; retention cap configurable; timestamps stored in UTC.
- Sensitive content: expressions/notes may be personal; no logging of expression content; Android backup rules explicitly reviewed; no signing keys or secrets in app storage or repo.
- Future notebook/export formats require versioned schema + validation (ADR-0013).

---

## 9. Resource Governance Architecture

Normative parameters are set at P03 but must include:

| Budget | Scope | Failure mode |
|---|---|---|
| Max input length (code points/bytes) | All expression/file text inputs | `RESOURCE_LIMIT` with diagnostic |
| Max token count / AST nodes / recursion depth | Parser and AST walkers | `RESOURCE_LIMIT`; iterative or depth-counted parsing (avoid stack overflow) |
| Max numeric precision / digit count | Exact and approximate engines | `RESOURCE_LIMIT` or user-visible cap |
| Max solver iterations / sampling points | Solvers, graph sampling, integration, optimization | `INCONCLUSIVE` or `RESOURCE_LIMIT`, never fabricated output |
| Wall-clock deadline | Per computation, enforced cooperatively | `CANCELLED` (user) or `RESOURCE_LIMIT` (budget) |
| Memory ceiling | Per request where measurable | Safe failure; worker isolation if engine can't cancel |
| Concurrency limit | Heavy jobs serialized/limited | Queue/reject with clear state |

UI behavior: long computations run off the main thread with cancellation; timeout never triggers unannounced destructive reset (the web prototype silently calls `clearAll()` 1.5 s after errors, erasing user work).

---

## 10. Security Architecture Summary

Detailed threat model: `docs/security/THREAT_MODEL.md`; baseline: `docs/security/SECURITY_BASELINE.md`.

- **No dynamic code execution** of mathematical input; no WebView for core UI; no JS evaluation engines.
- **Least privilege**: core app requests no `INTERNET` permission, no location/contacts/storage permissions beyond system file picker when user exports/imports.
- **Component hygiene**: Android components default non-exported; `android:exported` explicitly set only where required; no exported services/receivers; no deep links unless needed and validated; no `usesCleartextTraffic`.
- **Dependency integrity**: version catalogs/lockfiles, Gradle dependency verification, reviewed licenses, SBOM generated at build; no unreviewed third-party SDKs (no ad/analytics/telemetry).
- **Build integrity**: release signing key generated and stored outside repo with Director control at P14; debug config never shipped as release; no signing keys or `local.properties` committed; reproducible-build settings assessed.
- **Input validation**: all external data (text, files, clipboard, future camera images, storage reads) bounded and validated before parsing.
- **Logging/privacy**: no sensitive expression content in logs or crash reports; no telemetry; privacy policy & Google Play Data Safety declarations must match actual behavior when release is prepared.
- **Cryptography**: no custom crypto; none needed for local calculator core; if notebook encryption is ever added it must use platform/audited primitives under a dedicated approved mission.

---

## 11. Build and Toolchain Architecture

Baseline inventory (P00 evidence, not modifications):
- JDK 17.0.18 (Temurin) installed, `JAVA_HOME` set.
- Android SDK at `D:\Development\Android\Sdk` (`ANDROID_HOME` set): platforms `android-35`, `android-36`, `android-36.1`, `android-37.0`; build-tools `34.0.0`–`37.0.0`; platform-tools `adb` 1.0.41 (37.0.1); cmdline-tools 23.0; `emulator.exe` absent on PATH/SDK check.
- Android Studio `2025.3.4` installed; Gradle wrapper distribution 9.4.1 cached in user profile; `gradle`/`gradlew`/`kotlinc` not on PATH; Git 2.54.0; Node 24.15.0; npm 11.12.1; Python 3.15.2; GitHub CLI installed.

Target build principles (to execute in P02/P03 after approval):
- Gradle wrapper pinned and committed at P01/P02; Kotlin/AGP/Compose versions selected at P02 from verified compatibility with installed SDK/JDK and official release documentation (not guessed here).
- Version catalog; dependency locking; dependency verification metadata; no snapshot dependencies; reproducible build flags evaluated.
- CI-free local verification possible at first; if any hosted CI is considered later it must be free-tier compatible with no financial commitment and no required paid minutes (not approved now).
- Static analysis/formatting tool choices pending license verification and no installation in P00.

---

## 12. Relationship to Existing Web Prototype and Migration Strategy

The legacy prototype is **not** wrapped in a WebView and **not** modified in P00. Migration is capability-driven:

1. **Preserve** original four files in place (hashes recorded; no edits).
2. **Reuse intent, not implementation:** design tokens/visual direction, interaction inventory (keypad layout, history panel, status/toast concepts, light/dark theme, responsive breakpoints), and the audit's defect list as negative test fixtures. Rebuild in Compose only after P04 design-system mission.
3. **Do not port:** direct string state, display-string re-parsing, manual `innerHTML` rendering, localStorage schema, unverified shortcuts, placeholder service worker, global mutable state.
4. **Archive plan (P01/P02, pending Director):** keep prototype files at repository root initially or relocate into a documented `legacy/web-prototype/` folder only after explicit approval and a hash-verified move commit. No files will be renamed during P00.
5. **Standalone Python script:** not imported by the web app and not part of target runtime; preserve as-is; may serve only as a tiny reference example; not a dependency.

---

## 13. Cross-Cutting Quality and Verification

See `docs/quality/VERIFICATION_STANDARD.md` and `docs/mathematics/MATHEMATICAL_CORRECTNESS_STANDARD.md`.

- Multi-layer test strategy: pure unit tests for lexer/parser/engines; contract tests; property-based/metamorphic tests; differential tests against independent oracles; golden cases with hand-derived answers; fuzz tests for parser and persistence; resource-exhaustion tests; UI/Compose tests; accessibility checks (TalkBack, switch access, large font); device/emulator matrix; performance benchmarks; release artifact verification.
- Verification status is recorded per feature with explicit oracle and limitations. No "self-consistency" tests masquerading as correctness.
- A feature cannot be `VERIFIED` from compilation or source inspection alone; status definitions live in `docs/features/FEATURE_REGISTRY.md` and `docs/quality/VERIFICATION_STANDARD.md`.

---

## 14. Known Architectural Risks and Open Questions

| ID | Risk / Question | Current disposition |
|---|---|---|
| AR-01 | Exact/arbitrary-precision engine choice affects correctness, APK size, speed | PENDING P03 design + benchmark + license verification |
| AR-02 | Symbolic/CAS scope is extremely large; unbounded feature promises risk fake or shallow features | Phase-gated in roadmap; capabilities admitted only with verification |
| AR-03 | Recognized OCR/handwriting via proprietary Google Play services SDK conflicts with zero-paid/open licensing/offline goals; local OSS OCR size/quality unknown | PENDING P11 mission with explicit trade-off review; not pre-approved |
| AR-04 | 3D/2D graphing performance across low-end devices; cancellation of native rendering | PENDING P07 budgets/benchmarks |
| AR-05 | Full Arabic RTL math rendering complexity (bidi operators, mirrored symbols) | PENDING P04 design-system/i18n validation |
| AR-06 | Google Play policies, target API, data safety, testing requirements change over time | Must be re-verified from official sources at P02/P14/P15; not frozen here |
| AR-07 | "World-class" claims cannot be made without comparative usability testing | Future research/benchmarking mission; no superiority claims now |
| AR-08 | Unit/constant data provenance (BIPM/NIST) needs versioned datasets and license/attribution review | PENDING P08 |

---

## 15. References

**Links listed in the execution order — NOT INSPECTED/fetched during this mission; proposed for subsequent research and verification:**

- Android Architecture: https://developer.android.com/topic/architecture
- Android Modularization: https://developer.android.com/topic/modularization
- OWASP MASVS: https://mas.owasp.org/MASVS/
- OWASP MASTG: https://mas.owasp.org/MASTG/
- NIST DLMF: https://dlmf.nist.gov/
- NIST Fundamental Physical Constants: https://physics.nist.gov/cuu/Constants/
- BIPM: https://www.bipm.org/
- SymPy Documentation: https://docs.sympy.org/
- Google Play Developer Help: https://support.google.com/googleplay/android-developer/

All findings about the existing project come from local inspection and the Node VM/Python tests recorded in `docs/audits/INITIAL_BASELINE_AUDIT.md`.
