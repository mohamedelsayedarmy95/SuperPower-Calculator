# PRODUCT COMPLETION MATRIX

**Document ID:** MATRIX-001. **Date:** 2026-12-29. **Author:** Claude Sonnet 5.6, under CAL-SOVEREIGN-DUET-COMPLETE-PRODUCT-ENGINEERING-01 Rev 2.0 §10. **Acceptance:** pending.
**Source basis:** `568f20eac11039346851afc6bc3ec0923f0acfce` plus documentation.

This matrix states what remains. It grants no authority and does not replace the [roadmap](MASTER_ROADMAP.md), [feature registry](../features/FEATURE_REGISTRY.md) or [release gates](../release/RELEASE_GATES.md). There are no percentages.

## 0. Reading the matrix

- **Status** is one of `VERIFIED`, `SOURCE_IMPLEMENTED`, `PARTIAL`, `BROKEN`, `PLACEHOLDER`, `PLANNED`, `NOT TESTED`, `BLOCKED`, `NOT AUTHORIZED`.
- **Gate** is the release gate (G0–G11) the row counts against. Every row is approved scope, so every open row keeps release at NO-GO.
- **B10** means the accepted Batch 10 host run: 1,484/1,484, 89 XML, both lint variants passing. `app`, `core`, `math/contracts`, `math/parser` and `math/engine-exact` are unchanged since its launch commit; `settings.gradle.kts` has since registered `math:engine-numeric`, so B10 is not acceptance of the current build.
- **No device run** of any calculator screen exists. The only device evidence is the P02 foundation smoke on API 29.
- The legacy web prototype is not the product. It stays byte-identical and is not listed.

## 1. Obligations that apply to every row

| Kind | Obligation |
|---|---|
| Security | Offline, no `INTERNET` permission, no dynamic code, bounded input and resources, structured failure, no telemetry ([threat model §4](../security/THREAT_MODEL.md)) |
| Mathematics | No result claims more certainty, precision, domain validity or verification than the evidence supports; no display string is fed back as a value ([standard](../mathematics/MATHEMATICAL_CORRECTNESS_STANDARD.md)) |
| Product | Visible controls work; English and Arabic say the same thing; accessible; no paid service or model |
| Review | Frozen candidate, sealed evidence, non-author review, GPT-6.2 adjudication, Director final |

## 2. Blockers that hold many rows

| ID | Blocker | Holds | Who |
|---|---|---|---|
| X1 | Toolchain not decided; no Gradle run allowed (D1, D3) | every compile, test, lint and APK | Director: [decision package](../reports/CAL-P05-B1-CAP12-TOOLCHAIN-DECISION-PACKAGE.md) |
| X2 | `targetSdk 35`; Play requires 36 | P14, P15 | follows X1 |
| X3 | CAP-12 not independently accepted | B1 qualification | reviewer, then GPT-6.2 |
| X4 | No physical-device authorization | every runtime, accessibility and performance row | Director |
| X5 | Percent semantics not ratified (`50+10%` has two readings) | P04 percent | Director |
| X6 | No signing custody, no Play account or fee decision | P14, P15 | Director |

## 3. P00–P03: foundation and exact kernel

Dependencies: none beyond X1 for requalification.

| Requirement | Status | Evidence now | Remaining | Gate |
|---|---|---|---|---|
| Governance, private repository, legacy preservation | VERIFIED | P00/P01 records; legacy hashes matched 2026-12-28 | keep | G0 |
| Android project foundation and locked offline build | PARTIAL | Missions 04/05, B10 | requalify on the chosen toolchain | G1 |
| Dependency pins, licenses, advisories | PARTIAL | 598 pins; [register](../dependencies/DEPENDENCY_AND_LICENSE_REGISTER.md); [release runtime SBOM](../release/SBOM-release-runtime.cdx.json) | license text shipped with the app, signature verification, toolchain advisories | G2 |
| Exact integer and rational arithmetic (K-001) | VERIFIED | host JVM, independent acceptance | device behavior on the app | G3 |
| Parser `P03-EBNF-1` with diagnostics (K-002) | VERIFIED | same | — | G3 |
| Budgets, cancellation, verification record, trace (K-003 to K-005) | VERIFIED | same | — | G3, G5 |

## 4. P04: everyday calculator and design system

Dependencies: P03. Device rows depend on X4; any source change depends on X1.

| Requirement | Status | Evidence now | Remaining | Gate |
|---|---|---|---|---|
| Native expression editor and supported keypad | PARTIAL | B10 | device | G4, G8 |
| Exact fraction and decimal presentation, full result reader, copy | PARTIAL | B10 | device | G3, G7 |
| Error and diagnostic presentation | PARTIAL | B10 | device | G4 |
| History: session, undo/redo, editing, saved and cleared | PARTIAL | B10 | Android storage, restart, process death | G6, G8 |
| Ans, memory and variables A–Z (session) | PARTIAL | B10 | device; saved memory and variables are PLANNED and need a schema decision | G4 |
| Cancellation and session lifecycle | PARTIAL | B10 | rotation and background transitions on device | G8 |
| Arabic-Indic digits and Arabic strings | PARTIAL | B10; 265 English and 265 Arabic app strings, none missing | wording review; RTL and bidi on device | G7 |
| Design system, light and dark themes | PARTIAL | B10 | AMOLED variant PLANNED (roadmap: optional); device contrast | G7 |
| Compact, medium and expanded layouts; landscape; tablets | PARTIAL | constraint-based layout in source | layout matrix on device | G8 |
| Hardware keyboard, TalkBack semantics, large text, reduced motion | NOT TESTED | key handlers, semantics and animator-scale check in source | physical qualification | G7 |
| Branding and startup intro | PARTIAL | B10 resource and policy tests | playback and skip on device | G7, G8 |
| Percent | PLANNED | the grammar rejects `%` | X5, then kernel, UI and tests | G3, G4 |
| Scientific keypad entries | PLANNED | none | arrives with P05 B4; no key before the function exists | G4 |

## 5. P05: advanced scientific calculation

Security: numeric ceilings, deadline and cancellation per request. Mathematics: certified enclosures, independent verification not sharing the evaluator's algorithm, explicit branches. Dependencies: B1 before B2 before B4; B3 needs ratified branch tables; X1 and X3.

| Requirement | Status | Evidence now | Remaining | Gate |
|---|---|---|---|---|
| B1 grammar, exact and directed-decimal arithmetic, integer powers, square roots, scientific notation, rounding, precision presets | SOURCE_IMPLEMENTED | source review; 225 authored tests never run | compile, run, review | G3 |
| B1 independent certificate check, budgets, cancellation, source correspondence, result states | SOURCE_IMPLEMENTED | same | same | G3, G5 |
| B1 Android API 24 compatibility | BLOCKED | source-name gate only | compiled scan and `javap` (stage 4) | G8 |
| B2 constants, exp, log, trigonometry, inverse, hyperbolic, non-integer powers, DEG/RAD | PLANNED | architecture sections 6.3–6.6 | grammar version, algorithms, remainder bounds, oracle, tests | G3 |
| B3 complex arithmetic, roots, powers, logarithms, functions, branch cuts | PLANNED | none | branch tables ratified per function first | G3 |
| B4 app integration with truthful precision disclosure, bilingual | PLANNED | none | after B1/B2 acceptance | G4, G7 |
| B5 integrated source, runtime, security and usability qualification | PLANNED | none | after B4 | G3, G5, G8 |

## 6. P06–P09: symbolic, graphing, science, engineering

No module, type or test exists for any row in this section. Each phase needs a ratified architecture first.

| Phase | Requirement | Status | Depends on | Security | Mathematics | Gate |
|---|---|---|---|---|---|---|
| P06 | Symbolic representation, simplify, expand, factor, polynomials, rational expressions | PLANNED | P05; build-or-adopt decision | expression-growth limits | conditions preserved (`x/x`) | G3 |
| P06 | Linear, quadratic, higher-order equations; systems; inequalities; numerical solving | PLANNED | same | iteration limits | complete, incomplete, none, unsupported and inconclusive kept distinct | G3 |
| P06 | Differentiation, supported integration, limits | PLANNED | same | recursion limits | no fabricated elementary antiderivative | G3 |
| P06 | Assumptions, domains, candidate checks, rule-linked derivations | PLANNED | same | bounded trace | each step is a real transformation | G3, G4 |
| P07 | Plots, multiple curves, zoom, pan, inspection, parametric or polar | PLANNED | P05; rendering decision | sampling and frame budgets | no line across undefined gaps | G3, G9 |
| P07 | Discontinuities, roots, intersections, extrema, derivative view | PLANNED | P06 for exact claims | same | sampled estimates labeled | G3 |
| P07 | Accessible alternative to graphs | PLANNED | with P07 | — | same values as the picture | G7 |
| P08 | Dimensioned quantities, SI and other units, affine and temperature-difference conversion | PLANNED | P05 | bounded unit expressions | dimension mismatch rejected | G3 |
| P08 | Versioned constants and uncertainty; physics calculations with explanations | PLANNED | sourced, licensed data | data integrity | source and uncertainty recorded; no safety claim | G3, G2 |
| P09 | Statistics, probability, distributions, combinatorics | PLANNED | P05 | sample-size limits, seeded randomness | independent reference values | G3 |
| P09 | Matrices, vectors, numerical analysis, engineering mathematics | PLANNED | P08 units | size limits | singular and ill-conditioned cases reported | G3 |
| P09 | Bases 2/8/10/16, bitwise, word size, signedness, overflow | PLANNED | none beyond P03 | width limits | explicit two's-complement and overflow semantics | G3 |

## 7. P10–P11: education and recognition

Security: student input is untrusted; progress is local and clearable; no model, account or tracker. Mathematics: presentation depth never changes results or drops conditions. Dependencies: P06 traces; child and student privacy review before a student-facing release.

| Phase | Requirement | Status | Depends on | Gate |
|---|---|---|---|---|
| P10 | Saved calculations and notebook; versioned import and export | PLANNED | schema decision | G5, G6 |
| P10 | Solution workspace and derivation timeline | PLANNED | P06 traces | G4, G7 |
| P10 | Academic levels, profiles, Student and Teacher modes, preferences | PLANNED | P06 | G4 |
| P10 | Practice, hints, answer checking, alternative methods, exam practice | PLANNED | verified answer keys | G3, G4 |
| P10 | Local learning progress | PLANNED | storage schema | G6 |
| P11 | Recognition of supported notation, explicit ambiguity resolution | BLOCKED | feasibility under zero cost and no model download is unresolved | G2, G6 |
| P11 | Deterministic local scientific intelligence | PLANNED | P10 | G3, G4 |

## 8. Cross-cutting and release

| Area | Status | Evidence now | Remaining | Depends on | Gate |
|---|---|---|---|---|---|
| Unified instrument and learning UI | PARTIAL | calculator screen | navigation, typesetting, workspaces as features arrive | P05–P10 | G4 |
| English and Arabic parity | PARTIAL | string parity above | localized diagnostics and explanations for new features; device | each feature, X4 | G7 |
| Accessibility (WCAG 2.2 AA objectives) | NOT TESTED | source semantics | physical qualification | X4 | G7 |
| P12 integrated security and mathematical qualification | PLANNED | threat model, seeded parser tests | MASVS/MASTG, fuzzing, adversarial and mutation tests, privacy audit | release features | G3, G5 |
| P13 performance and device qualification | PLANNED | none | measurements on named devices; API 24 device is missing | X4 | G8, G9 |
| P14 signed artifact | NOT AUTHORIZED | debug APK only | X2, version policy, R8, SBOM, NOTICE, AAB, custody | P12, P13, X6 | G10 |
| P15 Play eligibility | NOT AUTHORIZED | none | privacy policy, Data Safety, listing, testing tracks | P14, X6 | G11 |
| P16 release and maintenance | PLANNED | none | release notes, rollback, maintenance and update procedures | P15 | G11 |

## 9. Work that can proceed without a blocker

1. Done 2026-12-29, review pending: [release runtime SBOM](../release/SBOM-release-runtime.cdx.json), 81 components, all Apache-2.0 ([tool](../../tools/release/README.md)). No shipped artifact carries a NOTICE file; the Apache-2.0 text still has to ship with the app.
2. Source audits for untrue controls, permissions and string parity (G4, G6, G7).
3. Architecture drafts for B2 and P06 for review.

Kotlin source can be written but not compiled or tested while X1 holds. A narrower option exists and is **not authorized**: compile and unit-test only the four pure-Kotlin modules with the already pinned Kotlin 2.1.0 compiler and JUnit 4 jars, without Gradle, the Kotlin Gradle plugin, a daemon or Android. Each jar would be checked against its pin and copied out of the shared cache first. It would give substitute evidence for 535 authored tests, 225 of which have never run. It would not replace any Gradle stage, lint, the Android build or the API 24 scan.
