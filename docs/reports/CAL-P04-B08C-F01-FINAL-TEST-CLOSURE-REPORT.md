# CAL-P04-B08C-F01-FINAL-TEST-CLOSURE — FINAL TEST-CLOSURE REPORT

- **Order:** `CAL-P04-B08C-F01-FINAL-TEST-CLOSURE`
- **Classification:** PRIVATE — INTERNAL ENGINEERING
- **Date:** 2026-12-24
- **Assigned Engineer (Order):** Helion
- **Actual Executor Identity:** Gemini Helium (extra-high effort) in Google Antigravity (exact internal provider/runtime model version string not separately exposed; not invented)
- **Architecture Authority:** GPT-6.2
- **Independent Reviewer (Prior Finding):** Claude Sonnet 5.6
- **Mode:** MINIMAL TEST-ONLY CORRECTION
- **Disposition:** **B08C-F01 CORRECTED AT SOURCE SCOPE — PUBLISHED — READY FOR GPT-6.2 FINAL DELTA VERIFICATION** *(Commit 02 published HEAD/tree verified from remote ref)*
- **Candidate Qualification Status:** `NOT RUN`
- **Batch 08 Status:** `FAIL` (`D-45/B08` **CONSUMED**)
- **P04 Status:** `PARTIAL`
- **Production Release Verdict:** `NO-GO`

---

## 1. Executor Attestation and Verified Baseline

- **Runtime environment:** Windows `NT 10.0.26300.0`, PowerShell `5.1.26100.10248`, Python 3 (read-only static inspection only), sole workspace `D:\Job\calculator` (single worktree).
- **Competing-writer check:** Clean working tree and index, no `.git` lock files, no active `git`, `gradle`, `java`, `kotlin`, or `studio` processes observed prior to mutation.
- **Delegation:** None (`0` subagents invoked).
- **Repository state:** Private `mohamedelsayedarmy95/SuperPower-Calculator` (`isPrivate=true`, default branch `main`, Actions `{"enabled":false,"sha_pinning_required":false}`, `0` workflows, `0` runs).
- **Pre-mutation free disk space:** `C:` `90.49` GiB (`97,163,137,024` B); `D:` `58.61` GiB (`62,933,917,696` B).

| Reference | Commit SHA | Tree SHA | Status |
|---|---|---|---|
| Baseline `engineering/p04-direct-batch-01` HEAD | `4a8692a529fb1dd02031ec07be83156af3ddf87a` | `f21544306bc85db5250e158754fc62f4b523e186` | Verified exact pre-mutation baseline |
| Previously reviewed frozen source | `6902b911b1cc0e1e1a2d8d272f11aa97eb24612e` | `beacaecb551ab97920e66167352bfb8779cb3d4a` | Verified unchanged production/resource baseline |
| Protected remote `main` | `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0` | `9732cad41ebc09024fc87b28b205dd4346c8e7fe` | Unchanged (local `main` preserved at `ef224d3`) |
| **Commit 01 — Frozen corrected source** (`test(android): scope intro dispatch regression assertions to their owners`) | `7dcece61712f335d47f39f00ebef72380d0e8ad2` | `0e6accd4485377192cf73de3fd52d3190e10bde8` | 1 test file, 1 method (`+13/-3`), `NOT RUN` |
| **Commit 02 — Documentation and continuity** (`docs(p04): record final focused test closure`) | Recover from published `engineering/p04-direct-batch-01` ref | Recover from published ref | Own future SHA intentionally not self-embedded |

---

## 2. Proven Defect and Exact Test-Only Correction

Claude Sonnet 5.6 independently confirmed no production, resource, or lifecycle defect in `6902b911b1cc0e1e1a2d8d272f11aa97eb24612e` and confirmed **B08C-F01**, a regression-test defect in `app/src/test/java/com/superpowercalculator/app/branding/BrandingResourceContractTest.kt` method `bf01_bf04_mainActivityAndOverlayWireExclusiveIsolationWithoutMutatingCalculator`:

- Original unscoped line 204 (`assertFalse(mainActivity.contains("override fun dispatchKeyEvent("))`) scanned all of `MainActivity.kt` and was guaranteed to fail on the legitimate adapter override at `MainActivity.kt:469`.
- Two related assertions in the same method were also file-wide rather than owner-scoped:
  - `windowCallbackController?.detach()` did not enforce the exact three teardown call sites in `MainActivity`.
  - `Build.VERSION.SDK_INT >= Build.VERSION_CODES.O` could match the unrelated `resolveMotionPreference()` check at `MainActivity.kt:282` even if the adapter guard at `MainActivity.kt:598` were removed.

### Verified Source Anchors (`MainActivity.kt`, unchanged)

- `class MainActivity : ComponentActivity()` — `1` occurrence, line `50`
- `internal fun mapAndroidKeyCodeToIntroKeyType(` — `1` occurrence, line `309`
- `internal class IntroWindowCallbackAdapter(` — `1` occurrence, line `448`
- `windowCallbackController?.detach()` inside `activityBody` — `3` occurrences:
  1. Line `71` — intro settlement (`onSnapshotChanged` when `!updated.blocksCalculatorInteraction`)
  2. Line `245` — host stop (`override fun onStop()`)
  3. Line `255` — host destruction (`override fun onDestroy()`)
- `override fun dispatchKeyEvent(` — `0` occurrences in `activityBody`; `1` occurrence in `adapterBody` at line `469` (`override fun dispatchKeyEvent(event: KeyEvent?): Boolean {`)
- `Build.VERSION.SDK_INT >= Build.VERSION_CODES.O` — line `282` in `resolveMotionPreference()` (unrelated); `1` occurrence in `adapterBody` at line `598` inside `override fun onPointerCaptureChanged(hasCapture: Boolean)` (lines `597–601`)

### Exact Before / After (`BrandingResourceContractTest.kt`, `+13 / -3`)

Before (lines 181, 197, 201, 204):

```kotlin
val mainActivity = File("src/main/java/com/superpowercalculator/app/MainActivity.kt").readText()
// ...
assertTrue(mainActivity.contains("windowCallbackController?.detach()"))
// ...
assertTrue(mainActivity.contains("Build.VERSION.SDK_INT >= Build.VERSION_CODES.O"))
// ...
assertFalse(mainActivity.contains("override fun dispatchKeyEvent("))
```

After (lines 181–215; test name and all unrelated assertions preserved verbatim):

```kotlin
val mainActivity = File("src/main/java/com/superpowercalculator/app/MainActivity.kt").readText()
val activityStart = mainActivity.indexOf("class MainActivity : ComponentActivity()")
val activityEnd = mainActivity.indexOf("internal fun mapAndroidKeyCodeToIntroKeyType(")
val adapterStart = mainActivity.indexOf("internal class IntroWindowCallbackAdapter(")

assertTrue(activityStart >= 0 && activityEnd > activityStart && adapterStart > activityEnd)

val activityBody = mainActivity.substring(activityStart, activityEnd)
val adapterBody = mainActivity.substring(adapterStart)
// ...
assertEquals(3, activityBody.split("windowCallbackController?.detach()").size - 1)
// ...
assertTrue(adapterBody.contains("Build.VERSION.SDK_INT >= Build.VERSION_CODES.O"))
// ...
assertFalse(activityBody.contains("override fun dispatchKeyEvent("))
assertTrue(adapterBody.contains("override fun dispatchKeyEvent(event: KeyEvent?): Boolean"))
```

Retained negative assertions (unchanged): `super.dispatchKeyEvent(`, `SuppressLint`, `@Suppress(`, `@file:Suppress`, plus `CalculatorViewModel` and `CalculationSessionController` checks against `BrandIntro.kt`.

---

## 3. Read-Only Static Falsification Results

Performed strictly in memory via read-only Python text analysis (zero production writes, zero Gradle, zero Kotlin compilation, zero JUnit, zero lint). **Static falsification is NOT executable qualification.**

| # | Check | Observed Result | Expected |
|---|---|---|---|
| 1 | Original unscoped line 204 assertion on actual `MainActivity.kt` | `False` (rejects legitimate line `469` adapter override) | Reject (`False`) |
| 2 | Corrected class-scoped assertions on actual `MainActivity.kt` | `all_pass = True` (anchors unique and ordered, `0` activity overrides, adapter override present, `3` detach calls, adapter API 26 guard present, all negative checks clean) | Accept (`True`) |
| 3 | Hypothetical `override fun dispatchKeyEvent(event: KeyEvent): Boolean` added inside `MainActivity` | `no_activity_dispatch_override = False`, `all_pass = False` | Reject (`False`) |
| 4 | Hypothetical removal/rename of `IntroWindowCallbackAdapter.dispatchKeyEvent` | `adapter_dispatch_override = False`, `all_pass = False` | Reject (`False`) |
| 5 | Hypothetical removal of each teardown call independently (`L71`, `L245`, `L255`) | `detach_count_actual = 2`, `detach_count_3 = False`, `all_pass = False` for all 3 | Reject (`False`) |
| 6 | Hypothetical removal of adapter API 26 guard (`L598`) | `unscoped_contains = True` (confirms prior imprecision via `L282`), `adapter_api26_guard = False`, `all_pass = False` | Reject (`False`) |
| 7 | Hypothetical injection of `super.dispatchKeyEvent(`, `@SuppressLint`, `@Suppress(`, `@file:Suppress` | Each corresponding negative assertion returned `False`, `all_pass = False` | Reject (`False`) |

Additional static checks: `BrandingResourceContractTest.kt` has `0` CRLF bytes, balanced braces/parentheses across a comment/string-aware scan, `10` `@Test` annotations (unchanged), and clean `git diff --check`.

---

## 4. Expected Qualification Inventory (`NOT RUN`)

No test methods were added, removed, or renamed; expected runner counts are unchanged:

| Suite | Static `@Test` Annotations | Expected Runner Cases | Status |
|---|---:|---:|---|
| Math contracts | 51 | 82 | `NOT RUN` (candidate) |
| Math parser | 54 | 118 | `NOT RUN` (candidate) |
| Math exact engine | 176 | 600 | `NOT RUN` (candidate) |
| Design system Debug | 4 | 4 | `NOT RUN` (candidate) |
| Design system Release | (shared 4) | 4 | `NOT RUN` (candidate) |
| App Debug | 244 | 244 | `NOT RUN` (candidate) |
| App Release | (shared 244) | 244 | `NOT RUN` (candidate) |
| **Total** | — | **1,296** | **`NOT RUN`** |

Expected fresh XML reports: **`78`**.

---

## 5. Clarifications, Preservation, and Remaining Limitations

- **`originalCallback` retention clarification:** Although `IntroWindowCallbackAdapter` is a non-inner class and clears its three interception closures on `deactivate()`, it holds `val originalCallback: Window.Callback`. On Android, `window.callback` is typically the `Activity` instance itself, so the adapter **indirectly retains the original `Activity`** while referenced (for example, if an external wrapper holds the adapter past teardown). No production comment in `MainActivity.kt` was modified to resolve this documentation observation.
- **Structural assertion limitation:** String/index-based structural assertions in `bf01_bf04_mainActivityAndOverlayWireExclusiveIsolationWithoutMutatingCalculator` verify text patterns within anchor ranges only; they do **not** establish Kotlin AST semantics, compilation, lint compliance, or Android runtime behavior.
- **Next qualification option (recorded only):** Claude Sonnet 5.6 recommended considering `--continue` for the next separately authorized qualification invocation so independent failures surface in one pass. Recorded for future consideration only; the existing Gradle harness was **not** modified and no invocation was launched.
- **Historical report preservation:** `docs/reports/CAL-P04-B08-FOCUSED-LINT-CORRECTION-01-REPORT.md` is preserved byte-for-byte.
- **Protected artifacts verified unchanged prior to commit/push:**
  - All 4 legacy files (`app.js` `7A548B87...`, `index.html` `CF207967...`, `styles.css` `29F288F2...`, `Untitled-1.py` `16C6F807...`).
  - Historical 07B-FINAL APK `app/build/outputs/apk/debug/app-debug.apk` (`924F3087F31D34F036B1D4EF2121C10296E4E91D7CEC60C8F68DFB267617F654`).
  - Sealed Batch 08 evidence (`72`-row manifest), 6 dependency lockfiles, `598` dependency pins, verification metadata, approved branding assets, and all production source files (identical to `6902b911...`).
- **Prohibitions honored:** Zero production changes, zero new test methods, zero Gradle/compilation/lint/JUnit invocations, zero dependency changes/downloads, zero expenditure, zero CI, zero APK/AAB generation, zero device/emulator operations, zero destructive Git commands, zero `main` changes, zero D-45 renewal or Batch 09 launch.
- **Next gate:** GPT-6.2 final delta verification of Commit 01 (`7dcece61712f335d47f39f00ebef72380d0e8ad2` / `0e6accd4485377192cf73de3fd52d3190e10bde8`) and Commit 02, followed by Director authorization for Batch 09 (if approved). Not another comprehensive independent review.
