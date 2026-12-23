# CAL-SOVEREIGN-BRAND-IDENTITY-INTEGRATION-01 — IMPLEMENTATION REPORT

**Order:** `CAL-SOVEREIGN-BRAND-IDENTITY-INTEGRATION-01` (Version 1.0.0)  
**Classification:** PRIVATE — INTERNAL ENGINEERING  
**Date:** 2026-12-23  
**Primary Implementation Engineer:** Neon  
**Architecture and Security Authority:** GPT-6.2  
**Subsequent Independent Reviewer:** Muse  
**Status:** `SOURCE_IMPLEMENTED` / `NOT RUN` (awaiting independent source review and separate Android qualification)  
**P04 Status:** `PARTIAL`  
**Production Release Verdict:** `NO-GO`

---

## 1. Executor Attestation and Verified Baseline

- **Actual model identity:** Gemini Neon (Antigravity, maximum/high reasoning effort; exact internal runtime model ID string is not exposed to the executor environment and is not fabricated).
- **Provider / execution environment:** Google Antigravity on Windows 11 (`D:\Job\calculator`), PowerShell 5.1 shell.
- **Delegation:** None (all inspection, asset processing, coding, verification, and publication executed directly by Neon).
- **Local filesystem access:** Direct read/write to canonical workspace `D:\Job\calculator` and authorized read/cut access to `D:\Job\Calculator-Branding`.
- **GitHub access:** Pre-authenticated GitHub CLI (`mohamedelsayedarmy95`), private repository `mohamedelsayedarmy95/SuperPower-Calculator`, repository Actions `enabled=false` (`0` workflows, `0` runs).
- **Pre-existing local asset-processing tools used:** `ffmpeg` and `ffprobe` (`C:\Users\FskaLony\AppData\Roaming\npm\`), Python `3.15.2`, Pillow (`PIL 13.0.0`), `numpy 2.5.5`, `cv2 5.1.0`. Zero downloads, zero package installations.
- **Material limitations:** Under this order, Gradle execution, Android compilation, Android Lint, JUnit test execution, APK/AAB builds, emulator execution, and physical-device operations are strictly prohibited (`D-45` remains consumed and expired). All authored Kotlin code, resources, and tests are statically verified only and explicitly labeled `NOT RUN`.

### Verified Repository Baseline and Ancestry

| Reference | Commit SHA | Tree SHA | Disposition |
|---|---|---|---|
| Launch `engineering/p04-direct-batch-01` HEAD | `d15c82c886dbdac4d5efb138cf6d4ad715f48f18` | `a4ac22ec8a1ec0124c386fd0296ac10f59163f4f` | Verified exact pre-mutation baseline |
| Frozen Opus 5.6 06D source candidate | `ee6307b083a43d4a38a7bfea0bafbb0eb300c621` | `870c77e3f4cb021615c227f5ac2af857d24b9c56` | Preserved intact in ancestry; zero unauthorized edits |
| Protected remote `main` | `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0` | `9732cad41ebc09024fc87b28b205dd4346c8e7fe` | Untouched |
| Commit 01 (`feat(branding): ...`) | `0d8e8008e1768275c6ae55fe2c98e6f09914a827` | `6c68ea3537c7f606471b42fb4897948119ba3043` | Brand assets, launcher icons, API 31+ splash theme, manifest wiring |
| Commit 02 (`feat(startup): ...`) — **Frozen branding source candidate** | `25ed42b13171b5ae6be4e03267f6cbde1600c972` | `5957bf6ff2601eea0f26c66ad11f50cf61fbd58c` | Startup admission policy, native playback, overlay, `MainActivity`, EN/AR strings, B-01..B-20 tests |
| Commit 03 (`docs(branding): ...`) | Read from actual `engineering/p04-direct-batch-01` ref | Read from actual ref | Own future SHA intentionally not self-embedded |

---

## 2. Transactional Asset Relocation Record (Cut, Not Permanent Copy)

Every original source asset was validated by exact byte size and SHA-256 prior to transfer, copied byte-identically to its canonical destination, verified in both the working tree and the committed Git blob stream of Commit 01 (`0d8e8008e1768275c6ae55fe2c98e6f09914a827`), and only then removed from its original temporary source location. No parent directory was removed (`D:\Job\Calculator-Branding` remains intact and empty).

| Asset | Original Path | Canonical Destination | Size (B) | Original & Destination SHA-256 (Disk + Git Blob) | Source Removal State |
|---|---|---|---|---|---|
| A — Master logo | `D:\Job\calculator\SuperPower Calculator Logo.png` | `docs/design/assets/branding/superpower-calculator-logo-master.png` | `951,886` | `CBF0F915ECBCE7E18CB077F7916022CF7137E40DF149782229A849C190D5C132` | Removed after Commit 01 blob verification |
| B — Portrait intro MP4 | `D:\Job\Calculator-Branding\superpower-calculator-intro-9x16.mp4` | `app/src/main/res/raw/superpower_intro.mp4` | `967,582` | `E246C5F4D67F2541AB6674B6C5225DD46519C569E648DA7730AAE0737D7B6312` | Removed after Commit 01 blob verification |
| C — Landscape intro MP4 | `D:\Job\Calculator-Branding\superpower-calculator-intro-16x9.mp4` | `app/src/main/res/raw-land/superpower_intro.mp4` | `870,883` | `C0D1E29CA1E3A90BC5D5A62840B842255C0A38556359C6A929296F11B6DB582E` | Removed after Commit 01 blob verification |
| D — Portrait static fallback | `D:\Job\Calculator-Branding\superpower-calculator-intro-final-frame.png` | `app/src/main/res/drawable-nodpi/superpower_intro_final.png` | `648,469` | `69FA6E17706221D81FE7B82DF82B2A761E433621331BAA704D6FC9CAD2506E19` | Removed after Commit 01 blob verification |

### Approved Motion Asset Static Media Inspection (`ffprobe` / `ffmpeg`)

- `raw/superpower_intro.mp4`: `1080×1920`, `3.500000 s`, `105` frames, `30` FPS CFR, H.264 High Profile Level 4.0, `yuv420p`, BT.709 limited range (`tv`), `0` audio streams; full desktop decode `ffmpeg -v error -i ... -f null -` exited `0` (all 105 frames decoded cleanly).
- `raw-land/superpower_intro.mp4`: `1920×1080`, `3.500000 s`, `105` frames, `30` FPS CFR, H.264 High Profile Level 4.0, `yuv420p`, BT.709 limited range (`tv`), `0` audio streams; full desktop decode `ffmpeg -v error -i ... -f null -` exited `0` (all 105 frames decoded cleanly).
- Desktop FFmpeg decoding does not prove target Android device hardware-decoder latency or smoothness; on-device playback remains `NOT RUN`.

---

## 3. Derived Brand Identity Assets and Runtime Payload Budget

### Provenance of Derived Assets

- **Launcher symbol extraction:** Derived solely from the approved master logo (`docs/design/assets/branding/superpower-calculator-logo-master.png`, `1254×1254` RGB) by isolating the upper calculator emblem (`y ∈ [144, 775]`, excluding the `SuperPower Calculator` wordmark), removing the white background and enclosed orbital ribbon pockets with fringe decontamination, and centering the emblem inside the `66 dp` adaptive icon safe circle (`108 dp` canvas) over the approved `#040B1A` radial brand backdrop.
- **Adaptive & themed icons:** `mipmap-anydpi-v26/{ic_launcher,ic_launcher_round}.xml` compose `@drawable/ic_launcher_background` (radial `#122D5E` → `#091836` → `#040B1A`) with density-specific `@mipmap/ic_launcher_foreground` PNGs (`108×108` through `432×432`). `mipmap-anydpi-v33/{ic_launcher,ic_launcher_round}.xml` add `@drawable/ic_launcher_monochrome`, a purpose-built crisp white vector silhouette (rounded scientific calculator frame, integral + rising wave, central lightning bolt, `+` and `=`, sweeping orbital arc) bounded inside the `66 dp` safe circle.
- **Landscape static fallback provenance:** `app/src/main/res/drawable-land-nodpi/superpower_intro_final.png` (`1920×1080` RGB PNG, `421,161` B) was decoded via local `ffmpeg` from frame 104 of the approved landscape MP4 (`raw-land/superpower_intro.mp4`). It is explicitly documented as a decoded MP4 derivative, not a lossless original render sequence.
- **Google Play store icon (not packaged in APK):** `docs/design/assets/branding/superpower-calculator-play-icon.png` (`512×512` RGB PNG, `147,163` B, SHA-256 `2AEF7F24293602B36C5E4DF53E636B016B97A19883470F20C34CC28D0A726765`), composed cleanly from the extracted launcher emblem over the radial `#040B1A` canvas without wordmark clutter. No Google Play submission or certification is claimed.

### Complete Derived Asset Inventory

| Path | Dimensions / Format | Size (B) | SHA-256 |
|---|---|---:|---|
| `docs/design/assets/branding/superpower-calculator-play-icon.png` | `512×512` RGB PNG (non-APK) | `147,163` | `2AEF7F24293602B36C5E4DF53E636B016B97A19883470F20C34CC28D0A726765` |
| `app/src/main/res/drawable-land-nodpi/superpower_intro_final.png` | `1920×1080` RGB PNG (MP4 frame 104) | `421,161` | `577B9B9CC0B38E991DA60928BB8490F5816AEC415CBAC5072221A3EEAF7D58C6` |
| `app/src/main/res/drawable/ic_launcher_background.xml` | `108dp` VectorDrawable | `839` | `B8AE3D0BFB697C28E37CF44362D8382160F2BB9B9403FA8C5598A96ED97721E3` |
| `app/src/main/res/drawable/ic_launcher_monochrome.xml` | `108dp` VectorDrawable | `2,859` | `B9D16F0EA195BE0C83DDF0B7B5222C3BCFBAE625F33B20398D0AA48FBB21ECA3` |
| `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` | Adaptive icon XML | `271` | `7DE0107B4BCFB9EA8952D8796A3CAE2F985DA4E7D07DB07FCB594BD69DEECC33` |
| `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml` | Adaptive icon XML | `271` | `7DE0107B4BCFB9EA8952D8796A3CAE2F985DA4E7D07DB07FCB594BD69DEECC33` |
| `app/src/main/res/mipmap-anydpi-v33/ic_launcher.xml` | Adaptive+monochrome XML | `342` | `71851958BE7D87B2A32BD3DA5DDAD0FC2073098B32BB9EB2B6BC905F89525A16` |
| `app/src/main/res/mipmap-anydpi-v33/ic_launcher_round.xml` | Adaptive+monochrome XML | `342` | `71851958BE7D87B2A32BD3DA5DDAD0FC2073098B32BB9EB2B6BC905F89525A16` |
| `app/src/main/res/values/brand_colors.xml` | Color XML (`#040B1A`) | `294` | `F91C8508F595847858119C3B9B94911B578C76E253C8D5889DAE00D3A386B11B` |
| `app/src/main/res/values-v31/themes.xml` | API 31+ light splash theme | `430` | `5D37C4A574E32F57D3BC55C8993F5AD2546B3DD52CAF68991D268281F4E36DD3` |
| `app/src/main/res/values-night-v31/themes.xml` | API 31+ dark splash theme | `424` | `30856FF84F5B39CC6D4DA60F8E5A9A1F13C3CFF740734FA5F1CDEB1B625F0451` |
| `app/src/main/res/mipmap-mdpi/ic_launcher.png` | `48×48` RGBA PNG | `4,381` | `09F1024D1512C2B0A9E7FC5F049C009714ACC180C3FE40573F5FE65BFE435A06` |
| `app/src/main/res/mipmap-mdpi/ic_launcher_round.png` | `48×48` RGBA PNG | `4,456` | `2A9977578288F7BA2692C5D395D5B9B66D6510AA1EEE8EF039BA1B7C98EE68AE` |
| `app/src/main/res/mipmap-mdpi/ic_launcher_foreground.png` | `108×108` RGBA PNG | `6,590` | `273CDC8C01BEF88630F6155C328305197375C335D3F65030786CC0DB96A4E01F` |
| `app/src/main/res/mipmap-hdpi/ic_launcher.png` | `72×72` RGBA PNG | `8,381` | `BB7C7D51BA1FB59BA59B0B100ECEBE41B5AF2E9C9AF4D671B51EC2A902499125` |
| `app/src/main/res/mipmap-hdpi/ic_launcher_round.png` | `72×72` RGBA PNG | `8,342` | `6C888F15F823166CE8C3546D44D7D8FF331C1EA092450F7C5B1D31114F56D9F3` |
| `app/src/main/res/mipmap-hdpi/ic_launcher_foreground.png` | `162×162` RGBA PNG | `12,896` | `1D6082DFB1129290DAB4E1F6B9D9ED53EB06941B59BA1731F9CE2F35CB696BFE` |
| `app/src/main/res/mipmap-xhdpi/ic_launcher.png` | `96×96` RGBA PNG | `13,156` | `69B72424880EC8189137264F74D45D72A9AC97EDAB6216843349747BA13A4C79` |
| `app/src/main/res/mipmap-xhdpi/ic_launcher_round.png` | `96×96` RGBA PNG | `13,120` | `F686F86F2089CC0BE249151C191EEF0C4E28BDBBFBF4E8D652B59BEC2888299B` |
| `app/src/main/res/mipmap-xhdpi/ic_launcher_foreground.png` | `216×216` RGBA PNG | `20,699` | `52EBA90DFF8B675A18B9DC53C7C743B6DCC716414638D40A9BDC290380384511` |
| `app/src/main/res/mipmap-xxhdpi/ic_launcher.png` | `144×144` RGBA PNG | `24,802` | `BCF88CC71090972C94D3CED5AEA9F83E33CC9F8A0E299679E9AD02BD8BEDCF96` |
| `app/src/main/res/mipmap-xxhdpi/ic_launcher_round.png` | `144×144` RGBA PNG | `24,717` | `284472E0AA55D851D1AFDFD4D1851E16D1E9198FA4F89B6FA1317E81FDAC1CAA` |
| `app/src/main/res/mipmap-xxhdpi/ic_launcher_foreground.png` | `324×324` RGBA PNG | `39,795` | `96167027063B9286148092480A3F696C760B8313560BC9D52F81670CAEEDB93E` |
| `app/src/main/res/mipmap-xxxhdpi/ic_launcher.png` | `192×192` RGBA PNG | `37,779` | `22491C9F8998394C5653501ADA9BD4D9786936A244BB8B4B2DE03B74C8A9FB80` |
| `app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png` | `192×192` RGBA PNG | `37,416` | `47FE9A003DD8B19A1EA9C31CD8F8CC51FD4C12642BCE14413A827485CE322E35` |
| `app/src/main/res/mipmap-xxxhdpi/ic_launcher_foreground.png` | `432×432` RGBA PNG | `62,987` | `CB88636F3158A507565FFCADB4DF6F73B25CF4F7AAAF08641A733A38C210DF11` |

- **Total packaged runtime branding payload (`app/src/main/res/**` branding additions):** `3,233,684` bytes (`3.084 MiB`), safely below the `5,242,880` B (5 MiB) budget.
- **Unpackaged design artifacts:** `docs/design/assets/branding/superpower-calculator-logo-master.png` (`951,886` B) and `superpower-calculator-play-icon.png` (`147,163` B) stay outside Android resource directories.
- **Actual APK delta / decoder memory / startup latency:** `NOT RUN` (unmeasured until separately authorized build and device qualification).

---

## 4. Startup Presentation, Media Playback, Lifecycle and Security Contracts

### Architecture Overview

1. **`IntroPolicy.kt`** (`app/src/main/java/com/superpowercalculator/app/branding/IntroPolicy.kt`):
   - Pure JVM deterministic logic with zero Android framework dependencies.
   - `ProcessIntroAdmission` / `IntroAdmissionGate`: narrow process-lifetime `AtomicBoolean` gate retaining zero Activity or calculator references. Admits the motion intro only on a genuine fresh process launch when `hasSavedInstanceState == false` and `reducedMotion == false`. Consumes admission immediately so warm foreground returns, saved-state recreations, rotations, and configuration changes never replay the intro.
   - `IntroSessionStateMachine`: enforces monotonic deadlines (`INTRO_PREPARATION_TIMEOUT_MS = 350L`, `INTRO_MAX_OVERLAY_LIFETIME_MS = 4_000L`) anchored strictly to admission time and never extended on prepare, retry, rotation, or error; validates active ownership generation tokens to drop stale/duplicate callbacks; executes single idempotent settlement (`settle()`) and single idempotent resource release (`releaseResourceOnce()`); clears overlay once on `onHostStopped()` and silences all subsequent publication after stop/destroy.
   - `IntroOrientation` & `computeContainedViewportFit(...)`: computes centered aspect-preserving `scaleX`/`scaleY` for 9:16 portrait (`raw/`, `drawable-nodpi/`) and 16:9 landscape (`raw-land/`, `drawable-land-nodpi/`) without stretching or cropping across phones, tablets, narrow viewports, tall displays, and multi-window layouts.
2. **`IntroPlayback.kt`** (`app/src/main/java/com/superpowercalculator/app/branding/IntroPlayback.kt`):
   - Native Android platform `MediaPlayer` + `TextureView` + `AssetFileDescriptor` (`resources.openRawResourceFd(R.raw.superpower_intro)`) with zero external SDKs, zero Media3/ExoPlayer, zero WebView, and zero new Gradle dependencies.
   - Respects `afd.startOffset` and `afd.declaredLength` and closes `AssetFileDescriptor` inside `finally`.
   - Uses `prepareAsync()`, `setVolume(0f, 0f)`, `isLooping = false`, `textureView.isOpaque = false` (so letterbox regions transparently reveal `#040B1A`), and centered `Matrix.setScale(...)` transforms.
   - Detects first rendered frame via `MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START` with a `TextureView.onSurfaceTextureUpdated` fallback after `start()` for OEM decoders that omit the info callback.
   - `MainLooperDeadlineScheduler` uses main-looper `Handler.postDelayed` / `removeCallbacks` with zero `Thread.sleep` or blocking waits.
   - `release()` is guarded by `AtomicBoolean.compareAndSet(false, true)`, clears all 5 `MediaPlayer` listeners, detaches `TextureView.surfaceTextureListener`, detaches and releases `Surface`, stops/resets/releases `MediaPlayer`, and nulls all object references.
3. **`BrandIntro.kt`** (`app/src/main/java/com/superpowercalculator/app/branding/BrandIntro.kt`):
   - Renders above the already-initialized `CalculatorRoute` inside `MainActivity`'s root `Box(Modifier.fillMaxSize())` without recreating calculator state upon dismissal.
   - `#040B1A` backdrop matches API 31+ `windowSplashScreenBackground` (`values-v31/themes.xml`, `values-night-v31/themes.xml`) while preserving existing light (`#F3F1EB`) and dark (`#111A1A`) `window_background` Instrument palette contracts.
   - Keeps `TextureView` at `alpha = 0f` until `firstFrameRendered == true` (preventing black-frame flicker), intercepts pointer events over obscured calculator controls, binds `BackHandler(enabled = true)` during active overlay only, preserves LTR brand artwork in RTL locales via `CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr)`, exposes a localized top-end `Skip intro` / `تخطي المقدمة` pill inside `WindowInsets.safeDrawing` (≥`48 dp` touch target, `Role.Button`, ~16.4:1 text contrast), immediately dismisses on skip/Back/error/timeout/stop, and runs a bounded `180 ms` cross-fade from frame 104 (`R.drawable.superpower_intro_final`) on natural completion (disabled under reduced motion).
4. **`MainActivity.kt` & `AndroidManifest.xml`:**
   - `MainActivity.kt` preserves all existing Opus 06D `LiveValueActions` callbacks, `CalculatorRoute` wiring, `copyCanonicalResult`, single settings query (failing safe to non-animated intro when animation scale cannot be read safely), and `onStop()` calling `viewModel.onHostStoppedOrReplaced()`, adding only Activity-scoped `IntroHostCoordinator` lifecycle hooks (`onStop()` / `onDestroy()`).
   - `AndroidManifest.xml` adds only `android:icon="@mipmap/ic_launcher"` and `android:roundIcon="@mipmap/ic_launcher_round"`, preserving single exported `.MainActivity`, zero permissions, `allowBackup="false"`, `usesCleartextTraffic="false"`, `supportsRtl="true"`, `@xml/backup_rules`, `@xml/data_extraction_rules`, and `@style/Theme.SuperPowerCalculator`. Disappearance of historical `MissingApplicationIcon` lint warning remains `EXPECTED / NOT RUN` until actual lint execution.

---

## 5. Local Static Visual Previews (Non-Runtime)

Static local preview renders were generated under gitignored `tmp/brand-previews/` and visually inspected to verify silhouette clarity, fringe-free extraction, 66 dp adaptive safe-zone compliance, and portrait/landscape aspect framing. **These are local static visual previews, NOT screenshots of a running Android application.**

- Master logo: `docs/design/assets/branding/superpower-calculator-logo-master.png`
- Store-listing icon (512×512): `docs/design/assets/branding/superpower-calculator-play-icon.png`
- Legacy launcher icon sizes (48–192 px): `tmp/brand-previews/preview-legacy-sizes.png`
- Adaptive icon masks (circle, rounded-square, squircle): `tmp/brand-previews/preview-adaptive-masks.png`
- Monochrome icon preview (Material You light/dark & 72/48 px): `tmp/brand-previews/preview-monochrome.png`
- Portrait & landscape startup composition preview: `tmp/brand-previews/preview-startup-compositions.png`

---

## 6. Falsification Matrix (B-01..B-20), Test Inventory and Verification Boundaries

### Authored Test Inventory (All New & Opus Tests `NOT RUN`)

| Test File | Authored `@Test` Methods | Expected Runner Occurrences (`debug` + `release`) | Execution Status |
|---|---:|---:|---|
| `app/src/test/java/com/superpowercalculator/app/branding/IntroPolicyTest.kt` | 16 (`b01`..`b16`) | 32 | `NOT RUN` |
| `app/src/test/java/com/superpowercalculator/app/branding/BrandingResourceContractTest.kt` | 4 (`b17`..`b20`) | 8 | `NOT RUN` |
| `app/src/test/java/com/superpowercalculator/app/ResourceAndThemeContractTest.kt` | Additive icon assertions inside existing `manifestResourceReferencesResolve` | 0 additional occurrences | `NOT RUN` |

- **Last locally qualified host-JVM baseline:** `1,082` runner testcase occurrences / `68` XML reports (`feb62fa73b383e5462dbe9637f454c0147b11c2d`, Batch 07 D-46).
- **Frozen Opus 06D candidate expectation (`ee6307b0...`):** `+47` authored test methods (`+90` expected occurrences, `+2` XML reports) → `1,172` expected occurrences / `70` XML reports (`NOT RUN`).
- **New Neon branding candidate delta (`25ed42b1...`):** `+20` authored test methods (`+40` expected occurrences, `+4` XML reports) → **`1,212` total expected runner occurrences / `74` expected XML reports (`NOT RUN`)**.

### B-01..B-20 Falsification Matrix Disposition

| ID | Requirement | Authored Pure-JVM / Structural Coverage | Remaining Android Runtime / Device Qualification |
|---|---|---|---|
| B-01 | Fresh eligible launch admits motion intro | `IntroPolicyTest.b01_freshEligibleLaunchAdmitsMotionIntro` (`NOT RUN`) | Cold process launch on physical Android device (`NOT RUN`) |
| B-02 | Reduced motion refuses video admission | `IntroPolicyTest.b02_reducedMotionRefusesVideoAdmissionAndConsumesGate` (`NOT RUN`) | Developer Options Animator Duration Scale = Off on device (`NOT RUN`) |
| B-03 | Saved-state recreation does not replay | `IntroPolicyTest.b03_savedStateRecreationDoesNotReplay` (`NOT RUN`) | Activity recreation / Don't Keep Activities on device (`NOT RUN`) |
| B-04 | Warm foreground return does not replay | `IntroPolicyTest.b04_warmForegroundReturnDoesNotReplay` (`NOT RUN`) | Home → Recents warm resume on device (`NOT RUN`) |
| B-05 | Rotation does not restart playback | `IntroPolicyTest.b05_rotationOrConfigurationChangeTerminatesWithoutRestarting` (`NOT RUN`) | Mid-intro device rotation (`NOT RUN`) |
| B-06 | User skip settles intro once | `IntroPolicyTest.b06_userSkipSettlesIntroExactlyOnce` (`NOT RUN`) | Touch + keyboard + TalkBack Skip activation on device (`NOT RUN`) |
| B-07 | Back during intro dismisses intro | `IntroPolicyTest.b07_backDuringIntroDismissesIntroToCalculator` (`NOT RUN`) | System Back gesture/button during & after intro (`NOT RUN`) |
| B-08 | Decoder preparation timeout reveals calculator | `IntroPolicyTest.b08_decoderPreparationTimeoutRevealsCalculator` (`NOT RUN`) | Real decoder startup timing on low/mid Android hardware (`NOT RUN`) |
| B-09 | Absolute overlay deadline cannot be extended | `IntroPolicyTest.b09_absoluteOverlayDeadlineCannotBeExtended` (`NOT RUN`) | Wall-clock / monotonic timeout verification on device (`NOT RUN`) |
| B-10 | Decoder failure reveals calculator | `IntroPolicyTest.b10_decoderFailureAndMissingResourceRevealCalculator` (`NOT RUN`) | Real `MediaPlayer.OnErrorListener` fault path (`NOT RUN`) |
| B-11 | Late callback cannot revive intro | `IntroPolicyTest.b11_lateCallbackCannotReviveSettledIntro` (`NOT RUN`) | Asynchronous native callback teardown race on device (`NOT RUN`) |
| B-12 | Duplicate terminal callback harmless | `IntroPolicyTest.b12_duplicateTerminalCallbacksAreHarmless` (`NOT RUN`) | Native player double-callback resilience (`NOT RUN`) |
| B-13 | Resource release idempotent | `IntroPolicyTest.b13_resourceReleaseIsIdempotentAcrossSettlementAndTeardown` (`NOT RUN`) | `dumpsys media.player` / native codec leak check (`NOT RUN`) |
| B-14 | Stopped/destroyed owner publishes no new state | `IntroPolicyTest.b14_stoppedOrDestroyedOwnerCannotPublishNewPlaybackState` (`NOT RUN`) | Mid-prepare stop/destroy lifecycle on device (`NOT RUN`) |
| B-15 | Intro dismissal does not recreate calculator state | `IntroPolicyTest.b15_introDismissalDoesNotMutateOrRecreateCalculationSession` (`NOT RUN`) | Compose tree preservation & `CalculatorViewModel` identity on device (`NOT RUN`) |
| B-16 | Portrait/landscape resource selection & fit | `IntroPolicyTest.b16_portraitAndLandscapeSelectionAndAspectPreservingFit` (`NOT RUN`) | Portrait/landscape/tablet/cutout/multi-window visual check (`NOT RUN`) |
| B-17 | Manifest security attributes preserved | `BrandingResourceContractTest.b17_manifestPreservesAllSecurityAttributesAlongsideLauncherIcons` (`NOT RUN`) | Merged debug/release manifest & packaged APK `aapt2` audit (`NOT RUN`) |
| B-18 | Launcher resources resolve structurally | `BrandingResourceContractTest.b18_launcherAdaptiveMonochromeAndSplashResourcesResolveStructurally` + `ResourceAndThemeContractTest` (`NOT RUN`) | Physical Android launcher rendering (adaptive & Android 13+ themed icon) (`NOT RUN`) |
| B-19 | EN/AR keys & placeholders consistent | `BrandingResourceContractTest.b19_brandingStringsMaintainEnglishArabicParityAndCleanRtlCopy` + `ResourceAndThemeContractTest` (`NOT RUN`) | Arabic RTL layout, TalkBack, and LTR artwork lock on device (`NOT RUN`) |
| B-20 | Approved motion asset identities unchanged | `BrandingResourceContractTest.b20_approvedMotionAndFallbackAssetsMatchCanonicalSha256AndBudget` (`NOT RUN`) | Packaged APK `res/raw` entry verification (`NOT RUN`) |

### Local Static Checks Actually Executed

- Exact SHA-256 & byte verification of all 4 original approved assets before/after relocation and in Commit 01 Git blobs (`PASS`).
- `ffprobe` metadata & full `ffmpeg -v error -f null -` decode of both portrait and landscape MP4s (`PASS` desktop decode only).
- XML well-formedness validation across all 10 new/modified Android XML files (`PASS`).
- EN/AR resource parity audit across all `243` string keys and `5` plurals (`0` mismatches, `0` placeholder diffs, `0` raw bidi overrides — `PASS`).
- Kotlin static syntax/brace/import/API-level (API ≤ 17 platform calls, Compose 1.7.6 / Material3 1.3.1 / Activity 1.9.3 pinned in `app/gradle.lockfile`) and forbidden-pattern scan (`0` `Thread.sleep`, `0` synchronous `prepare()`, `0` `WebView`/`ExoPlayer`/`Media3`/`INTERNET`/mocking libraries — `PASS`).
- Scope boundary check confirming zero unauthorized edits to Opus 06D math/controller/UI paths, zero changes to the 4 legacy files, 6 lockfiles, 598 verification pins, or historical APK (`9,111,682` B, SHA-256 `924F3087F31D34F036B1D4EF2121C10296E4E91D7CEC60C8F68DFB267617F654`) (`PASS`).
- `git diff --check` clean (`PASS`).

---

## 7. Changed-Path Inventory (Source Commits 01–02)

- **Modified existing production/test paths (5):** `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/superpowercalculator/app/MainActivity.kt`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values-ar/strings.xml`, `app/src/test/java/com/superpowercalculator/app/ResourceAndThemeContractTest.kt`.
- **Added branding production Kotlin sources (3):** `app/src/main/java/com/superpowercalculator/app/branding/{IntroPolicy.kt,IntroPlayback.kt,BrandIntro.kt}`.
- **Added branding unit tests (2):** `app/src/test/java/com/superpowercalculator/app/branding/{IntroPolicyTest.kt,BrandingResourceContractTest.kt}`.
- **Added branding resources (28):** `raw/superpower_intro.mp4`, `raw-land/superpower_intro.mp4`, `drawable-nodpi/superpower_intro_final.png`, `drawable-land-nodpi/superpower_intro_final.png`, `drawable/{ic_launcher_background.xml,ic_launcher_monochrome.xml}`, `mipmap-anydpi-v26/{ic_launcher.xml,ic_launcher_round.xml}`, `mipmap-anydpi-v33/{ic_launcher.xml,ic_launcher_round.xml}`, 15 PNGs across `mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/{ic_launcher,ic_launcher_round,ic_launcher_foreground}.png`, `values/brand_colors.xml`, `values-v31/themes.xml`, `values-night-v31/themes.xml`.
- **Added non-packaged design assets (2):** `docs/design/assets/branding/{superpower-calculator-logo-master.png,superpower-calculator-play-icon.png}`.
- **Documentation paths (Commit 03):** `docs/reports/CAL-SOVEREIGN-BRAND-IDENTITY-INTEGRATION-01-REPORT.md`, `docs/continuity/CALCULATOR_CONTINUE_CHAT.md`, `docs/architecture/ARCHITECTURE_DECISIONS.md`, `docs/features/FEATURE_REGISTRY.md`, `docs/quality/VERIFICATION_STANDARD.md`, `docs/roadmap/MASTER_ROADMAP.md`.

---

## 8. Next Gate

Independent source review by **Muse** distinguishing (1) frozen Opus 06D source (`ee6307b083a43d4a38a7bfea0bafbb0eb300c621`), (2) Neon branding & startup delta (`25ed42b13171b5ae6be4e03267f6cbde1600c972`), and (3) integrated application preservation; followed by separately authorized guarded host-JVM/lint qualification (under renewed `D-45`, expecting `1,212` runner occurrences / `74` XML reports) and separate physical-device Android qualification. **P04 remains `PARTIAL`; production release remains `NO-GO`.**
