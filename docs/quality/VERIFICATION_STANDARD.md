# VERIFICATION AND QUALITY STANDARD

**Document ID:** QUAL-STD-001  
**Mission:** CAL-SOVEREIGN-FOUNDATION-01; Mission 02 verification/repository/device/education requirements consolidated under CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** Normative quality strategy + record of actual P00/P01 verification evidence and limitations. Binding companion: `docs/quality/PHYSICAL_DEVICE_TESTING_POLICY.md`.

---

## 1. Principles

1. **Evidence over appearance.** A clean compile, a screenshot, or an implemented-looking button is not verification of behavior or mathematical correctness.
2. **Independent expectations.** Expected values come from hand derivation, authoritative mathematics, formal specifications, or independent oracles — not from the implementation under test. Avoid circular verification where implementation and oracle share the same flawed algorithm.
3. **Honest statuses.** Use only: `PASS`, `FAIL`, `PARTIAL`, `NOT RUN`, `BLOCKED`, `NOT APPLICABLE`. Never convert `NOT RUN` into `PASS`. `PARTIAL` requires stating exactly which subset passed/failed.
4. **Record commands and results.** Every test claim identifies how it was executed, environment/tool version, input, expected, observed, and limitations. Missing evidence stays missing and is listed.
5. **Reproducibility.** Tests run from clean state with deterministic seeds; randomized tests record seed; flaky tests are quarantined and investigated, not muted.
6. **Fail safe.** Tests include negative/adversarial paths (domain errors, corrupt data, overflow, timeout, injection strings), not just happy paths.
7. **Test levels are not interchangeable.** Unit tests do not replace device tests; device tests do not replace mathematical oracle verification; source audit does not replace runtime testing.

---

## 2. Multi-Layer Test Architecture (Target Android Product)

| Layer | Scope | Tools / approach (to be verified for license at adoption) | Required evidence |
|---|---|---|---|
| Unit tests (pure JVM) | Lexer, parser, AST, exact/rational/decimal engines, formatters, budget logic, persistence serializers | JUnit/Kotest candidates (pending license verification); `./gradlew :math:...:test` | Test report; golden inputs/expected from independent derivation |
| Contract tests | Every engine honors `ENGINE_CONTRACT` states, assumptions, diagnostics, budgets, cancellation | Pure JVM contract test suite applied to all engines | State-transition and result-envelope assertions |
| Mathematical reference tests | Hand-derived vectors per function/operation; special angles, domains, precision edges | Curated golden dataset with sources documented | Expected derivation recorded; versioned dataset |
| Differential testing | Compare outputs against independent development-time oracle (e.g., SymPy/mpmath if license-approved; never shipped in app unless approved) | Scripted dev-time runs; record oracle versions; tolerance policy by function/domain | Diff report with categorized discrepancies and triage |
| Property-based testing | Algebraic/metamorphic invariants (e.g., `a+b=b+a`, `(ab)c=a(bc)`, trig symmetry, parser print-parse round-trip, unit conversion round-trip) | Property test library or custom generators with seeded randomness | Counterexample minimization when failures found |
| Metamorphic testing | Relations across inputs where direct oracle is expensive (e.g., scaling units, `sin(x+2πk)=sin(x)` in RAD, rational scaling) | Custom metamorphic relations per domain | Pass/fail with documented relation assumptions |
| Numerical stability tests | Ill-conditioned polynomials, cancellation, convergence boundaries, singular matrices, limits, improper integrals | Curated numeric stress corpus + residual/error tolerance assertions | Stability report with tolerances |
| Domain validation tests | Real vs complex modes, branch cuts, division by zero, `tan(90°)`, `log(0)`, `asin(2)`, incompatible units, extraneous roots | Structured test matrix from correctness standard §3 | Every domain rule mapped to test |
| Precision tests | Exactness labels, significant figures, rounding modes, very large/small values, subnormals, `-0`, chained full-precision state | Exact decimal/rational oracle comparisons; no display round-trip | Evidence that formatted display never feeds numeric state |
| Resource exhaustion / budget tests | Deep nesting, giant token counts, high precision, max iterations, wall-clock timeouts, cancellation mid-computation, concurrency | Unit + instrumentation; time/memory bounds; assert `RESOURCE_LIMIT`/`CANCELLED`, no crash/UI freeze/corruption | Timing/memory logs on representative **physical** hardware (no emulators) |
| Security tests | Parser fuzzing (dictionary, grammar-aware, random bytes/Unicode), persistence/import malformed data, DOM/UI injection strings, permission/manifest checks, exported-component check, no-eval static scan | Fuzz harness + static grep/build inspection + manifest merger report | Reproducible commands and reports (P12 gate) |
| Fuzz testing | Expression parser, formatter, notebook import, state machines | Continuous fuzz corpus; seeded runs with time limit; crash/hang triage | Corpus growth + clean runs with recorded duration |
| UI tests | Compose semantics: keypad input, chaining, unary-after-operator, history recall, theme, dialogs, error states, clipboard feedback | Compose testing APIs (license verification at P02/P04); **physical device over USB/ADB** | Test recordings/screenshots where relevant + assertions; device identity/API recorded; emulator tests are not accepted |
| Accessibility tests | TalkBack announcements, semantics tree, minimum touch targets, contrast (WCAG AA target), font scale 200%, RTL/Arabic, keyboard navigation, switch access | Android Accessibility Scanner/Espresso accessibility checks/TalkBack manual scripts | Manual/automated results per screen and physical device; unresolved issues tracked |
| Device / compatibility tests | API-level matrix, portrait/landscape, tablets/foldables, small screens, low-memory behavior, process death | **Physical Android devices only via USB/ADB** per `PHYSICAL_DEVICE_TESTING_POLICY.md`; exact matrix depends on approved devices and minSdk chosen at P02; no emulator creation/execution or system-image downloads | Device test log with actual device identity, OS/build, hardware, commands, pass/fail, and untested device classes; never claim universal compatibility |
| Performance benchmarks | Cold start, keypad latency, parsing/evaluation latency, graph frame rate, memory footprint, large-history load | Macrobenchmark/microbenchmark candidates (licensing pending); release build on physical devices | Baseline numbers vs budgets on named devices; regressions tracked |
| Regression tests | Every fixed defect (e.g., all P00 audit cases) becomes an automated regression test | Persistent test suite | Traceability from finding ID → test ID |
| Tutor/educational verification | Rule-linked derivation fidelity, profile/level invariance, essential-condition preservation, hints/student-check correctness, practice answer keys, bilingual RTL | Pure JVM trace/explanation/practice tests (once P06/P10 implemented) + physical-device Compose/accessibility tests | Actual step-to-rule comparison, profile/level matrix, negative/unsupported cases, independent answer-key evidence, EN/AR parity; no LLM/fake explanation accepted |
| Release artifact verification | Signed AAB/APK inspection, manifest/permissions, checksums, reproducibility assessment, install/launch smoke on clean device, R8 mapping retention | Build tools + apksigner/apkanalyzer/bundletool if pre-installed or approved free tooling (verify availability/license) | Release checklist signed off by independent reviewer |

No specific library is approved by appearing in this table; dependency approvals follow `docs/dependencies/DEPENDENCY_AND_LICENSE_REGISTER.md`.

---

## 3. Verification of Mathematical Results (Anti-Self-Deception Rules)

1. **Do not compute expected values with the code under test.** Expected values are hand-derived, sourced from a specification/standard (e.g., verified DLMF formulas), or produced by an independent oracle.
2. **Oracle independence:** if differential oracle shares language/library/conventions with implementation, document it; cross-check key cases with a second method or hand derivation.
3. **Tolerances are explicit per function and magnitude**, derived from precision/algorithm error expectations, not chosen to make tests pass.
4. **Verification status in UI:** only shown when backed by implemented, tested verification (e.g., exact recomputation, residual below documented bound); never use a static badge for "verified".
5. **Numeric residual checks are necessary, not sufficient:** they can miss extraneous/omitted solutions; solver tests explicitly assert completeness states (`NO_SOLUTION` only when proven, else `INCONCLUSIVE`).
6. **Every confirmed defect becomes a regression test** with the finding ID in its name/comment.

---

## 4. Evidence Standards for Feature Status and Release

Feature statuses (`VERIFIED`, `SOURCE_IMPLEMENTED`, `PARTIAL`, `BROKEN`, `PLACEHOLDER`, `UNSUPPORTED`, `PLANNED`, `NOT_TESTED`, `BLOCKED`) are defined in `docs/features/FEATURE_REGISTRY.md`. Rules:

- `VERIFIED` requires reproducible runtime evidence for the stated scope, including negative/boundary cases appropriate to the feature, on the relevant runtime (browser for web; JVM/Android for native), plus stated limitations. It never means "mathematically complete for all inputs".
- `SOURCE_IMPLEMENTED` means code exists and was inspected, but runtime evidence is absent/insufficient.
- `BROKEN` means observed behavior contradicts intended/claimed behavior or produces wrong results in the scoped happy path.
- A test pass on a mock/stub environment is labeled as such and never promoted to full runtime/browser/device verification.
- Release qualification additionally requires the gates in `docs/release/RELEASE_GATES.md` and independent review by Architecture Authority/Director.

---

## 5. Actual Evidence Log — Mission CAL-SOVEREIGN-FOUNDATION-01 (2026-12-19)

Environment: Windows workspace `D:\Job\calculator`; PowerShell; Git 2.54.0.windows.1; Node v24.15.0; Python 3.15.2; JDK 17.0.18. No dependencies installed. No project files modified. Test harness written outside workspace at `C:\Users\FskaLony\AppData\Local\Temp\opencode\calc_audit\harness.js`.

| # | Check | Command / Method | Result | Evidence / Limitations |
|---|---|---|---|---|
| V-01 | Workspace inventory | `Get-ChildItem -Force`; recursive file count; alternate data streams | `PASS` — exactly 4 files, 0 subdirectories, no hidden files, no extra streams | Sizes/hashes recorded in audit §2 |
| V-02 | Baseline SHA-256 | `Get-FileHash -Algorithm SHA256` | `PASS` — four hashes captured | See audit §2 and continuity §D |
| V-03 | Git state | `git rev-parse --is-inside-work-tree`, `git status`, `git rev-parse HEAD`, `git remote -v`, `git branch -avv` | `PASS` — confirmed NOT a Git repository and not inside one (all commands fatal: not a git repository) | No commits/branches/remotes exist |
| V-04 | Toolchain inventory | `Get-Command` for 17 tools; `--version`/`-version`; env vars; SDK directory checks | `PASS` — versions recorded; `gradle`, `kotlinc`, `adb` (PATH) not found; SDK exists with adb/sdkmanager/platforms/build-tools; emulator.exe absent | No installations/upgrades; PATH untouched |
| V-05 | JavaScript syntax | `node --check app.js` | `PASS` — exit 0 | Syntax only; not behavior |
| V-06 | Python syntax | `python -c "import ast; ast.parse(open(...).read())"` | `PASS` — parsed OK | No file writes (`__pycache__` avoided) |
| V-07 | Dynamic-execution static scan | Pattern scan across `.js/.html/.py` for `eval(`, `new Function(`, string timers, `document.write(`, `exec(`, `child_process`, `subprocess`, `os.system` | `PASS` — `NO_DYNAMIC_EXEC_PATTERNS` | Regex scan + full manual read; absence in inspected files only |
| V-08 | Credential-pattern scan | Regex scan for `api_key`, `secret`, `password`, `token`, private key markers, `ghp_`, `sk-`, `AKIA`, URL-embedded `@` | `PARTIAL` — two matches were the Google Fonts URLs (`wght@300...` font-axis syntax), not credentials; manual full read found no secrets | Regex false positive due to `@`; no secret material found; not a forensic guarantee |
| V-09 | Node VM behavioral harness | `node harness.js` (stub DOM/localStorage/timeouts; executes inspected `app.js` unmodified in `vm`) | `PASS (execution) with FAIL findings in product logic` — 34 test groups T1–T34 executed, exit 0 | Validates JS logic semantics; **not a browser/DOM/CSS test**. Full outputs retained in temp `results.json`; key results repeated in audit §5 |
| V-10 | Python script behavior | Piped inputs to `python Untitled-1.py`: `2 3 +`; `1 0 /`; `2 3 ^`; `7 2 *`; `abc 3 +` | `PASS` for expected outputs on valid inputs/div-zero/invalid op; `FAIL` (uncaught ValueError exit 1) on non-numeric input | Actual observed: `5.0`, `Error: Division by zero`, `Invalid operation`, `14.0`, traceback |
| V-11 | Browser/UI/DOM/CSS runtime tests | Not performed | `NOT RUN` | No browser automation tool installed/approved; installing tools prohibited in P00. CSS media queries/reduced-motion/dialog/clipboard/fonts/layout unverified at runtime |
| V-12 | Android build or tests | Not performed | `NOT RUN` | No Android project/build exists; P00 prohibits implementation |
| V-13 | Security testing (pen test/fuzz/TalkBack/device) | Not performed | `NOT RUN` | Out of P00 scope; no product exists to test; legacy web fuzzing not performed |
| V-14 | Source preservation re-check | Recompute SHA-256 + sizes after docs/report creation; check original 4 files exist | `PASS` (recorded in audit §7 and report) | Equal to baseline hashes; original contents unchanged |
| V-15 | Documentation existence/content check | Script/check of 15 required paths, sizes, headings, continuity final section | `PASS` (recorded in report) | No pre-existing docs overwritten (none existed at baseline) |
| V-16 | Dependency/infrastructure compliance | Inventory before/after; no package manager install commands; no cloud CLI calls; no git init/commit/push | `PASS` — no dependencies installed, no cloud resource created, no commit/push, no money spent | Only `docs/` files created in workspace plus temp harness outside workspace |

### 5.1 Key behavioral harness outcomes (actual observations)

| Test | Scenario | Expected (independent) | Observed | Verdict |
|---|---|---|---|---|
| T1 | `2 + 3 =` | `5` | `5` | PASS |
| T2 | `1000 × 1000 + 1 =` | `1000001` | `2` | FAIL |
| T2b | `1000 × 1000 =` | `1000000` | `1,000,000` | PASS (formatting) but source of C-01 |
| T3 | `2 ÷ 3 =` then `× 3 =` | `2` | `2.0000000001` | FAIL |
| T4 | `2 + 5 sin =` | `2.0871557427…` (DEG) | `0.0871557427` (`=` ignored) | FAIL |
| T5 | `2 + π =` | `5.1415926536` | `3.141592653589793` (`=` ignored) | FAIL |
| T5b | `2 + π + 3 =` | `8.1415926536` | `6.1415926536` (left operand 2 lost) | FAIL |
| T6 | DEG `cos 90°`, `tan 90°` | `0`, undefined | `6.123234e-17`, `1.633124e+16` | FAIL |
| T7 | `0.1 + 0.2 =` | `0.3` | `0.3` (display rounded; double internal) | PASS display (precision policy caveat) |
| T8 | `1 ÷ 0 =` | structured error | `Error` + generic "Calculation error" toast | PARTIAL (no crash, poor diagnostic) |
| T9 | `5.5!`; `171!`; `170!` | invalid; invalid; finite huge exact-ish | `Error` with history entry `"5.5!" = Error`; `Error` history; `7.257416e+306` | PARTIAL/FAIL (invalid factorials recorded as history `Error`) |
| T10 | Keyboard `^`, `(`, `)`, `5` | power, parentheses, digit | `Unknown action` warnings; digit `5` leaves current input `0` | FAIL |
| T11/T12 | `50 %`; `200 + 10 % =` | `0.5`; (standard `220` or documented behavior) | `0.5`; `0.1` (`=` ignored, pending op lost) | PARTIAL (standalone) / FAIL (compound) |
| T13 | `formatNumber` probes | — | `-0` → `-0`; `1/3` → `0.3333333333`; `1234.567890123456` → `1,234.5678901235` | Finding M-06 |
| T14 | Persist memory 42, reload, indicator | indicator visible | memory `42` loaded but indicator stays hidden until next memory action | FAIL |
| T15 | History with malicious `result` | escaped text only | raw `<img src=x onerror=alert(1)>` injected into `innerHTML` and `aria-label` | FAIL (security) |
| T16 | Corrupt stored `history: "not-an-array"`, `memory: "100"` | safe validation error | load succeeds with wrong types; `addToHistory` throws `TypeError: State.history.unshift is not a function` | FAIL |
| T17 | `1 ÷ 0 =` then `+` | operator rejected until valid input | state becomes `Error + ` | FAIL |
| T19 | Enter 200 digits | bounded or handled | accepted 200-digit string; no limit | Finding M-07 |
| T20 | `2 + 3 = =` | (if repeat-equals claimed; not claimed) | stays `5` | NOT APPLICABLE (not advertised) |
| T22 | `5 − 8 =` then `× 2 =` | `-6` | `-3`, then `-6` | PASS (no grouping in small negative) |
| T24 | DEG `sin 180°` | `0` | `1.224647e-16` | FAIL |
| T25 | `1/x` on 0 | structured domain error | `Error`, history empty | PARTIAL |
| T26 | `log(-1)`, `ln(0)`, `sqrt(-1)` | domain error | `Error` display each | PARTIAL (generic error, timer-cleared) |
| T27 | History recall `1,000,000` then `+ 1 =` | `1000001` | `2` | FAIL |
| T28 | `2 pow 3 =` | `8` | `8` | PASS |
| T29 | `2 + 3 + 4 =` | `9`; intermediate display should reflect running result | result `9`, intermediate expression display `3 + ` (wrong left operand display) | PARTIAL |
| T30 | `1000 × 1000` then `+` | expression `1,000,000 + ` | expression `1,000 + `, previousInput `1,000,000` | FAIL |
| T31 | `10^x`, `1/x`, `x²`, `x³`, `√` | `100`, `0.25`, `144`, `8`, `3` | same | PASS |
| T32 | Add 120 history entries | cap 100 | length 100, newest `x119`, oldest `x20` | PASS |
| T33 | `9999 + 1 =` then `+ 1 =` | `10001` | `11` | FAIL |
| T34 | Keyboard `2`, `*`, `3`, `=`, `s`, `p`, `.` | digits enter, etc. | `2`, `3`, `.` inert; `*` sets multiply; `p` loads π; `s` inert on 0 with pending multiply | FAIL |

**Harness location note:** the harness and `results.json` are in the OS temp directory and are not project deliverables or versioned artifacts. Commands/inputs are fully documented above and in audit §5 so they can be recreated; temporary files may be purged by the OS.

### 5.2 Mission CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01) Actual Verification Log (2026-12-19)

Environment: Windows workspace `D:\Job\calculator`; PowerShell; Git 2.54.0.windows.1; GitHub CLI 2.104.0; preinstalled JDK 17.0.18/Node/Python not modified. No dependency/tool installed; no Android build/test exists.

| # | Check | Command / Method | Result | Evidence / Limitations |
|---|---|---|---|---|
| W-01 | Pre-write baseline integrity | SHA-256/size plus LF/CRLF counts on four original files | `PASS` — sizes/hashes match P00 exactly; all LF-only (973/234/1,566/18 LF, 0 CRLF) | Re-verified against §5/audit |
| W-02 | Local Git state before init | `git rev-parse --is-inside-work-tree` and parent check | `PASS` — not a repository and not inside one; safe to initialize | No prior history overwritten |
| W-03 | Initial baseline commit | `git init -b main`; project-local config; select baseline files + P00 docs + `.gitignore`/`.gitattributes`; staged list and secret-pattern scan; `git commit` | `PASS` — commit `0ab56143cccc8a0ae09fcb85587c49229f2dbe36`; 21 files; staged secret scan no high-confidence pattern hits | Commit contains legacy files, 15 P00 docs, `.gitignore`, `.gitattributes`; no workflows/dependencies/caches/keys |
| W-04 | Committed blob preservation | `git cat-file blob HEAD:<file>` SHA-256/length/line-ending comparison vs disk | `PASS` — all four blob SHA-256 hashes equal disk/P00 hashes; byte sizes equal; 0 CRLF | Byte-level comparison of committed blob streams |
| W-05 | P01 documentation/staged-content/GitHub/Actions/disk checks | Required final verification commands after staging governance/report and publishing | Recorded in `docs/reports/CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02-REPORT.md` and continuity §L/§Q | Final report contains actual outputs; no unverified result substituted |

---

## 5.3 Mission CAL-SOVEREIGN-ANDROID-FOUNDATION-03 (P02) Actual Verification Log (2026-12-19)

Environment: Windows workspace `D:\Job\calculator`; PowerShell; Git 2.54.0.windows.1; GitHub CLI 2.104.0; JDK 17.0.18 (Temurin); Gradle 8.9 (pinned wrapper, offline); Android SDK `D:\Development\Android\Sdk` (platforms 35–37, build-tools 34–37); physical device HONOR JSN-L22 (API 29, arm64-v8a, patch 2020-08-01) serial `<USB_SERIAL_REDACTED>`; pre-existing `~/.android/debug.keystore` (2618 B, SHA-256 `07F0DB84AB205949E8E4F83F6654B0C2DFB494774A2F44758ED12F93BD0AF5B5`). No downloads; no emulator; no paid services; offline-only builds.

| # | Check | Command / Method | Result | Evidence / Limitations |
|---|---|---|---|---|
| P02-01 | Pre-build storage gate | `Get-PSDrive C:,D:`; `GRADLE_USER_HOME`/`ANDROID_HOME`/SDK inventory; temp inspection; write estimates | `PASS` — C: 13.0 GiB free, D: 90.4 GiB free; all planned writes bounded on D:; existing caches reused | Baseline recorded in report §2.1 |
| P02-02 | Toolchain compatibility | Official AGP 8.7.3 / Gradle 8.9 / Kotlin 2.1.0 / Compose 1.7.6 compatibility matrix consulted (AGP 8.7 release notes, AGP/Studio table, built-in Kotlin migration guide); bounded offline probe of preferred AGP 9.2.1 stack failed (missing `kotlin-build-tools-impl:2.2.10`) | `PASS` — selected cached stack: Gradle 8.9, AGP 8.7.3, Kotlin 2.1.0, Compose BOM 2024.12.01, activity-compose 1.9.3, compileSdk 35, targetSdk 35, minSdk 24 | AGP 8.7 max API 35; Play API 36+ requirement recorded as future upgrade debt |
| P02-03 | Application identity ADR | ADR-0018 recorded provisional `com.superpowercalculator.app` before any source created | `PASS` — recorded in `ARCHITECTURE_DECISIONS.md` | Provisional; Director ratification required |
| P02-04 | Gradle wrapper generation | `gradlew wrapper --gradle-version 8.9 --distribution-type bin --gradle-distribution-sha256-sum d725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab` (offline, cached Gradle 8.9) | `PASS` — wrapper JAR SHA-256 `498495120A03B9A6AB5D155F5DE3C8F0D986A449153702FB80FC80E134484F17` matches official | No download; used extracted 8.9 distribution |
| P02-05 | Offline build (assembleDebug) | `gradlew.bat --offline --no-daemon -Djava.io.tmpdir=D:\Job\calculator\tmp\os-tmp :app:assembleDebug` | `PASS` — BUILD SUCCESSFUL; APK `app/build/outputs/apk/debug/app-debug.apk` 9,129,008 bytes | SDK XML version warning (platform 36+ XML v4 vs tools v3) non-blocking |
| P02-06 | Offline unit tests | `gradlew.bat --offline --no-daemon -Djava.io.tmpdir=D:\Job\calculator\tmp\os-tmp :app:testDebugUnitTest` | `PASS` — 13 tests, 0 failures, 0 errors, 0 skipped | BuildConfigContractTest(3), ManifestContractTest(3), ResourceAndThemeContractTest(7) |
| P02-07 | Lint | `gradlew.bat --offline --no-daemon -Djava.io.tmpdir=D:\Job\calculator\tmp\os-tmp :app:lintDebug` | `PASS` — 0 errors, 2 warnings: `OldTargetApi` (targetSdk 35), `MissingApplicationIcon` | Both documented as technical debt |
| P02-08 | Dependency verification metadata | `gradlew.bat --offline --no-daemon --write-verification-metadata sha256 --write-locks` | `PASS` — `gradle/verification-metadata.xml` (598 entries, 354 components); `app/gradle.lockfile`, `settings-gradle.lockfile` | Strict mode enabled in `gradle.properties` |
| P02-09 | Supply-chain verification | Python script vs `verification-metadata.xml` + local cache + Google Maven / Maven Central / Plugin Portal checksum endpoints | `PARTIAL` — 590/598 PASS; 8 transitive Kotlin 1.9.20 artifacts lack official checksum endpoints (404) | Per-artifact evidence absent from committed report; upstream provenance remains PARTIAL |
| P02-10 | Manifest security audit | `aapt2 dump badging` + merged manifest inspection + logcat | `PARTIAL` — source manifest inspected; dependency-contributed components, permissions and effective debuggable require actual merged/packaged manifest audit; backup exclusions corrected in source, retest NOT RUN | Debug signing via pre-existing keystore only |
| P02-11 | Physical device smoke | `adb install -r` → `am start` → `dumpsys activity` + logcat | `PARTIAL` (executor-reported on pre-correction APK `5D1E197F...`; raw ADB/logcat transcripts unrecovered) — Install/launch/resume reported; orientation `NOT QUALIFIED` (system rotation settings modified outside scope, original values `UNKNOWN`) | Single API 29 device; TalkBack/accessibility/font-scale/RTL/tablet NOT RUN; corrected Mission 04 APK smoke pending USB device connection |
| P02-12 | Legacy file preservation | `Get-FileHash -Algorithm SHA256` on four root files post-build | `PASS` — all four hashes identical to P00 baseline | Byte-for-byte preserved |

**Historical Mission 03 limitations recorded (reconciled in Mission 04 below):**
- TargetSdk 35 (AGP 8.7 max) — Play requires API 36+ for new apps from 2026-08-31 (technical debt, separate upgrade mission required).
- Missing launcher icon — lint `MissingApplicationIcon` warning (technical debt).
- Single physical device (API 29, arm64-v8a, security patch 2020-08-01) — TalkBack, RTL, font-scale, tablet, foldable, higher API levels NOT RUN.
- No calculator/product features implemented — foundation only.

---

## 5.4 Mission CAL-SOVEREIGN-ANDROID-FOUNDATION-CLOSURE-04 (P02 Closure) Actual Verification Log (2026-12-19)

Environment: Windows workspace `D:\Job\calculator`; PowerShell; Git 2.54.0.windows.1; GitHub CLI 2.104.0; GnuPG 2.4.9 (Git preinstalled, isolated temp keyring); Temurin JDK 17.0.18; Gradle 8.9 (pinned wrapper, offline, invocation-scoped `-I tmp/no-cache-cleanup.init.gradle.kts` `Cleanup.DISABLED`); Android SDK `D:\Development\Android\Sdk` (`build-tools/34.0.0` `aapt2` & `apksigner`). No downloads of build dependencies/tools; no emulator; no paid services; no device setting changes.

| # | Check | Command / Method | Result | Evidence / Limitations |
|---|---|---|---|---|
| M04-01 | Guarded Git synchronization & legacy preservation | `git fetch origin`; ancestry check; `git merge --ff-only origin/main`; `Get-FileHash -Algorithm SHA256` | `PASS` — fast-forwarded `49da2897...` -> `7d5a1893da32330409de9c778481f62f13698204` (tree `da801bf85fcc43e5c10c1a201578f6ad97a8329b`); all 4 legacy SHA-256 unchanged | Clean working tree pre/post sync |
| M04-02 | Storage baseline & shared-cache forensics | `Get-CimInstance Win32_LogicalDisk`; read-only audit of `D:\Development\Caches\Gradle\daemon\{9.4.1,8.9}` & `gc.properties`; `javap` on Gradle 8.9 `DefaultCacheCleanupExecutor` | `PASS` — C: `13,434,269,696` -> `13,408,747,520` B; D: `96,468,688,896` -> `96,462,901,248` B; shared cache `+113,302` B (0 deletions); Mission 03 shrinkage proven caused by Gradle LRU cleanup in `daemon-25660.out.log` (2,583 deletions) & `daemon-16264.out.log` (22,251 deletions) | Residual risk remains if future invocations omit `-I` or external tools access shared cache |
| M04-03 | Fresh clean offline build, tests, lint | `.\gradlew.bat --offline --no-daemon --console=plain -I D:\Job\calculator\tmp\no-cache-cleanup.init.gradle.kts -Djava.io.tmpdir=D:\Job\calculator\tmp\os-tmp :app:clean :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` | `PASS` — exit `0`, `60/60` tasks executed; `23/23` JVM tests passed (0 failed, 0 skipped); lint `0` errors / `2` warnings (`OldTargetApi`, `MissingApplicationIcon`); rebuilt APK `8,709,870` B, SHA-256 `00B3D3A41F8CAD877B36D2B74C08B2F7A8991B3588B322F41617BFABE0F5E7DA` | Clean project compilation; bit-for-bit artifact repeatability `NOT QUALIFIED` |
| M04-04 | Backup security compilation & contract verification | `ResourceAndThemeContractTest` (7/7) + `aapt2 dump xmltree app-debug.apk --file res/xml/{backup_rules,data_extraction_rules}.xml` | `PASS` — all 9 domains (`root`, `file`, `database`, `sharedpref`, `external`, `device_root`, `device_file`, `device_database`, `device_sharedpref`) with `path="."` and 0 `<include>` verified in source XML, tests, and compiled binary APK | Runtime OS/OEM backup enforcement on Android versions `NOT RUN` |
| M04-05 | Effective merged debug/release & packaged APK manifest audit | `MergedManifestSecurityContractTest` (10/10 incl. 8 negative fixtures + `assertThrows`), `manifest-merger-{debug,release}-report.txt`, `aapt2 dump {permissions,badging,xmltree}` | `PASS` — 0 `INTERNET`/dangerous permissions; narrow allowlist verified on merged debug (`debuggable="true"`), merged release (`debuggable` absent), and packaged APK; `ManifestContractTest` source layer retained (3/3) | Negative fixture tests confirm violations genuinely fail |
| M04-06 | Explicit APK signing verification | `D:\Development\Android\Sdk\build-tools\34.0.0\apksigner.bat verify --verbose --print-certs app/build/outputs/apk/debug/app-debug.apk` | `PASS` — exit `0` (`Verifies`), APK Signature Scheme v2 (`v1/v3/v3.1/v4: false`), 1 signer (`C=US, O=Android, CN=Android Debug`, RSA-2048, cert SHA-256 `a02c43eae8734044d3f85d4bc094da5b074fad989e1b354414fa11462b0e2be4`) | Debug signing only; release signing & AAB `NOT RUN` |
| M04-07 | Supply-chain provenance, PGP, POM licenses, OSV advisories, JavaPoet | `python tmp/m04_supply_chain_audit.py` + `gpg --verify` (isolated temp keyring) + OSV.dev `querybatch` | `PARTIAL` — `598/598` match local SHA-256 & upstream check (`328` SHA-256, `21` PGP `VALIDSIG` incl. all 8 Kotlin 1.9.20, `249` SHA-1); `81/81` runtime POMs Apache-2.0, `0` runtime/test OSV advisories, `16` build-tool-only OSV advisories; JavaPoet 1.13.0 root-caused & retained | Gradle native `<verify-signatures>` remains `false` offline; 249 SHA-1 entries have weaker assurance than SHA-256/PGP; full Apache-2.0 distribution NOTICE review due at P14 |
| M04-08 | Read-only API 36 cached toolchain inventory | Official `about-agp` + `target-sdk` docs + read-only `modules-2` & `wrapper/dists` scan | `PASS` — API 36 minimum AGP is `8.9.1` (Gradle `8.11.1+`); no complete API 36 stack is cached offline (`gradle-8.11.1`/`8.13` absent; AGP `8.10.1`/`8.12.0`/`9.2.1` incomplete) | API 35 remains internal-only; Play blocked until authorized upgrade |
| M04-09 | Physical device smoke of rebuilt corrected APK (`00B3D3A4...`) & rotation incident disposition | `adb devices -l`; Git/tmp/temp forensic search for `accelerometer_rotation` / `user_rotation` | `BLOCKED` / `NOT RUN` (smoke) — `adb devices -l` empty (no authorized USB phone connected during Mission 04); original Mission 03 rotation settings confirmed `UNKNOWN` (never captured); 0 device settings touched | Blocks full P02 runtime closure until corrected APK smoke runs on physical USB device |
| M04-10 | Repository GitHub Actions governance | `gh api repos/.../actions/{permissions,workflows,runs}` | `PASS` — `{"enabled":false,"sha_pinning_required":false}`, `0` workflows, `0` runs | Re-verified before and after publication |

---

## 5.5 Mission CAL-SOVEREIGN-MATHEMATICAL-KERNEL-06 (P03) Verification Log (2026-12-19)

Environment: Windows 11, Temurin JDK 17.0.18, pinned Gradle 8.9 wrapper, Kotlin 2.1.0, JUnit 4.13.2, CPython 3.15.2 (oracle generation). Every Gradle run used `--offline --no-daemon --no-build-cache --no-configuration-cache --dependency-verification=strict -Pkotlin.incremental=false`. Full detail and limits: `docs/reports/CAL-SOVEREIGN-MATHEMATICAL-KERNEL-06-REPORT.md`.

| # | Check | Result |
|---|---|---|
| M06-01 | `--rerun-tasks` of the three `:math:*` test tasks and both app unit-test variants, 18:18:40Z–18:19:14Z | `PASS` — exit 0; 696 math cases (contracts 62, parser 101, engine 533), 23 app cases per variant; 0 failed, 0 skipped |
| M06-02 | 21 mission category floors (465 distinct cases) | `PASS` — every floor met |
| M06-03 | Ten single-fault sensitivity runs on mission-owned source | 9 detected on first run; the power-size prediction fault was not, a test was added and it then failed against that fault. Sources restored and hash-checked |
| M06-04 | Host-JVM latency and allocation baseline | Recorded in the report; no thresholds; says nothing about Android |
| M06-05 | `:app:lintDebug` under the same flags, 18:11:31Z–18:11:57Z | `PASS` — exit 0; 0 errors, 2 warnings (`OldTargetApi`, `MissingApplicationIcon`), as in Mission 04 |
| M06-06 | Android device, emulator, APK | `NOT RUN` — outside this mission; no new APK |

## 5.6 Closure CAL-SOVEREIGN-MATHEMATICAL-KERNEL-CLOSURE-06A Verification Log (2026-12-19)

Same environment and flags as 5.5. Detail and limits: `docs/reports/CAL-SOVEREIGN-MATHEMATICAL-KERNEL-CLOSURE-06A-REPORT.md`.

| # | Check | Result |
|---|---|---|
| 06A-01 | Focused regressions against the unfixed code, 20:20:22Z–20:21:21Z | `FAIL` as intended — 36 failures (contracts 5, parser 3, engine 28) |
| 06A-02 | Full qualification, 20:25:56Z–20:26:58Z | `FAIL` — 1 of 566 engine cases: a new test assumed a stage that cannot run out first; test corrected |
| 06A-03 | Full qualification with `--rerun-tasks`, 20:27:25Z–20:28:27Z | `PASS` — exit 0; 737 math cases (contracts 67, parser 104, engine 566), 23 app cases per variant; 0 failed, 0 skipped; all 21 category floors met |
| 06A-04 | Lint, APK, Android device | `NOT RUN` — no app input changed; lint evidence of M06-05 retained |

---

### 5.7 Closure 06A-FINAL Verification Log (2026-12-19, engine `P03-EXACT-3`)

Source and tests: `c6530efcf349b60181be6a721668909f8f4e2390`, tree `1e0f58ca0db2ef800f387ec950755c6563b65b0c`. All Gradle runs used the guarded offline command (no build or configuration cache, no Kotlin incremental reuse, strict dependency verification, cleanup disabled); each printed the three markers, including no KAPT/KSP task in the graph.

| Run (UTC) | Tasks | Result |
|---|---|---|
| 22:23:18–22:23:56 | parser and engine tests, new regressions against unfixed code | exit 1: 8 of the new tests failed (engine 7, parser 1), each on the missing behaviour |
| 22:25:43–22:26:18 | three math modules | exit 1: 1 failure, the workspace stage sweep (envelopes hid later stages) |
| 22:26:38–22:27:15 | three math modules | exit 1: the same sweep still missed the trace stage |
| 22:27:25–22:27:55 | three math modules | exit 0 |
| 22:28:29–22:29:05 | three math modules, `--rerun-tasks` | **exit 0: 746 cases, 0 failed, 0 errors, 0 skipped** (contracts 67, parser 105, engine 574) |

The last run includes the 120 differential cases (verification `REQUIRED`) and 25,000 seeded inputs (20,000 arbitrary, 5,000 grammar-shaped, seed `0x5EED`); no compiler warnings were printed. `NOT RUN`: `:app` tasks (no app or build input changed; the 06A result of 23 per variant is retained, not repeated), lint, APK, device, coverage-guided fuzzing, CI.

### 5.8 Pre-P04 integrated audit (2026-12-19 UTC)

Source and tests `fa3a1d6f969f41fe5a0c21596d19b7f4d63d5730` / tree `9d5cb771080b6c1c0bd9d58ab7ed93aa783f425f`. Fresh guarded full run 23:04:41Z–23:05:26Z, exit 0, 63 tasks executed. Math passed 757 cases (68 contracts, 112 parser, 577 engine). The two app JVM variants passed 24 each. All five suites had zero failures, errors and skips. The full run executed the 120 Python oracle rows and two seeded robustness tests with 25,000 inputs. Targeted RED runs showed nine intended failures across parser, contracts, engine and app manifest tests. The audit also redacted a device serial from the Mission 03 evidence environment line. The historical result and Git objects are retained.

Mission 05 remains the physical USB smoke evidence for the P02 foundation. Lint was not rerun on the test-only app changes. P03 Android runtime, coverage-guided fuzzing, full device/accessibility coverage and release build remain `NOT RUN`. [Commands, XML identities and scope](../reports/CAL-SOVEREIGN-PRE-P04-FINAL-AUDIT-REPORT.md).

### 5.9 Mission CAL-P04-NEON-IMPLEMENTATION-07B (P04 First Slice, 2026-12-20)

Source and tests: `092d56e25ba26b04d04cc4e98cd110e899802044` / tree `8c6c0fa26252af7d1a55247e8e45fb657b61eebf`. Fresh final guarded `--rerun-tasks` run executed `179/179` actionable tasks with exit `0` and all three security/cleanup markers observed (`--offline --no-daemon --no-build-cache --no-configuration-cache --dependency-verification=strict -Pkotlin.incremental=false`, tracked cleanup guard, Mission 06 observer).

- **Host-JVM test suites (865 executed runner cases, 0 failed / 0 errors / 0 skipped):** `:math:contracts:test` (68), `:math:parser:test` (112), `:math:engine-exact:test` (577; 120 Python oracle vectors and 25,000 seeded inputs kept separate), `:core:designsystem:testDebugUnitTest` (4), `:core:designsystem:testReleaseUnitTest` (4), `:app:testDebugUnitTest` (50), `:app:testReleaseUnitTest` (50).
- **Lint:** `:app:lintDebug` and `:app:lintRelease` both passed with **0 errors** and only the **2** historical P02 warnings (`OldTargetApi`, `MissingApplicationIcon`).
- **Authorized internal debug QA APK:** `app/build/outputs/apk/debug/app-debug.apk` (`9,111,682` B, SHA-256 `4FFD91AA196BF4F812B0AFDC0FE8EAF0A4D28C59562EB14D32CD5E5FB564CCE5`), `apksigner verify --verbose --print-certs` exit `0` (Scheme v2, `CN=Android Debug` RSA-2048), `aapt2 dump xmltree` verified unchanged permissions/components and all 9 compiled backup exclusion domains.
- **`NOT RUN` in 07B:** physical-device installation/ADB, rendered visual/contrast inspection, Compose UI tests, TalkBack/Switch Access, fluent Arabic review, latency/memory benchmarks, API 24 runtime, orientation, release signing/AAB, and fresh full OSV scan. Full commands, XML digests, and proposed physical-device protocol live in [07B report](../reports/CAL-P04-NEON-IMPLEMENTATION-07B-REPORT.md).

### 5.10 P04 focused closure (CAL-P04-NEON-IMPLEMENTATION-07B-FINAL, 2026-12-20)

One guarded full run after source freeze passed 879 host-JVM cases, including the 865 prior case floor, with zero failures, errors or skips. Both app lint variants reported zero errors and the same two historical warnings. The single internal debug APK was inspected. Native rendering, IME, TalkBack, performance and device qualification remain unverified. [Fresh evidence and N04 deviation](../reports/CAL-P04-NEON-IMPLEMENTATION-07B-FINAL-REPORT.md).

### 5.11 P04 direct batches 01–02 and 05 integration (2026-12-20)

[Batch 01](../reports/CAL-P04-DIRECT-BATCH-01-LOCAL-QUALIFICATION.md): exact candidate a57e92c33c581a0c5238de1d326677f68595a5c5, 899 independent executor host-JVM cases, zero failures/errors/skips, lint PASS. [Batch 02](../reports/CAL-P04-DIRECT-BATCH-02-LOCAL-QUALIFICATION.md): 087f3545ac3cd20250cfe10cbb640cef3cb9b5ca / f7c8bf59b8ca86108ae30eab4bf0e9b0ed2bbb3d, 937 actual cases (757 math, 8 DS, 86+86 app), 58 XML, 158 executed tasks, zero failures/errors/skips, lint both zero errors/two historical warnings; 598/598 dependency hashes reported. H01 reducer PASS, Android adapter compile/lint only. Nemotron 03 read-only verdict no proven blockers. Source author checked Git identities and scope, not raw local XML/log bytes.

[05](../reports/CAL-P04-GITHUB-DIRECT-ENGINEERING-05-REPORT.md) source `ca8b971c62f4f3d15362b3376e98cba930c5381e` / `7c441513a622cfb077fdcb82db7b3f3b6f97d21e`: 16 added methods **NOT RUN**, 969 conditional expected floor, not evidence. Source/parent/path/resource parity checks only. Independent review, fresh host-JVM/lint, actual Android IO/restart/fault/device/accessibility and final release gates pending. No promotion or new APK.

[05-FINAL](../reports/CAL-P04-GITHUB-DIRECT-ENGINEERING-05-FINAL-REPORT.md) source `7ce0afb9cd7c760a34417e617f68db270727d3e4` / `cd6cb51ac9f4e9d588c0ef7925c5319d71afc261`: H02/H03 correction and seven additional test methods, **NOT RUN**. 23 methods since 937-case checkpoint, 983 conditional expected floor, not executed evidence. Muse supplied independent focused source PASS for H02/H03; [review intake](../reports/CAL-P04-DIRECT-ENGINEERING-05-FINAL-INDEPENDENT-REVIEW.md). Fresh guarded local qualification remains required; Android runtime evidence remains separate.

[Batch 03](../reports/CAL-P04-DIRECT-BATCH-03-LOCAL-QUALIFICATION.md): DeepSeek (OpenCode), Director-supplied independent report: 983/983 host-JVM cases (68 contracts,112 parser,577 exact,4+4 design-system,109+109 app), 60 fresh XML, 158/158 executed tasks, all 23 new methods in both variants and prior 937-case floor preserved, zero failures/errors/skips, both lint variants zero errors/fatals and two historical warnings, 598/598 SHA-256 pins, all three guards. Exact tested `3a2dd75d79c3915a7b3027f44b6e5d68be2013c3` / `4cde111718b4bd6f753147d1e3ba82347bcc6f26`. GPT-6.2 verified private remote refs/tree, nontruncated 32-path diff against protected main, protected graph/math/design/manifest/legacy/workflows unchanged, zero Actions runs. Local raw XML/logs not accessed by source author. No new APK or device test; D-45 consumed. H02/H03 source PASS by Muse and host regression PASS by DeepSeek. Android IO/lifecycle/restart/IME/accessibility/device remain NOT RUN. No self-acceptance/promotion. [Batch 03 report](../reports/CAL-P04-DIRECT-BATCH-03-LOCAL-QUALIFICATION.md).

### 5.12 P04 structured operand engine 06B (2026-12-20)

06B source candidate `034088caf5be7ba05cb037bc383f5830380119d8` / `dd4d7f6732deabbae6c0071ac2726efa599bcd98`; three linear source commits over `5feb43a425ec8af6aa2fe790d05877318b24a943`. 25 source/test/resource paths changed, six new files, no removals. 44 new JUnit methods (12 contracts,6 parser,20 exact engine,6 app), 50 additional runner cases conditional on both app variants, 1033 total expected, **NOT RUN**. Prior actual 983-case evidence remains at 3a2dd75d79c3915a7b3027f44b6e5d68be2013c3 only. No production bound dispatch, Ans/Mem/variable controls, session bank, history/schema mutation, Gradle, CI, APK, device, new dependency or promotion. See [06B report](../reports/CAL-P04-GITHUB-DIRECT-ENGINEERING-06B-REPORT.md). 12 new contract, 6 parser, 20 exact-engine and 6 app methods; expected counts contracts 80, parser 118, exact 597, DS 4+4, app 115+115, total 1033. Independent review and fresh guarded local execution pending. No device or new APK qualification.

**2026-12-21 independent review update:** Director-supplied independent Muse Spark (running as Muse, no delegation) verdict ACCEPTED for exact 06B source `034088caf5be7ba05cb037bc383f5830380119d8` / `dd4d7f6732deabbae6c0071ac2726efa599bcd98`, reviewed publication `9dd5eec8745a71758617e3b38f449d3a4a403761` / `f5bd6a3b7bbbe6ab162b4dfe85eaffef68ce7653`. Reviewer independently compared recursive app/math blobs, read all 25 changed files and 19 base versions plus unchanged dependencies/consumers; six additions, 19 modifications, no deletion. Initial HTTP 429 stopped reads; later resumed, no longer blocked. No blocking source defect found across 12 review areas. Root tree IDs not independently recomputed by reviewer; GPT-6.2 verified published remote ref/tree/parent, private visibility, unchanged main and zero Actions. Reviewer did not compile or execute anything; historical continuity sections were not re-audited. Source acceptance only; 44 authored methods NOT RUN, expected 1033 runner cases conditional, prior 983 only at 3a2dd75.

Carry forward explicitly: (R1) compiler/exhaustive consumer and all test outcomes unverified; (R2) adapter validates exact premise occurrences but trusts engine's checked disposition for non-premise arithmetic coverage, per existing trust boundary; engine coverage exact, adapter not an independent proof; do not expand trust to external results, review again before production bound route; (R3) public contract records descriptive/forgeable outside trusted boundaries, no authentication or historical authority; (R4) unused-wide-slot workspace test at 400 units already fails before unused slot is charged, so it does not isolate that charge; code charges all slots, but specific regression evidence incomplete; (R5) adapter localization test checks MessageKeys, not literal EN/AR text; reviewer checked text by diff. R4/R5 carried as explicit test debt to a separately authorized focused test increment before production bound dispatch, not silently counted as proved. Do not alter frozen source during this qualification; if actual failure is found, stop and report.

[Review intake](../reports/CAL-P04-GITHUB-DIRECT-ENGINEERING-06B-INDEPENDENT-REVIEW.md). Next Batch 04 under renewed D-45, expected 80 contracts,118 parser,597 exact,4+4 design-system,115+115 app = 1033, not actual. No new test outcome claimed.

**2026-12-22 Batch 04 actual qualification update:** Director-supplied DeepSeek V4.1 Flash 1214 Free (OpenCode, provider opencode, model ID deepseek-v4.1-flash-free) report: single authorized guarded offline Batch 04 invocation PASS at `e56c21b35ec413b97a326f745cf7ef423fb5773d` / `a1ba60b21e99baad6a999fdfa4b4b08864fd54b1`, with Muse Spark source-accepted `034088caf5be7ba05cb037bc383f5830380119d8` / `dd4d7f6732deabbae6c0071ac2726efa599bcd98`. Actual 1033/1033 host-JVM cases (80 contracts,118 parser,597 exact,4+4 design-system,115+115 app), zero failures/errors/skips, 66 fresh XML, 44 new methods/50 additional runner cases, exact prior 983 testcase multiset preserved, 158/158 tasks, 14 in-process Kotlin compiler completions, zero compiler warnings/errors, both lint variants zero errors/fatals and two historical warnings each, 598/598 cached artifact SHA-256 pins, all three guards, no downloads or APK. Started 2026-12-22T17:31:21.4959949Z, exit 0 at 17:34:23.6639697Z, reported 3m1s. Log SHA-256 6FDDFF13AA7C5B9771B009A6F6E81A300BC5113C13780B3FAF56914DFB0E8915. GPT-6.2 verified private remote ref/tree, accepted source tree, nine docs-only paths from source to tested publication, nontruncated full recursive trees, 62-path diff vs unchanged main, protected build/dependency/manifest/legacy/workflow paths unchanged and zero Actions runs. Local raw evidence not independently accessed by intake author. D-45 consumed; no subsequent build authorized.

R1: actual compilation and all 44 new test methods established for this tested graph/identity; no claim beyond it. R2: adapter's premise occurrence validation is not a second independent arithmetic proof; non-premise checked authority rests with trusted engine, and production bound-route trust boundary requires focused review before activation. R3: descriptive/forgeable public origin/record metadata remains non-authenticating; no untrusted history authority. R4: existing unused-wide-slot test's 400-unit limit can fail before unused slot charge, so specific isolation is unproved. R5: adapter test covers MessageKeys, not literal EN/AR text; source strings were independently diff-reviewed, not runtime localization-qualified. R4/R5 remain open test debt. Android IO/lifecycle/restart/IME/accessibility/physical-device evidence NOT RUN; no APK, bound production dispatch, Ans, memory or variables yet. Next separately authorized focused 06B evidence-strengthening/trust-boundary increment, not a fresh full-engine audit: isolate unused-slot workspace charge using paired same-expression controls and add deterministic localized-resource evidence, inspect the real production authority path against approved §10.2 contract without expanding engine trust, preserve all 1033 cases and require review plus separately authorized qualification of actual changes. No 06C activation until applicable closure gates; 06D remains separate.

[Batch 04 evidence intake](../reports/CAL-P04-DIRECT-BATCH-04-LOCAL-QUALIFICATION.md). Prior NOT RUN for this compiled/tested graph superseded at this identity only. No new build authority.

**2026-12-22 focused 06B evidence increment:** Director authorized CAL-P04-06B-FOCUSED-EVIDENCE-CLOSURE-01 by "ok kaml ka azka khabeer fe el 3alam" after Batch 04 intake. GPT-6.2 authored only two additive regression methods in existing test files at `3377c6caf73f8a913f869f2ec744a707f1252d18` / `810c7a589b4b2307ce53c1abe5367ead33448e29`, parent `8f8c27e6b64611eb013ca598f2257d964a9fc269`: R4 in BoundExactEngineTest.kt; R5 in ResourceAndThemeContractTest.kt. No production source, mathematical contract, resources, session, history, schema, dependencies, build, manifest, workflow or legacy changes. Original assertions retained. Two authored methods = three expected additional runner cases (one math, two app variants), expected full 1036 (80 contracts,118 parser,598 exact,4+4 DS,116+116 app), expected 66 XML unchanged by adding methods to existing classes. NOT RUN; 1033 prior actual at e56c21b only. D-45 consumed, no build authority.

R4 paired referenced-only/compact/wide controls distinguish unused-input workspace charge and lowered bit cap; R5 verifies all five typed diagnostic mappings and fixed EN/AR XML text. Existing tests retained; no runtime resource/accessibility claim. [Focused report](../reports/CAL-P04-06B-FOCUSED-EVIDENCE-CLOSURE-01-REPORT.md). Independent source review and renewed D-45 required before actual 1036-case gate; R4/R5 remain pending execution and acceptance, not closed by authoring.

**2026-12-22 independent focused acceptance:** Director-supplied Muse Spark (running as Muse, no delegation) independent verdict ACCEPTED for focused test-source `3377c6caf73f8a913f869f2ec744a707f1252d18` / `810c7a589b4b2307ce53c1abe5367ead33448e29` and documented R2/R3 trust-boundary disposition; reviewed publication `094376a5a3560343bbf14f15c825d86906e8f604` / `87df678c336ce0d74ddfd993e2e1726b8924a857` unchanged during review. Reviewer compared all 121 app/math files recursively by blob identity, confirmed two additive test files only and docs-only publication; did not independently recompute root tree IDs. GPT-6.2 verified remote ref, source/publication commit tree identities, two-file compare (+60/+46 lines, zero deletions), unchanged protected main, private visibility and zero Actions runs. No blocking findings. R4 isolation and expected arithmetic confirmed; R5 all five code→key→resource ID→EN/AR source XML expectations confirmed; Arabic missing-binding combining-mark order canonically equivalent to contract. Existing tests preserved. R2/R3 current trusted-engine wiring and future activation obligations independently confirmed; public provenance/metadata are not authentication, and adapter is not a second arithmetic verifier. Cosmetic import ordering nonblocking. Nothing built or executed by reviewer or intake author; Batch 04 actual 1033 remains last evidence. Two added methods/three expected runner cases; Batch 05 expected 1036/66 XML, NOT RUN. R4/R5 execution closure pending. R2/R3 remain trust constraints for independent 06C review; runtime locale resolution, TalkBack, Android IO/lifecycle/device remain unqualified.

[Focused review intake](../reports/CAL-P04-06B-FOCUSED-EVIDENCE-CLOSURE-01-INDEPENDENT-REVIEW.md). Next separate guarded Batch 05 execution, no build authorization granted by review.

**2026-12-22 Batch 05 actual qualification:** Director-supplied DeepSeek V4.1 Flash 1214 Free (OpenCode; provider opencode, model deepseek-v4.1-flash-free, no delegation) Batch 05 report: PASS for single guarded offline invocation at `a871edb09ac42fbd79a4426a79edd3c244191e31` / `3f2f06e4e2da834214e587d2e29bd5c9b6f45f04`. Muse Spark independently accepted focused source `3377c6caf73f8a913f869f2ec744a707f1252d18` / `810c7a589b4b2307ce53c1abe5367ead33448e29`. 1036/1036 host-JVM cases, zero failure/error/skip, exact prior 1033 multiset plus three new runner cases (R4 once, R5 once per app variant), 66 fresh XML, 158/158 tasks, 14 in-process Kotlin completions, zero compiler warnings/errors, both lint variants zero errors/fatals and two historical warnings each, 598/598 cached SHA-256 pins, six lockfiles, three required guards. UTC 2026-12-22T19:36:57.5362084Z–19:39:34.7121554Z, measured 157.175947s, exit 0, no retry. Raw log 1184526 B, SHA-256 FFFD6C89680466B4179DA157FCED80F2C01A2AD49D5F9D43AF08219FDB3EFEC9. GPT-6.2 verified private remote ref/tree, focused source tree, four linear commits over tested Batch 04 with 12 changed paths (two tests and ten docs), unchanged remote main, zero Actions runs. Raw local evidence remains executor-reported; intake author did not execute or independently read local raw logs/XML. Received report text SHA-256 dc353d187cc4b40cfbca1d333a88ffbbaacba3b3ce61fb0e49206212a248be4e (24561 bytes). D-45 consumed/expired.

R4 CLOSED in tested host-JVM scope: paired controls isolate unused-slot logical workspace charges, predicted MEMORY at INPUT and evidence exclusion; no heap/RSS guarantee. R5 CLOSED in tested JVM source-resource mapping scope: five DiagnosticCode→MessageKey→R.string→EN/AR XML rows passed both variants; Android locale switching/rendering/TalkBack/accessibility not qualified. R2/R3 current trust disposition independently accepted, not eliminated: closed production engine authority, descriptive origins/records are not authentication; activation must be independently reviewed under §10.2. No production bound route or user-visible Ans/memory/variables yet. Android IO, lifecycle/restart, IME, accessibility, physical device and signed artifact remain NOT RUN. Original Gradle ZIP absent; no archive integrity claim. P04 PARTIAL, release NO-GO.

[Batch 05 evidence intake](../reports/CAL-P04-DIRECT-BATCH-05-LOCAL-QUALIFICATION.md). Prior NOT RUN for the two focused methods superseded at tested identity only. No build authority.

**2026-12-22 06C source increment:** Director authorized 06C by "اشتغل كأذكي خبير فالعالم" after Batch 05 intake, and continued the same mission by "continue". GPT-6.2 authored the bounded structured Ans source candidate `75d9afc44d07327cbfc0c22c41d80ad8151e7e75` / `74b82d8b13768d7e33854fa0dcbb32528435ff12` over `b0b5b3b2dcb5bd9ef7634025fffc345d82f99a77`. Five linear source commits, 12 app-only changed paths (11 modified, one added, zero deleted), no math/core/codec/store/build/manifest/dependency/workflow/legacy changes. Complete recursive tree comparison was nontruncated; main unchanged, private repository, zero Actions runs at pre-publication check. 19 new AnsSessionTest methods plus one additive ResultPresentationTest method = 20 methods, 40 additional runner cases across app debug/release; expected full 1076 cases (80/118/598/4/4/136/136), 68 XML; NOT RUN. Prior 1036 actual at a871edb only. No local synchronization, Gradle, APK, Android device, new dependencies, CI, PR, merge or release. D-45 expired.

Independent focused source review required for entire 12-path delta, particularly R2/R3 authority, five-field+logical capture, first acceptance/recovery semantics, replay and history-clear races, literal persistence gates, adapter/metadata rejection, unchanged baseline tests, language/speech/layout and bounded long result presentation. Source-author inspection only; no self-acceptance. Then separately renewed D-45 one guarded host-JVM/lint qualification against actual test discovery and prior 1036 multiset. Device/locale switching/TalkBack/IME/IO/restart/runtime memory and release NOT RUN. No 06D or durable bound history, full editable history, Arabic-Indic or main promotion. P04 PARTIAL, release NO-GO.

[06C source report](../reports/CAL-P04-GITHUB-DIRECT-ENGINEERING-06C-REPORT.md).

**2026-12-22 06C independent review intake:** Director-supplied Muse Spark (running as Muse; no delegation) verdict ACCEPTED WITH CONDITIONS for frozen 06C source `75d9afc44d07327cbfc0c22c41d80ad8151e7e75` / `74b82d8b13768d7e33854fa0dcbb32528435ff12`, reviewed publication `f97a4e5ea354a9ff86bb1b2c0d155564e7ea16a7` / `6298cd2739d5e246ab6608fae364919d622e5db8`. No blocking code defect identified by reviewer. Reviewer independently compared app/root blobs, read all 12 changed files and 11 base versions plus cited unchanged dependencies and tests; five linear source commits, 11 modifications, one added test file, no removals; publication docs only. Reviewer did not independently recompute supplied root tree IDs or run compilation/tests. GPT-6.2 verified actual branch/ref/tree, unchanged main, private visibility, zero Actions runs, nontruncated recursive tree comparisons (12 app paths, seven docs paths, no deletion). Reviewer accepted exact typed Ans, R2/R3 closed engine authority, logical intent, immutable capture, replay, reentrancy/lifecycle, history admission, dual persistence gates, P03/schema-1 preservation, UI and EN/AR source integration and all 20 new test methods as source judgments. Batch 06 expected 1076 cases/68 XML, NOT RUN; 1036 Batch 05 remains last actual evidence.

MANDATORY pre-Batch-06 condition: Director must ratify the distinction between first acceptance of an unaccepted deliberate intent via explicit fraction recovery after nonterminating-decimal failure and representation-only refresh of an already accepted result. Muse judges existing behavior substantively consistent but §10.2 representation row underspecified ("never"). GPT-6.2 recommends ratification: recovery uses original logical identity and captured input/profile/premises, may mint Ans only on first current deliberate acceptance (not replay), may create first associated history entry only if admission remains valid; ordinary representation refresh never mints and only updates existing associated entry. If ratified, amend §10.2 documentation explicitly; if rejected, bounded source/test correction and focused review. This intake neither ratifies nor modifies the governing mathematical contract. D-45 remains expired.

Reviewer residual (a) proposed a forged MathResult.Exact with FAILED/INCONCLUSIVE disposition reaching matchesAcceptedResult and then BindingOrigin construction via test-engine seam. Source-author follow-up directly checked frozen MathResult.kt:88–98: Exact constructor requires VERIFIED_EXACT or NOT_CHECKED, so this object cannot be constructed via the stated seam. ExactEngineAdapter.kt:304–314 catches RuntimeException from engine.evaluate, including IllegalArgumentException from failed construction, returning INTERNAL_ERROR before acceptance. Thus the specific claimed route is contradicted by the existing contract, not merely absent in production. No reflection/unsafe memory mutation assumed; no executable proof claimed. Additional allowlist or regression test could be proposed separately as defense in depth; no mandatory fix or new source change inferred. Other review residuals retained: direct coverage gaps for listener reentrancy, synchronous dispatcher, first check-recovery mint, and malformed disposition construction; compact landscape height, TalkBack, locale switching, IME, IO/restart, physical-device and runtime memory unqualified; R2/R3 descriptive metadata not authentication and adapter not a second arithmetic proof.

[Review intake](../reports/CAL-P04-GITHUB-DIRECT-ENGINEERING-06C-INDEPENDENT-REVIEW.md).

**2026-12-22 Director clarification:** Director explicitly ratified the proposed fraction-recovery interpretation by replying "انا موافق" to GPT-6.2's recommendation on 2026-12-22 Cairo. Under §10.2, an explicit fraction recovery of a still-current, previously unaccepted deliberate calculation following nonterminating-decimal failure is first acceptance of the original logical intent, not representation refresh of an already accepted result. It uses the original immutable expression/profile/premises and logical ID, with a fresh worker identity. A successful current first acceptance may mint Ans exactly once only for a non-replay deliberate intent and may create its first associated history entry only if admission remains valid. After acceptance, changing representation never mints again and may update only the existing associated entry if still admitted. Frozen replay never mints, including recovery; stale, cancelled or failed completions do not mint; clear-history revocation prevents resurrection; both literal-only durable persistence gates remain binding. No new mathematical operation, grammar, version, schema or source change.

Muse Spark's original verdict ACCEPTED WITH CONDITIONS at frozen source `75d9afc44d07327cbfc0c22c41d80ad8151e7e75` / `74b82d8b13768d7e33854fa0dcbb32528435ff12` remains historical and unaltered; its mandatory Director clarification condition is now satisfied by the documented ratification. This is not a new independent reviewer verdict or runtime acceptance. Remaining condition: separate explicit D-45 renewal for one guarded Batch 06 local JVM/lint invocation, expected 1076 cases (80/118/598/4/4/136/136), 68 fresh XML, exact prior 1036-case multiset plus 40 additional runner cases (20 new methods across both app variants). NOT RUN. Last actual qualification remains Batch 05 at a871edb09ac42fbd79a4426a79edd3c244191e31. Retain all prior review residuals and trust boundaries. No 06D, device/APK/CI, dependency changes, promotion or release; P04 PARTIAL, release NO-GO.

[Director decision record](../reports/CAL-P04-06C-DIRECTOR-CONTRACT-CLARIFICATION.md).

**2026-12-22 Batch 06 qualification intake:** Director-supplied DeepSeek V4.1 Flash 1214 Free (opencode/deepseek-v4.1-flash-free, no delegation) reports Batch 06 single guarded offline host-JVM/lint invocation exit 0 at `f73d7777b4f12532fd2b1086ad6d1a9069228dd6` / `0043bb8519bb8f6e2fbbdec55870301f64ea3088`. 1076/1076 tests, zero failures/errors/skips, 68 fresh XML, exact prior 1036 multiset plus 40 runner cases (19 AnsSessionTest methods and one additive ResultPresentationTest method in both variants), 158/158 tasks, 14 in-process Kotlin compiler completions, BUILD SUCCESSFUL in 2m59s, three guards, 598/598 cached SHA-256 pins, six locks, no downloads or APK. Two new compiler warning emissions (one underlying CapturedAns copy visibility issue); both lint variants zero errors/fatals and four warnings (two historical, two new). D-45 consumed/expired, no retry. GPT-6.2 independently verified remote ref/tree, private visibility, unchanged main and zero Actions runs; nontruncated recursive blob/mode comparisons confirm 12 app paths versus Batch 05, nine docs-only paths from frozen source `75d9afc44d07327cbfc0c22c41d80ad8151e7e75` / `74b82d8b13768d7e33854fa0dcbb32528435ff12` to tested publication, no file deletions. Local raw artifacts not independently accessed.

Open focused warning findings: W01 CAL-P04-06C — CalculationSession.kt:137:24 CapturedAns internal constructor exposes generated copy(), two compiler emissions; unintended construction surface and Kotlin compatibility risk, not proven production authority bypass. Inspect actual callers, enforce compatible constructor/copy visibility or explicit immutable value semantics without weakening equality/authority. W02 — PluralsCandidate at EN strings.xml:244 (AR:260), check_details_scope_bound count-bearing fixed string; correct with appropriate EN/AR plural resources and pluralStringResource, preserve scope/count and test parity/format. W03 — UnusedResources at EN strings.xml:192 (AR:208), calc_history_recall replaced by calc_history_replay in two screen call sites; reconcile after full reference check, no dummy use/suppression, no deletion without required authorization. Existing OldTargetApi and MissingApplicationIcon remain historical. Owner GPT-6.2; propose bounded correction before dependent 06D, separately authorized, focused independent review and renewed D-45 qualification; no source changes in intake.

Muse Spark's original ACCEPTED WITH CONDITIONS remains historical; Director clarification satisfied, Batch 06 reported execution success but warning regression remains open. R2/R3 and direct coverage residuals (listener reentrancy, synchronous dispatcher, first check-recovery mint, malformed disposition construction) retained. No Android runtime locale/layout/TalkBack/IME/IO/restart/memory/device, signed artifact or release claim. P04 PARTIAL, release NO-GO. Exact UTC invocation timestamps, per-suite XML hashes, complete artifact manifest and per-method matrix not supplied in report; intake limitation, not fabricated evidence.

[Batch 06 report](../reports/CAL-P04-DIRECT-BATCH-06-LOCAL-QUALIFICATION.md).

**2026-12-23 focused warning correction:** Director approved CAL-P04-06C-FOCUSED-WARNING-CLOSURE-01 by "موافق اشتغل كأذكي خبير فالعالم" after Batch 06 intake. GPT-6.2 authored two linear focused source commits over `ab293b80ee6c3df5d8574452cd294225981686fb`: W01 `5d2ea90cd8a10ce266a68fe2c14da914fb40efb4`, tree `31877e8c73a0a6c5dbf541a60eaa4feb0c4f021e`; W02/W03 frozen `49c4068a7f5b308001f8d313e5ee93fc983ecbfd` / `ffc58aa1ef4d550e0dacf9bc5916a4d78cc2a772`. Complete nontruncated recursive Git tree comparison: six modified app files, zero added/deleted files, no changed modes, no math/core/codec/store/persistence/build/dependency/manifest/workflow/legacy changes. Protected main unchanged, private repository, zero Actions runs. Three new additive methods (six expected runner cases across both variants), 1082 expected total (80/118/598/4/4/139/139), 68 XML expected; NOT RUN. Last actual reported 1076 at f73d7777 only. D-45 expired.

W01: apply Kotlin's @ConsistentCopyVisibility to CapturedAns, preserving the internal constructor, data-class equality/hash and existing constructor validation. This opts in to actual generated copy visibility alignment, not @Suppress or @ExposedCopyVisibility; no module-wide flag or dependency change. Official Kotlin 2.0.20 guidance: https://kotlinlang.org/docs/whatsnew2020.html and https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-consistent-copy-visibility/. This is Kotlin source visibility, not JVM authentication or a new capability. Production minting remains the same current accepted-result path. New same-module test asserts equality/hash and exact rational of a legitimate copy, rejection of wrong slot/empty/overlength presentation, and unchanged live slot. W02: migrate the existing check_details_scope_bound from string to plural type, keeping resource name and relative-to-captured-values wording. English one/other; Arabic zero/one/two/few/many/other, every form has exactly one %1$d. Compose pluralStringResource uses the actual checkCount both for quantity selection and formatting; literal and unchecked branches unchanged. New resource test pins all eight forms and absence of obsolete fixed string. W03: use the existing calc_history_recall in the saved-history action only, with truthful EN/AR label explicitly recalling the saved expression for fresh calculation; retain calc_history_replay for session replay, both actual callbacks unchanged. No resource name or file removed, no dummy reference, no suppression. New test pins both bilingual labels and their distinction.

Author inspected all 27 app main Kotlin/XML and 14 app unit-test Kotlin/XML paths for existing CapturedAns and target-resource references; observed sole production CapturedAns construction in session and no prior direct CapturedAns copy usage. Source candidate resource scan shows 210 unique strings and five unique plurals in each language, matching key sets; 215 total named string/plural resources per language unchanged, one name migrated type. No compile/lint or Android runtime execution. W01–W03 correction source authored, closure remains pending independent focused review and separately authorized Batch 07 actual qualification: preserve prior 1076-case multiset, +6 runner cases expected, zero new compiler warnings and only historical OldTargetApi/MissingApplicationIcon lint warnings per variant as target; actual discovery/results control. Prior R2/R3, test-coverage gaps and Android locale/layout/TalkBack/IME/IO/restart/memory/device qualification residuals remain. No 06D, main promotion, APK, device, CI, new dependencies, release or self-acceptance. P04 PARTIAL, release NO-GO.

[Focused report](../reports/CAL-P04-06C-FOCUSED-WARNING-CLOSURE-01-REPORT.md).

## 6. Required Evidence Per Future Feature

Before marking any Android feature `VERIFIED`, the record must include:

1. Source paths + commit hash.
2. Test IDs with commands and pass/fail outputs (unit + contract + relevant integration/UI/device/a11y).
3. Mathematical oracle/derivation for expected values; tolerances; assumptions tested.
4. Negative/boundary/security/resource tests.
5. Runtime environment: actual physical-device identity (manufacturer/model/hardware/ABI), Android release/API level/build fingerprint, locale, font scale, RTL state, connection/ADB command, and untested device classes. No emulator run counts as device evidence.
6. Known limitations and explicit unsupported cases.
7. Independent review sign-off (Architecture Authority/Director) for release-facing claims.

### 6.1 Educational/Tutor Qualification Evidence (P06/P10/P11)

Before any tutor/adaptive capability becomes `VERIFIED`, evidence must show: each displayed step maps to a real rule-linked derivation record with mandatory fields; `TRACE_UNAVAILABLE`/limitations are honest; alternate methods are genuinely implemented/verified; a matrix over user profiles/academic levels/L0–L6 gives identical mathematical results and essential conditions; concise presentations do not omit domain/assumption/uncertainty/safety notes; hint/check-my-solution negative cases behave truthfully; local practice/exam items have independently verified answer keys and validated parameters; English/Arabic RTL/bidi parity is tested; local-only progress/privacy and no-LLM/no-external-AI/no-telemetry checks are evidenced; child/student privacy/Play audience review is recorded before release.

### 6.2 Repository, CI, and Disk Verification Evidence (P01+)

Each authorized repository mission must record: exact previous/result HEAD, branch/upstream, clean/expected worktree/index state, committed blob SHA-256 comparison for preserved legacy files, staged-list review and secret scan, no workflows or unexpected Actions runs, effective repository Actions state where permitted, C:/D: free/used bytes before and after, confirmation that no dependencies/tools/emulators/caches/shared toolchains were installed or changed, and bounded continuation instructions without recording a commit's own future SHA.

---

## 7. Current Overall Quality Verdict (P00 Historical + P01 Baseline)

**P00 artifacts (historical evidence, unchanged):**
- Foundation deliverables and preservation checks: `PASS` (see final report and audit re-check).
- Existing web calculator functional correctness: `FAIL` overall; specific happy paths `PASS` (T1, T28, T31, T32), many critical paths `FAIL`.
- Existing web calculator browser behavior: `NOT RUN` (no browser runtime test).
- Existing Python script: basic cases `PASS`, invalid-input robustness `FAIL`.
- Android product quality: `NOT APPLICABLE (not implemented)`.

**P01 (CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02) repository/governance baseline:**
- Baseline preservation, local Git baseline, private repository publication, repository-level Actions state, staged-content/secret checks, documentation checks, and disk measurements: recorded with actual commands/outcomes in `docs/reports/CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02-REPORT.md` and continuity §L/§Q. Repository governance completion is not product quality.
- Android implementation, dependency/toolchain qualification, physical-device runtime tests, Tutor/adaptive verification, and release qualification: `NOT RUN` / `NOT APPLICABLE` (no Android artifact exists). No production readiness is claimed for any component.
