# RELEASE GATES AND ANDROID RELEASE STRATEGY

**Document ID:** REL-GATES-001  
**Mission of origin:** CAL-SOVEREIGN-FOUNDATION-01; consolidated under CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01); P02 foundation executed under CAL-SOVEREIGN-ANDROID-FOUNDATION-03; **reconciled under CAL-SOVEREIGN-ANDROID-FOUNDATION-CLOSURE-04 (Mission 04)**  
**Product identity:** SUPERPOWER CALCULATOR — “Calculate. Understand. Learn. Teach. Discover.”  
**Status:** Release **NOT ELIGIBLE**. Mission 05 passed one-device USB smoke for the P02 foundation. The pre-P04 audit qualified the JVM math kernel locally and bounded P03 source acceptance is recorded. Android math integration, the release device matrix, signing, API 36+ toolchain qualification and independent release approval remain open.
**Governing standards:** `docs/governance/` (constitution, zero-cost, anti-vibe, human-grade, clean code, architecture integrity, technical debt, zero fake features, GitHub, CI resource, sync, storage/toolchain), `docs/quality/VERIFICATION_STANDARD.md`, `docs/quality/PHYSICAL_DEVICE_TESTING_POLICY.md`, `docs/mathematics/MATHEMATICAL_CORRECTNESS_STANDARD.md`, `docs/architecture/INTELLIGENT_TUTOR_ARCHITECTURE.md`, `ADAPTIVE_EXPERIENCE_ARCHITECTURE.md`.

Google Play requirements (target API level, testing-track rules for new personal developer accounts, data safety, child/family/student audience rules, native library page-size compatibility, billing/payment policies, etc.) are **time-sensitive**. They were NOT fetched in P00/P01 and must be verified from official Google Play Developer Help / Play Console policy pages at P02, P10, P14, and P15 before any decision or declaration. No assumed requirement is frozen here. Google Play registration fees require separate explicit Director authorization; closed testing is not assumed to necessarily impose a mandatory testing fee.

---

## 1. Release Pipeline (Future, P14/P15)

```
Verified commit (clean Git worktree, governed branch history, no secrets/unapproved workflows)
  → Local reproducible/traceable release build (pinned toolchain, locked/verified dependencies, SBOM)
  → Test evidence (pure JVM unit/contract/math/property/fuzz, derivation-trace/profile invariance, Compose UI, a11y, security, physical-device USB/ADB tests, performance)
  → Independent review (Architecture Authority / GPT-6.2) + Director approval
  → Release signing (key outside repo; secure custody; Play App Signing plan if approved)
  → Signed Android App Bundle (.aab) + optional universal APK for internal verification
  → Artifact verification (signature, manifest/permissions, no debuggable, no secrets/LLM/AI models, hash recorded)
  → Child/student privacy + Data Safety + store listing/declarations (truthful tutor/feature claims, screenshots, copy)
  → Required Play testing tracks verified from current official rules → production eligibility
  → Director production approval → controlled rollout
```

No release may skip gates, use an emulator as runtime evidence, deploy the legacy prototype, or self-approve. Implementing agents produce evidence; independent reviewer/Director accept.

---

## 2. Gate Definitions

| Gate | Name | Requirements / Evidence | Current Status |
|---|---|---|---|
| G0 | Governance & Scope Compliance | Approved mission/scope; continuity updated; no unapproved modifications; Engineering Constitution + zero-cost/anti-vibe/architecture/debt/storage/CI policy compliance; Director authorization for prior phase; legacy findings/debt visible, no hidden debt; no unauthorized spending/installations/workflows | **PARTIAL** — Local engineering audit recorded. GitHub visibility was PUBLIC at the audit check, so publication is on hold. Director and independent acceptance remain open. Mission 03 rotation originals remain UNKNOWN. |
| G1 | Toolchain & Build Integrity | Pinned Gradle wrapper; verified existing/reused JDK/SDK/AGP/Kotlin/Compose compatibility against official docs at build time; dependency locking + Gradle dependency verification; SBOM generated; clean local build from documented commands; no snapshot/dynamic deps; no unreviewed plugins; no shared-cache corruption or duplicate toolchains; C:/D: disk accounting | **PARTIAL** — Gradle 8.9 wrapper pinned (SHA-256 verified); AGP 8.7.3 + Kotlin 2.1.0 + Compose 1.7.6 verified; fresh clean offline build (`60/60` tasks) passed with `-I` `Cleanup.DISABLED`; Mission 03 shared-cache shrinkage root-caused to Gradle LRU cleanup; C:/D: measured; bit-for-bit repeatability `NOT QUALIFIED`; `targetSdk 35` requires separately authorized API 36+ (`AGP >= 8.9.1`) upgrade for Play |
| G2 | Dependency & License Compliance | Every shipped dependency in register with verified license text; transitive graph reviewed; obligations/notices included; no unapproved GPL/AGPL/LGPL/proprietary/ambiguous components; no paid/metered SDK/API or trial/billing dependency; **no LLM/AI model weights, external AI/math/OCR APIs, paid GitHub/CI/security products, paid cloud, tracking/ads SDKs, or downloaded AI models**; known CVE review performed; replacement/mitigation plans recorded | **PARTIAL** — All `598/598` artifacts (`354` components) verified against local pins & upstream checks (`328` SHA-256, `21` PGP `VALIDSIG` incl. all 8 Kotlin 1.9.20, `249` SHA-1); `81/81` shipped runtime POMs Apache-2.0 (`0` runtime/test OSV advisories); `16` build-tool-only OSV advisories tracked; Gradle `<verify-signatures>` remains `false` offline; full Apache-2.0 distribution `NOTICE` bundling & SBOM due at P14 |
| G3 | Mathematical Correctness Qualification | Per-feature mathematical verification evidence: hand-derived/golden cases, domain/branch/assumption tests, precision/exactness labels, solver completeness semantics (`NO_SOLUTION` only when proven; non-convergence → `INCONCLUSIVE`/`RESOURCE_LIMIT`), differential oracle results with versions, precision/rounding evidence, no display-string round-trip; declared limitations documented; **derivation steps map to real rule-linked transformations with input/output/rule/conditions/assumptions/verification/limitations; numeric checks never labeled proofs; same input/context gives identical math and essential conditions across profiles/levels** | **PARTIAL** — 757 local JVM kernel cases passed, including 120 Python Fraction vectors. P03 exact arithmetic only; bounded source acceptance recorded. Android integration, wider scientific verification and independent release review remain open. |
| G4 | Feature Truth Qualification (Zero Fake Features) | Audit of every visible control/menu/shortcut/mode/badge/help entry against Feature Registry: no fake buttons, placeholder success, unverified "verified" badges, misleading precision/security/AI claims, hidden demo data, or unsupported states; **Tutor modes, Teacher/Student modes, Hint/Check/Practice/Exam claims, explanation depth, alternative methods, and shortcut help match actual capabilities only; no unrestricted conversational/AI claims; no fake derivations/practice keys; profile/level conciseness never hides conditions** | **PARTIAL** — P02 UI shows honest foundation status only ("Calculator features are not implemented yet"); no fake calculator keypad, no fake Tutor/CAS/graphing claims; legacy false shortcut claims remain open but isolated in prototype |
| G5 | Security Qualification | Threat model current (including Tutor/student threats); current official MASVS/MASTG reviewed with evidence; parser/student-input fuzzing and resource-budget tests pass; no `eval`/dynamic code; manifest audit (no `INTERNET` permission for core, no dangerous permissions, exported components minimized, `usesCleartextTraffic` absent/false); validated storage/import/progress tests; secrets scan clean; no debug flags/log sinks; signing key not in repo; no bundled/downloaded LLM/AI models; local-only progress, no external AI APIs/trackers; independent security review | **PARTIAL** — Current merged manifest JVM tests pass in both variants. Mission 04 debug APK manifest and signing evidence retained. Seeded parser robustness passed. Coverage-guided fuzzing, MASVS/MASTG, CVE patch, full privacy and independent review remain open. |
| G6 | Privacy, Child/Student, & Data Safety Compliance | No telemetry/analytics/ads/trackers; no account/cloud requirement; learning profiles/progress local-only, minimal, clearable; privacy policy accurately describes behavior; Play Data Safety declaration matches data flows; backup rules documented; no third-party network fonts/SDK phones; **child/student privacy and Google Play Families/audience requirements verified from current official sources before any student-facing release; any network feature separately approved/disclosed** | **PARTIAL** — No network/telemetry/ads; all 9 backup domains verified excluded in source XML, tests, and compiled APK (runtime OS/OEM backup testing `NOT RUN`); no student data yet; Data Safety/Play audience `NOT RUN` (no release) |
| G7 | Accessibility Qualification | TalkBack/semantics, keyboard-only operation, focus order, touch targets ≥48dp, contrast (WCAG AA target), font scale 200%, reduced motion, high contrast, RTL/Arabic/bidi math validation, large expandable solution area/timeline semantics, bilingual EN/AR explanation parity; manual/automated evidence on physical devices | **PARTIAL** — WCAG AA contrast verified for foundation palette (5 light + 5 dark pairs >= 4.5); Compose semantics/large text/responsive layout foundation present; TalkBack/keyboard/RTL/font-scale/200%/tablet NOT RUN |
| G8 | Compatibility & Device Qualification | Tested on documented **physical Android device** matrix via USB/ADB across approved API levels, portrait/landscape, phone/tablet/foldable, rotation/process-death/upgrade; actual device identity/OS/build/ABI and commands recorded; untested classes disclosed; no emulator runtime evidence; no critical defects; native library ABIs/page-size compatibility verified per current official requirements before release | **PARTIAL** — Mission 05 passed corrected debug APK smoke on HONOR JSN-L22 (API 29, arm64-v8a). Orientation NOT QUALIFIED. Android math, the remaining API levels and device classes, process death, RTL, TalkBack and font scale NOT RUN. [Mission 05 evidence](../reports/CAL-SOVEREIGN-ANDROID-FOUNDATION-DEVICE-SMOKE-05-REPORT.md). |
| G9 | Performance Qualification | Benchmarks for cold start, input latency, parse/eval/trace latency, graph frame rate, memory, battery, practice generation; budgets defined and met or exceptions documented; no blocking main thread; cancellation responsive; measurements recorded on named physical devices | **NOT MET** — No performance benchmarks in P02 foundation |
| G10 | Release Artifact & Signing Qualification | Signed AAB generated from clean verified commit; signature verified; versionCode/versionName correct; R8/optimization tested; no debuggable; SHA-256 artifact hash recorded; mapping file retained securely; signing keys/passwords outside repo; no secrets/LLM/AI model artifacts; Google Play policy & target API requirements verified at that time from official sources | **NOT MET** — Debug APK only (SHA-256 recorded); no release AAB; no production signing keys; targetSdk 35 requires upgrade for Play |
| G11 | Store/Testing & Publication Eligibility | Play Console app created only under approved plan; required testing tracks completed per current official rules; pre-launch report reviewed; listing/screenshots/description truthful about tutor/educational features (no fake AI/verification/unrestricted chat claims); declarations complete; Data Safety/child/audience/content ratings accurate; any Play registration/testing fees explicitly authorized separately; Director production approval recorded | **NOT MET** — No Play Console app; no testing tracks; no listings; no fees authorized |

---

## 3. Severity and Release-Blocking Policy

- **Critical or High severity vulnerabilities** with no fix: **release blocked**. An exceptional alternative disposition requires an explicit documented Director decision after Architecture Authority security review, recording risk, affected users, mitigations, and time limit. No silent waivers. (For this project, no such exception exists.)
- **Medium severity** security/privacy/correctness issues: must be fixed or explicitly risk-accepted with rationale before production; cannot be hidden from release notes/continuity.
- **Low severity**: track and schedule; must not become user-facing false claims.
- **Correctness defects** in promoted capabilities are treated as release blockers at the severity of their impact (wrong scientific/engineering results are at least High; financial/safety-relevant wrong results Critical).
- **Educational/tutor defects:** fabricated steps, fake hints/answer keys, false verification/AI claims, profile/level-dependent math, or hidden essential conditions/uncertainty/safety limitations are release blockers (at least High; safety-relevant omission Critical). Child/student privacy violations are at least High and block release without full remediation.
- **Zero fake features** has no waiver: a visibly fake control/claim must be removed or labeled truthfully before release.

---

## 4. Required Evidence Package at Release Candidate

1. Git commit SHA (clean tree), branch/upstream verification, private repository identity, and tagged version.
2. Local reproducible build command log; reused/pinned toolchain versions; SBOM/component list; dependency verification log; license/notice bundle; disk before/after accounting; confirmation no emulator/duplicate-toolchain/unauthorized cache changes.
3. Unit/contract/math/property/fuzz/UI/a11y/security/**physical-device**/performance reports with commands, versions, actual device identities/API levels, outcomes, and limitations; no emulator runtime evidence.
4. Feature Truth audit signed off against feature registry, including every Tutor/Teacher/Student mode, hint/check/practice/exam affordance, help entry, and marketing string; no fake AI/verification claims.
5. Derivation-trace fidelity and profile/level invariance evidence: real steps/rule IDs, mandatory fields, honest `TRACE_UNAVAILABLE`, same result/context across profiles/academic levels/L0–L6, essential conditions preserved, independently verified practice/exam answer keys, English/Arabic bidi parity.
6. Threat model update + independent security review + unresolved-risk register; no bundled/downloaded LLM models or external AI APIs.
7. Privacy policy, child/student audience assessment, and Data Safety declaration drafts mapped to verified data flows/permissions and local-only progress; Google Play Families/audience requirements verification notes from official sources.
8. Signed AAB + SHA-256; signature verification; manifest/permission dump; no-debuggable check; mapping file location.
9. Accessibility and RTL/Arabic test evidence, including large solution workspace/timeline semantics.
10. Google Play requirement verification notes with access dates (official sources) for target API, testing requirements, data safety, child/family policies, and native-library compatibility.
11. CI/Actions governance evidence: no unauthorized workflow/run; any approved CI adheres to `CI_RESOURCE_GOVERNANCE.md`; zero unauthorized spending.
12. Director approval record and continuity update.

---

## 5. Prohibited Actions (Current and General)

- No release signing key generation, no production AAB, no Play Console publication, no billing profile, no cloud infrastructure, no paid service activation, no bundled/downloaded AI/LLM model, no workflow or Actions run in P00/P01, and none in any phase without explicit Director authorization.
- No committing keystores, passwords, tokens, `local.properties`, or secrets to Git or documentation.
- No shipping debug builds, hidden telemetry/analytics, fake "Verified"/"Certified" badges, fabricated tutor derivations, fake answer keys, or unrestricted conversational/AI claims.
- No claiming safety-critical engineering certification, official exam equivalence, or live currency rates without verified basis.
- No force push/history rewrite, destructive reset/clean, automatic stash, or bypassing independent review.
- No deploying/ enabling GitHub Pages for the legacy prototype, no emulator as release evidence, no duplicating toolchains/caches or installing emulators/AVDs/system images, no unauthorized CI or paid GitHub security products.
- No assuming closed testing requires a fee; verify current official Play rules, and obtain separate Director approval for any registration/testing cost.
- No storing another agent's unverified work as accepted; all claims must be evidenced.

---

## 6. Historical Gate Evaluation Snapshot (P02 Closure — Mission 04, 2026-12-19)

| Item | Evaluation |
|---|---|
| Product release eligibility | **NOT ELIGIBLE** — P02 foundation only (no calculator product features); `targetSdk 35` requires separately authorized API 36+ (`AGP >= 8.9.1`) toolchain upgrade for Google Play; release signing & AAB not created |
| P00 / P01 foundation & governance | P00 provisionally accepted architecturally; P01 bounded independent review accepted by GPT-6.2 at `1a52bce...` |
| P02 Android foundation | **`PARTIAL` after Mission 04** — all local security, backup compilation, merged/packaged manifest allowlist, `apksigner` v2 debug verification, 23 JVM tests, lint (0 errors / 2 documented warnings), 598/598 supply-chain provenance/PGP/license/OSV checks, cache forensics, and API 36 inventory closed; physical USB device smoke of rebuilt corrected debug APK (`00B3D3A4...`) remains `BLOCKED` / `NOT RUN` (no USB device connected) |
| Legacy web prototype classification | **LEGACY REFERENCE PROTOTYPE — NON-PRODUCTION — NOT RELEASE QUALIFIED** — preserved byte-identical, not deployed, all findings open |
| Known security advisories (OSV.dev, 2026-12-19) | **0** in shipped runtime components (`81/81`), **0** in test components (`7/7`), **16** in offline build-tool-only components (tracked for future AGP/Kotlin upgrade) |
| Tutor/educational/adaptive capabilities | `PLANNED` only (Feature Registry F-126–F-140); no implementation or release evidence |
| Spending / financial commitments | Zero made; no paid service/SDK/API/GitHub product; Google Play registration/testing fees not authorized or estimated here |
| Signing keys / AAB | No production signing keys and no AAB generated (debug keystore reused for debug APK only) |
| GitHub Actions workflows/runs | Zero workflows; zero runs; repository-level Actions verified `{"enabled":false,"sha_pinning_required":false}` |

Acceptance of P00, P01, or P02 foundation work does not approve any release, Play publication, P03 start, or spending. Separate Director decisions are listed in the mission reports and continuity.

---

## 7. Changes After Mission 06 (P03 Exact Kernel, 2026-12-19)

Section 6 is the Mission 04 snapshot and is left as recorded. What changed since:

| Item | Evaluation |
|---|---|
| Product release eligibility | **NOT ELIGIBLE** — unchanged; the kernel is not wired into the app |
| G3 | **PARTIAL** — see the gate table; executor evidence only |
| CVE-2026-53914 (Kotlin Gradle plugin 2.1.0, build tool) | BOUNDED_OFFLINE_ACCEPT for Mission 06 only; **patch/release gate OPEN** (`DEPENDENCY_AND_LICENSE_REGISTER.md`) |
| Signing, AAB, Play, CI, spending | Unchanged: none |

## 8. Changes After Closure 06A (2026-12-19)

| Item | Evaluation |
|---|---|
| Product release eligibility | **NOT ELIGIBLE** — unchanged; the kernel is not wired into the app |
| G3 | **PARTIAL** — corrections for M06-R01 to R06 have executor evidence; independent acceptance pending |
| G5 | **PARTIAL** — unchanged; seeded random testing only, no coverage-guided fuzzing or MASVS/MASTG review |
| CVE-2026-53914 | BOUNDED_OFFLINE_ACCEPT extended for 06A only; **patch/release gate OPEN** |
| Signing, AAB, Play, CI, spending | Unchanged: none |

## 9. Changes After Follow-up 06A-FINAL (2026-12-19)

| Item | Evaluation |
|---|---|
| Product release eligibility | **NOT ELIGIBLE** — unchanged; the kernel is not wired into the app |
| G3 | **PARTIAL** — corrections for A01 and A02 have executor evidence; independent acceptance pending |
| CVE-2026-53914 | BOUNDED_OFFLINE_ACCEPT extended for 06A-FINAL only; **patch/release gate OPEN** |
| Signing, AAB, Play, CI, spending | Unchanged: none |

## 10. Pre-P04 audit checkpoint (2026-12-19 UTC)

Mission 05 supersedes the blocked smoke entry in §6. The pre-P04 audit refreshed the two app JVM variants and the standalone exact kernel. The Director’s internal build-risk disposition applied only to the selected guarded tasks. P04 implementation and release remain gated. [Audit and actual evidence](../reports/CAL-SOVEREIGN-PRE-P04-FINAL-AUDIT-REPORT.md).

## 11. Independent pre-P04 acceptance (2026-12-20)

P03 source/host-JVM scope accepted in [independent review](../reports/PRE-P04-INDEPENDENT-ACCEPTANCE.md). Private publication verified; no release gate is promoted by this acceptance. Neon design-only preparation pending Director launch; no new build exception.

## 12. P04 first-slice native implementation (`CAL-P04-NEON-IMPLEMENTATION-07B`, 2026-12-20)

Product release eligibility remains **NOT ELIGIBLE**. Commit `092d56e25ba26b04d04cc4e98cd110e899802044` implemented `:core:designsystem` and the first real native Instrument calculator slice wired exclusively to the accepted P03 `ExactEngine`. Fresh guarded host-JVM verification passed 865 cases (0 failed/errors/skipped), `lintDebug`/`lintRelease` passed (0 errors, 2 historical warnings), and one internal debug QA APK (`4FFD91AA...`) passed manifest allowlist, 9-domain backup compilation, and `apksigner` v2 debug checks. CVE-2026-53914 (`KGP 2.1.0`) was governed under Director-authorized `BOUNDED_OFFLINE_ACCEPT` for this mission's internal offline tasks only; patch gate, API 36+ upgrade, Gradle signature enforcement, physical-device/accessibility/performance qualification, release signing/AAB, and independent acceptance remain OPEN / `NOT RUN`. [07B report](../reports/CAL-P04-NEON-IMPLEMENTATION-07B-REPORT.md).

## 13. P04 07B-FINAL qualification (2026-12-20)

The one guarded follow-up debug APK (SHA-256 `924F3087F31D34F036B1D4EF2121C10296E4E91D7CEC60C8F68DFB267617F654`) supersedes the 07B device candidate. The original order’s packaging-count deviation is retained in the closure report. The 879 host-JVM cases, lint and debug signature/manifest evidence leave release **NOT ELIGIBLE**. Independent source acceptance, Director device authorization, runtime qualification and all open build/release gates still apply. [Closure evidence](../reports/CAL-P04-NEON-IMPLEMENTATION-07B-FINAL-REPORT.md).
