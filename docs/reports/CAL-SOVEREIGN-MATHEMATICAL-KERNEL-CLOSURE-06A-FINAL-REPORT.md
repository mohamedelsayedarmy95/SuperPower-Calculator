# CAL-SOVEREIGN-MATHEMATICAL-KERNEL-CLOSURE-06A-FINAL — Report

- **Date:** 2026-12-19
- **Executor:** Claude Sonnet 5.5, HIGH effort
- **Scope:** findings A01 and A02 of `docs/reports/MISSION-06A-INDEPENDENT-REVIEW.md`, nothing else
- **Launch:** `1544ad08401397c28cd5c8a8bec95a41e69ee68d`, tree `345a70dbb776bf7af017813d768d9b19b6af245b`
- **Source and tests:** `c6530efcf349b60181be6a721668909f8f4e2390`, tree `1e0f58ca0db2ef800f387ec950755c6563b65b0c`
- **Status:** corrections made with executor evidence. Not independently accepted. P04 not started.

## A01 — workspace reservation lifetime

An envelope of 24 integers of the widest size an operation can build is now held from before the operation until its result is charged or dropped. The table of envelopes and their production values is in `ENGINE_CONTRACT.md` §12.4. The 16,777,216 ceiling, the two slots and every other maximum are unchanged.

| Boundary named by the finding | Change |
|---|---|
| evaluator value array built before its charge | built after it |
| evaluator value built before `retain`; arithmetic intermediates outside the reservation | one envelope around building, charging and storing each node's value; the narrower reservations inside `ExactArithmetic` are gone, so temporaries are not charged a second time (the envelope does overlap the stored value's own charge until it is released) |
| verifier releasing a reservation while cross-products live | one envelope around each value check and the canonical check |
| trace operands built before their charge | charged first; sizing a value holds one integer for its copy |
| renderer factoring, whole division and digit work | one envelope around formatting; writing a decimal holds its own, larger one and four copies of the text |
| parser numeric conversion | decimal conversion holds an envelope; integer literals were already charged first |
| source check stack entries built before their charge | charged first |

Refusal before the work is shown by what the refused work would otherwise have reported: `1/0` ends in `BUDGET_MEMORY` rather than division by zero; a tiny workspace refuses `1/3` as a decimal before factoring would find it non-terminating; a parser test refuses `1.5` while accepting `123`. Known-fit witnesses at half the default workspace still verify.

**Read, not observed by a test:** the order of charge and construction for the value array, trace operands and source-check entries. The factor 24 is a conservative count of what one operation can hold, not a measurement, and no heap claim is made.

## A02 — verifier operation count

Literal reconstruction takes the first digit as it is and counts one multiplication and one addition for each later digit, through the same counted operations as every other check. `123` needs exactly 7 operations and `12.5` exactly 8, tested one below and at the threshold, `OPTIONAL` (`NOT_CHECKED`) and `REQUIRED` (`INCONCLUSIVE`). `1+2` still needs 11. The 9,214 and "under 9,300" statements are removed. The 10,000 limit is unchanged.

## Behaviour changes a consumer will see

1. **Some legal expressions that verified before are now unchecked.** A sum of 1,000 two-digit literals is verified; 1,001 is not. The value is the same and still returned under `OPTIONAL`; `REQUIRED` gives `INCONCLUSIVE`. No mismatch is produced. The 120 differential cases run with `REQUIRED` and all still verify.
2. **Very small workspace budgets no longer run anything.** With default numeric caps a request needs a little over 75,000 units. Callers that lower `maxBitLength` and `maxVerificationBits` need less.
3. Versions: `P03-EXACT-3`, `P03-CONTRACT-3`. Grammar unchanged.

## Test changes

New: `OperationEnvelopeTest` (5), three cases in `VerifierBudgetTest`, one in `ParserBoundaryTest`. Eight of the nine failed against the unfixed code; the ninth is a known-fit witness at lowered caps and passed both before and after.

Changed: `everyStageThatKeepsSomethingIsChargedToTheSameWorkspace` expects the same seven stages but now runs with lowered numeric caps and six additions on the expression. It can see a stage only when that stage raises the peak, and at production caps the verifier's envelope is larger than all that formatting and tracing keep for a short expression. It failed twice while being adjusted (see the log).

## Verification and build record

Commands, times and results: `VERIFICATION_STANDARD.md` §5.7. Final run: 746 math cases, 0 failed, 0 errors, 0 skipped. `:app` tasks were not rerun.

- CVE-2026-53914: the launch extended the offline disposition to this follow-up only; all five runs used the guarded command. Patch/release gate `OPEN`.
- No download: offline, and no file added under `caches/modules-2/files-2.1`.
- Written since preflight: `caches/8.9` 35 files, 15,445,570 bytes; project `build/` directories 311 files, 1,567,940 bytes. **Whole shared cache size: `NOT MEASURED`** — a recursive scan was started, ran past ten minutes and was stopped.
- Free space, bytes: before C 17,524,936,704 / D 92,383,092,736; after C 17,359,826,944 / D 92,380,696,576. The difference is not attributed.
- Legacy files: SHA-256 unchanged. No app, manifest, toolchain, pin or lockfile change. No CI, emulator, APK, device or spending.

## Not proven

Heap behaviour; anything on Android; lint; coverage-guided fuzzing. The 06A observations O-3 and O-4 stand. Grammar correspondence remains argued, not formally proven.
