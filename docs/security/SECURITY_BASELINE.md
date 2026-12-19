# SECURITY BASELINE

**Document ID:** SEC-BASE-001  
**Mission:** CAL-SOVEREIGN-FOUNDATION-01; P01 repository/educational security baseline consolidated under CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02  
**Status:** Baseline assessment of the preserved legacy web prototype + security requirements baseline for the future Android product and planned Tutor/adaptive capabilities. No Android product exists; no compliance, certification, or "secure" claim is made.

Companion documents: `docs/security/THREAT_MODEL.md`, `docs/release/RELEASE_GATES.md`, `docs/audits/INITIAL_BASELINE_AUDIT.md`, `docs/governance/ZERO_COST_POLICY.md`, `docs/governance/GITHUB_ENGINEERING_POLICY.md`, `docs/governance/CI_RESOURCE_GOVERNANCE.md`, `docs/architecture/INTELLIGENT_TUTOR_ARCHITECTURE.md`.

---

## 1. Framework Alignment Approach

The project adopts OWASP MASVS/MASTG as reference frameworks as directed. **The official MASVS/MASTG pages were NOT INSPECTED in this foundation mission.** Category names below follow the commonly published MASVS v2 structure and must be checked against the current official version during P02/P12. No statement here asserts MASVS compliance.

| MASVS category (to verify at P12) | Relevance to this project | Baseline posture |
|---|---|---|
| STORAGE | History, variables, notebooks, settings locally persisted; no cloud | Legacy: localStorage unvalidated, unescaped replay (FAIL). Android target: private storage, schema validation, backup review (DESIGNED, NOT IMPLEMENTED) |
| CRYPTO | No cryptographic feature planned for core; signing keys are release-critical | Legacy: no crypto used. Android: no custom crypto; signing key protection required at P14 |
| AUTH | No account/authentication planned; avoids identity data | N/A for core; any future account/sync requires new approval and threat model |
| NETWORK | Core must be offline; legacy loads Google Fonts | Legacy: third-party network dependency (FAIL for offline purity). Android target: no INTERNET permission for core (DESIGNED) |
| PLATFORM | Android components, permissions, IPC, WebView avoidance | Not implemented. Requirements set in threat model §4.4 |
| CODE | Input parsing without eval, bounded resources, dependency integrity, release hardening | Legacy: no eval (PASS), unsafe innerHTML sink (FAIL), no resource caps (PARTIAL), no dependency manifest/tests (FAIL) |
| RESILIENCE | Resource exhaustion, cancellation, anti-tamper proportionate to risk | Legacy: no budgets/cancellation design; no release pipeline. Android: budgets + cancellation required |
| PRIVACY | No telemetry/tracking; minimal data; privacy disclosures | Legacy: third-party font requests leak IP; no analytics. Android: no telemetry/ads/analytics planned; declarations required before Play release |

---

## 2. Existing Web Prototype Security Assessment (as-is)

### 2.1 Verified positive properties

1. **No secrets/credentials in inspected files.** Full read of all four files found no credential material. A broad pattern scan for `api_key`, `secret`, `password`, `token`, private-key markers, `ghp_`, `sk-`, `AKIA`, and URL-embedded `@` returned only the two Google Fonts URL lines (`index.html:9`, `styles.css:5`) because `wght@300...` contains an `@` in the font axis syntax; manual review confirmed these are not credentials. Note: pattern scans are not a forensic guarantee; no files were committed or shared.
2. **No arbitrary script execution of mathematical input.** `app.js` is a fixed direct-manipulation calculator; it does not concatenate user text into `eval`, `new Function`, `setTimeout(string)`, `document.write`, or script URLs. Grep in audit §4 confirms. This is a property to preserve, not a reason to keep direct-mutation arithmetic.
3. **No telemetry or analytics scripts.** No third-party JavaScript, no trackers, no beacons, no fetch/XHR/WebSocket calls in `app.js`.
4. **Clipboard writes are user-initiated** (clicking display) and toast feedback is shown; fallback uses deprecated `execCommand('copy')`.
5. **Context menu is suppressed on the calculator card** (`app.js:231`); this is a UX choice, not a security control, and can hinder legitimate user actions (accessibility concern).
6. **Static assets only** — no server code; the prototype can be served as plain files. No backend infrastructure exists.

### 2.2 Verified findings and gaps

> **P01 classification:** The four legacy files are preserved byte-identical as **LEGACY REFERENCE PROTOTYPE — NON-PRODUCTION — NOT RELEASE QUALIFIED**. All findings below remain **OPEN** because the source was not modified. They must not be ported, wrapped, deployed, or enabled on GitHub Pages.

| Finding | Location | Security impact | Status in P00/P01 |
|---|---|---|---|
| Unescaped `entry.result` (and unescaped `entry.id` in attribute) injected into `historyList.innerHTML`; `aria-label` also contains raw result | `app.js:525-548` (`renderHistory`), `app.js:151-157` (storage load) | Stored DOM XSS if localStorage/history is attacker-controlled; unsafe sink pattern; violates "never insert untrusted HTML" | OPEN in legacy; must not be ported |
| No validation/type checks on `calcura-state` JSON | `app.js:148-161` | Corrupt/tampered storage causes runtime TypeError / potential logic corruption; memory string coercion | OPEN in legacy |
| External Google Fonts loaded twice (HTML `<link>` and CSS `@import`) | `index.html:7-9`, `styles.css:5` | Network metadata leak, offline degradation, third-party availability dependency, no CSP/SRI | OPEN in legacy |
| No Content Security Policy | `index.html` has no meta CSP; static deployment headers not defined | No defense-in-depth against injection; inline styles/scripts not restricted | OPEN (prototype); future web hosting should define strict CSP |
| Missing service worker `/sw.js` registered with silent catch | `app.js:953-959` | Placeholder behavior; no offline caching claim is real; silently swallowed failure | OPEN (functional/truthfulness finding) |
| Error/state handling permits `"Error"` to be used as operand (`Error + `) and silently clears all state after 1.5 s via timers | `app.js:346-351`, `404-417`, `453-462` | Integrity/availability of user work; unclear error semantics | OPEN |
| No input length limit; 200-digit entry accepted; no budgets | `app.js:363-376`; T19 | Low risk now; unacceptable pattern for future CAS/graphing | OPEN |
| Division-by-zero messages are generic (`Calculation error`) while `throwError('Division by zero')` message is swallowed by catch | `app.js:58`, `404-417`; T8 | Usability/diagnostics; no crash | OPEN |
| Local read/write of persisted history may store user expressions in plaintext browser storage | `app.js:163-175` | Expected local persistence; privacy note for shared devices; no encryption claimed | Accepted for legacy prototype; Android to use private storage |
| `title`/branding claims "Precision Engine" / "Premium Calculator" | `index.html:6`, `53` | Marketing claim not supported by verified precision; truthfulness risk | OPEN; do not carry claim forward without evidence |

### 2.3 Evidence limitations

- No real browser was launched for P00: DOM/CSS/rendering, CSP enforcement, actual clipboard behavior, font network requests, and browser-specific dialog behavior are **NOT RUN**. Runtime logic tests were executed in Node `vm` with a stub DOM (`docs/audits/INITIAL_BASELINE_AUDIT.md` §5), which validates JavaScript semantics of calculator logic, not browser rendering/security integration.
- No penetration test, fuzzing, or dependency scan was possible/authorized because the prototype has no package manifest and P00 prohibits installing new tools/dependencies.
- Threat exploitability assessment for localStorage XSS assumes the user's browser origin storage can be modified by an attacker (e.g., via another XSS, malicious extension, shared profile, or future import feature); it is an unsafe sink regardless.

---

## 3. Target Android Security Requirements Baseline

These are normative requirements for future phases; none are implemented or verified yet.

### 3.1 Permissions and data flow
- **No `INTERNET` permission** in the core application manifest. Any future feature requiring network (not currently approved) requires an explicit Director decision, manifest diff review, privacy review, and threat-model update.
- No dangerous permissions (camera, storage, location, contacts, microphone, accounts) for core calculator. Camera/permission only within an approved recognition phase (P11) with runtime permission and local-only processing; no paid OCR API.
- No telemetry, crash reporting SDKs, advertising IDs, or analytics libraries.
- No account/authentication system for core; no collection of personal identifiers.
- Learning preferences, profiles, local progress, and practice results stay local and minimal; no student accounts, trackers, telemetry, external AI APIs, or student-data collection. Child/student privacy and Google Play audience/Families requirements must be verified before any student-facing release.
- Data Safety form and privacy policy prepared only at release stage from actual verified behavior.

### 3.2 Application components and platform hardening (release inputs)
- Single main Activity exported only as launcher; all other components non-exported unless justified and reviewed; no exported services/providers/receivers.
- `android:allowBackup` and `dataExtractionRules`/`fullBackupContent` explicitly decided and documented before release; no sensitive data in cloud backups without review (core history/notes are user data; default safest is to restrict or document).
- No cleartext traffic; no network security config exceptions; no WebView in core.
- StrictMode/debuggable only in debug; release build minified with tested keep rules; no logging of expressions/history at info level; no sensitive data in intents/broadcasts.
- File import/export through Storage Access Framework/system pickers with validated schemas and size limits; no raw external storage paths; sanitized filenames; no path traversal.
- Dependencies from approved register only; Gradle dependency verification and lockfiles; SBOM at release; no unreviewed Gradle plugins or dynamic versions.

### 3.3 Build and release integrity
- Signing keys generated only at P14 under Director authorization, stored outside workspace/repo, passwords in secure storage; never in Git, Gradle files, logs, or documentation.
- Release artifacts built from clean verified commit; artifact hash recorded; install/test on physical or emulator device with reproducible evidence; Play App Signing considered at P14/P15.
- Known critical/high vulnerabilities block release unless Director documents an explicit exception (see release gates).

### 3.4 Input/parser/engine security (product logic)
- All mathematical and imported input treated as untrusted: bounded length, bounded recursion, typed AST, no eval, no HTML rendering, diagnostics with spans, structured errors.
- Persistence treated as untrusted on read: schema version, validation, bounded sizes, corrupt records rejected safely without crash (directly remediates TM-W02 pattern).
- Long computations budgeted and cancellable; results labeled exact/approximate/conditional; verification claims backed by evidence (directly prevents TM-A13).
- Privacy-safe logging; no mathematical expression text in logs/crash outputs.

### 3.5 Educational, adaptive, and student-privacy baseline (planned)
- **No bundled/downloaded LLM or external AI API.** Deterministic local classification/strategy/explanation/practice rules only; no DeepSeek, Nemotron, generative model weights, or paid AI/OCR/math endpoint. Unrestricted conversational claims remain prohibited.
- **Trace truthfulness:** explanations derive from real kernel transformation records carrying input, output, rule, conditions, assumptions, verification status, and limitations. Shorter presentations (L0–L6, Teacher Mode, any profile/academic level) never hide essential conditions, uncertainty, or safety limitations.
- **Local-only learning data:** profile, level, preferences, progress, and practice results are private, minimal, validated, user-clearable, and excluded from cloud sync; backups explicitly reviewed. No accounts or classroom cloud sync.
- **Student input and local content:** student-entered steps, teacher exports, exercise/question packs, and progress files are untrusted: bounded validation, no executable serialization, no HTML/WebView, no path traversal.
- **Practice/exam integrity:** deterministic validated generators and independently verified answer keys; explicit scope; no claim of official exam equivalence or certified tutoring.
- **Child/student release review:** Google Play audience/Families policy, data safety, permissions, ads/accounts rules, and applicable child-privacy requirements verified from current official sources before any release available to students; no compliance claimed now.
- **Repository/release hygiene:** private repository; legacy headers preserved but never deployed; repository Actions disabled/verified where permitted; no workflows or automated CI in P01; no secrets/signing material in repository (`GITHUB_ENGINEERING_POLICY.md`, `CI_RESOURCE_GOVERNANCE.md`).

## 3.6 P02 Executed Security Evidence (CAL-SOVEREIGN-ANDROID-FOUNDATION-03)

The following security controls were implemented and verified in the P02 foundation build:

| Control | Implementation | Verification Method | Result |
|---|---|---|---|
| No INTERNET permission | `AndroidManifest.xml` declares no `<uses-permission>` | `aapt2 dump permissions` + merged manifest inspection | PASS |
| No dangerous permissions | Manifest declares zero permissions | `aapt2 dump permissions` | PASS |
| Single exported component | Only `MainActivity` with MAIN/LAUNCHER | `aapt2 dump badging` + `dumpsys activity` | PASS |
| Backup exclusion (Android 12+) | `android:dataExtractionRules="@xml/data_extraction_rules"` excluding nine domains including device-protected storage for cloud-backup and device-transfer | Corrected XML + updated JVM assertion; build/test NOT RUN | PARTIAL |
| Backup exclusion (pre-12) | `android:fullBackupContent="@xml/backup_rules"` excluding nine domains including device-protected storage | Corrected XML + updated JVM assertion; build/test NOT RUN | PARTIAL |
| `allowBackup="false"` | Explicit in manifest `<application>` | Manifest inspection | PASS |
| `usesCleartextTraffic="false"` | Explicit in manifest `<application>` | Manifest inspection | PASS |
| `supportsRtl="true"` | Explicit in manifest `<application>` | Manifest inspection | PASS |
| No network security config | Absent from manifest | Manifest inspection | PASS |
| No debuggable flag in manifest | Absent from manifest | Manifest inspection | PASS |
| No analytics/tracking/ads/remote config | No such dependencies in `app/build.gradle.kts` | Dependency inspection + `verification-metadata.xml` | PASS |
| No accounts/auth | No account-related dependencies/permissions | Dependency/manifest inspection | PASS |
| No custom crypto | No crypto dependencies | Dependency inspection | PASS |
| No background services | No `<service>` in manifest | `aapt2 dump xmltree` | PASS |
| No deep links | No `<data>` in MainActivity intent-filter | Manifest inspection | PASS |
| Debug signing only | Pre-existing `~/.android/debug.keystore` reused; no production keys | Install reported successful; explicit `apksigner verify` output not supplied | PARTIAL |
| Dependency verification | `verification-metadata.xml` (598 entries) + lockfiles; strict mode | `gradlew --write-verification-metadata` + supply-chain script | PARTIAL (590/598 PASS; 8 Kotlin 1.9.20 artifacts lack official checksum endpoints) |

**Manifest excerpt (source):**
```xml
<application
    android:allowBackup="false"
    android:dataExtractionRules="@xml/data_extraction_rules"
    android:fullBackupContent="@xml/backup_rules"
    android:label="@string/app_name"
    android:supportsRtl="true"
    android:theme="@style/Theme.SuperPowerCalculator"
    android:usesCleartextTraffic="false">
    <activity
        android:name=".MainActivity"
        android:exported="true">
        <intent-filter>
            <action android:name="android.intent.action.MAIN" />
            <category android:name="android.intent.category.LAUNCHER" />
        </intent-filter>
    </activity>
</application>
```

**Limitations:**
- TargetSdk 35 (AGP 8.7 max) requires separate toolchain upgrade for Play release eligibility (API 36+).
- Missing launcher icon — platform default used.
- No network traffic possible by design; no network security config needed.
- Physical device API 29 (Android 10) — newer platform security features (e.g., scoped storage enforcement, auto-revoke permissions) not exercised.

---

## 4. Security Baseline Gates Going Forward

| Phase | Security evidence required |
|---|---|
| P01 (Git baseline/publication) | Repository/private visibility verified; `.gitignore`/`.gitattributes` protect secrets/build artifacts and legacy bytes; baseline/governance commits checked for secrets and staged content; Actions workflows/runs zero and repository-level Actions state recorded; C:/D: disk measurements recorded; legacy files byte-identical |
| P02 (Android foundation) | Manifest inspection (no INTERNET/dangerous permissions for core; exported components reviewed); dependency verification enabled; toolchain/SDK versions verified against official docs; no debug/release config leaks |
| P03 (Kernel/parser) | Parser fuzz/resource tests pass; no eval/dynamic code; contract error-state tests; cancellation/budget tests; static scan for unsafe API usage |
| P04+ (Features) | Each feature review against threat model, zero-fake-feature audit, accessibility/privacy checks, safe storage migration tests |
| P10/P11 (Tutor/adaptive/practice) | Trace/explanation truthfulness tests, profile/level invariance, local-only progress audit, student input validation/fuzz tests, practice answer-key verification, English/Arabic bidi parity, no-LLM/no-network/no-tracker checks, child/student privacy review |
| P12 (Integrated security qualification) | Full review vs current MASVS/MASTG (official versions fetched then); dependency CVE/license scan with approved tools; parser/storage/import fuzzing; manifest/component audit; privacy/data-flow audit |
| P14 (Release qualification) | Signed release AAB/APK verification, no debug flags, artifact checksum, permission diff, secrets scan, known-vulnerability gate, signing-key handling evidence |

---

## 5. Open Security Decisions Requiring Director / Architecture Authority

1. Data-extraction/backup policy for history and notebooks (allow OS backup vs exclude) — PENDING P02/P04.
2. Whether the legacy web prototype will be archived, kept internal, or remediated for any public demo; current prototype is unsafe to publish as-is because of TM-W01 (stored XSS pattern) and TM-W03/TM-W05 — PENDING Director.
3. Secure storage mechanism for future variables/notebooks if sensitive engineering data is expected (plain app-private storage vs optional encrypted container using Android Keystore) — PENDING; no custom crypto.
4. Exact local recognition approach and SDK privacy/security review (proprietary Play Services ML Kit vs OSS local model) — PENDING P11.
5. Signing/key custody approach (local keystore, hardware token, Play App Signing) — PENDING P14; no keys generated in P00/P01.
6. Child/student audience classification and Google Play Families/teacher-student policy applicability — PENDING before any student-facing release; official sources not inspected yet.
7. Optional local text-to-speech: platform TTS engine offline behavior and terms must be verified before enabling; otherwise not implemented — PENDING P10.
8. Future repository branch protection or review settings — not modified in P01; requires explicit Director authorization and must not create paid features. P01 evidence (private repo, branch, commits, Actions state) is recorded in `docs/continuity/CALCULATOR_CONTINUE_CHAT.md` and the Mission 02 report.
