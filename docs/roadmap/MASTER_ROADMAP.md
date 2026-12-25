# MASTER ROADMAP — SUPERPOWER CALCULATOR

**Document ID:** ROADMAP-001  
**Mission of origin:** CAL-SOVEREIGN-FOUNDATION-01  
**Consolidated under:** CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** Proposed long-term roadmap. P02 bounded internal foundation acceptance followed the Mission 05 USB smoke. P03 exact subset has bounded independent source acceptance; the first native P04 slice has bounded source acceptance after 07B-FINAL. Release NO-GO.

This roadmap maps the Director's product vision to bounded, evidence-gated phases. Feature names here are **not implementation claims**. Every roadmap capability is tracked as `PLANNED`/`UNSUPPORTED` in `docs/features/FEATURE_REGISTRY.md` until a later mission completes acceptance criteria and independent review.

---

## 1. How to Read This Roadmap

- **Phase IDs:** P00–P16 as directed.
- **Status values:** `DONE (PENDING ACCEPTANCE)`, `DONE IN MISSION (PENDING INDEPENDENT INSPECTION/ACCEPTANCE)`, `NOT STARTED`, `REVISION PROPOSED`, `DEFERRED`.
- **Exit rule:** a phase closes only when its acceptance criteria are evidenced, documentation + continuity are updated, and Director/Architecture Authority accepts the phase. No phase may silently absorb scope from a later phase.
- **Financial rule:** `docs/governance/ZERO_COST_POLICY.md` is binding. Any phase step needing a paid service, trial, billing profile, or non-free SDK requires prior explicit Director authorization. No paid AI/math/OCR APIs, model downloads, paid hosting, billing activation, or GitHub paid security/CI products. Google Play registration fees are external obligations requiring separate explicit approval and are not authorized in P00/P01; closed testing is not assumed to necessarily require a fee.
- **Quality/governance rule:** each phase inherits `docs/quality/VERIFICATION_STANDARD.md`, `docs/quality/PHYSICAL_DEVICE_TESTING_POLICY.md`, `docs/mathematics/MATHEMATICAL_CORRECTNESS_STANDARD.md`, `docs/governance/ENGINEERING_CONSTITUTION.md`, `ANTI_VIBE_CODING_POLICY.md`, `HUMAN_GRADE_ENGINEERING_STANDARD.md`, `CLEAN_CODE_STANDARD.md`, `ARCHITECTURE_INTEGRITY_POLICY.md`, `TECHNICAL_DEBT_POLICY.md`, `ZERO_FAKE_FEATURES_POLICY.md`, `CI_RESOURCE_GOVERNANCE.md`, and `STORAGE_AND_TOOLCHAIN_POLICY.md`.

---

## 2. Phase Plan

### P00 — Foundation Discovery and Governance
**Status:** DONE in Mission 01 — provisionally accepted architecturally; independent repository inspection by GPT-6.2 remains pending (foundation acceptance is not product acceptance).  
**Scope executed:** Read-only baseline verification; source audit; feature truth registry; target architecture; ADRs; threat model; security baseline; mathematical correctness standard; engine contract; dependency/license register; verification standard; engineering constitution; roadmap; release gates; audit; canonical continuity; final report.  
**Acceptance criteria:** All 15 required docs exist with substantive project-specific content; four original files preserved with identical SHA-256; no dependency installed; no cloud resource created; no Git init/commit/push; blocker list and Director decisions documented; continuity ends with `CURRENT RESUME HERE`.  
**Evidence:** `docs/reports/CAL-SOVEREIGN-FOUNDATION-01-REPORT.md`, `docs/audits/INITIAL_BASELINE_AUDIT.md`.

### P01 — Git Baseline and Repository Establishment
**Status:** DONE IN MISSION 02 (CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02) — pending independent repository inspection and Director acceptance.  
**Scope executed:** Initialized project-local Git on `main`; preserved original files byte-identically (`.gitattributes -text`) and verified committed blob SHA-256; committed preserved legacy + P00 foundation baseline; established root `AGENTS.md`, `README.md`, `.gitignore`, `.gitattributes`; authored binding governance policies and Tutor/adaptive architectures; updated existing foundation docs and feature/roadmap/release/verification registers; created one private GitHub repository `SuperPower-Calculator` under verified Director account; pushed `main` non-force with sanitized remote; disabled and verified repository-level Actions where permitted; no workflows or Actions runs; recorded evidence/continuity/report.  
**Acceptance criteria:** Clean worktree; baseline and distinct governance commit history; legacy bytes/SHA-256 unchanged; private remote reachable and local/remote `main` verified; no secrets/workflows/CI runs; `.gitignore`/`.gitattributes` verified; continuity updated with exact known commit identities and current resume; C:/D: disk before/after measured; no installs/emulators/paid services.  
**Evidence:** `docs/reports/CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02-REPORT.md`, `docs/continuity/CALCULATOR_CONTINUE_CHAT.md`.

### P02 — Verified Android Toolchain and Application Foundation
**Status:** Bounded internal foundation acceptance after Mission 05 USB smoke on API 29. The pre-P04 audit passed both app JVM variants. Release/security supply-chain gates and Director ratification remain open.
**Scope executed (Mission 03 + GPT-6.2 review + Mission 04 closure):** Minimal `:app` Compose foundation (`com.superpowercalculator.app`, provisional ADR-0018) on cached Gradle 8.9 / AGP 8.7.3 / Kotlin 2.1.0 / Compose BOM 2024.12.01 (`compileSdk 35`, `targetSdk 35`, `minSdk 24` — internal-only baseline); fresh clean offline build (`60/60` tasks), 23/23 JVM contract tests, lint 0 errors / 2 documented warnings (`OldTargetApi`, `MissingApplicationIcon`); 9-domain backup XMLs compiled and verified in `app-debug.apk`; merged debug/release and packaged APK manifest allowlist verified; explicit `apksigner` v2 debug verification PASS; 598/598 artifacts verified against local pins and upstream checks (including PGP `VALIDSIG` on all 8 Kotlin 1.9.20 artifacts, 81/81 runtime Apache-2.0 POMs, 0 runtime/test OSV advisories, 16 build-tool-only advisories); read-only API 36 cache inventory confirmed no complete API 36 stack (`AGP >= 8.9.1`) cached offline; legacy files preserved byte-identical; repository Actions verified disabled (0 workflows, 0 runs).  
**Evidence:** `docs/reports/CAL-SOVEREIGN-ANDROID-FOUNDATION-03-REPORT.md`, `docs/reports/CAL-SOVEREIGN-ANDROID-FOUNDATION-CLOSURE-04-REPORT.md`, `docs/continuity/CALCULATOR_CONTINUE_CHAT.md`, `gradle/verification-metadata.xml`, `app/gradle.lockfile`.

### P03 — Mathematical Kernel and Expression Execution Contracts
**Status:** Exact-arithmetic subset ACCEPTED by Architecture Authority at bounded source/host-JVM scope. Director phase launch and Android runtime qualification remain separate. [Pre-P04 audit](../reports/CAL-SOVEREIGN-PRE-P04-FINAL-AUDIT-REPORT.md).
**Deferred out of P03, with target phase:** Arabic-Indic digit input (P04); named constants, functions and angle modes (P05); an approximate-value entry point and numeric engine (P05); scientific notation (P05); implicit multiplication (P05); an n-ary syntax tree, only if symbolic work shows it is useful (P06). The scope line below is the original plan and includes some of these.  
**Scope:** Create pure Kotlin/JVM modules (`:math:contracts`, `:math:parser`, initial exact/rational engine and minimal numeric engine as justified). Implement `ENGINE_CONTRACT`: typed values, diagnostics, budgets, cancellation token, result states, provenance/verification record, bounded lexer/parser/AST with source spans, initial grammar (numbers, operators, parentheses, unary minus, constants, selected functions), angle-mode enum, exact integer/rational arithmetic, structured unsupported/inconclusive/resource outcomes. Implement contract tests, parser fuzz/limit tests, exactness tests, and regression suite for all P00 audit logic cases (T1–T34 translate to kernel/state-machine tests where applicable). No UI required.
**Acceptance criteria:** Contract tests pass across engines; baseline math cases meet `ENGINE_CONTRACT` §5.1 semantics (e.g., `1000×1000+1` exact `1,000,001`; `2÷3×3` exact `2`; `1÷0` → `UNDEFINED`; deep input returns `RESOURCE_LIMIT`, not stack overflow; cancellation works within budget); parser has no eval/dynamic code; verification report records commands/output and limitations; dependency additions verified and registered; Architecture Authority review.  
**Prerequisites:** P02 build/test infrastructure; numeric engine choice/licensing decision (BigInteger/BigDecimal vs approved library).

### P04 — Everyday Calculator and Accessible Design-System Foundation
**Status:** `PARTIAL` (full phase) — implemented P04 source/host-JVM/lint engineering baseline ACCEPTED FOR SEQUENCING ONLY after integrated IC-01–08, SR-01–09 and independently reconciled Batch 10 (1,484/1,484 cases, 89 fresh XML, zero Kotlin warnings/errors, both lint PASS with historical OldTargetApi only). Physical-device/accessibility/performance and other preserved residuals remain NOT RUN/open under the 2026-12-20 scheduling decision; P13 and P14 mandatory. [Final acceptance](../reports/CAL-P04-B10-INDEPENDENT-EVIDENCE-ACCEPTANCE.md).
**Scope:** Compose design system (`:core:designsystem`) with tokens, light/dark (AMOLED optional), typography, responsive compact/medium/expanded layouts, restrained motion respecting system settings; UDF/MVI presentation for everyday calculator + initial scientific keypad backed by P03 kernel; immutable UI state; structured error/assumption display; editable history with undo/redo, variables, memory, multiple result representations (exact fraction/decimal where justified); local validated persistence; keyboard parity; TalkBack semantics; English + Arabic/RTL foundation; no fake shortcuts/buttons.
**Acceptance criteria:** Everyday operations & chaining pass automated UI + kernel tests; display formatting never mutates values; history typed persistence survives valid/corrupt storage tests; accessibility checks (semantics, TalkBack script, focus order, minimum touch targets, large font) pass on **physical device(s)**; keyboard map tested 1:1 with visible actions; Arabic RTL smoke verified; performance targets (keypress→display latency) measured; independent review sign-off. No emulator/AVD execution or system-image downloads.  
**Prerequisites:** P03 accepted; branding/trademark working-title decision (ADR-0015); design tokens approved.

### P05 — Advanced Scientific Calculation
**Status:** ARCHITECTURE ACCEPTED — [amendment 0.2.0](../mathematics/P05-SCIENTIFIC-NUMERICAL-ARCHITECTURE-B1-AMENDMENT.md) and [R-01–R-07](../mathematics/P05-B1-RATIFICATION-CLARIFICATIONS.md) ratified. [B1 source-only authority](../reports/CAL-P05-B1-ARCHITECTURE-RATIFICATION-AND-SOURCE-AUTHORIZATION.md). B1 INTEGRATED SOURCE CANDIDATE; math:engine-numeric registered in [increment 07](../reports/CAL-P05-B1-SOVEREIGN-NUMERICAL-KERNEL-01-INCREMENT-07.md), first independent review PARTIALLY ACCEPTED (A01–A04 blocking), corrected by CP-1–CP-5. The [re-review of CP-1–CP-5](../reports/CAL-P05-B1-SOURCE-CORRECTION-01-INDEPENDENT-REVIEW.md) is again PARTIALLY ACCEPTED at source scope; [five further packages](../reports/CAL-P05-B1-SOVEREIGN-AUTONOMOUS-CLOSURE-02.md) correct its findings and await acceptance by a non-author. Neon review 07 accepted seven DG packages within scope and identified the observer blocker. [PG-08 author closure](../reports/CAL-P05-B1-SOVEREIGN-PRODUCTION-GUARD-CLOSURE-08.md) corrects the observer and prepares the inactive production adapter with passing host evidence. Non-author review, Director trust provisioning, risk disposition and stage orders remain prerequisites. The [qualification protocol](../quality/P05-B1-LOCAL-QUALIFICATION-PROTOCOL.md) retains the staged route and predictions. The 225 project JUnit methods, seventh lockfile, compilation, lint, actual observer, compiled references and device qualification remain NOT RUN or separately gated. R-06 remains open. The app does not use B1. Production remains NO-GO.

**Scope:** Complete scientific functions with explicit domains/branches: trig + inverse/hyperbolic, DEG/RAD/GRAD control & provenance, logs/exponentials/roots, powers, high-precision settings, exact/symbolic special-angle handling where specified, complex numbers, constants with provenance, domain validation and approximation labeling, precision/rounding UI, scientific error diagnostics.
**Acceptance criteria:** Feature-by-feature correctness evidence against independent oracles/hand-derived cases (e.g., `tan(90°)` undefined, `cos(90°)` exact 0 or labeled approximation; domain errors structured; precision limits enforced); numerical stability & property tests pass; accuracy/precision documented with tolerances; UI exposes only verified capabilities; performance benchmarks within budgets.  
**Prerequisites:** P04 accepted; precision/engine decisions; dependency approvals for any high-precision library.

### P06 — Symbolic Algebra, Equations, and Verified Solution Traces
**Status:** NOT STARTED.  
**Scope:** Simplify/expand/factor, polynomial manipulation, equation/inequality solving (single/multiple/systems), derivatives, integrals, limits, series, supported differential equations; assumptions/domain tracking; step traces rule-linked where real; extraneous-root checks; `NO_SOLUTION` vs `INCONCLUSIVE` discipline; multi-method solver where legitimate; error localization for supported user steps. Establish the structured derivation trace contract (`ENGINE_CONTRACT.md` §7.1): every transformation identifies input, output, rule/version, conditions, assumptions, verification status/method, and limitations; derivative/strategy traces are captured during real solving; multiple methods only where genuinely implemented and verified.
**Acceptance criteria:** Solver completeness/state tests (no-solution, infinite, multiple, conditional, non-convergence, singular systems); differential verification against approved dev-time oracle with recorded versions; derivation trace tests prove each step maps to real transformation rules and that unsupported depth returns honest limitations; no numeric residual labeled formal proof; no fabricated steps/explanations or alternative methods; performance/resource budgets enforced with cancellation; UI labels exact/symbolic/approximate/conditional correctly; independent review.  
**Prerequisites:** P03/P05; symbolic engine build-vs-adopt decision (license, size, cancellation verified); derivation trace schema approved.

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

### P10 — Scientific Notebook, Intelligent Tutor, and Adaptive Learning Experience
**Status:** NOT STARTED.  
**Scope:** Structured scientific notebook (expressions, results, graphs, variables, assumptions, notes), reproducible computation records with Calculation Passport, version-aware solution replay, What-If Laboratory, adaptive precision controls, multi-representation outputs, versioned validated export/import, undo/redo/links; Scientific Dependency Graph UI; Error Localization within supported scope; Proof-Carrying Solutions only where a real proof/trace mechanism exists. **Intelligent Tutor as a first-class pillar** (`INTELLIGENT_TUTOR_ARCHITECTURE.md`): Quick Answer, Step-by-Step, Deep Explanation, Interactive Teacher, Hint Mode, Check My Solution, Multiple Methods, Visual Learning, Practice Mode, Exam Practice Mode; large expandable/full-screen solution area, scrollable timeline, structured notation, expandable rule-linked steps with reasons/rule references/assumptions/conditions/verification, alternative verified methods, relevant verified graphs, student-entered steps, local practice/exam generation with validated parameters and independently verified answer keys, English/Arabic explanations with bidi/RTL parity. **Adaptive presentation** (`ADAPTIVE_EXPERIENCE_ARCHITECTURE.md`): three independent dimensions — user profile (Everyday, Student, Teacher, University, Engineer, Scientist, Programmer, Custom), academic level (Elementary, Preparatory/Middle, Secondary, Undergraduate, Postgraduate, Advanced, Custom), explanation preference L0–L6. Planned Teacher Mode (concise solution presentations, worksheets/answer keys, difficulty/multiple versions, step visibility, common mistakes, supported grading, classroom presentation, PDF export, local question bank, custom formula library, interactive demos, exam-preparation tools) and Student Mode (detailed steps/reasons/prerequisite concepts, hints, student participation, mistake detection, supported checking, local progress, practice, visual/physics explanations, notebook support, local summaries, optional local TTS only if offline verified). All capabilities are local-only, deterministic, and rendered only when implemented/verified; local profile/progress storage validated, no accounts/trackers/telemetry/external AI APIs/LLM/model downloads.
**Acceptance criteria:** Notebook persistence/import/export round-trips with corrupt/malicious file rejection; replay reproduces or explicitly reports version divergence; passport completeness/accuracy audit; derivation steps map to actual engine rules with mandatory fields and honest limitations; same input/context yields identical results and essential conditions across all user profiles, academic levels, and L0–L6; concise modes never hide assumptions/uncertainty/safety conditions; hints/check-my-solution negative cases truthful; practice/exam answer keys independently verified and scopes explicit; English/Arabic RTL/bidi parity; local-only progress/privacy and child/student audience/Play requirements reviewed before release; no fake proof/verification/AI badges; UI/accessibility/physical-device tests; resource limits for notebooks/practice/generation; independent review.  
**Prerequisites:** P04–P09 accepted; notebook/trace/learning-progress schema and versioning ADRs; export/import and local-storage threat-model updates; P06 derivation trace foundations; child/student privacy review planned before any student-facing release.

### P11 — Supported Recognition and Local Deterministic Scientific Intelligence
**Status:** NOT STARTED — feasibility and licensing unresolved.  
**Scope:** Local-only camera/handwriting recognition for supported notation (e.g., basic printed expressions/handwriting math) with explicit supported-scope disclosure; deterministic local scientific intelligence: rule-backed problem interpretation, guided explanations, supported word-problem guidance, hint/practice adaptation, and exercise-difficulty selection only where genuinely implemented and verified within bounded local rules (`INTELLIGENT_TUTOR_ARCHITECTURE.md`). No DeepSeek/Nemotron/LLM weights or model downloads, no paid AI/OCR/math APIs, no external AI services, no unrestricted conversational capability claims.
**Acceptance criteria:** No paid API/billing/cloud dependency or bundled/downloaded model; license/privacy review approved (including proprietary SDK trade-offs if any); recognition evaluated on representative dataset with measured accuracy/limitations disclosed; OCR output treated as untrusted input to bounded parser; camera permission only if approved and runtime-requested; deterministic intelligence/practice adaptation backed by explicit rule records and independently verified results/answer keys with supported-scope limitations; child/student privacy review; physical-device performance/battery benchmarks; independent security/privacy review.  
**Prerequisites:** P04/P05/P10; Director decision on recognition technology and permissions; feasibility spike evidence; zero-cost/storage compliance.

### P12 — Integrated Security, Mathematical, and Feature Qualification
**Status:** NOT STARTED.  
**Scope:** Cross-cutting independent verification: current MASVS/MASTG review (official versions fetched at that time), dependency/SBOM/CVE/license audit with approved tools, fuzz campaign, parser/resource/storage/import tests, zero-fake-feature end-to-end audit across all UI surfaces, math differential regression, documentation audit, threat-model update, Architecture Authority review.
**Acceptance criteria:** All release-blocking findings closed or explicitly Director-waived with documented rationale (security policy in RELEASE_GATES); evidence reports archived; no unresolved critical/high vulnerabilities without explicit exception; capability claims match registry.  
**Prerequisites:** Feature phases planned for release complete; test/tooling approvals.

### P13 — Performance, Accessibility, and Android Compatibility Qualification
**Status:** NOT STARTED.  
**Scope:** Performance profiling/benchmarks on low/mid/high device classes; startup, keypad latency, computation latency, graphing frame rate, memory/battery; accessibility qualification (TalkBack, Switch Access, keyboard, large fonts, contrast); Arabic/RTL/bidi math validation; tablet/foldable/portrait/landscape compatibility matrix.
**Acceptance criteria:** Measured budgets met or documented exceptions; a11y issues resolved to approved level; physical-device matrix results recorded with actual device identities/API levels and untested classes disclosed; no critical rendering/input defects; performance regression baselines stored. Emulators/AVDs/system images are not used.  
**Prerequisites:** P12 (or parallel evidence feeding it); authorized physical Android test devices available over USB/ADB.

### P14 — Signed Release Artifact Qualification
**Status:** NOT STARTED — signing keys and release artifacts deliberately not created in P00.  
**Scope:** Generate/install release signing key under Director control outside repo (or Play App Signing plan); release build config; R8/optimization verification; produce signed AAB; artifact hash/signature check; permission/manifest diff; privacy policy & Data Safety declaration drafted from actual behavior; Google Play policy/technical requirements verified from official sources at that time (target API, native library 16 KB page compatibility, testing requirements, etc. — time-sensitive); release candidate install/smoke test on physical device.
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
| CAS, equations, inequalities, systems, polynomials, calculus, ODEs, structured derivation traces | P06 | None |
| Intelligent Tutor, solution timeline, explanation workspace, Teacher/Student modes, practice/exam practice | P06/P10–P11 | None — planned only (F-126–F-140) |
| Adaptive profiles (user profile, academic level, explanation preference L0–L6), local learning progress | P10–P11 | None — planned only; local-only, no accounts/trackers/external AI |
| Graphing 2D/3D, implicit/polar/parametric, sliders, export | P07 | None |
| Physics labs, units/dimensions, constants, uncertainty | P08 | None |
| Engineering labs, statistics/probability, programmer calculator, linear algebra | P08–P09 | None |
| Scientific notebook, Calculation Passport, replay, what-if, dependency graph | P10 | None |
| Recognition, local deterministic scientific intelligence, guided explanations | P11 | None (local-only feasibility pending; no LLM/model downloads/paid AI APIs) |
| Currency conversion | Deferred (post-P08, requires approved data source; never unverified "live") | None |
| Verification badges, multi-method solver, proof-carrying solutions | P03/P06/P10/P12 (only where real) | None |

---

## 4. Cross-Phase Non-Negotiables

1. No phase may introduce a paid service/SDK/trial/billing profile, paid AI/OCR/math API, model download, or paid GitHub feature without prior explicit Director authorization; core computation stays local/offline (`ZERO_COST_POLICY.md`).
2. No phase may display unimplemented controls, fake verification, fake educational/AI output, or unsupported shortcut claims; remove/mark instead (`ZERO_FAKE_FEATURES_POLICY.md`). Same input/context must give consistent math across all profiles/levels without hiding essential conditions.
3. No phase may ship without updating continuity, evidence log, and feature registry; no fabricated evidence or `NOT RUN` promoted to `PASS`.
4. No phase may bypass license/dependency verification; no phase may commit secrets/signing keys; no workflow/CI may be added without explicit approval and `CI_RESOURCE_GOVERNANCE.md` compliance.
5. No phase may reintroduce `eval`/dynamic code execution, DOM/HTML injection surfaces, bundled/downloaded LLM models, external AI APIs, accounts/trackers/telemetry for learning, or unvalidated storage.
6. No phase may install/run emulators, create AVDs, download system images, duplicate toolchains/SDKs/JDKs/Studio, modify shared caches, or place large artifacts on C:; Android runtime verification uses authorized physical devices over USB/ADB (`STORAGE_AND_TOOLCHAIN_POLICY.md`, `PHYSICAL_DEVICE_TESTING_POLICY.md`).
7. Each phase's scope is a ceiling, not a quota: if correctness/security work requires narrowing scope, narrow it rather than shipping superficial features. Any shortcut/debt must be recorded per `TECHNICAL_DEBT_POLICY.md`.

---

## 5. Immediate Next Step

P04 direct engineering remains on private `engineering/p04-direct-batch-01`, main unchanged. Batch 07 closed in reported and locally reconciled host-JVM/lint scope (1082 PASS, W01–W03/F01 closed); Muse publication `feb62fa73b383e5462dbe9637f454c0147b11c2d` independently ACCEPTED by DeepSeek under prospective D-46, historical failure and missing renewal record retained. [Closure report](../reports/CAL-P04-B07-D46-FINAL-CLOSURE-REPORT.md). 06D exact memory and variables (`ee6307b0...`), sovereign brand identity and bounded native startup intro (`25ed42b1...`), and the six-finding defect closure following Claude Sonnet 5.6's integrated review & GPT-6.2 adjudication (`122584eab1b4f9aac56a364845227947ce2ccdb4` / `59a2357f97b7aef61aa6947a53d511e5a454e5eb`) are implemented in source (`NOT RUN`, [defect closure report](../reports/CAL-P04-INTEGRATED-DEFECT-CLOSURE-01-REPORT.md)). Subsequent final source `148322a0138007501df53c7fc3244970615f5eee` independently accepted by Claude Sonnet 5.6 for FC-01..FC-04, with prior accepted corrections preserved. Batch 08 executed once under D-45/B08 and failed at Debug lint (`RestrictedApi`). 808 math and design-system occurrences passed across 42 fresh reports; both app test variants and final Release lint were **NOT RUN**. D-45/B08 consumed. [Qualification report](../reports/CAL-P04-DIRECT-BATCH-08-LOCAL-QUALIFICATION.md). Gemini Neon independently reconciled Batch 08 evidence (**ACCEPTED**), and Gemini Hydrogen subsequently implemented the Director-authorized bounded source correction at `6902b911b1cc0e1e1a2d8d272f11aa97eb24612e` / `beacaecb551ab97920e66167352bfb8779cb3d4a` ([bounded lint-correction report](../reports/CAL-P04-B08-FOCUSED-LINT-CORRECTION-01-REPORT.md)). Claude Sonnet 5.6 found no production, resource, or lifecycle defect in `6902b911...` and confirmed test-only blocker `B08C-F01`; Gemini Helium applied the minimal one-method scoping fix at `7dcece61712f335d47f39f00ebef72380d0e8ad2` / `0e6accd4485377192cf73de3fd52d3190e10bde8` (`1,296` expected occurrences / `78` XML, `NOT RUN`, awaiting GPT-6.2 final delta verification and a separate single-use qualification authorization; [final test-closure report](../reports/CAL-P04-B08C-F01-FINAL-TEST-CLOSURE-REPORT.md)). Separately, editable history, durable bound schema and Arabic-Indic gated. Device NOT RUN; P13 integrated physical qualification, P14 smoke mandatory. P04 PARTIAL; P05–P16 preserved; release NO-GO.

### Director scheduling decision — 2026-12-20

Physical-device qualification is deferred to integrated P13 qualification (and the P14 signed-candidate smoke remains mandatory). The 07C order is retained but not launched. Source/host-JVM engineering may continue under separate phase/slice authorization, with physical-only criteria carried explicitly as NOT RUN, not accepted. For sequencing purposes only this permits dependent source work where non-device prerequisites are met and no unresolved physical-dependent safety/correctness blocker prevents it. Full phase/release acceptance still requires actual applicable device evidence. No emulator substitute, new build authorization or product-scope change is implied. Refresh the complete device matrix and bind it to the actual final candidate, not the historical 07B APK.

## Batch 09 final source acceptance and prospective D-45 renewal — 2026-12-24 Cairo

GPT-6.2 verified exact B08C-F01 test-only delta at `7dcece61712f335d47f39f00ebef72380d0e8ad2`; SOURCE ACCEPTED. Director assigned Helium and prospectively renewed D-45/B09 for one guarded offline invocation, unused. 1296 expected / 78 XML, NOT RUN. `--continue` permitted only with verified unchanged guard semantics and exact nine tasks; no retry or source edits. P04 PARTIAL; release NO-GO. [Binding record](../reports/CAL-P04-B09-SOURCE-ACCEPTANCE-D45-RENEWAL.md).

## Batch 09 local qualification — 2026-12-24 Cairo

Batch 09 executed once (`D-45/B09` **`CONSUMED`**) at `8e8df90c8690c88869606a480324e63d49f5d390` (`exit 0`, `1,296/1,296` PASS across `78` fresh XML, `1,082/1,082` B07 + `278` app recovered + `808/808` B08 preserved, Debug & Release lint `0` errors / `0` fatals with only historical `OldTargetApi`). Strict disposition **`FAIL` (zero-compiler-warning gate only)** on `4` test-only `KeyEvent.ACTION_MULTIPLE` deprecation warnings (`BrandingResourceContractTest.kt:769,835` × 2 variants). Awaiting independent evidence reconciliation (`110` rows, manifest `60e24da5...`) and GPT-6.2/Director disposition. P04 `PARTIAL`; release `NO-GO`; P13/P14 and proposed Opus/Neon mission remain separate/unauthorized. [Qualification report](../reports/CAL-P04-DIRECT-BATCH-09-LOCAL-QUALIFICATION.md).

## Batch 09 independent evidence adjudication — 2026-12-24 Cairo

Neon independently reconciled 110/110 manifest rows, 1296/1296 host-JVM PASS across 78 fresh XML, exact B07/B08 multisets, both final lint PASS (historical OldTargetApi only), 598 pins, six locks. GPT-6.2 accepts scoped evidence; historical B09 FAIL — ZERO COMPILER WARNING GATE ONLY remains, D-45/B09 CONSUMED. One nonmaterial PS5.1 capture procedural deviation and attestation limits recorded. Named test-only constant for legacy action value 2 to be integrated into future authorized P04 source package, no standalone rerun; future exact harness variant explicitly approved and new D-45 required. [Adjudication](../reports/CAL-P04-B09-INDEPENDENT-EVIDENCE-ACCEPTANCE.md). P04 PARTIAL; release NO-GO.

## Integrated P04 closure, source candidate — 2026-12-24 Cairo

`CAL-P04-SOVEREIGN-INTEGRATED-CLOSURE-01` implemented IC-01 to IC-08 at source `9e59744dd2a0e16db32c7fc8ee47063094304653` / `ccb53146329146a76e29d4b29769414db278781e`: editable history, durable exact values with a confirmed schema-1 upgrade, Arabic-Indic digits, the warning fix and 83 new test methods. Nothing was compiled or run. The expected next count is 1,437 runner cases in 89 XML reports.

Open before P04 can close: independent review of this delta, a separately approved local qualification, and the device and accessibility work carried to P13 and P14. P04 stays `PARTIAL`, release stays NO-GO, and P05 is not started. [Report](../reports/CAL-P04-SOVEREIGN-INTEGRATED-CLOSURE-01-REPORT.md).

## R1 independent source acceptance and Batch 10 prospective qualification — 2026-12-24 Cairo

Neon accepted SR-01–09 with explicit nonblocking residuals; GPT-6.2 ratified. Frozen R1 f6e7b45a5305db46c026e94aa950516b3d290cd7 / 33d1a8b4a11b7cc98cf2c2ea7811c02bef8cee32. 1484 expected occurrences/89 XML (89/128/611/4/4/324/324), 1296 historical preserved, NOT RUN. Director assigned Helium and approved one-use D-45/B10 AUTHORIZED/UNUSED. Exact B09 PS5.1 capture prospectively approved, B10 identity/evidence rebinding only; nine guarded offline tasks, strict zero Kotlin warnings/errors, both final lint variants. [Renewal](../reports/CAL-P04-B10-SOURCE-ACCEPTANCE-D45-RENEWAL.md). B09 historical strict FAIL retained; P04 PARTIAL, release NO-GO, physical P13/P14 mandatory. No P05.

## Batch 10 local qualification — 2026-12-24 Cairo

Batch 10 executed once (`D-45/B10` **`CONSUMED`**) at `42000402e0b4109bf2c0f151a94e1407731deeb3`: **`TECHNICAL PASS`** (`exit 0`, `1,484/1,484` host-JVM PASS across `89/89` fresh XML, `0` Kotlin compiler warnings/errors, both fresh final lint variants `0` errors / `0` fatals with only historical `OldTargetApi=1` each, `121`-row manifest `299341ca7c12b84e26f0ac3df704d1a3f1a25ad876945b350518d59323970d16`). Independent evidence reconciliation `PENDING`; historical B09 strict `FAIL` retained; P04 `PARTIAL`; release `NO-GO`; physical `P13`/`P14` and R1 residuals remain open; `P05` not started. [Qualification report](../reports/CAL-P04-DIRECT-BATCH-10-LOCAL-QUALIFICATION.md).

## Batch 10 final independent acceptance — 2026-12-24 Cairo

Neon independently reconciled all ER-01–12; GPT-6.2 accepts Batch 10 technical PASS at frozen R1 f6e7b45a5305db46c026e94aa950516b3d290cd7 / 33d1a8b4a11b7cc98cf2c2ea7811c02bef8cee32, tested launch 42000402e0b4109bf2c0f151a94e1407731deeb3. 1484/1484 tests, 89/89 fresh XML, zero compiler warnings/errors/failures/skips, both lint variants zero errors/fatals with historical OldTargetApi only; 121 current and 495 historical evidence rows, 598 pins, six locks, 42 protected paths. D-45/B10 consumed; prior failures preserved. [Independent acceptance and bounded disposition](../reports/CAL-P04-B10-INDEPENDENT-EVIDENCE-ACCEPTANCE.md). P04 implemented source/host-JVM/lint baseline accepted for sequencing only under existing physical deferral; full P04 PARTIAL, release NO-GO, P13/P14 and residuals mandatory. P05 not started/not authorized, precision/engine decisions and separate Director scope required. No additional Gradle or source review justified absent concrete new evidence.
