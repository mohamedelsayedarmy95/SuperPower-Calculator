# MASTER ARCHITECTURE — SUPERPOWER CALCULATOR

**Document ID:** ARCH-MASTER-001  
**Mission:** CAL-SOVEREIGN-FOUNDATION-01; consolidated under CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01); **P02 foundation executed under CAL-SOVEREIGN-ANDROID-FOUNDATION-03**  
**Date:** 2026-12-19  
**Status:** **P02 FOUNDATION EXECUTED** — Minimal native Android `:app` module verified (offline build, physical device smoke). Remaining architecture remains PROPOSED TARGET for subsequent technical qualification. **P03 exact kernel added under Mission 06** (`:math:contracts`, `:math:parser`, `:math:engine-exact`; executor evidence, independent acceptance pending). The app does not use it yet; no product feature is exposed.  
**Authorities:** Project Director (product and final decision), GPT-6.2 (Architecture Authority / independent review)  
**Product identity:** SUPERPOWER CALCULATOR — “Calculate. Understand. Learn. Teach. Discover.”  
**Implementing agent of record for this document:** DeepSeek (OpenCode)

---

## 1. Purpose and Scope

This document specifies the target architecture for a native Android-first scientific computing platform. It is deliberately a specification, not an implementation. Its purpose is to make the next missions (P01–P04) bounded, testable, and safe, and to prevent repeating the structural defects verified in the existing web prototype.

The existing legacy files (`index.html`, `styles.css`, `app.js`, `Untitled-1.py`) are classified **LEGACY REFERENCE PROTOTYPE — NON-PRODUCTION — NOT RELEASE QUALIFIED** and are preserved byte-identical at the repository root (`docs/continuity/CALCULATOR_CONTINUE_CHAT.md` §D). The audit in `docs/audits/INITIAL_BASELINE_AUDIT.md` found critical state/correctness defects, no expression parser, untruthful keyboard shortcuts, unsafe DOM insertion from stored history results, and a missing service worker. The target architecture replaces the computation core entirely and must not adapt, wrap, or redeploy legacy logic.

Approved target direction (for technical qualification, not implementation): native Android, Kotlin, Jetpack Compose, modular monolith, pragmatic Clean Architecture, unidirectional data flow, immutable UI state, pure Kotlin/JVM math kernel, explicit mathematical domain contracts, offline-first local computation, local persistence, and no mandatory backend/account/cloud or `INTERNET` permission for core. Specific libraries, module boundaries, persistence technology, CAS engine, Android API levels, and build versions remain pending evidence-based decisions. Binding architecture rules are in `docs/governance/ARCHITECTURE_INTEGRITY_POLICY.md`; educational architecture is in `INTELLIGENT_TUTOR_ARCHITECTURE.md` and `ADAPTIVE_EXPERIENCE_ARCHITECTURE.md`.

**What this document does not authorize:** creating modules, adding dependencies, writing Android code, enabling paid infrastructure, triggering CI, or starting P02. Those require separate Director-approved missions.

---

## 2. Architectural Drivers

| Driver | Consequence for the Architecture |
|---|---|
| Mathematical correctness is priority #1 | Pure-Kotlin computation core with explicit value semantics (exact/symbolic/approximate), independent verification hooks, no display-string round-tripping into numeric state |
| Scientific reliability and explicit assumptions | Result objects carry assumptions, domain restrictions, precision/basis, units, and verification status |
| Zero fake features and evidence integrity | Engine capabilities are registered with verified status; UI renders only qualified capabilities or clearly labeled unsupported states |
| Offline computation, zero recurring cost | No mandatory backend, account, internet permission, telemetry, ads, or paid SDK for core functionality |
| Privacy and security by design | Minimal permissions, private local storage, validated persistence, no dynamic code execution, bounded parsing, no network by default |
| High-craft accessible UX, i18n | Compose design system with tokens, TalkBack/keyboard support, English/Arabic + RTL/Unicode math layout readiness, responsive phones/tablets/foldables |
| Long-term maintainability | Modular monolith, unidirectional data flow, immutable state, explicit contracts, module boundaries introduced only when justified |
| Resource safety on mobile | Budget-aware execution, cancellation, bounded recursion/iterations, worker isolation where cancellation is unreliable |
| Intelligent tutoring and adaptive experience | First-class educational layer consuming verified engine traces; no separate competing math engine per profile/level; truthful rule-linked derivations only |
| Zero additional cost and device-first quality | Local deterministic computation; no paid APIs/AI/OCR/cloud; physical Android devices over USB/ADB rather than emulators |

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

**Educational subsystem boundary (planned):** `Mathematical Kernel → Problem Classification → Solution Strategy → Structured Mathematical Derivation → Verification Engine → Educational Explanation Engine → Adaptive Presentation`. The kernel, classification, strategy, derivation, and verification stages are pure Kotlin/JVM domain concerns; explanation formatting and adaptive surfaces are presentation concerns. Explanation consumes real structured traces and never alters or invents mathematics (`INTELLIGENT_TUTOR_ARCHITECTURE.md`).

---

## 4. Layer and Dependency Rules

1. **Presentation → Application → Domain Contracts ← Engine implementations.**
2. **Infrastructure adapters implement interfaces declared by the domain/application layer** (dependency inversion). Android APIs never leak into `:math-*` modules.
3. Mathematical contract and engine modules are **pure Kotlin/JVM** (`kotlin("jvm")`), runnable and testable without an Android emulator.
4. **Allowed flow:** presentation depends on application; application depends on domain contracts; engine modules depend on domain contracts and shared value types. Engine modules must not depend on presentation/application/Android. Domain contracts must not depend on engine implementations. No cycles.
5. **Module creation rule:** do not create empty modules to match a diagram. Introduce a module when it owns real functionality, has independent tests, or establishes a necessary dependency boundary. For P02/P03 the expected minimal set is small (see §5).
6. **Display/formatting is pure presentation.** Numeric values are never round-tripped through formatted strings (directly prevents audit finding C-01).
7. A mathematical "capability registry" (internal metadata) enumerates what the parser and engines support with verification status; the UI must not expose unsupported operations as if functional.
8. **Single authoritative result per input/context.** User profile, academic level, and explanation preference select presentation and explanation depth only. They never select or create a competing mathematical engine, alter correctness, or hide essential domain/assumption/uncertainty/safety conditions.
9. **No hidden AI or network dependency.** Educational explanations, hints, practice generation, and adaptive behavior must be deterministic local features backed by kernel/trace/rule data. No LLM, external AI API, model download, tracker, or account is part of any layer.

---

## 5. Proposed Module Catalog (P02 `:app` and P03 Kernel Created)

Names are provisional pending Architecture Authority approval. The `:app` module was created in P02 and the three `:math:*` kernel modules marked CREATED in P03; all other items remain plans, not existing directories. The exception is `:math:engine-numeric`, which exists as a P05 B1 source candidate and has not been compiled.

| Proposed module | Type | Responsibility | When justified | Status |
|---|---|---|---|---|
| `:app` | Android application | DI wiring, navigation host, application lifecycle, single Activity, theme host | P02 | **CREATED & VERIFIED** (CAL-SOVEREIGN-ANDROID-FOUNDATION-03) |
| `:core:designsystem` | Android library | Compose tokens (color/type/spacing/shape), theme (light/dark/AMOLED), reusable accessible controls, previews | P04 (earliest P02 if needed) | PLANNED |
| `:core:model` | Pure Kotlin | Shared immutable domain value types (Expression, ScalarValue, ResultEnvelope, Diagnostic, Assumptions, Unit, Precision) if not kept in contracts | P03 |
| `:math:contracts` | Pure Kotlin/JVM | Canonical `Rational`, exact values, result states, error taxonomy, budget/cancellation contract, verification and trace types. Engine capability descriptors are not built | P03 | **CREATED** (Mission 06) |
| `:math:parser` | Pure Kotlin/JVM | Lexer with three operator aliases, iterative shunting-yard parser, versioned AST, depth/size limits, diagnostics with source spans. Locale decimal separators are deferred | P03 | **CREATED** (Mission 06) |
| `:math:engine-exact` | Pure Kotlin/JVM | Exact rational arithmetic, exact decimal rendering, independent verification and trace assembly behind contracts | P03–P04 | **CREATED** (Mission 06) |
| `:math:engine-numeric` | Pure Kotlin/JVM | Approximate numeric functions (roots, exp/log, trig with domain/branch policy), precision/rounding rules | P04–P05 | **SOURCE CANDIDATE** (P05 B1: arithmetic, integer powers and square roots; not compiled, not used by the app) |
| `:math:verify` | Pure Kotlin/JVM | Independent-check strategies allowed by phase (interval/residual checks, exact cross-checks), explicit verification status; never mislabels numeric evidence as proof | P03+ |
| `:math:algebra` / `:math:calculus` / `:math:solvers` | Pure Kotlin/JVM | Symbolic manipulation, differentiation, integration, equation solving, systems — split only when code justifies | P06+ |
| `:math:linalg` / `:math:stats` / `:math:units` | Pure Kotlin/JVM | Linear algebra, statistics/probability, dimensional analysis/units — introduced per feature mission | P08–P09 |
| `:feature:calculator` | Android library/feature | Everyday/scientific keypad UI, expression editor, result card, assumptions/passport display | P04 |
| `:feature:history` | Android library/feature | Editable history with undo/redo, persistence, recall into expression | P04 |
| `:feature:graphing` | Android library/feature | 2D/3D graph lab, sampling budgets, rendering (P07+) | P07 |
| `:feature:notebook` | Android library/feature | Reproducible notebook entries, replay, export/import | P10 |
| `:education:contracts` | Pure Kotlin/JVM | Planned educational contracts: structured derivation step fields, strategy/rule IDs, practice blueprint/answer-key verification records, learning-progress interfaces | P10 (only when real code exists) |
| `:education:explain` | Pure Kotlin/JVM | Planned deterministic classification/strategy-record/explanation selection and practice generation from kernel traces; no LLM, no external API | P10–P11 (split only if real code justifies) |
| `:feature:tutor` | Android library/feature | Planned Tutor/learning workspace: large solution area, scrollable timeline, expandable steps, modes, Teacher/Student presentation, local progress | P10 (after trace foundations) |
| `:data:persistence` | Android library | Room/DataStore-backed validated storage implementing domain repositories, including optional local learning preferences/progress | P02/P04; learning P10 |
| `:platform:*` | Android library | Thin adapters (clipboard, file export, optional local recognition, optional local platform TTS) | when needed |

Anti-goals: no module per screen; no separate module for a single function; no microservices; no remote API layer; no analytics/telemetry/AI-model modules. No listed module is created by this document; candidate education modules are introduced only when their phase is approved and real functionality justifies them.

---

## 6. Mathematical Execution Architecture

The normative contract is `docs/mathematics/ENGINE_CONTRACT.md`. Summary:

```
Input text (already bounded)
  → Normalization (Unicode, locale, whitespace; pure, logged in trace)
  → Lexing (tokens with spans; rejects illegal code-like constructs)
  → Parsing (bounded depth and size; AST with source spans; grammar version)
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

P03 implements the parts of this pipeline that exact arithmetic needs: there is no separate normalisation, domain-and-assumption or engine-selection stage, and there is one engine. `docs/mathematics/ENGINE_CONTRACT.md` §12 records what is built.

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

### 6.2 Educational and Adaptive Extension (Planned, Normative Direction)

The educational pipeline is `Mathematical Kernel → Problem Classification → Solution Strategy → Structured Mathematical Derivation → Verification Engine → Educational Explanation Engine → Adaptive Presentation` (`docs/architecture/INTELLIGENT_TUTOR_ARCHITECTURE.md`).

- Every derivation transformation identifies its **input, output, transformation rule, required conditions, assumptions, verification status, and limitations**. Derivations are emitted during actual solving, never reconstructed as fictional prose from a final numeric answer.
- Numerical sampling or substitution residuals are never labeled formal proof. Unsupported trace depth is returned as unavailable/limited rather than invented.
- `Problem Classification` and `Solution Strategy` are deterministic, bounded, rule-backed services over the same kernel/context. They do not create parallel mathematical engines.
- **Three independent presentation dimensions** (`docs/architecture/ADAPTIVE_EXPERIENCE_ARCHITECTURE.md`): user profile (Everyday, Student, Teacher, University, Engineer, Scientist, Programmer, Custom), academic level (Elementary, Preparatory/Middle, Secondary, Undergraduate, Postgraduate, Advanced, Custom), and explanation preference L0–L6.
- Same input and mathematical context produces consistent mathematical results across all profiles/levels. Shorter presentations omit depth, never essential domain, branch, assumption, uncertainty, unit, or safety conditions. Unimplemented depth/features are not rendered as working surfaces.

---

## 7. Presentation and Interaction Architecture

- **Jetpack Compose**, single-Activity app, unidirectional data flow: UI emits intents → ViewModel/use-case layer → immutable `UiState` → Compose renders. No mutable global singleton state like `State.currentInput`.
- **Modes** (interface complexity is progressive): Everyday, Scientific, Professional/Research, Learning, Programmer, Physics/Engineering Lab, Scientific Notebook, plus planned Tutor **Teacher Mode** and **Student Mode**. Mode controls visible tool surfaces and defaults, not hidden capability claims. Features absent from a phase are not rendered as fake controls; profiles are not security roles.
- **Tutor workspace (planned P10):** large expandable/full-screen solution area, scrollable solution timeline, structured notation, expandable rule-linked steps with reasons/rule references/assumptions/conditions/verification, alternative methods where genuinely supported, relevant verified graphs, student-entered step checking, hints, local practice/exam-practice generation, and English/Arabic explanations. Planned presentation modes: Quick Answer, Step-by-Step, Deep Explanation, Interactive Teacher, Hint Mode, Check My Solution, Multiple Methods, Visual Learning, Practice Mode, Exam Practice Mode. All are roadmap items only (`docs/features/FEATURE_REGISTRY.md`).
- **Structured expression editing**: expression model/AST-backed editor with cursor-aware tokens, not a plain string with fragile substring parsing on each key.
- **Layout/Design System**: design tokens derived only after Director approval of branding; light, dark, optional AMOLED; responsive for compact/medium/expanded widths, foldables, tablets, portrait/landscape; restrained animation with `prefers-reduced-motion` equivalent (Android animator duration scale / accessibility settings respected).
- **Accessibility**: minimum touch targets ≥ 48dp, semantic roles for all controls, TalkBack labels (concise, localized, not raw symbols alone), focus order, keyboard navigation on external keyboards, live-region equivalents for result announcements, high-contrast support, no reliance on color alone, scalable fonts, test requirements in `docs/quality/VERIFICATION_STANDARD.md`.
- **Internationalization**: no hardcoded user strings in composables; resource-based localization; English + Arabic initially targeted per Director order, with RTL layout mirroring and bidirectional isolation for mathematical spans (Unicode isolates/algorithmically tested rendering); number/format input parsing aware of locale decimal separators and Unicode digits where approved.
- **No redesign or movement of the legacy web prototype in P00/P01**; native design system starts in P04, Tutor workspace in P10. Legacy files stay byte-preserved at root and are not enabled on GitHub Pages or any deployment.

---

## 8. Persistence Architecture

- **Local only** by default: private app storage. No account, no cloud sync, no remote database.
- Candidate technologies (not approved yet): Room for structured history/notebooks; DataStore for typed preferences. Final choice pending P02/P04 design review and license verification.
- **Stored data is untrusted input on read**: explicit schema version, validation, size limits, migration path, safe rendering (Compose text, no HTML/WebView).
- History supports view, recall (as exact value or expression reference — never re-parsed display string), edit, delete, undo/redo, clear-all; retention cap configurable; timestamps stored in UTC.
- Sensitive content: expressions/notes may be personal; no logging of expression content; Android backup rules explicitly reviewed; no signing keys or secrets in app storage or repo.
- Future notebook/export formats require versioned schema + validation (ADR-0013).
- Planned adaptive settings and learning progress are stored **locally only** by default (profile, academic level, explanation preference, practice history/progress). No account, cloud sync, tracker, telemetry, or external AI API is required or permitted. Child/student privacy and Google Play audience declarations must be evaluated before any release; stored preferences are validated like all other persisted state.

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
| Educational generation limits | Classification, explanation selection, hint/practice generation, exercise validation | Deterministic bounded output; no unbounded generation, no fabricated fallback; `RESOURCE_LIMIT`/unavailable message |

UI behavior: long computations run off the main thread with cancellation; timeout never triggers unannounced destructive reset (the web prototype silently calls `clearAll()` 1.5 s after errors, erasing user work). Adaptive presentation never starts unbounded or hidden computation; it formats/selects from bounded kernel and trace results.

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
- **Educational/adaptive privacy**: learning profiles/progress stay local; no accounts, trackers, telemetry, or external AI APIs; no LLM/Nemotron/DeepSeek orchestration or model files are bundled or downloaded; practice answer keys come from verified deterministic computation. Child/student privacy and Google Play audience requirements are evaluated before any student-facing release (`docs/security/THREAT_MODEL.md` §3.4).

---

## 11. Build and Toolchain Architecture

Baseline inventory (P00 evidence, not modifications):
- JDK 17.0.18 (Temurin) installed, `JAVA_HOME` set.
- Android SDK at `D:\Development\Android\Sdk` (`ANDROID_HOME` set): platforms `android-35`, `android-36`, `android-36.1`, `android-37.0`; build-tools `34.0.0`–`37.0.0`; platform-tools `adb` 1.0.41 (37.0.1); cmdline-tools 23.0; `emulator.exe` absent on PATH/SDK check.
- Android Studio `2025.3.4` installed; Gradle wrapper distribution 9.4.1 cached in user profile; `gradle`/`gradlew`/`kotlinc` not on PATH; Git 2.54.0; Node 24.15.0; npm 11.12.1; Python 3.15.2; GitHub CLI installed.

Target build principles (to execute in P02/P03 after approval):
- P01 establishes the private Git baseline and project-local hygiene attributes without installing or upgrading toolchain components; no workflow files or Actions execution.
- Gradle wrapper pinned and committed at P02; Kotlin/AGP/Compose versions selected at P02 from verified compatibility with installed SDK/JDK and official release documentation (not guessed here).
- Version catalog; dependency locking; dependency verification metadata; no snapshot dependencies; reproducible build flags evaluated.
- Reuse existing cached Gradle distribution `9.4.1`, installed Temurin JDK 17.0.18, Android Studio 2025.3.4, and SDK at `D:\Development\Android\Sdk` where verified compatible; do not duplicate installations or modify shared caches.
- Local JVM tests are primary for math logic; Android runtime verification uses physical devices over USB/ADB. **Do not install/run emulators, create AVDs, or download system images** (`STORAGE_AND_TOOLCHAIN_POLICY.md`, `PHYSICAL_DEVICE_TESTING_POLICY.md`).
- CI-free local verification is the default. Any future CI requires explicit mission approval and must meet `CI_RESOURCE_GOVERNANCE.md` (manual/batched/zero unauthorized spending). No workflow exists in P01 and repository Actions are disabled where permitted.
- Static analysis/formatting tool choices pending license verification and no installation in P00/P01.

---

## 12. Relationship to Existing Web Prototype and Migration Strategy

The legacy prototype is **LEGACY REFERENCE PROTOTYPE — NON-PRODUCTION — NOT RELEASE QUALIFIED**. It is not wrapped in a WebView, deployed, or modified. Migration is capability-driven:

1. **Preserve** original four files in place byte-for-byte (SHA-256 identities recorded; no edits, renames, or line-ending normalization; `.gitattributes` marks them `-text`).
2. **Reuse intent, not implementation:** design tokens/visual direction, interaction inventory (keypad layout, history panel, status/toast concepts, light/dark theme, responsive breakpoints), and the audit's defect list as negative test fixtures. Rebuild in Compose only after P04 design-system mission.
3. **Do not port:** direct string state, display-string re-parsing, manual `innerHTML` rendering, localStorage schema, unverified shortcuts, placeholder service worker, global mutable state.
4. **Future disposition (requires explicit Director approval):** legacy files remain at repository root in P01; relocation to an archive directory, remediation, or retirement requires a separate hash-verified mission. No GitHub Pages, public deployment, or product representation of the prototype is authorized.
5. **Standalone Python script:** not imported by the web app and not part of target runtime; preserve as-is; may serve only as a tiny reference example; not a dependency.

---

## 13. Cross-Cutting Quality and Verification

See `docs/quality/VERIFICATION_STANDARD.md` and `docs/mathematics/MATHEMATICAL_CORRECTNESS_STANDARD.md`.

- Multi-layer test strategy: pure JVM unit tests for lexer/parser/engines/educational trace logic; contract tests; property-based/metamorphic tests; differential tests against independent oracles; golden cases with hand-derived answers; fuzz tests for parser and persistence; resource-exhaustion tests; UI/Compose tests; accessibility checks (TalkBack, switch access, large font); **physical-device** compatibility/performance matrix over USB/ADB (no emulators); release artifact verification. Tutor/adaptive checks must verify rule-linked trace fidelity, profile/level result consistency, bilingual/RTL presentations, no omitted essential conditions at concise levels, and independently verified practice answer keys.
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
| AR-09 | Explanations can drift from real engine steps or overclaim depth; option/choice of wording is not mathematical truth | PENDING P06/P10 trace schema, rule-linked explanation tests, zero-fake-feature audit; numeric checks never labeled proofs |
| AR-10 | Adaptive profiles/levels (L0–L6) could accidentally hide conditions or create profile-specific math | Architectural invariant + tests enforce identical result/context and mandatory essential-information envelope at every level |
| AR-11 | Student/teacher data and child privacy obligations; Play audience/families requirements time-sensitive | Local-only progress, no accounts/trackers/telemetry/external AI; dedicated privacy review and official Play policy verification before any student-facing release |
| AR-12 | Local practice generation could produce invalid exercises or wrong answer keys | Deterministic bounded generators with validated parameters, independent answer-key verification, resource budgets, and explicit unsupported scopes |
| AR-13 | Toolchain compatibility and physical-device availability unverified for P02; emulator absent by policy | P02 dedicated toolchain qualification; physical USB/ADB devices required for runtime evidence; no installations or emulators in P01 |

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
