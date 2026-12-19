# CLEAN CODE STANDARD

**Document ID:** GOV-CC-001  
**Mission of origin:** CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** BINDING for all production and test code. Complements `ANTI_VIBE_CODING_POLICY.md` and `ARCHITECTURE_INTEGRITY_POLICY.md`.

---

## 1. Principles (Applied with Judgment)

Use SOLID, DRY, KISS, YAGNI, separation of concerns, explicit contracts, and defensive programming where they reduce real risk. Do not apply patterns mechanically. The preferred design is the simplest one that preserves correctness, testability, and clear ownership.

## 2. Rules

### Naming and expression
1. Names state domain intent, units, or type where ambiguity is possible; avoid abbreviations that obscure meaning.
2. Functions do one coherent thing at one level of abstraction. Boolean flags that select unrelated behaviors are replaced by explicit operations/types.
3. Avoid comments that restate code. Comments explain invariants, non-obvious reasons, references, or trade-offs. Generated filler comments are prohibited.

### Structure and dependencies
4. Pure mathematical logic has no Android, persistence, UI, logging, or clock dependencies. I/O sits at boundaries.
5. No production global mutable state (contrast the legacy `State` object). State transitions are explicit and testable; UI consumes immutable state.
6. Duplicate domain rules are consolidated in one authority; do not "DRY" unrelated code into premature generic abstractions.
7. Modules expose the smallest necessary API. Internal implementation types do not leak across boundaries.
8. No dead code, commented-out code, unused flags, or unreachable branches. Delete safely with tests and history; legacy quarantine files are exempt from modification.

### Errors and data
9. Never swallow exceptions silently. Handle, convert to a structured error with context, or propagate explicitly. Catch-all blocks require a specific reason and safe behavior.
10. Validate untrusted input at boundaries (user text, storage, imports, intents). Internal code may rely on documented invariants.
11. Numeric/display separation is mandatory: display formatting never mutates or replaces stored values.
12. Resource use is bounded and cancellable; no unbounded recursion, allocation, or loops on input size.

### Tests and change
13. Every fixed defect gets a regression test tied to its finding ID. Tests use independent expected values or documented derivations.
14. Do not disable, skip, or weaken a test to get a pass; quarantine only with a recorded debt ID and owner.
15. Refactor in small, behavior-preserving steps when touching risky code. Fix root causes, not symptoms.
16. Follow the formatter/linter configuration once tooling is approved; until then match surrounding style without reformatting untouched legacy files.
17. Public contracts and non-obvious invariants are documented at their definition site; system-level rules are cross-referenced, not duplicated.

## 3. Review Checklist

- Is the intent obvious from names and structure without consulting the author?
- Is each dependency and abstraction justified now (YAGNI)?
- Are errors, boundaries, and resource limits explicit?
- Could displayed text or UI state corrupt numerical truth? (Must be no.)
- Do tests prove behavior independently, including negative cases?
- Is any technical debt created? If so, is it recorded in the debt register with impact?
- Are secrets, personal data, and untrusted strings handled safely?
- Does the change remain within the authorized scope and architecture?
