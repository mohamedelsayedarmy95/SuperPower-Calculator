# TECHNICAL DEBT POLICY

**Document ID:** GOV-DEBT-001  
**Mission of origin:** CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** BINDING. Applies to code, architecture, documentation, tests, tooling, and unresolved legacy findings.

---

## 1. Principle

Technical debt is acceptable only when visible, owned, risk-assessed, and bounded. **Hidden technical debt is prohibited.** Debt never authorizes false feature claims, weakened correctness, disabled tests, or silently skipped security work.

## 2. What Counts as Debt

Examples: temporary simplifications, deferred refactors, incomplete test coverage, unverified dependencies, platform workarounds, legacy findings kept for preservation, and documentation gaps. Confirmed product defects are not "debt to normalize away" — they remain defects/open findings until fixed and verified.

## 3. Required Register Fields

Every debt item recorded in a mission report or successor debt section must include:

| Field | Meaning |
|---|---|
| ID | Stable identifier (e.g., `M-03`, `TD-P02-001`) |
| Location | File/module/phase affected |
| Cause | Why the debt exists now |
| Impact / risk | Correctness, security, privacy, performance, maintainability, cost |
| Exposure | Whether reachable in production/UI or quarantined legacy |
| Remediation | Concrete action required |
| Trigger | Phase/event by which it must be paid or re-reviewed |
| Status | `OPEN`, `DEFERRED`, `ACCEPTED-WITH-RATIONALE`, `IN_PROGRESS`, `PAID` |

## 4. Rules

1. **No debt without a record.** A shortcut introduced in a mission must appear in that mission's report and continuity update before handoff.
2. **Correctness and security debt cannot be hidden.** Wrong-result defects in an advertised capability are release blockers, not cosmetic debt. Known critical/high security findings block release unless an explicit documented Director exception exists per `RELEASE_GATES.md`.
3. **No compounding.** Do not build new dependent features on an unresolved debt that undermines their correctness or safety. New work in a touched subsystem pays or explicitly re-scopes relevant debt first.
4. **No fake closure.** Marking debt `PAID` requires evidence: regression tests, measurements, review, or updated license/security verification as applicable.
5. **Legacy quarantine:** P00 audit findings (2 Critical, 5 High, 11 Medium, 8 Low) remain open in the preserved legacy prototype. They are not ported or silently fixed; they are inputs to native design and negative tests. Any legacy remediation requires explicit Director authorization.
6. **Phase review:** At each phase exit, review open debt, close what is resolved, update risks, and carry unresolved items to the canonical continuity file. Debt affecting release gates must be resolved or explicitly dispositioned before release.
7. **No premature abstraction debt:** Do not create generalized frameworks "for later" to avoid a small duplication. Prefer a clear local implementation until real variation exists, then refactor with tests.

## 5. Current Debt Snapshot

- Legacy prototype findings C-01, C-02, H-01–H-05, M-01–M-11, L-01–L-08: documented in `docs/audits/INITIAL_BASELINE_AUDIT.md` §6 and `docs/features/FEATURE_REGISTRY.md`; **OPEN** in the legacy artifact, **NON-PRODUCTION**.
- Platform/toolchain qualification (Gradle/AGP/Kotlin/Compose versions, emulator absence vs physical-device-first policy, licenses): pending P02.
- CAS/exact-arithmetic/persistence/recognition choices: pending evidence-based missions.
- No Android code exists, so no Android implementation debt is recorded yet.
