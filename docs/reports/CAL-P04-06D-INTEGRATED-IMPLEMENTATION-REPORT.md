# CAL-P04-06D-INTEGRATED-IMPLEMENTATION-01 — exact memory and variables, source candidate

**Date:** 2026-12-23. **Order:** Rev 1.1.0. **Status:** SOURCE IMPLEMENTED — READY FOR INDEPENDENT SOURCE REVIEW.
**Execution evidence:** none. No Gradle, compilation, lint, test, CI, APK, device or emulator run took place. Every new test is `NOT RUN`.

## 1. Executor

| Item | Value |
|---|---|
| Actual executor | Claude Opus 5.6 (`claude-opus-5-6`, Anthropic) in the Claude Code desktop app on Windows, with local read and write access |
| Named in the order | Sonnet 5.6 as primary engineer |
| Delegation | None. No subagent, second session or model switch was used |

The executor differs from the order. This was stated to the Director when work started and is recorded here so that the review can weigh it. The executor does not accept its own work.

## 2. Verified baseline

| Item | Observed before the first edit |
|---|---|
| Local and remote engineering HEAD / tree | `83780843efc2c61a21121bc036719bd6e8e6c3be` / `4e40fbb95f9d532c824409e14c6dcf5ed5d5178f` |
| Protected remote `main` / tree | `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0` / `9732cad41ebc09024fc87b28b205dd4346c8e7fe` |
| Working tree | Clean, one worktree, no stash |
| `feb62fa` to launch HEAD | Eight paths, all under `docs/` |
| Free space | C: about 80 GB, D: about 62 GB |

The last qualified source remains `feb62fa73b383e5462dbe9637f454c0147b11c2d`: 1082 passing occurrences, 68 XML reports, 598 pins, six lockfiles. That result does not cover this candidate.

## 3. Source candidate

| Commit | Tree | Content |
|---|---|---|
| `65bb14b1416d533e8598205ee21b0721075afff1` | `e9b544918ff05d73888a05c85cf828054c92f21a` | Zero-baseline premise contract with contract and engine tests |
| `bfa7b38d11ace34e2301f775c2f9b43a66cb285c` | `a3efa0c3799bd9e4442a93805585589828ce01f6` | Value bank, session authority, memory requests, history, controller tests |
| `ee6307b083a43d4a38a7bfea0bafbb0eb300c621` | `870c77e3f4cb021615c227f5ac2af857d24b9c56` | English and Arabic controls, notices and resource tests |

**Frozen source: `ee6307b083a43d4a38a7bfea0bafbb0eb300c621` / `870c77e3f4cb021615c227f5ac2af857d24b9c56`.** The documentation commit that adds this report follows it and changes no source. Its own identity is reported outside this file, because a commit cannot contain its own hash.

Delta from the baseline: 17 paths (12 production, 5 test), 2,240 insertions, 147 deletions, no removals. `AnsSessionTest.kt`, the optional sixth test path, was not needed and is unchanged.

Production, under `app/src/main/`: `MainActivity.kt`, `CalculationSession.kt`, `CalculatorScreen.kt`, `CalculatorUiText.kt`, `CalculatorViewModel.kt`, `ExactEngineAdapter.kt`, `ExpressionEdit.kt`, `LiveValueBank.kt` (new), `SessionCalculationHistory.kt`, `values/strings.xml`, `values-ar/strings.xml`; and `ExactBindingSnapshot.kt` in `math/contracts`.

Tests: `BoundContractTest.kt`, `BoundExactEngineTest.kt`, `BoundEngineAdapterTest.kt`, `MemorySessionTest.kt` (new), `ResourceAndThemeContractTest.kt`.

## 4. What was implemented

- **Bank.** The session controller owns 28 slots: Ans, Mem and A to Z. A missing slot is not zero. Each slot and the bank have a generation that counts effective changes. A change whose generation cannot advance is refused before anything is modified.
- **Who may write.** Ans is written only when an ordinary calculation is accepted. Mem and the variables are written only by an explicit store or a verified memory update. The bank rejects any other combination of slot and origin.
- **MS and variable Store** copy the accepted visible rational with its actual check status. They never read displayed text.
- **M+ and M−** send the fixed expression `Mem+A` or `Mem-A` through the existing engine with a required check. `A` is local to the action and is not the user's A. Empty memory starts from a request-local `0/1` that ordinary calculations, the bank and history all reject.
- **Commit rule.** Mem changes only if action, request identity, revision, host epoch, slot generation, bank generation, check status and complete evidence all match. Any mismatch leaves Mem and the visible result as they were.
- **D-11, Alternative A.** An explicit change to a stored value ends retry, check, representation refresh and worker authority of the older calculation. The visible accepted rational can still feed a new explicit action. Automatic Ans storage does not end that authority.
- **Clearing** a populated slot is allowed while work is running. It retires that work and restores the earlier result, or returns to editing.
- **History** keeps only the premises the accepted result referenced and replays them with their original values. Internal memory requests are never history entries. Named calculations never ask for or reach saved history. Schema 1 is unchanged.
- **Interface.** MR, MC, MS, M+ and M− sit beside Ans, outside the fixed keypad grid. A Variables view lists A to Z with Recall, Store and Clear. Every outcome has a visible localized notice as well as an announcement. Actions whose authority has ended are hidden, with a short explanation.

## 5. Conditions C-01 to C-11

"Met in source" means that the author found the condition satisfied by reading the source. It is not a test result.

| Condition | Disposition | Where to look |
|---|---|---|
| C-01 | Met in source | The contract commit `65bb14b` comes first, after the published ratification |
| C-02 | Met in source | 12 production and 5 test paths, all on the allowlist; `MainActivity.kt` and both locale files included |
| C-03 | Met in source | `KeypadKey.MEM` has `isOperator = false`; `ORDERED_KEYS` excludes ANS and MEM; `canRecall` requires a populated slot and an idle session; `ExpressionEditTest` unchanged |
| C-04 | Met in source | Exhaustive `memoryStatusRes`, announcer and notice mappings; `MemoryNoticeCard` is visible; no raw bidi controls in changed files |
| C-05 | Met in source | 240 string keys in each language, equal key sets and placeholders; the "not available yet" text is gone; explicit mapping test added |
| C-06 | Met in source | `referencedBy` rejects the baseline kind; complete evidence equality and referenced-set checks retained |
| C-07 | Met in source | `PendingMemoryAction` holds the submitted snapshot; `settleMemory` runs only for the owned action; the new action is captured before older work is retired |
| C-08 | Met in source | `LiveValueBank.replace` checks both generations before writing; `revokeOrdinaryAuthority` never relabels a result |
| C-09 | Met in source | `CalculationHistoryEntry.capturedValues` has a compatible default, is unmodifiable and must equal the accepted evidence |
| C-10 | Met in source | Existing `budgetProvider` used; paired limit tests with exact expectations; the existing R4 test is unchanged |
| C-11 | Met in source, execution pending | One earlier assertion line changed: the origin-matrix special case for the new kind. The expression for the existing kinds is the same |

## 6. Test mapping T-01 to T-24

All `NOT RUN`. Unless stated otherwise, the method is in `MemorySessionTest`.

| ID | Test methods |
|---|---|
| T-01 | `missingMemoryIsNotZeroAndClearingReturnsItToMissing` |
| T-02 | `everyVariableStoresRecallsByNameAndClearsIndependently`, `variableActionsRefuseAnsMemoryAndMissingSlots` |
| T-03, T-04 | `storesCopyTheVisibleValueInsteadOfFollowingAns`, `aContextForAnEarlierResultIsRefused` |
| T-05 | `memoryUsesTheVisibleReplayRatherThanAns` |
| T-06 | `aHistoryRecordAloneCannotFillASlotButItsFreshReplayCan` |
| T-07 | `memoryAdditionAndSubtractionAreExactAndKeepACancelledZero`; `BoundExactEngineTest.memoryOperandsKeepExactFractionsAndCancelToCanonicalZero` |
| T-08 | `emptyMemoryStartsFromARequestLocalZeroForBothOperations`, `ordinaryCalculationNeverAcceptsAZeroBaselinePremise`, `aZeroBaselineOrAnImplicitResultCannotEnterTheBankOutsideAns`; `BoundContractTest.zeroBaselineOriginIsConstructibleOnlyAsBoundUnchecked`, `BoundContractTest.zeroBaselinePremiseIsCanonicalZeroInMemoryOnly`; `BoundExactEngineTest.emptyMemoryBaselineIsAnOrdinaryCheckedPremiseOnlyWhenSupplied`; `BoundEngineAdapterTest.memoryRequestReportsBothExactPremisesIncludingItsZeroBaseline` |
| T-09 | `internalOperandNeverReadsOrReplacesTheUsersVariableA` |
| T-10, T-11 | `memoryActionsLeaveAnsDraftRevisionHistoryAndPersistenceAlone`, `historyKeepsOnlyReferencedPremisesAndReplaysTheirOriginalValues` |
| T-12 | `namedCalculationsNeverRequestOrReachPersistenceWhileLiteralsStillDo` |
| T-13 | `anIncompleteRequiredCheckLeavesMemoryAndTheVisibleResultUnchanged` |
| T-14, T-15 | `forgedMemoryEvidenceIsRejectedAndSettlesTheAction`; `BoundEngineAdapterTest.memoryRequestRejectsReplacedOrMissingPremisesAndAnUncheckedResult` |
| T-16 | `aCompletionThatArrivesAfterAnEditIsDropped`, `anOlderCompletionCannotSettleANewerMemoryAction` |
| T-17 | `storesDuringAMemoryActionAreRefusedWithoutChangingAGeneration`, `clearingALiveValueDuringAMemoryActionRestoresTheResultAndDropsTheAction`, `clearingALiveValueDuringACalculationReturnsToEditingAndCapturesAfresh`, `generationsSeparateAnEqualReplacementFromTheOriginal`, `anExhaustedGenerationRefusesTheChangeWithoutPartialMutation` |
| T-18 | `cancellingAMemoryActionRestoresTheResultAndKeepsMemory`, `aHostChangeRestoresTheResultAndAllowsOnlyAFreshAction`, `disposalEmptiesTheBankAndIgnoresLateMemoryWork` |
| T-19 | `aListenerThatCancelsBeforeSubmissionPreventsTheWork`, `anInlineDispatcherCommitsOnceWithoutALaterBusyState`, `aRefusedDispatchReportsBusyAndKeepsTheResultUsable` |
| T-20 | `aDuplicateCompletionChangesMemoryOnce` |
| T-21 | `storedOriginStatesOnlyTheCheckThatActuallyHappened` |
| T-22 | `everyPopulatedSlotReachesTheEngineAndIsCharged`, `aMemorySumOverTheBitLimitFailsWhileTheLargestSumThatFitsSucceeds` |
| T-23 | `ResourceAndThemeContractTest.everyMemoryStatusHasItsOwnAnnouncementAndApprovedText`, `.memoryFailureReasonsNeverBlameTheExpressionOrDenyTheVisibleResult`, `.memoryAndVariableCopyStatesAvailabilityAndSessionScopeTruthfully` |
| T-24 | No earlier test method was removed and no assertion was weakened. Proof needs an execution against the prior 1082 occurrences |

D-11 is covered by `anExplicitChangeEndsRefreshCheckAndRetryButNotNewActions`, `clearingAfterABusyCalculationEndsItsRetryAndUsesLiveValues` and `clearingALiveValueWhileAReplayRunsDisclosesThatItWasDropped`. The Variables view is covered at controller level by `theVariablesViewStaysOpenForStoresAndClearsAndClosesOnRecall`.

### Expected runner additions (a prediction, not a result)

| Module | New methods | New occurrences | Expected total |
|---|---|---|---|
| `math/contracts` | 2 | 2 | 82 |
| `math/parser` | 0 | 0 | 118 |
| `math/engine-exact` | 2 | 2 | 600 |
| `core/designsystem` | 0 | 0 | 4 + 4 |
| `app` (debug and release) | 43 | 86 | 182 + 182 |
| **Total** | **47** | **90** | **1172** |

The 43 app methods are 38 in `MemorySessionTest`, 2 in `BoundEngineAdapterTest` and 3 in `ResourceAndThemeContractTest`. The new class should add one XML report per variant, giving 70. Actual discovery decides.

## 7. Static checks performed

| Check | Result |
|---|---|
| `git diff --check` for each source commit | Clean. The documentation commit keeps one existing Markdown line break (two trailing spaces) in `MASTER_ROADMAP.md`, which this check reports |
| Changed paths against the allowlist | All inside; none on the no-edit list |
| Brackets and string literals in the 15 changed Kotlin files | Balanced, using a small script and not a compiler |
| New imports | All used, none duplicated |
| Resource references from main source | No undefined and no unused string key |
| Both string files | Parse as XML; 240 equal keys, equal placeholders, no raw bidi controls |
| Expected texts in the new resource tests | Compared with the XML by script: equal |
| Sites that create a premise or change the bank | Three origin constructions and the bank mutators, all in `CalculationSession.kt` |
| Expected values in `MemorySessionTest` | Traced by hand through controller, adapter, history and engine |

## 8. Preservation

| Item | Result |
|---|---|
| `app.js`, `index.html`, `styles.css`, `Untitled-1.py` | SHA-256 equal to the values taken before the first edit |
| Historical APK | 9,111,682 bytes, SHA-256 `924F3087F31D34F036B1D4EF2121C10296E4E91D7CEC60C8F68DFB267617F654` |
| Six lockfiles | Git blobs equal to `feb62fa` |
| Remote `main` | Still `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0` when checked after the source freeze |
| Repository | Private; no `.github` directory, no workflow, zero Actions runs, no pull request, no tag |
| Batch 07 FAIL and D-46 | Historical record unchanged |

## 9. Deviations and limits

1. **Executor.** See section 1.
2. **Stage boundary.** The second commit contains the announcer mapping, two `CalculatorUiText` functions and 11 string keys per language that belong to presentation. The announcer covers its enum exhaustively, so without them that commit was expected not to compile.
3. **Nothing was compiled.** Type errors, Kotlin warnings, Compose problems and new lint findings remain possible. The author's reading cannot exclude them.
4. **Wording.** All Arabic text was written by the executor and needs review by a fluent reader. Three Ans-only labels became labels that name the slot.
5. **Interface behaviour** has no automated test: layout, large fonts, right-to-left rendering, keyboard traversal, focus return and TalkBack are `NOT RUN`. No accessibility compliance is claimed.
6. **Residuals R2 and R3** remain. Origin records describe a value and do not authenticate it, and the required check is relative to the captured premises.

No blocker was found and no path outside the authorization was needed.

## 10. Next gate

An independent source review of the exact candidate, proposed for Muse. After that, one guarded offline host-JVM and lint run would need its own D-45 renewal, since D-45 is consumed and expired. P04 stays `PARTIAL`. Production release stays `NO-GO`.
