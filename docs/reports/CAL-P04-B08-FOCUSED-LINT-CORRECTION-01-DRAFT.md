# Draft execution order — CAL-P04-B08-FOCUSED-LINT-CORRECTION-01

**DRAFT. Director approval and executor assignment pending.** The proposed order covers a source-only correction for the three `RestrictedApi` diagnostics and two `MonochromeLauncherIcon` warnings reproduced in Batch 08 Debug lint. Architecture Authority disposition is pending. D-45/B08 is consumed. Gradle, device operations and publication require separate authority.

Read `D:\Job\calculator\docs\continuity\CALCULATOR_CONTINUE_CHAT.md`, the [Batch 08 evidence handoff](CAL-P04-B08-INDEPENDENT-EVIDENCE-HANDOFF.md), the [qualification report](CAL-P04-DIRECT-BATCH-08-LOCAL-QUALIFICATION.md), and [ADR-0024](../architecture/ARCHITECTURE_DECISIONS.md#adr-0024--sovereign-brand-identity-assets-and-bounded-native-startup-intro-p04). Start from the Director-confirmed engineering tip. The current published checkpoint is `30b07a1554d77a1e89f2480f9ebdb68499197c15`, tree `a5dc695a99d7735c640a4ff0a5de3ade6e50170c`, with production content identical to frozen `148322a0138007501df53c7fc3244970615f5eee`. Verify branch, refs, sole worktree, authorized documentation delta and clean implementation baseline before editing. Preserve the Batch 08 publication and sealed evidence.

## Startup key dispatch

**Observed failure.** Lint flags the override declaration at `MainActivity.kt:208:18` and the superclass dispatch expression at `226:22/39` against the restricted AndroidX Core API. Replace the interception point with a supported public API available with minSdk 24 and the pinned stack.

- Evaluate an activity-owned `Window.Callback` adapter first. Platform `Window.setCallback` provides a public interception point. If selected, retain the original public callback as delegate, forward unconsumed events and unrelated callbacks exactly once, and preserve normal Android/AndroidX processing. Verify installation order, including Compose content setup, callback ownership and teardown. Restore the original only while the adapter owns the slot. Prevent double wrapping, recursion and stale interception after teardown. Stop for adjudication if these properties cannot be shown inside the allowlist. [Android Window API](https://developer.android.com/reference/android/view/Window#setCallback(android.view.Window.Callback)) · [Window.Callback contract](https://developer.android.com/reference/android/view/Window.Callback#dispatchKeyEvent(android.view.KeyEvent)).
- Retain `resolveIntroKeyAction` and the current Android mapping semantics. In `PREPARING`, `PLAYING` and `HANDING_OFF`, Enter, Numpad Enter, Space, D-pad Center and Escape trigger Skip once on non-cancelled key-up. Press, repeat and cancelled edges remain consumed while obstructed. Back reaches the existing BackHandler, volume keys pass through and other keys cannot reach the obscured calculator. After settlement or when no intro is admitted, the calculator receives normal dispatch. Preserve interception before focused descendants can consume these keys, including when Compose has no focused child.
- Preserve the Compose preview and focus path, immediate Skip focus-failure fallback, and prevention of double activation across the two paths. Preserve intro admission, deadlines, teardown, pointer and semantics isolation and calculator/session callbacks, including the FC-03 recall Boolean result. Avoid reflective or indirect calls to the restricted superclass API, an Activity superclass replacement, lint suppression, new baselines or rule changes.

## Adaptive and round launcher icons

**Observed warnings.** Both manifest-selected v26 adaptive definitions omit the monochrome layer. Both v33 definitions already reference the approved `@drawable/ic_launcher_monochrome`. Add that reference to **each** v26 icon, preserving its foreground and background. Android documents monochrome in the v26 adaptive resource definition and themed icons from API 33 on supported launchers. Keep the v33 definitions, approved vector, density-specific PNGs, manifest icon/roundIcon references and splash themes. Verify XML now during the authorized source phase, then verify API 24–25 legacy, API 26–32 adaptive and API 33+ themed behavior at a separately authorized physical gate. [Android adaptive-icon guidance](https://developer.android.com/develop/ui/compose/system/icon_design_adaptive).

## Allowed source paths after approval

| Path | Authorized delta |
|---|---|
| `app/src/main/java/com/superpowercalculator/app/MainActivity.kt` | Replace the restricted hook and add only its local ownership and dispatch plumbing. |
| `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` | Reference the existing approved monochrome drawable. |
| `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml` | Reference the same drawable for round launchers. |
| `app/src/test/java/com/superpowercalculator/app/branding/BrandingResourceContractTest.kt` | Adapt the affected wiring assertion and strengthen the launcher XML contract while retaining existing coverage and testcase identities. |

Update `bf01_bf04_mainActivityAndOverlayWireExclusiveIsolationWithoutMutatingCalculator` to verify the supported hook, its installation, obstruction gating, policy and original dispatch path. Strengthen `b18_launcherAdaptiveMonochromeAndSplashResourcesResolveStructurally` to require one correct Android-namespaced monochrome reference in each v26 resource, retaining the v33, foreground/background, density and splash assertions. Missing either v26 reference or bypassing the obstruction hook should fail the corresponding check. Keep FC-01 to FC-04 regression methods and earlier closure coverage. Structural source checks verify wiring and resource references. Direct key delivery and callback lifecycle require Android runtime evidence.

No changes to mathematical or controller code, branding media, v33 resources, dependencies, locks, SDK levels, manifest, build setup, CI, legacy files or sealed evidence. `OldTargetApi` is outside the correction. Stop on a demonstrated scope expansion and report it for adjudication.

## Stop and handoff

1. **Source checkpoint.** After approval, report the exact changed paths and candidate commit/tree or reviewed local diff, source evidence for each finding, a dispatch trace, XML comparisons, focused test changes and `git diff --check`. Compilation, tests, lint and device evidence remain **NOT RUN** in the source-only phase.
2. **Independent source review.** Verify the supported interception point, unconsumed dispatch, callback ownership, key semantics, both v26 declarations and the affected tests. Confirm that the accepted FC-01 through FC-04 behavior and earlier closures are preserved.
3. **Later qualification.** Obtain new explicit Director authorization for one guarded offline invocation on the corrected candidate with the same nine Batch 08 entry tasks. Require fresh Debug and Release lint, zero errors/fatals, no `RestrictedApi`, `MonochromeLauncherIcon` or `MissingApplicationIcon`, and explicit disposition of `OldTargetApi` and any new warning. Reconcile the full fresh runner multiset against the 1,082-case historical baseline and the four new passing Batch 08 math cases. Check actual discovery against 1,288 occurrences and 78 reports plus any independently reviewed test delta. Preserve the raw results.
4. **Physical gate.** Later verify cold/warm lifecycle, real hardware keys including Back and volume, focus and TalkBack, IME/pointer isolation and launcher rendering. Use only a separately authorized physical test and artifact. P13 and P14 remain open.

**Decision requested after independent evidence reconciliation** — approve or revise the source-only scope and name the correction executor. The draft grants no current authority to implement or invoke Gradle.
