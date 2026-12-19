# CALCULATOR — CANONICAL CONTINUITY DOCUMENT

**Document ID:** CONT-CALC-001  
**Path (canonical and sole continuity record):** `D:\Job\calculator\docs\continuity\CALCULATOR_CONTINUE_CHAT.md`  
**Last updated:** 2026-12-19 (after completion of CALCULATOR-FOUNDATION-01 deliverables; re-verified against filesystem, hashes, and Git state)  
**Update rule:** This file is updated after every meaningful engineering milestone and before any session handoff/stop. It is the authoritative recovery record; do not create competing continuity files. `CURRENT RESUME HERE` is always the final section.

---

## Section A — Project Identity

- **Project name:** Calculator / Calcura (working brand from legacy prototype; "Calcura" is not trademark-cleared — see ADR-0015).
- **Mission ID of most recent mission:** CAL-SOVEREIGN-FOUNDATION-01 (Foundation / P0).
- **Canonical workspace:** `D:\Job\calculator` (sole approved workspace; do not create copies).
- **Current platform artifacts:** Legacy static web calculator (`index.html`, `styles.css`, `app.js`) and standalone Python CLI arithmetic script (`Untitled-1.py`). No Android code, Gradle project, or dependency manifest exists.
- **Target platform:** Native Android-first scientific computing platform using the preferred direction (Kotlin, Jetpack Compose, modular monolith, pure-JVM math kernel). Architecture proposals are `PROPOSED`, not implemented.
- **Repository identity:** NOT INITIALIZED. Workspace is not a Git repository and not inside one.
- **Product mission:** Evolve into a globally competitive, professional scientific computing platform for Android delivering premium UX, reliable mathematics, privacy, offline computation, accessibility, internationalization, and long-term maintainability with zero additional recurring infrastructure spend. No superiority/global-leadership claims are permitted without evidence.
- **Current development state:** P00 foundation artifacts created and preserved source verified. No implementation/migration has started. P00 awaits Director acceptance; P01+ require separate authorization.

---

## Section B — Engineering Authority

| Role | Holder | Responsibilities / boundaries |
|---|---|---|
| Project Director | Director (user) | Owns product, final decision authority, spending authorization, scope approval, final acceptance, publication authorization. Cannot delegate final acceptance to implementing agent. |
| Architecture Authority / independent reviewer | GPT-6.2 | Chief Software Architect; may inspect repository, review implementation, publish authorized corrections, and improve architecture. Corrections must be reconciled into canonical local workspace via controlled synchronization without losing local work. |
| Primary implementation engineer (this mission) | DeepSeek — OpenCode. Session model identity per environment: **DeepSeek V4.1 Flash 1214 Free** (provider ID `opencode`, model ID `deepseek-v4.1-flash-free`) | Executes authorized missions, gathers evidence, authors documentation; cannot expand scope, self-accept independently, spend funds, install dependencies, initialize Git/publish during P00, or modify original source files in P00. |
| Supporting agent | Nemotron 3 Ultra | Available only when explicitly assigned for bounded algorithm analysis, implementation review, mathematical verification, engineering research. **Not invoked in CAL-SOVEREIGN-FOUNDATION-01; no work may be attributed to it.** |
| Reserved specialists | Sonnet, Neon | Future specialist missions only; not required/authorized for this foundation. |

**Authority rule:** No agent grants final acceptance to its own work. Director and Architecture Authority review foundation outputs and authorize subsequent Git baseline/publication.

---

## Section C — Immutable Project Principles

1. **Mathematical correctness is priority #1.** Wrong results are never acceptable, never hidden by display rounding, never presented as exact when approximate.
2. **Scientific reliability & explicit assumptions.** Domain restrictions, branch cuts, units, precision basis, uncertainty, and conditional validity are part of the answer.
3. **Security by design & fail safe.** No arbitrary execution of mathematical input; no `eval`/`new Function`/dynamic script engines; bounded parsing/resources; structured errors; no unsafe DOM/HTML rendering; stored data treated as untrusted on read.
4. **Privacy by design.** No telemetry, trackers, analytics, ads, or data collection; no account; local-first; Android core must not request `INTERNET` permission.
5. **Offline computation.** Core functionality never depends on network or paid infrastructure.
6. **Zero additional recurring infrastructure cost.** No paid backend/database/compute/AI/OCR/cloud services, trials, billing profiles, or spending without explicit Director authorization. Google Play registration/testing fees are separate unavoidable publication expenses requiring explicit authorization.
7. **Zero fake features / zero fabricated evidence.** No fake buttons, fake results, fake verification badges, placeholder success, or unsupported claims. `NOT RUN` is never converted to `PASS`; compilation is not acceptance.
8. **Preservation & canonicality.** Preserve existing source files/functionality until authorized migration; one workspace; one continuity file; no destructive Git operations; no hidden modifications; no secrets in repo.
9. **Governance.** Every milestone updates this continuity; architectural decisions traceable as ADRs; independent review required before release.

Full normative text: `docs/governance/ENGINEERING_CONSTITUTION.md`.

---

## Section D — Baseline

Baseline verified 2026-12-19 before documentation creation and re-verified after artifact creation (hashes unchanged):

| Original file (absolute path) | Bytes | Lines | LastWriteTime (local) | SHA-256 |
|---|---:|---:|---|---|
| `D:\Job\calculator\app.js` | 28,144 | 974 | 12/19/2026 1:12:20 PM | `7A548B87CB77E70BB617AADB79E04D46CE479BF02EB06079E808F8885E332D8D` |
| `D:\Job\calculator\index.html` | 16,508 | 235 | 12/19/2026 1:05:45 PM | `CF207967EF0B3BD2C47F5EE02C0038274977EA196D5D5A7D045B3007BE24279C` |
| `D:\Job\calculator\styles.css` | 35,605 | 1,355 | 12/19/2026 1:09:55 PM | `29F288F215EE2D484712F608A24C20C69D9E47CFBA60869562B3E00E12FCEBFA` |
| `D:\Job\calculator\Untitled-1.py` | 448 | 19 | 12/19/2026 1:00:32 PM | `16C6F8075E9B6F426778F2BC912BDB96267826912E10E0D985739F22914A6804` |

- Pre-doc state: 4 files, 0 directories, no hidden files/dirs, no alternate data streams, no Git repo. Reported sizes matched actual bytes.
- **Initial source architecture:** `index.html` static single-page calculator UI (external Google Fonts links, keypad, function bar, history drawer, shortcuts dialog, theme toggle); `styles.css` 1,355-line glassmorphism design system with light/dark variables, animations, responsive/reduced-motion/high-contrast/print CSS plus duplicate Google Fonts `@import`; `app.js` single-file direct-DOM calculator with global mutable `State`, string `currentInput`, immediate-execution operators, scientific unary functions, memory, localStorage persistence, history via `innerHTML`, toasts, fake/broken keyboard mappings, unused/hidden inverse trig code, missing `/sw.js` registration; `Untitled-1.py` standalone 19-line interactive four-function float calculator.
- **Initial Git state:** NOT INITIALIZED (no branch, HEAD, remote, working-tree status).
- **Local toolchain baseline:** Git 2.54.0.windows.1; Temurin JDK 17.0.18 (`JAVA_HOME` set); Android SDK at `D:\Development\Android\Sdk` (`ANDROID_HOME` set; cmdline-tools 23.0; platform-tools adb 1.0.41/37.0.1; platforms android-35/36/36.1/37.0; build-tools 34.0.0–37.0.0; `emulator.exe` absent); Android Studio 2025.3.4; cached Gradle wrapper dist 9.4.1 (Gradle not on PATH); `kotlinc` not on PATH; Node v24.15.0; npm 11.12.1; Python 3.15.2; GitHub CLI installed (unused); VS Code installed (unused). No tools installed/upgraded/configured.
- **Detailed evidence:** `docs/audits/INITIAL_BASELINE_AUDIT.md`.

---

## Section E — Product Vision

Target product (long-term, not implemented): Android-first professional scientific computing platform progressively covering:

- Professional scientific calculator, everyday arithmetic/percentages/fractions/memory/editable history/undo-redo/variables.
- Computer Algebra System: simplification, expansion, factorization, equations/inequalities/systems, polynomials, symbolic manipulation, derivatives, integrals, limits, series, supported ODEs.
- Mathematical equation solvers with explicit domains, conditional/multiple/no-solution/infinite-solution states and solution traces.
- Interactive graphing laboratory: 2D (and later 3D) graphs, parametric/polar/implicit, intersections, extrema, sliders, contour/vector fields, export.
- Physics laboratory: mechanics, rotation, gravitation, fluids, thermodynamics, electricity/magnetism, waves, optics, acoustics, relativity, supported quantum/astrophysics computations, experimental uncertainty; prominent scope limitations.
- Engineering laboratory: electrical/electronic/mechanical/civil/communications/thermal/control-system calculations; no certified-engineering claims.
- Statistics and probability: descriptive statistics, distributions, regression/correlation, hypothesis tests, confidence intervals, seeded Monte Carlo.
- Programmer calculator: bases, bitwise, integer representations, IEEE 754, Unicode utilities.
- Universal conversion: physical units/dimensions, scientific constants, digital units; currency conversion only with verified non-stale sourcing (no false "live" claims).
- Scientific notebook: structured reproducible work, variables, assumptions, notes, graphs, export/import, replay.
- Local recognition & education: supported local camera/handwriting math recognition, guided explanations, error localization, deterministic local interpretation; no paid AI/OCR APIs.

Proposed differentiation candidates (must not be claimed unique or implemented without evidence): Verified Mathematical Engine, Calculation Passport, Proof-Carrying Solutions (only where real proof evidence exists), Multi-Method Solver, Dimensional Guardian, Assumption Intelligence, Reverse Physics Solver, Scientific Dependency Graph, Error Localization, Uncertainty Engine, What-If Laboratory, Solution Replay, Adaptive Precision, Scientific Notebook, Offline Scientific Intelligence.

Full roadmap phases and acceptance criteria: `docs/roadmap/MASTER_ROADMAP.md`.

---

## Section F — Architecture

**Status:** Proposed target architecture documented; nothing implemented. Full text: `docs/architecture/MASTER_ARCHITECTURE.md`, `docs/architecture/ARCHITECTURE_DECISIONS.md`.

### F.1 Accepted foundations (from Director order)
- Canonical workspace preservation; one continuity document; zero additional paid infrastructure; zero fake features; no `eval`/arbitrary execution; no telemetry; offline-first; evidence integrity; native Android + Kotlin + Compose + modular clean architecture preferred direction; pure-JVM math kernel isolation; controlled dependencies/reproducible builds; no Android app creation in P00; no Git init/commit/publish in P00.

### F.2 Proposed architectural decisions (await Director / Architecture Authority)
- **ADR-0002:** Native Kotlin/Compose product; reject WebView wrapper; reuse audited design ideas only.
- **ADR-0003:** Kotlin + Jetpack Compose; toolchain versions resolved/verified at P02 (not frozen).
- **ADR-0004:** Modular monolith; dependency direction Presentation → Application → Domain Contracts ← Engine implementations; infrastructure adapters via interfaces; modules created only when justified (`:app`, `:core:designsystem`, `:core:model` as needed, `:math:contracts`, `:math:parser`, `:math:engine-exact`, `:math:engine-numeric`, `:math:verify`, later algebra/calculus/solvers/linalg/stats/units; feature modules calculator/history/graphing/notebook; `:data:persistence`, `:platform:*`).
- **ADR-0005:** ENGINE_CONTRACT pipeline: Input → Normalize → Lex → Parse → AST → Semantic Validation → Domain/Assumption Validation → Budget Validation → Engine Selection → Compute → Verify → Trace → Structured Result → Presentation.
- **ADR-0006:** Numeric policy: exact integers/rationals/decimal literals; approximations explicitly labeled with precision/error; no display-string round-tripping; complex/units/uncertainty typed.
- **ADR-0009:** Resource budgets (input length, tokens, AST depth, precision, iterations, sampling, time, memory, concurrency, cancellation); worker isolation if cancellation unreliable.
- **ADR-0010:** Local validated persistence (candidate Room/DataStore pending verification); schema versioning; no cloud sync; backups reviewed.
- **ADR-0011:** Git init/private GitHub publication plan deferred to P01 pending Director approval.
- **ADR-0013:** Import/export untrusted-content validation; no executable serialization; local-only recognition.
- **ADR-0014:** Independent verification oracles/tests; no circular verification.
- **ADR-0015:** Branding "Calcura" working title; "Precision Engine" claim must not be carried without evidence.

### F.3 Module boundaries / logical capabilities (future; not created)
Application shell; design system; accessibility; i18n; local persistence; math domain contracts; expression grammar; parser; AST; semantic validation; exact/arbitrary/rational/complex arithmetic; numerical analysis; symbolic algebra; equation solving; calculus; linear algebra; statistics/probability; graph rendering; geometry; physics/engineering; units & dimensions; mathematical verification; step traces; resource governance; scientific notebook; local recognition. Do not create empty modules; no circular deps; no microservices.

### F.4 Computation flow & result states
Contract: `docs/mathematics/ENGINE_CONTRACT.md`. States: `EXACT`, `APPROXIMATE`, `CONDITIONALLY_VALID`, `NO_SOLUTION`, `INFINITE_SOLUTIONS`, `UNDEFINED`, `INCONCLUSIVE`, `UNSUPPORTED`, `RESOURCE_LIMIT`, `CANCELLED`, `ERROR`. Failure to find a solution never becomes `NO_SOLUTION` automatically; approximation never labeled exact; numeric verification never called formal proof; transformations must not discard conditions.

### F.5 Security boundaries
Input text/files/storage treated untrusted; pure-JVM engines with no Android/IO access; no WebView/eval; no `INTERNET` permission for core; no telemetry; exported Android components minimized; signing keys outside repo; dependency integrity/lockfiles/SBOM; privacy-safe logging.

### F.6 Unresolved architectural questions
Exact/symbolic engine choice & licenses; parser implicit multiplication precedence; complex/special-angle scope in P03/P04; persistence technology; graphing rendering stack; local recognition approach; min/target API at P02/P14; branding/trademark; Git hosting name/identity.

---

## Section G — Feature State

**Full registry:** `docs/features/FEATURE_REGISTRY.md`. Summary of legacy artifacts (no Android features exist):

- **Status counts (F-001–F-032):** `VERIFIED` 1; `PARTIAL` 15; `BROKEN` 3; `SOURCE_IMPLEMENTED` 6; `UNSUPPORTED` 6; `PLACEHOLDER` 1. `PLANNED` gap register F-101–F-125 (25 roadmap capabilities, none implemented). No feature is `NOT_TESTED`/`BLOCKED` in the summary table; verification gaps noted per entry.
- **Only VERIFIED item:** F-031 — absence of `eval`/`new Function`/dynamic code execution in inspected files (static scan + full manual review; negative security property, not a calculation feature).
- **Working legacy happy paths evidenced in Node VM harness:** `2+3=5`; `5−8=−3` then `×2=−6`; `50%=0.5`; `2 pow 3=8`; `10^x(2)=100`, `1/x(4)=0.25`, `x²(12)=144`, `x³(2)=8`, `√9=3`; DEG `sin 30°=0.5`; `0.1+0.2` displays `0.3`; factorial `170!` finite; history cap 100; `1÷0` fails safely to `Error`.
- **Critical defects (C-01, C-02):** formatted display strings re-parsed as numeric state → `1000×1000+1=2`, `2÷3×3=2.0000000001`, `9999+1` then `+1 = 11`, history/memory recall errors; pending binary op lost/ignored when unary function or constant fills second operand → `2+5 sin =` does nothing, `2+π+3=6.1415926536` (2 lost), `200+10%=0.1`.
- **High defects:** keyboard shortcuts broken yet advertised (digits, `.`, `^`, parentheses); stored DOM XSS sink via unescaped history `result`/`id` in `innerHTML`/`aria-label` + unvalidated localStorage; trig special angles wrong (`tan 90°=1.633124e+16`, `cos 90°=6.123234e-17`, `sin 180°=1.224647e-16`); compound percent broken; no expression parser/parentheses/precedence (scientific/positioning gap and false help).
- **Medium/Low defects:** factorial NaN branch + Error history entries; `Error` usable as operand + destructive auto-clear timers; corrupt persistence TypeError; memory indicator not restored on load; external Google Fonts network dependency (duplicated, privacy/offline); precision/format policy (`-0`, max 10 fraction digits, unsafe rounding scaling); accessibility defects (non-focusable theme div, no result live announcements, dialog focus/Escape/aria-labelledby, false help); no resource limits (200-digit accepted); missing `/sw.js` placeholder; broken Node export (`ReferenceError: document is not defined`); no tests/lockfile; no i18n/RTL; Python script crashes on non-numeric input; unsubstantiated "Precision Engine" claim.
- **Explicitly UNSUPPORTED now:** inverse trig UI access, angle-mode switching, parentheses/parser, sign toggle/direct negative entry, i18n/RTL, dead code fragments (asin/acos/atan, OPERATORS.power/modulo, KEYBOARD_MAP['00'], etc.).
- **PLANNED target features:** all Phase P03–P11 capabilities, listed in F-101–F-125; none may be advertised as working.

---

## Section H — Security

- **Threat model:** `docs/security/THREAT_MODEL.md`; **baseline:** `docs/security/SECURITY_BASELINE.md`; **gates:** `docs/release/RELEASE_GATES.md`.
- **Identified existing web weaknesses:** TM-W01 stored DOM XSS sink (High; requires localStorage control today); TM-W02 unvalidated persistence crash; TM-W03 external font privacy/offline dependency; TM-W04 clipboard no-op/fallback; TM-W05 missing SW/no CSP + claim mismatch; TM-W06 no input cap; TM-W07 Error-state/auto-clear integrity; positives: no eval, no secrets, no telemetry.
- **Design-time Android threats register TM-A01..TM-A16, TM-F01..TM-F05** with controls: no eval/WebView; bounded parser; budgets/cancellation; no network permission core; no telemetry/ads/analytics; validated private storage; minimal exported components; input/file validation; dependency verification/SBOM; signing-key custody; zero-fake-feature and verification provenance; privacy/data-safety declarations at release.
- **Residual risks:** rooted/compromised devices; legacy prototype remains unsafe to publish as-is until archived/remediated; third-party libraries risk; future features may add network/privacy risk requiring re-review; Google Play/MASVS requirements time-sensitive and not yet verified from current official sources (not fetched in P00); no absolute security claim.
- **Pending security work:** P02 manifest/permission baseline; P03 parser/budget/security tests; P11 recognition privacy/license review; P12 integrated qualification; P14 signing/artifact verification.
- **No unresolved critical/high blocker for P00 itself** (no product release). Legacy findings are open and documented; must not be ported.

---

## Section I — Mathematical Correctness

- **Standard:** `docs/mathematics/MATHEMATICAL_CORRECTNESS_STANDARD.md`; **engine contract:** `docs/mathematics/ENGINE_CONTRACT.md`.
- **Known legacy behavior:** binary double only; display rounding masks/breaks chains; `tan(90°)` finite instead of undefined; `cos(90°)`/`sin(180°)` raw floating noise; exact `0/0`/division behavior untyped; `0.1+0.2` displays `0.3` via rounding rather than exact decimal; `170!` approximates exact integer; no exact/symbolic/complex/units/uncertainty/domain tracking; percent only unary.
- **Required future behavior:** exact integer/rational/decimal capture; explicit approximation + precision/error; domain/branch/assumption handling; exact special angles or labeled approximation; `√(x²)=|x|` real; `x/x` conditional; extraneous root checks; non-elementary integrals represented honestly; units dimensional validation; uncertainty propagation; solver `NO_SOLUTION` only when proven; reproducible results; independent verification with recorded limits.
- **Verification limitations:** P00 evidence is Node VM stub harness (34 groups) + Python piped cases + static inspection; no real-browser/DOM/CSS test, no Android tests, no oracles installed. Node VM evidence verifies JS logic semantics only; browser behavior is `NOT RUN`. All external math references (DLMF, NIST, BIPM, SymPy docs) are uninspected links pending future verification.

---

## Section J — Dependency Governance

- **Installed/approved runtime dependencies:** None. P00 installed nothing; no `package.json`, lockfile, Gradle build, or third-party library exists.
- **Current local tool usage (not product dependencies):** preinstalled Git/JDK/Android SDK/Android Studio/Node/Python/GitHub CLI; no versions changed; no packages installed. Python used stdlib only for read-only parsing; Node built-ins only for temp audit harness.
- **Legacy external resources:** Google Fonts `Space Grotesk`/`JetBrains Mono` via HTML link + CSS `@import` (duplicated, network). License status `PENDING VERIFICATION` (commonly reported OFL 1.1, not fetched). Do not port network loading; bundle locally only after license verification or use system fonts.
- **Candidate register (`PENDING VERIFICATION`, not approved):** Java BigInteger/BigDecimal (runtime terms to verify; technical evaluation P03); Apfloat; Hipparchus; Symja (copyleft/distribution risk requires explicit Director approval); AndroidX Core/Compose/Room/DataStore/Lifecycle; JUnit; Kotest; dev-time oracles SymPy/mpmath (not installed, dev-only, pending license); local recognition candidates Tesseract, ML Kit (proprietary/Play services terms, pending legal/privacy review), platform handwriting APIs. Full table: `docs/dependencies/DEPENDENCY_AND_LICENSE_REGISTER.md`.
- **Rejected/prohibited:** paid/metered cloud databases/APIs/AI/OCR, Render/Neon/Railway/Vercel, paid Firebase/AWS/Azure/GCP services, commercial recurring-fee SDKs, any analytics/ads/tracking SDK, unreviewed copyleft/proprietary dependencies, dynamic/snapshot dependency versions.
- **Adoption gate:** authoritative license verification, transitive graph, notices/obligations, maintenance/CVE review, Android compatibility/size/performance measurement, replacement plan, independent verification approach, Director/Architecture Authority approval recorded here.
- **Supply-chain controls for P02+:** pinned Gradle wrapper, version catalog, dependency locking, Gradle dependency verification, SBOM, no secrets in repo, controlled PR review.

---

## Section K — Engineering History

| Date / order | Action | Files affected | Evidence / outcome |
|---|---|---|---|
| 2026-12-19 | Received execution order CAL-SOVEREIGN-FOUNDATION-01 (P00 Foundation) | None | Mission scope and prohibitions recorded |
| 2026-12-19 | Workspace discovery: listing, hidden/ADS check, hashes, git checks | None (read-only) | 4 files, sizes matched report; SHA-256 captured; Git NOT INITIALIZED; no parent repo |
| 2026-12-19 | Toolchain discovery (read-only) | None | Versions/paths recorded; no install/upgrade/PATH change |
| 2026-12-19 | Read full source of all four original files | None (read-only) | Purpose/behavior/defects mapped; syntax checks (`node --check`, Python `ast.parse`) PASS |
| 2026-12-19 | Static security scans | None | no dynamic-exec patterns; credential regex only matched font URLs; manual read no secrets |
| 2026-12-19 | Built temp Node VM audit harness outside workspace and ran 34 test groups | Created temp files under `C:\Users\FskaLony\AppData\Local\Temp\opencode\calc_audit\` only | `results.json`; exit 0; confirmed defects C-01/C-02/H-01..H-05 etc. |
| 2026-12-19 | Python piped runtime tests (5 cases) | None | 4 expected outputs exit 0; `abc` input ValueError exit 1 |
| 2026-12-19 | `node -e require(...)` test of module export | None | `ReferenceError: document is not defined` |
| 2026-12-19 | Authored 15 required documentation artifacts under `docs/` | Created new `docs/**` files only; no existing file overwritten | See Section Q and final report for exact paths/check results |
| 2026-12-19 | Preservation/completion verification re-check after docs | None (read-only) | Original four files exist with identical SHA-256; 15 docs present; Git still NOT INITIALIZED; no dependencies/infrastructure added (recorded in final report) |

- **Acceptance decisions made:** None by this agent. Director acceptance of P00 is pending; no architecture proposal, dependency, phase, or release is approved by this mission.
- **Known blockers for P00:** None material; completion achieved within authorized scope. P01+ blocked pending Director authorization.

---

## Section L — Git and Repository State

- **Repository initialized:** NO — confirmed via Git commands (not a repository; not inside parent repository).
- **Branch:** None. **HEAD/commit:** None. **Remotes:** None. **Working-tree status:** Not applicable (no repository). **Ignored/untracked files:** Not applicable.
- **Publication status:** Not published anywhere; no GitHub repository created; no `git init`, commit, remote, push, merge, rebase, reset, clean, or force push performed.
- **Synchronization requirements / next Git milestone (P01, pending approval):**
  1. Initialize local Git on `main`; add `.gitignore` (Gradle/IDE/build outputs, `local.properties`, keystores/signing material, temp/caches); preserve legacy files uncompromised.
  2. Create baseline commit containing legacy four files + `docs/**` foundation artifacts (never commit secrets/keys).
  3. Only if separately authorized: create private GitHub repository and add remote without embedded credentials; push `main`; record commit SHA and sanitized remote in continuity §L (never record a commit's own future SHA inside the same commit).
  4. Controlled reconciliation of future Architecture Authority (GPT-6.2) corrections: fetch reviewed changes, apply via PR/cherry-pick/merge with review; never lose local work; no force push/reset/clean.
  5. Update this continuity (§K/§L/§Q/final section) after P01.

---

## Section M — Current Roadmap

| Phase | Title | Status |
|---|---|---|
| P00 | Foundation discovery and governance | Deliverables complete; **pending Director acceptance** |
| P01 | Git baseline and repository establishment | NOT STARTED — next recommended; requires Director authorization |
| P02 | Verified Android toolchain and application foundation | NOT STARTED |
| P03 | Mathematical kernel and expression execution contracts | NOT STARTED |
| P04 | Everyday calculator and premium design-system foundation | NOT STARTED |
| P05 | Advanced scientific calculation | NOT STARTED |
| P06 | Symbolic algebra, equations, verified solution traces | NOT STARTED |
| P07 | Graphing and mathematical visualization | NOT STARTED |
| P08 | Physics, units, dimensions, scientific constants | NOT STARTED |
| P09 | Engineering, statistics, programmer computation | NOT STARTED |
| P10 | Scientific notebook and differentiated capabilities | NOT STARTED |
| P11 | Supported recognition and local scientific intelligence | NOT STARTED |
| P12 | Integrated security, mathematical, feature qualification | NOT STARTED |
| P13 | Performance, accessibility, Android compatibility qualification | NOT STARTED |
| P14 | Signed release artifact qualification | NOT STARTED |
| P15 | Google Play testing and production eligibility | NOT STARTED |
| P16 | Controlled production release and maintenance | NOT STARTED |

Phase dependencies and measurable acceptance criteria: `docs/roadmap/MASTER_ROADMAP.md`. Release gates G0–G11: `docs/release/RELEASE_GATES.md` (all `NOT MET`; no release eligible).

---

## Section N — Decision Register

### N.1 Director-approved / mandated in execution order (within this mission)
- Canonical workspace `D:\Job\calculator`; preserve original four files untouched during P00; no rename/delete/overwrite/reformat.
- Produce 15 specified documentation artifacts; update canonical continuity; final report format.
- Zero paid infrastructure/cloud/API/SDK spending; no billing/trials; document Google Play fees separately.
- No dependency installation; no system/PATH changes; no Git init/commit/push/publication; no Android app implementation; no signing keys/AAB.
- Zero fake features; no fabricated evidence; no self-issued independent acceptance.
- Preferred technology direction Android/Kotlin/Compose/modular clean architecture/pure-JVM math kernel/offline-first/no mandatory backend/account/internet.
- No telemetry/analytics/ads/data collection; no auth infrastructure; no custom crypto; release policy blocks unresolved critical/high vulnerabilities without explicit exception.

### N.2 Architecture proposals awaiting Director/Architecture Authority decision
ADR-0002 native vs alternatives; ADR-0003 Kotlin/Compose stack; ADR-0004 module boundaries; ADR-0005 engine contract; ADR-0006 numeric representation policy; ADR-0009 resource governance parameters; ADR-0010 persistence choice; ADR-0011 Git hosting identity/name and initialization; ADR-0013 import/export/recognition scope; ADR-0014 oracle tooling; ADR-0015 branding/trademark + claims.

### N.3 Rejected / prohibited alternatives
- WebView wrapper of legacy site; microservices/remote backend; paid cloud/AI/OCR/currency APIs; eval/`new Function`/script-engine math evaluation; telemetry/ads/analytics SDKs; custom cryptography; unreviewed dependencies/copyleft/proprietary adoption; publishing legacy prototype as-is; force push/history rewrite; naming "Precision Engine"/claiming verified/premium features without evidence; empty placeholder modules; creating Git repo during P00.

### N.4 Unresolved Director decisions (see final report)
Acceptance of P00; authorization for P01 Git init/GitHub publication; architecture proposal approvals (notably native stack, module naming, numeric/CAS engine direction, recognition/privacy scope); acceptance of naming/claim policy; authorization of any dependency evaluations/installs at future phases; authorization of Google Play registration/testing costs later.

---

## Section O — Outstanding Work

### O.1 Legacy defects (documented, not to be fixed in P00; do not port)
1. C-01: separate numeric value from display formatting; never re-parse formatted strings.
2. C-02: fix expression state machine/parser so pending binary operations survive unary results/constants.
3. H-01/H-05: remove false shortcut claims; implement real parser/grouping/precedence later; keyboard parity tests.
4. H-02: remove unsafe `innerHTML` history result/id sink; escape all fields/DOM nodes if web ever maintained; validate persistence.
5. H-03: special-angle exact/undefined semantics with verification; label approximations.
6. H-04: define percent semantics incl. compound use.
7. M-01..M-11 and L-01..L-08: factorial validation/history hygiene, error recovery, validated typed storage, memory indicator restore, remove external fonts, precision policy, accessibility, resource caps, SW placeholder removal, tests/export, i18n/RTL, display expression accuracy, clipboard feedback, Python invalid-input handling, CSS perf, unsubstantiated claims.
8. Archive/remediate decision for legacy web prototype before any external publication (it is unsafe as-is).

### O.2 Implementation tasks (future phases, not authorized now)
- P01 Git baseline (pending approval); P02 Android foundation/toolchain verification/manifest baseline; P03 parser/contracts/exact engine/tests; P04 design system + everyday calculator + persistence + accessibility/i18n foundation; P05 scientific; etc. per roadmap.

### O.3 Verification tasks (future)
- Browser/device/emulator testing when available and authorized; toolchain/AGP/Kotlin compatibility checks at P02; independent math oracle setup (license-approved) at P03+; fuzz/property/metamorphic suites; TalkBack/RTL/device matrix at P04/P13; release artifact verification at P14.

### O.4 Risks / release blockers
- No Android product exists → release ineligible. Legacy prototype not release-ready. `emulator.exe` absent; Gradle/kotlinc not on PATH (P02 setup). No licenses verified yet; no signing keys/Play account authorized. Time-sensitive Google Play requirements must be verified at P14/P15. "World-class" claims require future comparative research (none performed).

---

## Section P — Financial Compliance

- **Spending in this mission:** Zero. No purchase, subscription, trial, billing profile, cloud resource, API key, or paid service activated/created.
- **Infrastructure used:** Local workstation only; OS temp directory for audit harness; existing local tools; no servers/databases/cloud.
- **New recurring costs introduced:** None. Target architecture is offline local computation with no mandatory paid backend/API.
- **Potential unavoidable future expenses (not authorized):** Google Play developer registration fee and any Play testing-related costs if publication is pursued; signing key custody costs if hardware token chosen; optional development-time verification tools if any commercial option ever considered (free/local alternatives preferred). None are approved; any commitment requires explicit prior Director authorization.
- **Dependency cost compliance:** No paid/commercial SDK or API approved; paid/commercial options prohibited by policy. Candidate licenses still `PENDING VERIFICATION`.
- **Statement of record:** No financial commitment was made on behalf of the project or Director.

---

## Section Q — Evidence Register

### Q.1 Foundation artifacts (all in canonical workspace)
- `docs/architecture/MASTER_ARCHITECTURE.md`
- `docs/architecture/ARCHITECTURE_DECISIONS.md`
- `docs/governance/ENGINEERING_CONSTITUTION.md`
- `docs/security/THREAT_MODEL.md`
- `docs/security/SECURITY_BASELINE.md`
- `docs/mathematics/MATHEMATICAL_CORRECTNESS_STANDARD.md`
- `docs/mathematics/ENGINE_CONTRACT.md`
- `docs/dependencies/DEPENDENCY_AND_LICENSE_REGISTER.md`
- `docs/features/FEATURE_REGISTRY.md`
- `docs/quality/VERIFICATION_STANDARD.md`
- `docs/roadmap/MASTER_ROADMAP.md`
- `docs/release/RELEASE_GATES.md`
- `docs/audits/INITIAL_BASELINE_AUDIT.md`
- `docs/continuity/CALCULATOR_CONTINUE_CHAT.md` (this file)
- `docs/reports/CAL-SOVEREIGN-FOUNDATION-01-REPORT.md`

### Q.2 Evidence commands/results (actual)
- Baseline discovery/hashes/Git/toolchain: see audit §2–§3; commands `Get-ChildItem -Force`, `Get-FileHash -Algorithm SHA256`, `git rev-parse --is-inside-work-tree`, `Get-Command`, version flags, SDK path checks.
- Syntax: `node --check app.js` → exit 0; Python `ast.parse` → parsed OK.
- Static scans: pattern scan → `NO_DYNAMIC_EXEC_PATTERNS`; credential scan → only font URL lines matched due to `@` in `wght@300`; manual full-source review found no secrets.
- Behavioral harness: `node "C:\Users\FskaLony\AppData\Local\Temp\opencode\calc_audit\harness.js"` → exit 0; 34 test groups T1–T34; `results.json` in temp (not a workspace deliverable; temp may be purged); full selected results transcribed in audit §5 and verification standard §5.1.
- Python CLI: piped cases recorded in audit §5.2 / verification standard V-10.
- Node export attempt: `node -e "require('D:/Job/calculator/app.js')"` → `ReferenceError: document is not defined`.
- Post-artifact re-check: original four files exist with identical SHA-256/bytes; 15 docs present with non-empty content; Git still NOT INITIALIZED; only `docs/` created in workspace; final report contains exact verification outputs.
- Harness timestamp evidence: entries generated `2026-12-19T11:32:33.377Z` (UTC).

### Q.3 Evidence limitations
- No real browser, no Android build/emulator/device, no TalkBack, no fuzz/pen test, no dependency/CVE scan (no deps/package manifest), no license fetch from upstream; external references (Android docs, OWASP MASVS/MASTG, NIST DLMF/constants, BIPM, SymPy docs, Google Play help) NOT INSPECTED. Node VM harness validates JS logic semantics only, not DOM/CSS/browser behavior.
- No claim of production readiness, mathematical completeness, "world-class" status, or security certification; P00 acceptance remains a Director decision.

---

## CURRENT RESUME HERE

- **Last completed mission:** CAL-SOVEREIGN-FOUNDATION-01 (P00 — Foundation discovery, audit, architecture/security/math/dependency/quality/roadmap/release documentation, canonical continuity, final report). **Verdict:** intended `COMPLETE` within authorized foundation scope, **pending Director acceptance**; this is not product acceptance.
- **Actual current project state:** Legacy prototype files preserved untouched at workspace root with verified hashes (§D). 15 new documentation files under `docs/` exist with substantive content. No Android application, Gradle build, dependency, test suite, signing key, or release artifact exists. Legacy web prototype has confirmed critical correctness defects (C-01/C-02), broken advertised shortcuts, trig inaccuracies, stored DOM XSS sink, missing service worker, external font dependency, and no tests — it is **not release-ready** and must not be published as-is.
- **Last verified Git state:** `NOT INITIALIZED`; no branch, HEAD, remote, or commits. Not inside another repository. No publication. Re-verified after docs creation.
- **Current accepted architecture state:** Only the Director's foundation constraints are accepted (native Android/Kotlin/Compose preferred direction, pure-JVM math kernel isolation, offline/local-first, zero paid infra, no eval, zero fake features, preservation). All detailed architecture documents (ADR-0002–0006, 0009–0011, 0013–0015, module catalog, engine contract) are **PROPOSED** and require Director/Architecture Authority approval before implementation.
- **Last completed engineering action:** Authored all required foundation docs, updated continuity, and ran post-artifact preservation/completion verification (hashes unchanged; docs present; no unauthorized side effects); final report written.
- **Active blockers:** None blocking P00 completion. P01+ work is blocked pending Director authorization. Environment gaps relevant later: Gradle/kotlinc not on PATH (cached Gradle wrapper dist exists), Android `emulator.exe` absent in SDK check; no verified dependency licenses yet.
- **Exact next recommended mission:** **P01 — Git Baseline and Repository Establishment** (only after Director acceptance of P00 and explicit authorization). Scope: initialize Git on `main` in `D:\Job\calculator`; create `.gitignore`; commit preserved legacy files + foundation docs as controlled baseline; if separately authorized, create private GitHub repository (no paid services), configure sanitized `origin`, push `main`; record commit SHA and redacted remote in continuity; no force push/reset/clean; no source content changes.
- **Required files for next engineer to read first:**
  1. `docs/continuity/CALCULATOR_CONTINUE_CHAT.md` (this file, all sections)
  2. `docs/reports/CAL-SOVEREIGN-FOUNDATION-01-REPORT.md`
  3. `docs/audits/INITIAL_BASELINE_AUDIT.md`
  4. `docs/governance/ENGINEERING_CONSTITUTION.md`
  5. `docs/architecture/MASTER_ARCHITECTURE.md` and `docs/architecture/ARCHITECTURE_DECISIONS.md`
  6. `docs/features/FEATURE_REGISTRY.md`
  7. `docs/release/RELEASE_GATES.md`
  8. `docs/quality/VERIFICATION_STANDARD.md` and `docs/mathematics/MATHEMATICAL_CORRECTNESS_STANDARD.md` / `ENGINE_CONTRACT.md` (for P02/P03 planning)
  9. Original legacy files (`app.js`, `index.html`, `styles.css`, `Untitled-1.py`) — do not modify.
- **Scope of next proposed mission (P01):** Git initialization, `.gitignore`, baseline commit of existing files + docs, optional authorized private GitHub publication, continuity update. **Out of scope:** Android code, dependency installation, source edits/moves without separate approval, any paid service, release signing/AAB, Google Play setup.
- **Explicitly prohibited actions for next mission:** Any force push/history rewrite/reset/clean; committing secrets/keys/`local.properties`; modifying/deleting legacy source without explicit Director approval; installing dependencies/upgrading tools without authorization; creating paid cloud/backend/billing/trials; publishing publicly without authorization; claiming P00 acceptance as product acceptance or inventing test/acceptance evidence; creating Android app prematurely.
- **Outstanding Director approvals:**
  1. Accept (or reject/revise) CAL-SOVEREIGN-FOUNDATION-01 deliverables and verdict.
  2. Authorize P01 Git initialization and whether/where to create a private GitHub repository (name/visibility/account).
  3. Ratify or revise governance constitution, roadmap, threat model, correctness standard, engine contract, ADRs, feature/status classifications, and claim/branding policy (including ADR-0015 "Calcura"/"Precision Engine").
  4. Decide legacy web prototype disposition (keep untouched, archive under approved commit, or later remediate/retire) and confirm it must not be published as-is.
  5. Approve any future dependency evaluation/installation and license choices (especially exact/CAS engine direction) within later phase budgets.
  6. Approve any Google Play registration/testing expenses separately before commitment.
- **Acceptance criteria for next mission (P01):**
  1. Explicit Director authorization recorded; workspace remains `D:\Job\calculator`.
  2. `git rev-parse --is-inside-work-tree` returns true; branch `main`; clean working tree after baseline commit.
  3. Baseline commit includes all four original files unchanged (SHA-256 equal to §D) plus `docs/**`; `.gitignore` excludes build/IDE/local/signing/temp artifacts; no secrets in tracked files/history.
  4. If GitHub publication authorized: private remote reachable and pushed; remote URL recorded with any credentials redacted; no paid services; no public exposure.
  5. Continuity updated: §D hash re-check, §K action log, §L exact commit SHA/remote state/publication status, §Q evidence, and refreshed `CURRENT RESUME HERE` as final section (without attempting to record a commit SHA inside that same commit).
  6. Final report with actual commands/outcomes and explicit blockers; no unauthorized modifications to original source; verdict honestly `COMPLETE`/`PARTIAL`/`BLOCKED`.
