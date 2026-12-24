# CAL-P04-SOVEREIGN-INTEGRATED-CLOSURE-01 — integrated P04 source candidate

**Date:** 2026-12-24 Cairo. **Order:** v1.0.0. **Contract:** [integrated closure](../architecture/P04-SOVEREIGN-INTEGRATED-CLOSURE-01-CONTRACT.md).
**Disposition:** IC-01 THROUGH IC-08 IMPLEMENTED AT SOURCE SCOPE — PUBLISHED — READY FOR INDEPENDENT INTEGRATED SOURCE REVIEW.
**Execution evidence:** none. No Gradle task, compiler, lint, test, CI, APK, emulator or device was used. Every statement about behavior below comes from reading the source.

## A. Executor and baseline

| Item | Value |
|---|---|
| Executor | Claude Opus 5.6 (`claude-opus-5-6`, Anthropic), Claude Code in the Claude desktop app on Windows 11 |
| Delegation | None. No subagent, second session or model switch |
| Independence | The same model wrote the 06D memory and variables code that this work extends. It accepts neither that code nor this |
| Launch HEAD / tree | `7501dc3c6492548ed470e835c8a1c46843fd79e2` / `fda40ef848439665e1284a8bebf410d52a22e004`, equal locally and on the remote |
| Protected remote `main` | `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0` / `9732cad41ebc09024fc87b28b205dd4346c8e7fe` |
| Workspace at launch | Clean, one worktree, no stash |
| Batch 09 evidence | 110 of 110 manifest rows match, including the raw log. Manifest `60e24da5…` unchanged |
| Repository | Private, 0 Actions runs, 0 workflows |
| Free space before | C: 90 GB, D: 58 GB |

**Frozen source: `9e59744dd2a0e16db32c7fc8ee47063094304653` / `ccb53146329146a76e29d4b29769414db278781e`.** The documentation commit that adds this report follows it and changes no source.

| Commit | Content |
|---|---|
| `47df53c2df1e31f8732b59d6a6aa194054b46088` | Warning fix, one test file |
| `fb0504a8b1e5da0ff58b0a300579874f1e97743a` | Digit profiles, saved-premise origin, verifier, math tests |
| `3efd9f6a303ea5e94acd1e4f1043cdf62671cde6` | Editing, schema 2, upgrade, session and storage tests |
| `9e59744dd2a0e16db32c7fc8ee47063094304653` | Controls, wording, drawing, presentation tests |

Only the last commit is a complete candidate. The earlier three are split for review and were not checked to build alone.

## B. Disposition

| Package | Result | Not established |
|---|---|---|
| IC-01 Editable history | IMPLEMENTED AT SOURCE SCOPE | Tests NOT RUN |
| IC-02 Durable exact history, schema 2 | IMPLEMENTED AT SOURCE SCOPE | Tests and Android storage NOT RUN |
| IC-03 Compatibility and upgrade | IMPLEMENTED AT SOURCE SCOPE | Restart and power loss NOT RUN |
| IC-04 Arabic-Indic digits | IMPLEMENTED AT SOURCE SCOPE | Tests, keyboards and drawing NOT RUN |
| IC-05 Integrity, privacy, lifecycle | IMPLEMENTED AT SOURCE SCOPE | Android lifecycle timing NOT RUN |
| IC-06 Experience and accessibility | IMPLEMENTED AT SOURCE SCOPE | PHYSICAL DEVICE NOT RUN, TalkBack NOT RUN, Arabic copy not reviewed by a fluent reader |
| IC-07 Warning closure | IMPLEMENTED AT SOURCE SCOPE | The zero-warning gate has not been rerun |
| IC-08 Regression coverage | 83 methods authored | All NOT RUN |

All eight are PENDING INDEPENDENT REVIEW. Search, sort, export, saved Mem or variables, other numerals, encryption and schema downgrade are UNIMPLEMENTED, and no control suggests otherwise.

## C. Mathematical contract

- Two profiles were added: literal localized (P04-CONTRACT-2 / P04-EBNF-2 / P04-EXACT-2) and bound localized (P04-CONTRACT-3 / P04-EBNF-3 / P04-EXACT-3). `CURRENT` and `BOUND` keep their tuples and still refuse Arabic-Indic digits.
- The accepted digits are ASCII and U+0660–U+0669, also mixed in one number. All other numerals, separators and format characters are refused.
- Tokens keep the raw spelling, and every offset counts raw UTF-16 units. The verifier has its own digit table and reads the raw source, so a wrong value from the parser fails the check.
- `HISTORICAL_UNTRUSTED` marks a premise read from saved history. It is always unchecked, and a result that uses one says so.
- Arithmetic, budgets, cancellation and trace rules did not change.

Normative text: [engine contract §13.3](../mathematics/ENGINE_CONTRACT.md).

## D. Durable schema

Schema 2 shares the file, store and owner of schema 1. It holds at most 100 records and at most 28 named values in each. Each record keeps the raw expression, exact result, options, check status, whole-tuple profile tag, and exactly the values that the expression names.

The largest possible file is 16 + 100 × 72,107 + 32 = **7,210,748 bytes**, below the 20 MiB limit, so every valid history fits. Schema 1 keeps its bytes and its 1,745,844-byte ceiling.

Decoding checks lengths and counts before it allocates. It then checks number form, names, origins, profile and identifiers again, and rejects the whole file on any violation. The SHA-256 trailer detects damage. It is not authentication, and nothing is encrypted.

The full byte layout, tags and derivation are in the [operand contract §23.4](../mathematics/P04-STRUCTURED-EXACT-OPERAND-CONTRACT.md).

## E. Migration and lifecycle

| Starting state | What happens |
|---|---|
| Saving off, user opts in | A schema-2 file is created, under a disclosure of what is stored |
| Schema 1 enabled | Loads, saves and clears as schema 1. Calculations with named values or Arabic-Indic digits stay in the session, and the screen says so |
| Upgrade confirmed | Records are rewritten as schema 2 with the same identifiers, order and content, read back, then replaced atomically |
| Upgrade fails or its outcome is unknown | Shown as a failure. The user reloads the file, which settles what is there. Nothing retries by itself |
| Corrupt or unsupported file | Stays blocked. It is never reset or overwritten silently |
| Schema 2 opened by an older build | Reported there as unsupported or too large. The user is told about this before choosing schema 2 |

A save needs a permit at dispatch, a matching accepted result at completion, and a second check after publication. Clear, disable, upgrade and failure end all earlier permits. A calculation already running when an upgrade starts therefore stays in the session.

## F. Experience and accessibility

- Every past calculation offers **Recall** and **Edit**, in both histories. When named values are involved, the card explains that Recall uses the captured values and Edit uses the current ones.
- Saved cards show the stored values as a preview and say that their origin is not verified. A result based on them reads "Arithmetic checked · Saved values not verified".
- The editor says whether *this* draft can be saved in the history that is enabled.
- Unicode layout would draw `١٢−٣` with its operands reversed. Such expressions are drawn left to right, and the added mark never enters the raw text, a copy or a file. Cursor, selection and error positions are mapped.
- Labels and formats match between English and Arabic. Recall and Edit have different spoken labels in each history. Controls use the existing Instrument components and tokens.

## G. Tests

| Suite | Batch 09 | Added | Expected | XML now |
|---|---:|---:|---:|---:|
| contracts | 82 | 7 | 89 | 6 |
| parser | 118 | 10 | 128 | 10 |
| exact engine | 600 | 8 | 608 | 27 |
| design system, debug + release | 4 + 4 | 0 | 4 + 4 | 1 + 1 |
| app debug | 244 | 58 | 302 | 22 |
| app release | 244 | 58 | 302 | 22 |
| **Total** | **1,296** | **141** | **1,437** | **89** |

A script compared the 1,296 Batch 09 cases with the source: each still has its method, with none removed, ignored or renamed. The new totals are derived from `@Test` methods and classes, not from a run. `BoundContractTest` was edited so that its origin matrix covers the new kind and profiles.

| Family | Methods | Examples of a change the tests must reject |
|---|---:|---|
| A. Math and source integrity | 25 | Shifted digit table; verifier trusting the parser's value; `Ans٢` read as `Ans`; P03 accepting the new digits |
| B. Editing and live authority | 15 | Edit reusing captured values; missing value treated as zero; undo restoring frozen premises; saved replay becoming Ans |
| C. Schema and hostile data | 13 | Trusting a length before checking it; trusting a recomputed digest; repairing a number; saving the whole bank |
| D. Migration and persistence | 17 | Silent upgrade; renumbered records; hiding a failed upgrade; a completion that refills a cleared history |
| E. UI and integration | 13 | Edit wired to Recall; one-tap upgrade; promise to save what the file cannot hold; reversed operands |

Each new test names the change it rejects in its own comment.

## H. Security and self-inspection

The sixteen paths in order §17 were traced through the source: raw digits to verifier; premises to result; result to both histories; stored record to replay; edit to live draft; upgrade of valid, corrupt and unsupported files; clear and disable during IO; completion after the host stops; duplicate and re-entrant completion; missing against zero; checked against unverified origin; oversized and resealed files; every enum and profile decision; older profiles and schemas; each control to its action; and test inventories. No defect is known to remain in them. This is the author's own reading and not acceptance.

| Check | Result |
|---|---|
| Lockfiles, build files, dependency metadata, manifest, permissions, backup rules, branding, startup media, design tokens | Unchanged |
| Four legacy files, historical APK, Batch 09 evidence | Hashes match |
| 42-path protected list from Batch 09 | 40 identical. The other two are `values/strings.xml` and `values-ar/strings.xml`, which the contract allows for locale text. No brand or intro string changed |
| Logging, network, analytics, account code in the change | None |
| Suppressions | None |

### Changed source paths

| Paths | Why |
|---|---|
| contracts: `ContractVersions`, `ComputationRequest`, `ExactBindingSnapshot`, `MathResult`, `Verification` | New profiles, origin kind and matching result rules |
| parser: `Lexer`, `TreeBuilder`, `ExpressionParser` | Digit policy, with raw spelling kept |
| engine: `ExactEngine`, `IndependentVerifier`, `SourceCorrespondence`, `Verifier`, `VerifierWork` | Profile selection, separate digit reading, saved-premise limitation |
| app: `CalculationSession`, `SessionCalculationHistory`, `LiveValueBank`, `ExactEngineAdapter` | Replay and edit, permits, refusal of saved premises as live values |
| app: `ExactHistoryCodec` (new), `HistoryCodec`, `HistoryStore`, `HistoryPersistenceController`, `AndroidHistoryFile` | Schema 2, upgrade, ordered IO, larger bounded read |
| app: `CalculatorScreen`, `CalculatorUiText`, `CalculatorViewModel`, `ResultPresentation`, `LeftToRightExpression` (new), both `strings.xml` | Controls, disclosures, speech, drawing |
| app: `MainActivity` | Passes the recall-or-edit choice to the two existing history callbacks |
| Tests: 6 changed, 7 new | Family coverage above, and IC-07 |

Documents changed: engine contract, operand contract, 06D specification, architecture decisions (ADR-0025), feature registry, verification standard, threat model, security baseline, roadmap, experience specification, history proposal, continuity, and this report. Each replaced deferral is named in the operand contract §23.1, the 06D specification §18, ADR-0025 and the experience specification §11.

## I. Publication

One ordinary, non-force, fast-forward push to `engineering/p04-direct-batch-01`. No PR, merge, tag or release, and no change to `main`. The final commit identity is reported outside this file, because a commit cannot contain its own hash.

## J. Handoff to the independent reviewer

Review the difference between `7501dc3` and the frozen source. Suggested order, most damaging first:

1. **Saved value gaining authority.** Try to make a value from a file become Ans, a checked origin or an accepted result through retry, fraction recovery, undo, redo, refresh, M± or a store. Start at `startDraftFromHistory`, `mintAns` and `LiveValueBank.put`.
2. **Hostile file.** Build a file with a valid digest that breaks one rule between fields. Start at `ExactHistoryCodec.isValid` and `readInteger`.
3. **Save after revocation.** Clear, disable or upgrade during a running calculation, during publication and during pending IO. Check the second admission check in `onWorkerCompleted`.
4. **Digit mapping.** Make the parser and verifier agree on a wrong value, or make an older profile accept a new digit.
5. **Upgrade.** Fail before, during and after the replacement, then reload. Check that the older bytes or the complete new file remain.
6. **Ceiling.** Recompute 72,107 and 7,210,748 independently, and check when the larger read limit applies.
7. **Drawing.** Check the offset mapping at line breaks, at both ends and inside a selection.
8. **Compilation risk.** Nothing was compiled. Look at `when` coverage over the new enum values, smart casts, and Compose `OffsetMapping` use.
9. **Tests that read source text.** `HistoryReuseUiContractTest` checks part of the wiring by reading files, because the ViewModel needs Android. It cannot prove that a control works on a screen.

No review order was prepared or issued.

## K. Remaining risks and deviations

- **Nothing compiled.** A compile error, a new warning or a failing new test is possible.
- **Unchecked mark is one step deep.** A value stored from a replay result is marked unchecked. A later calculation that uses it follows the existing D-11 rules, and its result does not mention the file.
- **Saved values are formatted on the main thread** when a record is recalled. The work is bounded to 28 values of at most 8,192 bits per component. Its cost on a slow phone was not measured.
- **Keyboard request changed** from ASCII to text, so that Arabic digits can be typed. Autocorrect stays off, and real keyboards were not tried.
- **The history file keeps its original name**, which contains `v1`, although it can now hold schema 2. Renaming it would have created a second store.
- **Turning saving on is one tap,** with the disclosure directly above the control. Only the upgrade, clear and delete actions ask for confirmation.
- **Unchanged limits:** storage may lose pending saves if the process ends, and power-loss behavior is not proven.

P04 stays PARTIAL and release stays NO-GO. D-45/B09 is consumed, and no new qualification is authorized. The device and signing work of P13 and P14 is still required. P05 was not started.
