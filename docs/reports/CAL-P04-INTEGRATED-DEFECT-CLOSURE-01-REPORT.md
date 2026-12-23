# CAL-P04-INTEGRATED-DEFECT-CLOSURE-01 — IMPLEMENTATION REPORT

**Order:** `CAL-P04-INTEGRATED-DEFECT-CLOSURE-01` (Version 1.0.0)  
**Classification:** PRIVATE — INTERNAL ENGINEERING  
**Date:** 2026-12-23  
**Primary Correction Engineer:** Neon  
**Architecture and Security Authority:** GPT-6.2  
**Independent Review Basis:** Claude Sonnet 5.6 (read-only integrated source review)  
**Status:** `SOURCE_IMPLEMENTED` / `NOT RUN` (awaiting focused independent source review and separate Android qualification)  
**P04 Status:** `PARTIAL`  
**Production Release Verdict:** `NO-GO`

---

## 1. Executor Attestation and Verified Baseline

- **Actual model identity:** Gemini Neon in Antigravity (high reasoning effort; exact internal runtime model ID string is not exposed to the executor and is not fabricated).
- **Provider / environment:** Google Antigravity on Windows 11, PowerShell 5.1, sole authorized workspace `D:\Job\calculator`.
- **Filesystem & GitHub access:** Direct local read/write inside `D:\Job\calculator`; pre-authenticated GitHub CLI (`mohamedelsayedarmy95`) against private `mohamedelsayedarmy95/SuperPower-Calculator` (`Actions enabled=false`, `0` workflows, `0` runs).
- **Delegation:** None.
- **Material limitations:** Under this order, Gradle execution, Android compilation, Android Lint, JUnit execution, APK/AAB builds, emulator execution, and physical-device operations are strictly prohibited (`D-45` remains consumed and expired). All corrections and tests are statically verified only (`NOT RUN`).

### Verified Baseline and Commit Identities

| Reference | Commit SHA | Tree SHA | Disposition |
|---|---|---|---|
| Launch `engineering/p04-direct-batch-01` HEAD | `980fe0b97ac991d410146b9659d0701d5de8f37d` | `e42c80f4104332bdc33f084fe97aa0898699026f` | Verified pre-mutation baseline |
| Frozen integrated source before corrections | `25ed42b13171b5ae6be4e03267f6cbde1600c972` | `5957bf6ff2601eea0f26c66ad11f50cf61fbd58c` | Preserved in ancestry |
| Frozen Opus 5.6 06D source | `ee6307b083a43d4a38a7bfea0bafbb0eb300c621` | `870c77e3f4cb021615c227f5ac2af857d24b9c56` | Preserved in ancestry |
| Protected remote `main` | `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0` | `9732cad41ebc09024fc87b28b205dd4346c8e7fe` | Untouched |
| Last locally qualified source (`1,082` PASS / `68` XML) | `feb62fa73b383e5462dbe9637f454c0147b11c2d` | `6c70b21680e18909c8a88dc2b8f3ec0367506425` | Preserved in ancestry |
| Commit 01 (`fix(startup): make native media acquisition failure-atomic`) | `1b35bcbb5421c58a19babf75e1df1f2988e3f9af` | `c01133acfe2e0b8c8efae51fc8b5c03d96d41274` | B-F02 fix + 8 tests |
| Commit 02 (`fix(startup): enforce bounded handoff and exclusive interaction`) | `6b40e05a8354d3c22d47c922286217671601d91c` | `7432919e4e124f964258764b3f99207a5d02a34b` | B-F01 + B-F03 fixes + 9 tests |
| Commit 03 (`fix(history): defensively own immutable captured premises`) | `e53136f9fb17f67fce4bc39df0c7df933e081031` | `e23d0c2b6e411677372bce559a120b054e89ea0b` | A-F01 fix + 8 tests |
| Commit 04 (**Frozen corrected source candidate**) | `122584eab1b4f9aac56a364845227947ce2ccdb4` | `59a2357f97b7aef61aa6947a53d511e5a454e5eb` | B-F04 + B-F05 strengthened falsifiers |
| Commit 05 (`docs(p04): record integrated defect closure candidate`) | Read from actual `engineering/p04-direct-batch-01` ref | Read from actual ref | Own future SHA not self-embedded |

---

## 2. Six-Finding Adjudication and Closure Matrix

Claude Sonnet 5.6 performed the read-only independent review of the integrated P04 candidate (`980fe0b9...`) and originally classified all six findings as `LOW`. GPT-6.2 adjudicated the actual consequences and elevated severities as recorded below. All six findings were corrected at root cause in Commits 01–04.

| ID | Adjudicated Severity (Original) | Proven Original Defect | Actual Root-Cause Correction | Exact Production Path & Symbols |
|---|---|---|---|---|
| **B-F02** | **HIGH** (Sonnet: LOW) | `NativeIntroPlayer.startPlaybackAsync` opened `AssetFileDescriptor` before constructing `MediaPlayer()` and `Surface(surfaceTexture)` outside the protected `try` boundary; failures could leak handles or crash startup. | Extracted single production-owned atomic `acquireAndPrepareIntroMedia` and unified `releaseMediaResourcesBestEffort` with thin native adapters (`AndroidDescriptorAdapter`, `AndroidMediaPlayerAdapter`, `AndroidSurfaceAdapter`). Tracks every acquired resource immediately, closes descriptor regardless of failure point, releases partial player/surface on any `IOException`/`RuntimeException` without swallowing fatal `Error`s, and settles once via idempotent ownership transfer. | `app/src/main/java/com/superpowercalculator/app/branding/IntroPlayback.kt`: `acquireAndPrepareIntroMedia`, `releaseMediaResourcesBestEffort`, `runBestEffortMediaCleanup`, `NativeIntroPlayer.startPlaybackAsync`, `NativeIntroPlayer.release` |
| **B-F01** | **MEDIUM** (Sonnet: LOW) | Calculator remained composed beneath overlay with pointer consumption only, leaving hardware keyboard, Compose focus traversal, TalkBack/semantics, and completion-fade window exposed to obscured interaction. | Unified `IntroUiSnapshot.blocksCalculatorInteraction` across `PREPARING`, `PLAYING`, and `HANDING_OFF`; added production `StartupInteractionHost` gating every `CalculatorRoute` callback (`dispatchCalculatorAction` / `dispatchCalculatorActionOrDefault`) in `MainActivity`; wrapped `CalculatorRoute` in presentation-only isolation `Box` applying `clearAndSetSemantics {}` + `onPreviewKeyEvent { true }` + `pointerInput(PointerEventPass.Initial)` while obstructed; focused `Skip intro` via `FocusRequester` and intercepted navigation/calculator keys via `onPreviewKeyEvent` in `BrandIntroOverlay`; cleared intro focus cleanly on dismissal without opening soft keyboard. | `app/src/main/java/com/superpowercalculator/app/MainActivity.kt`, `app/src/main/java/com/superpowercalculator/app/branding/BrandIntro.kt`, `app/src/main/java/com/superpowercalculator/app/branding/IntroPolicy.kt` (`StartupInteractionHost`, `IntroUiSnapshot.blocksCalculatorInteraction`), `IntroPlayback.kt` (`IntroHostCoordinator`) |
| **B-F03** | **MEDIUM** (Sonnet: LOW) | Natural completion settled immediately, cancelled deadlines, and triggered an independent `180 ms` Compose fade that could outlive the `4,000 ms` absolute deadline and restore calculator interaction while visually obstructed. | Added `IntroStage.HANDING_OFF`, `handoffDurationMs`, `INTRO_MIN_JUSTIFIED_HANDOFF_MS = 16L`, `computeBoundedHandoffDurationMs(...)`, and `onHandoffCompleted(token)` directly inside `IntroSessionStateMachine`. Releases `MediaPlayer`/`Surface` immediately on playback completion while retaining the single original `4,000 ms` monotonic `absoluteDeadlineHandle` across any bounded fade (`min(180, remainingBudgetMs)`, or `0` / immediate settlement when `< 16 ms` remain or under reduced motion). Skip/Back/stop/destroy/deadline settle immediately from `HANDING_OFF`. | `app/src/main/java/com/superpowercalculator/app/branding/IntroPolicy.kt` (`IntroStage.HANDING_OFF`, `computeBoundedHandoffDurationMs`, `IntroSessionStateMachine.onPlaybackCompleted`, `onHandoffCompleted`), `BrandIntro.kt`, `IntroPlayback.kt` |
| **A-F01** | **MEDIUM** (Sonnet: LOW) | `CalculationHistoryEntry` was a public `data class` storing the caller-provided `capturedValues` reference directly, allowing post-validation mutation through caller list aliases or generated `copy()`. | Replaced `data class` with explicit value `class CalculationHistoryEntry` whose primary constructor defensively copies and wraps `Collections.unmodifiableList(ArrayList(capturedValues))` *before* `init` validation, with explicit source-compatible `copy(...)`, `component1()..component11()`, `equals`, `hashCode`, and `toString`. All construction, copy, default-Ans, and cast paths now enforce immutable ownership at the type boundary. | `app/src/main/java/com/superpowercalculator/app/calculator/SessionCalculationHistory.kt`: `CalculationHistoryEntry`, `SessionCalculationHistory.record` |
| **B-F04** | **MEDIUM** (Sonnet: LOW) | Previous `b15_introDismissalDoesNotMutateOrRecreateCalculationSession` constructed unconnected `CalculationSessionController` and `IntroSessionStateMachine` instances and could not detect dismissal wiring regressions. | Explicitly replaced vacuous B-15 with `b15_productionStartupHostBlocksObscuredEditsAndPreservesSessionAcrossDismissals`, routing real `CalculationSessionController` actions (with populated `Ans`, `Mem`, history, and active draft) through the actual production `StartupInteractionHost` used by `MainActivity` across all 6 dismissal paths (`skip`, `back`, `natural_handoff`, `prep_timeout`, `media_error`, `host_stop`), plus structural source verification in `BrandingResourceContractTest`. | `app/src/main/java/com/superpowercalculator/app/branding/IntroPolicy.kt` (`StartupInteractionHost`), `MainActivity.kt`, `app/src/test/java/com/superpowercalculator/app/branding/IntroPolicyTest.kt`, `BrandingResourceContractTest.kt` |
| **B-F05** | **LOW** (Sonnet: LOW) | B-16 tested `fromViewport` rather than production `fromLandscapeFlag`; B-20 checked only landscape fallback existence/PNG magic without pinning exact bytes, SHA-256, or `1920×1080` dimensions. | Added deterministic assertions for `IntroOrientation.fromLandscapeFlag(false)` and `fromLandscapeFlag(true)` in B-16; pinned exact size (`421,161` B), SHA-256 (`577B9B9CC0B38E991DA60928BB8490F5816AEC415CBAC5072221A3EEAF7D58C6`), and PNG IHDR dimensions (`1920×1080`, plus portrait `1080×1920`) in B-20. | `app/src/test/java/com/superpowercalculator/app/branding/IntroPolicyTest.kt` (`b16_*`), `app/src/test/java/com/superpowercalculator/app/branding/BrandingResourceContractTest.kt` (`b20_*`, `readPngDimensions`) |

---

## 3. Test-to-Production Linkage & Zero-False-Confidence Register (§14)

All tests below remain **`NOT RUN`**.

| Test Suite & Methods | Exact Production Symbol Exercised | Concrete Defect Detected | Deliberate Negative Condition That Fails It | Evidence Type | Remaining Android Runtime Obligation |
|---|---|---|---|---|---|
| `IntroPlaybackAcquisitionTest` (8 methods) | `acquireAndPrepareIntroMedia`, `releaseMediaResourcesBestEffort`, `IntroSessionStateMachine` | Leaked `AssetFileDescriptor`/`MediaPlayer`/`Surface`, uncaught recoverable exceptions, skipped cleanup when one release throws, or swallowed JVM `Error`. | Throwing in player/surface/dataSource/listener/prepare factories or cleanup steps without releasing remaining handles, or catching `AssertionError`. | Actual production orchestration logic with injected lightweight fake handles (no mocking library). | Real Android `MediaPlayer`/`Surface`/`AssetFileDescriptor` allocation & hardware codec fault paths on device (`NOT RUN`). |
| `IntroPolicyTest.bf03_*` (8 methods) | `IntroSessionStateMachine.onPlaybackCompleted`, `onHandoffCompleted`, `computeBoundedHandoffDurationMs` | Handoff fade extending past `4,000 ms`, non-clamped fade at `< 180 ms`, sub-frame fade at `3,999 ms`, duplicate completion extending deadline, late animation callback reviving overlay. | Allowing `handoffDurationMs > remainingBudgetMs`, failing to cancel timers on Skip/Back/stop/destroy, or allowing fade at `>= 4,000 ms`. | Actual production state machine with deterministic fake monotonic clock (no sleeps). | Real Compose `animateFloatAsState` frame scheduling and wall-clock deadline observation on device (`NOT RUN`). |
| `IntroPolicyTest.bf01_startupInteractionHost*` & `b15_productionStartupHost*` (2 methods; `b15` replaces vacuous prior `b15`) | `StartupInteractionHost.dispatchCalculatorAction`, `dispatchCalculatorActionOrDefault`, `onUserSkip`/`onBackPressed`/`onHandoffCompleted`/`onHostStopped`, real `CalculationSessionController` + `RealExactEngineAdapter` | Obscured calculator edits/clears executing during `PREPARING`/`PLAYING`/`HANDING_OFF`, or intro dismissal mutating draft/Ans/Mem/history/sessionId. | Allowing `dispatchCalculatorAction` while `blocksCalculatorInteraction == true`, or triggering `controller.onClear()`/`onClearHistory()` on intro dismissal. | Actual production `StartupInteractionHost` wired to real `CalculationSessionController` & `RealExactEngineAdapter`. | Physical-device Tab/Shift+Tab, Enter/Space, hardware keyboard, TalkBack traversal, accessibility actions, focus return, IME non-popup, pointer interception (`NOT RUN`). |
| `HistoryEntryImmutabilityTest` (8 methods) | `CalculationHistoryEntry` constructor, `copy()`, `component1()..11()`, `equals`/`hashCode`, `CalculationSessionController` frozen replay | Retained mutable `capturedValues` alias via direct construction, `copy()`, default Ans construction, or `MutableList` cast; bypassed slot ordering/uniqueness/Ans consistency. | Mutating caller list after construction/`copy()`, casting exposed list to `MutableList` and clearing, passing duplicate/out-of-order slots or mismatched `capturedAns`. | Actual production `CalculationHistoryEntry` & real `CalculationSessionController` replay. | None beyond host-JVM execution (pure JVM data-structure & session contract; `NOT RUN`). |
| `IntroPolicyTest.b16_*` & `BrandingResourceContractTest.b20_*` / `bf01_bf04_*` | `IntroOrientation.fromLandscapeFlag`, `computeContainedViewportFit`, `superpower_intro_final.png` (portrait & landscape), `MainActivity.kt`, `BrandIntro.kt` | Wrong orientation qualifier selection, replaced/corrupted landscape fallback PNG, or accidental removal of `MainActivity`/`BrandIntro` isolation modifiers. | Swapping `fromLandscapeFlag` branch, replacing landscape fallback PNG with another valid PNG, or removing `clearAndSetSemantics`/`onPreviewKeyEvent`/`dispatchCalculatorAction` from `MainActivity.kt`. | Actual production selector + binary SHA-256/IHDR check + structural source wiring assertion. | Physical-device Android resource qualifier resolution (`raw-land`, `drawable-land-nodpi`) & Compose UI rendering (`NOT RUN`). |

---

## 4. Test Inventory Reconciliation (All New & Opus Tests `NOT RUN`)

- **Last locally qualified host-JVM baseline (`feb62fa7...`):** `1,082` runner testcase occurrences / `68` XML reports (`PASS` historically).
- **Pre-correction integrated expectation (`980fe0b9...`):** `1,212` runner occurrences / `74` XML reports (`67` newly authored methods: `47` Opus + `20` initial Neon, `NOT RUN`).
- **Authorized B-15 replacement:** Replaced vacuous `IntroPolicyTest.b15_introDismissalDoesNotMutateOrRecreateCalculationSession` (`-1` method) with production-connected `IntroPolicyTest.b15_productionStartupHostBlocksObscuredEditsAndPreservesSessionAcrossDismissals` (`+1` method; net `0`).
- **New authored `@Test` methods in `CAL-P04-INTEGRATED-DEFECT-CLOSURE-01`:** `+26` net methods in `:app` (`+9` net in `IntroPolicyTest.kt`, `+8` in new `IntroPlaybackAcquisitionTest.kt`, `+1` in `BrandingResourceContractTest.kt`, `+8` in new `HistoryEntryImmutabilityTest.kt`).
- **Because `:app` executes every unit test in both `testDebugUnitTest` and `testReleaseUnitTest`:** `+26` net methods = **`+52` expected runner testcase occurrences**, and `+2` new test classes = **`+4` expected JUnit XML reports**.
- **Revised combined expected inventory (`NOT RUN`):** **`1,264` runner occurrences** (`93` authored methods above `feb62fa7...`) across **`78` XML reports**. All `1,082` prior qualified test cases remain preserved unchanged.

---

## 5. Static Verification & Preservation Summary

- **Read-only cached AAR API check (`javap` on `ui-android:1.7.6`):** Verified exact signatures of `SemanticsModifierKt.clearAndSetSemantics`, `FocusManager.clearFocus(Boolean)`, `FocusRequester`, `Key.{Tab,Escape,Enter,NumPadEnter,Spacebar,Direction*}`, `PointerEventPass.Initial`, and `onPreviewKeyEvent`.
- **Call-site signature audit:** Verified every `CalculatorViewModel` callback signature wrapped in `MainActivity.kt` (`onExternalTextChange(EditorInput)`, `onHistoryPersistenceAction(HistoryPersistenceAction, HistoryPersistenceUi)`, `onRecallSavedHistory(UUID, HistoryPersistenceUi): Boolean`) and every `CalculationHistoryEntry` reference across `app/src/`.
- **Kotlin static checks:** Balanced syntax/braces, zero `Thread.sleep`, zero indiscriminate `catch (Throwable)`, zero `WebView`/`ExoPlayer`/`Media3`/mocking frameworks, zero `data class CalculationHistoryEntry`, zero obsolete `useSmoothHandoffFade`. (Static inspection does **not** prove Kotlin compilation.)
- **PNG IHDR + SHA-256 verification:** Portrait (`648,469` B, `1080×1920`, `69FA6E17...`) and landscape (`421,161` B, `1920×1080`, `577B9B9C...`) fallbacks verified byte-for-byte.
- **Strict preservation:** Approved branding assets, all `:math:*` and `:core:designsystem` sources, `CalculationSessionController`, `LiveValueBank`, `CalculatorScreen`, `CalculatorViewModel`, `ExactEngineAdapter`, `AndroidManifest.xml`, `build.gradle.kts`, 4 legacy files (`app.js`, `index.html`, `styles.css`, `Untitled-1.py`), 6 lockfiles, 598 verification pins, historical APK (`9,111,682` B, `924F3087...`), and protected remote `main` (`61ee1ba1...`) remain completely untouched.

---

## 6. Unresolved Runtime Obligations & Next Gate

- **Unexecuted host-JVM / lint qualification (`NOT RUN`):** Compilation, Android Lint (`OldTargetApi` and expected clearance of `MissingApplicationIcon`), and all `1,264` expected runner occurrences (`78` XML reports) remain `NOT RUN` (`D-45` expired).
- **Unexecuted Android / physical-device qualification (`NOT RUN`):** Real `MediaPlayer` hardware decoding & error handling, actual monotonic handoff frame timing under Android scheduling (noting monotonic policy is not a hard real-time OS guarantee), Tab/Shift+Tab, Enter/Space, hardware keyboard, TalkBack traversal, accessibility actions, focus return, IME non-popup, pointer interception, launcher/adaptive/monochrome icon rendering, and RTL/cutout/multi-window behavior.
- **Next gate:** Focused independent source review of this 9-path correction delta (`980fe0b9...` → `122584ea...`) and its preservation boundaries, followed by separately authorized guarded local qualification under a renewed `D-45`. **P04 remains `PARTIAL`; production release remains `NO-GO`.**
