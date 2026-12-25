# CAL-P05-B1-SOURCE-CORRECTION-01 — independent focused re-review of CP-1 to CP-5

**Date:** 2026-12-25 Cairo. **Reviewer:** Claude Opus 5.6 (`claude-opus-5-6`), under Director order CAL-P05-B1-SOVEREIGN-AUTONOMOUS-CLOSURE-02. **Author of the reviewed work:** GPT-6.2.

**Reviewed candidate:** `fe71657b849f48dd2bbba5a887e26202352a03ca` / `e08cda84c670454d5c7959fb374fffd13831b87a`.

**Verdict: PARTIALLY ACCEPTED AT SOURCE SCOPE.** I found no defect in the production arithmetic or in the independent checker's mathematics. Two things are not acceptable as they stand: the API 24 gate does not meet R-06, and the test-only injection seam uses a forged candidate before checking it.

This verdict was written and published before any reviewed source was changed. Nothing in it was compiled or run as project evidence.

## 1. Package verdicts

| Package | Verdict | Reason |
|---|---|---|
| CP-1 compiler lowering | ACCEPTED AT SOURCE SCOPE | The pinned Kotlin 2.1.0 compiler defines all three options, and its defaults would otherwise use `invokedynamic`. What the compiler actually emits is still unobserved. |
| CP-2 API gate | NOT ACCEPTED as a complete R-06 gate | Identity, descriptor membership, `SourceFile`, reference closure and sealing are real improvements. N01 to N03 leave unlisted uses that pass in silence. |
| CP-3 nonsquare witness | ACCEPTED AT SOURCE SCOPE | The proof is sound, bounded and independent of the evaluator (section 5). |
| CP-4 vectors and seam | PARTIALLY ACCEPTED | The vectors are right. The seam has the wrong order (N06) and does not bind working precision (N07). |
| CP-5 shared root grid and records | ACCEPTED AT SOURCE SCOPE | Endpoints are unchanged in meaning, the 54-credit count is exact, and `EXPECTED_OPERATOR` was unreachable. |

## 2. Candidate and checkpoint

| Item | Verified |
|---|---|
| Remote engineering HEAD / protected `main` | `fe71657b…` / `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0` |
| Corrected source | `4c6c7f73407acb900f49bfc57b4eea6872bfc98f` / `ab2694916cda667c869ec483c18cf118db07a727`; the closing commit changes two documents only |
| Review baseline | `e8a97d357911605cf03fa37cc734ec4b1b042e75` / `e460a91829d4f775cfbf18b911c8320239fe8d7e`; linear history, no merges |
| Delta from baseline | 25 paths; the other 322 blobs unchanged |
| Inventory | 19 production Kotlin files with 19/19 matching blob identities; 169 JUnit methods; 11 Python audit tests; 34 classes and 102 members allowlisted; 143 file/descriptor associations; 148 external and 84 ambiguous name rows |
| Protected baseline | Four legacy files, six lockfiles, verification metadata `b6564678de3370c41a4413c9295e68d1c9244891` and 598 SHA-256 pins, all unchanged |
| Local checkout | `7f991f7331e00ba6c7cfbfb7e9eb45a3aca4be12`, clean, 19 commits behind; left untouched because local sync needs its own authority |
| GitHub | Private repository, Actions disabled, 0 workflows, 0 runs |
| Free space at start | C: 79 GB, D: 61 GB |

## 3. Method and limits

- **Reading.** The mandatory reading I omitted from my previous review is complete: `AGENTS.md`, the whole continuity record, the P05 architecture, amendment and ratified clauses, the mathematics, governance, quality, security, release, roadmap, architecture and feature documents, and every B1 report.
- **Reviewer model.** I transliterated the frozen kernel, parser, evaluator, checker and accounting into Python by hand and compared it with separate exact and 900-digit decimal oracles. Its results are labelled ANALYTICALLY PREDICTED. It is not project execution, and no finding depends on it alone.
- **Installed metadata.** I read API levels from the installed SDK's `api-versions.xml`, compiler options from the cached Kotlin 2.1.0 compiler, and reference shapes from class files that sibling modules had already produced.
- **Not run:** Gradle, compiler, lint, JUnit, the Python gate and its tests, any device. No project code was imported. No paid connector was used.
- **Limits.** Clauses R-01 to R-07 were drafted by the same model family as this reviewer. For reading, I exported the frozen tree to a temporary folder outside the workspace; it was never built and is not a second workspace.

## 4. New findings

N01, N02 and N03 block acceptance of R-06. No finding changes a numerical result.

### N01 — The compiled gate ignores platform members reached through module classes

- **Severity / class:** MEDIUM — PROVEN SOURCE DEFECT. **Location:** `audit/api24_gate.py:284-297`. **Clause:** R-06, an unlisted platform member must fail.
- **Mechanism:** a member reference is skipped when its owner is in the module package. The compiler names the receiver's own type as owner, so an inherited platform member carries a module owner.
- **Counterexample:** `NumericLimitReached.printStackTrace()V` is unlisted and would pass. `e.limit.name` (`ScientificEngine.kt:232`) is `Enum.name` emitted on `NumericLimit`, so its reviewed row would be reported as unobserved. Sibling class files show the pattern: `hashCode`, `ordinal` and `name` on 11, 6 and 1 module owners.
- **Expected / established:** reject unless declared by the module or allowlisted on the platform ancestor / accepted in silence.
- **Impact:** the backstop for the source scan has a hole. **Remediation:** record declared members and parents, and resolve each module-owned reference through them. **Regression:** synthetic inherited-member classes.

### N02 — The source scan drops a platform call when the module declares the same name

- **Severity / class:** MEDIUM — PROVEN SOURCE DEFECT. **Location:** `audit/api24_gate.py:42, 67-79`. **Clause:** R-06 and amendment §7, the scan must detect unlisted calls.
- **Mechanism:** a name declared in any module file is removed everywhere, unless it is in a hand-written list. The declaration pattern also matches `BigInteger::class`, which makes `BigInteger` count as declared by the module.
- **Counterexample:** `Math.floor(x)` reports nothing: `floor` is declared at `ScientificIntervals.kt:22`, and `Math` is neither preceded by a dot nor followed by a parenthesis.
- **Expected / established:** each collision is listed for review / 64 present file/name pairs share a name with a member of an allowlisted platform class (Kotlin property spellings included) and are not listed.
- **Impact:** a reviewer is not shown the name that needs review. **Remediation:** derive the collision set from SDK metadata. **Regression:** the counterexample as a gate test.

### N03 — The scan sees names only in call positions

- **Severity / class:** MEDIUM — PROVEN SOURCE DEFECT. **Location:** `audit/api24_gate.py:40, 61, 77-79`. **Clause:** amendment §7, Kotlin extensions and operator lowering.
- **Mechanism:** a name is observed only after a dot or `::`, or before a parenthesis. Infix calls, type-only names, class literals, receiver-less trailing lambdas, nested generic calls and code after a `package …;` header are not.
- **Counterexample:** `n ushr 1` (`IndependentSourceProof.kt:27`), `9 downTo 0` (`IndependentCertificateChecker.kt:158`).
- **Expected / established:** every external name is classified / 97 present file/name pairs are absent from the inventory, and the scan is written to pass without them.
- **Remediation:** observe every identifier except language keywords. **Regression:** one gate test per omitted form.

### N04 — `BigDecimal` division by `/` is invisible to the source scan

- **Severity / class:** LOW — PROVEN SOURCE DEFECT. **Location:** `audit/api24_gate.py:77-79`. **Clause:** R-06 prohibits Kotlin `/` on `BigDecimal`.
- **Established:** operators are not scanned. All nine present `/` uses divide by an integer literal, so no violation exists. The compiled gate would reject the lowered call.
- **Remediation:** admit `/` and `%` only before an integer literal. **Regression:** gate test with `left / right`.

### N05 — Class-file handling accepts some malformed or incomplete input without saying so

- **Severity / class:** LOW — PROVEN SOURCE DEFECT. **Location:** `audit/api24_gate.py:162-281, 300-337`. **Clause:** fail-closed compiled evidence.
- **Established:** a malformed descriptor yields no classes instead of an error; the minor version is ignored; method-handle and dynamic constants are parsed rather than refused, which leaves their detection to the bootstrap owner; coverage of the sources rests on a hand-written class list; Kotlin runtime owners are accepted by prefix and not printed; the build file that carries the CP-1 options is outside the seal; 27 descriptor rows are referred to by no name row, and 50 of 84 "module or platform" rows give no descriptor.
- **Remediation:** strict descriptor grammar, explicit rejection, per-source coverage, and reporting. **Regression:** negative fixtures.

### N06 — A forged candidate is used before it is checked

- **Severity / class:** LOW, test path only — PROVEN SOURCE DEFECT, outcomes ANALYTICALLY PREDICTED. **Location:** `ScientificEngine.kt:288-302`. **Clause:** order §12, a mismatch is always ERROR.
- **Mechanism:** after injection the coordinator reads `candidate.result` and rounds the forged interval with the evaluator, and only then calls the checker.
- **Counterexamples for `sqrt(2)`:** empty evidence gives `INTERNAL_ERROR`; interval `[1, 2]` gives `INCONCLUSIVE`; endpoint scale 9,000 or 40,000 bits gives `RESOURCE_LIMIT`. The two CP-4 seam tests forge an exact value, which skips rounding, so they cannot show this.
- **Impact:** no unchecked value can be published. The mismatch rule is untested for these inputs, and a rounding claim cannot be forged at engine level at all.
- **Remediation:** round the evaluator's own result, then let the seam replace the complete claim, and read nothing from it before the check. **Regression:** each counterexample under both policies.

### N07 — The checked working precision is not tied to the published one

- **Severity / class:** LOW — PROVEN SOURCE DEFECT. **Location:** `IndependentSourceProof.kt:105-107`, `ScientificEngine.kt:316`. **Clause:** metadata must describe the evidence that was checked.
- **Counterexample:** a P16 candidate that claims 64 working digits is accepted and published as a 32-digit pass. The checker only requires some scheduled value.
- **Impact:** test path only; the evaluator always supplies the right value. **Remediation:** require the claimed precision to equal the pass. **Regression:** that candidate must be a mismatch.

### N08 — Literal evidence is rebuilt before the cheap claims are tested

- **Severity / class:** LOW — PROVEN SOURCE DEFECT. **Location:** `IndependentSourceProof.kt:45-74`. **Clause:** order §11, malformed evidence must not spend verifier quota first.
- **Counterexample:** a claimed value of −1 for a 30-digit literal with three verifier operations left is reported as an unavailable check, not a mismatch.
- **Remediation:** test sign, size and reduction first. **Regression:** the counterexample.

### N09 — Regression tests do not name the finding they cover

- **Severity / class:** LOW — SOURCE INSPECTED. **Location:** the six JUnit classes and `test_api24_gate.py`. **Clause:** `VERIFICATION_STANDARD.md` §3.6.
- **Remediation:** name the finding in each regression test.

### N10 — Small record drift

- **Severity / class:** INFO — SOURCE INSPECTED. Comments still call finished parts "future" (`NumericLedger.kt:139`, `ScientificEvidence.kt:8`, `DirectedDecimals.kt:35`). `IndependentArithmetic.kt:42-43` states the same bound twice. The feature registry has no B1 source entry, the verification standard still says P05 has not started, and the architecture table gives no status for this module.

Remaining acceptance for every finding: correction, a non-author review of it, and the authorized runs in section 9.

## 5. Mathematical and adversarial analysis

| Question | Result | Evidence |
|---|---|---|
| Witness soundness | `r² < n < (r+1)²` proves `n` is not a square. A reduced nonnegative rational has a rational root only if both components are squares, so one nonsquare component is enough. Equality at either end, a negative or oversized `r`, a missing witness and a witness on any other rule are all rejected. | MATHEMATICALLY ESTABLISHED |
| Witness cost | Two products, one addition and two comparisons: 5 credits, preceded by sign and size tests that allocate nothing | SOURCE INSPECTED |
| `sqrt(2)` at 32 digits | 1 exponent + 11 scaling + 1 quotient + 35 Newton + 1 + 4 + 1 = 54 credits | MATHEMATICALLY ESTABLISHED |
| `EXPECTED_OPERATOR` | All 579,195 token sequences of up to five tokens, and 120,000 longer ones, reach no internal parser state | ANALYTICALLY PREDICTED |
| Component boundary | `10^2466` has 8,192 bits and is accepted; `10^2467` has 8,196 and is refused; `1.0041667^360` needs 8,374 | MATHEMATICALLY ESTABLISHED |
| Extreme scale | `(sqrt(2)/10^1000/10^1000)^2` succeeds at P16, P34 and P50; P100 reaches the error-exponent limit, 4,115 over 4,096 | ANALYTICALLY PREDICTED |
| Cancellation to zero | `sqrt(2)*sqrt(2)-2` and its reciprocal stay `INCONCLUSIVE` at every preset | ANALYTICALLY PREDICTED |
| Large work | `sqrt(2)^1000` at P100 needs 223 evaluator and 889 verifier operations; twenty 190-digit roots at P34 need 3,068 and 2,841 of 10,000. About 100 plain roots fit; 140 exceed the ratified quota. | ANALYTICALLY PREDICTED |
| Correct results | 24,000 random expressions against independent oracles: containment, half-even rounding, error bound and domain all correct | ANALYTICALLY PREDICTED |
| Forged evidence | 36,000 altered certificates: no false claim accepted; every refusal was a mismatch. The only accepted alteration was N07. | ANALYTICALLY PREDICTED |
| Limits and interruption | 17 counters lowered one at a time over nine expressions and both policies, and 16,176 cancellation and deadline points: correct outcome each time, workspace back to zero | ANALYTICALLY PREDICTED |
| Test expectations | 136 JUnit expectations recomputed; all agree | ANALYTICALLY PREDICTED |

## 6. Earlier findings

| Finding | Disposition |
|---|---|
| A01 lowering | Closed at source scope; emitted references unobserved |
| A02 source names | Open: N02, N03, N04 |
| A03 compiled closure | Improved, still open: N01, N05 and fresh output |
| A04 vectors and mismatch mapping | Vectors closed at source scope; mismatch mapping open for forged intervals (N06) |
| A05 irrationality proof | Closed at source scope; multi-root workloads predicted feasible |
| A06 error exponent | Closed at source scope |
| A07 early size test | Closed for rationals and decimals; literals open (N08) |
| A08 roadmap | Closed; remaining drift in N10 |
| A09 display text | Closed |
| A10 root grid, parser fallback | Closed |
| A11 threat boundary | Closed as documentation; constructor visibility to be inspected in compiled output |

## 7. Ratified clauses

R-01 to R-05 and R-07: satisfied at source scope. Division costs 20 credits, or 24 when all four negations are needed, which matches R-07. **R-06: not satisfied** (N01, N02, N03). All 34 classes and 102 members in the allowlist do exist at API 24 or lower according to the installed SDK metadata; the gap is in finding uses, not in the list.

## 8. Corrections to my previous review

- It spent two paid connector credits and did not finish the mandatory reading. This review used none and completed the reading.
- N01, N05, N08 and the stale comments in N10 were already present at `e8a97d35`, and I did not report them.
- A02, as recorded, does not say that a name declared by the module can hide a platform call. That is the hole in N02.

## 9. Remaining gates

Local sync, offline resolution of the seventh lockfile, zero-warning compilation, the compiled API scan on fresh output, the Python audit tests and JUnit each need separate Director authority. All are NOT RUN. D-45/B10 stays CONSUMED, full P04 PARTIAL, physical P13/P14 mandatory, production NO-GO.
