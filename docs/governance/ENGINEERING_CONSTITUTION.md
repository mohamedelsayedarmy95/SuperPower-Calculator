# ENGINEERING CONSTITUTION — SUPERPOWER CALCULATOR (Sovereign Engineering Directorate)

**Document ID:** ENG-CONST-001  
**Mission of origin:** CAL-SOVEREIGN-FOUNDATION-01  
**Consolidated under:** CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** BINDING GOVERNANCE — effective for all subsequent missions; P01 text consolidates Director-approved direction without rewriting P00 audit history
**Product working identity:** SUPERPOWER CALCULATOR — “Calculate. Understand. Learn. Teach. Discover.” (“Calcura” identifies the unqualified legacy prototype only; no trademark or uniqueness claim is made.)
**Authority:** Project Director (product and final decision authority); GPT-6.2 (Architecture Authority and independent reviewer)  
**Primary implementation agent at adoption:** DeepSeek (OpenCode)

This constitution is binding on every human or AI contributor to the project in workspace `D:\Job\calculator`. It exists because a scientific computing product is trusted for correctness, privacy, and safety; that trust cannot be sustained by good intentions or impressive demos.

---

## 1. Why These Rules Exist

The baseline audit (see `docs/audits/INITIAL_BASELINE_AUDIT.md`) found that the existing web prototype displays a "Precision Engine" label while containing arithmetic state defects that return `2` for `1000 × 1000 + 1`, silent placeholder behavior (a missing service worker), and keyboard shortcuts that are advertised but non-functional. These are not merely bugs. They are failures of truthfulness: the product claims things it does not do.

The core constitutional principle is therefore:

> **Truthfulness is a correctness property.** A mathematical tool must never display, imply, log, or market a capability, precision, verification, or security property that it does not actually possess.

---

## 2. The 28 Mandatory Rules

### A. Preservation and Workspace Integrity

1. **Preserve existing source and verified functionality.** Do not delete, rewrite, or reformat existing user-owned files without explicit Director authorization and a preservation checkpoint. Baseline hashes live in the continuity document.
2. **Maintain one canonical project workspace.** `D:\Job\calculator` is the only approved workspace. No forks, copies, or parallel development trees without Director approval.
3. **Maintain one canonical continuity document.** `docs/continuity/CALCULATOR_CONTINUE_CHAT.md` is the sole handoff record. `CURRENT RESUME HERE` must remain its final section.
4. **All blockers must be reported explicitly.** Unknowns are recorded as `NOT RUN`, `PENDING VERIFICATION`, or `BLOCKED`, never papered over.
5. **Existing data and source must be preserved.** Derived artifacts, migrations, or cleanups must retain an auditable origin. No destructive Git operations (no `reset --hard`, `clean -fd`, force push, history rewrite).
6. **Hidden modifications are prohibited.** Every change to workspace files must be reported with path and purpose.

### B. Feature and Evidence Integrity

7. **No fake features.** No button, menu item, shortcut, badge, or claim may exist in a user-facing surface unless it performs the represented function, or is explicitly and visibly labeled as unavailable/planned.
8. **No fabricated evidence.** Test results, coverage, benchmarks, license conclusions, review outcomes, and tool outputs must come from actual execution or authoritative inspection. Never convert `NOT RUN` into `PASS`.
9. **Tests must reflect actual behavior.** A test asserting an implementation's own output is not correctness evidence. Expected values must come from independent oracles, hand derivation, or documented standards.
10. **A visible control is not an implemented feature.** Source presence, compilation, or a screenshot is never sufficient for `VERIFIED`.
11. **No production-facing capability may be classified as complete without appropriate qualification.** Feature status and release status remain separate. Completed foundation work is not product acceptance.
12. **No self-issued independent acceptance.** The implementing agent cannot grant final acceptance to its own work. Architecture Authority / Director review is required for milestones and releases.

### C. Scientific and Mathematical Integrity

13. **Correctness outranks feature breadth.** No new mathematical capability may be merged with unresolved correctness defects in the same subsystem unless the defect is explicitly quarantined and documented.
14. **Exact, approximate, symbolic, conditional, and undefined results must be distinguished.** Never label a numerical approximation as exact, a numerical check as a formal proof, or a failed search as `NO_SOLUTION`.
15. **Assumptions and domains are part of the answer.** Results requiring domain restrictions, branch choices, unit assumptions, or non-degeneracy conditions must carry them explicitly.
16. **Units, precision, and uncertainty are first-class concerns.** A number without its dimension, precision basis, or uncertainty where applicable is incomplete for scientific work.

### D. Security, Privacy, and Resources

17. **No arbitrary execution of mathematical input.** Mathematical expressions must be parsed into a validated AST and interpreted by bounded engines. `eval`, `new Function`, dynamic code generation, and shell/script interpretation of mathematical input are prohibited in production computation paths.
18. **Security-sensitive failures must fail safely.** Parser errors, resource exhaustion, invalid domains, corrupt persistence, and import failures must produce structured errors, not crashes, silent wrong answers, or unescaped DOM injection.
19. **No secrets in source control or documentation.** Keys, tokens, signing material, signing passwords, and private endpoints must never enter the repository, logs, or chat artifacts.
20. **Dependencies require review.** No dependency enters the product without recorded purpose, verified license, maintenance assessment, transitive-dependency review, and replacement plan. GPL/AGPL/LGPL/proprietary/ambiguous licenses require explicit Director approval after distribution analysis.
21. **No unreviewed or unverified security claims.** Language such as "secure", "private", "encrypted", "certified" must be backed by a specific control and evidence.
22. **Do not implement custom cryptographic primitives.** Use platform or audited libraries only where cryptography is genuinely required.
23. **Resource governance is mandatory.** All parsers, solvers, plotters, and numerical routines must have explicit budgets for input size, AST depth, precision, iterations, time, memory, and concurrency, with cooperative cancellation.
24. **Core offline functionality must not depend on paid or mandatory cloud services.** No backend, account, telemetry, advertising SDK, or internet permission is required for core computation. Any unavoidable platform fee (e.g., Google Play registration) is documented separately and never committed without Director authorization.

### E. Governance and Traceability

25. **Architectural decisions must be traceable.** Material decisions are recorded as ADRs with status (`PROPOSED`, `ACCEPTED`, `SUPERSEDED`, `REJECTED`) and rationale.
26. **No unauthorized architectural expansion.** Modules, abstractions, and services are introduced only when justified by real functionality, ownership boundaries, testing needs, or maintainability. No speculative frameworks, no microservices.
27. **No repeated investigation loops without new evidence.** Re-examine a failed approach only with a new hypothesis, instrument, or evidence.
28. **Every meaningful engineering milestone must update continuity.** Completed milestones, modified files, tests, blockers, and resume instructions are recorded before handoff or session end. No resource expenditure on speculative work outside the approved mission.

### F. Implementing Standards (Binding Cross-References)

The following policies are binding extensions of this constitution. They hold detailed controls in their own documents; this constitution does not duplicate them:

| Policy | Authoritative subject |
|---|---|
| `ZERO_COST_POLICY.md` | Zero additional expenditure, local-first computation, prohibited paid/metered services and billing, Google Play fees separation |
| `ANTI_VIBE_CODING_POLICY.md` | Prohibited low-intent/unverifiable engineering, root-cause fixes, reviewable increments, honest reporting |
| `HUMAN_GRADE_ENGINEERING_STANDARD.md` | Professional quality of source, architecture, docs, educational content, UI, localization, and handoffs |
| `CLEAN_CODE_STANDARD.md` | Naming, cohesion, boundaries, errors, resource safety, tests, and change discipline |
| `ARCHITECTURE_INTEGRITY_POLICY.md` | Approved architecture direction, dependency rules, one source of mathematical truth, ADR discipline |
| `TECHNICAL_DEBT_POLICY.md` | Visible debt register, impact/trigger fields, no hidden or compounding debt, legacy findings remain open |
| `ZERO_FAKE_FEATURES_POLICY.md` | User-visible truthfulness, controlled feature statuses, no placeholders or fake educational/AI/verification claims |
| `GITHUB_ENGINEERING_POLICY.md` | Repository identity, authority roles, correction handoffs, commit/branch/access/licensing rules |
| `CI_RESOURCE_GOVERNANCE.md` | Local-first verification, zero unauthorized Actions spending, future manual/batched CI conditions |
| `REPOSITORY_SYNCHRONIZATION_POLICY.md` | Pre-sync verification, fast-forward-only integration, correction reconciliation, prohibited Git operations |
| `STORAGE_AND_TOOLCHAIN_POLICY.md` | Disk/toolchain conservation, no emulators/installations/duplicate caches, physical-device-first testing, measurement |

Legacy files (`app.js`, `index.html`, `styles.css`, `Untitled-1.py`) are **LEGACY REFERENCE PROTOTYPE — NON-PRODUCTION — NOT RELEASE QUALIFIED**. Their P00 findings stay open; preservation is required, publication/deployment as a product is prohibited, and copying legacy logic into the target product violates this constitution.

---

## 3. Authority and Separation of Duties

| Role | Holder | Authority | Limits |
|---|---|---|---|
| Project Director | Director (user) | Product scope, final acceptance, spending, publication, phase authorization | Cannot delegate final acceptance to the implementing agent |
| Architecture Authority | GPT-6.2 | Architecture review, corrections, independent engineering review | Changes must be reconciled into canonical workspace through controlled synchronization |
| Primary Implementation Agent | DeepSeek (OpenCode) | Authorized mission execution, evidence collection, documentation, and explicitly authorized repository publication | Cannot expand approved scope, accept own work independently, spend funds, or publish outside an authorized mission |
| Supporting Agent | Nemotron 3 Ultra | Bounded algorithm analysis, review, or math verification only when explicitly assigned | Not invoked in CAL-SOVEREIGN-FOUNDATION-01 or CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02; no work may be attributed to it |
| Reserved specialists | Sonnet, Neon | Future specialist missions | Not authorized for this foundation mission |

No agent may approve its own security-critical or production-facing work. The Architecture Authority or Director performs independent review before merge/release.

---

## 4. Definition of Done (All Missions)

A mission is `COMPLETE` only when all of the following are evidenced in the workspace:

1. Authorized scope executed; no unapproved side effects (check hashes, git state, dependencies, infrastructure).
2. Deliverables exist at canonical paths with project-specific content.
3. Every factual claim maps to a command output, source reference, or clearly labeled authoritative reference.
4. Untested behavior is labeled `NOT RUN` with the reason.
5. Canonical continuity document is updated and its final section is `CURRENT RESUME HERE`.
6. Final report distinguishes `COMPLETE`, `PARTIAL`, and `BLOCKED`, and lists unresolved Director decisions.

A mission verdict is not production acceptance, certification, or release approval.

---

## 5. Amendment and Exception Process

- Amendments require a written proposal stating the rule, the problem, alternatives, and consequences, approved by the Director (and reviewed by the Architecture Authority for architecture/security rules).
- Exceptions must be time-bounded, recorded in the Decision Register in the continuity document, and reviewed at the next milestone.
- No exception can waive rule 7 (no fake features) or rule 8 (no fabricated evidence).
- Security exceptions for known critical/high vulnerabilities are prohibited by the release gate policy unless the Director records an explicit, documented exceptional acceptance of risk (see `docs/release/RELEASE_GATES.md`).

---

## 6. Current Baseline Compliance Snapshot (Web Prototype, 2026-12-19 — P00 Historical Audit)

> This section is preserved as P00 audit evidence. It describes the legacy prototype only and is not a statement about a release artifact. Under P01 the prototype is quarantined as **LEGACY REFERENCE PROTOTYPE — NON-PRODUCTION — NOT RELEASE QUALIFIED**; every finding below remains open because the files were intentionally not modified.

| Rule | Status in existing web prototype | Evidence |
|---|---|---|
| Preserve source | `PASS` (hashes recorded before docs creation) | Baseline audit §2 |
| No fake features | `FAIL` — shortcuts modal lists `(`, `)`, digits, `^` which do not work | Audit finding H-01/H-02; T10, T34 |
| No arbitrary eval | `PASS` — no `eval`, `new Function`, dynamic script injection found | `app.js` grep; audit §4 |
| Mathematical correctness | `FAIL` — chained arithmetic returns wrong answers | T2, T3, T33 |
| Fail-safe security | `PARTIAL` — history result rendered unescaped; corrupt storage crashes handler | T15, T16 |
| Resource governance | `PARTIAL` — no input length cap, 200 digits accepted; factorial capped 170 | T19 |
| Offline / paid infra | `PARTIAL` — no paid services; Google Fonts fetched from network; `/sw.js` missing | HTML lines 7–9; CSS line 5; app.js 953–959 |
| Tests | `FAIL` — no test suite; Node export blocked by top-level DOM access | app.js 110, 965–974 |
| Secrets in repo | `PASS` — no credentials or keys found in the four inspected files | Audit §4 |

This snapshot is an audit of legacy prototype quality, not a release certification.

---

## 7. Ratification and P01 Consolidation

This constitution was prepared under CAL-SOVEREIGN-FOUNDATION-01. Mission 02 (P01) applies the Director's governance consolidation without altering the 28 mandatory rules or the P00 compliance snapshot. It takes effect for subsequent missions together with the implementing standards in §2.F. Independent repository inspection by the Architecture Authority and formal Director acceptance remain required; no agent self-accepts.

**P01 baseline state:** Initial local Git baseline is committed; the legacy files remain byte-identical and the governance policies above are documentation, not product implementation. No Android application, dependency, or release artifact exists. Actual repository, CI, storage, and evidence facts are recorded in `docs/continuity/CALCULATOR_CONTINUE_CHAT.md` and `docs/reports/CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02-REPORT.md`.
