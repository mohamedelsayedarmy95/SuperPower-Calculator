# MASTER ROADMAP — CALCULATOR / CALCURA

**Document ID:** ROADMAP-001  
**Mission of origin:** CAL-SOVEREIGN-FOUNDATION-01  
**Status:** PROPOSED long-term roadmap; phase boundaries and content are subject to Director revision after evidence-based architectural review. Only P00 has been executed (foundation mission). **No phase below P00 has started.**

This roadmap maps the Director's product vision to bounded, evidence-gated phases. Feature names here are **not implementation claims**. Every roadmap capability is tracked as `PLANNED`/`UNSUPPORTED` in `docs/features/FEATURE_REGISTRY.md` until a later mission completes acceptance criteria and independent review.

---

## 1. How to Read This Roadmap

- **Phase IDs:** P00–P16 as directed.
- **Status values:** `DONE (PENDING ACCEPTANCE)`, `NOT STARTED`, `REVISION PROPOSED`, `DEFERRED`.
- **Exit rule:** a phase closes only when its acceptance criteria are evidenced, Documentation + continuity are updated, and Director/Architecture Authority accepts the phase. No phase may silently absorb scope from a later phase.
- **Financial rule:** any phase step needing a paid service, trial, billing profile, or non-free SDK requires prior explicit Director authorization. Google Play registration/publishing fees are external obligations and are not authorized in P00.
- **Quality rule:** each phase inherits `docs/quality/VERIFICATION_STANDARD.md`, `docs/mathematics/MATHEMATICAL_CORRECTNESS_STANDARD.md`, and `docs/governance/ENGINEERING_CONSTITUTION.md`.

---

## 2. Phase Plan

### P00 — Foundation Discovery and Governance
**Status:** DONE in this mission — PENDING DIRECTOR ACCEPTANCE (foundation acceptance is not product acceptance).  
**Scope executed:** Read-only baseline verification; source audit; feature truth registry; target architecture; ADRs; threat model; security baseline; mathematical correctness standard; engine contract; dependency/license register; verification standard; engineering constitution; roadmap; release gates; audit; canonical continuity; final report.  
**Acceptance criteria:** All 15 required docs exist with substantive project-specific content; four original files preserved with identical SHA-256; no dependency installed; no cloud resource created; no Git init/commit/push; blocker list and Director decisions documented; continuity ends with `CURRENT RESUME HERE`.  
**Evidence:** `docs/reports/CAL-SOVEREIGN-FOUNDATION-01-REPORT.md`, `docs/audits/INITIAL_BASELINE_AUDIT.md`.

### P01 — Git Baseline and Repository Establishment
**Status:** NOT STARTED — requires explicit Director authorization (ADR-0011).  
**Scope:** Initialize Git repository in `D:\Job\calculator` on default branch `main`; author `.gitignore` (build outputs, IDE files, `local.properties`, keystores, signing material, temp); keep original files in place; commit baseline legacy source + P00 documentation as controlled first commit; create private GitHub repository only if Director approves and `gh` authentication is already user-authorized (no paid plan required); configure `origin` without embedding credentials; push `main`; record commit SHA and remote (credential-redacted) in continuity. Define process for Architecture Authority corrections (PR/fetch + reviewed merge; no force push/reset).
**Acceptance criteria:** `git status` clean; baseline commit exists; SHA-256 of legacy files unchanged from P00; remote configured and reachable (if remote creation authorized); no secrets in tree or history; `.gitignore` verified; continuity §L updated with commit/remote; no force operations.  
**Prerequisites:** Director approval; GitHub identity/repo name decision; authentication handled by user/approved tooling.

### P02 — Verified Android Toolchain and Application Foundation
**Status:** NOT STARTED.  
**Scope:** Verify/complete local toolchain (Gradle wrapper pinned; Android Studio/AGP/Kotlin/Compose versions compatible with installed JDK and SDK; emulator/device availability; resolve missing `emulator.exe` or use approved physical device/alternative for tests). Create minimal `:app` Compose project with ADR-0004 structure (only needed modules). Configure version catalog, dependency locking, Gradle dependency verification, license register updates (verified from authoritative sources before adding any dependency). Manifest baseline: no `INTERNET` permission, no dangerous permissions, components non-exported except launcher. Set up unit test task and build verification. No product features yet beyond verified build/smoke screen.
**Acceptance criteria:** Reproducible local debug build (`./gradlew :app:assembleDebug` or approved equivalent) and unit test task pass from clean checkout with pinned wrapper; dependency verification enabled; merged manifest audit shows zero dangerous/INTERNET permissions; minimal app launches on approved emulator/device; toolchain versions and commands recorded; no secrets committed; continuity updated.  
**Prerequisites:** P01 complete; Director authorization; any needed SDK/toolchain components installed only with authorization (no paid services); device/emulator test capability confirmed.

### P03 — Mathematical Kernel and Expression Execution Contracts
**Status:** NOT STARTED.  
**Scope:** Create pure Kotlin/JVM modules (`:math:contracts`, `:math:parser`, initial exact/rational engine and minimal numeric engine as justified). Implement `ENGINE_CONTRACT`: typed values, diagnostics, budgets, cancellation token, result states, provenance/verification record, bounded lexer/parser/AST with source spans, initial grammar (numbers, operators, parentheses, unary minus, constants, selected functions), angle-mode enum, exact integer/rational arithmetic, structured unsupported/inconclusive/resource outcomes. Implement contract tests, parser fuzz/limit tests, exactness tests, and regression suite for all P00 audit logic cases (T1–T34 translate to kernel/state-machine tests where applicable). No UI required.
**Acceptance criteria:** Contract tests pass across engines; baseline math cases meet `ENGINE_CONTRACT` §5.1 semantics (e.g., `1000×1000+1` exact `1,000,001`; `2÷3×3` exact `2`; `1÷0` → `UNDEFINED`; deep input returns `RESOURCE_LIMIT`, not stack overflow; cancellation works within budget); parser has no eval/dynamic code; verification report records commands/output and limitations; dependency additions verified and registered; Architecture Authority review.  
**Prerequisites:** P02 build/test infrastructure; numeric engine choice/licensing decision (BigInteger/BigDecimal vs approved library).

### P04 — Everyday Calculator and Premium Design-System Foundation
**Status:** NOT STARTED.  
**Scope:** Compose design system (`:core:designsystem`) with tokens, light/dark (AMOLED optional), typography, responsive compact/medium/expanded layouts, restrained motion respecting system settings; UDF/MVI presentation for everyday calculator + initial scientific keypad backed by P03 kernel; immutable UI state; structured error/assumption display; editable history with undo/redo, variables, memory, multiple result representations (exact fraction/decimal where justified); local validated persistence; keyboard parity; TalkBack semantics; English + Arabic/RTL foundation; no fake shortcuts/buttons.
**Acceptance criteria:** Everyday operations & chaining pass automated UI + kernel tests; display formatting never mutates values; history typed persistence survives valid/corrupt storage tests; accessibility checks (semantics, TalkBack script, focus order, minimum touch targets, large font) pass on device/emulator; keyboard map tested 1:1 with visible actions; Arabic RTL smoke verified; performance targets (keypress→display latency) measured; independent review sign-off.  
**Prerequisites:** P03 accepted; branding/trademark working-title decision (ADR-0015); design tokens approved.

### P05 — Advanced Scientific Calculation
**Status:** NOT STARTED.  
**Scope:** Complete scientific functions with explicit domains/branches: trig + inverse/hyperbolic, DEG/RAD/GRAD control & provenance, logs/exponentials/roots, powers, high-precision settings, exact/symbolic special-angle handling where specified, complex numbers, constants with provenance, domain validation and approximation labeling, precision/rounding UI, scientific error diagnostics.
**Acceptance criteria:** Feature-by-feature correctness evidence against independent oracles/hand-derived cases (e.g., `tan(90°)` undefined, `cos(90°)` exact 0 or labeled approximation; domain errors structured; precision limits enforced); numerical stability & property tests pass; accuracy/precision documented with tolerances; UI exposes only verified capabilities; performance benchmarks within budgets.  
**Prerequisites:** P04 accepted; precision/engine decisions; dependency approvals for any high-precision library.

### P06 — Symbolic Algebra, Equations, and Verified Solution Traces
**Status:** NOT STARTED.  
**Scope:** Simplify/expand/factor, polynomial manipulation, equation/inequality solving (single/multiple/systems), derivatives, integrals, limits, series, supported differential equations; assumptions/domain tracking; step traces rule-linked where real; extraneous-root checks; `NO_SOLUTION` vs `INCONCLUSIVE` discipline; multi-method solver where legitimate; error localization for supported user steps.
**Acceptance criteria:** Solver completeness/state tests (no-solution, infinite, multiple, conditional, non-convergence, singular systems); differential verification against approved dev-time oracle with recorded versions; no fabricated steps/explanations; performance/resource budgets enforced with cancellation; UI labels exact/symbolic/approximate/conditional correctly; independent review.  
**Prerequisites:** P03/P05; symbolic engine build-vs-adopt decision (license, size, cancellation verified); trace schema approved.

### P07 — Graphing and Mathematical Visualization
**Status:** NOT STARTED.  
**Scope:** 2D Cartesian function graphing first (parametric/polar/implicit per priority), interactive pan/zoom, intersections/extrema under documented numerical conditions, sliders/what-if later phase; sampling budgets and cancellation; restricted Compose Canvas or approved rendering approach; export images; later 3D surfaces/vector fields/contours phase-gated.
**Acceptance criteria:** Sampling budget/cancellation tests; singularities/asymptotes handled without fabricating continuous lines across undefined gaps; frame-time/CPU/memory benchmarks on low-end target device within budget; high-contrast/reduced-motion/accessibility alternatives for graph data; numerical extrema/intersections verified with residual/tolerance labels; independent review.  
**Prerequisites:** P03/P05/P06 foundation; rendering stack ADR; device performance test capability.

### P08 — Physics, Units, Dimensions, and Scientific Constants
**Status:** NOT STARTED.  
**Scope:** Dimensioned quantities and dimensional validation ("Dimensional Guardian"), unit conversion, versioned constants dataset with source/uncertainty provenance (e.g., verified BIPM/NIST data at implementation time), mechanics/rotation/gravitation/fluids/thermodynamics/electromagnetism/waves/optics/acoustics/relativity/supported quantum/astrophysics calculators, Reverse Physics Solver, scientific dependency graph, uncertainty propagation foundations.
**Acceptance criteria:** Dimensional mismatch tests; conversion round-trips and rounding/uncertainty rules; constants source/version/license recorded; physics equation derivations and unit checks; scope limitations prominently documented; no certified-engineering/safety claims; safety-critical templates flagged; tests against independent calculations; resource budgets.  
**Prerequisites:** P03/P05 accepted; units/constants data license/provenance verified; physics domain specification approved.

### P09 — Engineering, Statistics, and Programmer Computation
**Status:** NOT STARTED.  
**Scope:** Electrical/electronic/mechanical/civil/communications/thermal/control-system support where validated; statistics (descriptive, distributions, regression/correlation, hypothesis tests, confidence intervals, Monte Carlo with seeds) and probability; programmer calculator (bases, bitwise, integer representations, IEEE 754 layout, Unicode utilities); linear algebra/matrices/vectors/eigen/optimization if not completed earlier (could split into sub-mission).
**Acceptance criteria:** Engineering templates have explicit assumptions, unit checks, and scope limitations (not certified approval); statistics results verified with hand/oracle cases and seeded reproducibility; programmer bit-level tests; singular matrix/ill-conditioning tests; accessibility/keyboard efficient data entry; performance/resource budgets; independent review.  
**Prerequisites:** P08 units/constants; linear algebra engine selection/verification; dependency approvals.

### P10 — Scientific Notebook and Differentiated Computation Capabilities
**Status:** NOT STARTED.  
**Scope:** Structured scientific notebook (expressions, results, graphs, variables, assumptions, notes), reproducible computation records with Calculation Passport, solution replay (version-aware), What-If Laboratory, adaptive precision controls, multi-representation outputs, versioned export/import (JSON/document schema validated), undo/redo/links; Scientific Dependency Graph UI; Error Localization (supported scope); Proof-Carrying Solutions only where an actual proof/trace mechanism exists.
**Acceptance criteria:** Notebook persistence/import/export round-trips with corrupt/malicious file rejection; replay reproduces or explicitly reports version divergence; passport completeness/accuracy audit; export formats documented; no fake proof/verification badges; resource limits for large notebooks; UI/accessibility/RTL verified; independent review.  
**Prerequisites:** P04–P09 accepted; notebook schema/versioning ADR; export/import threat-model update.

### P11 — Supported Recognition and Local Scientific Intelligence
**Status:** NOT STARTED — feasibility and licensing unresolved.  
**Scope:** Local-only camera/handwriting recognition for supported notation (e.g., basic printed expressions/handwriting math) with explicit supported-scope disclosure; local deterministic interpretation/guided explanations/word-problem support only where genuinely implemented and verified; offline scientific intelligence without paid AI/cloud APIs.
**Acceptance criteria:** No paid API/billing/cloud dependency; license/privacy review approved (including proprietary SDK trade-offs if any); recognition evaluated on representative dataset with measured accuracy/limitations disclosed; OCR output treated as untrusted input to bounded parser; camera permission only if approved and runtime-requested; fallback/error UX honest; device performance/battery benchmarks; independent security/privacy review.  
**Prerequisites:** P04/P05/P10; Director decision on recognition technology and permissions; feasibility spike evidence.

### P12 — Integrated Security, Mathematical, and Feature Qualification
**Status:** NOT STARTED.  
**Scope:** Cross-cutting independent verification: current MASVS/MASTG review (official versions fetched at that time), dependency/SBOM/CVE/license audit with approved tools, fuzz campaign, parser/resource/storage/import tests, zero-fake-feature end-to-end audit across all UI surfaces, math differential regression, documentation audit, threat-model update, Architecture Authority review.
**Acceptance criteria:** All release-blocking findings closed or explicitly Director-waived with documented rationale (security policy in RELEASE_GATES); evidence reports archived; no unresolved critical/high vulnerabilities without explicit exception; capability claims match registry.  
**Prerequisites:** Feature phases planned for release complete; test/tooling approvals.

### P13 — Performance, Accessibility, and Android Compatibility Qualification
**Status:** NOT STARTED.  
**Scope:** Performance profiling/benchmarks on low/mid/high device classes; startup, keypad latency, computation latency, graphing frame rate, memory/battery; accessibility qualification (TalkBack, Switch Access, keyboard, large fonts, contrast); Arabic/RTL/bidi math validation; tablet/foldable/portrait/landscape compatibility matrix.
**Acceptance criteria:** Measured budgets met or documented exceptions; a11y issues resolved to approved level; device matrix results recorded; no critical rendering/input defects; performance regression baselines stored.  
**Prerequisites:** P12 (or parallel evidence feeding it); test devices/emulators available.

### P14 — Signed Release Artifact Qualification
**Status:** NOT STARTED — signing keys and release artifacts deliberately not created in P00.  
**Scope:** Generate/install release signing key under Director control outside repo (or Play App Signing plan); release build config; R8/optimization verification; produce signed AAB; artifact hash/signature check; permission/manifest diff; privacy policy & Data Safety declaration drafted from actual behavior; Google Play policy/technical requirements verified from official sources at that time (target API, native library 16 KB page compatibility, testing requirements, etc. — time-sensitive); release candidate install smoke test.
**Acceptance criteria:** Signed AAB verified; all release gates G0–G11 satisfied; no debug flags/logging leaks; no secrets in repo; policies verified against current official Play documentation; independent sign-off; cost authorization for any Play fees recorded separately.  
**Prerequisites:** P12/P13 accepted; Director authorization for signing and any Play costs; developer account status.

### P15 — Google Play Testing and Production Eligibility
**Status:** NOT STARTED.  
**Scope:** Create Play app listing/declarations; complete required testing tracks (e.g., closed testing requirements applicable at that time for new personal developer accounts — verify current rules); pre-launch report review; policy/data-safety verification; respond to issues; confirm production eligibility.
**Acceptance criteria:** Required testing completed; pre-launch issues triaged; store listing/declarations accurate, no fake claims/screenshots of unimplemented features; production access eligible; Director approval to promote.  
**Prerequisites:** P14 signed artifact; Google Play account; registration/testing costs explicitly authorized (treated separately from infrastructure purchases).

### P16 — Controlled Production Release and Maintenance Governance
**Status:** NOT STARTED.  
**Scope:** Staged rollout; release notes truthful; rollback/hotfix process; ongoing correctness/security triage without paid services; continuity updates per milestone; periodic re-verification of Play requirements and dependency CVEs; feature roadmap reviews.
**Acceptance criteria:** Production release approved by Director; post-release health/metrics (privacy-respecting, no telemetry) reviewed; incident/maintenance process documented; roadmap/continuity current.  
**Prerequisites:** P15 complete; explicit Director production authorization.

---

## 3. Capability-to-Phase Map (Roadmap Only — No Claims)

| Vision capability area | Planned phases | Current status |
|---|---|---|
| Everyday arithmetic, percent, fractions, memory, history, undo/redo, variables | P03–P04 | Legacy prototype partial/broken; Android none |
| Scientific functions, high precision, angle modes, complex | P05 | Legacy partial/inaccurate; Android none |
| CAS, equations, inequalities, systems, polynomials, calculus, ODEs | P06 | None |
| Graphing 2D/3D, implicit/polar/parametric, sliders, export | P07 | None |
| Physics labs, units/dimensions, constants, uncertainty | P08 | None |
| Engineering labs, statistics/probability, programmer calculator, linear algebra | P08–P09 | None |
| Scientific notebook, Calculation Passport, replay, what-if, dependency graph | P10 | None |
| Recognition, local scientific intelligence, guided explanations | P11 | None (local-only feasibility pending) |
| Currency conversion | Deferred (post-P08, requires approved data source; never unverified "live") | None |
| Verification badges, multi-method solver, proof-carrying solutions | P03/P06/P10/P12 (only where real) | None |

---

## 4. Cross-Phase Non-Negotiables

1. No phase may introduce a paid service/SDK/trial/billing profile without prior Director authorization.
2. No phase may display unimplemented controls, fake verification, or unsupported shortcut claims; remove/mark instead.
3. No phase may ship without updating continuity, evidence log, and feature registry.
4. No phase may bypass license/dependency verification; no phase may commit secrets/signing keys.
5. No phase may reintroduce `eval`/dynamic code execution or DOM/HTML injection surfaces.
6. Each phase's scope is a ceiling, not a quota: if correctness work requires narrowing scope, narrow it rather than shipping superficial features.

---

## 5. Immediate Next Step

Execute only after Director acceptance of P00: **P01 — Git Baseline and Repository Establishment** (see continuity `CURRENT RESUME HERE`). No subsequent phase is authorized by this roadmap alone.
