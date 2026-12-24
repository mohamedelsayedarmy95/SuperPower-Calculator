# CAL-P04-B08-FOCUSED-LINT-CORRECTION-01 — IMPLEMENTATION REPORT

- **Order:** `CAL-P04-B08-FOCUSED-LINT-CORRECTION-01` (Version 1.0.0)
- **Classification:** PRIVATE — INTERNAL ENGINEERING
- **Date:** 2026-12-24
- **Implementation Engineer:** Gemini Hydrogen (order names `Hydrogyn`)
- **Deputy Technical Director & Architecture Authority:** GPT-6.2
- **Final Decision Authority:** Project Director
- **Execution Mode:** BOUNDED SOURCE-ONLY CORRECTION
- **Current Candidate Status:** `SOURCE_IMPLEMENTED` / `NOT RUN` (awaiting bounded independent source review and separate single-use qualification authority)
- **Batch 08 Qualification Status:** `FAIL` (independently reconciled `ACCEPTED`; `D-45/B08` **CONSUMED**)
- **P04 Status:** `PARTIAL`
- **Production Release Verdict:** `NO-GO`

---

## 1. Executor Attestation and Verified Launch Baseline

- **Actual model identity:** Gemini Hydrogen (extra-high reasoning; order names `Hydrogyn`).
- **Exact runtime model ID:** Not separately exposed by runtime introspection tools; not invented.
- **Provider and execution environment:** Google Antigravity on Windows 11, PowerShell 5.1, Python 3.15.2, Temurin JDK 17 (`javap`), sole authorized workspace `D:\Job\calculator`.
- **Local repository and GitHub access:** Direct local Git read/write in `D:\Job\calculator`; pre-authenticated GitHub CLI (`mohamedelsayedarmy95`) with `ADMIN` permission on private repository `mohamedelsayedarmy95/SuperPower-Calculator` (`isPrivate=true`, default branch `main`, repository-level Actions disabled `{"enabled":false,"sha_pinning_required":false}`, `0` workflows, `0` runs).
- **Relationship to prior implementation and reconciliation:** Earlier in the same Antigravity session before model selection switched to Gemini Hydrogen, Gemini Neon authored the prior branding/startup intro implementations (`CAL-SOVEREIGN-BRAND-IDENTITY-INTEGRATION-01`, `CAL-P04-INTEGRATED-DEFECT-CLOSURE-01`, `CAL-P04-INTEGRATED-DEFECT-FINAL-CLOSURE-02`) and independently reconciled OpenAI Codex GPT-6's Batch 08 execution evidence (`CAL-P04-B08-EVIDENCE-RECONCILIATION-AND-CORRECTION-REVIEW-01`, verifying `72/72` manifest entries and all `808` executed math/design-system test occurrences without claiming independent acceptance of Neon's own prior code). No self-acceptance is claimed for this or any prior Antigravity-authored implementation.
- **Delegation status:** None (`0` subagents invoked).
- **Material limitations:** Under this source-only order, Gradle invocations, Kotlin compilation, Android Lint execution, JUnit execution, APK/AAB builds, dependency downloads, emulator operations, and physical-device operations are strictly prohibited (`D-45/B08` remains `CONSUMED`). Compatibility and correctness were verified strictly by static inspection against cached Android SDK API 35, AndroidX bytecode, Android Lint bytecode, XML parsing, lexical syntax checks, and `git diff --check`. All new and modified tests remain `NOT RUN`.

### Verified Baseline and Commit Identities

| Reference | Commit SHA | Tree SHA | Disposition |
|---|---|---|---|
| Launch `engineering/p04-direct-batch-01` HEAD | `30b07a1554d77a1e89f2480f9ebdb68499197c15` | `a5dc695a99d7735c640a4ff0a5de3ade6e50170c` | Verified pre-mutation baseline |
| Failed Batch 08 tested launch | `7d0d2062411e3a2d294bd82ac2ce26b5248c6198` | `5a213426a9705a5923e8039b91f19910eead7f3d` | Preserved in linear ancestry |
| Pre-correction accepted frozen source | `148322a0138007501df53c7fc3244970615f5eee` | `83e0f2c9947b8e0f15227d20bb554cde5c9c119d` | Preserved in linear ancestry |
| Last qualified baseline (`1,082` PASS / `68` XML) | `feb62fa73b383e5462dbe9637f454c0147b11c2d` | `6c70b21680e18909c8a88dc2b8f3ec0367506425` | Preserved in linear ancestry |
| Protected remote `main` | `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0` | `9732cad41ebc09024fc87b28b205dd4346c8e7fe` | Untouched |
| **Commit 01** (`fix(android): replace restricted intro dispatch and complete monochrome icons`) — **Frozen corrected source** | `6902b911b1cc0e1e1a2d8d272f11aa97eb24612e` | `beacaecb551ab97920e66167352bfb8779cb3d4a` | Parent `30b07a15...`; 4 allowlisted files only (`NOT RUN`) |
| **Commit 02** (`docs(p04): record reconciled Batch 08 failure and bounded lint correction`) | Read from published `engineering/p04-direct-batch-01` ref | Read from published ref | Own future SHA intentionally not self-embedded |

---

## 2. Preserved Local Documentation Disposition

The three pre-existing unpublished local documentation changes were verified by SHA-256 before mutation and preserved intact inside Commit 02:

| Path | Pre-Mutation SHA-256 | Disposition |
|---|---|---|
| `docs/reports/CAL-P04-B08-INDEPENDENT-EVIDENCE-HANDOFF.md` | `240e1556782780eb22a823c13908dcf666c03b5579d1f020e89214606284e2b5` (`6,871` B) | Preserved byte-for-byte. Reconciled and **ACCEPTED** by Gemini Neon (`72/72` manifest rows, `582,697` B raw log, `808/808` math/design-system PASS across `42` fresh XML reports, `804` prior occurrences preserved + `4` new math occurrences, `278` historical app occurrences and `480` app occurrences `NOT RUN`, `14` in-process Kotlin completions with zero warnings/errors, Debug lint `3` `RestrictedApi` errors + `2` `MonochromeLauncherIcon` warnings + historical `OldTargetApi`, `MissingApplicationIcon` absent in Debug, final Release lint `NOT RUN`). Batch 08 remains `FAIL`, `D-45/B08` `CONSUMED`, `P04` `PARTIAL`, release `NO-GO`. |
| `docs/reports/CAL-P04-B08-FOCUSED-LINT-CORRECTION-01-DRAFT.md` | `181f9690f403c464a4f84b2a063659a451b2272217853196d3eb2e6ec9179372` (`7,767` B) | Preserved byte-for-byte as historical provenance. Assessed by Gemini Neon (`AMENDMENTS REQUIRED` for API 24/26 `Window.Callback` contract specificity, executable JVM tests, strict adaptive XML checks, and root-cause wording); superseded by GPT-6.2-ratified and Director-approved order `CAL-P04-B08-FOCUSED-LINT-CORRECTION-01` (v1.0.0) implemented here. |
| `docs/continuity/CALCULATOR_CONTINUE_CHAT.md` | `4086f673ebfd1a2f8ed2d058717968412a7776a83a73f7c400504ab090ab2cee` (`215,029` B) | Preserved existing Batch 08 qualification and local handoff content verbatim (normalized to repository LF per `.gitattributes` on commit) and appended this correction milestone with `CURRENT RESUME HERE` remaining the final section. |

---

## 3. F01 Correction — Supported `Window.Callback` Interception

### Root Cause (Verified in Installed AndroidX Bytecode)
- Pinned `androidx.core:core:1.13.1` (`core-1.13.1/jars/classes.jar`) annotates `androidx.core.app.ComponentActivity` at class level with `@RestrictTo(RestrictTo.Scope.LIBRARY_GROUP_PREFIX)` and declares `public boolean dispatchKeyEvent(KeyEvent)`.
- Pinned `androidx.activity:activity:1.9.3` (`androidx.activity.ComponentActivity`) subclasses `androidx.core.app.ComponentActivity` without re-declaring `dispatchKeyEvent`.
- Consequently, `MainActivity`'s `override fun dispatchKeyEvent(event: KeyEvent): Boolean` (`MainActivity.kt:208:18`) and `super.dispatchKeyEvent(event)` (`MainActivity.kt:226:22`, `226:39`) resolved to the restricted library-group declaration and failed Debug lint with three `RestrictedApi` errors.

### Exact Bounded Implementation (`MainActivity.kt`)
1. **Removed restricted hook:** Deleted `override fun dispatchKeyEvent(event: KeyEvent): Boolean` and `super.dispatchKeyEvent(event)` from `MainActivity`.
2. **Non-inner `IntroWindowCallbackAdapter`:** Implements all 25 methods of `android.view.Window.Callback` explicitly without holding an implicit `MainActivity` reference (`non-inner` top-level `internal class` in `MainActivity.kt`):
   - **Key interception (`dispatchKeyEvent(event: KeyEvent?)` & shared `dispatchKeyEventDescriptor` / `handleKeyEventPrimitives`):**
     - `null` `KeyEvent?` is forwarded untouched to `originalCallback.dispatchKeyEvent(null)`.
     - While active (`isActive`) and `!isCalculatorInteractionAllowed()`, maps `(event.keyCode, event.action, event.isCanceled)` via shared production functions `mapAndroidKeyCodeToIntroKeyType`, `mapAndroidKeyActionToIntroKeyEdge`, and `resolveIntroAndroidKeyAction` -> `resolveIntroKeyAction`.
     - `IntroKeyAction.DISMISS_SKIP` (non-cancelled `ACTION_UP` on `ENTER`, `NUMPAD_ENTER`, `SPACE`, `DPAD_CENTER`, `ESCAPE`) triggers `onSkip()` and returns `true` without forwarding to `originalCallback` (preventing duplicate Compose `onPreviewKeyEvent` handling or calculator activation).
     - `IntroKeyAction.CONSUME_ONLY` (`ACTION_DOWN`, repeat/multiple, cancelled `ACTION_UP`, and all non-Back/Volume keys while obstructed) returns `true` without forwarding.
     - `IntroKeyAction.PASS_THROUGH` (`KEYCODE_BACK`, `KEYCODE_VOLUME_UP/DOWN/MUTE`, and any event when unobstructed or deactivated) delegates **exactly once** to `originalCallback.dispatchKeyEvent(event)` preserving its exact return value.
   - **All 24 other `Window.Callback` methods:** Explicitly forwarded with exact platform/nullable signatures matching `android-35/android.jar` (`View?`, `ActionMode?`, `@NonNull Menu`/`MenuItem`, nullable `MotionEvent?`/`AccessibilityEvent?`/`LayoutParams?`/`SearchEvent?`/`ActionMode.Callback?`), preserving original identity, arguments, return values, and exceptions:
     - `onProvideKeyboardShortcuts(data: MutableList<KeyboardShortcutGroup>?, menu: Menu?, deviceId: Int)` (`since="24"`) forwards unconditionally under `minSdk 24`.
     - `onPointerCaptureChanged(hasCapture: Boolean)` (`since="26"`) guards forwarding with `if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)` so pre-Oreo devices (`API 24–25`) never invoke an API 26 interface method.
   - **`deactivate()`:** Permanently clears `shouldInterceptKeyRef`, `resolveKeyActionRef`, and `onSkipRef`, ensuring zero stale interception and zero retained coordinator/Activity closure references even if another callback wraps the adapter.
3. **Non-inner `IntroWindowCallbackController`:**
   - **Conditional installation:** Installed in `MainActivity.onCreate` after `setContent { ... }` strictly `if (!coordinator.isCalculatorInteractionAllowed)` (no wrapping on warm returns, saved-state recreation, or reduced motion).
   - **Duplicate & nesting prevention:** Refuses duplicate install (`returns false`) when already active at the head of the slot or when an active `IntroWindowCallbackAdapter` already occupies the slot; unwraps inactive stale adapters cleanly.
   - **Fail-open safety:** If `getWindowCallback()` is `null` or `setWindowCallback(adapter)` is not retained by the slot, deactivates any transient adapter and invokes `onSkip()` immediately so keyboard/accessibility users are never trapped.
   - **Synchronous & reentrant teardown (`detach()`):** Assigns `activeAdapter` before `setWindowCallback(adapter)` so synchronous settlement during installation is detected and cleaned without duplicate `onSkip()`; `detach()` uses a `detaching` reentrancy guard, always invokes `adapter.deactivate()`, clears `activeAdapter`, and restores `originalCallback` **only if `getWindowCallback() === adapter`** (never clobbering external wrappers/replacements).
   - **Lifecycle ownership:** `detach()` runs automatically in `onSnapshotChanged` when `!updated.blocksCalculatorInteraction`, in `MainActivity.onStop()`, and in `MainActivity.onDestroy()` (which also clears `windowCallbackController = null` and `introCoordinator = null`).

### Protected Contracts Preserved
- Byte-for-byte unchanged: `IntroPolicy.kt`, `IntroPlayback.kt`, `BrandIntro.kt`, `CalculatorScreen.kt`, `CalculationSessionController`, `CalculatorViewModel`, `LiveValueBank`, `SessionCalculationHistory.kt`, `AndroidManifest.xml`, all `:math:*` and `:core:designsystem` sources, build scripts, and lockfiles.
- FC-01..FC-04, B-F02, 4,000 ms monotonic budget, Skip visibility across `PREPARING`/`PLAYING`/`HANDING_OFF`, focus-failure immediate dismissal, pointer/semantics isolation, and zero lint suppressions (`@SuppressLint`/`@Suppress`) are preserved.

---

## 4. F02 Correction — Monochrome Adaptive Launcher Icons

- **Root Cause (Verified in `lint-checks-31.7.3.jar` `MonochromeLauncherIconDetector`):** Lint flags every `<adaptive-icon>` resource matching `android:icon` (`ic_launcher`) or `android:roundIcon` (`ic_launcher_round`) that omits a `<monochrome>` child, even when `mipmap-anydpi-v33/` already defines it.
- **Exact XML Changes:** Added `<monochrome android:drawable="@drawable/ic_launcher_monochrome" />` to both:
  - `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` (`271` B -> `342` B)
  - `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml` (`271` B -> `342` B)
- **Compatibility & Preservation:**
  - **API 24–25:** Continues resolving legacy density PNGs (`mipmap-{mdpi..xxxhdpi}/ic_launcher*.png`, untouched).
  - **API 26–32:** Inflates `<background>` and `<foreground>` from `mipmap-anydpi-v26/` and ignores the `<monochrome>` element cleanly.
  - **API 33+:** Retains `mipmap-anydpi-v33/` definitions untouched (byte-for-byte identical) and references the approved existing `@drawable/ic_launcher_monochrome` vector (`2,859` B, untouched).
  - Runtime branding payload increased by `+142` B (`3,233,684` B -> `3,233,826` B, within the `5 MiB` / `5,242,880` B budget).
  - `OldTargetApi` (`app/build.gradle.kts:17:9`) intentionally preserved for the separate API 36+ toolchain upgrade mission.

---

## 5. Production-Connected Regression Evidence & Static Falsification (`NOT RUN`)

All test additions live in `app/src/test/java/com/superpowercalculator/app/branding/BrandingResourceContractTest.kt` (`6 -> 10` `@Test` methods; `+4` additive methods; zero unrelated removals; zero Android stub constructor/`Looper`/`SystemClock` calls; zero Mockito/Robolectric/dependencies).

| Test Method | Production Target Exercised | Concrete Negative Mutation That Fails It | Status |
|---|---|---|---|
| `b18_launcherAdaptiveMonochromeAndSplashResourcesResolveStructurally` *(strengthened)* | `mipmap-anydpi-v26/*.xml`, `mipmap-anydpi-v33/*.xml`, `mipmap-*/*.png`, `drawable/*`, `values-v31/themes.xml` | Removing `<monochrome>`, duplicating any layer tag, or pointing to a wrong drawable in either `v26` or `v33` fails `length == 1` or attribute check. | `NOT RUN` |
| `bf01_bf04_mainActivityAndOverlayWireExclusiveIsolationWithoutMutatingCalculator` *(updated)* | `MainActivity.kt`, `BrandIntro.kt` | Reintroducing `override fun dispatchKeyEvent(` or `super.dispatchKeyEvent(`, adding `@SuppressLint`/`@Suppress`, removing `Build.VERSION.SDK_INT >= Build.VERSION_CODES.O`, or dropping controller install/detach/deactivation wiring fails immediately. | `NOT RUN` |
| `f01_windowCallbackControllerInstallsConditionallyRefusesDuplicatesAndFailsOpenWhenSlotUnavailable` *(new)* | `IntroWindowCallbackController`, `IntroWindowCallbackAdapter` | Installing while unobstructed, nesting a second adapter, failing to unwrap a stale adapter, or not calling `onSkip` when slot is `null` or rejects assignment fails assertions. | `NOT RUN` |
| `f01_windowCallbackControllerDetachesSafelyAndNeverClobbersExternalReplacement` *(new)* | `IntroWindowCallbackController`, `IntroSessionStateMachine`, `StartupInteractionHost` | Leaving adapter active on settlement/`onHostStopped`/`onHostDestroyed`, overwriting a third-party `Window.Callback`, leaving `isActive == true` after detach, duplicating synchronous `onSkip`, or re-restoring on reentrant `detach()` fails assertions. | `NOT RUN` |
| `f01_windowCallbackAdapterForwardsAllPlatformCallbacksAndGuardsApi26PointerCapture` *(new)* | All 25 `IntroWindowCallbackAdapter` methods | Omitting delegation, inverting or hardcoding any of the 12 boolean return values (`true` & `false` passes), swallowing exceptions, dropping `menu = null` in API 24 `onProvideKeyboardShortcuts`, forwarding `onPointerCaptureChanged` when `SDK_INT < 26`, or crashing on `dispatchKeyEvent(null)` fails assertions. | `NOT RUN` |
| `f01_windowCallbackAdapterAndAndroidKeyMappersPreserveProductionKeyPolicyAndPostTeardownRouting` *(new)* | `IntroWindowCallbackController`, `IntroWindowCallbackAdapter`, `mapAndroidKeyCodeToIntroKeyType`, `mapAndroidKeyActionToIntroKeyEdge`, `resolveIntroAndroidKeyAction`, `IntroSessionStateMachine` | Dismissing on `KEY_DOWN`/`ACTION_MULTIPLE`/cancelled `KEY_UP`, leaking calculator keys while obstructed, consuming `BACK`/`VOLUME_*`, failing to dismiss on any of the 5 dismissal keys across `PREPARING`/`PLAYING`/`HANDING_OFF`, duplicating forwarding, or intercepting after settlement between down and up fails assertions. | `NOT RUN` |

### Test Count Reconciliation (`NOT RUN`)
- **Last locally qualified baseline (`feb62fa7...`):** `1,082` occurrences / `68` XML reports.
- **Batch 08 executed partial results (`7d0d2062...`):** `808` passing occurrences (`82` contracts, `118` parser, `600` exact engine, `4` DS Debug, `4` DS Release) across `42` fresh XML reports; `:app` Debug (`240`) and Release (`240`) were `NOT RUN`.
- **Previous pre-correction expected total:** `1,288` occurrences / `78` XML reports (`240` app `@Test` methods × 2 variants).
- **Correction delta:** `+4` additive `@Test` methods in `BrandingResourceContractTest.kt` (`+8` runner occurrences across `:app:testDebugUnitTest` and `:app:testReleaseUnitTest`, `+0` XML reports).
- **Revised expected total:** **`1,296` expected runner occurrences** (`82` contracts + `118` parser + `600` exact engine + `4` DS Debug + `4` DS Release + `244` App Debug + `244` App Release) across **`78` expected XML reports** (`109` net newly authored `@Test` methods above `feb62fa7...`, all **`NOT RUN`**).

### Static Falsification Checks Completed
- Verified all 25 `Window.Callback` method names, parameter counts, nullability (`@Nullable` returns, `@NonNull` `Menu`/`MenuItem`, nullable platform types), and `api-versions.xml` API levels against cached `D:\Development\Android\Sdk\platforms\android-35\android.jar` (`since="24"` `onProvideKeyboardShortcuts`, `since="26"` `onPointerCaptureChanged`).
- Verified `androidx.core:core:1.13.1`, `androidx.activity:activity:1.9.3`, `androidx.activity:activity-compose:1.9.3`, `androidx.compose.ui:ui-android:1.7.6` (`classes.jar`), and `com.android.tools.lint:lint-checks:31.7.3` (`ApiDetector`, `RestrictToDetector`, `MonochromeLauncherIconDetector`, `OverrideDetector`) via `javap`: confirmed zero AndroidX `Window.setCallback` callers, zero pre-28 `KeyEventDispatcher` recursion risk (`activitySuperDispatchKeyEventPre28` calls `Window.superDispatchKeyEvent` / `KeyEvent.dispatch`, never `Window.getCallback()`), and verified `KeyEvent.<clinit>` / `Build$VERSION.<clinit>` / `Build$VERSION_CODES` do not throw `Stub!` in host-JVM.
- Verified LF-only line endings (`0` CRLF), balanced code braces/parens, valid XML schemas, runtime payload `3,233,826` B (`<= 5 MiB`), zero `SuppressLint`/`@Suppress`, zero `inner class`, and clean `git diff --check`.

---

## 6. Preservation, Storage, and Remaining Obligations

- **Protected files & historical artifacts verified unchanged:**
  - All 4 legacy files (`app.js` `28,144` B `7A548B87...`, `index.html` `16,508` B `CF207967...`, `styles.css` `35,605` B `29F288F2...`, `Untitled-1.py` `448` B `16C6F807...`).
  - Historical 07B-FINAL APK `app/build/outputs/apk/debug/app-debug.apk` (`9,111,682` B, SHA-256 `924F3087F31D34F036B1D4EF2121C10296E4E91D7CEC60C8F68DFB267617F654`).
  - Sealed Batch 08 evidence directory `tmp/p04-direct-batch-08-qualification/` (`72/72` manifest rows verified, `EVIDENCE-MANIFEST.json` SHA-256 `2c8d11d2ce771832f2a73249f39fe5e3946f30bc863d89979c0804628389b695`, raw log `582,697` B SHA-256 `315b87c0db0237746aed4ff899fe7b015743e3abbcf863dfb21e14e45c9ff668`), Batch 07 evidence, `6` lockfiles, and `598/598` cached artifact pins (`0` shared-cache cleanup, `0` downloads).
- **Pre-mutation volume free space:** `C:` `98,195,521,536` B free, `D:` `63,002,112,000` B free (final post-publication figures recorded in final session report).
- **Next gates and remaining obligations:**
  1. **Bounded independent source review (required before any Gradle run):** A non-author engineer must inspect Commit 01 (`6902b911b1cc0e1e1a2d8d272f11aa97eb24612e` / `beacaecb551ab97920e66167352bfb8779cb3d4a`) and Commit 02.
  2. **Separately authorized single-use local qualification (Batch 09, requires new Director D-45 authorization):** Execute the 9 approved tasks offline (`1,296` expected occurrences / `78` XML, recovering all `278` missing Batch 07 app occurrences + all `109` post-`feb62fa7` test methods, plus fresh `:app:lintDebug` and `:app:lintRelease` proving zero errors/fatals, absence of `RestrictedApi`, `MonochromeLauncherIcon`, `NewApi`, and `MissingApplicationIcon` across both variants, and retaining only historical `OldTargetApi`).
  3. **Physical Android device obligations (deferred to P13/P14 unless separately authorized):** Real `Window.setCallback` / `KeyEvent` delivery (`Enter`, `Numpad Enter`, `Space`, `D-pad Center`, `Escape`, `Back`, `Volume*`, calculator keys, cancelled/repeated edges), API 26+ `onPointerCaptureChanged` forwarding, API 24–25 legacy / 26–32 adaptive / 33+ themed launcher icon rendering, cold-start focus & TalkBack, native `MediaPlayer`/`TextureView` decode/release latency, RTL/IME/pointer isolation, persistence IO/restart, and signed release AAB verification.
