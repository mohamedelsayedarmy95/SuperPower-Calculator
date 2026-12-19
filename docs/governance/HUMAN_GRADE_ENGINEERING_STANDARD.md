# HUMAN-GRADE ENGINEERING STANDARD

**Document ID:** GOV-HG-001  
**Mission of origin:** CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** BINDING quality standard. Complements `ANTI_VIBE_CODING_POLICY.md` and `CLEAN_CODE_STANDARD.md`.

---

## 1. Meaning

"Human-grade" means authentic professional engineering quality: clear intent, careful naming, coherent architecture, accurate prose, natural user-facing language, disciplined commits, and accountable review. It does **not** mean concealing AI involvement, falsifying authorship, or pretending generated work was written without tools. Provenance, license attribution, and contributor identity must remain truthful.

## 2. Scope of Quality

Human-grade standards apply to:

- Source code and naming; public and internal APIs.
- Architecture, module boundaries, and technical decisions.
- Documentation, reports, commit messages, and review handoffs.
- Error messages, mathematical explanations, educational content, and localization.
- User interface, visual hierarchy, motion, and accessibility.
- Test design, fixtures, evidence logs, and release notes.

## 3. Required Qualities

### Source and architecture
- Names communicate domain meaning (`ExactRational`, `ResultState`), not temporary convenience (`data2`, `misc`, `handleStuff`).
- Control flow is direct and legible; side effects are explicit; pure computation is separated from I/O and Android framework code.
- Abstractions earn their place through real duplication, boundary protection, or testability; no speculative layers.
- Failure modes are designed, not discovered by users: structured errors, bounded resources, deterministic recovery.

### Documentation and communication
- Prose is concise, specific, and free of ceremonial filler, fabricated citations, or repetitive boilerplate.
- Every requirement has one authoritative home and is cross-referenced elsewhere (single source of truth).
- Reports state commands, outcomes, limitations, and blockers plainly. They do not pad results or hide failures.
- User-facing error messages explain what happened and what to do next without leaking internals or secrets.

### Educational and localized content
- Mathematical and physics explanations are scientifically accurate, written in natural English/Arabic, and grounded in the actual trace/rule that produced the step.
- No conversational filler, fake persona chatter, AI signatures, or generic "As an AI..." text appears in source comments or production UI.
- Translations, RTL layout, numerals, and notation are reviewed as product content, not afterthoughts.
- Prerequisite concepts and reasons behind steps are stated only when supported by the educational engine; unsupported depth is labeled honestly.

### Interface, accessibility, and performance
- UI avoids generic template patterns that harm clarity; decoration is restrained and never substitutes for function.
- Touch targets, focus order, semantics, contrast, large fonts, TalkBack, keyboard use, reduced motion, and RTL are designed and verified.
- Performance budgets are measured on target devices; animations do not compromise battery, clarity, or input latency.

### Version control and decisions
- Commit messages explain intent and scope; history is an auditable engineering record, not a dumping ground.
- Architectural or policy decisions are recorded with context, alternatives, and consequences (ADRs/policies).
- Handoffs identify exact commits, changed files, root causes, verification evidence, risks, and the next authorized mission.

## 4. Accountability

Reviewers evaluate substance, not polish alone. Claiming "premium", "world-class", "precision", "secure", or "verified" without executed evidence and independent review violates this standard. Required license notices and contributor identities must never be stripped or falsified. The implementing agent remains accountable for accuracy; the Architecture Authority/Director remain accountable for acceptance.
