# ARCHITECTURE INTEGRITY POLICY

**Document ID:** GOV-ARCH-001  
**Mission of origin:** CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** BINDING. Normative architectural detail remains in `docs/architecture/MASTER_ARCHITECTURE.md` and ADRs in `ARCHITECTURE_DECISIONS.md`.

---

## 1. Approved Direction

Subsequent technical qualification must respect the Director-approved direction: native Android, Kotlin, Jetpack Compose, modular monolith, pragmatic Clean Architecture, unidirectional data flow (UDF), immutable UI state, pure Kotlin/JVM mathematical kernel, explicit domain contracts, offline-first local computation, local persistence, no mandatory backend/account/cloud, and no mandatory `INTERNET` permission for core functionality. Specific libraries, module boundaries, persistence implementation, CAS engine, Android API levels, and build versions remain subject to evidence-based qualification; none become final merely by being mentioned in a diagram.

## 2. Integrity Rules

1. **Dependency direction:** Presentation → Application → Domain Contracts ← Engine implementations. Infrastructure implements domain/application interfaces. Domain and math modules never depend on Android, Compose, persistence frameworks, or UI.
2. **No cycles.** Module dependency graphs are acyclic; violations block merge once modules exist.
3. **No empty or speculative modules.** Create a module only for real owned functionality, independent testing, or a necessary enforced boundary. No empty layers to mirror a diagram.
4. **One source of mathematical truth.** UI, education, notebook, and persistence layers consume structured results; they never reimplement or "correct" mathematical rules. Display cannot mutate values.
5. **No WebView wrapper, no microservices, no hidden second engine.** The legacy web prototype is not an architectural base.
6. **No global mutable calculation state.** Application/UI state is immutable and flows one way; state transitions occur through explicit use cases/view models.
7. **Explicit contracts at boundaries.** Mathematical engines, persistence, import/export, and platform adapters communicate via versioned typed contracts with structured errors, budgets, and provenance as specified in `ENGINE_CONTRACT.md`.
8. **Security and resource boundaries are structural.** No `eval`/dynamic execution; bounded parser/resources; no network permission for core; secrets/signing keys outside repo; untrusted storage/imports validated before domain ingestion.
9. **Documentation must match structure.** Diagrams and module catalogs label proposed vs existing items. No document may imply an unimplemented module exists.
10. **ADR discipline.** A decision affecting module boundaries, dependencies, data ownership, security boundaries, persistence, numeric policy, or user-visible architecture requires an ADR with status (`PROPOSED`, `ACCEPTED`, `SUPERSEDED`, `REJECTED`), context, alternatives, and consequences.

## 3. Change and Enforcement

- When adding a module or dependency, state its owner responsibility, allowed dependencies, tests, and why existing modules cannot host the concern.
- Architecture tests (dependency-rule checks) will be added when the Gradle project exists; until then review enforces the rules.
- Temporary deviations must be recorded as technical debt (`TECHNICAL_DEBT_POLICY.md`) with scope, risk, and removal trigger. A deviation must not silently become precedent.
- Legacy prototype code is evidence and negative test input only; copying its state machine, DOM rendering, or storage schema violates this policy.
