# P04 — 06D Exact Memory and Variables: Implementation-Ready Specification

**Mission:** CAL-P04-06D-ARCHITECTURAL-FOUNDATION-01 (architecture only; no production source implemented by this document)
**Status:** ARCHITECTURE ACCEPTED WITH PRECISE IMPLEMENTATION CONDITIONS; Director ratified D-1–D-11 and D-11 Alternative A on 2026-12-23. C-01–C-11 binding. Ready for separate coherent source implementation launch; NOT IMPLEMENTED / NOT RUN. P04 PARTIAL; release NO-GO.
**Date:** 2026-12-23 Cairo.
**Baseline (verified by executor before writing):** engineering HEAD `028176e4fa8d59483dd2f617070503014a744e5c` / tree `1435c21411b2897fdbcf563215bf30384854410d` on `engineering/p04-direct-batch-01`; qualified source `feb62fa73b383e5462dbe9637f454c0147b11c2d` / `6c70b21680e18909c8a88dc2b8f3ec0367506425` (1082/1082 host-JVM/lint PASS as reported/reconciled, Batch 07 closed under D-46); protected main `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0` / `9732cad41ebc09024fc87b28b205dd4346c8e7fe`. D-45 remains consumed/expired; the historical missing-renewal governance deviation and initial Batch 07 FAIL are preserved unchanged.
**Normative parents:** `docs/mathematics/P04-STRUCTURED-EXACT-OPERAND-CONTRACT.md` (§§2–5, 10.1–10.3), ADR-0023, `docs/mathematics/ENGINE_CONTRACT.md`. This specification resolves the remaining 06D design space inside those parents; it does not change their semantics before ratification (§17).

---

## 1. Verified baseline and source findings

Findings below were recovered by direct inspection of HEAD `028176e…`. Line references are to that tree.

### 1.1 What already exists and is reused unchanged

| Component | Actual current behavior (verified) |
|---|---|
| Bound grammar | `Lexer.kt:102` emits a NAME token only when the maximal run maps via `BindingSlot.fromSpelling` (≤3 chars); `TreeBuilder.kt:56` builds `Expr.BindingReference`. Names: `Ans`, `Mem`, `A`–`Z` (`ExactBindingSnapshot.kt:4-8`, 28 slots, canonical ordinal order). |
| Binding contract | `ExactBindingSnapshot.of` (lines 75-84): ≤28, duplicate-slot rejection, defensive fixed array, absence distinct from zero (`operator get` returns `null`). `BindingOrigin` (22-43): bounded opaque ASCII `sourceId` (1–64), and the triple rule — `(VERIFIED_EXACT + profile checked scope)` or `(NOT_CHECKED + NONE)` with `versions ∈ {CURRENT, BOUND}`. `ExactBinding` (46-50) currently has **no init block**. |
| Engine bound path | `ExactEngine.kt:98-99` charges the snapshot (`chargeBindings`, 167-185: fixed table + every populated slot incl. unused, overflow-safe); `203-205` missing referenced slot → `SEM_MISSING_BINDING`; referenced-only evidence snapshot (191ff); REQUIRED+unchecked → no value. The engine **never branches on `BindingOriginKind`** (grep-verified across `math/contracts` + `math/engine-exact` main sources: kind is carried descriptively only). |
| Adapter bound path | `ExactEngineAdapter.matchesBindingEvidence` (514-562): bounded token scan of the authored expression; rejects name tokens >3 chars, slots not supplied, evidence ≠ supplied bindings, wrong-span `BOUND_OPERAND` checks. `isGenuineFullExpressionCheck` (496-507) + REQUIRED gate (432-434: unverified → `mapInconclusive`). Trust limit R2 retained: adapter validates premise occurrences, not every arithmetic node independently. |
| Session (06C) | Single main-thread owner `CalculationSessionController`. `liveAns: CapturedAns?` (289) is the only live slot. `CapturedAns` (137-149): `internal` constructor + `@ConsistentCopyVisibility`, requires `slot == ANS`, display text ≤ `Budget.MAX_RESULT_UNITS`, worker-precomputed. `CapturedInput` (156-170) carries only that one Ans into `ExactBindingSnapshot`. Ans mint site (910-922): first current deliberate non-replay acceptance only. `matchesAcceptedResult` (1013-1021): BOUND acceptance requires captured Ans present and evidence size 1 equal to it. Five-field identity `(sessionId, hostEpoch, revision, requestId, sourceId)` (`RequestIdentity`, adapter 52-82) + `logical === calculation` + `bindings === snapshot.bindings` reference check (867-876). Persistence exclusion gates at dispatch permit (802-804) and pre-publish recheck (951-957). `BoundedCalculationExecutor` (36-74): 2 workers, `SynchronousQueue`, `AbortPolicy`, zero queue. Synchronous-publish reentrancy handled at 822-823/832-833. `dispose()` (674-691) clears Ans/history/journal and shuts dispatcher. |
| History/editor/UI | `SessionCalculationHistory` (max 100) stores `capturedAns` frozen premise (14-26, 54). `KeypadKey.ANS` exists outside the fixed grid (`ExpressionEdit.kt:92`); session gates it on `liveAns != null` (314); Screen renders Ans action + session-only/unavailable text + `CapturedAnsDisclosure` (`CalculatorScreen.kt:1452-1467, 1934-1963`). `CalculatorViewModel` (19-25, 43-95) is a thin passthrough over the controller with the real adapter + production executor; `onCleared()` disposes. EN/AR Ans strings exist (`strings.xml` `calc_ans_*`, `rules_ans_*`); `rules_ans_body` today truthfully says memory/variables are "not available yet" — 06D implementation must update it. |

### 1.2 Proven current boundary (the 06D starting defect of scope, not a security defect)

**F-1 (proven, by inspection):** the production session bound route supports **Ans only**. A bound expression referencing `Mem` or `A`–`Z` (even with a valid engine snapshot) cannot be accepted: `CapturedInput` carries at most Ans, and `matchesAcceptedResult` (1017-1019) returns false (`false` → `INTERNAL_ERROR` failure) whenever captured Ans is absent or evidence ≠ {Ans}. This is the deliberate 06C boundary recorded in the contracts; 06D removes it by generalizing capture (§3) and acceptance (§5). No user-visible Mem/variable control exists today, so no user is currently misled.

**F-2 (proven, test-matrix hazard):** `BoundContractTest.originMatrixRejectsUnsupportedVersionsDispositionsAndScopes` (line 116) iterates **all** `BindingOriginKind.entries` and asserts every `(VERIFIED_EXACT + checked scope)` combination is constructible. Adding a third kind without tightening `BindingOrigin` would silently permit a `VERIFIED_EXACT` zero-baseline origin. The contract change in §6 therefore includes a mandatory update to this test's expectation for the new kind only.

No other proven production defect relevant to 06D was found in the inspected wiring. In particular: no route exists today by which a stored/historical value, preview text, or forged origin populates a live slot (consistent with prior R2/R3 dispositions); `MathResult.Exact` construction already rejects FAILED/INCONCLUSIVE dispositions (prior finding, retained).

---

## 2. Mathematical contracts (frozen for 06D)

Unchanged: version tuples (`CURRENT` = P03 literal, `BOUND` = `P04-CONTRACT-1 / P04-EBNF-1 / P04-EXACT-1`, `ContractVersions.kt:17-21`); grammar incl. NAME atoms and no implicit multiplication/assignment; resource budgets (4096 UTF-16 input, 8192-bit components, 10 000 ops, workspace accounting incl. charging **all populated snapshot slots**, `ExactEngine.kt:167-185`); bound trace policy (NONE only in practice); verification semantics — REQUIRED means independent verification of the current expression *relative to captured premises*, never proof of premise derivation; scope `FULL_EXPRESSION_WITH_BINDINGS` distinct from literal `FULL_EXPRESSION`; `SEM_MISSING_BINDING` for ordinary references to absent slots.

The **only** contract change proposed by 06D is the zero-baseline origin kind (§6), confined to `math/contracts`. Parser, evaluator, verifier, source correspondence, and engine factories require **zero changes** (justification in §6.3/§14).

---

## 3. Live value bank model

### 3.1 Placement and ownership

New internal type `LiveValueBank` in `app/src/main/java/com/superpowercalculator/app/calculator/LiveValueBank.kt`, owned as a private field of `CalculationSessionController` (the existing single main-thread owner). No singleton, no ViewModel-side second owner, no `SavedStateHandle`, no persistence. The worker thread never touches the bank: dispatch receives an immutable `ExactBindingSnapshot` copy built on the main thread (same discipline as today's `liveAns` capture at `liveInput`, 767-770).

The bank is `internal` to the app module. Kotlin visibility is **not** a security boundary (§4.3); closure comes from the controller being the only production caller of its mutators.

### 3.2 Entry types: preserve specialized `CapturedAns`; introduce internal `CapturedValue`

Preserve existing `CapturedAns` class, internal constructor, `@ConsistentCopyVisibility`, value equality/hash/copy and `binding.slot == ANS` invariant. `AnsSessionTest.internalCapturedAnsCopyPreservesValueSemanticsAndValidatesEveryNewInstance` explicitly requires a MEM copy to throw; typealias generalization would break the accepted baseline. Use separate internal `CapturedValue(binding, displayText)` for bank entries with immutable binding and nonempty display bounded by `Budget.MAX_RESULT_UNITS`; reject EMPTY_MEMORY_ZERO_BASELINE in live/frozen entries. Preserve existing typed `CapturedAns?` UI/history compatibility projection and constructor/property/copy behavior. Derive it only from actual ANS entries using validated constructor; conversion is representation, not minting. Worker-precomputed text only. Existing assertions unchanged.

### 3.3 Bank state and generations

```text
slots:            Array<CapturedValue?>        // size 28, index = BindingSlot.ordinal; null = missing (≠ zero)
slotGenerations:  LongArray                     // size 28, start 0; +1 on every put/clear of that slot
bankGeneration:   Long                          // start 0; +1 on every put/clear/reset (any slot)
```

- **Snapshot creation:** `snapshotBindings(): ExactBindingSnapshot` builds `ExactBindingSnapshot.of(*populated)` in ordinal order (O(28); the snapshot defensively copies references — `Rational`/`BindingOrigin` are immutable, so sharing is safe). Called only at deliberate-dispatch capture and at memory-action capture.
- **Mutation permission:** only controller mint sites (§4.1) call `put`/`clearSlot`/`reset`. Bank mutators are `internal` and documented controller-only.
- **Clear:** `clearSlot(slot)` sets entry null and bumps that slot's generation and bank generation. Clearing an already-missing slot is a no-op for value but still bumps generations? **Decision: no-op entirely** (return false, no generation change, no announcement) — prevents generation churn from redundant taps invalidating unrelated in-flight work. (UI disables MC/clear for missing slots anyway, §11.)
- **Reset:** `reset()` nulls all slots, bumps every populated slot generation and bank generation. Called only from `dispose()` (extends today's `liveAns = null`, 681). Ordinary `onClear()` (draft clear) does **not** reset the bank — Ans-survives-clear semantics (06C) generalize to all slots.
- **Lifecycle:** bank lives and dies with the controller. Process death = new controller = empty bank. Host stop/replacement (`onHostStoppedOrReplaced`) does **not** clear the bank (today's Ans survives it; only in-flight work retires).
- **Memory accounting:** 28 live entries maximum, each ≤2×1024 component bytes plus ≤2×`Budget.MAX_RESULT_UNITS` display bytes (UTF-16 code units) and bounded origin metadata before overhead. Not a heap/PSS guarantee. Session history retains only referenced entries (100×28 maximum), no parent-result graphs or entire live bank per historical entry; current and in-flight snapshots bounded per parent §5.
- **Stale-action rejection:** capture and compare slot/bank generations; any effective explicit slot mutation retires outstanding dependent work. Generation increments must be checked before mutation, never wrap or partially update. Missing-slot clear no-op; automatic Ans mint exempt from invalidating just-accepted result. Logical invalidation and retained visible-result authority follow D-11.

### 3.4 Generalized capture (`CapturedInput`)

`CapturedInput(expression, profile, ans)` is replaced by:

```text
CapturedInput(
  expression: String,
  profile: ExactRequestProfile,
  snapshot: ExactBindingSnapshot?,        // BOUND only; null for LITERAL
  capturedValues: List<CapturedValue>,    // display/disclosure values actually captured (live or frozen)
)
```

- LITERAL: `snapshot == null`, `capturedValues` empty (mirrors today's init invariant 161-163).
- Live deliberate BOUND: capture all populated entries under existing workspace charging rule and immutable display entries corresponding to snapshot bindings. At successful acceptance, history/disclosure retain only referenced entries from validated evidence, canonical order; no live reread or second parser.
- Frozen replay BOUND: `snapshot`/`capturedValues` copied from the history entry (§10), never re-read from the live bank.

`LogicalCalculation`, five-field identity, and the `bindings === snapshot.bindings` reference check (870) are preserved verbatim against the generalized snapshot.

---

## 4. Authority and provenance rules

### 4.1 Closed minting sites (exhaustive)

| # | Site | Slot | Value source | Origin written |
|---|---|---|---|---|
| 1 | First current deliberate Exact acceptance in `onWorkerCompleted` (existing 910-922, generalized) | Ans | accepted worker `Rational` | `ACCEPTED_RESULT`, sourceId = accepted request `sourceId`, triple = result verification triple |
| 2 | Explicit MS action (`onMemoryStore`) | Mem | current visible accepted result's `Rational` | `EXPLICIT_STORE_ACTION`, sourceId = visible result identity `sourceId`, triple preserved |
| 3 | Current successful REQUIRED internal M+/M− acceptance (§8) | Mem | accepted internal worker `Rational` | `EXPLICIT_STORE_ACTION`, sourceId = memory-action request `sourceId`, triple = internal result triple (`BOUND/VERIFIED_EXACT/FULL_EXPRESSION_WITH_BINDINGS`) |
| 4 | Explicit variable store (`onVariableStore(slot)`) | A–Z | current visible accepted result's `Rational` | as #2, with selected slot |

Clears (`onMemoryClear`, `onVariableClear`) remove slots. **No other path may create or promote a live slot**: not history recall/replay (replay success mints nothing, §10), not representation/check refresh of an accepted result, not retry/optional-check recovery of an already-accepted intent (first-acceptance rule of §10.2 of the parent contract applies unchanged to Ans; sites #2–#4 require a *visible* accepted result, which a refresh produces only as the same already-counted acceptance), not copy/clipboard, not stored-history decode, not editor text, and not any public constructor called outside these sites.

Ans auto-mint (#1) remains exempt from retiring outstanding work: it executes inside `onWorkerCompleted` for the still-current identity, after acceptance and before publish, when by construction (single `activeIdentity`, dispatch retires predecessors at 779) no other work is in flight. It bumps ANS slot generation + bank generation like any `put`.

### 4.2 Store capture rule

Sites #2/#4 (and the A-premise of #3) require idle, controller-owned accepted visible Exact, matching session and revision, and full captured RequestIdentity equality; any delayed event carrying expected identity must match all five fields. A host-retained committed result may keep its original epoch; do not relabel it. Enforce D-11 bank-mutation authority policy. Preserve actual verification triple; never use display text, stored observations or Ans lookup as authority. Fresh accepted replay may be explicitly stored.

Action-local A premise (§8) uses origin `EXPLICIT_STORE_ACTION` with the visible result's `sourceId` and triple — the §10.1 store-action rule ("preserves the copied source result's triple; it is not a new mathematical check").

### 4.3 Trust boundary (honest statement)

`BindingOrigin`/`ExactBinding` are public descriptive data classes (R3 retained): any caller who can construct a `ComputationRequest` can fabricate a premise with a forged origin, and the engine will correctly verify arithmetic *relative to that premise*. 06D does **not** claim cryptographic authentication. The application boundary is procedural and closed: (a) production wiring constructs the engine only via `RealExactEngineAdapter` in `CalculatorViewModel` (19-25); (b) the only production callers of bank mutators are the four mint sites above; (c) test injection (`CalculatorEngine` seam, dispatcher seams) is separate from production entry points; (d) acceptance re-validation (§5) fails closed on any evidence/snapshot mismatch. A hand-built result can still forge checked metadata *outside* the trusted engine boundary — documented limitation R2/R3, unchanged by 06D, and the reason acceptance checks mirror (not replace) engine evidence.

Alternate-route elimination checklist for implementation review: grep-verifiable absence of `LiveValueBank` mutation callers outside §4.1 sites; `HistoryCodec`/`StoredHistoryRecord` never consulted for bank population; `onRecallStoredHistory` path unchanged (expression/options only).

---

## 5. Generalized acceptance validation

`matchesAcceptedResult` BOUND branch (1015-1020) is generalized from "evidence == {captured Ans}" to:

1. `evidence != null`, `evidence.size ≥ 1` (already required by `ResultMetadata` for EXACT bound, MathResult.kt:77);
2. for every evidence entry: `capturedSnapshot[entry.slot] == entry` (exact `ExactBinding` equality — value **and** origin; same-value/wrong-slot-or-origin is rejected, preserving the 06B falsifier);
3. no evidence slot absent from the captured snapshot.

Ordinary-purpose acceptance explicitly rejects any EMPTY_MEMORY_ZERO_BASELINE evidence or captured entry, independently of equality checks. Exactness of the referenced set (no missing referenced slot, no token-scan false positives) remains the adapter's `matchesBindingEvidence` job (514-562); the session check is defense-in-depth mirroring, explicitly **not** a second independent proof (R2). LITERAL branch unchanged (`bindingEvidence == null`). For memory-action snapshots, §8.3 applies this same rule plus action-identity/generation checks.

---

## 6. Zero-baseline origin proposal (`EMPTY_MEMORY_ZERO_BASELINE`)

### 6.1 Required representation

Exactly one new enum entry and two init clauses, all in `math/contracts/ExactBindingSnapshot.kt`:

```kotlin
enum class BindingOriginKind { ACCEPTED_RESULT, EXPLICIT_STORE_ACTION, EMPTY_MEMORY_ZERO_BASELINE }
```

`BindingOrigin.init` — add, before/independent of the existing general triple rule:

```kotlin
if (kind == BindingOriginKind.EMPTY_MEMORY_ZERO_BASELINE) {
    require(versions == ContractVersions.BOUND &&
        disposition == VerificationDisposition.NOT_CHECKED &&
        scope == VerificationScope.NONE) { "zero-baseline origin is bound/unchecked only" }
}
```

`ExactBinding` — add an init block (today none exists, lines 46-50):

```kotlin
init {
    if (origin.kind == BindingOriginKind.EMPTY_MEMORY_ZERO_BASELINE) {
        require(slot == BindingSlot.MEM && value == Rational.ZERO) {
            "zero-baseline premise is canonical 0/1 in Mem only"
        }
    }
}
```

(`Rational.ZERO` is `0/1`, `Rational.kt:47`; `Rational` canonicalizes on construction, so equality with `ZERO` admits exactly canonical zero.)

The resulting tuple for a synthesized premise is fixed: slot `MEM`, value `0/1`, kind `EMPTY_MEMORY_ZERO_BASELINE`, `sourceId` = current memory-action request `sourceId` (format `s…-e…-r…-q…`, ≤64 ASCII — passes `BindingOrigin` init 30-32), versions `BOUND` (`P04-CONTRACT-1/P04-EBNF-1/P04-EXACT-1`), disposition `NOT_CHECKED`, scope `NONE`. No prior-result provenance is fabricated; no verification of the origin is implied (the *current* M+/M− expression is still REQUIRED-verified relative to premises, §8).

### 6.2 Invariant analysis against existing constructors

- The general `BindingOrigin` triple rule (38-41) already admits `(BOUND, NOT_CHECKED, NONE)` for any kind; the new clause **tightens** the zero-baseline kind to that single combination, making `(VERIFIED_EXACT, FULL_EXPRESSION_WITH_BINDINGS)` zero-baseline origins unconstructable. Existing kinds' constructibility is unchanged.
- `ExactBindingSnapshot.of` needs no change: duplicate/capacity logic is kind-agnostic; a zero-baseline premise is just the MEM entry of the request-local snapshot.
- `VerificationRecord`/`ResultMetadata` invariants (bound ⇒ scope ≠ FULL_EXPRESSION, NOT_CHECKED ⇒ NONE) are untouched: the premise origin describes the *premise*, while the computation's own verification record is produced by the engine as today.
- Engine/verifier/adapter: no kind-based branching exists (grep-verified, §1.1), so evidence automatically carries the new origin verbatim (`referencedBindings`, adapter evidence equality). Workspace charging is kind-agnostic (origin strings charged by length, `ExactEngine.kt:184-185`).
- Session ordinary path: the bank snapshot simply **omits** absent Mem; engine then raises `SEM_MISSING_BINDING` (203-205) and the adapter maps it to the existing localized `SEM_MISSING_BINDING` key. Synthesis exists **only** in the memory-action builder (§8.1), the sole production constructor of this kind. (Contract-level constructibility by arbitrary callers is the retained R3 descriptive boundary, §4.3 — same status as forging `ACCEPTED_RESULT` origins at the engine boundary today.)

### 6.3 Rejected alternatives

| Alternative | Why rejected |
|---|---|
| Reuse `EXPLICIT_STORE_ACTION` with value 0 and a fabricated sourceId | Fabricates a store event that never happened; destroys the audit distinction §10.3 requires. |
| Reuse `ACCEPTED_RESULT` with zero | Fabricates a prior accepted calculation, implying provenance and possibly a checked triple that do not exist. |
| Engine-level "missing Mem = 0" default | Violates the established missing-binding contract for ordinary expressions; hidden substitution. |
| Require MS before first M+/M− | Changes §10.3 semantics; forces a meaningless user step; empty-memory M+ is a defined calculator operation (0 + A). |
| UI-layer zero (insert `0` into draft) | Display-text arithmetic — the exact failure mode (F-013 legacy) this architecture exists to prevent. |

### 6.4 Acceptance criteria (contract level; all EXPECTED/NOT RUN until implementation qualification)

1. `BindingOrigin(EMPTY_MEMORY_ZERO_BASELINE, id, BOUND, NOT_CHECKED, NONE)` constructs; every other disposition/scope/versions combination for this kind throws (updated origin-matrix test, F-2).
2. `ExactBinding(MEM, Rational.ZERO, zeroOrigin)` constructs inside a snapshot; `ExactBinding(MEM, 1/3, zeroOrigin)`, `ExactBinding(ANS/A, Rational.ZERO, zeroOrigin)` throw.
3. Ordinary kinds unchanged: full pre-existing origin matrix for `ACCEPTED_RESULT`/`EXPLICIT_STORE_ACTION` passes byte-identical expectations.
4. Engine: bound request `{MEM: zero-baseline, A: 5}` on `Mem+A` → 5, `Mem-A` → −5, REQUIRED-verified with scope `FULL_EXPRESSION_WITH_BINDINGS`; ordinary request referencing absent Mem → `SEM_MISSING_BINDING`, no value.
5. No other contract file changes; `Rational`, `Budget`, `WorkspaceUnits` untouched.

**This mission does not activate the kind in any source.** Activation occurs only in the future implementation mission under §16 ordering (contract commit first).

---

## 7. Action identity model

Existing identities are preserved; two tags are added:

- `RequestIdentity` (5-field) — unchanged; every dispatch (ordinary or memory) mints a fresh one via `nextRequestId++` and `revision`/`hostEpoch` capture, exactly as `dispatchEvaluation` does today (781-787).
- `LogicalCalculation` (ordinary deliberate intent) — unchanged.
- **Memory action identity:** a controller-private record created per M+/M− press:

```text
MemoryAction(
  actionId: Long,                       // nextEventId-family monotonic
  operation: ADD | SUBTRACT,
  visibleIdentity: RequestIdentity,     // identity of the captured visible Exact result
  visibleResult: AcceptedExactResult,   // retained privately for outcome restoration (§8.4)
  memGeneration: Long,                  // actual MEM generation, even when absent
  memPresent: Boolean,
  bankGeneration: Long,                 // coarse check at commit
  capturedABinding: ExactBinding,       // action-local A premise (§8.1)
  capturedMemBinding: ExactBinding,     // populated MEM binding OR synthesized zero-baseline (§6.1)
)
```

Absent-Mem generation: use `slotGenerations[MEM]` value at capture (generations exist even for missing slots — they count past put/clear cycles). Commit requires: still absent (`memPresent == false` ⇒ bank slot still null) **and** generation unchanged. This makes "someone stored then cleared Mem during flight" correctly stale (generation advanced twice).

- **Dispatch purpose tag:** `CalculationSnapshot` gains `purpose: DispatchPurpose = DispatchPurpose.ORDINARY` (default preserves source compatibility for existing constructors/tests). `DispatchPurpose` is a sealed type in `ExactEngineAdapter.kt` beside `CalculationSnapshot`: `object Ordinary` / `data class Memory(actionId: Long, operation: MemoryOperation)`. The snapshot — not mutable controller fields alone — carries the tag onto the worker and back, so completion routing survives listener reentrancy.
- **Outcome tag:** `CalculationOutcome.Running` gains `memoryActionId: Long? = null` (defaulted) so the UI can distinguish "calculating…" from "updating memory…" and disable the correct controls (§11). Existing constructions (session-only producer; tests pattern-match) remain source-compatible.

One logical dispatcher is retained (§9): ordinary and memory requests share `activeIdentity`/`activeToken` and the single `BoundedCalculationExecutor`. Justification in §9.1.

---

## 8. Memory arithmetic (M+ / M−)

### 8.1 Authored request (no generated arithmetic)

On a deliberate M+ or M− press, the controller (main thread):

1. Guards: not disposed; outcome is `Exact` (a current visible accepted result exists — §4.2 identity checks); no work running (`activeIdentity == null`); the memory-action record slot is empty (single-flight, §9).
2. Captures `visibleResult`, builds premises:
   - A-premise: `ExactBinding(BindingSlot.A, visibleResult.engineResult.value.rational, BindingOrigin(EXPLICIT_STORE_ACTION, visibleResult.identity.sourceId, …visible triple…))` — action-local; never the user's live A slot (the bank's A entry is neither read nor written).
   - Mem-premise: bank MEM binding if present; otherwise the §6.1 zero-baseline binding with `sourceId` = the to-be-minted action request `sourceId`.
3. Builds request-local snapshot `ExactBindingSnapshot.of(memPremise, Apremise)` (canonical ordinal order MEM < A). Expression is the fixed authored constant `"Mem+A"` or `"Mem-A"` (ASCII hyphen-minus; `Lexer.kt:126` accepts `'-'` and U+2212; adapter token scan sees exactly slots {MEM, A}).
4. Dispatches through the generalized dispatch path (§9.2): profile `BOUND`, representation `FRACTION`, verification `REQUIRED`, trace `NONE` (adapter already forces NONE, 297), existing `budgetProvider()` budget, fresh `RequestIdentity`, purpose tag `Memory(actionId, op)`. **No history admission, no persistence permit** (`activeHistoryRequest = null`, permit stays null — BOUND already forces null permit at 802-804; history recording is bypassed by purpose routing §8.3).

### 8.2 What it must never do

Never concatenate displayed/numeric strings; never mutate Ans, user A–Z, draft, or ordinary history; never downgrade REQUIRED (adapter: REQUIRED + not-genuinely-checked ⇒ `INCONCLUSIVE` failure mapping, 432-434 — the memory path treats that as failure, Mem unchanged, §8.4); never retry hiddenly; never show the internal expression as the user's draft.

### 8.3 Completion routing and commit rule

`onWorkerCompleted` first establishes ownership against the controller's submitted request/snapshot and active identity, not merely identity claimed in worker data, then classifies by admitted purpose:

- **ORDINARY:** existing path unchanged, except Ans mint writes through the bank (§4.1 #1) and acceptance uses §5.
- **MEMORY:** for the still-current owned callback, commit **iff all** checks pass. An owned terminal callback with invalid result/purpose/evidence or failed commit guards must settle without mutation; retired/foreign/duplicate callbacks must never settle newer work (§8.4):
  1. not disposed; `pendingMemoryAction` present with matching `actionId`;
  2. `activeIdentity == snapshot.identity`, outcome is `Running` with matching `memoryActionId`, session/hostEpoch/revision/sourceId all match (same 5-field discipline as 867-876);
  3. Compare full captured visible identity and controller-owned admission to the immutable accepted result retained by this action, not to Running's memory request identity. Ordinary logical intent has not been replaced. No relabeling; subsequent reuse subject to D-11.
  4. bank checks: MEM generation == captured `memGeneration`, `bankGeneration` == captured (any bank mutation during flight bumps bank generation and retires the action first — §9 — so this re-check is defense-in-depth), and slot presence matches `memPresent`;
  5. worker outcome is `Exact`; `matchesAcceptedResult`-equivalent memory validation passes: identity/representation(FRACTION)/requirement(REQUIRED) match snapshot; versions `BOUND`; disposition `VERIFIED_EXACT`; scope `FULL_EXPRESSION_WITH_BINDINGS` (REQUIRED already guarantees checked-or-inconclusive at the adapter, but the session re-asserts — fail-closed on metadata inconsistency, §10.2 discipline);
  6. evidence == exactly `{MEM: capturedMemBinding, A: capturedABinding}` (values **and** origins); canonical result text ≤ `Budget.MAX_RESULT_UNITS` (adapter already enforces, 442-450).
  
  On commit: `bank.put(CapturedValue(ExactBinding(MEM, resultRational, BindingOrigin(EXPLICIT_STORE_ACTION, snapshot.identity.sourceId, resultTriple)), displayText = accepted.display.canonicalText))` — one atomic main-thread transition (slot+banks generations bump together), **then** publish restored visible outcome with memory-success announcement (§8.4). Ans, A–Z, draft, history untouched. No ordinary history entry is created for the internal computation.

### 8.4 Failure/cancellation/busy semantics and outcome restoration

The pending record retains the previously committed visible result while Running temporarily replaces the outcome. For a terminal callback owned by the current action, clear active token/identity, pending record, admission/permit exactly once before publish; success commits Mem first, invalid result/failure settles without mutation and restores prior Exact if draft/session valid, otherwise Editing/Empty. Retired/foreign/duplicate callback drops without touching newer work. Cancel/host/clear/edit paths capture restoration payload before retirement clears pending state. Host-stop bumps epoch and restores committed display, not worker authority. Restored display alone does not authorize store/retry (D-11).

| Terminal condition | Mem | Outcome published | Announcement | Retry affordance |
|---|---|---|---|---|
| Success (§8.3 all checks) | committed (new binding) | `Exact(visibleResult)` (unchanged identity) | `MEMORY_UPDATED` | — (deliberate re-press for another M±) |
| Verification failure/inconclusive, arithmetic error, resource limit, internal mismatch | unchanged | `Exact(visibleResult)` | `MEMORY_FAILED` (+ existing localized diagnostic where the adapter produced one) | none automatic; ordinary `onRetry` unavailable (outcome is Exact) |
| Busy (dispatcher refuses) | unchanged | `Exact(visibleResult)` | `BUSY` (existing kind) or `MEMORY_FAILED` | none |
| User cancel (`onCancel` while memory Running) | unchanged | `Exact(visibleResult)` | `CANCELLED` (existing) | none |
| Owned current terminal callback with invalid result/identity metadata, evidence or generation | unchanged | settle once; restore valid prior Exact or Editing/Empty | `MEMORY_FAILED` | none |
| Late/foreign/duplicate after retirement or replacement | unchanged | drop, never clear newer active work | none | — |
| Host stop / dispose during flight | unchanged (dispose additionally resets bank) | host-stop: restored `Exact` (§9 row); dispose: terminal empty state | none on host-stop | — |

Rationale for restoring `Exact` instead of publishing a `Failure` outcome: the failed operation is a *memory action*, not the user's calculation; converting it into a calculation `Failure` would destroy the visible result, offer wrong recovery actions (fraction/check retry), and violate "separation between action status and ordinary calculation results" (§11). Announcement + `editorNotice`-style feedback carries the failure; the visible result and draft are untouched. This is a ratification decision (§17, D-4).

---

## 9. Concurrency, lifecycle, and state-transition behavior

### 9.1 One dispatcher (decision)

Ordinary and memory requests **share** the existing single `BoundedCalculationExecutor` (2 workers, `SynchronousQueue`, `AbortPolicy`) and the controller's single `activeIdentity`/`activeToken` pair. Justification: latest-wins publication, host-epoch/revision staleness, and retire-on-mutation semantics are defined over one active slot today; a second dispatcher would introduce a second completion order and a second stale-check domain for zero benefit (memory arithmetic is rare and short; busy is already a truthful, handled outcome). No queues are introduced (`SynchronousQueue` refusal ⇒ Busy, never caller-runs, never unbounded buffering).

### 9.2 Generalized dispatch

`dispatchEvaluation` gains a purpose-aware internal path (existing ordinary callers unchanged): it retires prior in-flight work, mints identity, publishes `Running` (with `memoryActionId` for memory purpose), re-checks post-publish reentrancy (existing 822-823 pattern — a listener may cancel/edit during synchronous publish; memory path must apply the identical check before submit and clear `pendingMemoryAction` if retired), submits, and maps refusal to Busy (memory Busy restores per §8.4). Synchronous-dispatcher test seams (manual/manual-inline dispatchers as in `AnsSessionTest.Harness`) may complete the worker inline during `submit`; completion must be safe reentrantly (pending record cleared exactly once; duplicate completion dropped by `activeIdentity` mismatch — existing discipline).

`retireInFlight(reason)` clears pending memory state and active identity/token/admission/permit. Capture restoration payload before retiring when needed; edit/clear/supersession publish own valid state. Generalized dispatch retires predecessor before installing new pending record, mints identity before synthesizing zero origin, installs pending state before publish, and rechecks after notification/inline completion. Never leave Running with no active owner.

### 9.3 Transition table

Legend: **Admit** = action proceeds; **Reject** = no-op with specified feedback; **Retire** = in-flight work cancelled + identity invalidated (late completions dropped). "Visible" = current `Exact` outcome result.

| # | Event (state) | Decision | Cancellation / generation checks | Permitted mutation | Feedback | History |
|---|---|---|---|---|---|---|
| 1 | Ordinary Calculate pressed while ordinary work running | Reject (existing `canCalculate` false) | — | none | none (button disabled) | none |
| 2 | M+/M− pressed while ordinary work running | Reject | — | none | `MEMORY_FAILED`/unavailable reason (§11: controls disabled while running) | none |
| 3 | M+/M− pressed, work idle, visible Exact present | **Admit** | capture §7 record incl. MEM + bank generations | none until commit | Running(memory) status | none |
| 4 | M+/M− pressed again while memory flight running | Reject (single-flight) | — | none | disabled control | none |
| 5 | MS / variable-store pressed while any work running | Reject (no visible Exact outcome exists while Running) | — | none | disabled | none |
| 6 | MS / variable-store pressed, idle + visible Exact | **Admit** (synchronous, no dispatch) | session+revision identity guard (§4.2) | bank put (site #2/#4); slot+bank gen bump; **retires nothing** (nothing in flight by construction: idle) | store announcement (§11) | none (no history entry) |
| 7 | MC / variable Clear while work pending | Admit populated clear + retire; missing clear no-op | validate generation increments before mutation; retain restoration payload before retirement | clear only selected slot; invalidate old logical authority | memory flight: restore previously committed visible Exact if same valid draft/session (otherwise Editing/Empty), no worker authority; ordinary flight: Editing/Empty. Clear announcement + visible status; no stale callback publication | none |
| 8 | Editor mutation (keypad/IME/paste/undo/redo) during ordinary flight | existing behavior (Retire) | as today | draft/journal only | existing | logical discarded (existing) |
| 9 | Editor mutation during memory flight | **Admit + Retire memory** | same retire; pendingMemoryAction cleared; revision bump makes late completion stale twice over | draft/journal only; visible Exact replaced by today's edit outcome (Editing) — the captured visible result is **not** restored after an edit | existing editor announcements | none for memory action |
| 10 | Representation / RequireCheck / OptionalCheck / Retry pressed during memory flight | Reject (`isRunning` gates 416/443/466/480) | — | none | disabled | none |
| 11 | Those pressed during ordinary flight | existing behavior | — | — | — | — |
| 12 | History recall/replay opened during memory flight | Open overlay allowed (no retire); **recall execution** goes through `restoreEditedDraft` ⇒ Retire memory | as #9 | frozen replay intent set | existing replay disclosures | replay is ordinary-purpose |
| 13 | History recall during ordinary flight | existing (Retire via restoreEditedDraft) | — | — | — | — |
| 14 | Variable mutation (store/clear) during memory flight | Store: Reject (no visible Exact — outcome Running). Clear: row 7 | gen bumps | per row 6/7 | per row 6/7 | none |
| 15 | User Cancel during memory flight | **Admit** (existing `onCancel` sees Running) | retire incl. pendingMemoryAction | none to bank | CANCELLED; outcome restored to visible Exact (§8.4) | none |
| 16 | User Cancel during ordinary flight | existing | — | — | — | — |
| 17 | Host stop/replacement during ordinary flight | existing (Retire; Editing/Empty) | hostEpoch bump | none | none | existing |
| 18 | Host stop/replacement during memory flight | **Admit + Retire memory; restore visible Exact** (draft unchanged, result was already committed before dispatch — honors 523-524 intent; ratification D-5) | hostEpoch bump; late completion dropped | none to bank | none | none |
| 19 | Host stop while idle | existing | epoch bump | bank **retained** | none | retained |
| 20 | Controller dispose (any state) | Retire all; `bank.reset()`; dispatcher shutdown (existing 674-691 extended) | disposed flag first | bank cleared in memory only | terminal empty state (existing) | cleared (existing) |
| 21 | Delayed/duplicate completion (any purpose) | Drop silently | identity + active + generation checks (§8.3) | none | none | none |
| 22 | Listener reentrancy during publish (edit/cancel/clear/store from callback) | handled by existing active-identity re-checks; memory commit happens **before** its publish, so a listener reacting afterwards acts on committed state as a new deliberate action | post-publish recheck before submit (822-823 pattern) and before persistence (existing) | per reacting action | per reacting action | existing gates |
| 23 | Synchronous dispatcher completes inline during submit | Admit path completes reentrantly; `pendingMemoryAction` cleared exactly once in completion; submit-return path sees cleared active identity and does not publish Busy (existing 831-833 logic generalized) | token checks in adapter unchanged | commit (memory) or outcome publish (ordinary) occurs inline — main-thread confined, no deadlock (no locks held) | normal | memory: none |
| 24 | Session reset via new controller (process death / ViewModel recreate after `onCleared`) | fresh empty bank (§3.3) | — | none persisted | Ans/memory unavailable reasons shown | existing |

Fail-closed: invalid owned terminal completion settles without mutation; retired/foreign/duplicate drops without affecting current work. Ambiguous authority rejects dispatch/store. No action queue. D-11 governs explicit mutation invalidation.

---

## 10. Editor and history integration

- **Inserting names:** MR key inserts `Mem`; variable picker Recall inserts the single-letter name; Ans key unchanged. Insertion goes through existing `ExpressionEdit.insertAtSelection` (length/control/bidi validation, caret placement) — names are ASCII letters, never the formatted value. Typed names (hardware keyboard/IME/paste) remain possible at all times; a typed reference to a missing slot fails at calculation with `SEM_MISSING_BINDING` (existing localized string) — the keypad disablement (§11) never restricts the grammar.
- **Mixed expressions:** literal + named atoms compose per the frozen bound grammar; the bank snapshot at deliberate-dispatch capture supplies every populated slot, engine resolves referenced ones.
- **Frozen replay:** immutable referenced-only capturedValues from accepted evidence, exact value/origin/display match. Preserve existing capturedAns compatibility accessor/field and constructor/record behavior for Ans-only callers, derived only from ANS; one validated representation, no conflicting dual authority. Rebuild frozen BOUND snapshot from recorded referenced premises/options, never current bank. Replay never auto-mints; fresh accepted result may be explicitly stored under authority policy. Refresh of active intent uses original full snapshot, distinct from newly admitted historical replay.
- **Edits after recall:** existing discard semantics (`onUseLiveValues`, edit-retires-replay) unchanged; an edit discards frozen intent and the next deliberate Calculate recaptures the **live** bank.
- **Live mutation after capture:** retire outstanding dependent work and invalidate old logical refresh/retry authority per parent §3/§10.2; never mutate or silently recapture snapshots. Preserved result may be displayed/copied; repeated explicit stores/M± require D-11 ratified policy. New explicit frozen replay may be admitted from recorded premises.
- **Representation refresh / retry / check recovery:** unchanged §10.2 table; all reuse the original `CapturedInput.snapshot`. Representation refresh of an accepted result never re-mints any slot; fraction-recovery first-acceptance mints Ans only (site #1), exactly as today.
- **Persistence:** bound calculations and all memory actions remain session-only. Both existing exclusion gates (permit at dispatch 802-804; recheck before `onPersistableHistory` 951-957) are preserved; memory-purpose snapshots additionally never set `activeHistoryRequest`/permit (BOUND profile already forces permit null; purpose routing bypasses `history.record`). `HistoryCodec` schema 1 and `ContractVersions.CURRENT` are **not modified**; no bank schema is introduced; nothing about Mem/A–Z is serialized. Session-only disclosure strings (§11) are updated to mention memory/variables truthfully.

---

## 11. UI/UX functional contract (for Neon; no visual design in this mission)

Functional semantics only — layout, tokens, and polish are Neon's subsequent assignment. Controls live **outside the fixed mathematical keypad grid**, in the existing Ans-adjacent action column precedent (`CalculatorScreen.kt:1452-1467`) or a memory strip feeding the same column; the fixed grid order (`KeypadKey.ORDERED_KEYS`) is unchanged.

### 11.1 Controls and semantics

| Control | Action (controller) | Enabled when | Disabled reason (visible text pattern like `calc_ans_unavailable`) |
|---|---|---|---|
| **MR** (recall Mem) | insert `Mem` at selection via `onKeypadPress(KeypadKey.MEM)` | Mem populated **and** not running | "Memory is empty." (new string) |
| **MC** (clear Mem) | `onMemoryClear()` | Mem populated | "Memory is already empty." / hidden-disabled per Neon |
| **M+** / **M−** | `onMemoryAdd()` / `onMemorySubtract()` (§8) | visible Exact result present, idle | "Memory actions need a current result." |
| **MS** (store Mem) | `onMemoryStore()` (§4.1 #2) | visible Exact result present, idle | same as M± |
| **Mem** preview | disclosure of bank MEM `CapturedValue` (reuse `CapturedAnsDisclosure` generalized over slot) | MEM populated (preview absent ⇒ missing shown, never "0") | missing vs exact-zero always distinguished |
| **Ans** | existing | existing | existing |
| **Var** (variable picker) | opens slot list A–Z | always (picker shows state) | — |
| Picker per-slot **Recall** | insert letter at selection | slot populated and not running | Not set or busy |
| Picker per-slot **Store** | `onVariableStore(slot)` | visible Exact present, idle | as MS |
| Picker per-slot **Clear** | `onVariableClear(slot)` | slot populated | — |

Decisions embedded above (ratification §17): MR/Recall disabled-when-missing (Ans precedent, D-3); MC/clear are immediate single actions with a truthful announcement, **no confirmation dialog** (calculator convention; the value is session-only and its preview is visible before clearing; saved-history-style confirmations remain for durable data only — D-2).

### 11.2 States and feedback

- **Busy (memory flight):** M±/MS/MR/variable Store/Recall and Calculate disabled; Cancel available. MC and variable Clear enabled for populated slots, retire active work and clear selected slot (row 7). Missing-slot clear disabled/no-op; Cancel stops empty-Mem action. Admitted editor mutations still retire active work (row 9).
- **Missing vs zero:** Mem populated with value 0 shows preview "0" and MR enabled; missing Mem shows "Memory is empty", MR disabled. Same per variable slot. Empty-memory M+ and M− are the *only* paths that treat absent Mem as 0 (internally, §6) — UI text for M+ while empty may say "Add to empty memory (starts at 0)" only if Neon/ratification approve the wording; the functional contract requires the behavior, not that sentence.
- **Cancelled/failed memory actions:** retain visible result when valid; expose explicit bounded action-status state (localized status/diagnostic, event identity) to sighted users and live-region accessibility, distinct from ordinary result/check state. Never rely solely on hidden 1dp announcer. Clear/replace notice on next relevant action/edit; no raw diagnostic internals or stale announcement. Preserve both result identity and truthful check badge.
- **Captured vs current:** when a bound draft's captured snapshot differs from the live bank (frozen replay or pre-capture), disclosures label the *captured* value (existing `ansIsCaptured` pattern generalized per-slot in check-details/history views); the picker always shows *live* bank state. Long values use existing `historyPreview` truncation + full-reader overlay; no new rendering path.
- **Focus/keyboard:** all bank controls are ordinary focusable buttons reachable by keyboard/switch access in existing traversal order; no keyboard-shortcut invention in 06D (hardware-keyboard name typing already works via the editor). Focus is never moved programmatically except existing overlay conventions.

### 11.3 Strings and accessibility (EN/AR parity required; accessibility *compliance* not claimed)

New `AnnouncementKind`s: `MEMORY_STORED`, `MEMORY_UPDATED`, `MEMORY_CLEARED`, `VARIABLE_STORED`, `VARIABLE_CLEARED`, `MEMORY_FAILED`. New string keys (EN + AR authored by implementation mission, parity-checked by existing `ResourceAndThemeContractTest` machinery): `calc_mem_unavailable`, `calc_memory_stored`, `calc_memory_updated`, `calc_memory_cleared`, `calc_memory_failed`, `calc_variable_stored`, `calc_variable_cleared`, `calc_variable_unavailable`, `calc_memory_action_running`, `calc_open_variables`, plus updating `rules_ans_body` (remove "not available yet" claim) and the session-only disclosure (`calc_bound_session_only` family) to include memory/variables. TalkBack: announcements reuse the existing live-region/announcement path; slot letters are Latin tokens rendered with the existing LTR-isolate helper (`isolateLtrForDisplay`) inside Arabic text. RTL: action column mirrors per existing layout; mathematical tokens (names, digits, operators) remain LTR-isolated as today. Actual TalkBack/IME/locale-switch/device behavior: **NOT RUN** until separately authorized physical qualification — no compliance claim is made here.

---

## 12. Editor/history behavior summary

Covered normatively in §10. The invariants implementation must preserve verbatim: snapshot-at-capture semantics; frozen replay never binds to the live bank; edit/switch discards frozen intent with disclosure; bound results never reach durable persistence; schema 1 unchanged; no implicit serialization of live values; advanced editable history and Arabic-Indic input remain separate, unimplemented capabilities.

---

## 13. Error and cancellation semantics (consolidated)

| Failure | Source | Bank effect | User-visible |
|---|---|---|---|
| Missing binding (ordinary) | engine `SEM_MISSING_BINDING` → adapter MessageKey | none | existing localized diagnostic, name span highlighted (existing span validation) |
| Unknown name | `SEM_UNKNOWN_NAME` | none | existing |
| REQUIRED check unavailable/inconclusive (memory) | adapter `mapInconclusive` (432) | Mem unchanged | `MEMORY_FAILED` announcement; visible result retained |
| Verification mismatch | engine `VERIFY_MISMATCH` (adapter `requiresEditBeforeRetry`) | none; ordinary pathway unchanged | existing failure pathway (ordinary) / MEMORY_FAILED (memory purpose) |
| Resource limit (incl. workspace charge of wide bank snapshots, §14.4) | engine `ResourceLimit` | none | ordinary: existing limit details; memory: MEMORY_FAILED |
| Arithmetic undefined (div-by-zero cannot occur in Mem±A, but engine generality retained) | engine | none | as above |
| Cancellation (user/host/dispose/supersede) | token + retire | none (dispose: bank reset) | §8.4/§9 |
| Busy (dispatcher refusal) | `AbortPolicy` rejection → `submit()==false` | none | existing BUSY / memory BUSY handling §8.4 |
| Stale/foreign/duplicate completion | retired or different owner | none; never settle newer work | silent drop |
| Invalid owned terminal memory result | identity/metadata/evidence/generation validation | no bank mutation; settle once | MEMORY_FAILED, restore valid prior display or Editing/Empty |

No hidden retry exists for memory actions; no partial mutation exists anywhere (bank `put` is a single main-thread assignment after full validation).

---

## 14. Security and resource analysis

Classification key: **[P]** proven current defect · **[D]** proposed-design risk (mitigated in this spec; verify at implementation review) · **[R]** known retained limitation · **[T]** missing executable coverage (test required, §15) · **[Q]** future runtime qualification.

| # | Threat/finding | Class | Analysis and mitigation |
|---|---|---|---|
| 1 | Forged descriptive origin metadata elevates a value into a live slot | [R] R3 | Public constructors are forgeable by design (descriptive, not authenticating). Mitigation is procedural closure (§4.3): bank mutators called only from §4.1 sites fed by validated accepted results. No cryptographic claim. |
| 2 | Adapter trusts engine checked disposition for non-premise nodes | [R] R2 | Retained verbatim. Memory path adds session re-assertions (§8.3 #5) but remains premise-relative; no transitive-proof claim. |
| 3 | Ordinary bound acceptance weakened by generalization (evidence ⊋ {Ans}) | [D]→[T] | §5 equality-per-entry against the *captured* snapshot; wrong-slot/same-value and wrong-origin evidence rejected (existing 06B falsifiers generalized). Tests §15 T-14/T-15. |
| 4 | Oversized/wide bank inflates workspace charge → ordinary Ans calculations start failing with LIMIT_MEMORY | [D] | Inherited §10.1 behavior: every populated slot is charged (`chargeBindings`). 28 wide slots can exhaust the budget before arithmetic. Accepted for 06D v1 (simpler, contract-faithful); failure is typed/truthful, never silent corruption. Referenced-only snapshots would need parser-grade reference extraction — explicitly deferred, recorded §17 D-6. Test §15 T-22 expects the typed outcome, not success. |
| 5 | Stale visible-result reuse for store/M± (result from previous revision) | [D]→[T] | §4.2 identity guard (session+revision+Exact outcome) mirrors `currentCopyPayload`. Tests T-05/T-16. |
| 6 | Generation bypass via clear-then-restore with same value | [D]→[T] | Generations are monotonic counters, never value-derived; clear+restore advances twice ⇒ captured generation mismatches ⇒ stale. Test T-17. |
| 7 | Reentrant listener mutation during publish/submit | [D] | Existing active-identity re-checks (822-823, 831-833, 951-957) generalized to memory path (§9.2); commit-before-publish ordering (§8.3). Test T-19 with synchronous dispatcher. |
| 8 | Concurrent M+ races (double-press, M+ vs MC) | [D]→[T] | Single-flight pending record + one active identity (§7/§9); MC retires (§9 row 7). Tests T-11/T-17. |
| 9 | Cancellation race: completion posted just before cancel | [D] | Token checks in adapter (315, 439, 453) + completion-time identity/generation re-checks (§8.3); latest-wins drop. Tests T-18. |
| 10 | Zero-baseline forgery in ordinary expressions (attacker/caller constructs zero premise for user Mem) | [R]/[D] | At engine boundary this is R3 premise forgery (any caller can supply any premise). In the *app* path, ordinary snapshots are built only from the bank (§3.4) and the zero kind is constructed only in §8.1 — grep-auditable single site. Session acceptance for ordinary purpose must additionally reject evidence whose MEM origin kind is `EMPTY_MEMORY_ZERO_BASELINE` unless purpose is MEMORY (defense in depth; cheap equality check in §5 step 2 already binds evidence to the captured snapshot, which for ordinary dispatch can never contain the kind). Test T-08. |
| 11 | Unexpected persistence of bank/bound results | [D]→[T] | Both §10.2 gates preserved + purpose routing bypass (§10). Spy-proven in tests T-12 (permit/persist callbacks never fire for bound/memory). |
| 12 | Malicious named input (bidi/confusable/overlong names) | [R] | Lexer maximal-run + ≤3 char + spelling table (Lexer.kt:102) and editor control/bidi rejection are 06B-proven; 06D adds no new input surface (picker inserts canonical spellings only). |
| 13 | Result identity mismatch (worker returns wrong identity) | [D] | 5-field + reference-identity checks (867-876) unchanged for both purposes. |
| 14 | False UI verification claims ("Checked" for premise-relative check) | [D]→[T] | Scope-aware labels preserved; memory commit triple is `FULL_EXPRESSION_WITH_BINDINGS`, and Mem preview disclosures show origin checked/unchecked using the *premise's* triple (existing `originChecked`, 147-148) with existing limitation strings. A Mem stored from an unchecked visible result remains visibly unchecked-origin forever. Test T-21. |
| 15 | Resource exhaustion via repeated M+ presses | [D] | Single-flight + zero-queue dispatcher; each press is a fresh bounded request under existing budgets/deadline; no retained per-action state beyond one record. |
| 16 | Listener observation of bank between validation and commit (TOCTOU) | [D] | Single-threaded main confinement: validation→commit→publish contains no suspension point; listeners run only inside `publish`, after commit. No locks needed or introduced. |

No speculative path above is classified as an established exploitable vulnerability. Proven-defect register for 06D remains F-1/F-2 (§1.2) only.

---

## 15. Test and acceptance architecture (all EXPECTED / NOT RUN)

Baseline preservation: the 1082-case qualified multiset (80 contracts / 118 parser / 598 engine-exact / 4+4 design-system / 139+139 app, 68 XML) must be preserved occurrence-for-occurrence; assertions may not be removed or weakened. New-method/runner counts are **not invented here**; actual counts come from the implementation qualification run only. Reusable infrastructure: `AnsSessionTest.Harness` (manual dispatcher with `runNext()`, inline `MainThreadPoster { it.run() }`, real `RealExactEngineAdapter`, permit/persist spies, independent `Rational.of` expected values), `BoundEngineAdapterTest` snapshot fixtures, `BoundExactEngineTest` hand-derived vectors. New app tests go in a new `MemorySessionTest.kt` reusing that harness pattern (or extending it in place); runner doubling across app debug+release variants is automatic.

| ID | Category | Module / class | Case (expected values hand-derived, never evaluator-self-asserted) |
|---|---|---|---|
| T-01 | Missing vs zero | app `MemorySessionTest` | MR disabled with Mem absent; MS of explicit `0` (visible `2-2`) ⇒ MR enabled, preview `0`, `Mem+0` computes; clear ⇒ missing again |
| T-02 | All slots | app | store distinct fractions to A, B, Z (spot + loop over A–Z population/clear); each recalls by name; `A+B*Z` mixed literal/named computes exactly |
| T-03 | Explicit Mem store | app | visible `1/3` MS ⇒ Mem `1/3`; recalc `Ans` different ⇒ Mem still `1/3` (store copied value, not live Ans lookup) |
| T-04 | Explicit variable store | app | as T-03 for two variables; replacing a slot replaces value+origin |
| T-05 | Visible ≠ Ans | app | calculate `1/3` (Ans=1/3), then frozen-replay or new visible `1/2` without deliberate mint change… concretely: visible result identity differs from Ans-minting acceptance ⇒ M+ uses visible `1/2`, Ans proof by subsequent `Ans` calc |
| T-06 | Replay authority | app | frozen replay success does not change Ans/Mem; explicit MS afterwards stores the *fresh replay* result; stored record alone (no fresh calc) cannot populate any slot |
| T-07 | M+/M− exact | app | Mem `1/3`, visible `1/6`: M+ ⇒ `1/2`; M− ⇒ `1/6`; visible `−1/3`: M+ ⇒ `0/1` present (enabled MR, preview 0) |
| T-08 | Zero baseline | contracts + engine + app | §6.4 criteria 1–4; ordinary typed `Mem` with absent Mem ⇒ `SEM_MISSING_BINDING`; ordinary-purpose evidence with zero-baseline origin rejected (§14 #10); empty Mem M+ ⇒ Mem == visible A exactly; empty Mem M− ⇒ Mem == −A |
| T-09 | User A isolation | app | user A = 7 stored; M+ with visible 5 ⇒ Mem += 5 (not 7), A still 7 (`A` calc proves), Ans unchanged |
| T-10 | Ans preservation | app | M+/M−/MS/MC/var ops never change Ans (probe calc before/after) |
| T-11 | History preservation | app | ordinary history size/entries identical before/after every memory op; internal `Mem+A` never appears as entry/draft |
| T-12 | Persistence exclusion | app | saved-history enabled + spies: bound calcs, MS/MC/M± never call permit/persist; literal still saves (existing tests) |
| T-13 | REQUIRED failure | app (+engine fixture) | fault-injected/unavailable-checked engine for memory request ⇒ Mem unchanged, MEMORY_FAILED announcement, visible Exact retained; no OPTIONAL retry occurs |
| T-14 | Forged evidence | app | tampered evidence (wrong value same slot / right value wrong slot / wrong origin / extraneous slot) rejected; slot + visible unchanged (generalizes `forgedBoundEvidence…` Ans test) |
| T-15 | Wrong-slot equality | app | evidence value equal but slot ≠ captured ⇒ reject |
| T-16 | Stale action identity | app | capture visible R1, edit draft (retire), complete late ⇒ dropped, Mem unchanged, no announcement |
| T-17 | Stale generations | app | Public MS/variable Store during M± rejected, no generation change. Populated MC/variable Clear retires action; late completion drops. Separately exercise clear→put same value in pure bank/guard fixture: generation advances, old capture rejects; missing clear no-op. Do not fabricate an admitted public store during Running. |
| T-18 | Cancel/host/dispose | app | cancel during flight ⇒ Mem unchanged + visible restored; host-stop during flight ⇒ restored Exact, Mem unchanged; dispose ⇒ bank empty, late completion dropped |
| T-19 | Reentrancy/sync dispatcher | app | listener cancelling during Running publish ⇒ no submit/no commit; inline synchronous dispatcher ⇒ M+ commits exactly once, no Busy overwrite |
| T-20 | Duplicate completion | app | same worker outcome delivered twice ⇒ second dropped (identity cleared), Mem written once |
| T-21 | Provenance truthfulness | app | Mem stored from unchecked visible ⇒ preview shows unchecked-origin limitation; M+ REQUIRED success ⇒ stored origin triple is bound/verified but preview text never claims derivation proof (strings asserted via MessageKey/resource parity) |
| T-22 | Resources | app/engine | Reuse deterministic BoundExactEngineTest.unusedWideSlotsAloneCanExhaustWorkspaceBeforeEvaluation: same Ans expression, ANS=1, referenced-only and compact 28-slot snapshots PASS exact 1; 27 unused wide pairs (numerator 2^8000, denominator numerator−1) under Budget(maxBitLength=1,maxVerificationBits=64,maxWorkspaceUnits=32768) yield LIMIT_MEMORY, Stage.INPUT, PREDICTED, observed >32768. Add app fixture proving all populated slots reach engine; M± lowered bit budget with admitted operands whose sum exceeds cap must yield typed limit, unchanged Mem and settled visible state; smaller paired operands PASS. No permissive either-outcome oracle. |
| T-23 | Localized status | app `ResourceAndThemeContractTest` | new keys EN/AR parity, no duplicates; announcements map to intended keys in both locales (resource-level, runtime locale switching NOT RUN) |
| T-24 | Regression | all | Preserve exact prior 1082 occurrences including unchanged specialized CapturedAns.copy slot rejection, literal P03, schema 1, 06B and 06C; no weakened assertions. |

---

## 16. Implementation package: file allowlist and sequence

### 16.1 Production changes

| Path | Current responsibility | Required change | Invariant | Depends on |
|---|---|---|---|---|
| `math/contracts/src/main/kotlin/com/superpowercalculator/math/contracts/ExactBindingSnapshot.kt` | slots, origin, binding, snapshot | §6.1: new kind + `BindingOrigin` tightening + `ExactBinding` init (MEM & canonical zero) | §6.4 | — (first) |
| `app/src/main/java/com/superpowercalculator/app/calculator/LiveValueBank.kt` **NEW** | — | §3 bank: slots, generations, snapshot builder, put/clear/reset (controller-only) | §3.3/§4.1 | contracts |
| `app/src/main/java/com/superpowercalculator/app/calculator/CalculationSession.kt` | session controller | preserve specialized CapturedAns; generalize capture, bank, closed mint sites, purpose routing, terminal settlement, authority policy and UI compatibility | §§3–10 | bank, adapter tag |
| `app/src/main/java/com/superpowercalculator/app/calculator/ExactEngineAdapter.kt` | `CalculationSnapshot`, `RequestIdentity`, evidence validation | `DispatchPurpose` + `CalculationSnapshot.purpose` (defaulted); no validation-logic change (memory snapshots reuse existing paths) | §7/§8.3 | — |
| `app/src/main/java/com/superpowercalculator/app/calculator/SessionCalculationHistory.kt` | session history | immutable referenced-only capturedValues and validated CapturedAns compatibility projection | §10 | session |
| `app/src/main/java/com/superpowercalculator/app/calculator/ExpressionEdit.kt` | draft editing, KeypadKey | `MEM("Mem", "Mem", isOperator = false)`; exclude both ANS and MEM from ORDERED_KEYS, preserving existing fixed grid and unchanged ExpressionEditTest; controller gates MR on populated Mem and idle | §11, C-03 | session |
| `app/src/main/java/com/superpowercalculator/app/calculator/CalculatorViewModel.kt` | Android lifecycle wiring | passthroughs: `onMemoryStore/Add/Subtract/Clear`, `onVariableStore/Clear`, `onInsertSlot` (mirror 43-95 pattern); no new owner/state | §3.1 | session |
| `app/src/main/java/com/superpowercalculator/app/calculator/CalculatorScreen.kt` | Instrument UI | §11 controls/disclosures/picker functional wiring; generalize `CapturedAnsDisclosure` over `CapturedValue` slots; scope-aware labels preserved | §11 | ViewModel, strings |
| `app/src/main/java/com/superpowercalculator/app/calculator/CalculatorUiText.kt` | MessageKey→resource mapping | map any new MessageKeys used by memory failure announcements (only if implementation routes memory failures through MessageKey; announcement-only kinds may live solely in Screen mapping — implementer chooses one exhaustive home, no unmapped key) | §11.3 | strings |
| `app/src/main/java/com/superpowercalculator/app/MainActivity.kt` | sole production route wiring | forward real memory/variable callbacks from ViewModel into CalculatorRoute; carry expected visible identity/current host event context for store/M± | C-02/C-03 | ViewModel, Screen |
| `app/src/main/res/values/strings.xml` | EN resources | localized visible/accessible feedback, action labels, placeholders and truthful session-only wording | C-04/C-05 | — |
| `app/src/main/res/values-ar/strings.xml` | AR resources | corresponding Arabic strings/placeholder parity; no raw bidi controls | C-04/C-05 | — |

### 16.2 Explicitly unchanged (no-edit list)

`math/parser/**` (grammar already complete), `math/engine-exact/**` main sources (kind-agnostic premise handling proven §1.1/§6.2), `Rational.kt`, `Budget.kt`, `WorkspaceUnits.kt`, `HistoryCodec.kt` + `AndroidHistory*` + `HistoryPersistenceController.kt` (schema 1 frozen), `DraftEditJournal.kt`, `ResultPresentation.kt`, `core/designsystem/**`, all build/gradle/lockfiles/manifest, legacy files. Any need to touch these stops the implementation mission for re-scoping.

### 16.3 Test changes

| Path | Change |
|---|---|
| `math/contracts/src/test/kotlin/com/superpowercalculator/math/contracts/BoundContractTest.kt` | origin-matrix expectation for new kind only (F-2); §6.4 zero-baseline constructor cases |
| `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/BoundExactEngineTest.kt` | additive: zero-baseline `Mem+A/Mem-A` REQUIRED vectors; ordinary missing-Mem still `SEM_MISSING_BINDING` |
| `app/src/test/java/com/superpowercalculator/app/calculator/BoundEngineAdapterTest.kt` | additive: memory-purpose snapshot evidence acceptance/rejection; REQUIRED-unchecked ⇒ inconclusive mapping |
| `app/src/test/java/com/superpowercalculator/app/calculator/MemorySessionTest.kt` **NEW** | §15 T-01–T-22 (harness pattern from `AnsSessionTest`) |
| `app/src/test/java/com/superpowercalculator/app/calculator/AnsSessionTest.kt` | preserve existing assertions including wrong-slot-copy rejection; additive only if justified |
| `app/src/test/java/com/superpowercalculator/app/ResourceAndThemeContractTest.kt` | mandatory additive T-23: explicit announcement→resource mapping and EN/AR key/placeholder parity assertions; preserve all existing assertions |

### 16.4 Coherent sequence (one implementation mission, atomic commits)

1. **Contracts:** §16.1 row 1 + §16.3 rows 1–2. (Independently reviewable; zero app impact.)
2. **Authority:** bank + session + adapter tag + history generalization + `KeypadKey.MEM` + ViewModel passthroughs + §16.3 rows 3–4 (session/adapter tests). No visible UI change yet in this commit beyond state fields.
3. **Presentation:** MainActivity real callback wiring + Screen + visible action feedback + UiText exhaustive mapping + both locale XML files + mandatory T-23.
4. **Documentation:** ENGINE_CONTRACT origin-kind note, FEATURE_REGISTRY 06D status (truthful: implemented-in-candidate, qualification state as-run), VERIFICATION_STANDARD pointer, continuity. Separate docs commit after source commits.
Then: independent source review → separately renewed D-45 (D-45 is expired; a future Gradle qualification needs explicit renewal) → one guarded host-JVM/lint qualification preserving the 1082 multiset plus actual new cases. Device/accessibility qualification remains a separate later gate.

---

## 17. Exclusions, residual risks, and decisions requiring ratification

### 17.1 Explicit exclusions

No durable Mem/variable persistence or schema change; no clear-all bank control; no assignment grammar/textual `=`; no user-selectable verification downgrade for memory actions; no trace for bound/memory requests; no Arabic-Indic input; no full editable history; no new module, dependency, permission, or background component; no Neon visual redesign (separate assignment); no device/release claims.

### 17.2 Residual risks retained

R2 (adapter premise-only validation), R3 (descriptive forgeable origins), §14 #4 workspace-charge consequence, Android runtime/locale/TalkBack/IME/lifecycle/device behavior NOT RUN, actual heap/latency unmeasured, release gates (advisory CVE-2026-53914 lineage, signing, API 36+) untouched.

### 17.3 Director-ratified decisions (D-1–D-11)

| ID | Decision | This spec's position |
|---|---|---|
| D-1 | `EMPTY_MEMORY_ZERO_BASELINE` contract tightening (§6) | Approve kind + `(BOUND, NOT_CHECKED, NONE)` + MEM/canonical-zero binding |
| D-2 | MC/variable-Clear: immediate, no confirmation (§11.1) | Approve |
| D-3 | MR/variable-Recall disabled when slot missing (Ans precedent); typed names still reach engine diagnostics | Approve |
| D-4 | Memory failure restores the visible Exact outcome + announcement, instead of a Failure outcome (§8.4) | Approve |
| D-5 | Host-stop during memory flight restores visible Exact (§9 row 18) | Approve |
| D-6 | Ordinary snapshots include **all** populated slots (workspace consequence §14 #4) for 06D v1 | Approve with deferred referenced-only optimization note |
| D-7 | M+/M− commit origin kind = `EXPLICIT_STORE_ACTION` (§4.1 #3) | Approve |
| D-8 | Single shared dispatcher + purpose tag on snapshot/Running (§7/§9.1) | Approve |
| D-9 | Specialized CapturedAns retained; separate internal CapturedValue | Revised: reject typealias, preserve constructor/copy and UI/history compatibility |
| D-10 | No clear-all control in 06D (§17.1) | Approve |
| D-11 | Retained visible-result reuse after explicit bank mutations | ACCEPTED Alternative A, with exact §3/§10.2 amendment, fresh action/identity/generation guards and old logical authority invalidation |

### 17.4 GPT-6.2 correction and ratified D-11 authority clarification

A01 preserves specialized Ans invariant; A02 aligns public guards and pure generation tests; A03 separates owned-terminal settlement from stale drop; A04 uses deterministic budget controls. Additional consistency: populated clear enabled during flight, both empty-Mem M± zero paths, referenced-only history, symbolic display memory accounting.

**D-11 (RATIFIED, not source-activated):** Every effective explicit environment mutation retires outstanding dependent work and invalidates pre-mutation worker requests and ordinary logical retry/check/representation-refresh recovery authority. It does not by itself invalidate a controller-owned, previously accepted visible Exact rational as source for a **new deliberate explicit** MS, M+/M− or variable Store action in 06D (Director-ratified D-11 Alternative A). Admission requires an idle current controller, unchanged session/revision/draft, the current accepted result's complete five-field identity, and fresh bank/target-slot (MEM for M±) generations. UI action admission must reject delayed mismatched identity or stale host/event context; each M± uses a fresh memory-action request identity. Capture and verify these guards for each action; never relabel an old result identity, reuse retired worker/logical authority, silently recapture premises, or elevate unaccepted or stored-history data. Host retirement drops pending work and callbacks, preserves committed display/copy without identity relabeling, and permits only a new explicit action satisfying the same current-host, idle, identity and generation checks. Old logical refresh/retry/check, pending history admission and worker authority stay invalidated; previously accepted history entries remain historical observations. Automatic Ans mint remains exempt from invalidating the just-accepted result. The normative parent §§3/10.2 now records this narrow exception. Strict alternative B remains a rejected design alternative, not an enabled second runtime policy. Do not implement a user-selectable authority policy.

Mandatory additional falsifiers: delayed action with mismatched full accepted identity/current-host event context rejects; repeat M± and sequential MS/variable Stores use fresh generations and the same retained accepted rational; old retry/check/representation unavailable after explicit mutation; invalid owned terminal callback settles Running without bank mutation; foreign/duplicate cannot settle newer action; cancel/host/populated clear capture restoration before retire; inline/reentrant completion cannot overwrite terminal state; historical list defensive, referenced-only and excludes zero baseline. D-1/D-11 ratified before source activation; R2/R3 retained. Idle store/M± enablement must reflect controller authority, not mere Exact display. Both locale XML paths and indispensable MainActivity enumerated separately in §16.

### 17.5 Verification of this architecture mission

Baseline re-verified before/after (HEAD/tree/parent at publication), repository private, 0 workflow files, 0 Actions runs, documentation-only diff (`docs/architecture/…` this file + canonical continuity), protected main unchanged, zero Gradle/compilation/tests/devices/downloads/expenditure, zero production-source or contract-semantics changes. Original Muse publication and GPT-6.2 correction remain in Git history. The independent review of the corrected publication accepted with precise implementation conditions; Director ratification now recorded in §17.6. No implementation or runtime acceptance claimed.

### 17.6 Independent review and ratification intake — 2026-12-23

Director-supplied DeepSeek V4.1 Flash 1214 Free (opencode/deepseek-v4.1-flash-free, read-only, no delegation) review CAL-P04-06D-FINAL-ARCHITECTURE-REVIEW-01: **ACCEPTED WITH PRECISE IMPLEMENTATION CONDITIONS** at `b4051d17288492464f72844a41045442312b8ed0` / `236c2b7efaa1dd74e5fd49ddcbca044367ea873b`, parent ec347b26b4aa928a9bdb54af5ed8d89ee9ad17e9. A01–A04 ACCEPT; D-1/D-4/D-11 accepted with specific conditions, D-2/D-3/D-5–D-10 accepted (D-5 capture-before-retire condition retained). No material architectural blocker; no execution or independent runtime acceptance. Reviewer reported local clean ec347b26 intentionally unsynchronized, protected remote main unchanged, corrected two-doc delta +41/-30 and +9/-3. GPT-6.2 verified remote branch/compare and source wiring/keypad/announcer findings; raw local artifacts not accessed by intake author.

Director response **"موافق"** to explicit recommendation: approve D-1–D-11, C-01–C-11, D-11 Alternative A, DeepSeek executor. Ratification is recorded here and parent §§3/10.2/10.3; not an implicit Gradle renewal or actual source implementation. Separate launch order follows the standing Director workflow. Muse proposed subsequent independent source reviewer; no self-acceptance. All conditions below are mandatory implementation obligations, not claims already implemented.

| Condition | Binding disposition |
|---|---|
| C-01 | Ratification and parent amendment published before code activation; dedicated zero-baseline contract commit first. |
| C-02 | Exactly 12 production paths (including one new bank file), six eligible test paths (including one new session test; existing Ans test optional additive only), full paths in §16. Both locale XML paths separate, MainActivity mandatory. No additional path without specific authority. |
| C-03 | MEM constructor includes isOperator=false; ORDERED_KEYS excludes ANS and MEM; MR controller gate requires populated Mem and idle; real accessible labels; unchanged ExpressionEditTest. |
| C-04 | Exhaustive AnnouncementKind/Screen/UiText/MessageKey mappings as applicable, visible localized memory-failure state, truthful scope-aware labels, no raw bidi controls. |
| C-05 | EN/AR key and placeholder parity, obsolete rules_ans_body/session-only wording updated, mandatory explicit announcement mapping T-23. |
| C-06 | Ordinary-purpose zero-baseline rejection explicit; evidence equality and referenced-set validation retained, test T-08/T-14/T-15. |
| C-07 | Submitted snapshot ownership before clearing, settle owned invalid terminal once, foreign/stale/duplicate never clear newer work, capture-before-retire, inline/reentrant guards, precise row 7 clear behavior. |
| C-08 | Precheck generation overflow, no partial mutation; effective bank mutation invalidates old logical authority, no relabeling result identity/revision. Fresh deliberate explicit action under D-11 only. |
| C-09 | Existing CalculationHistoryEntry constructor/property compatibility with defaults as needed; validated referenced-only immutable list, no zero baseline, schema-1 unchanged and prior persistence tests preserved. |
| C-10 | Existing budgetProvider seam, all populated slots reach engine, deterministic lowered-limit paired controls, existing R4 test unchanged. |
| C-11 | Preserve all 1082 qualified runner occurrences/assertions; only mandatory existing expectation change is special-case new origin kind in F-2 matrix, old kinds unchanged. All proposed tests EXPECTED/NOT RUN. |

Implementation documentation allowlist (after source commits, only truthful actual changes): `docs/mathematics/ENGINE_CONTRACT.md`, `docs/features/FEATURE_REGISTRY.md`, `docs/quality/VERIFICATION_STANDARD.md`, `docs/continuity/CALCULATOR_CONTINUE_CHAT.md`, `docs/architecture/ARCHITECTURE_DECISIONS.md`, `docs/roadmap/MASTER_ROADMAP.md`, and one new `docs/reports/CAL-P04-06D-INTEGRATED-IMPLEMENTATION-REPORT.md`. No further normative change to the ratified parent or spec without a demonstrated blocker and authority. D-45 remains expired; zero CI/cost/device, no main promotion. P04 PARTIAL; release NO-GO.

## 18. Amendment by the integrated closure — source candidate, 2026-12-24

The [integrated closure contract](P04-SOVEREIGN-INTEGRATED-CLOSURE-01-CONTRACT.md) replaces these clauses only:

- §10 **Persistence** and the §12 invariant "bound results never reach durable persistence". A bound calculation may now be saved, with the premises it used, in a schema-2 file that the user enabled or upgraded. Memory actions still never reach history or storage.
- §12, "advanced editable history and Arabic-Indic input remain separate, unimplemented capabilities", and the matching exclusions in §17.1. Both are now implemented at source scope.

Mem, Ans and A–Z themselves are still never stored. D-1 to D-11 and C-01 to C-11 still apply, including D-11 Alternative A. The live bank refuses an origin of `HISTORICAL_UNTRUSTED`. The binding text is in the [operand contract](../mathematics/P04-STRUCTURED-EXACT-OPERAND-CONTRACT.md) §23. Source `9e59744dd2a0e16db32c7fc8ee47063094304653` / `ccb53146329146a76e29d4b29769414db278781e`, `NOT RUN`.
