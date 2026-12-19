# CAL-SOVEREIGN-ANDROID-FOUNDATION-CLOSURE-04 (P02 Closure) — Execution Report

**Mission ID:** `CAL-SOVEREIGN-ANDROID-FOUNDATION-CLOSURE-04`  
**Phase:** P02 Closure  
**Date:** 2026-12-19  
**Primary Engineer:** Antigravity (Gemini Neon, extra-high reasoning)  
**Supporting Engineer:** Nemotron 3 Ultra (not invoked; zero work attributed)  
**Architecture Authority:** GPT-6.2  
**Final Decision Authority:** Project Director  
**Workspace:** `D:\Job\calculator`  
**Repository:** `mohamedelsayedarmy95/SuperPower-Calculator` (private), branch `main`  
**Starting Approved HEAD:** `7d5a1893da32330409de9c778481f62f13698204` (tree `da801bf85fcc43e5c10c1a201578f6ad97a8329b`)  
**Verdict:** **`PARTIAL`** — all local software, security, backup compilation, effective merged/packaged manifest allowlist, explicit `apksigner`, 598/598 supply-chain/PGP/license/OSV, shared-cache forensics, API 36 read-only inventory, and documentation closure items are **RESOLVED with executed evidence**; physical USB device smoke requalification of the rebuilt corrected debug APK (`00B3D3A4...`) remains **`BLOCKED` / `NOT RUN`** because no authorized physical Android device was connected over USB (`adb devices -l` returned empty). No P03 work started; no Google Play release eligibility claimed.

---

## 1. Guarded Synchronization & Legacy Preservation

- **Workspace & remote verified:** `D:\Job\calculator`; `origin` = `https://github.com/mohamedelsayedarmy95/SuperPower-Calculator.git` (sanitized, no credentials); branch `main`; working tree clean prior to sync.
- **Pre-sync local HEAD:** `49da289762385f585ff0240a87c06d591ddfa355` (Mission 03 published HEAD).
- **Fetched GPT-6.2 commits (`git fetch origin`):**
  1. `f275ddde631fab888c7a81bc9307c9be829bb363` — `fix: cover device-protected backup domains and record P02 qualification gaps`
  2. `9c559b366cfc436d86285eb79c6a618042cc0597` — `docs: align foundation gates with independent P02 review`
  3. `7d5a1893da32330409de9c778481f62f13698204` — `docs: set exact P02 closure resume checkpoint`
- **Ancestry & fast-forward:** `git merge-base --is-ancestor HEAD origin/main` exit `0`; `git merge --ff-only origin/main` exit `0`.
- **Resulting HEAD & tree:** `7d5a1893da32330409de9c778481f62f13698204` / `da801bf85fcc43e5c10c1a201578f6ad97a8329b` (exact match to approved checkpoint).
- **Preserved legacy files (re-verified pre-sync, post-sync, and post-build — byte-identical):**
  - `app.js` — `7A548B87CB77E70BB617AADB79E04D46CE479BF02EB06079E808F8885E332D8D`
  - `index.html` — `CF207967EF0B3BD2C47F5EE02C0038274977EA196D5D5A7D045B3007BE24279C`
  - `styles.css` — `29F288F215EE2D484712F608A24C20C69D9E47CFBA60869562B3E00E12FCEBFA`
  - `Untitled-1.py` — `16C6F8075E9B6F426778F2BC912BDB96267826912E10E0D985739F22914A6804`

---

## 2. Storage Measurements & Shared-Cache Forensics

### 2.1 Disk Measurements (PowerShell `Win32_LogicalDisk`, exact bytes)

| Point | C: Free Bytes (GiB) | D: Free Bytes (GiB) | Shared `GRADLE_USER_HOME\caches` | Project `app/build` | Project `.gradle` | Project `tmp` |
|---|---|---|---|---|---|---|
| Mission 04 preflight (before sync/builds) | `13,434,269,696` (12.512) | `96,468,688,896` (89.843) | `5,968,904,610` B (69,997 files) | `64,300,076` B (582 files) | `2,266,637` B (66 files) | `2,151,367` B (75 files) |
| Post clean build / tests / lint / supply-chain audit | `13,408,747,520` (12.488) | `96,462,901,248` (89.838) | `5,969,017,912` B (70,057 files) | `68,557,715` B (685 files) | `2,433,710` B (66 files) | `2,549,144` B (125 files) |
| **Delta** | `-25,522,176` B (-24.34 MiB) | `-5,787,648` B (-5.52 MiB) | **`+113,302` B (+0.11 MiB; 0 deletions)** | `+4,257,639` B | `+167,073` B | `+397,777` B |

Zero emulators, AVDs, system images, duplicate toolchains, missing build dependencies, or global Gradle changes were performed. `TEMP`, `TMP`, and `java.io.tmpdir` were redirected to `D:\Job\calculator\tmp\os-tmp`.

### 2.2 Root Cause of Mission 03 Shared-Cache Shrinkage (`9.22 GB -> 5.45 GB`)

Primary daemon logs in `D:\Development\Caches\Gradle\daemon\` establish with direct timestamped evidence that **automatic Gradle periodic LRU cache cleanup** caused the Mission 03 shrinkage between `14:32:03` and `14:38:15` on `2026-12-19`:

1. **`D:\Development\Caches\Gradle\daemon\9.4.1\daemon-25660.out.log`** (`2026-12-19T14:33:26–14:33:33+0200`, during Mission 03's `probe-agp92` run): `jars-9` and `modules-2` had last been cleaned 260 hours earlier (>24h default interval). `LeastRecentlyUsedCacheCleanup` deleted **57 files/directories** from `jars-9` (unused since Dec 12, 7-day retention) and **2,526 files/directories** from `modules-2\files-2.1` (unused since Nov 19, 30-day retention).
2. **`D:\Development\Caches\Gradle\daemon\8.9\daemon-16264.out.log`** (`2026-12-19T14:36:43–14:37:30+0200`, during Mission 03's `wrapper-gen` run): `8.9\groovy-dsl`, `8.9\transforms`, and `8.9\kotlin-dsl` had last been cleaned 260 hours earlier. `LeastRecentlyUsedCacheCleanup` deleted **6** (`groovy-dsl`), **21,951** (`8.9\transforms`, 36.5s), and **294** (`kotlin-dsl`, 10.4s) files/directories not accessed since Dec 12.

### 2.3 Invocation-Scoped Protection & Residual Risk

- Bytecode inspection (`javap` on `gradle-core-api-8.9.jar` and `DefaultCacheCleanupExecutor`) confirmed Gradle 8.9's `Settings.caches { cleanup.set(Cleanup.DISABLED) }` maps to `CleanupFrequency.NEVER` (unconditionally returning `false` from `requiresCleanup(Instant)`).
- Mission 04 invoked Gradle with a project-local gitignored init script `-I D:\Job\calculator\tmp\no-cache-cleanup.init.gradle.kts` (`beforeSettings { caches { cleanup.set(Cleanup.DISABLED) } }`), verified active via `settingsEvaluated` output and zero cache deletions (`+113,302` B metadata only) without touching global `GRADLE_USER_HOME/init.d` or `gradle.properties`.
- **Residual risk:** Any future Gradle invocation omitting `-I` (or Android Studio sync / another project sharing `D:\Development\Caches\Gradle`) will still execute Gradle's default 24-hour LRU cleanup unless the Director separately authorizes a global `GRADLE_USER_HOME/init.d` cache policy.

---

## 3. Backup Security Correction Qualification

- Consulted official Android Auto Backup documentation (`https://developer.android.com/identity/data/autobackup`, verified 2026-12-19).
- Verified `app/src/main/res/xml/backup_rules.xml` (`<full-backup-content>`) and `app/src/main/res/xml/data_extraction_rules.xml` (`<cloud-backup>` and `<device-transfer>`) exclude all 9 documented domains (`root`, `file`, `database`, `sharedpref`, `external`, `device_root`, `device_file`, `device_database`, `device_sharedpref`) with `path="."`, zero `<include>` rules, zero duplicates, and `android:allowBackup="false"` intact.
- Strengthened `ResourceAndThemeContractTest.manifestResourceReferencesResolve` to verify `@xml/backup_rules` and `@xml/data_extraction_rules` manifest references resolve to real XML files; all 7 tests in `ResourceAndThemeContractTest` passed.
- Verified actual resource compilation compatibility inside the rebuilt debug APK via `aapt2 dump xmltree app-debug.apk --file res/xml/backup_rules.xml` and `--file res/xml/data_extraction_rules.xml`: all 9 full-domain exclusions compiled cleanly into binary APK XML for legacy, `cloud-backup`, and `device-transfer`.
- **Limitation:** Backup exclusion is verified at source, JVM contract, and compiled APK resource levels only; runtime Android OS / OEM backup execution on untested Android versions is `NOT RUN`.

---

## 4. Effective Merged Debug/Release & Packaged APK Manifest Security Audit

Audited actual generated artifacts:
- Merged debug manifest: `app/build/intermediates/packaged_manifests/debug/processDebugManifestForPackage/AndroidManifest.xml` (+ `manifest-merger-debug-report.txt`)
- Merged release manifest: `app/build/intermediates/packaged_manifests/release/processReleaseManifestForPackage/AndroidManifest.xml` (+ `manifest-merger-release-report.txt`)
- Packaged debug APK binary manifest: `aapt2 dump permissions`, `aapt2 dump badging`, `aapt2 dump xmltree app-debug.apk --file AndroidManifest.xml`

### 4.1 Actual Effective Permissions, Components & Security Attributes

| Category | Effective Entry / Value | Debug Merged & APK | Release Merged | Provenance (`manifest-merger-*-report.txt`) | Exposure & Allowlist Rationale |
|---|---|---|---|---|---|
| Declared `<permission>` | `com.superpowercalculator.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (`protectionLevel="signature"` / `0x2`) | Present | Present | `androidx.core:core:1.13.1` | App-private signature permission used by `ContextCompat.RECEIVER_NOT_EXPORTED` on API < 33; prevents third-party spoofing; **ALLOWED** |
| Requested `<uses-permission>` | `com.superpowercalculator.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | Present | Present | `androidx.core:core:1.13.1` | Pairs with app-internal signature permission above. **Zero `INTERNET`, network, or dangerous permissions.** **ALLOWED** |
| `<application>` attributes | `allowBackup="false"`, `usesCleartextTraffic="false"`, `supportsRtl="true"`, `extractNativeLibs="false"`, `fullBackupContent="@xml/backup_rules"`, `dataExtractionRules="@xml/data_extraction_rules"`, `appComponentFactory="androidx.core.app.CoreComponentFactory"`, `networkSecurityConfig` absent, `testOnly` absent | `debuggable="true"` | `debuggable` absent | App manifest + AGP injection + `androidx.core:core:1.13.1` | Conservative offline defaults; `debuggable` strictly debug-only; **ALLOWED** |
| `<activity>` (exported) | `com.superpowercalculator.app.MainActivity` (`exported="true"`, `MAIN` + `LAUNCHER`, 0 `<data>`, no custom permission) | Present | Present | `app/src/main/AndroidManifest.xml` | Sole launcher entry point; no deep links; **ALLOWED** |
| `<activity-alias>` / `<service>` | None (`0` / `0`) | Absent | Absent | — | No background services or aliases |
| `<provider>` (non-exported) | `androidx.startup.InitializationProvider` (`authorities="com.superpowercalculator.app.androidx-startup"`, `exported="false"`, `grantUriPermissions` absent/false, `<meta-data>`: `EmojiCompatInitializer`, `ProcessLifecycleInitializer`, `ProfileInstallerInitializer`) | Present | Present | `androidx.startup:1.1.1`, `emoji2:1.3.0`, `lifecycle-process:2.8.7`, `profileinstaller:1.3.1` | App-private startup initializer required by Compose/Lifecycle/Emoji2; not exported, zero URI grants; **ALLOWED** |
| `<receiver>` (exported, permission-gated) | `androidx.profileinstaller.ProfileInstallReceiver` (`exported="true"`, `enabled="true"`, `directBootAware="false"`, `permission="android.permission.DUMP"`, actions: `INSTALL_PROFILE`, `SKIP_FILE`, `SAVE_PROFILE`, `BENCHMARK_OPERATION`, 0 `<data>`) | Present | Present | `androidx.profileinstaller:1.3.1` | ART baseline-profile receiver restricted to system/shell callers holding `android.permission.DUMP` (`signature|privileged|development`); inaccessible to normal third-party apps; **ALLOWED** |

### 4.2 Automated Enforcement & Negative Verification

- Retained `ManifestContractTest.kt` (3 tests) unchanged as the source-manifest contract layer.
- Added `EffectiveManifestSecurityContract.kt` + `MergedManifestSecurityContractTest.kt` (10 tests, zero new dependencies), wired in `app/build.gradle.kts` (`dependsOn("processDebugManifestForPackage", "processReleaseManifestForPackage")` with Gradle `inputs.file(...)` tracking) to validate both merged debug (`expectedDebuggable = true`) and merged release (`expectedDebuggable = false`) manifests.
- Verified genuine failure via 8 controlled negative fixture tests (including `assertThrows(AssertionError::class.java)` on `assertValid`) covering: `INTERNET` permission, dangerous `CAMERA` permission, weakened `protectionLevel="normal"`, unprotected `ProfileInstallReceiver`, unexpected exported `<service>`, exported/`grantUriPermissions` `InitializationProvider`, `debuggable="true"`/`testOnly="true"` on release manifest, and `allowBackup="true"`/`usesCleartextTraffic="true"`/deep-link `<data>`.

---

## 5. Explicit APK Signing Verification

- **Artifact path:** `D:\Job\calculator\app\build\outputs\apk\debug\app-debug.apk`
- **Byte size:** `8,709,870` bytes
- **SHA-256:** `00B3D3A41F8CAD877B36D2B74C08B2F7A8991B3588B322F41617BFABE0F5E7DA`
- **Command:** `D:\Development\Android\Sdk\build-tools\34.0.0\apksigner.bat verify --verbose --print-certs D:\Job\calculator\app\build\outputs\apk\debug\app-debug.apk`
- **Exit code:** `0` (`Verifies`)
- **Verified schemes:** `v1: false`, **`v2 (APK Signature Scheme v2): true`**, `v3: false`, `v3.1: false`, `v4: false`, `SourceStamp: false`
- **Signer #1 certificate DN:** `C=US, O=Android, CN=Android Debug` (1 signer; RSA 2048-bit)
- **Public certificate SHA-256 fingerprint:** `a02c43eae8734044d3f85d4bc094da5b074fad989e1b354414fa11462b0e2be4` (public key SHA-256: `5ce4164f2c7182f36ecc122bce9dfde55b60445aa82925285d7f657bb72b6450`)
- **Status:** Debug-signed only via pre-existing debug keystore. No production signing key created; no AAB created; **release signing is NOT qualified**.
- *(Historical pre-rebuild Mission 03 APK `5D1E197F...` / `9,129,008` B was also checked prior to `:app:clean`: `apksigner` exit `0`, identical v2 debug certificate.)*

---

## 6. Supply-Chain, License, Advisory & JavaPoet Closure

- **Strict verification intact:** `org.gradle.dependency.verification=strict`, `598` artifacts across `354` components in `gradle/verification-metadata.xml` (`<verify-metadata>true</verify-metadata>`, `<verify-signatures>false</verify-signatures>`), zero lockfile or metadata drift.
- **Integrity vs upstream authenticity (all 598/598 matched locally and upstream; 0 unresolved):**
  - **RUNTIME (`81` components / `136` artifacts — shipped in APK):** `119` upstream SHA-256, `9` cryptographic PGP `VALIDSIG` (RSA-3072/SHA-512), `8` upstream SHA-1 + local SHA-256 (`6` older Google Maven AndroidX artifacts lacking `.sha256`/`.asc`, plus `2` `com.google.guava:listenablefuture:1.0` artifacts whose `.asc` key `BDB5FA4FE719D787FB3D3197F6D4A1D411E9D1AE` was absent from queried keyservers).
  - **TEST (`7` components / `13` artifacts — not in APK):** `7` upstream SHA-256, `4` PGP `VALIDSIG` (`junit:4.13.2` + `kotlin-compose-compiler-plugin-embeddable:2.1.0`), `2` upstream SHA-1 (`hamcrest-core:1.3`).
  - **BUILD_TOOL (`266` components / `449` artifacts — not in APK):** `202` upstream SHA-256, **`8` cryptographic PGP `VALIDSIG` (all 8 previously unresolved Kotlin 1.9.20 artifacts)**, `239` upstream SHA-1 + local SHA-256 (`234` have `.asc` available upstream).
- **Resolution of the 8 Kotlin 1.9.20 artifacts (`BUILD_TOOL` only):** Maven Central omits `.sha1`/`.sha256` sidecars for `kotlin-stdlib`, `kotlin-stdlib-jdk7`, `kotlin-stdlib-jdk8`, and `kotlin-reflect` at `1.9.20`, but hosts authoritative PGP `.asc` signatures. Verified all 8 local cached files via preinstalled GnuPG 2.4.9 (isolated temp keyring): **8/8 `GOODSIG` + `VALIDSIG` (RSA-3072 + SHA-512)** signed by `Kotlin Release <kt-a@jetbrains.com>` (primary `2FBA29D08D2E25EE84C132C30729A0AFF8999A87`, signing subkey `6F538074CCEBF35F28AF9B066A0975F8B1127B83`), cross-verified identical to `kotlin-stdlib:2.1.0.jar.asc`. PGP-verified `kotlin-stdlib-1.9.20.module` also embeds matching SHA-256 (`28a35bcd...`) and SHA-512 (`13d18c47...`) for `kotlin-stdlib-1.9.20.jar`.
- **POM-declared licenses (354 cached POMs):** `81/81` shipped runtime components declare **Apache-2.0** (full distribution-obligation / `NOTICE` review deferred to P14); test-only `7/7` are Apache-2.0 (5), EPL-1.0 (`junit`), BSD-3-Clause (`hamcrest-core`); build-tool-only components include weak-copyleft/reciprocal toolchain libs (`trove4j` LGPL-2.1, `jna` LGPL-2.1/Apache-2.0, `juniversalchardet` MPL-1.1, EE4J/JAXB/Activation EPL-2.0/CDDL+GPLv2+CE) and 5 parent/metadata POMs lacking `<licenses>` tags — none shipped in APK.
- **Public security advisories (`https://api.osv.dev/v1/querybatch`, 2026-12-19):** **0** in shipped runtime components (`81`), **0** in test components (`7`), **16** in build-tool-only components (`kotlin-gradle-plugin:2.1.0` `GHSA-r937-wjx7-w2jp`/`CVE-2026-53914` MODERATE + AGP 8.7.3 transitive `netty-* 4.1.93.Final`, `bcprov/bcpkix 1.77`, `commons-compress 1.21`, `commons-io 2.13.0`, `guava 32.0.1-jre`, `protobuf-java 3.22.3`, `httpclient 4.5.6`, `jose4j 0.9.5`, `jdom2 2.0.6` — none shipped in APK; tracked for upgrade).
- **JavaPoet `1.13.0` override (`build.gradle.kts`):** `com.android.tools.build:gradle:8.7.3` & `databinding-compiler-common:8.7.3` pull `com.squareup:javapoet:1.10.0` (buildscript only). `javapoet-1.10.0.jar` exists in `files-2.1` but is unindexed under `MavenRepo` in Gradle 8.9's offline metadata (`tmp/gradle-help-2.log`, `tmp/gradle-help-debug.log`). `1.13.0` is Apache-2.0, ABI-compatible (`1.x`), Maven Central SHA-1 + local SHA-256 verified, 0 OSV advisories. **Retained** for offline AGP 8.7.3; remove upon authorized AGP upgrade.

---

## 7. Read-Only API 36 Toolchain Assessment

- **Official requirements verified live (`about-agp`, `target-sdk`, 2026-12-19):** Google Play requires `targetSdk >= 36` for new apps and updates starting `2026-08-31`. Official minimum AGP for API 36 is **`8.9.1`** (requires minimum Gradle **`8.11.1`**); AGP `8.10` requires Gradle `8.11.1`; AGP `8.11–8.13` requires Gradle `8.13`; AGP `9.0/9.1/9.2` requires Gradle `9.1.0/9.3.1/9.4.1`.
- **Preinstalled local SDK/JDK/Studio:** JDK `17.0.18`, Android Studio `2025.3.4` (supports AGP `7.1–9.2`), SDK platforms `android-35/36/36.1/37.0`, build-tools `34.0.0–37.0.0`.
- **Cached Gradle distributions:** `8.9`, `9.0.0`, `9.3.1`, `9.4.1` (**missing `8.11.1` and `8.13`**).
- **Cached AGP >= 8.9.1 status:**
  - `8.9.1`: absent.
  - `8.10.1` / `8.12.0`: core JARs & descriptors cached, but **incomplete offline** (missing Gradle `8.11.1`/`8.13`, missing `com.android.application` plugin markers, missing `aapt2:8.10.1/8.12.0` JARs, missing `lint-gradle:31.10.1/31.12.0`).
  - `9.2.1` (paired with cached Gradle `9.4.1`): **incomplete offline** (Mission 03 probe confirmed missing `kotlin-build-tools-impl:2.2.10`; `kotlin-compiler-embeddable:2.2.10` and `lint-gradle:32.2.1` also absent in `files-2.1`).
- **Conclusion:** **No complete API 36-compatible AGP stack is cached offline.** Current API 35 stack was **not** altered and remains internal-only; Google Play publication remains blocked until a separately authorized upgrade (smallest low-churn upgrade target: AGP `8.9.1` + Gradle `8.11.1`, or AGP `8.10.1` + Gradle `8.11.1` reusing cached 8.10.1 core JARs, preserving Kotlin `2.1.0` / Compose `1.7.6` unless Kotlin upgrade is also approved to address `CVE-2026-53914`).

---

## 8. Local Clean Requalification, Physical Device Smoke & Rotation Incident Disposition

- **Clean offline build + tests + lint:**
  - Command: `.\gradlew.bat --offline --no-daemon --console=plain -I D:\Job\calculator\tmp\no-cache-cleanup.init.gradle.kts -Djava.io.tmpdir=D:\Job\calculator\tmp\os-tmp :app:clean :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`
  - Result: **exit `0`**, `BUILD SUCCESSFUL in 56s`, **`60 actionable tasks: 60 executed`** (fresh compilation from clean `app/build`; artifact bit-for-bit repeatability `NOT QUALIFIED`).
  - Follow-up unit test rerun after adding `assertThrows` check (`:app:testDebugUnitTest --rerun-tasks`): **exit `0`**, `30/30` tasks executed.
  - **Tests:** **`23/23 PASS`** (`0` failures, `0` errors, `0` skipped) — `BuildConfigContractTest` (3), `ManifestContractTest` (3), `ResourceAndThemeContractTest` (7), `MergedManifestSecurityContractTest` (10).
  - **Lint:** **`0` errors, `2` warnings** (`OldTargetApi` for `targetSdk 35`, `MissingApplicationIcon`).
- **Physical device smoke (`M04-BLK-01` — `BLOCKED` / `NOT RUN`):**
  - `D:\Development\Android\Sdk\platform-tools\adb.exe devices -l` returned empty (`List of devices attached` — 0 devices) across multiple checks during Mission 04.
  - Consequently, the rebuilt corrected debug APK (`00B3D3A4...`) could not be installed or smoke-launched on the authorized HONOR JSN-L22 phone. Mission 03's pre-correction APK smoke (`5D1E197F...`) is **not** substituted for the corrected artifact.
- **Rotation-setting incident disposition (Section 10):**
  - Exhaustive read-only audit of Git history (`git log -p -S accelerometer_rotation` / `user_rotation`), `docs/`, `D:\Job\calculator\tmp\`, and `%TEMP%\opencode\` confirmed **no pre-modification values were ever captured**.
  - **Disposition:** Original values are **`UNKNOWN`**. No settings were modified, guessed, or restored during Mission 04; orientation remains **`NOT QUALIFIED`**. Any restoration requires explicit Director approval and manual user choice on the phone.

---

## 9. Repository Hygiene, GitHub Actions & Remaining Blockers

- **GitHub Actions (live `gh api` check):** `{"enabled":false,"sha_pinning_required":false}`, workflows `total_count: 0`, runs `total_count: 0`. Zero workflows created; zero Actions runs executed; zero account-wide changes.
- **Zero cost:** \$0 spent; no downloads of build dependencies/tools; no emulators; no secrets/APKs/logs/tmp staged.
- **Unresolved items (stable finding IDs):**

| Finding ID | Item | Status / Root Cause | Smallest Next Action | Cost / Storage | Authorization Required |
|---|---|---|---|---|---|
| `M04-BLK-01` | Physical USB device smoke of rebuilt corrected debug APK (`00B3D3A4...`) | `BLOCKED` / `NOT RUN` — no authorized physical Android phone connected over USB during Mission 04 (`adb devices -l` empty) | Connect authorized HONOR JSN-L22 via USB and run bounded non-destructive install (`adb install -r` without clearing data), launch, background/resume, and logcat crash check (zero system setting edits) | \$0 / 0 B local | Director authorization for bounded USB smoke checkpoint (or explicit waiver if deferred) |
| `M04-BLK-02` | Mission 03 out-of-scope rotation settings (`accelerometer_rotation`, `user_rotation`) | Original values `UNKNOWN` (never recorded); orientation `NOT QUALIFIED` | User/Director confirms preferred auto-rotate state on phone manually (or authorizes explicit target values); do not guess | \$0 / 0 B | Director decision |
| `M04-BLK-03` | Google Play target API 36+ (`AGP >= 8.9.1`) & offline build-tool advisories / Gradle signature verification | `BLOCKED` for Play release only (not blocking internal P02/P03 dev) — no complete API 36 AGP stack cached offline; 16 build-tool-only OSV advisories; `<verify-signatures>false</verify-signatures>` | Separate authorized online toolchain upgrade mission (smallest low-churn path: Gradle `8.11.1` + AGP `8.9.1`/`8.10.1` + Kotlin patch for `CVE-2026-53914` + optional PGP keyring export) | \$0 direct / ~250–400 MB on D: | Explicit Director download authorization |

- **Exact next proposed mission (NOT AUTHORIZED):** **`CAL-SOVEREIGN-ANDROID-FOUNDATION-DEVICE-SMOKE-05`** (bounded physical-device USB smoke verification of rebuilt debug APK `00B3D3A4...` on HONOR JSN-L22 without touching system settings, closing `M04-BLK-01`, followed by independent review and Director ratification of provisional P02 identity/toolchain before authorizing **P03 — Mathematical Kernel and Expression Execution Contracts**).
