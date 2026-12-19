# ADAPTIVE SCIENTIFIC EXPERIENCE ARCHITECTURE

**Document ID:** ARCH-ADAPT-001  
**Mission of origin:** CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** PROPOSED presentation/interaction configuration — not implemented.  
**Related:** `INTELLIGENT_TUTOR_ARCHITECTURE.md`, `MASTER_ARCHITECTURE.md`, `ZERO_FAKE_FEATURES_POLICY.md`.

---

## 1. Three Independent Dimensions

User experience is configured along three independent dimensions. They are **presentation and interaction profiles, not authorization roles** and must never alter authoritative computation.

### A. User profile
Everyday · Student · Teacher · University · Engineer · Scientist · Programmer · Custom

### B. Academic level
Elementary · Preparatory or Middle School · Secondary · Undergraduate · Postgraduate · Advanced · Custom

### C. Explanation preferences

| Level | Presentation behavior (target) |
|---|---|
| L0 | Instant result |
| L1 | Compact result and primary formula |
| L2 | Standard solution steps |
| L3 | Detailed mathematical steps |
| L4 | Educational explanation with reasons |
| L5 | Interactive guided learning |
| L6 | Advanced scientific analysis and verification |

Defaults are only starting points: Teacher profiles default to concise, professional solution presentations; Student profiles default to more detailed educational explanations. **Any user may change their explanation preferences.**

## 2. Invariants

1. **Same math everywhere.** The same mathematical input under the same mathematical context (mode, domain, angle/unit settings, assumptions, precision request) must produce consistent mathematical results across all profiles and explanation levels. No separate competing mathematical engines may exist for different profiles.
2. **No hidden essential information.** A shorter presentation must never omit essential domain restrictions, branch/validity conditions, numerical uncertainty, units, assumptions, or safety-relevant limitations. Conciseness changes depth/explanation, not the validity envelope.
3. **Kernel authority.** Profiles map onto structured result/trace data from the kernel and tutor; they do not decide correctness or synthesize math.
4. **No fake depth.** Each level displays only what the implemented tutor/verification engine can actually provide. Unsupported steps, proofs, alternative methods, or visualizations are labeled unavailable rather than fabricated.
5. **Local and private.** Preferences and local learning progress are stored on-device; no account or profile telemetry is required. No collection of unnecessary student information.
6. **Accessibility and localization.** All profiles support TalkBack/semantics, keyboard, large fonts, reduced motion, contrast, and English/Arabic RTL; notation remains mathematically unambiguous.
7. **Truthful labels.** Profile/level names must not imply capabilities that do not exist (e.g., "Research" mode does not unlock unverified CAS features).

## 3. Interaction Mapping (Proposed)

- L0–L1 render compact result cards with state (`EXACT`/`APPROXIMATE`/etc.), units, and essential caveats.
- L2–L4 render structured expandable traces, rule references, assumptions, verification status, and educational reasons.
- L5 adds interactive hints/guided steps and supported student-entry checking from the tutor engine.
- L6 exposes advanced provenance, precision/error analysis, alternative-method records, and verification limitations where implemented.
- Teacher defaults suppress exhaustive pedagogy but retain conditions/limitations and can enable worksheets/answer keys once those capabilities exist.

## 4. Persistence and Change

Store profile, level, and explanation preference as validated local settings. Changing profile must never mutate past stored results; it changes presentation of the same provenance record. Migration/versioning follows the persistence architecture. No AI model or paid personalization service is involved.

## 5. Status

Architecture proposal only. No Android settings screen, tutor levels, progress storage, or adaptive exercise engine exists. Implementation is phase-gated (P04 settings foundation, P06/P10 tutor, P11 practice/intelligence) and must be registered in `docs/features/FEATURE_REGISTRY.md` when work is authorized.
