# INTELLIGENT TUTOR ARCHITECTURE

**Document ID:** ARCH-TUTOR-001  
**Mission of origin:** CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** PROPOSED design — first-class product pillar, not implemented. No tutor UI or engine exists.  
**Related:** `ADAPTIVE_EXPERIENCE_ARCHITECTURE.md`, `ENGINE_CONTRACT.md`, `MATHEMATICAL_CORRECTNESS_STANDARD.md`, `ZERO_FAKE_FEATURES_POLICY.md`.

---

## 1. Purpose

SUPERPOWER CALCULATOR is intended to function as both a scientific calculator and an intelligent mathematics/physics tutor. The educational subsystem is a first-class architectural concern, not cosmetic text bolted onto a numeric result. Its authority chain is:

```
Mathematical Kernel
  → Problem Classification
  → Solution Strategy
  → Structured Mathematical Derivation
  → Verification Engine
  → Educational Explanation Engine
  → Adaptive Presentation
```

The mathematical kernel is the computational authority. Explanation and presentation layers consume structured results/traces; they never alter or fabricate mathematical truth.

## 2. Structured Transformation Trace

For every supported mathematical transformation, the trace must carry: input expression, output expression, transformation rule identifier, required conditions, assumptions, verification status, and relevant limitations. A valid final numeric result does not prove every intermediate step. Numeric sampling/residual checking must not be mislabeled as formal proof. Derivations are produced during solving by the engine that actually performs each operation — never manufactured retrospectively from the final answer. If step generation is unsupported for an operation, the system reports `TRACE_UNAVAILABLE`/limitation honestly and still shows the correct result with its limitations.

## 3. Educational Modes (Planned)

Quick Answer; Step-by-Step; Deep Explanation; Interactive Teacher; Hint Mode; Check My Solution; Multiple Methods; Visual Learning; Practice Mode; Exam Practice Mode. Modes select presentation/interaction depth; they do not create separate competing math engines. The same input under the same mathematical context must produce consistent mathematical results across all modes and user profiles.

## 4. Learning Workspace (Planned)

- Large expandable solution area and full-screen learning layout.
- Scrollable mathematical solution timeline with structured notation.
- Expandable steps showing the reason/rule behind each transformation, assumptions, conditions, and verification status.
- Alternative valid solution methods where the engine truly supports them.
- Relevant interactive graphs (once graphing is implemented and verified).
- Student-entered intermediate steps, supported mistake detection, hints, and solution checking.
- Local practice/exercise generation with validated parameters and verified answer keys.
- Arabic and English explanations, with RTL/bidi math rendering and localization.
- Local learning progress stored on-device by default; no account, tracking, or telemetry.

## 5. Teacher and Student Capability Scope (Planned)

Teacher-facing capabilities: concise solution presentation, alternative methods, worksheet/answer-key generation, difficulty configuration, multiple exam-practice versions, step-visibility configuration, common-mistake guidance, supported solution grading, classroom presentation, PDF export, local question bank, custom formula library, interactive graph/physics demonstrations, exam-preparation tools.

Student-facing capabilities: detailed steps, reasons for transformations, prerequisite concept explanations, interactive hints, step-by-step participation, mistake detection, supported solution checking, local progress, adaptive exercise difficulty, practice generation, visual mathematics, physics explanations, scientific notebook, local progress summaries, optional text-to-speech using available local device capabilities.

All generated exercises require validated problem parameters and verified answer keys. No mandatory cloud accounts, classroom sync, paid dependencies, trackers, or student data collection.

## 6. Local Scientific Intelligence Boundary

Prioritize deterministic mathematical parsing, symbolic computation, numerical methods, rule-based strategy selection, structured explanation generation, local educational content, supported word-problem interpretation, and verified exercise generation. Do not bundle DeepSeek, Nemotron, or any large language model in the application; do not download AI models. General unrestricted conversational ability must not be advertised unless genuinely implemented and independently qualified within zero-cost, storage, and performance constraints. Recognition/natural-language problem solving remains phase-gated future work (`P11`).

## 7. Privacy, Safety, and Quality

Learning data stays local; no accounts or unnecessary student information. Educational explanations must be natural, accurate, and sourced from trace data. Essential domain restrictions, assumptions, uncertainty, and safety-relevant limitations remain visible at every explanation level, including concise Teacher presentations. Child-privacy and Google Play audience requirements must be evaluated before any student-facing release. Planned phases: trace/contract foundations P03, symbolic derivation P06, notebook/tutor presentation P10, recognition/intelligence P11; all require independent verification and feature-truth audit.
