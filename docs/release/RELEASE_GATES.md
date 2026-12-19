# RELEASE GATES AND ANDROID RELEASE STRATEGY

**Document ID:** REL-GATES-001  
**Mission of origin:** CAL-SOVEREIGN-FOUNDATION-01  
**Status:** Proposed release governance for future Android releases. **Current release eligibility: NOT ELIGIBLE — no Android application, build, or release artifact exists; P00 is a foundation mission, not product acceptance.**

Google Play requirements (target API level, testing-track rules for new personal developer accounts, data safety, native library page-size compatibility, billing policies, etc.) are **time-sensitive**. They were NOT fetched in this mission and must be verified from official Google Play Developer Help / Play Console policy pages at P02, P14, and P15 before any decision or declaration. No assumed requirement is frozen here.

---

## 1. Release Pipeline (Future, P14/P15)

```
Verified commit (clean Git worktree, no secrets)
  → Reproducible/traceable release build (pinned toolchain, locked/verified dependencies, SBOM)
  → Automated test evidence (unit, contract, math oracle, property/fuzz, UI, a11y, security scans)
  → Independent review (Architecture Authority / GPT-6.2) + Director approval
  → Release signing (key outside repo; secure custody; Play App Signing plan if approved)
  → Signed Android App Bundle (.aab) + optional universal APK for internal verification
  → Artifact verification (signature, manifest/permissions, no debuggable, no secrets, hash recorded)
  → Store listing & declarations (privacy policy, Data Safety, truthful screenshots/copy)
  → Required Play testing tracks (as applicable at that time) → production eligibility
  → Director production approval → controlled rollout
```

No release may skip gates or self-approve. Implementing agents produce evidence; independent reviewer/director accept.

---

## 2. Gate Definitions

| Gate | Name | Requirements / Evidence | Current P00 Status |
|---|---|---|---|
| G0 | Governance & Scope Compliance | Approved mission/scope; continuity updated; no unapproved modifications; Engineering Constitution compliance; Director authorization for prior phase | P00 only; release gate chain `NOT MET` |
| G1 | Toolchain & Build Integrity | Pinned Gradle wrapper; verified JDK/SDK/AGP/Kotlin/Compose compatibility against official docs at build time; dependency locking + Gradle dependency verification; SBOM generated; clean build from documented commands; no snapshot/dynamic deps; no unreviewed plugins (`FAIL — no Android build exists` is expected; `NOT MET`) | NOT MET (no build) |
| G2 | Dependency & License Compliance | Every shipped dependency in register with verified license text; transitive graph reviewed; obligations/notices included; no unapproved GPL/AGPL/LGPL/proprietary/ambiguous components; no paid/metered SDK/API requiring billing; known CVE review performed; replacement/mitigation plans where applicable | NOT MET (register is candidate-only) |
| G3 | Mathematical Correctness Qualification | Per-feature mathematical verification evidence: hand-derived/golden cases, domain/branch/assumption tests, precision/exactness labels, solver completeness semantics (`NO_SOLUTION` only when proven; non-convergence → `INCONCLUSIVE`/`RESOURCE_LIMIT`), differential oracle results with versions, precision/rounding evidence, no display-string round-trip; declared limitations documented | NOT MET (no Android product; legacy web FAILs correctness) |
| G4 | Feature Truth Qualification (Zero Fake Features) | Audit of every visible control/menu/shortcut/mode/badge against Feature Registry: no fake buttons, no placeholder success, no unverified "verified" badges, no misleading precision/security claims, no hidden demo data, unsupported states clearly reported; help/shortcuts match actual behavior; marketing copy substantiated | NOT MET (legacy prototype has confirmed false shortcut claims & defect findings) |
| G5 | Security Qualification | Threat model current; MASVS/MASTG current official versions reviewed with evidence; parser/input fuzzing and resource-budget tests pass; no `eval`/dynamic code; manifest audit (no `INTERNET` permission for core, no dangerous permissions, exported components minimized, `usesCleartextTraffic` false/no network config); storage validation tests; import/export validation; secrets scan clean; no debug flags/log sinks; signing key not in repo; independent security review by Architecture Authority or designated reviewer | NOT MET (no Android artifact; legacy web has open findings) |
| G6 | Privacy & Data Safety Compliance | No telemetry/analytics/ads/trackers; no data collection beyond local user data; privacy policy accurately describes behavior; Play Data Safety declaration matches actual data flows; permission rationale; backups policy documented; no third-party network fonts/SDK phones; any future network feature separately approved and disclosed | NOT MET (no app/declarations; legacy loads external fonts) |
| G7 | Accessibility Qualification | TalkBack/semantics, keyboard-only operation, focus order, touch targets ≥48dp, contrast (WCAG AA target), font scale 200%, reduced motion, high contrast, RTL/Arabic/bidi math validation; manual and automated evidence on device/emulator; known issues triaged | NOT MET |
| G8 | Compatibility & Device Qualification | Tested on documented emulator/device matrix across supported API levels, portrait/landscape, phone/tablet/foldable; install/upgrade/rotation/process-death scenarios; no critical defects; native library ABIs/page-size compatibility verified per current official requirements before release | NOT MET |
| G9 | Performance Qualification | Benchmarks for cold start, input latency, parse/eval latency, graph frame rate, memory, battery; budgets defined and met or exceptions documented; no blocking main thread; cancellation responsiveness | NOT MET |
| G10 | Release Artifact & Signing Qualification | Signed AAB generated from clean verified commit; signature verified; versionCode/versionName correct; R8/optimization tested; no debuggable; SHA-256 artifact hash recorded; mapping file retained securely; signing keys/passwords outside repo; Google Play policy & target API requirements verified at that time from official sources | NOT MET (no keys/artifacts generated in P00) |
| G11 | Store/Testing & Publication Eligibility | Play Console app created only under approved plan; required testing tracks completed per current rules; pre-launch report reviewed; listing/screenshots/description truthful; declarations complete; Data Safety & content rating accurate; any Google Play registration/testing fees explicitly authorized separately; Director production approval recorded | NOT MET |

---

## 3. Severity and Release-Blocking Policy

- **Critical or High severity vulnerabilities** with no fix: **release blocked**. An exceptional alternative disposition requires an explicit documented Director decision after Architecture Authority security review, recording risk, affected users, mitigations, and time limit. No silent waivers. (For this project, no such exception exists.)
- **Medium severity** security/privacy/correctness issues: must be fixed or explicitly risk-accepted with rationale before production; cannot be hidden from release notes/continuity.
- **Low severity**: track and schedule; must not become user-facing false claims.
- **Correctness defects** in promoted capabilities are treated as release blockers at the severity of their impact (wrong scientific/engineering results are at least High; financial/safety-relevant wrong results Critical).
- **Zero fake features** has no waiver: a visibly fake control/claim must be removed or labeled truthfully before release.

---

## 4. Required Evidence Package at Release Candidate

1. Git commit SHA (clean tree) and tagged version.
2. Reproducible build command log; toolchain versions; SBOM/component list; dependency verification log; license/notice bundle.
3. Unit/contract/math/property/fuzz/UI/a11y/security/device/performance reports with commands, versions, outcomes, and limitations.
4. Feature Truth audit signed off against feature registry.
5. Threat model update + independent security review + unresolved-risk register.
6. Privacy policy and Data Safety declaration drafts mapped to verified data flows/permissions.
7. Signed AAB + SHA-256; signature verification; manifest/permission dump; no-debuggable check; mapping file location.
8. Accessibility and RTL/Arabic test evidence.
9. Google Play requirement verification notes with access dates (official sources) for target API, testing requirements, data safety, native-library compatibility.
10. Director approval record and continuity update.

---

## 5. Prohibited Actions (Current and General)

- No release signing key generation, no production AAB, no Play Console publication, no billing profile, no cloud infrastructure, no paid service activation in P00 (or any phase without explicit Director authorization).
- No committing keystores, passwords, tokens, `local.properties`, or secrets to Git or documentation.
- No shipping debug builds, no hidden telemetry/analytics, no fake "Verified"/"Certified" badges.
- No claiming safety-critical engineering certification or live currency rates without verified basis.
- No force push/history rewrite or bypassing independent review.
- No storing another agent's unverified work as accepted; all claims must be evidenced.

---

## 6. Current Gate Evaluation Summary (P00)

| Item | Evaluation |
|---|---|
| Product release eligibility | **NOT ELIGIBLE** — no Android application exists |
| Foundation mission completion | Intended `COMPLETE` upon preservation/doc verification (see final report), pending Director acceptance |
| Legacy web prototype readiness | **NOT RELEASE-READY** — critical correctness defects, stored XSS sink, false advertised shortcuts, placeholder service worker, external network fonts, no tests |
| Unresolved known critical/high security vulnerabilities in a shippable Android artifact | None exist because no artifact exists; legacy web findings are documented and must not be ported |
| Spending / financial commitments | None made; Google Play registration/testing fees not authorized, not estimated here (amounts change; verify official Play Console at P14/P15) |
| Signing keys / AAB | Not generated |

Acceptance of the foundation mission does not approve any release, dependency, architecture option, or spending. Separate Director decisions are listed in the final report.
