# CAL-P04-GITHUB-DIRECT-ENGINEERING-02 — typed session calculation history

**Date:** 2026-12-20 Cairo. **Implementer:** GPT-6.2, GitHub source engineering. **Disposition:** SOURCE CANDIDATE — no local compile, test, lint, APK or independent acceptance. Private branch `engineering/p04-direct-batch-01`; accepted main remains 61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0.

## Exact scope

Parent 20c5a6f27fdbfc27b5ea83de5eda1baa095c8e64 / 5d03e4d6d860fab074b5206cfeda779665a34ec7.
Source commit 9077b966f5082960182e67b31cdc04b39bf3b4a1 / 848bafb0a7db020608caef989d9003e63c77f32e.
Eight changed source/test paths:

- app/src/main/java/com/superpowercalculator/app/calculator/SessionCalculationHistory.kt (new)
- app/src/main/java/com/superpowercalculator/app/calculator/CalculationSession.kt
- app/src/main/java/com/superpowercalculator/app/calculator/CalculatorScreen.kt
- app/src/main/java/com/superpowercalculator/app/calculator/CalculatorViewModel.kt
- app/src/main/java/com/superpowercalculator/app/MainActivity.kt
- app/src/main/res/values/strings.xml
- app/src/main/res/values-ar/strings.xml
- app/src/test/java/com/superpowercalculator/app/calculator/CalculationSessionTest.kt

No changes to math modules, design-system, manifests, dependencies, pins, lockfiles, toolchain, legacy, or previous reports. No extra local workspace, tool downloads, CI or device operations. No durable storage implemented in this increment.

## Implemented candidate behavior

- Session history stores at most 100 successful committed exact calculations, newest first. An entry includes stable session-local ID, latest accepted request identity, raw expression, actual immutable Rational from engine result, bounded precomputed display text, representation, verification requirement, historical verification disposition and version tuple. It does not retain engine traces or reconstruct values from formatting. No timestamp is synthesized. The controller publishes immutable list snapshots.
- Admission occurs after current five-field request acceptance, never at dispatch. Failed, busy, canceled or stale results add no entry. Successful format/check recovery refreshes the associated calculation ID; explicit Calculate from a successful result creates a new ID. Failed refresh keeps the last historical success, not a current result. An edit/undo/redo/Clear or recall ends the old association. A later explicit successful evaluation may create a new entry. Eviction removes the oldest entry.
- Recall requires active history view, existing ID and current supported version tuple. It validates raw text through the editor, restores the original representation/check requirement, increments revision even for identical raw text, clears previous calculation/verification authority, cancels old work and retires composition. It requires a new explicit Calculate. Never use historical verification as a current badge.
- Clear session history drops entries and suppresses admission from an already-dispatched calculation, without canceling that calculation or erasing the editor/current result/undo journal. A new explicit dispatch can record again. Session history survives host replacement within the same ViewModel; new session empty, disposal clears history ownership and published list. No claim of memory forensic erasure.
- Native Instrument contextual view, localized EN/AR entry point, bounded expression/result previews with visible preview labels and explicit ellipsis (no split surrogate), Recall, Clear and Back. No copy-as-authority from history, no Ans/Memory/Variables UI. History is explicitly described as session-only, not saved to disk. Layout/keyboard/RTL/semantics remain device-unverified.

Bounds: up to 100 entries × existing 4096 UTF-16 raw input + 8192 UTF-16 display cap, plus bounded 8192-bit rational components and fixed metadata. This is a logical retention cap, not an exact JVM heap guarantee. No IO, serialization or extra worker queue. UI previews cap each field at 160 UTF-16 units plus ellipsis; exact source/value remains in the typed entry. Exact math and BigInteger formatting still belong to the existing worker path.

## Evidence and limitations

Author checked actual parent/tree and exact eight-path delta, API signatures of existing Instrument controls, route/ViewModel/controller and focus restoration wiring, exhaustive known contextual overlay references in app Kotlin files, paired EN/AR string keys/no duplicates, six new JUnit cases and their admission/cap/recall/clear invariants. No independent review or execution. The first transformation attempt stopped on a nonunique source anchor before creating any Git object; the corrected candidate was then authored and read back. No failure was claimed as a runtime test.

Six authored cases cover typed exact value and refresh/deduplication, failure/cancel/stale exclusion, same-text recall preserving required/decimal intent without restoring result authority, clear during active evaluation, capacity/immutable snapshot/host lifecycle, and safe preview truncation. Combined with previous four new undo/redo cases, the branch has ten additional test methods (potentially both variants, not actual runner counts). Historical accepted 879 JVM cases are not qualification of this branch.

## Next

Freeze and qualify a coherent batch locally only under explicit new offline build disposition and independent executor; no self-acceptance or promotion. Next proposed source increment is bounded versioned history codec and corruption rejection, then separately private atomic storage/ordered writer and clear semantics. No persistence/Ans/memory/variables/Arabic-Indic claim until actually implemented and qualified. No Android device operations before deferred integrated gate. Preserve all accepted Instrument and math behavior.
