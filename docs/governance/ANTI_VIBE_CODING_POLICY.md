# ANTI-VIBE CODING POLICY

**Document ID:** GOV-AV-001  
**Mission of origin:** CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** BINDING — Director order. Non-negotiable for all contributors.

---

## 1. Purpose

AI-assisted development is permitted only as an engineering tool under the same standards as human work. This policy prohibits low-intent, appearance-driven, unverifiable output ("vibe coding") that shifts risk to users, reviewers, or future maintainers.

## 2. Prohibited Practices

The following are prohibited in source, documentation, tests, commits, and architecture:

- Spaghetti code; God classes; God components; uncontrolled global mutable state.
- Duplicate domain logic or arbitrary architecture inconsistent with `ARCHITECTURE_INTEGRITY_POLICY.md`.
- Empty architectural layers, unnecessary abstractions, speculative modules, unnecessary dependencies, overengineered patterns without justification.
- Superficial bug fixes that hide symptoms; unreviewed copied code; hardcoded production results.
- Mock functionality presented as real; decorative interfaces without working behavior; fake tests, fake evidence, or fake verification badges.
- Swallowed exceptions; silent error recovery that misrepresents results; disabled tests used to conceal failures.
- Unbounded recursion or computation; unvalidated external input; untested security or precision claims.
- Meaningless generated comments, ceremonial boilerplate documentation, repetitive duplication instead of cross-references.
- Unverified claims of implementation, security, mathematical correctness, performance, licensing, or completion.

## 3. Required Engineering Behavior

1. **Resolve root causes.** Prove the failure with a reproducible test or evidence before fixing; fix the mechanism, not the symptom.
2. **Justify complexity.** Every module, abstraction, dependency, pattern, or background mechanism must have a concrete responsibility and be the simplest design that meets the contract.
3. **Make behavior explicit.** Define inputs, outputs, invariants, error states, resource limits, and assumptions. Prefer typed contracts and structured errors over strings and flags.
4. **Keep computation authoritative.** Display, education, and persistence layers never invent or alter mathematical truth. No hardcoded result tables presented as computation.
5. **Evidence over assertion.** Record actual commands, inputs, expected derivation, observed results, and limitations. Tests assert independent expectations, not just current output.
6. **Honest reporting.** Report what is incomplete, failing, unverified, or blocked. `NOT RUN` is never converted into `PASS`; `PLANNED` never appears as working in the UI.
7. **Reviewable increments.** Make atomic, purposeful commits; keep related changes together; avoid giant mixed-purpose commits and formatting noise.
8. **Maintainability first.** Apply SOLID, DRY, KISS, YAGNI, separation of concerns, explicit contracts, and defensive programming where appropriate — not mechanically. See `CLEAN_CODE_STANDARD.md`.

## 4. Enforcement

- Mission reviews include a policy checklist covering scope, fake features, evidence, dependency/license changes, tests, and unresolved debt.
- Automated checks (static analysis, architecture tests, dependency checks, secret scans) will be added only through approved, cost-compliant milestones; they supplement, never replace, human review.
- Violations must be corrected or explicitly recorded as debt with impact and remediation. No waiver may authorize fake features or fabricated evidence.
- Any claim in a report, README, UI, or comment that cannot be traced to source or executed evidence is a defect.

## 5. Current Baseline Note

The legacy web prototype violates this policy in confirmed ways (see audit findings C-01, C-02, H-01–H-05 and the feature registry). It is quarantined as a non-production reference artifact and is not to be extended or deployed. The P00/P01 documentation is evidence for governance only and is not product implementation.
