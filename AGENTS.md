# AGENTS.md — BINDING ENTRY INSTRUCTIONS

This file is the concise entry point for every engineer or AI agent working in `D:\Job\calculator`. It does not replace the authoritative policies it references.

## Read before acting

1. `docs/continuity/CALCULATOR_CONTINUE_CHAT.md` — sole canonical continuity path, relative to repository root (there is no root-level `CALCULATOR_CONTINUE_CHAT.md`); final section `CURRENT RESUME HERE`. All launch instructions must use the full path.
2. `docs/governance/ENGINEERING_CONSTITUTION.md` and the task-relevant policies in `docs/governance/`.
3. `docs/features/FEATURE_REGISTRY.md` and `docs/release/RELEASE_GATES.md` — never present planned/unverified work as implemented.
4. `docs/architecture/MASTER_ARCHITECTURE.md` and `docs/architecture/ARCHITECTURE_DECISIONS.md` for architecture work; `docs/architecture/INTELLIGENT_TUTOR_ARCHITECTURE.md` and `ADAPTIVE_EXPERIENCE_ARCHITECTURE.md` for educational work.
5. `docs/mathematics/ENGINE_CONTRACT.md` and `MATHEMATICAL_CORRECTNESS_STANDARD.md` for computation work.
6. `docs/security/THREAT_MODEL.md` and `SECURITY_BASELINE.md` for security/privacy-relevant work.
7. `docs/quality/VERIFICATION_STANDARD.md` and `docs/quality/PHYSICAL_DEVICE_TESTING_POLICY.md` for verification claims.

## Non-negotiable operating rules

- Execute only the Director-authorized mission and scope. Stop at its boundary.
- Keep `D:\Job\calculator` as the sole workspace and the canonical continuity file in item 1 as the sole continuity record.
- Preserve legacy files (`app.js`, `index.html`, `styles.css`, `Untitled-1.py`) byte-for-byte. Treat them as **LEGACY REFERENCE PROTOTYPE — NON-PRODUCTION — NOT RELEASE QUALIFIED**.
- Zero additional cost: no paid API, runtime SDK, cloud/billing/trial, or unnecessary paid GitHub feature. Core computation is local and offline. Google Play registration costs require separate explicit authorization.
- No fake features, fabricated evidence, placeholder success, hidden technical debt, or unverified security/precision claims. Use the controlled feature statuses and evidence labels.
- Human-grade, clean, maintainable code by root-cause fixes. Apply `ANTI_VIBE_CODING_POLICY.md`, `HUMAN_GRADE_ENGINEERING_STANDARD.md`, `CLEAN_CODE_STANDARD.md`, `ARCHITECTURE_INTEGRITY_POLICY.md`, and `TECHNICAL_DEBT_POLICY.md`.
- No `eval`, dynamic code execution, WebView wrapper, global mutable calculation state, unvalidated storage, or unreviewed dependencies. No LLM is bundled; educational traces must come from real kernel rules.
- Toolchain/storage discipline: do not install or run emulators, create AVDs, download system images, duplicate SDK/JDK/Studio, or modify shared caches. Measure C:/D: free space before/after. Physical Android devices are the future runtime test target.
- Local-first verification: no CI workflows and no GitHub Actions execution unless a later mission explicitly authorizes a compliant batched setup. Never change account-wide settings or other repositories.
- Git: no force push, history rewrite, destructive reset/clean, or automatic stash. Remote `origin` is the verified private `SuperPower-Calculator` repository. Synchronize only by the procedure in `REPOSITORY_SYNCHRONIZATION_POLICY.md`.
- Never commit secrets, signing keys, `local.properties`, tokens, or user data. Record only verified commands and outputs; label unavailable evidence `NOT RUN` or `BLOCKED`.

## Completion

A mission is complete only when scope is executed, evidence is recorded, the continuity document is updated ending in `CURRENT RESUME HERE`, and a concise report exists under `docs/reports/`. Self-reported completion is not independent acceptance or release approval.
