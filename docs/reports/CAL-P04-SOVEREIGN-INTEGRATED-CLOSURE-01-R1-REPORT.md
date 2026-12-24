# CAL-P04-SOVEREIGN-INTEGRATED-CLOSURE-01-R1 — Source correction report

**The Director authorized R1 v1.0.0.** SR-01 through SR-09 are corrected in the frozen source. Compilation, lint, tests, and Android qualification are `NOT RUN`. A non-author must review this delta.

## A. Executor and baseline

Sol was the Director-assigned correction author. The runtime identifies as OpenAI Codex based on GPT-6, in Codex Desktop on Windows 11 Pro with PowerShell 7.7.0. The exact serving identifier is unavailable. I authored the preceding independent review and performed this correction without delegation.

Workspace `D:\Job\calculator`, single worktree on `engineering/p04-direct-batch-01`. The private repository is `mohamedelsayedarmy95/SuperPower-Calculator`. Local HEAD began at the Opus publication `279ca178861ac7966d38de46e5a9d01046f309ca` / `72b611ec96807d7460c5aadd842786bcfaed6531`. I verified the three intervening documentation-only commits and used a guarded fast-forward to the R1 launch `4fec095ae2468a0e7a63b429b1cfc3d24f5882bf` / `3f924201028e581d2399e831608a73a9ae4fc8c8`. The frozen Opus source is its ancestor `9e59744dd2a0e16db32c7fc8ee47063094304653` / `ccb53146329146a76e29d4b29769414db278781e`. The original integrated baseline is `7501dc3c6492548ed470e835c8a1c46843fd79e2` / `fda40ef848439665e1284a8bebf410d52a22e004`.

The launch continuity blob is `329de919f089aa5d57d9fab9ea5e649648fe30fe`. The binding adjudication is blob `fef18cedb7854997ea900c58564f276d7b01deb8`, published at `a5becf41244613a58a0f2ca61d504e2098c2983e` / `fb7c6d3e13f8b9207f68ee74e0c9576158beb010`. Protected remote `main` is `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0` / `9732cad41ebc09024fc87b28b205dd4346c8e7fe`. [Adjudication](CAL-P04-SOVEREIGN-INTEGRATED-CLOSURE-01-INDEPENDENT-REVIEW-ADJUDICATION.md)

## B. Closure by finding

| Finding | Source correction |
| --- | --- |
| SR-01 | Capture creation admission once on the logical intent. Authorize later updates only against an existing mapped UUID. Preserve retained mappings across confirmed upgrade and drop admission after control or failure. |
| SR-02 | After synchronous publication, recheck the current accepted result, session, host, revision, latest attempt, ordinary authority, entry identity, and captured evidence before durable handoff. |
| SR-03 | Override transformed editor text and its selection action with raw semantics on the existing node. Clear decorated history preview semantics and expose raw preview text. Tie selection-only events to the displayed revision. |
| SR-04 | Preserve CRLF, project both sides of a directional mark to one raw boundary, and end nonempty diagnostic ranges before a following synthetic mark. |
| SR-05 | Give the independent checker the expected source identity for localized literals and keep bound-name permission independent. Validate raw offsets, source ID, line, column, and group coordinates. |
| SR-06 | Check minimum-frame remaining-byte bounds for record and premise counts before allocating lists. |
| SR-07 | Require `VERIFIED_EXACT` or `NOT_CHECKED` at the typed premise boundary, together with the existing origin, profile, and slot checks. |
| SR-08 | Share the effective admission rule between UI eligibility and the persistence gate. Disclose localized session-only use in all unavailable states. Describe Recall as restoring input for a subsequent calculation. |
| SR-09 | Correct the conservative framing ceilings, disk readback sequence, and the distinction between Edit and authorized refresh. Preserve the historical report and adjudication. |

## C. Creation and retained-update authority

First dispatch captures the profile-specific epoch permit, or a denied null decision. Retry, representation and check refresh, fraction and optional-check recovery, and same-intent worker replacement preserve it. First current acceptance can queue `CREATE` under that epoch. A refresh queues `UPDATE_EXISTING` with the original permit and logical key. The ordered storage worker resolves the current mapping for that key, checks the permit, and requires the exact mapped UUID in the records under its captured store token.

An update can coalesce into a creation already queued under the same permit. An update queued while a creation is in flight can update its UUID once the creation commits and remains retained. In both cases, the original creation supplied the authority. An update cannot allocate a UUID. Confirmed upgrade carries forward the mappings it preserved and rotates the creation epoch. Clear and Disable carry no mappings forward, and eviction drops the corresponding mapping. Failure closes admission, and reload starts with an empty mapping. Session Clear separately revokes session admission without clearing the saved file.

## D. Publication and lifecycle

The formula worker releases its active slot, records the current accepted result, and publishes it synchronously. The final guard compares the actual accepted object and current identities, including the request sequence. A newer attempt remains distinguishable even when a listener restores the visible result. Host retirement can preserve the accepted rational for a fresh explicit D-11 Store. A reentrant effective Store retires ordinary authority. Storage independently gates admission at handoff and checks its own snapshot before IO. The reviewed reentrant cases are reducer interleavings. Android lifecycle timing remains `NOT RUN`.

## E. Accessibility and offsets

Cached Compose 1.7.6 bytecode shows that `CoreTextField` assigns transformed `EditableText`, raw selection, and an action that can map transformed coordinates. Its caller modifier precedes that semantics modifier. `LayoutNode` applies peer semantics from the inner modifier outward, and `SemanticsConfiguration.set` takes a supplied outer action. The editor uses that same-node behavior for raw text, raw ranges, and raw selection actions. The existing field continues to own native input, focus, and clipboard actions. Selection-only events use both the existing editor epoch and the displayed revision, since an IME can edit text within an epoch. Stale actions cannot restore an old expression. The visible expression heading and explicit read action remain available.

Material3 `Text` passes the caller modifier to `BasicText`. For a transformed preview the outer clearing modifier supplies the raw preview on the same text node. The history actions are siblings and keep their semantics. The transformed editor returns unavailable for the drawing-relative text layout when a raw semantics consumer asks for it. Preview semantics omit that layout action. Character, word, and paragraph traversal can use the raw text. Layout-dependent line or page movement and character bounds need focused Android verification. ASCII and ordinary untransformed fields keep their existing semantics.

For raw `١٢\n٣`, the forward offsets are `[1,2,3,5,6]` and the inverse offsets are `[0,0,1,2,3,3,4]`. The adjacent offsets around the paragraph mark both resolve to raw boundary 3. CRLF is kept adjacent. Nonempty diagnostic ranges use the position immediately after the last raw unit. A diagnostic only draws against the matching layout input.

## F. Localized independent verification

The independent input passes strict expected source identity for bound requests and both localized profiles. Bound-name permission follows the captured binding environment. The verifier independently checks all raw source coordinates and grouping spans on localized literals, including CRLF. The legacy literal coordinate policy and all version tuples remain in force. The verifier still derives Arabic-Indic digit values from the raw spelling. The prior wrong-digit-payload regression is retained. The evaluator algorithms and budgets are untouched.

## G. Decoder and typed observations

| Frame | Minimum |
| --- | ---: |
| Rational | Two signed integers at 4-byte length plus 1-byte minimum each = 10 B |
| Premise | Four tags plus minimum rational = 14 B |
| Record | UUID 16 + four tags 4 + minimum expression 5 + minimum rational 10 + count 1 = 36 B |

The decoder compares each bounded count with the remaining bytes divided by its minimum frame size. The count test distinguishes early framing rejection from an unsupported-profile diagnosis in the partial frame. The guard dominates the allocation in source. The typed predicate rejects failed, inconclusive, and approximate origin dispositions, preserves unchecked historical bound premises, and excludes zero-baseline origins. Wire tags, rational limits, schema versions, and the SHA-256 corruption-detection role are unchanged.

## H. Save eligibility and bilingual UX

The process owner obtains creation permits from `HistoryPersistenceUi.admitsCalculations` and the corresponding schema-2 rule. Enabled storage may admit new work during ordinary SAVE. LOAD, ENABLE, CLEAR, DISABLE, UPGRADE, and failed, blocked, or unloaded storage do not grant permits. A healthy schema-1 store accepts only the original literal profile. Both localized and named drafts disclose session-only behavior when their format is ineligible. The English and Arabic files have 265 resource keys each with matching key sets and format contracts. The copy describes when a new calculation is eligible and keeps filesystem failure visible through existing controls. Fluent Arabic and Android spoken wording remain open.

## I. Superseding documentation

This clarification supersedes Opus report §D's tight-maximum wording, §E's disk-readback order, and the broad immutability wording associated with §F. The original report stays byte-identical.

- Configured record ceiling **72,107 B** and file ceiling **7,210,748 B**. The 28 names consume 32 one-byte units, so the tight codec bounds are **72,043 B** and **7,204,348 B**. The existing fixture uses **7,198,948 B**. Schema 1 retains **1,745,844 B**. The tighter values describe codec framing and validation.
- The owner encodes, decodes and validates the generated bytes in memory, verifies the current storage precondition, performs replacement, then requires equal disk readback before success.
- Edit preserves the original observation. An independently authorized refresh can update its existing observation.

The operand and engine contracts, ADR-0025, experience specification, threat model, and security baseline carry the relevant clarifications.

## J. Regression reconciliation

Retained all **530** Batch 09 method identities (including the Java parser test) and **83** Opus-added methods. Batch 09 retains its historical 1,296 observed passing JVM occurrences in 78 reports and strict failure on the historical compiler-warning gate. The frozen Opus candidate contributes 141 expected occurrences. R1 adds **25 methods** (22 app, 3 math) and **47 expected occurrences**, with no added test classes.

| Suite | Before R1 expected | R1 expected | XML |
| --- | ---: | ---: | ---: |
| Math contracts | 89 | 89 | 6 |
| Math parser | 128 | 128 | 10 |
| Exact engine | 608 | 611 | 27 |
| Design System Debug | 4 | 4 | 1 |
| Design System Release | 4 | 4 | 1 |
| App Debug | 302 | 324 | 22 |
| App Release | 302 | 324 | 22 |
| **Total** | **1,437** | **1,484** | **89** |

`rawOffsetsSurviveDrawing` now maps both sides of the inserted paragraph mark to raw offset 3 (SR-04). `theEditorSaysWhatWillHappenToThisDraft` requires explicit localized session-only text when unavailable and covers every control work state (SR-08). `editingAPastCalculationIsLabelledAsANewCalculation` pins the Edit guarantee and Recall-then-Calculate copy (SR-08/09). All three retain their method identities. The Ans, memory, and history-reuse fixtures accept the explicit write-kind callback. Existing persistence tests label their synthetic admissions as creates or updates and retain their behavioral assertions. The localized test fixture accepts forged spans and grouping metadata, and its existing callers still use the original valid defaults. The IC-07 constant and its two executable references are unchanged.

## K. Static falsification and authored regressions

The corrected paths were inspected, alongside the cached Compose action and merge contracts. Git and in-memory inspection verified source scope, testcase identities, resource parity, frame arithmetic, and the placement of the authority and allocation guards. The following method inventory states the negative mutation each regression is meant to reject. No methods were executed.

| Test class | New methods and negative mutations |
| --- | --- |
| `HistoryPersistenceControllerTest` | `clearedSavedRecordCannotBeRecreatedByARepresentationRefresh` rejects writing the cleared row on a decimal refresh and checks a later fresh Calculate. `checkRefreshAfterSavedClearKeepsTheResultInSessionOnly` rejects a new creation on check refresh. `retryAfterSavedClearCannotUseTheNewEpoch` rejects acquiring a permit on retry. `upgradeCannotGrantCreationToAnOriginallyIneligibleBoundIntent` rejects replacing denied admission after upgrade. `firstAcceptanceThroughRecoveryAfterClearCannotSaveTheOldIntent` rejects acquisition during fraction or optional-check recovery. `refreshAfterDisableAndReenableCannotRecreateTheOldObservation` rejects using the replacement file for an old intent. `refreshQueuedBehindEvictionCannotAllocateAReplacementUuid` rejects update fallback insertion after the earlier write evicts the record. `refreshWhileCreationIsInFlightUpdatesTheSameUuid` rejects dropping a valid update or allocating another UUID. |
| `HistoryPersistenceControllerTest` continued | `reentrantHostRetirementOrStorePreventsDurableHandoff` rejects handing off after host retirement or an effective Store. `reentrantRepresentationAttemptSupersedesTheOuterAcceptance` rejects the outer handoff once a newer attempt starts. `reentrantSessionClearOrDisposalPreventsDurableHandoff` rejects sending a revoked entry after either action. `reentrantForeignAndDuplicateCompletionsCannotSubmitHistory` rejects accepting a retired foreign callback or submitting an accepted callback twice. `saveDisclosureTracksTheRealAdmissionGateAcrossControlsAndOrdinaryWrites` rejects eligibility during a control or loss of eligibility during ordinary SAVE. The existing confirmed-upgrade test still requires its retained UUID to update. |
| `LeftToRightExpressionTest` | `crlfAndIsolatedCrKeepTheirRawBoundary` rejects splitting CRLF or mapping a mark to the old paragraph. `consecutiveAndTrailingBreaksKeepBothEndsBounded` rejects an extraneous trailing mark or drift across an empty line. `surrogateSelectionAndDiagnosticRangesStayInTheirParagraph` rejects splitting a raw code point or extending a diagnostic past the boundary. `rawEditorSemanticsUseRawSelectionForBothKindsOfAction` rejects retaining decorated text, the drawing-relative action, or discarding normal copy semantics. `rawSemanticSelectionUsesTheNormalEditorEventBoundary` rejects an invalid surrogate selection or stale replacement of an IME-edited draft. `historyPreviewSemanticsExposeOnlyTheOriginalText` rejects a decorated semantic text or a drawn layout action in the replacement semantics. |
| `LocalizedDigitEngineTest` | `localizedLiteralChecksTheEntireRawSpan` rejects forged start, end, source ID, line, or column while preserving the legacy fixture. `localizedLiteralChecksGroupingIdentityAndBothBoundaries` rejects forged group identity or coordinates. `localizedLiteralStillRejectsAWellMappedBoundNameNode` rejects conflating strict coordinates with name permission. |
| `ExactHistoryCodecTest` | `impossibleCountsTakePrecedenceOverUnknownProfileTags` rejects parsing a partial frame before validating its count. `minimumFramesCanExactlyFillTheRemainingBytes` rejects an overestimated minimum frame. `typedObservationsRejectNonExactPremiseDispositionsBeforeWireProcessing` rejects allowing impossible dispositions through typed validation. |

## L. Preservation

All rows in the five evidence manifests were independently rehashed. The authoritative Batch 09 manifest is 110 rows at `60e24da57a764d4988e7d504cf54b3f4ddb53fea507d022c0a8d645e9d00afce`. Historical manifests were Batch 07 (140 rows), its requalification (165), final reconciliation (8), and Batch 08 (72). Their manifest hashes match the retained Batch 09 postflight record.

All **598** pinned cached artifacts and **six** locks matched. Forty protected paths were byte-identical to the Batch 09 inventory. The only two exceptions are the authorized locale strings. The legacy files, branding, startup code and media, Android manifest, backup rules, and build configuration were preserved. The historical APK remains 9,111,682 bytes at `924f3087f31d34f036b1d4ef2121c10296e4e91d7cec60c8f68dfb267617f654`.

Free space before sync was C: 94,212,247,552 B and D: 61,573,222,400 B. After source freeze it was C: 94,135,734,272 B and D: 61,572,644,864 B. These are drive observations. No cache cleanup or historical evidence mutation occurred.

## M. Frozen source and publication

The frozen source is `f6e7b45a5305db46c026e94aa950516b3d290cd7` / tree `33d1a8b4a11b7cc98cf2c2ea7811c02bef8cee32`, five linear source commits after launch (`e7bda8b`, `d5222dd`, `da242cd`, `3f8dc93`, `f6e7b45`). This documentation handoff follows that source commit. Its own publication SHA and tree are reported after remote verification.

### Paths changed from launch

- `app/src/main/java/com/superpowercalculator/app/calculator/` — `CalculationSession.kt`, `CalculatorScreen.kt`, `CalculatorUiText.kt`, `CalculatorViewModel.kt`, `ExactHistoryCodec.kt`, `ExpressionSemantics.kt` (new), `HistoryPersistenceController.kt`, `LeftToRightExpression.kt`.
- App resources — `app/src/main/res/values/strings.xml`, `app/src/main/res/values-ar/strings.xml`.
- `app/src/test/java/com/superpowercalculator/app/calculator/` — `AnsSessionTest.kt`, `ExactHistoryCodecTest.kt`, `HistoryPersistenceControllerTest.kt`, `HistoryReuseSessionTest.kt`, `HistoryReuseUiContractTest.kt`, `LeftToRightExpressionTest.kt`, `MemorySessionTest.kt`. Also `app/src/test/java/com/superpowercalculator/app/ResourceAndThemeContractTest.kt`.
- `math/engine-exact/src/main/kotlin/com/superpowercalculator/math/engine/exact/` — `IndependentVerifier.kt`, `SourceCorrespondence.kt`. Test — `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/LocalizedDigitEngineTest.kt`.
- Documentation — `docs/architecture/ARCHITECTURE_DECISIONS.md`, `docs/design/P04-NEON-EXPERIENCE-SPEC.md`, `docs/mathematics/ENGINE_CONTRACT.md`, `docs/mathematics/P04-STRUCTURED-EXACT-OPERAND-CONTRACT.md`, `docs/security/SECURITY_BASELINE.md`, `docs/security/THREAT_MODEL.md`, canonical continuity, and this report (new).

## N. Remaining limitations and next gate

The author’s static evidence establishes the scoped source paths and assertions. No R1 compile, lint, JUnit, Gradle, CI, APK, emulator, or device work occurred. Actual warnings, process restart, power-loss recovery, resource latency and memory, accessibility traversal and layout, Arabic wording, and IME remain unverified. A different non-author reviewer must review the frozen delta before any separately authorized qualification. D-45/B09 remains consumed and Batch 10 is not authorized. P04 stays PARTIAL and release stays NO-GO. P13 and P14 remain mandatory. P05 was not started.
