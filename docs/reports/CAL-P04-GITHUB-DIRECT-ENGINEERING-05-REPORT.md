# CAL-P04-GITHUB-DIRECT-ENGINEERING-05 — opt-in saved history integration

**Date:** 2026-12-20 Cairo. **Implementer:** GPT-6.2, GitHub only. **Disposition:** SOURCE CANDIDATE, independent review and local qualification NOT RUN. No main promotion or release acceptance.

## Identities and scope

Parent cff5a1d40fafb2b7eb6588c37663d60fc5e70a71 / 1f31ce1176ed588a0246a7805960e6c6be98bc60. Source ca8b971c62f4f3d15362b3376e98cba930c5381e / 7c441513a622cfb077fdcb82db7b3f3b6f97d21e. Private branch `engineering/p04-direct-batch-01`. Protected main 61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0 / 9732cad41ebc09024fc87b28b205dd4346c8e7fe. Exact last tested checkpoint 087f3545ac3cd20250cfe10cbb640cef3cb9b5ca / f7c8bf59b8ca86108ae30eab4bf0e9b0ed2bbb3d: DeepSeek reported 937 actual cases, 58 fresh XML, 158/158 tasks, zero failures/errors/skips, both lint variants zero errors and two historical warnings. Evidence belongs only to that checkpoint. No local execution by author.

Exact 12 source/test/resource paths changed:
- app/src/main/java/com/superpowercalculator/app/MainActivity.kt
- app/src/main/java/com/superpowercalculator/app/calculator/AndroidHistoryFile.kt
- app/src/main/java/com/superpowercalculator/app/calculator/AndroidHistoryOwner.kt (new)
- app/src/main/java/com/superpowercalculator/app/calculator/CalculationSession.kt
- app/src/main/java/com/superpowercalculator/app/calculator/CalculatorScreen.kt
- app/src/main/java/com/superpowercalculator/app/calculator/CalculatorViewModel.kt
- app/src/main/java/com/superpowercalculator/app/calculator/HistoryPersistenceController.kt (new)
- app/src/main/java/com/superpowercalculator/app/calculator/HistoryStore.kt
- app/src/main/res/values/strings.xml
- app/src/main/res/values-ar/strings.xml
- app/src/test/java/com/superpowercalculator/app/calculator/HistoryPersistenceControllerTest.kt (new)
- app/src/test/java/com/superpowercalculator/app/calculator/HistoryStoreTest.kt

Exact parent/tree comparison and nontruncated recursive tree diff verified. Math, design-system, manifest, backup, build, dependency graph, verification pins, locks, legacy and workflows unchanged. Intermediate unpublished draft Git objects superseded before publication. No local workspace, disk, APK, Gradle, CI, phone, download or expense by source author.

## Integration contract
- Separate session and optional saved history, each cap 100. Session default view, explicit saved-history/settings view. Existing Instrument controls/tokens, EN/AR paired strings. No redesign or fake controls.
- Async startup reads existing store, missing file is disabled, valid empty file enabled. Explicit enable writes empty file, exact readback required. No retroactive save of pre-opt-in calculations; only successful current calculations dispatched in valid enabled epoch eligible. During control IO (load/enable/clear/disable) or failure, calculation continues session-only, disclosed in UI. Editor, result, undo, clipboard not persisted. Session clear independent of saved history, suppresses still-running admission; saved clear retains opt-in, disable deletes file. Two-step confirmation for saved clear/delete including unreadable blocked data; no forensic erasure claim.
- Controller captures permit at dispatch, emits only after five-field current accepted exact response. Clears permit on retirement and session clear. Process owner rotates epoch on control operations/failure, stale completions cannot repopulate cleared/deleted/reenabled data. One application-context-only process IO owner, Activity-scoped AndroidViewModel session; listener detached on clear, owner survives host replacement. Not global mutable math state.
- One worker with one physical handoff slot, AbortPolicy/idle timeout, one logical active operation, pending coalesced map cap 100, in-flight batch cap 100, committed cap 100. No unbounded queue or main-thread disk/codec/BigInteger formatting. Capture actual originating HistoryStore snapshot per operation; pending events form next batch only after success in same admission epoch. Busy controls blocked, reference-identity visible UI state binds confirmation/recall, completion ticket rejects duplicate callbacks. Failure invalidates admission, drops pending unsaved records, hides uncertain saved previews, shows error, requires explicit reload; no auto-retry, session intact. No hard heap/latency or cross-process/TOCTOU claim.
- Typed schema 1, no current proof. Durable UUID issued on worker, max16 collision attempts incl. zero UUID rejection. Live session/calculation key maps to retained UUID for format/check refresh; independent sessions distinguished; map pruned with retained entries. Reload/new process discards live mapping. Separate explicit calculation new record. No timestamp invented.
- Saved expression and canonical rational previews labelled historical/not rechecked; loaded value is not current math authority. Recall checks exact visible state/UUID, version/overlay/editor validation, restores raw expression/request options only and forces fresh calculation. Never feeds stored value to engine or checked badge. SHA-256 accidental integrity only, no encryption/authentication claim.
- Store precondition read/size error distinguished from changed bytes; still fail-closed. Platform fixed noBackupFilesDir/AtomicFile with exact readback/delete unchanged. Android IO/fsync/rename/sidecar/interruption/restart and power-loss behavior NOT RUN. No claim that process death persists pending work.

## Tests authored, NOT RUN
12 new HistoryPersistenceControllerTest methods: async default-off/enable and pre-opt-in exclusion; clear during outstanding math; disable/re-enable stale epoch; pending coalescence and stable UUID across sessions; retention newest cap; stale UI and busy recall/delete; failure/reload/no retry; bounded UUID collisions; detach/duplicate completion; malicious historical value fresh required decimal recall; dispatch rejection/corrupt reload/explicit deletion; cancellation/session clear/host retirement. Four new HistoryStoreTest methods (now 13): precondition read failure mapping, thrown deletion exceptions, zero-progress bounded stream, unsupported schema/engine. 16 added methods; 937+32 variant runner cases = 969 expected, not actual. Source author checked resource parity and callback wiring; no compilation or runtime evidence.

## Next gate
Nemotron focused independent source review of 05 actual diff and tests only, then DeepSeek fresh guarded offline JVM/lint qualification with explicit conditional D-45 renewal. No source mutation by reviewer/qualifier, no repeated P03 audit, no APK/device yet. Preserve prior 937 floor and raw evidence. Correct concrete defects only. Remaining P04: structured authoritative Ans/memory/variables and full editable-history scope, Arabic-Indic reversible source mapping, integrated physical UI/IME/accessibility/Android storage verification. No display string reentry or untrusted stored operands. No kernel changes without separate scoped authority. P05–P16 preserved. Last reported C free 12,429,574,144 B, D 92,307,517,440 B; recheck before local execution. Existing 07B-FINAL APK 9,111,682 B, SHA-256 924F3087F31D34F036B1D4EF2121C10296E4E91D7CEC60C8F68DFB267617F654, not candidate. Phone/USB available per Director; prior deferral not changed, P04 smoke only on new qualified artifact with explicit separate authorization; P13/P14 mandatory. D-45 expired; patch/signature enforcement/API36+/full advisory/security/release gates open.
