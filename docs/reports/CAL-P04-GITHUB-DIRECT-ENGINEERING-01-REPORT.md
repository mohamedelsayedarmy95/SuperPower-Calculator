# CAL-P04-GITHUB-DIRECT-ENGINEERING-01 — bounded editor undo/redo candidate

**Date:** 2026-12-20 Cairo. **Implementer:** GPT-6.2 (GitHub-only source engineering). **Status:** SOURCE CANDIDATE — local qualification and independent acceptance NOT RUN. The Director authorized continuation of GitHub-first engineering; use one isolated private candidate branch `engineering/p04-direct-batch-01`. This is not a full P04 completion claim.

## Scope and immutable identities

Accepted source baseline remains 7a996eb4ff016bb07e32e3f7546f66dfee1d9905, tree 79f1953449079dee26e5895a94f749e2d3774cca. Canonical main at start: 61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0 / 9732cad41ebc09024fc87b28b205dd4346c8e7fe. Candidate source: 4fa4831023b7a86029d7dcbc2cfcc8d21dd7feba / 80e87f44d67e34ce18e200665ac7519828278409, direct child. The following eight source/test paths are the entire source delta:

- app/src/main/java/com/superpowercalculator/app/calculator/DraftEditJournal.kt (new)
- app/src/main/java/com/superpowercalculator/app/calculator/CalculationSession.kt
- app/src/main/java/com/superpowercalculator/app/calculator/CalculatorScreen.kt
- app/src/main/java/com/superpowercalculator/app/calculator/CalculatorViewModel.kt
- app/src/main/java/com/superpowercalculator/app/MainActivity.kt
- app/src/main/res/values/strings.xml
- app/src/main/res/values-ar/strings.xml
- app/src/test/java/com/superpowercalculator/app/calculator/CalculationSessionTest.kt

Math modules, existing locks/pins, manifests, design-system source, legacy files and prior reports unchanged. No new dependency, toolchain, storage write, CI or APK. Main remains untouched by this candidate. No local workspace accessed.

## Implementation decisions

One session-confined journal; undo and redo contain immutable accepted raw drafts and selection, never engine outcomes, verification records, pending requests, compositions, or persisted state. Exactly 64 retained snapshots across both stacks, at most 262144 UTF-16 text units plus the live draft; not a heap-byte bound. Accepted text changes, including nonempty Clear, create undo boundaries and discard redo. Selection-only updates, rejected edits, and no-op text changes do not branch history. Undo/redo restore text and selection, retire in-flight work and prior IME epoch, increment revision, clear previous result/check/copy/diagnostic authority and reset computation intent; they do not recalculate automatically. Empty stack commands do nothing. Session retains journal across host replacement, clears on disposal; new process/session starts empty. Clear is an undoable editing action, not privacy erasure. A future explicitly labelled history/data deletion action must not claim to erase prior editor snapshots unless it actually clears them. No durable history added.

Instrument controls remain existing reusable controls. Add two localized enabled/disabled actions with responsive stacking and keyboard Ctrl+Z/Ctrl+Shift+Z/Ctrl+Y while editor focused. No fake buttons or changes to accepted mathematics, palette or scientific capabilities. Keyboard and layout behavior pending native review.

## Evidence

Author static checks: actual parent and tree comparison, exact eight-path source delta, EN/AR string-key parity, all four levels of Compose callback propagation and MainActivity/ViewModel bindings inspected, journal capacity/state transition review. These are source checks, not compilation or independent review.

Four new JUnit cases exercise raw text/selection restoration and no stale result, Clear/redo branching and rejection/selection behavior, undo/redo while work and IME callbacks are outstanding, 64-step eviction and host retention/new session reset. They were written but **NOT RUN**; no fabricated RED/GREEN or updated runner count. Historical 879 cases belong to accepted 07B-FINAL, not this candidate. In eventual local gate run fresh math/design-system/app JVM and app lint under a newly authorized strict offline build disposition; actual XML counts decide pass. Verify visible undo/redo and shortcuts on final device matrix. No APK required for intermediate source batch.

## Remaining work and gate

Read `docs/design/P04-TYPED-HISTORY-AND-REUSE-PROPOSAL.md` for proposed next history/reuse/persistence boundary; not an accepted or implemented storage contract. Continue only within candidate branch, in small commits, after source inspection. No promotion/self-acceptance. Stop accumulating if actual local evidence is required. Codex or Sonnet may perform independent local qualification after a coherent batch has been frozen and Director authorizes it; synchronize one canonical workspace safely, no new worktree/clone. Main promotion only by guarded normal fast-forward after independent qualification and Director approval. Prior 07C physical gate remains deferred to integrated P13/P14. 
