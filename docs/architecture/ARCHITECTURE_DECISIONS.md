# ARCHITECTURE DECISIONS REGISTER

**Project:** Calculator / Calcura — Android Scientific Computing Platform  
**Mission:** CAL-SOVEREIGN-FOUNDATION-01  
**Status key:** `PROPOSED` (awaiting Director / Architecture Authority), `PENDING DIRECTOR APPROVAL`, `ACCEPTED` (directed in execution order), `REJECTED`, `SUPERSEDED`.

This register records foundation-level decisions. No decision marked `PROPOSED` has been implemented. No Android code, Gradle build, or dependency exists yet in `D:\Job\calculator`.

---

## ADR-0001 — Canonical Workspace and Preservation-First Migration

- **Status:** ACCEPTED (Director execution order; preserve existing files)
- **Context:** Workspace `D:\Job\calculator` contains four user-owned files (`app.js`, `index.html`, `styles.css`, `Untitled-1.py`). No Git repository exists.
- **Decision:** Treat `D:\Job\calculator` as the sole canonical workspace. Existing web files are preserved unchanged during foundation. Future migration must be incremental, with the legacy prototype retained in place until the Director approves a structured transition (e.g., moving web prototype to a `legacy/` archive in a dedicated, approved Git commit or keeping it as a reference directory).
- **Consequences:** No source modification, no rename, no deletion during P00. Future Android modules must not sit in a way that overwrites existing files. Baseline SHA-256 identities are recorded in the continuity document.

## ADR-0002 — Do Not Shrink the Product to the Prototype, and Do Not Assume a WebView Wrapper

- **Status:** PROPOSED (technical recommendation)
- **Context:** Existing prototype is a single-page DOM calculator with direct state mutation and no expression parser. It has UX assets (dark/light palette, responsive keypad, history panel, shortcuts modal) but a correctness-unsafe computation core. A WebView wrapper would preserve every baseline defect and add web-runtime attack surface and lifecycle complexity.
- **Decision:** The target Android product should be native Kotlin + Jetpack Compose. A WebView wrapper is not an acceptable production architecture for the mathematical workspace. Reusable assets from the prototype (visual tokens, interaction inventory, keyboard mapping intent) may be re-implemented natively after audit; no code is migrated blindly.
- **Alternatives considered:** (a) PWA-only web app (rejected for production because of web DOM/storage exposure, weaker local-compute isolation, and no native scientific input/sensor/rendering integration); (b) WebView hybrid (rejected as above); (c) full clean-room rewrite without audit (rejected because useful UX intent and pitfalls must inform the new design).
- **Consequences:** Native engineering effort is required. Prototype remains as behavioral evidence and historical baseline. Final choice remains with the Director.

## ADR-0003 — Native Android with Kotlin and Jetpack Compose

- **Status:** PROPOSED (preferred technology direction per Director order)
- **Context:** Android-first platform, premium UX, offline computation, no paid infrastructure.
- **Decision:** Use Kotlin, Jetpack Compose, AndroidX libraries, Gradle with dependency locking/verification, and a recent stable Android Gradle Plugin compatible with the installed toolchain at the time of P02. Exact versions must be resolved at P02 against installed SDK/JDK and official release notes; they are deliberately not hardcoded here because Google Play and AGP requirements are time-sensitive.
- **Consequences:** Requires Gradle wrapper and verified JDK/SDK alignment in P02 (current environment has JDK 17.0.18 and Android SDK API 35–37 installed; Android Studio 2025.3.4; cached Gradle 9.4.1 wrapper distribution). Toolchain verification is NOT YET RUN.

## ADR-0004 — Modular Monolith, Clean Dependency Direction

- **Status:** PROPOSED
- **Context:** A scientific platform must isolate mathematical kernels from UI and Android APIs while avoiding distributed-system overhead.
- **Decision:** Build a modular monolith with Gradle modules introduced only when justified. Conceptual dependency direction:
  `:app` → feature/presentation modules → use-case/application layer → pure Kotlin/JVM math contract modules ← engine implementation modules; infrastructure adapters (:data, :platform) implement domain-defined interfaces.
  No Android types in `:math-*` modules. No circular dependencies. No microservices, no remote backend.
- **Consequences:** Initial module list is deliberately small: `:app`, `:core:designsystem`, `:core:model` (when needed), `:math:contracts`, `:math:parser`, and additional engine modules only when a real engine is built (e.g., `:math:exact`, `:math:decimal`, `:math:numeric`). Empty placeholder modules are prohibited.
- **Note:** This refines the Director's conceptual direction; module names remain subject to Architecture Authority approval at P02/P03.

## ADR-0005 — Pure-JVM Mathematical Kernel and Explicit Execution Contract

- **Status:** PROPOSED
- **Context:** The legacy prototype has no separation between display formatting and numeric state, causing the critical state-corruption defects (C-01/C-02 in the audit). A contract is required before any engine implementation.
- **Decision:** All mathematical work flows through the pipeline defined in `docs/mathematics/ENGINE_CONTRACT.md`: normalization → lexing → grammar validation → AST → semantic/domain/assumption validation → resource-budget validation → engine selection → computation → result verification → trace → structured result. Engines return structured states (`EXACT`, `APPROXIMATE`, `CONDITIONALLY_VALID`, `NO_SOLUTION`, `INFINITE_SOLUTIONS`, `UNDEFINED`, `INCONCLUSIVE`, `UNSUPPORTED`, `RESOURCE_LIMIT`, `CANCELLED`, `ERROR`) with assumptions, domain, precision, units, and provenance. No engine throws raw user-facing strings; no UI string parsing feeds numeric state.
- **Consequences:** P03 must implement contracts and an initial parser/evaluator with tests before UI wiring in P04. Result display formatting becomes a pure presentation adapter. Verification is explicitly separated (`VERIFIED` requires independent evidence).

## ADR-0006 — Numeric Representation Policy: No Silent Binary-Float Exactness

- **Status:** PROPOSED (policy); exact engine selection PENDING P03
- **Context:** The prototype uses JavaScript double precision for all arithmetic, formats to at most 10 fraction digits, and re-parses locale-grouped strings. Examples: `2 ÷ 3 × 3` yields `2.0000000001`; `0.1 + 0.2` is silently rounded to `0.3` without indicating approximation; `tan(90°)` yields `1.633124e+16` instead of undefined.
- **Decision:**
  1. Exact integer/rational results use arbitrary-precision integer/rational arithmetic (e.g., BigInteger/BigDecimal or a reviewed arbitrary-precision library) where inputs are exact and operations are exact.
  2. Decimal inputs are captured exactly as written (e.g., `0.1` is a rational 1/10, not a binary float) where feasible, with explicit precision/rounding policy at approximate conversion.
  3. Transcendental/special functions use documented high-quality numerical algorithms with explicit precision targets, domain checks, branch rules, and error bounds where available.
  4. Approximations are never labeled exact. Display rounding is presentation-only and never mutates stored numeric state.
  5. Exact, symbolic, and approximate engines are pluggable behind contracts; complex values carry their own type or explicit refusal.
- **Consequences:** P03 defines the value model and rounding/formatting rules; P04 must not ship as a double-only engine hidden behind an "exact" label.

## ADR-0007 — Zero Paid Infrastructure, Local-First, No Telemetry

- **Status:** ACCEPTED (Director policy)
- **Context:** Non-negotiable financial and privacy constraints in the execution order.
- **Decision:** No paid backend, database, cloud compute, AI API, OCR API, Render/Neon/Railway/Vercel/Firebase paid services, AWS, Azure, or commercial SDK requiring recurring payment. Core functionality is fully offline. No ads, analytics, trackers, crash-reporting SDKs, or account system are introduced without a separately approved mission. The Android app must not request `INTERNET` permission for core functionality; network-using optional features, if ever approved, must be isolated, permission-scoped, user-initiated, and privacy-reviewed. Google Play registration fees (if publishing) are a separate unavoidable expense requiring explicit Director authorization and must not be committed in this mission.
- **Consequences:** Recognition, currency conversion, and "scientific intelligence" must be local-first; currency data cannot be represented as live without approved verified sourcing. OCR via proprietary Play-services SDKs or paid APIs requires explicit review and is not pre-approved.

## ADR-0008 — No `eval`, No Dynamic Code Execution for Mathematics

- **Status:** ACCEPTED (security policy; confirmed baseline has no eval)
- **Context:** Baseline web prototype contains no `eval`/`new Function`, which is good. Future expression parsing must retain this property.
- **Decision:** Mathematical input is untrusted text parsed by a bounded lexer/parser into a typed AST and evaluated by interpreted engines. Dynamic code generation, `Function` constructors, template evaluation, shell execution, and WebView `JavascriptInterface` exposure of the math core are prohibited. Reject excessively deep, long, or ambiguous input with structured errors.
- **Consequences:** Parser grammar and AST are versioned and fuzz-tested; resource budgets per `ENGINE_CONTRACT`.

## ADR-0009 — Resource Governance Model

- **Status:** PROPOSED
- **Context:** CAS operations, factorization, high-precision arithmetic, graph sampling, and solvers can consume unbounded time/memory. The legacy prototype has no input length guard (accepts 200+ digit strings) and silent timeouts that reset state.
- **Decision:** Every request carries a budget: max input characters, max tokens, max AST depth, max precision digits, max iterations, wall-clock deadline, memory soft ceiling, and cancellation token propagated to long-running loops. Violations return `RESOURCE_LIMIT` or `CANCELLED` — never a fabricated result or a crash. UI remains responsive through coroutine dispatchers and cancellation; timeout never silently clears user data. Where an engine cannot honor cancellation, it must run in an isolated worker/process with hard termination before production adoption.
- **Consequences:** P03 defines budget data structures; P07+ graphing/solvers implement sampling/iteration caps; tests include resource-exhaustion cases.

## ADR-0010 — Persistence and Privacy Boundary

- **Status:** PROPOSED
- **Context:** Prototype uses browser `localStorage` under key `calcura-state` with no schema validation or versioning, unescaped rendering of stored results, and memory non-restoration bug.
- **Decision:** On Android use local private storage (Room/DataStore or equivalent reviewed AndroidX components) with schema versioning, migration, validation (treat stored data as untrusted), and no cloud sync by default. History retention is capped and user-clearable. No sensitive data collection. Backups follow Android data-extraction rules (explicitly configured; secrets/signing material never stored). Logging must not contain user expressions at info level and no analytics.
- **Consequences:** P02 establishes storage contracts; P04 history module implements validated serialization.

## ADR-0011 — Git Initialization and Publication Deferred

- **Status:** PENDING DIRECTOR APPROVAL (P01)
- **Context:** Workspace is not a Git repository; no remote; no commits. Foundation mission forbids `git init`, commit, push, and GitHub repo creation.
- **Decision (recommended plan, not executed):** In P01, with Director authorization: initialize `main` locally, add `.gitignore` for Gradle/IDE/build artifacts and local properties, commit baseline source + foundation docs as the first commit, create a private GitHub repository via approved method, configure `origin`, and push `main`. Never commit keystores, `local.properties`, tokens, or `.env` files. GitHub corrections by Architecture Authority are reconciled via controlled sync (fetch + reviewed cherry-pick/PR, no force push, no reset of local work).
- **Consequences:** Until P01, no history or remote exists. Continuity document records state `NOT INITIALIZED`.

## ADR-0012 — Dependency, License, and Supply-Chain Gate

- **Status:** ACCEPTED (policy); candidate approvals PENDING
- **Context:** Candidate math libraries have differing licenses and transitive effects; no licenses were verified from authoritative sources in P00.
- **Decision:** No dependency is installed or approved in P00. Candidate register in `docs/dependencies/DEPENDENCY_AND_LICENSE_REGISTER.md` lists purpose, verification status, and constraints. Before adoption: verify license from upstream text, record transitive dependencies and notices, verify signatures/checksums where feasible (Gradle dependency verification), pin versions with lockfiles, maintain SBOM, and assess CVEs. Copyleft/proprietary candidates need explicit Director legal/distribution decision. JVM platform classes (`BigInteger`/`BigDecimal`) are the only obvious standard-library options and still require target-runtime confirmation at P02/P03.
- **Consequences:** P03 may start with pure Kotlin/JVM custom bounded rational/big-decimal adapters or standard library only; external libraries wait for verification.

## ADR-0013 — Import/Export and Untrusted Content Policy

- **Status:** PROPOSED
- **Context:** Future notebooks, import/export, and possible camera recognition introduce untrusted files/images.
- **Decision:** All file/URI input is treated as untrusted: size limits, content-type/format sniffing, bounded parsing, no path traversal, no execution of serialized code, no embedded HTML rendering without sanitization. Exports use explicit versioned formats (documented schema) with validation on import. Recognition runs locally only.
- **Consequences:** P10/P11 must specify formats and security tests before enabling.

## ADR-0014 — Verification and Independent Oracles

- **Status:** PROPOSED
- **Context:** Self-referential tests cannot validate math correctness. Development-time oracles are permitted only under their licenses and without runtime/paid dependency.
- **Decision:** Build a verification harness with hand-derived cases, known mathematical identities, differential testing against independent development-time tools (e.g., SymPy/mpmath used only if license and environment permit, never as mandatory Android runtime), property-based tests, metamorphic tests, and fuzzing for parser/resource safety. Oracles remain out of the release APK unless individually approved. No claim of "formal proof" without an actual formal method.
- **Consequences:** P03 defines test fixtures; each scientific feature declares its oracle, tolerance, and assumptions.

## ADR-0015 — Branding and Legacy Asset Status

- **Status:** PROPOSED / PENDING DIRECTOR
- **Context:** HTML title uses "Calcura | Premium Calculator" and "Precision Engine". The brand "Calcura" has no verified trademark clearance. The marketing label "Precision Engine" is unsupported by the current double-precision, 10-fraction-digit implementation and cannot be carried into production as a precision claim without evidence.
- **Decision:** Treat "Calcura" as working title pending Director/trademark review. Do not reuse "Precision Engine" or similar claims unless matched by documented product behavior (precision, verification). Reuse only audited design tokens/interaction ideas in native Compose.
- **Consequences:** Marketing copy and naming decisions are deferred; no legal clearance is asserted.

---

## Open Architectural Questions (Unresolved)

1. **Exact value architecture:** custom rational/big-decimal core vs reviewed libraries (Apfloat, etc.) — requires license verification and performance benchmarks on target Android devices.
2. **Symbolic engine choice:** build-vs-adopt (Symja vs custom) — license, APK size, method count, startup, cancellation behavior, and correctness all unverified.
3. **Graphing rendering stack:** Compose Canvas vs dedicated engine — deferred to P07 after 2D correctness/budget design.
4. **Minimum Android API / target API:** must be chosen at P02/P14 against official Google Play requirements at that time; not frozen in P00.
5. **Default module granularity:** avoid premature module explosion; confirm at P02 with real code and build-time measurements.
6. **Recognition scope:** any camera/OCR capability requires local-only technical and license validation (proprietary ML Kit vs open-source alternatives); PENDING.
7. **Persistence engine:** Room vs DataStore vs custom file format for history/notebooks; decide with schema requirements at P02/P04.
8. **Git hosting identity and repository name:** not created; Director decision in P01.

---

## Decision Traceability

Every `PROPOSED` ADR above is referenced by the roadmap phase that must ratify it: ADR-0002/0003/0004 at P01–P02; ADR-0005/0006/0009 at P03; ADR-0010 at P02/P04; ADR-0012 continuously; ADR-0013 at P10–P11; ADR-0014 at P03+; ADR-0015 before P04 UI branding.
