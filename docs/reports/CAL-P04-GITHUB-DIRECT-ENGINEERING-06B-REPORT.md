# CAL-P04-GITHUB-DIRECT-ENGINEERING-06B — structured exact engine source candidate

**Date:** 2026-12-20 Cairo. **Engineer:** GPT-6.2. **Status:** SOURCE CANDIDATE — independent source review and local compilation/tests NOT RUN. Director response "كمل" immediately following explicit ratification/06B launch request interpreted as authorization of 06B only. 06C/06D and build authority not granted.

## Identities and scope

Launch `5feb43a425ec8af6aa2fe790d05877318b24a943` / `f688b225423d1b389fc3fd782f73ebd43a4435b7`; source `034088caf5be7ba05cb037bc383f5830380119d8` / `dd4d7f6732deabbae6c0071ac2726efa599bcd98`. Commits `18a226c299bccd500ebf0bfd398bfb4e0bdb4607` (contract boundary), `8c3ffbb548eb185e86abb3a6eb4176824ef809bc` (bound parser/evaluation/verifier/adapter and tests), `034088caf5be7ba05cb037bc383f5830380119d8` (contract bounds and compatibility). Complete nontruncated recursive tree and compare verified 25 changed source/test/resource paths, six additions, no deletion; same module graph, Budget/Rational/WorkspaceUnits/ExactArithmetic/VerifierWork, session, screen, storage codec/store, manifest, dependencies/locks/build/legacy untouched. All changes within §10.1 scope; ParseSupport.kt minimal exhaustive case addition; no prior test removed or weakened.

## Implemented source

- Contracts: explicit literal vs bound profile, unchanged CURRENT tuple and separate BOUND tuple; immutable fixed-slot typed exact snapshot with canonical order and duplicate/size/opaque origin validation; origin version/disposition/scope matrix; bound result metadata requires matching versions, premise-relative scope, complete structural/premise records, no duplicate checks or overlong check list; bound success requires nonempty evidence; failures reject evidence; bound traces unavailable. Literal Java entry signatures preserved with overloads.
- Parser: maximal name token, typed BindingReference leaf, original spans/grouping and operator precedence, no textual substitution, no implicit multiplication. Existing literal diagnostics unchanged by default.
- Exact engine: same admission and arithmetic, input charge includes unused premises, source-order binding preflight before arithmetic, one operation per reference, lowered bit cap and cancellation, evidence subset, explicit required/optional trace handling. Independent source walk separately checks spelling/key/raw span including line/column/source identity and grouping; independent rational equation checks original captured premise; coverage matches expected method/operation/span occurrence and canonical/source records. Bound result/failure version factories explicit; optional incomplete check not checked, required incomplete no value, mismatch error.
- App boundary: injected CalculationSnapshot bound profile only, bounded name/evidence scan, exact slot/value/origin equality and checked occurrence source validation; typed diagnostic localization in EN/AR. Production CalculationSessionController unchanged, therefore no actual bound UI route, live bank or persistence claim.

## Tests authored — NOT RUN

| Suite | New methods | Expected runner cases total |
|---|---:|---:|
| contracts | 12 | 80 |
| parser | 6 | 118 |
| exact engine (arithmetic and forgery tests) | 20 | 597 |
| design-system | 0 | 4 + 4 |
| app adapter | 6 | 115 + 115 |
| Total | 44 | 1033 (conditional) |

50 new runner cases if all new methods execute in existing seven JVM tasks (six app methods execute twice). Last actual executor evidence 983 cases at 3a2dd75d79c3915a7b3027f44b6e5d68be2013c3 / 4cde111718b4bd6f753147d1e3ba82347bcc6f26. New tests cover exact thirds, negative powers, wide rational exceeding literal/input text cap, absent vs zero, invalid names/spans, magnitude/operation/workspace limits, optional/required verifier and trace, cancellation, forged wrong slot with same value, wrong leaf, duplicated occurrence, evidence mismatch and literal compatibility. No independent test result or compile claim. GitHub code-search query was incomplete and not used as proof of exhaustive consumers; reviewed targeted source and explicit test helper; local compiler must establish complete integration.

## Next gate and remaining limitations

Independent source reviewer to inspect exact delta and the clarified contract, including source identity, coverage, snapshot/verification accounting and any exhaustive Kotlin/Java consumer. Then separately renewed D-45 guarded local JVM/lint Batch 04; preserve 983 previous cases, expected 1033 not actual. No APK/device/CI/download/expense/local workspace mutation. Do not publish user-facing Ans or memory, activate bound history or alter schema 1. No independent self-acceptance. Actual Android persistence/Handler/lifecycle/accessibility and device remain NOT RUN; physical deferral to P13 and P14 signed smoke retained; full P04 and release remain PARTIAL/NO-GO.
