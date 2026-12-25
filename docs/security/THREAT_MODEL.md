# INITIAL SECURITY THREAT MODEL

**Document ID:** SEC-TM-001  
**Mission:** CAL-SOVEREIGN-FOUNDATION-01; educational/adaptive and P01 repository scope consolidated under CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02  
**Status:** Legacy threat evidence and Android design-time register. P02 adds a native foundation surface. P03 adds a standalone JVM parser and kernel. Tutor/adaptive implementation is planned.
**Reference frameworks (listed in execution order; NOT INSPECTED in this or the P01 mission):** OWASP MASVS (https://mas.owasp.org/MASVS/), OWASP MASTG (https://mas.owasp.org/MASTG/), Android platform security guidance, secure supply-chain practices, Google Play Families/audience privacy policies.

Framework mapping below uses commonly published MASVS v2 category names (STORAGE, CRYPTO, AUTH, NETWORK, PLATFORM, CODE, RESILIENCE, PRIVACY). Exact control identifiers and test procedures must be verified against the official MASVS/MASTG versions at P02 and P12 before claiming compliance. No certification or compliance claim is made here.

---

## 1. Scope and Assets

### 1.1 In scope
- Preserved legacy web prototype in `D:\Job\calculator` (static files, browser execution, localStorage, external fonts, clipboard) — **LEGACY REFERENCE PROTOTYPE — NON-PRODUCTION — NOT RELEASE QUALIFIED**, never deployed.
- Planned offline Android scientific calculator (Kotlin/Compose, local persistence, expression parser, math engines, history, notebook, future recognition/import/export).
- Planned Intelligent Tutor and adaptive experience (structured derivations/explanations, profile/level presentation, hints, student-step checking, local practice/exam generation, local learning progress, English/Arabic output). None of these exist in P01; requirements are design-time only.
- Development and release supply chain (Git, private repository, dependencies, build tooling, signing, publication, CI resource governance).

### 1.2 Assets
| Asset | Why it matters |
|---|---|
| Mathematical correctness of results | Wrong results can cause financial, academic, engineering, or safety harm; trust is the product's core value |
| User-entered expressions, history, notes, variables | May contain personal, academic, or proprietary engineering data |
| Learning profile, explanation preferences, learning progress, and student-entered steps | May contain student/minor data, academic performance, or personal learning difficulties; must remain local and minimal |
| Local app integrity and availability | User relies on offline computation; crashes/corruption destroy work |
| Device privacy | No exfiltration of input/history; no tracking; minimal permissions |
| Source and build integrity | Tampered dependencies/builds can inject code or steal signing keys |
| Signing keys and publication credentials | Compromise enables malicious updates |
| User trust and truthful claims | Fake verification/security claims are both ethical and legal/reputational risk |

### 1.3 Out of scope for P00
No backend, account system, cloud sync, payment, or telemetry exists or is authorized. Those would require a new threat model. Physical device attacks beyond OS sandbox, and nation-state hardware implants, are not addressed beyond standard platform assumptions; no absolute security is claimed.

---

## 2. Actors and Trust Boundaries

| Actor / Boundary | Trust level | Notes |
|---|---|---|
| User | Trusted operator, untrusted input source | User may paste untrusted expressions, files, notebook content, or future camera images |
| Local storage (browser localStorage / future Android private storage) | Untrusted on read | Can be corrupted, tampered (root/backup/browser devtools), or migrated from older versions |
| Mathematical input text | Untrusted | Could target parser recursion, regex DoS, numeric blowups, injection into logs/UI/HTML |
| Imported notebooks/files/images (future) | Untrusted | Path traversal, oversized payloads, malicious serialized content, parser exploits |
| External network (Google Fonts in legacy web) | Untrusted / privacy-relevant | Third-party request leaks IP/user-agent and breaks offline purity |
| Third-party dependencies | Conditional trust after verification | License/security/maintenance/supply-chain risk; no unreviewed adoption |
| Build/release environment | High trust if protected | Signing keys, tokens, CI credentials; never in repo |
| Future local recognition models | Untrusted data inputs | Model files must be integrity-checked; OCR output is untrusted text fed to bounded parser |
| Android OS / other apps | Platform security boundary | Private app storage; non-exported components; no `INTERNET` permission for core |

**Trust boundary crossings:** keyboard/paste/clipboard → expression parser; storage → domain model; imports → validated schema; dependencies → build; build → signed artifact; app → user display (must avoid UI injection/spoofing and misleading labels).

---

## 3. Threat Register

Severity reflects potential impact and realistic exploitability in the product context. Status reflects P00 evidence only.

### 3.1 Threats against the current web prototype (observed or directly applicable)

| ID | Threat | Evidence / Location | Severity | Current disposition |
|---|---|---|---|---|
| TM-W01 | **Stored DOM XSS via history result**: `renderHistory()` injects `entry.result` and `entry.id` into `innerHTML` without escaping; `entry.expression` is escaped but `result` is raw in both visible text and `aria-label`. Tampered localStorage (or future imported history) yields script/event-handler execution. | `app.js:531-535`, `escapeHtml` only on expression (`app.js:533`). Harness T15 confirmed `<img src=x onerror=alert(1)>` passes raw into `innerHTML`. | High (unsafe sink pattern; exploitability requires control of localStorage today) | OPEN in legacy prototype; must not be ported to Android |
| TM-W02 | **Corrupt/untrusted persisted state crashes logic**: `JSON.parse` result fields are not type-validated; non-array `history` causes `State.history.unshift is not a function`; string `memory` enables coercion/concatenation; theme/angle values unsanitized. | `app.js:148-161`; T16 observed `TypeError` on `addToHistory` after loading string history. | Medium | OPEN in legacy |
| TM-W03 | **Data leaves device via external font requests**: Google Fonts CSS/font requests on every load, plus duplicate import; leaks IP/user-agent and breaks fully offline behavior; no CSP/SRI. | `index.html:7-9`, `styles.css:5` | Medium (privacy/availability; not a direct compromise) | OPEN in legacy; native target will bundle local fonts/design assets or system fonts only, no runtime network |
| TM-W04 | **Clipboard exposure / spoofing**: result copied via clipboard API; fallback uses deprecated `execCommand`; toasts could be confused; no sensitive-data classification. User-initiated copy is expected functionality. | `app.js:779-806` | Low | Accepted UX risk in legacy; native uses scoped clipboard and clear user action |
| TM-W05 | **Placeholder/security-relevant misconfiguration**: Service worker tries to register missing `/sw.js` silently; no manifest; no CSP; app claims "Precision Engine" without verification. | `app.js:953-959`; `index.html:6,53` | Low–Medium (truthfulness/trust; missing SW is functional defect) | OPEN; must not claim PWA/offline caching capability |
| TM-W06 | **Resource exhaustion / unbounded input**: no input length cap (200-digit input accepted T19); unary ops cheap, factorial capped at 170; browser tab remains single-threaded; no timeout except silent `clearAll` timers. | `app.js:363-376`, `855-861`, `350,415` | Low in current feature set; Medium risk if ported to advanced engines | OPEN; native target mandates budgets (see §4) |
| TM-W07 | **Division/domain failure leaks and state confusion**: errors displayed as plain `"Error"` state strings that can be fed into operators (`Error + ` T17); domain errors auto-reset all state after 1.5 s (data loss). | `app.js:346-351, 404-417, 453-462`; T8, T17, T25, T26 | Medium (integrity/availability of user work, misleading state) | OPEN; engine contract fixes via structured states and no destructive reset |
| TM-W08 | **No secrets present (positive assurance)**: no API keys, tokens, private keys, credential URLs found in inspected files. | Full read of four files; grep for external patterns | Info | Maintain rule: no secrets in source/repo |
| TM-W09 | **No `eval` / dynamic code execution (positive assurance)**: no `eval`, `new Function`, dynamic script creation, `document.write`, `fetch`, XHR, WebSocket in `app.js`. DOM built from internal templates; one unescaped stored field is TM-W01. | `app.js` grep in audit §4 | Info | Preserve no-eval policy in native architecture |

### 3.2 Threats against the target Android application (design-time; no implementation yet)

| ID | Threat | Attack vector | Target controls | MASVS category (verify version at P02) |
|---|---|---|---|---|
| TM-A01 | Arbitrary code execution via mathematical input | User/pasted expression uses host-language constructs; implementation tempted to use expression evaluation libraries backed by scripting (JS/Groovy/etc.) or WebView `JavascriptInterface` | Dedicated bounded lexer/parser → typed AST → interpreted pure-Kotlin engines; no eval/script engines; no WebView for core; allowlist grammar; disallow dynamic class loading | CODE, PLATFORM |
| TM-A02 | Parser stack overflow / algorithmic complexity DoS | Deep nesting `((((…))))`, enormous chains, expensive regex, pathological Unicode | Iterative or depth-counted parser; max input chars/tokens/AST depth; no backtracking regex on user input (or bounded RE2-style/DLE); fuzz tests; `RESOURCE_LIMIT` structured error | CODE, RESILIENCE |
| TM-A03 | Computation resource exhaustion (CPU/memory/battery) | Huge exponentiation/factorial/factorization, high precision, symbolic blowup, dense graph sampling | Per-request budgets (input/depth/precision/iterations/sampling/time/memory/concurrency), cooperative cancellation, off-main-thread execution, worker isolation where engines can't cancel; no silent full state wipe | RESILIENCE |
| TM-A04 | Memory exhaustion / OOM via history, import, or large outputs | Imported multi-GB notebook, giant expression list, huge output expansion | File size/entry/record limits; streaming/bounded parse; schema validation; truncate/deny with clear error | RESILIENCE, STORAGE |
| TM-A05 | UI injection / spoofing through untrusted text | User expression containing HTML/Unicode control/bidi spoofing rendered as markup or misleading symbols | Compose text only (no HTML/WebView for math); sanitize control chars; treat bidi controls explicitly in expression display; localized labels; no HTML rendering of user data | PLATFORM, CODE |
| TM-A06 | Data leakage through logs/backups/clipboard | Expressions/notes with personal/engineering data written to logcat, crash reports, auto-backup, shared clipboard | No telemetry/crash SDKs; no expression content in logs; backup rules reviewed; clipboard only on explicit user copy; private storage; no `INTERNET` permission for core | PRIVACY, STORAGE |
| TM-A07 | Local storage tampering/corruption | Modified DB/preferences, older schema, partial writes; tampered values fed to UI/state | Typed schema + validation + migration; treat stored data as untrusted; bounded fields; safe error state; never deserialize executable content; no SQL injection (parameterized DAO/Room) | STORAGE, CODE |
| TM-A08 | Component exposure / IPC abuse | Exported activities/services/receivers/providers, deep links, intents with attacker-controlled extras/files | Explicit `android:exported` (false unless required); no unnecessary exported components/services; validate all intent/URI/file inputs; share only via SAF/system shares with `content://` grants; no `usesCleartextTraffic` | PLATFORM |
| TM-A09 | Permission overreach / privacy violation | Requesting INTERNET, storage, contacts, location, camera without approved feature | Default zero dangerous permissions; core math requires none; camera only if recognition phase approved, runtime permission, local-only processing; no ads/analytics SDKs | PRIVACY, PLATFORM |
| TM-A10 | Malicious import/export content | Crafted notebook/CSV/image causing parser exploit, path traversal, XXE/zip bomb, oversized decompression | Versioned non-executable formats (e.g., JSON schema) with strict limits; no XML external entities; no arbitrary zip extraction; validate before domain ingestion; tests with fuzz corpus | CODE, STORAGE |
| TM-A11 | Dependency / supply-chain compromise | Typosquatted/abandoned library, malicious Gradle plugin, vulnerable transitive dep, unverified binary | Allowlisted dependencies; authoritative source/license/CVE review; version catalog + lockfiles; Gradle dependency verification (checksums/signatures); no dynamic/snapshot versions; SBOM; reviewed update process | CODE, RESILIENCE |
| TM-A12 | Build/release pipeline compromise and signing-key theft | Keys in repo/env logs, debug build shipped, unsigned/tampered artifact, compromised CI | Signing keys generated/held outside repo under Director control; release keystore password via secure env/secret manager not committed; release build verification; Play App Signing (when approved) with upload-key protection; no force-push; commit/release integrity checks; reproducible build posture assessed | RESILIENCE, CODE |
| TM-A13 | Spoofed verification/capability claims | UI shows "Verified" without verification or hides assumptions; fake precision | Engine contract provenance/verification records; feature registry statuses; UI renders only backed statuses; review/test gate before enabling labels; no fake placeholders | (Product integrity; supports CODE) |
| TM-A14 | Network/privacy regression via optional features | Future update/recognition fetches remote data or adds silent analytics | Architecture review + manifest/network permission diff gate; any network feature requires explicit Director approval, privacy review, disclosure, and updated threat model; offline core remains functional | PRIVACY, NETWORK |
| TM-A15 | Path traversal/unsafe file handling in export/import | User-chosen filename with `../`, overwriting app/other files | Use Android Storage Access Framework / app-scoped storage; sanitize display names; never concatenate raw paths; no arbitrary filesystem access | PLATFORM, STORAGE |
| TM-A16 | Denial via malformed Unicode/locale input | Mixed RTL/LTR, combining marks, homoglyphs, invalid UTF-8, huge grapheme clusters | Unicode normalization policy, code-point length limits, grapheme-safe display truncation, fuzz tests; diagnostics with spans not raw HTML | CODE |

### 3.3 Future/sensitive capability threats (phase-gated)

| ID | Threat | Notes |
|---|---|---|
| TM-F01 | Recognition/OCR manipulation | Malicious images, misleading OCR output feeding expressions, camera permission/privacy, proprietary SDK tracking. Local-only requirement; OCR text treated as untrusted parser input; no cloud OCR/AI APIs; explicit Director approval and SDK review required at P11. |
| TM-F02 | Scientific notebook data exposure/sync | Notebooks may contain proprietary work; no cloud sync by default; exports user-initiated; encryption-at-rest option (if ever added) uses Android Keystore/audited libs, never custom crypto. |
| TM-F03 | Unsafe engineering/safety-critical reliance | Users may treat results as certified engineering approval. Product must state scope limitations in UI/docs; no certification claims; assumptions/units/uncertainty prominent. |
| TM-F04 | Stale/currency data misrepresentation | No live currency data without verified source; offline tables must show date/source; no claim of live rates. |
| TM-F05 | Engine isolation failures | If a third-party symbolic/numeric library cannot enforce cancellation/timeouts, it must not run unbounded on UI thread; isolate in worker/process with termination budget before production approval. |

### 3.4 Educational, adaptive, and child/student privacy threats (planned capabilities; design-time)

| ID | Threat | Attack vector | Target controls (not implemented yet) |
|---|---|---|---|
| TM-A17 | **Explanation/derivation spoofing or depth overclaim** | UI/presentation invents steps, hides assumptions/conditions at concise levels or Teacher Mode, or shows fake “verified”/AI-quality labels | Explanation consumes only structured derivation steps with input/output/rule/conditions/assumptions/verification/limitations; `TRACE_UNAVAILABLE` honest; L0–L6/profile invariance tests; zero-fake-feature audit; no LLM-generated explanations |
| TM-A18 | **Child/student privacy violation or misclassified audience** | Learning profiles/progress or student work collected via account/tracker/analytics, leaked through backup/logs, or app distributed to children without required Play Families/audience review | Local-only validated progress/preferences; no accounts, telemetry, ads, trackers, or external AI APIs; minimal data, user clear/delete; backup rules reviewed; child privacy and Google Play audience/families requirements verified from current official sources before any release |
| TM-A19 | **Student-step/hint/check bypass or input attack** | Malicious/pathological student-entered steps exploit parser, checker, bidi/HTML rendering, or mark invalid work accepted | Student input treated as untrusted bounded input; Compose text only, no HTML; checker validates against real rule/condition records; reports mismatch/unsupported/inconclusive truthfully; fuzz/resource tests |
| TM-A20 | **Practice/exam generator emits wrong or poisoned exercises** | Unvalidated generator parameters, unverified or tampered local exercise bank/answer keys, unsafe imported question packs | Deterministic bounded local generators; validated parameters; independently verified answer keys; versioned/validated local content; reject corrupt/oversized imports; no dynamic code |
| TM-A21 | **AI/LLM/model or paid-service supply-chain creep** | Bundling DeepSeek/Nemotron/other model, downloading AI weights, calling external AI/OCR/math APIs, or adding tracking/paid SDK to deliver “intelligence” | Zero-cost policy; no mandated `INTERNET` permission; dependency register; review rejects model binaries/downloads and external AI APIs; deterministic local classification/strategy/explanation only; no unrestricted conversational claims |
| TM-A22 | **Localization/bidi mathematical spoofing** | Bidi control characters, RTL mirroring, or faulty Arabic/English strings reorder operators/signs or drop conditions/limitations | Structured math rendering with bidi isolation; resource keys tied to steps/rules; bilingual parity tests; control-character policy; never render untrusted bidi text as authoritative math |
| TM-A23 | **Optional platform text-to-speech data leakage** | Device TTS engine sends explanation text off-device or depends on non-local voices | Only if P10 explicitly approves optional TTS; verify local/offline voice behavior and platform terms before enabling; no explanation text sent to external services; otherwise TTS remains unimplemented |

---

### 3.5 Saved exact history and localized input (P04 source candidate, 2026-12-24, `NOT RUN`)

Source `9e59744dd2a0e16db32c7fc8ee47063094304653` / `ccb53146329146a76e29d4b29769414db278781e`. These refine TM-A04, TM-A05, TM-A07, TM-A13 and TM-A16.

| ID | Threat | Control in source | Remaining risk |
|---|---|---|---|
| TM-H01 | A changed or crafted history file with a recomputed SHA-256 is accepted | Every field and every rule between fields is checked again; one violation rejects the whole file | Someone who can write private app storage can still store a well-formed false record |
| TM-H02 | A saved value or answer gains live authority | Saved premises get their own unverified origin; a replay calculates afresh and never becomes Ans; the live bank refuses the origin | An explicit store from a replay result is allowed and marked unchecked. The mark is not carried beyond that value |
| TM-H03 | Declared lengths or counts exhaust memory | Caps and remaining minimum-frame bytes are checked before allocation. Only a schema-2 prefix earns the larger read limit | Schema 2 is read whole on the storage worker under a conservative 7,210,748-byte framing ceiling |
| TM-H04 | An upgrade loses records or reports false success | Confirmed action, read-back check, atomic replacement, visible failure, no automatic retry | Behavior on power loss depends on the platform and is `NOT RUN` |
| TM-H05 | A late completion or refresh restores cleared history | Original logical-intent permit, post-publication authority check, and UUID-bound update of an existing record | Android lifecycle timing is `NOT RUN` |
| TM-H06 | Look-alike numerals or format characters change what is calculated | Closed digit range, verifier with its own digit table, all other characters refused | Similar-looking digits inside the accepted range are ordinary input |
| TM-H07 | Bidirectional layout shows a different calculation from the one evaluated | Expressions with Arabic-Indic digits are drawn left to right. Raw text supplies evaluation, storage, clipboard, and accessibility text and selection | Drawing and accessibility on a real device are `NOT RUN` |
| TM-H08 | Saving named values keeps more personal data than expected | Opt-in or confirmed upgrade under a disclosure; only the named values are stored; clear and delete stay available; backups stay excluded | The file is not encrypted |

---

## 4. Required Controls (Design Requirements)

### 4.1 Input, parser, and computation
- Strict input size limits at UI/platform boundary AND in parser (defense in depth). Proposed initial ceilings for P03 (to be finalized with benchmarks): input text ≤ 4,096 code points for keypad/expression bar, AST depth ≤ 128, tokens ≤ 2,048, precision ≤ documented maximum per engine, wall-clock deadline ≤ e.g. 2–5 s default for interactive computation with cancellable extension. These numbers are **proposals**, not implemented limits. The P03 kernel's implemented limits are in `docs/mathematics/ENGINE_CONTRACT.md` §12.4; its tree-depth limit is 4,096 with iterative traversal, not the 128 proposed here (decision D-03).
- No `eval`/`Function`/dynamic classloading/script engines for expressions.
- Parser produces spans for diagnostics; never logs raw secrets.
- Engines pure, deterministic, budget-aware; result states structured per `ENGINE_CONTRACT.md`.
- No destructive automatic state clearing on errors/timeouts.

### 4.2 UI and output
- No HTML/WebView rendering of user expressions; Compose text with explicit bidi/control handling.
- All strings localized via resources; no concatenation of untrusted strings into formats that change meaning.
- Verification/precision badges only from structured provenance; approximation clearly labeled.

### 4.3 Storage
- Private app storage; typed schema with versioning/validation; bounded sizes; safe migration; no executable serialization (no Java/Kotlin object serialization, no `eval`-like formats).
- Backup configuration explicitly reviewed before release; no cloud sync by default.
- Clear-all/history deletion works without leaving recoverable copies in caches/logs (best-effort within Android storage semantics).

### 4.4 Android platform configuration (release checklist inputs)
- `uses-permission`: none for core math; explicitly no `android.permission.INTERNET` unless an approved feature requires it (with separate review).
- All components non-exported unless strictly required; no exported services/receivers; deep links only if approved and validated.
- `allowBackup` and data-extraction rules explicitly configured; `usesCleartextTraffic=false` (no network anyway); network security config not permissive.
- No debug-only components/`WebView.setWebContentsDebuggingEnabled` in release; release build minified/optimized with tested rules; no logging of expressions.
- Signing keys outside repo; secrets never in source/gradle files/logs; release build type separate from debug.

### 4.5 Supply chain and build
- Dependency register approval before adding any library; verify licenses; lock versions; Gradle dependency verification checksums; review CVEs; no snapshot/dynamic versions; no unreviewed Gradle plugins.
- SBOM/component inventory generated at release; source preserved; commit history immutable; no force push; controlled PR review by Architecture Authority.
- Reproducible-build evaluation at P02/P14; release APK/AAB analyzed before distribution.

### 4.6 Privacy
- No telemetry, analytics, ads, trackers, or data collection.
- Learning profiles, academic level, explanation preference, local progress, and practice results are local-only, minimal, validated, and user-clearable. No account, cloud sync, classroom sync, external AI API, or student-data collection.
- Child/student privacy and Google Play audience/Families requirements (including data safety declarations, content/ads/account rules, and teacher/student use) are evaluated from current official sources before any student-facing release; no assumption that current policies are static.
- Privacy policy and Play Data Safety declaration must be written only when distribution is prepared and must match actual behavior (P14/P15).
- Google Play registration/identity requirements are external obligations, not application telemetry; any expense requires Director approval and is separate from any assumed closed-testing fee.

### 4.7 Educational and adaptive subsystem
- No LLM or external AI/API/model download; all problem classification, solution strategy, derivations, explanation selection, hints, student-step checks, and practice generation use bounded deterministic rules backed by the kernel.
- Every explanation step is trace-linked and carries limitations; concise profiles/levels (`L0–L6`) preserve essential conditions/assumptions/uncertainty/safety limitations and the same mathematical result.
- Student-entered steps, imported question sets, teacher exports, and local progress files are untrusted on read: bounded validation, no dynamic execution, no HTML/WebView, size/type limits.
- Practice/exam generators have validated parameters, explicit supported scope, resource budgets, and independently verified answer keys; answer keys cannot be supplied by unverified external content.
- Teacher Mode and Student Mode change presentation/interaction only; they are not authentication/authorization controls and must not expose hidden admin privileges or data collection.

---

## 5. Security Verification Requirements

Map to `docs/quality/VERIFICATION_STANDARD.md` and `docs/release/RELEASE_GATES.md`:

- Static review evidence: confirm no `eval`/dynamic code patterns in production modules; permission manifest diff (core must have no INTERNET/dangerous permissions); exported-component audit; dependency verification logs.
- Dynamic/security tests: parser fuzz corpus (deep nesting, huge input, Unicode/bidi, malformed numbers), resource-budget tests (CPU/memory limits, cancellation), malformed persistence/import tests, UI text-injection tests, accessibility/bidi rendering checks.
- Planned Tutor/adaptive verification: derivation-step fidelity tests, profile/level result and essential-condition invariance tests, hint/student-check negative tests, practice answer-key verification, English/Arabic bidi parity, local-only progress and privacy review, and static/dependency scans for forbidden model/AI/network artifacts.
- Tooling: use locally available tools first; CodeQL/OWASP MASTG procedures only if available under free/licensed terms without paid infrastructure and with Director approval for any new tooling. No dynamic instrumentation on production builds without authorization.
- Release evidence: signed AAB verification, checksum/hash record, dependency list/SBOM, test reports with versions, child/student privacy and Play audience assessment, independent review sign-off by Architecture Authority/Director.

**Current status:** P02 source, merged-manifest and historical debug APK checks are recorded in the [Security Baseline](SECURITY_BASELINE.md). The [pre-P04 audit](../reports/CAL-SOVEREIGN-PRE-P04-FINAL-AUDIT-REPORT.md) covers the current JVM kernel and Android foundation locally. Storage, imports, Tutor and Android integration require later runtime assurance.

---

## 6. Residual Risks and Assumptions

1. Local client-side security is bounded by Android OS integrity; rooted/compromised devices can access local app data — no absolute protection claimed.
2. The legacy web prototype remains in the workspace with open findings TM-W01, TM-W02, TM-W03, TM-W05 unless the Director authorizes retirement/archiving; it must not be published as a production product in its current state without remediation.
3. Third-party math libraries may contain correctness or security defects; independent tests, versions, and budgets reduce but do not eliminate this risk.
4. "Zero fake features" depends on continuous enforcement; release gates must re-audit every visible control.
5. Google Play policies and MASVS/MASTG versions evolve; verification must occur at release time against current official sources (not inspected in P00).
6. No network permission means no remote updates/telemetry; future optional features could reintroduce privacy/network threats and require re-review.
7. Child/student privacy, Google Play Families/audience, and AI-disclosure policies are time-sensitive and were not inspected; they must be verified from official sources before any student-facing release. Any future attempt to add an LLM/API/model download is prohibited by policy and requires structural re-review rather than incremental plugin addition.
8. Repository policy requires private visibility. The pre-P04 check found PUBLIC visibility and publication was held. The legacy code remains subject to the no-deployment and no-porting rules. The Director owns visibility and exposure disposition.

---

## 7. P05 B1 scientific result trust boundary — source candidate

P05 B1 provides a request-local exact/enclosed scientific calculation and independent certificate checker, with closed public result families. A VERIFIED status describes a checked source/arithmetical certificate under the declared bounded model; it is not attestation of an uncompromised process, formal verification of platform primitives, device qualification, or proof against hostile in-process code. Kotlin internal, JVM-synthetic test seams and private nested implementations close ordinary supported-language construction paths, not reflection, arbitrary same-process bytecode manipulation or a compromised runtime. The CP-4 internal injection seam is test-only, inaccessible through the public evaluate API and cannot publish unchecked injected results even under OPTIONAL. Hostile code with reflection or modified bytecode can nevertheless bypass constructors or logic; do not treat verification metadata as a security token across such a boundary. Verify actual JVM constructor visibility and generated accessors during separately authorized compilation. No remote trust, serialization, history or app integration is authorized by this source candidate. No runtime or device evidence claimed.
