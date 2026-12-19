# ZERO FAKE FEATURES POLICY

**Document ID:** GOV-ZFF-001  
**Mission of origin:** CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** BINDING. Implements the Truthfulness principle of `ENGINEERING_CONSTITUTION.md`. No waiver is permitted.

---

## 1. Rule

A user-visible control, shortcut, menu, mode, badge, help entry, marketing statement, or capability claim must either:

1. Perform the represented function with evidence appropriate to its status; or
2. Be absent or clearly and honestly labeled unavailable/planned, without presenting a working affordance.

Source code presence, a button that logs a message, a mock result, or a compiled screen is never enough to claim functionality.

## 2. Controlled Feature Statuses

`docs/features/FEATURE_REGISTRY.md` is the authoritative feature truth record. Statuses are fixed to: `VERIFIED`, `SOURCE_IMPLEMENTED`, `PARTIAL`, `BROKEN`, `PLACEHOLDER`, `UNSUPPORTED`, `PLANNED`, `NOT_TESTED`, `BLOCKED`. A feature may be upgraded only with evidence recorded per `docs/quality/VERIFICATION_STANDARD.md`. `VERIFIED` applies only to the stated tested scope and runtime, never to universal mathematical completeness.

## 3. Truthfulness Rules

1. **No working-looking placeholders.** Do not ship fake keypad keys, disabled-looking but tappable controls, empty shortcuts, dummy history, or placeholder success states.
2. **Help must be true.** Shortcut dialogs, onboarding, and tooltips may only list actions that actually work on the documented input/runtime. The legacy modal's false claims (`0-9`, `.`, `(`, `)`, `^`) are the cautionary example (H-01/H-05).
3. **Modes are capability gates.** Everyday/Scientific/Professional/Research/Learning/Programmer/Lab/Notebook and Teacher/Student modes expose only implemented, tested capabilities. Modes are presentation configurations, not evidence of engine completeness.
4. **Verification labels require real verification.** "Verified", "checked", "exact", or proof-like badges may appear only from structured engine provenance with the method, scope, assumptions, and limitations. Numeric substitution is not proof; two failing solvers are not verification.
5. **Precision and marketing claims must be earned.** "Precision Engine", "Premium", "world-class", "secure", "certified", or similar claims require matching evidence and review; unsupported legacy branding is not carried forward.
6. **Assumptions stay visible.** Approximations, conditional results, domains, units, uncertainty, and unsupported steps are shown honestly; shorter explanation levels never hide safety/domain limitations.
7. **Educational content is genuine.** No fabricated derivations, templated fake steps, hidden reasoning, or LLM-generated math presented as engine output. Unsupported trace depth is labeled as unavailable.
8. **Error states are never disguised as results.** Structured errors/undefined/inconclusive/resource states are displayed distinctly and not stored as numeric answers or `Error` operands.
9. **No hidden telemetry/demo data.** No silent network calls, bundled fake statistics, or analytics masquerading as functionality.

## 4. Enforcement Gates

- Each mission report audits every new or changed visible control against the feature registry before handoff.
- Release gates G3, G4, and G5 require an end-to-end feature-truth audit and independent review.
- Tests must exercise visible controls and help content, including negative/unsupported paths.
- Legacy baseline violations are recorded and quarantined; the prototype is declared **LEGACY REFERENCE PROTOTYPE — NON-PRODUCTION — NOT RELEASE QUALIFIED** and must not be deployed or represented as a product.
- Any discovered fake feature is a High-severity finding until removed or truthfully labeled, and must be recorded in the continuity document.
