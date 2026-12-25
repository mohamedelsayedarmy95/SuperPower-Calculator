# ARCHITECTURE DECISIONS REGISTER

**Project:** SUPERPOWER CALCULATOR — Android Scientific Computing Platform  
**Mission of origin:** CAL-SOVEREIGN-FOUNDATION-01  
**Consolidated under:** CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status key:** `PROPOSED` (awaiting decision), `ACCEPTED DIRECTION` (approved for subsequent technical qualification; implementation not started), `ACCEPTED` (binding policy), `EXECUTED` (performed with evidence in continuity/report), `REJECTED`, `SUPERSEDED`.

This register records foundation, governance, and P02 Android foundation decisions. Decisions marked `ACCEPTED DIRECTION` or `PROPOSED` remain pending phase-gated implementation/ratification. Only the minimal native `:app` foundation module exists (no calculator product features); legacy files remain preserved untouched.

---

## ADR-0001 — Canonical Workspace and Preservation-First Migration

- **Status:** ACCEPTED (Director execution order; preserve existing files)
- **Context:** Workspace `D:\Job\calculator` contains four user-owned files (`app.js`, `index.html`, `styles.css`, `Untitled-1.py`). No Git repository exists.
- **Decision:** Treat `D:\Job\calculator` as the sole canonical workspace. Existing web files are preserved unchanged during foundation. Future migration must be incremental, with the legacy prototype retained in place until the Director approves a structured transition (e.g., moving web prototype to a `legacy/` archive in a dedicated, approved Git commit or keeping it as a reference directory).
- **Consequences:** No source modification, no rename, no deletion during P00. Future Android modules must not sit in a way that overwrites existing files. Baseline SHA-256 identities are recorded in the continuity document.
- **P01 execution note:** Baseline commit `0ab56143cccc8a0ae09fcb85587c49229f2dbe36` records all four legacy files at root with blob SHA-256 equal to disk/original identities. `.gitattributes` disables line-ending normalization for them. The mission classification is **LEGACY REFERENCE PROTOTYPE — NON-PRODUCTION — NOT RELEASE QUALIFIED**; all open findings remain open.

## ADR-0002 — Do Not Shrink the Product to the Prototype, and Do Not Assume a WebView Wrapper

- **Status:** ACCEPTED DIRECTION (Director order CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02); implementation not started
- **Context:** Existing prototype is a single-page DOM calculator with direct state mutation and no expression parser. It has UX assets (dark/light palette, responsive keypad, history panel, shortcuts modal) but a correctness-unsafe computation core. A WebView wrapper would preserve every baseline defect and add web-runtime attack surface and lifecycle complexity.
- **Decision:** The target Android product should be native Kotlin + Jetpack Compose. A WebView wrapper is not an acceptable production architecture for the mathematical workspace. Reusable assets from the prototype (visual tokens, interaction inventory, keyboard mapping intent) may be re-implemented natively after audit; no code is migrated blindly.
- **Alternatives considered:** (a) PWA-only web app (rejected for production because of web DOM/storage exposure, weaker local-compute isolation, and no native scientific input/sensor/rendering integration); (b) WebView hybrid (rejected as above); (c) full clean-room rewrite without audit (rejected because useful UX intent and pitfalls must inform the new design).
- **Consequences:** Native engineering effort is required. Prototype remains as behavioral evidence and historical baseline. Final choice remains with the Director.

## ADR-0003 — Native Android with Kotlin and Jetpack Compose

- **Status:** ACCEPTED DIRECTION (Director order Mission 02); versions and compatibility pending P02 qualification
- **Context:** Android-first platform, high-craft accessible UX, offline computation, no paid infrastructure.
- **Decision:** Use Kotlin, Jetpack Compose, AndroidX libraries, Gradle with dependency locking/verification, and a recent stable Android Gradle Plugin compatible with the installed toolchain at the time of P02. Exact versions must be resolved at P02 against installed SDK/JDK and official release notes; they are deliberately not hardcoded here because Google Play and AGP requirements are time-sensitive.
- **Consequences:** Requires Gradle wrapper and verified JDK/SDK alignment in P02 (current environment has JDK 17.0.18 and Android SDK API 35–37 installed; Android Studio 2025.3.4; cached Gradle 9.4.1 wrapper distribution). Toolchain verification is NOT YET RUN.

## ADR-0004 — Modular Monolith, Clean Dependency Direction

- **Status:** ACCEPTED DIRECTION (modular monolith/pragmatic Clean Architecture); concrete module boundaries pending P02/P03
- **Context:** A scientific platform must isolate mathematical kernels from UI and Android APIs while avoiding distributed-system overhead.
- **Decision:** Build a modular monolith with Gradle modules introduced only when justified. Conceptual dependency direction:
  `:app` → feature/presentation modules → use-case/application layer → pure Kotlin/JVM math contract modules ← engine implementation modules; infrastructure adapters (:data, :platform) implement domain-defined interfaces.
  No Android types in `:math-*` modules. No circular dependencies. No microservices, no remote backend.
- **Consequences:** Initial module list is deliberately small: `:app`, `:core:designsystem`, `:core:model` (when needed), `:math:contracts`, `:math:parser`, and additional engine modules only when a real engine is built (e.g., `:math:exact`, `:math:decimal`, `:math:numeric`). Empty placeholder modules are prohibited.
- **Note:** This refines the Director's conceptual direction; module names remain subject to Architecture Authority approval at P02/P03.

## ADR-0005 — Pure-JVM Mathematical Kernel and Explicit Execution Contract

- **Status:** ACCEPTED DIRECTION (pure Kotlin/JVM kernel and explicit domain contracts); contract parameters pending P03
- **Context:** The legacy prototype has no separation between display formatting and numeric state, causing the critical state-corruption defects (C-01/C-02 in the audit). A contract is required before any engine implementation.
- **Decision:** All mathematical work flows through the pipeline defined in `docs/mathematics/ENGINE_CONTRACT.md`: normalization → lexing → grammar validation → AST → semantic/domain/assumption validation → resource-budget validation → engine selection → computation → result verification → trace → structured result. Engines return structured states (`EXACT`, `APPROXIMATE`, `CONDITIONALLY_VALID`, `NO_SOLUTION`, `INFINITE_SOLUTIONS`, `UNDEFINED`, `INCONCLUSIVE`, `UNSUPPORTED`, `RESOURCE_LIMIT`, `CANCELLED`, `ERROR`) with assumptions, domain, precision, units, and provenance. No engine throws raw user-facing strings; no UI string parsing feeds numeric state.
- **Consequences:** P03 must implement contracts and an initial parser/evaluator with tests before UI wiring in P04. Result display formatting becomes a pure presentation adapter. Verification is explicitly separated (`VERIFIED` requires independent evidence).

## ADR-0006 — Numeric Representation Policy: No Silent Binary-Float Exactness

- **Status:** ACCEPTED DIRECTION (policy); exact engine selection PENDING P03
- **Context:** The prototype uses JavaScript double precision for all arithmetic, formats to at most 10 fraction digits, and re-parses locale-grouped strings. Examples: `2 ÷ 3 × 3` yields `2.0000000001`; `0.1 + 0.2` is silently rounded to `0.3` without indicating approximation; `tan(90°)` yields `1.633124e+16` instead of undefined.
- **Decision:**
  1. Exact integer/rational results use arbitrary-precision integer/rational arithmetic (e.g., BigInteger/BigDecimal or a reviewed arbitrary-precision library) where inputs are exact and operations are exact.
  2. Decimal inputs are captured exactly as written (e.g., `0.1` is a rational 1/10, not a binary float) where feasible, with explicit precision/rounding policy at approximate conversion.
  3. Transcendental/special functions use documented high-quality numerical algorithms with explicit precision targets, domain checks, branch rules, and error bounds where available.
  4. Approximations are never labeled exact. Display rounding is presentation-only and never mutates stored numeric state.
  5. Exact, symbolic, and approximate engines are pluggable behind contracts; complex values carry their own type or explicit refusal.
- **Consequences:** P03 defines the value model and rounding/formatting rules; P04 must not ship as a double-only engine hidden behind an "exact" label.

## ADR-0007 — Zero Paid Infrastructure, Local-First, No Telemetry

- **Status:** ACCEPTED (Director policy)
- **Context:** Non-negotiable financial and privacy constraints in the execution order.
- **Decision:** No paid backend, database, cloud compute, AI API, OCR API, Render/Neon/Railway/Vercel/Firebase paid services, AWS, Azure, or commercial SDK requiring recurring payment. Core functionality is fully offline. No ads, analytics, trackers, crash-reporting SDKs, or account system are introduced without a separately approved mission. The Android app must not request `INTERNET` permission for core functionality; network-using optional features, if ever approved, must be isolated, permission-scoped, user-initiated, and privacy-reviewed. Google Play registration fees (if publishing) are a separate unavoidable expense requiring explicit Director authorization and must not be committed in this mission.
- **Consequences:** Recognition, currency conversion, and "scientific intelligence" must be local-first; currency data cannot be represented as live without approved verified sourcing. OCR via proprietary Play-services SDKs or paid APIs requires explicit review and is not pre-approved.
- **P01 consolidation:** Detailed controls live in `docs/governance/ZERO_COST_POLICY.md` and `CI_RESOURCE_GOVERNANCE.md`. No paid GitHub security products, Actions spending, billing activation, paid AI/OCR/math APIs, model downloads, or account-wide billing changes are permitted. Google Play registration fees require separate explicit Director authorization; closed testing is not assumed to impose a mandatory fee.

## ADR-0008 — No `eval`, No Dynamic Code Execution for Mathematics

- **Status:** ACCEPTED (security policy; confirmed baseline has no eval)
- **Context:** Baseline web prototype contains no `eval`/`new Function`, which is good. Future expression parsing must retain this property.
- **Decision:** Mathematical input is untrusted text parsed by a bounded lexer/parser into a typed AST and evaluated by interpreted engines. Dynamic code generation, `Function` constructors, template evaluation, shell execution, and WebView `JavascriptInterface` exposure of the math core are prohibited. Reject excessively deep, long, or ambiguous input with structured errors.
- **Consequences:** Parser grammar and AST are versioned and fuzz-tested; resource budgets per `ENGINE_CONTRACT`.

## ADR-0009 — Resource Governance Model

- **Status:** ACCEPTED DIRECTION (policy); budget parameters PENDING P03
- **Context:** CAS operations, factorization, high-precision arithmetic, graph sampling, and solvers can consume unbounded time/memory. The legacy prototype has no input length guard (accepts 200+ digit strings) and silent timeouts that reset state.
- **Decision:** Every request carries a budget: max input characters, max tokens, max AST depth, max precision digits, max iterations, wall-clock deadline, memory soft ceiling, and cancellation token propagated to long-running loops. Violations return `RESOURCE_LIMIT` or `CANCELLED` — never a fabricated result or a crash. UI remains responsive through coroutine dispatchers and cancellation; timeout never silently clears user data. Where an engine cannot honor cancellation, it must run in an isolated worker/process with hard termination before production adoption.
- **Consequences:** P03 defines budget data structures; P07+ graphing/solvers implement sampling/iteration caps; tests include resource-exhaustion cases.

## ADR-0010 — Persistence and Privacy Boundary

- **Status:** ACCEPTED DIRECTION; persistence technology and schema PENDING P02/P04
- **Context:** Prototype uses browser `localStorage` under key `calcura-state` with no schema validation or versioning, unescaped rendering of stored results, and memory non-restoration bug.
- **Decision:** On Android use local private storage (Room/DataStore or equivalent reviewed AndroidX components) with schema versioning, migration, validation (treat stored data as untrusted), and no cloud sync by default. History retention is capped and user-clearable. No sensitive data collection. Backups follow Android data-extraction rules (explicitly configured; secrets/signing material never stored). Logging must not contain user expressions at info level and no analytics.
- **Consequences:** P02 establishes storage contracts; P04 implements history settings; P10 may add local-only learning preferences/progress under the same validated local boundary, with no account/cloud sync and child-privacy review before release.

## ADR-0011 — Git Initialization and Private Repository Publication

- **Status:** EXECUTED under Director order CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01); publication verification recorded in continuity/report
- **Context:** At P00 the workspace was not a Git repository and publication was prohibited. Mission 02 explicitly authorized local Git initialization, a preserved baseline, and creation of one private GitHub repository under the verified Director account `mohamedelsayedarmy95`.
- **Decision:**
  1. Initialize local Git on branch `main` with project-local identity/configuration only; no global Git config changes; no open-source license added without further authorization.
  2. Preserve the four legacy files byte-for-byte; `.gitattributes` marks them `-text`; `.gitignore` excludes build caches, IDE/machine settings, `local.properties`, signing keys, env secrets, temp/device logs, Python/Node caches, and SDK/emulator artifacts without hiding sources, wrappers, lockfiles, or meaningful docs.
  3. Commit atomic history: baseline preserving legacy files + P00 foundation docs, then distinct governance commit(s) for Mission 02.
  4. Create only the private repository `SuperPower-Calculator` under `mohamedelsayedarmy95`; add sanitized `origin` without embedded credentials; verify local and remote `main` match after ordinary non-force push.
  5. Disable repository-level Actions where permissions allow, use no workflow files, trigger no Actions runs, and touch no other repository/account settings. No Pages, webhooks, deploy keys, repository secrets, extra apps/integrations, paid security products, or extra branches/PRs.
  6. Future Architecture Authority corrections are synchronized only by `docs/governance/REPOSITORY_SYNCHRONIZATION_POLICY.md` (pre-sync verification, fast-forward-only, stop on divergence; no force push/reset/rebase/clean/automatic stash).
- **Consequences:** Baseline commit `0ab56143cccc8a0ae09fcb85587c49229f2dbe36` exists before governance changes. Exact governance and checkpoint commits, remote URL, Actions state, and verification results are recorded in `docs/continuity/CALCULATOR_CONTINUE_CHAT.md` §L/§Q and the Mission 02 report without attempting to embed a commit's own future SHA.

## ADR-0012 — Dependency, License, and Supply-Chain Gate

- **Status:** ACCEPTED (policy); candidate approvals PENDING; no dependency installed in P00 or P01
- **Context:** Candidate math libraries have differing licenses and transitive effects; no licenses were verified from authoritative sources in P00/P01.
- **Decision:** No dependency is installed or approved in P00. Candidate register in `docs/dependencies/DEPENDENCY_AND_LICENSE_REGISTER.md` lists purpose, verification status, and constraints. Before adoption: verify license from upstream text, record transitive dependencies and notices, verify signatures/checksums where feasible (Gradle dependency verification), pin versions with lockfiles, maintain SBOM, and assess CVEs. Copyleft/proprietary candidates need explicit Director legal/distribution decision. JVM platform classes (`BigInteger`/`BigDecimal`) are the only obvious standard-library options and still require target-runtime confirmation at P02/P03.
- **Consequences:** P03 may start with pure Kotlin/JVM custom bounded rational/big-decimal adapters or standard library only; external libraries wait for verification.

## ADR-0013 — Import/Export and Untrusted Content Policy

- **Status:** ACCEPTED DIRECTION (P10–P11 implementation details pending)
- **Context:** Future notebooks, import/export, and possible camera recognition introduce untrusted files/images.
- **Decision:** All file/URI input is treated as untrusted: size limits, content-type/format sniffing, bounded parsing, no path traversal, no execution of serialized code, no embedded HTML rendering without sanitization. Exports use explicit versioned formats (documented schema) with validation on import. Recognition runs locally only.
- **Consequences:** P10/P11 must specify formats and security tests before enabling.

## ADR-0014 — Verification and Independent Oracles

- **Status:** ACCEPTED DIRECTION (oracle tooling not installed; each candidate requires P02/P03 license and environment approval)
- **Context:** Self-referential tests cannot validate math correctness. Development-time oracles are permitted only under their licenses and without runtime/paid dependency.
- **Decision:** Build a verification harness with hand-derived cases, known mathematical identities, differential testing against independent development-time tools (e.g., SymPy/mpmath used only if license and environment permit, never as mandatory Android runtime), property-based tests, metamorphic tests, and fuzzing for parser/resource safety. Oracles remain out of the release APK unless individually approved. No claim of "formal proof" without an actual formal method.
- **Consequences:** P03 defines test fixtures; each scientific feature declares its oracle, tolerance, and assumptions.

## ADR-0015 — Branding and Legacy Asset Status

- **Status:** DECIDED under Director order CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)
- **Context:** Legacy HTML uses "Calcura | Premium Calculator" and "Precision Engine". No trademark clearance exists; "Precision Engine" overclaims the legacy binary-double implementation.
- **Decision:**
  1. Product working identity is **SUPERPOWER CALCULATOR**, vision **“Calculate. Understand. Learn. Teach. Discover.”** No trademark, uniqueness, or global-leadership claim is made.
  2. "Calcura" identifies the legacy prototype only; "Precision Engine" / "Premium" claims are not carried forward without evidence.
  3. The four legacy files are preserved byte-for-byte and classified **LEGACY REFERENCE PROTOTYPE — NON-PRODUCTION — NOT RELEASE QUALIFIED**; they must not be deployed, enabled on GitHub Pages, or represented as the product. README carries the warning.
- **Consequences:** Reuse only audited design/interaction ideas in native Compose after P04 approval; marketing copy remains evidence-gated.

---

## ADR-0016 — Intelligent Tutor and Adaptive Experience as First-Class Pillars

- **Status:** ACCEPTED DIRECTION (Director order Mission 02); phase-gated implementation P06/P10/P11
- **Context:** SUPERPOWER CALCULATOR is intended as both a scientific calculator and an intelligent tutor. Explanations must be mathematically truthful and come from actual engine transformations, not invented prose or external AI services.
- **Decision:**
  1. Adopt the educational pipeline `Mathematical Kernel → Problem Classification → Solution Strategy → Structured Mathematical Derivation → Verification Engine → Educational Explanation Engine → Adaptive Presentation`.
  2. Every transformation carries input, output, rule, conditions, assumptions, verification status, and limitations. Derivations come from real solving; unsupported traces are labeled honestly; numeric sampling is never called proof.
  3. Tutor/learning workspace and presentation modes are planned: Quick Answer, Step-by-Step, Deep Explanation, Interactive Teacher, Hint Mode, Check My Solution, Multiple Methods, Visual Learning, Practice Mode, Exam Practice Mode; large expandable/full-screen solution area, scrollable timeline, structured notation, expandable rule-linked steps, reasons, rule references, assumptions/conditions, verification, alternative methods, graphs, student-entered steps, local practice generation, English/Arabic explanations.
  4. Experience is configured by three independent dimensions: user profile (Everyday, Student, Teacher, University, Engineer, Scientist, Programmer, Custom), academic level (Elementary, Preparatory/Middle, Secondary, Undergraduate, Postgraduate, Advanced, Custom), and explanation preference L0–L6.
  5. Same input/mathematical context yields the same mathematical result across profiles/levels; concise presentations never omit essential conditions, uncertainty, or safety limitations. Profiles are not security roles.
  6. Teacher Mode and Student Mode are planned presentation/interaction configurations, not separate engines. Learning progress/preferences stay local-only; no accounts, trackers, telemetry, or external AI APIs. Child privacy and Google Play audience requirements must be evaluated before any student-facing release.
  7. Scientific intelligence is deterministic/local only; no DeepSeek/Nemotron/other LLM or AI model is bundled or downloaded; unrestricted conversational capability is never advertised without implementation and qualification.
- **Consequences:** Detailed design lives in `docs/architecture/INTELLIGENT_TUTOR_ARCHITECTURE.md` and `ADAPTIVE_EXPERIENCE_ARCHITECTURE.md`; trace contract extends `docs/mathematics/ENGINE_CONTRACT.md`; capacities are `PLANNED` in `FEATURE_REGISTRY.md` (F-126+) and mapped to P06/P10/P11 in `MASTER_ROADMAP.md`. No implementation is authorized by this ADR.

## ADR-0017 — Repository Governance, Local-First CI, and Device-First Toolchain Conservation

- **Status:** ACCEPTED / EXECUTED under Director order Mission 02 (P01)
- **Context:** The project must preserve legacy evidence, keep costs at zero, protect limited C: space and shared toolchains, avoid accidental CI consumption, and establish truthful verification.
- **Decision:**
  1. Repository governance follows `GITHUB_ENGINEERING_POLICY.md`: private single repository, `main` only for normal publication, atomic commits, correction handoffs from GPT-6.2 carrying exact SHAs/scope/root causes/evidence/risks/next mission, no force push/history rewrite/reset/clean/automatic stash, no secrets/signing keys.
  2. CI follows `CI_RESOURCE_GOVERNANCE.md`: no workflow files or Actions runs in P01; repository-level Actions disabled where permitted and verified; future CI only via explicitly approved manual/batched manual-dispatch jobs with least privilege, pinned actions, timeouts, concurrency control, sparse caching/retention, and zero unauthorized spending.
  3. Toolchain/storage follows `STORAGE_AND_TOOLCHAIN_POLICY.md`: reuse existing JDK 17.0.18, Android SDK `D:\Development\Android\Sdk`, Android Studio 2025.3.4, cached Gradle 9.4.1; no emulators, AVDs, system images, duplicate tools, large AI models, extra clones/worktrees, Docker/WSL, or shared-cache changes; measure C:/D: free space.
  4. Runtime qualification is physical-device-first over USB/ADB per `PHYSICAL_DEVICE_TESTING_POLICY.md`; pure Kotlin/JVM logic is tested locally; no claim of universal Android compatibility from one device.
  5. Governance standards in `ANTI_VIBE_CODING_POLICY.md`, `HUMAN_GRADE_ENGINEERING_STANDARD.md`, `CLEAN_CODE_STANDARD.md`, `ARCHITECTURE_INTEGRITY_POLICY.md`, `TECHNICAL_DEBT_POLICY.md`, `ZERO_FAKE_FEATURES_POLICY.md`, and `ZERO_COST_POLICY.md` govern future code and evidence; documentation alone is not enforcement and future code requires automated and independent checks.
- **Consequences:** P02 must verify toolchain compatibility and foundation hygiene before any product code; P01 evidence (Git state, Actions verification, disk measurements) is recorded in continuity and the Mission 02 report.

## ADR-0018 — P02 Provisional Application Identity and Offline-Verified Foundation Toolchain

- **Status:** PROPOSED (pre-implementation decision record, 2026-12-19; provisional until Director / Architecture Authority ratification after independent review)
- **Context:** Mission 03 (`CAL-SOVEREIGN-ANDROID-FOUNDATION-03`) authorizes the smallest native Kotlin/Compose `:app` foundation. No application identifier existed. Storage/toolchain policy requires reuse of existing cached tools without downloads, duplicate installations, or shared-cache edits. A bounded pre-build offline probe showed that the preferred current stack (cached Gradle 9.4.1 + AGP 9.2.1 + built-in Kotlin 2.2.10) fails compilation offline because `org.jetbrains.kotlin:kotlin-build-tools-impl:2.2.10` is not in the existing cache; downloading it would require separate Director authorization. A complete stable stack is already cached: Gradle 8.9, AGP 8.7.3, Kotlin 2.1.0 (Kotlin Android plugin + Compose compiler plugin 2.1.0), Compose BOM `2024.12.01` (Compose 1.7.6, Material3 1.3.1), `activity-compose` 1.9.3, and JUnit 4.13.2.
- **Decision (provisional; recorded before any application source was created):**
  1. Proposed provisional `applicationId` and `namespace`: **`com.superpowercalculator.app`**. No domain ownership, trademark, uniqueness, or Google Play identity/availability claim is made. Final identifier ratification belongs to the Director.
  2. Foundation build stack for this mission: JDK 17.0.18 (Temurin), cached Gradle 8.9 via pinned wrapper, AGP 8.7.3, Kotlin 2.1.0, Compose compiler plugin 2.1.0, Compose BOM `2024.12.01`, `activity-compose` 1.9.3, JUnit 4.13.2 (test only); `compileSdk 35`, `targetSdk 35` (AGP 8.7 maximum API level), `minSdk 24`, `versionCode 1`, `versionName 0.1.0`. Official Play target-API guidance (new apps/updates require API 36+ from 2026-08-31) is recorded; this targetSdk 35 foundation is **not release/Play eligible** and requires a separately authorized toolchain upgrade before release.
  3. Single `:app` module only; no speculative or empty modules. Minimal Compose screen states the working application name and an honest foundation status only.
- **Consequences:** Identifier, versions, and API levels remain provisional pending independent review and Director ratification. Offline artifact completeness, dependency verification/locking, and supply-chain verification must pass before commit; a missing cached artifact on this stack stops the build rather than triggering a download.

---

## ADR-0019 — P02 Execution Evidence: Supply-Chain Verification, Security Baseline, Tests, Physical Device

- **Status:** PARTIAL — executor evidence recorded 2026-12-19; independent review identifies open P02 closure requirements (see continuity Q.5).
- **Context:** P02 foundation implementation exists. Offline build, tests and device smoke are executor-reported; durable manifest, signature and per-artifact trust evidence is incomplete. Independent closure is pending.
- **Decisions (evidence-based, recorded after execution):**

  1. **Supply-chain verification:** 598 verification metadata entries generated; 590 PASS against authoritative checksums (Google Maven SHA-256 for AndroidX/AGP, Maven Central SHA-1 for JUnit/Kotlin stdlib, Gradle Plugin Portal SHA-1 for Kotlin plugins). 8 transitive Kotlin 1.9.20 artifacts (`kotlin-stdlib`, `kotlin-stdlib-jdk7`, `kotlin-stdlib-jdk8`, `kotlin-reflect` at 1.9.20 — 4 jars + 4 poms) lack official `.sha256`/`.sha1` endpoints on Maven Central (404); recorded as `NO_OFFICIAL_CHECKSUM` limitation. No dependency weakened verification to pass.

  2. **Security baseline (original executor report; actual merged/packaged manifest evidence and backup requalification pending):** Merged manifest (via `aapt2 dump badging` / logcat evidence) confirms: zero `INTERNET` or dangerous permissions; single exported component `MainActivity` with MAIN/LAUNCHER intent-filter; `allowBackup="false"`; `dataExtractionRules` + `fullBackupContent` excluding all domains (root, file, database, sharedpref, external); `usesCleartextTraffic="false"`; `supportsRtl="true"`; no network security config; no debuggable flag in manifest; debug signing only via pre-existing `~/.android/debug.keystore`. No analytics, tracking, ads, remote config, accounts, secrets, custom crypto, background services, or deep links.

  3. **Test results:** 13 JVM tests executed, 13 passed, 0 failed.
     - `BuildConfigContractTest` (3): applicationId, versionCode/versionName, debuggable debug variant.
     - `ManifestContractTest` (3): no permissions/services/receivers/providers/deep-links; single exported launcher activity; conservative platform defaults.
     - `ResourceAndThemeContractTest` (7): string resources match truthful foundation copy; manifest resource references resolve; launch window background colors match Compose palette; WCAG AA contrast >= 4.5 for all 5 light-theme pairs and 5 dark-theme pairs; dataExtractionRules and legacy backupRules exclude all domains with no includes.

  4. **Lint results:** 0 errors, 2 warnings.
     - `OldTargetApi`: targetSdk 35 (AGP 8.7 max) — documented technical debt; Play requires API 36+ for new apps from 2026-08-31.
     - `MissingApplicationIcon`: no `android:icon` set — documented debt; foundation uses platform default.

  5. **Physical device smoke (HONOR JSN-L22, API 29, arm64-v8a, patch 2020-08-01):**
     - APK SHA-256: `5D1E197FA4FE2AACA403D8723274B653D1A45E6F61CFB152C0C013AABDDED537` (9,129,008 bytes)
     - Installation: SUCCESS (Streamed Install)
     - Launch: `am start -n com.superpowercalculator.app/.MainActivity` → ActivityRecord state=RESUMED confirmed via logcat (`ActivityTaskManager: Make invisible? ... state=RESUMED`)
     - Background/resume: Home intent brings launcher front; re-launch brings app task front (TaskRecord persists)
     - Orientation: system rotation settings modified; activity remains in task
     - Logs: No CRASH, FATAL, AndroidRuntime exceptions for package

- **Consequences:** Foundation source exists; P02 qualification remains PARTIAL. Toolchain, identifier, and API levels remain provisional pending Director/Architecture Authority ratification. Release eligibility NOT MET — requires an API 36+ compatible toolchain (AGP 8.9.1 minimum for API 36) upgrade (separate mission). Technical debt recorded: targetSdk 35, missing launcher icon, build-tool OSV advisories, and offline `<verify-signatures>false</verify-signatures>`. All evidence recorded in continuity and mission reports.
- **Mission 04 (`CAL-SOVEREIGN-ANDROID-FOUNDATION-CLOSURE-04`) reconciliation addendum (2026-12-19):**
  - **Backup exclusion:** Verified all 9 Android Auto Backup domains (including `device_root`, `device_file`, `device_database`, `device_sharedpref`) in source XML, `ResourceAndThemeContractTest`, and compiled APK binary XML (`aapt2 dump xmltree`).
  - **Effective manifest allowlist:** Audited actual merged debug manifest (`debuggable="true"`), merged release manifest (`debuggable` absent), and packaged debug APK manifest (`aapt2 dump xmltree`). Explicitly documented and allowlisted dependency-contributed `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (`signature`, `androidx.core:1.13.1`), `CoreComponentFactory`, `androidx.startup.InitializationProvider` (`exported="false"`, 3 allowlisted initializers), and `androidx.profileinstaller.ProfileInstallReceiver` (`exported="true"`, restricted by `android.permission.DUMP`). Added `EffectiveManifestSecurityContract` + `MergedManifestSecurityContractTest` (10 tests including 8 negative fixtures) wired to merged debug/release manifest tasks.
  - **Explicit APK signing:** Verified rebuilt clean debug APK (`8,709,870` bytes, SHA-256 `00B3D3A41F8CAD877B36D2B74C08B2F7A8991B3588B322F41617BFABE0F5E7DA`) with `apksigner verify --verbose --print-certs` (exit 0, APK Signature Scheme v2, `CN=Android Debug` RSA-2048). Release signing not qualified.
  - **Supply chain, licenses, advisories, JavaPoet:** Reconciled 598/598 artifacts across 354 components (328 upstream SHA-256, 21 cryptographic PGP `VALIDSIG` including all 8 Kotlin 1.9.20 artifacts under JetBrains `Kotlin Release` key `2FBA29D08D2E25EE84C132C30729A0AFF8999A87`, 249 upstream SHA-1 + local SHA-256). All 81 shipped runtime components declare Apache-2.0 with 0 OSV advisories; 16 build-tool-only OSV advisories recorded for upgrade tracking. Retained buildscript `javapoet:1.13.0` override for offline AGP 8.7.3 compatibility (to remove on authorized AGP upgrade).
  - **API 36 read-only inventory:** Confirmed no complete API 36-compatible AGP stack (`>= 8.9.1`) is cached offline (`gradle-8.11.1`/`8.13` missing; AGP `8.10.1`/`8.12.0`/`9.2.1` incomplete). API 35 remains internal-only.
  - **Remaining closure gap:** Physical USB device smoke of the rebuilt corrected debug APK (`00B3D3A4...`) is `BLOCKED` / `NOT RUN` (no authorized USB device connected during Mission 04), and original pre-Mission-03 device rotation settings remain `UNKNOWN`. Therefore P02 remains **`PARTIAL`**.

---

## ADR-0020 — P03 Exact Kernel

- **Status:** IMPLEMENTED under Director authorization of Mission 06 v3.0.1 (decisions D-01–D-53 ratified there); executor evidence, independent acceptance pending.
- **Context:** ADR-0005, ADR-0006 and ADR-0009 left the value model, engine and budget parameters to P03.
- **Decision:**
  1. Three pure-JVM modules: `:math:contracts`, `:math:parser`, `:math:engine-exact`. No Android types and no third-party runtime library beyond the Kotlin standard library. The Kotlin JVM plugin is applied versionless, reusing the already pinned plugin artifact (D-44).
  2. `Rational` is a final, non-data class over `BigInteger`: coprime components, positive denominator, at most 8192 bits each, constructed only through validating factories.
  3. A hand-written lexer and iterative shunting-yard parser (grammar `P03-EBNF-1`); no recursion proportional to input.
  4. `ExactEngine` is the single computation path. Budgets are hard maxima that callers may only lower.
  5. Verification restates each operation by a second route and is labelled with what it shares (parsed tree, `BigInteger`).
  6. Traces are built only from recorded execution events and are complete or absent.
- **Consequences:** Semantics and limits are recorded in `ENGINE_CONTRACT.md` §12. Approximate arithmetic, functions, constants, angle modes, scientific notation, implicit multiplication, Arabic-Indic input and an n-ary tree are deferred (`MASTER_ROADMAP.md`). The fuzzing consequence of ADR-0008/ADR-0014 is met only by a seeded robustness test, not by coverage-guided fuzzing.

- **Amendment (closure 06A, ratified by the Director's launch):** each request has a logical workspace budget of 16,777,216 byte-equivalent units, and each `ExactEngine` admits at most two evaluations without queueing. Full-expression `VERIFIED_EXACT` requires a source-correspondence check separate from the parser. P04 must own a single admission boundary for its calculation session.

---

## ADR-0021 — P04 First-Slice Module Boundary, Design System, and In-Memory Session Ownership

- **Status:** IMPLEMENTED under Director authorization of `CAL-P04-NEON-IMPLEMENTATION-07B` (2026-12-20); host-JVM evidence recorded, independent source acceptance and physical-device qualification pending.
- **Context:** ADR-0004 and `docs/design/P04-NEON-EXPERIENCE-SPEC.md` §6 proposed introducing `:core:designsystem` for genuine first-slice callers while keeping calculator presentation, session control, and engine adaptation in `:app` until a second real feature justifies further extraction, and keeping the first slice strictly in-memory with zero persistence.
- **Decision:**
  1. Introduce `:core:designsystem` as an Android library module owning Instrument visual tokens (`CalculatorTokens.kt`), theming (`CalculatorTheme.kt`), and reusable accessible controls (`CalculatorControls.kt`). It has zero mathematical, business-string, navigation, or persistence dependencies.
  2. Apply `com.android.library`, `org.jetbrains.kotlin.android`, and `org.jetbrains.kotlin.plugin.compose` imperatively in `core/designsystem/build.gradle.kts`, reusing the already-pinned AGP `8.7.3` and KGP `2.1.0` root buildscript artifacts with zero new external dependencies or `gradle/verification-metadata.xml` edits, enforced by Director-authorized targeted `core/designsystem/gradle.lockfile` (100/100 coordinates already in the pinned `:app` closure).
  3. Keep `CalculatorScreen`, `CalculationSessionController`, `ExactEngineAdapter`, `ExpressionEdit`, `ResultPresentation`, `CalculatorUiText`, and `CalculatorViewModel` inside `:app`, linking `:core:designsystem`, `:math:contracts`, and `:math:engine-exact` (never `:math:parser` directly).
  4. Own one `ExactEngine` and one two-worker `BoundedCalculationExecutor` (`SynchronousQueue`, `AbortPolicy`, zero queue) per `CalculatorViewModel` session, serialized on main via 5-field `(sessionId, hostEpoch, revision, requestId, sourceId)` latest-wins publication. Store no expression, result, or clipboard payload in `SavedStateHandle`, `Bundle`, `SharedPreferences`, or disk.
- **Consequences:** Single source of truth for Instrument design tokens ready for future features without premature module explosion; clean process-death empty state and zero backup/privacy regression. Durable history, undo/redo, Ans/memory/variables, and localized Arabic-Indic input (F-141) remain separately gated follow-ups under ADR-0010.

---

## ADR-0022 — Opt-in Local History Ownership and Historical Trust

- **Status:** PROPOSED; implemented at source on candidate `engineering/p04-direct-batch-01`, independent and runtime qualification pending. Extends ADR-0010/0021 for optional saved history only.
- **Context:** Prevent stale calculations resurrecting deleted records, avoid multiple writers across host recreation, and keep untrusted historical values separate from current mathematical authority.
- **Decision:** Separate session and saved histories, each capped at 100. Valid empty schema-1 file = opt-in; absent file = off. One process-lifetime history IO owner with application context and bounded worker/pending queue; Activity ViewModel owns calculation session. Capture admission epoch at math dispatch and original store snapshot token per IO operation; control/failure rotates epoch, busy/stale actions rejected. UUID on IO worker, bounded collision retries, exact readback, explicit confirmed clear/disable, failure-visible no auto retry. No backup, no new permission, no automatic retroactive save. Saved record is untrusted provenance; restore expression/options only and evaluate freshly.
- **Alternatives rejected/deferred:** global calculator singleton; per-Activity independent file writers; always-on saving; unbounded asynchronous commands; restoring a live checked result from disk; formatted-string storage as operand authority; new Room/DataStore graph before justified qualification.
- **Consequences:** no new dependencies, no crypto implementation or authenticated/encrypted/power-loss guarantee; pending data may be lost on process death; explicit UX and distinct retention limits. Host-JVM, Android IO/restart/fault, UI/accessibility and independent review still required. Structured operands separately gated. See [05 report](../reports/CAL-P04-GITHUB-DIRECT-ENGINEERING-05-REPORT.md), source `ca8b971c62f4f3d15362b3376e98cba930c5381e`.

---

**05-FINAL proposed refinement (2026-12-20):** Nemotron required changes on 05 for H02/H03. Source `7ce0afb9cd7c760a34417e617f68db270727d3e4` adds a worker settlement mailbox, pre-armed main-loop observer and immediate delivery, no release of running IO on ambiguous submit/delivery failure, and one final trim/prune per pending batch (at most 200 staged records). No main-loop termination or hung IO recovery claim. Seven new regression methods NOT RUN; see [05-FINAL report](../reports/CAL-P04-GITHUB-DIRECT-ENGINEERING-05-FINAL-REPORT.md). ADR-0022 remains PROPOSED.

---

**Batch 03 evidence update:** Muse focused source PASS; DeepSeek independent host-JVM/lint PASS (983 cases) at `3a2dd75d79c3915a7b3027f44b6e5d68be2013c3` / `4cde111718b4bd6f753147d1e3ba82347bcc6f26`. See [Batch 03](../reports/CAL-P04-DIRECT-BATCH-03-LOCAL-QUALIFICATION.md). Android IO/lifecycle/device pending; ADR-0022 remains PROPOSED pending required ratification and runtime gates.

---

## ADR-0023 — Structured Exact Operand Reuse (P04)

- **Status:** ACCEPTED DIRECTION for 06B contract; 06C Director §10.2 ratified, Batch 06 reported 1076 PASS; Muse Spark focused W01–W03 source ACCEPTED at `49c4068a7f5b308001f8d313e5ee93fc983ecbfd`, Batch 07 reported/reconciled 1082 PASS and publication independently ACCEPTED at `feb62fa73b383e5462dbe9637f454c0147b11c2d` under D-46 (historical missing renewal record retained). R2/R3 remain binding. 06D architecture independently ACCEPTED WITH PRECISE IMPLEMENTATION CONDITIONS at b4051d17, Director ratified D-1–D-11 (D-11 Alternative A) and C-01–C-11 on 2026-12-23; [ratified specification](P04-06D-EXACT-MEMORY-AND-VARIABLES-SPEC.md) and parent §§3/10.2/10.3 govern the implementation. The 06D source candidate is `ee6307b083a43d4a38a7bfea0bafbb0eb300c621` / `870c77e3f4cb021615c227f5ac2af857d24b9c56`: IMPLEMENTED IN SOURCE / NOT RUN, independent source review pending. [Implementation report](../reports/CAL-P04-06D-INTEGRATED-IMPLEMENTATION-REPORT.md). No full product acceptance. [Focused review](../reports/CAL-P04-06C-FOCUSED-WARNING-CLOSURE-01-INDEPENDENT-REVIEW.md).
- **Context:** Existing P03 source correspondence, verifier, literal limits, five-field identity and schema-1 history reject names and cannot safely reparse long displayed values. Global CURRENT version change would block existing saved literal records.
- **Proposed decision:** Separate bound profile/version tuple; fixed typed Ans/Mem/A–Z slots; immutable captured exact Rational premises with bounded provenance; reference AST leaf resolved from snapshot, independently matched to source and independently checked relative to captured input; version-specific verification scope/labels, existing budgets and single engine. Literal P03 and schema 1 remain valid. Explicit trace availability, session-only bound-history disclosure and separately gated durable schema 2; no historical value promoted to live authority. See [06A contract](../mathematics/P04-STRUCTURED-EXACT-OPERAND-CONTRACT.md) for full semantics and falsification matrix.
- **Alternatives rejected:** formatted-string substitution, hidden expansion, caller-provided AST, second engine/app arithmetic, global version bump with incompatible history, transitive checked claims, unbounded origin graph.
- **Consequences:** 06B engine contract before 06C Ans and 06D memory/variables. Independent review and guarded local qualification at coherent source boundary; actual device and durable bound-history gates separate. No new dependencies or module, no UI exposure before qualified engine. P04 PARTIAL, release NO-GO.

---

## ADR-0024 — Sovereign Brand Identity Assets and Bounded Native Startup Intro (P04)

- **Status:** IMPLEMENTED IN SOURCE / `NOT RUN` under `CAL-SOVEREIGN-BRAND-IDENTITY-INTEGRATION-01` (2026-12-23, commits `0d8e8008e1768275c6ae55fe2c98e6f09914a827` and `25ed42b13171b5ae6be4e03267f6cbde1600c972`); independent source review and Android/device qualification pending.
- **Context:** Integrate the Director-approved visual identity, adaptive/monochrome/legacy launcher icons, and VeloraFrame Studio portrait/landscape motion intro MP4s into the existing single-`MainActivity` Jetpack Compose application with zero new Gradle dependencies, zero new permissions, preserved Instrument light/dark palette contracts, and zero mutation of frozen Opus 06D mathematical/controller authority.
- **Decision:**
  1. Relocate the approved master logo (`docs/design/assets/branding/superpower-calculator-logo-master.png`) and derived `512×512` Play store icon outside packaged Android resources; package only the approved portrait/landscape MP4s (`res/raw/`, `res/raw-land/`), matching static final frames (`res/drawable-nodpi/`, `res/drawable-land-nodpi/`), 5-density legacy/foreground mipmaps, API 26 adaptive icon XMLs, API 33 monochrome vector silhouette, `#040B1A` `brand_surface`, and API 31+ splash themes (`values-v31/themes.xml`, `values-night-v31/themes.xml`), keeping total runtime branding payload at `3,233,684` B (`3.084 MiB`).
  2. Preserve the existing single-`MainActivity` architecture (no separate splash Activity, no AndroidX SplashScreen dependency, no Media3/ExoPlayer, no WebView). Layer `BrandIntroOverlay` over the already-initialized `CalculatorRoute` without owning or recreating `CalculatorViewModel` state.
  3. Gate cold-launch video admission through a narrowly scoped process-lifetime `AtomicBoolean` (`ProcessIntroAdmission`) that admits only fresh launches without saved state or reduced motion, never replaying on warm returns, recreation, rotation, or configuration changes.
  4. Playback uses native platform `MediaPlayer` + `TextureView` + `AssetFileDescriptor` (`prepareAsync()`, centered aspect-preserving `Matrix` fit, `#040B1A` backdrop, LTR artwork lock in RTL locales), governed by pure-JVM `IntroSessionStateMachine` with monotonic `350 ms` preparation and `4,000 ms` absolute deadlines, generation-token callback filtering, immediate Skip/Back dismissal, and single idempotent resource release.
- **Alternatives rejected:** separate splash Activity, timer-blocked splash screen, Media3/ExoPlayer dependency, WebView/Remotion runtime porting, durable SharedPreferences intro suppression, re-encoding approved MP4s, mutating Instrument `window_background` light/dark canvas tokens.
- **Consequences:** Zero new dependencies, zero new permissions, preserved Opus 06D functional source and `onStop()` retirement contract, and deterministic pure-JVM regression coverage (`B-01..B-20`). Compilation, lint (`MissingApplicationIcon` clearance), native hardware decoding, launcher icon rendering, RTL/TalkBack, and APK delta remain `NOT RUN` until separate qualification. See [brand identity report](../reports/CAL-SOVEREIGN-BRAND-IDENTITY-INTEGRATION-01-REPORT.md).
- **Defect-closure hardening (`CAL-P04-INTEGRATED-DEFECT-CLOSURE-01`, 2026-12-23, frozen source `122584eab1b4f9aac56a364845227947ce2ccdb4`):** Following Claude Sonnet 5.6's read-only independent review and GPT-6.2 adjudication, hardened (1) failure-atomic native media acquisition and best-effort partial cleanup (`acquireAndPrepareIntroMedia` / `releaseMediaResourcesBestEffort`, B-F02), (2) exclusive pointer/keyboard/focus/semantics/callback isolation (`StartupInteractionHost`, `clearAndSetSemantics`, `onPreviewKeyEvent`, `PointerEventPass.Initial`, B-F01), (3) unified `IntroStage.HANDING_OFF` clamping natural-completion fade strictly within the single `4,000 ms` monotonic deadline (B-F03), and (4) defensive type-boundary immutability on `CalculationHistoryEntry.capturedValues` (A-F01). OpenAI Codex GPT-6's focused independent review subsequently closed B-F02 and B-F05 at source scope (alongside accepted A-F01 production code) and rejected the candidate for local qualification on four remaining defects (FC-01..FC-04). See [defect closure report](../reports/CAL-P04-INTEGRATED-DEFECT-CLOSURE-01-REPORT.md).
- **Final bounded defect closure (`CAL-P04-INTEGRATED-DEFECT-FINAL-CLOSURE-02`, 2026-12-24, frozen source `148322a0138007501df53c7fc3244970615f5eee`):** Preserving B-F02 (`IntroPlayback.kt`), B-F05, and A-F01 production code untouched, closed FC-01 (retire media callback authority and transition to `HANDING_OFF` before `releaseResourceOnce()` with post-cleanup ownership/stage/token/budget revalidation), FC-02 (`skipControlVisible` across all obstructive stages, shared `resolveIntroKeyAction` / `resolveIntroFocusAcquisitionDisposition`, `.focusable()` + `onFocusChanged` with immediate focus-failure dismissal, explicit KeyUp handling for Enter/NumPadEnter/Space/D-pad Center/Escape with Back/Volume passthrough, and bounded `MainActivity.dispatchKeyEvent`), FC-03 (`MainActivity.kt` `onRecallHistory` preserving returned `Boolean` via `dispatchCalculatorActionOrDefault(defaultValue = false)`), and FC-04 (legitimate `ContextualView.HISTORY` admission in frozen-replay test setup). All additions remain `NOT RUN`. See [final bounded defect closure report](../reports/CAL-P04-INTEGRATED-DEFECT-FINAL-CLOSURE-02-REPORT.md).
- **Bounded Batch 08 lint correction (`CAL-P04-B08-FOCUSED-LINT-CORRECTION-01`, 2026-12-24, frozen source `6902b911b1cc0e1e1a2d8d272f11aa97eb24612e`):** Following Batch 08 Debug lint failure (`3` `RestrictedApi` errors on `ComponentActivity.dispatchKeyEvent` and `2` `MonochromeLauncherIcon` warnings on v26 adaptive icons), replaced `MainActivity.dispatchKeyEvent` with a non-inner Activity-owned `Window.Callback` adapter (`IntroWindowCallbackAdapter` + `IntroWindowCallbackController`) over the public `Window.setCallback` contract (explicitly delegating all 25 platform methods, unconditionally forwarding API 24 `onProvideKeyboardShortcuts`, guarding API 26 `onPointerCaptureChanged` with `Build.VERSION.SDK_INT >= Build.VERSION_CODES.O` to preserve `minSdk 24`, fail-open dismissal on unavailable/rejected slot, non-clobbering restoration, and reference clearing on settlement/`onStop`/`onDestroy`), and added `<monochrome android:drawable="@drawable/ic_launcher_monochrome" />` to both `mipmap-anydpi-v26` launcher XMLs (payload `3,233,826` B, v33 and PNG variants preserved). Zero lint suppressions or dependency changes; compilation, lint, and tests remain `NOT RUN`. Clarification (`CAL-P04-B08C-F01-FINAL-TEST-CLOSURE`, `7dcece61712f335d47f39f00ebef72380d0e8ad2`): `IntroWindowCallbackAdapter` indirectly retains the original `Activity` through `originalCallback` (production comments intentionally unmodified), and structural regression assertions do not establish Android runtime behavior. See [bounded lint-correction report](../reports/CAL-P04-B08-FOCUSED-LINT-CORRECTION-01-REPORT.md) and [final test-closure report](../reports/CAL-P04-B08C-F01-FINAL-TEST-CLOSURE-REPORT.md).

---

## ADR-0025 — Editable History, Durable Exact Premises, and Arabic-Indic Digits (P04)

- **Status:** IMPLEMENTED IN SOURCE / `NOT RUN` under `CAL-P04-SOVEREIGN-INTEGRATED-CLOSURE-01` (2026-12-24, `9e59744dd2a0e16db32c7fc8ee47063094304653` / `ccb53146329146a76e29d4b29769414db278781e`). Independent source review and qualification pending.
- **Context:** Three P04 capabilities had been deferred: editing a past calculation, saving calculations that use named values, and typing Arabic-Indic digits. Each could break a rule already accepted: history must not become live authority, schema-1 files must keep their meaning, and a published version tuple must not start accepting new input.
- **Decision:**
  1. Offer two separate actions on a past calculation. *Recall* replays the captured values. *Edit* opens a new draft that uses live values. Neither changes the record.
  2. Add schema 2 beside schema 1 in the same private file and store. It holds the exact values an expression named, with a bounded description of their origin. Everything read from it is untrusted. A new opt-in uses schema 2; an enabled schema-1 file changes only through a confirmed upgrade.
  3. Give saved premises their own origin kind, `HISTORICAL_UNTRUSTED`, which can never claim an earlier check or enter the live bank.
  4. Accept U+0660–U+0669 only through two new version tuples. The raw text is kept everywhere, and the verifier reads the digits itself.
  5. Draw expressions that contain these digits with a left-to-right override. Unicode layout would otherwise show `١٢−٣` as three minus twelve. The override exists only in drawn text.
- **Alternatives rejected:** changing `CURRENT` or `BOUND`, which would relabel stored results; converting digits before parsing, which would hide a wrong mapping from the verifier; a second history file, which would give one history two owners; migrating on load; storing the whole value bank; Java or polymorphic serialization; treating the SHA-256 trailer as proof of origin.
- **Consequences:** No new dependency, module, permission or background component. Older builds cannot read a schema-2 file, and the user is told so before choosing it. Schema 2 has a conservative 7,210,748-byte framing ceiling. The history is not encrypted or authenticated. Two more version tuples must be maintained. Android storage, restart, keyboard, drawing and TalkBack behavior are `NOT RUN`.
- **Replaces:** the Arabic-Indic deferrals in ADR-0020 and ADR-0021; "valid empty schema-1 file = opt-in" in ADR-0022, for new opt-ins only; and the session-only rule for bound history in ADR-0023. Format and rules: [operand contract §23](../mathematics/P04-STRUCTURED-EXACT-OPERAND-CONTRACT.md) and [engine contract §13.3](../mathematics/ENGINE_CONTRACT.md). [Report](../reports/CAL-P04-SOVEREIGN-INTEGRATED-CLOSURE-01-REPORT.md).

**R1 clarification.** Creation admission belongs to the original logical calculation. A later refresh can update only a retained mapped UUID under the current store state, including after confirmed upgrade. The localized literal verifier checks source coordinates independently of whether names are permitted. Arabic-Indic editor and history semantics expose the raw text, with raw selection and selection actions on the existing editor node. [Operand contract §23.6](../mathematics/P04-STRUCTURED-EXACT-OPERAND-CONTRACT.md) · [R1 report](../reports/CAL-P04-SOVEREIGN-INTEGRATED-CLOSURE-01-R1-REPORT.md)

---


## ADR-0026 — Bounded Scientific Numerical Architecture (P05)

- **Status:** ACCEPTED (architecture direction and bounded B1 contract; independent design review completed, delegated engineering ratification 2026-12-25 Cairo). Implementation authorization limited to the [B1 source-only order](../reports/CAL-P05-B1-ARCHITECTURE-RATIFICATION-AND-SOURCE-AUTHORIZATION.md); no executable qualification or release acceptance.
- **Context:** P04 exact profiles, source verification and history are independently qualified at Batch 10. Existing approximate types do not carry rigorous enclosures, scientific context or adequate scientific verification constraints.
- **Decision:** Separate versioned scientific request/outcome and parser semantics; preserve exact rational path; bounded directed decimal interval computation with explicit significant-digit rounding proof; explicit domain/angle/branch, independent accuracy verification and value-free failures; no scientific approximation in existing exact bank/history. Pure JVM numeric module only when first real functionality is authorized. Stage real before complex and UI.
- **Alternatives:** Double-only (precision/branch risks), arbitrary BigDecimal guard digits without bounds (no justified accuracy), changing legacy profile tuples (replay and authority break), adopting an unreviewed library (dependency/license/budget unresolved).
- **Consequences:** More rigorous interval/refinement work and potentially INCONCLUSIVE results; precision/size limits require qualification; independent checker and offline oracle plan required. No new dependencies, source, schema or feature claims in design mission.
- **Specification:** [P05 Scientific Numerical Architecture](../mathematics/P05-SCIENTIFIC-NUMERICAL-ARCHITECTURE.md); [design handoff](../reports/CAL-P05-SOVEREIGN-SCIENTIFIC-ARCHITECTURE-01-REPORT.md).

---

**Pre-B1 review disposition (2026-12-24).** Claude Opus 5.6 accepted the direction with eight mandatory pre-B1 conditions. Author's [proposed amendment 0.2](../mathematics/P05-SCIENTIFIC-NUMERICAL-ARCHITECTURE-B1-AMENDMENT.md) narrows B1 to bounded real arithmetic and sqrt, separates scientific contracts/budgets, and specifies verification, grammar and API gates. [Adjudication](../reports/CAL-P05-SOVEREIGN-SCIENTIFIC-ARCHITECTURE-01-REVIEW-ADJUDICATION.md). Focused non-author review accepted amendment 0.2.0 with explicit nonblocking residuals; [review intake](../reports/CAL-P05-PRE-B1-AMENDMENT-FOCUSED-INDEPENDENT-REVIEW-ADJUDICATION.md). Under the Director's delegated engineering decision, amendment 0.2.0 and [all seven clarifications](../mathematics/P05-B1-RATIFICATION-CLARIFICATIONS.md) are now binding for B1. No further design review recommended. Separate bounded B1 source-only authority recorded; local resolution/lockfile generation, build, qualification, device work, downstream slices and final acceptance not authorized.

---

## Open Architectural Questions (Unresolved)

1. **Exact value architecture:** RESOLVED for exact rationals in P03 (ADR-0020: a small `Rational` over JDK `BigInteger`). Approximate/big-decimal numerics and any library for them remain open; target-device performance is still unmeasured.
2. **Symbolic engine choice:** build-vs-adopt (Symja vs custom) — license, APK size, method count, startup, cancellation behavior, and correctness all unverified.
3. **Graphing rendering stack:** Compose Canvas vs dedicated engine — deferred to P07 after 2D correctness/budget design.
4. **Minimum Android API / target API:** must be chosen at P02/P14 against official Google Play requirements at that time; not frozen in P00/P01.
5. **Default module granularity:** avoid premature module explosion; confirm at P02/P03 with real code and build-time measurements; education module splits (`:education:*`, `:feature:tutor`) only when justified by real trace/practice functionality.
6. **Recognition scope:** any camera/OCR capability requires local-only technical and license validation (proprietary ML Kit vs open-source alternatives); PENDING.
7. **Persistence engine:** Room vs DataStore vs custom file format for history/notebooks/learning progress; decide with schema requirements at P02/P04/P10.
8. **Git hosting identity and repository name:** RESOLVED — private `SuperPower-Calculator` under verified Director account `mohamedelsayedarmy95`, branch `main`; exact commit/publication/Actions evidence in continuity §L/§Q and report.
9. **Educational trace schema and content authoring:** exact structured derivation fields beyond the mandatory envelope, rule-ID registry, English/Arabic content organization/versioning, and explanation-quality evaluation — PENDING P06/P10 design with independent review.
10. **Practice/exam generation scope:** which problem classes allow deterministic validated generation, parameter constraints, verification of answer keys, and exam-practice presentation — PENDING P10/P11 approval.
11. **Adaptive behavior scope:** deterministic presentation selection and local progress algorithms must be specified and tested; no opaque/LLM personalization — PENDING P10/P11.
12. **Child/student privacy and Google Play audience classification:** families/teacher/student declarations and required safeguards must be verified against current official Play policies before any student-facing release — PENDING release privacy review.

---

## Decision Traceability

ADRs marked `ACCEPTED DIRECTION` authorize qualification, not product claims. Their ratifying/implementation phases are: ADR-0002/0003/0004 at P02 (module granularity) and P04+; ADR-0005/0006/0008/0009 at P03 (parameters/engines); ADR-0010 at P02/P04 (P10 for learning progress); ADR-0007/0012 continuously and at release gate G2; ADR-0013 at P10–P11; ADR-0014 at P03+; ADR-0015 before P04 UI branding; ADR-0016 at P06/P10/P11; ADR-0017 throughout and P02+ for toolchain/device evidence. ADR-0011 is executed in P01; remaining open questions must be resolved in their named phases before implementation is accepted.
