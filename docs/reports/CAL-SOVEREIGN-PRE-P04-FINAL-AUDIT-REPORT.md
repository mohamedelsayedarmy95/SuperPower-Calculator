# CAL-SOVEREIGN-PRE-P04-FINAL-AUDIT

## 1. Verdict and identities

**PARTIAL overall. The local engineering qualification passed. GitHub publication is blocked by PUBLIC repository visibility.** The Director’s mission and repository policy require private visibility. GitHub confirmed the correct owner, repository and default branch, and reported `private=false` independently through `gh repo view` and `gh api`. The checked remote head remains the authorized launch. The source and this evidence are local. Independent acceptance stays with GPT-6.2 and the Project Director. P04 implementation and release remain gated.

| Checkpoint | Commit | Tree |
|---|---|---|
| Previous local main and 06A-FINAL executor report | `f98fa342eb3c7964b06c271f652dcad6e6753fdb` | `5cfec859be72cb0c952fe4b9c22196deefdc34cf` |
| Authority intake | `8ea0be468bf127a57a8525a821f9709b520a0c37` | `bc5803ae20df80244aec417e218565e526519d37` |
| Director-authorized launch, source commit parent | `8689e965679f2e3947f19b6fe7672117136e51bf` | `d0d83d5929675b4e55c11f73294c732ec79b6ca9` |
| Local remediation and qualification source | `fa3a1d6f969f41fe5a0c21596d19b7f4d63d5730` | `9d5cb771080b6c1c0bd9d58ab7ed93aa783f425f` |

Executor was Sol in Codex, GPT-6 family. Exact runtime model identifier and selected reasoning effort are `UNCONFIRMED`. Sole workspace `D:\Job\calculator`, branch `main`. No delegation. UTC dates are actual workstation readings. The mission order carries its own issuance date.

By 22:56:28Z on 2026-12-19, `git ls-remote --exit-code origin refs/heads/main` and `git fetch --no-tags origin refs/heads/main` returned the approved head. `git rev-parse FETCH_HEAD 'FETCH_HEAD^{tree}'` matched both pins. `git merge-base --is-ancestor HEAD FETCH_HEAD` passed. The incoming scope was two documentation commits, changing only the canonical continuity and adding the mission order. With the sole worktree and index clean, `git merge --ff-only 8689e965679f2e3947f19b6fe7672117136e51bf` succeeded. The visibility conflict surfaced in the subsequent GitHub metadata check at 22:57:57Z. I had verified the URL and pinned ref before the local merge. The remote privacy check should have preceded the merge. The result stayed local once the conflict was established. No history was reset or rewritten.

At 23:10:19Z the authorized head still matched `git ls-remote`. GitHub returned `enabled=false`, 0 workflows and 0 Actions runs. The tree contained no workflow files. Push was withheld and no visibility change was made. The Director owns visibility and assessment of the existing public exposure. After private visibility is verified, publication requires a fresh remote-head check and equality of the allowed parent chain and candidate tree before ordinary fast-forward push. A moved head requires reconciliation under the synchronization policy.

## 2. Review coverage and method

The pinned launch has **152 blobs** (39 `src/main`, 45 `src/test`, 41 under `docs`, 27 other). The previous executor tree had 151 (39/45/40/27). `git ls-tree -r` and `git diff --name-status` distinguished the added mission order from the continuity edit. Appendix A enumerates every launch path. The coverage combines source review, test input/assertion and runner inspection, structured data parsing, and applicable-policy review. Prior reports are corroborated against pinned history, evidence that still exists locally, and the current source. Their prior release, device and installation commands were not repeated.

- **Kernel and tests.** Inspected the production parse, evaluation, verification, rendering and trace paths, public contracts, source spans, counters, error mapping and Java access. Reviewed all test classes, fixture families and helpers using source and executed case reports. Cross-checked direct expected values, exception assertions, limits/ordering checks, verifier fault fixtures, property relations, differential values and seeded input assertions. Property, metamorphic and read-back checks establish their tested relations. The independent Python oracle separately tests values. Shared canonical number mathematics and host platform methods constrain the independence claim.
- **App.** Reviewed all Kotlin, XML, build wiring and five original test files. The app shows one foundation screen with resource-backed text, light/dark palette, insets and scrolling. It exposes no calculator actions. Base resources are English and `supportsRtl=true` is a framework signal. This does not establish Arabic content, bidirectional math, TalkBack, scaling, orientation or whole-app accessibility. The JVM tests cover the listed light/dark contrast pairs, resource references and nine-domain exclusions. Independent variant names are supplied by Gradle task wiring before checking `BuildConfig`.
- **Legacy.** Checked the P00 source findings against the preserved files, including formatted-string state fed into `parseFloat`, pending-operation behavior, storage/HTML handling, font requests and missing service-worker target. The Python reference uses floats and direct interactive input. None is selected by Gradle or packaged by native source sets. Browser execution and repairs are deferred. [P00 audit](../audits/INITIAL_BASELINE_AUDIT.md).
- **Production boundaries.** Source, imports and Gradle graph show pure JVM math with parser → contracts and exact engine → parser/contracts. The Android app has no math module dependency. There is no production dynamic evaluation, WebView, LLM, telemetry, network client, persistent expression state or raw expression logging in the inspected source. The generated POSIX wrapper uses shell argument reconstruction for launching Gradle. It is outside mathematical input handling and the Windows invocation path.
- **Compatibility.** `javap -c -p` inspected 144 production math classes. All had major version 61. Direct platform calls use the `BigInteger`/`BigDecimal` arithmetic and text APIs, Java collections, the four-argument exception constructor, primitive helpers, semaphore and clock. The installed Android SDK 35 API version database resolved all 94 distinct direct JDK call signatures. The latest introduction level in that set was API 24 (primitive hash helpers and the four-argument runtime-exception constructor). The API database lookup covered direct JDK calls in the kernel. Kotlin stdlib, JVM-17 bytecode/desugaring, D8/R8 linking and the minimum-API runtime still require qualification once app integration exists.
- **Security and history.** Python parsed tracked and reachable Git blobs through `git cat-file --batch` using path and content patterns for key/certificate/artifact names, token formats, credential-like assignments and URLs, and device identifiers. Launch scope was 152 blobs. Reachable scope was 36 commits, 762 Git objects and 306 unique blobs from local `main` and the two `origin` tracking refs. No credential or signing material matched the bounded patterns. One current raw device identifier and historical candidates were found. PA-09 records the redaction and historical boundary. Unreachable Git objects, server-only refs, secret formats beyond the patterns, compromised hosts and prior access are outside this evidence. Dedicated scanner unavailable. The only binary blob was the pinned wrapper. No source secrets were printed.

## 3. Findings and regression qualification

File basenames below resolve to the paths in Appendix A. Line numbers are launch → corrected when both are relevant.

| Finding | Disposition and evidence |
|---|---|
| PA-01 — AST contract, medium | **FIXED.** `Expr.kt:22,35,49,62,76` exposed mutable constructor input or grouping list. `Expr.kt:20-29` now holds an immutable snapshot for every node, including direct Java constructors and parser-produced grouped nodes. `TreeBuilder.kt:105-119` charges a retained node, span, snapshot and wrapper plus temporary append storage before allocation. Identity, shallow string form, order, extent, depth and index stay intact. Java alias mutation and Kotlin getter mutation failed on the baseline. The final run also exercised nesting, deep trees, spans and the grouping workspace boundary. |
| PA-02 — Trace contract, medium | **FIXED.** `Trace.kt:27,55` accepted negative producer indexes. `Trace.kt:27-31,58-61` requires nonnegative standalone references and references in `0 until stepIndex` on a step. Null represents a source operand. `ContractInvariantTest.traceOperandIndexesAreNonnegativeAndReferOnlyToEarlierSteps` failed on the baseline. The fresh run covers null, positive history links, invalid links, actual execution-origin and immutable lists. |
| PA-03 — Lowered literal resource admission, medium | **FIXED.** Launch `TreeBuilder.kt:159-173` created and returned literal values from lexer bounds alone. `TreeBuilder.kt:163-217` now handles the zero-bit denominator floor, rejects proven oversized integer spellings using significant length and a bounded decimal threshold before conversion, then admits decimal values after reduction under the raw envelope. 4 × (1024 digits + one point) stays at or below 4100 bits, inside the 8192-bit raw factory cap. `PREDICTED` gives a proven lower bound and `OBSERVED` reports the maximum canonical component bit count. Explicit leading-zero scans charge iterations. RED observed parsed oversized values and engine rejections at the wrong stage. The parser and engine now pass the lowered 0/1/2/8-bit witnesses, 255/256, leading/trailing zeros, `0.5`, `0.25` and oversized reduced numerator. Lexer-first order and cooperative cancellation/deadline behavior remain in the general regression suite. Grammar remains `P03-EBNF-1`. Output provenance advances to `P03-EXACT-4 / P03-CONTRACT-4`. |
| PA-04 — Active device/readiness evidence, medium | **FIXED.** Launch release summary, feature rows A-007/A-008, README and continuity used stale Mission 04 language. Mission 05 accepted bounded smoke for the rebuilt debug APK on HONOR JSN-L22 (API 29, arm64-v8a). Current docs reflect that pass, preserve historical blockers, and retain G8 PARTIAL, orientation NOT QUALIFIED and P03 Android runtime NOT RUN. The active engine contract now describes left-first child evaluation followed by exponent admission, matching `Evaluator` and `ExactArithmetic`. [Mission 05 report](CAL-SOVEREIGN-ANDROID-FOUNDATION-DEVICE-SMOKE-05-REPORT.md). |
| PA-05 — A01/A02 and logical resource model | **Baseline corrections pass current executor checks.** §4 records lifetimes and tests. Grouping and literal gates above account new retained lists and bounded numeric work. Fixed nominal limits remain unchanged. |
| PA-06 — Lazy rendering and re-entry | **CARRIED to the P04 consumer contract.** The runner verified read-back at 1024 digits and rejection at 1025 digits for integer and finite decimal spelling. A valid signed result from `-(512^910)/(511^910)` exceeded 4096 UTF-16 units and re-entry hit INPUT_LENGTH. Output remains exact. The consumer must preserve typed values and handle paste through normal validation. No implicit Ans or truncation. |
| PA-07 — Exact result and verification authority | **NOT A DEFECT in the production result path.** `ExactEngine.kt:97-142` accepts the verifier’s Passed outcome only with passing checks, source correspondence, canonical form and one independent check per parsed node. `IndependentVerifier.kt:43-64` walks each node once for that result. A mismatch withholds value/trace. Optional exhaustion gives unchecked exact, required exhaustion gives INCONCLUSIVE. Checks cannot supply the published value. Public immutable DTOs are data with invariants and carry no proof of engine execution by construction alone. Trusted consumers must keep association with the actual engine request. |
| PA-08 — Android manifest permission regression guard, medium | **FIXED in tests.** `EffectiveManifestSecurityContract.kt:108-114` and `ManifestContractTest.kt:18-26` missed the platform alias `uses-permission-sdk-m`. Platform parsing routes that tag and `uses-permission-sdk-23` to the same permission handler. The new negative fixture exposed the omission and both variants now reject both spellings. The app source manifest had neither tag and was unchanged. [Android platform implementation](https://android.googlesource.com/platform/frameworks/base/+/6ea939f3bf58c47c72444cdb8aa4add2ec4a989d/core/java/android/content/pm/parsing/ParsingPackageUtils.java#948). |
| PA-09 — Device identifier in active verification evidence, medium | **Current text fixed. Historical exposure CARRIED.** `VERIFICATION_STANDARD.md:150` contained a raw serial in the Mission 03 environment record. The active document now shows the redaction marker. Reachable older revisions still carry identifiers. Reports and history were preserved. The Director owns exposure review and any separate archival decision. |
| PA-10 — Private publication requirement, high governance impact | **BLOCKED.** Correct owner and pinned refs, PUBLIC visibility per §1. Local qualification used preserved, reviewed input and strictly verified cached dependencies. No new content was uploaded. Exposure duration, access and copies are unknown. Private-visibility restoration and a fresh publication preflight are the exit conditions. |

## 4. Prior findings and actual correctness boundaries

| Review item | Current executor evidence |
|---|---|
| R01 and A01 | Instance-owned semaphore with two slots and `tryAcquire`; release in `finally`. Latch tests cover refusal, cancellation and slot reuse. `InvocationContext` charges retained work cumulatively and holds transient units through the protected scope. `TreeBuilder` holds decimal operands/reduction and charges the retained Rational before releasing its envelope. `Evaluator` charges storage before allocation and keeps the envelope alive across cross-products, quotients, gcd, powers and value retention. `IndependentVerifier` holds the cap-based envelope across both sides of each equation, including digit folds, and the canonical check. `Renderer` holds factoring, whole division and digit preflight, with an additional envelope for decimal text and validation products. `TraceAssembler` reserves negative-magnitude sizing and charges records before assembly. The fresh suite exercised per-stage refusals, allocation-before-operation guards, known-fit workloads, grouping and lowered caps. Units exclude JDK primitive internals, heap layout, GC, caller allocation and short-lived input text. |
| R02 | Original-source walker independently checks lexemes, grammar placement, grouping and ranges. Forged tree/associativity/span tests and full coverage tests passed. It shares BigInteger and reads the parser tree. No formal proof. |
| R03 | Cross-cancelled multiply/reciprocal and LCM/cancellation paths inspected. Product ambiguity is prechecked using integer division, and the larger magnitude of a power is handled first. Known-fit `512^910` and reciprocal cases, the 911 refusal, sign, reduction, exact domain and large chains remain qualified. |
| R04 and A02 | `VerifierWork.fromDigits` counts each multiply/add from the second digit onward. Shared deadline/workspace and separate operation, iteration and bit caps remain. The 1000 vs 1001 two-digit sum, literal and decimal thresholds and OPTIONAL/REQUIRED paths passed. There is no universal fit claim for 10,000 verifier operations. |
| R05 | Signed fraction and finite-decimal representation limits passed with numerator digit count, sign and scale accounted for before text construction. Arithmetic is exact even when limits make output unavailable. |
| R06 | Name whitespace lookahead is metered, parser source-ID bound is independent, and valueless results reject both verified dispositions and any available trace. Existing regressions passed. |
| R07 | Two seeded tests ran 20,000 arbitrary and 5,000 grammar-shaped inputs. They assert typed outcomes, spans, absence of internal errors/mismatch and scoped read-back. A previous report documents process deviations. Coverage-guided fuzzing and P12 security remain future gates. |

The grammar uses ASCII digits, a dot with digits on each side, ASCII whitespace and three documented operator aliases. Associativity, sign binding, malformed/surrogate handling and UTF-16 spans are tested. Canonical BigInteger class/size, synthetic constructors, GCD, denominator sign and zero normalization are guarded. There are no floating-point paths. Divide by zero, zero to a negative exponent and zero to zero produce typed undefined states. Noninteger powers and nonterminating exact decimal requests are unsupported. No approximate, branch-cut, units or measurement-precision behavior is attributed to P03.

The current caps are 4096 input units, 1024 literal digits, 2048 tokens, 64 parentheses levels, 4096 nodes/depth, 8192 bits per canonical component, exponent magnitude 1000, 10,000 evaluator and 10,000 verifier operations, separate 100,000 iteration caps, 24,578 verifier bits, 8192 output units, 1024 trace steps and 65,536 trace payload units, a cooperative 5000 ms deadline and 16,777,216 logical workspace units. These caps are tested at relevant boundaries. They are neither heap measurements nor real-time guarantees.

## 5. Build, dependency, storage and test evidence

**Conditional internal disposition.** Gradle 8.9 from the existing shared Gradle home, Temurin 17.0.18, Kotlin 2.1.0, AGP 8.7.3 and Android SDK 35. Toolchain and configuration identities match the qualified source baseline. The wrapper JAR was verified against the official SHA-256. Its configured 8.9 binary ZIP checksum matches the authoritative published value. The selected local installation was the existing extracted distribution with its install marker. The ZIP is absent locally, so an independent hash of the original archive was NOT RUN. Confirmed project-owned `tmp/os-tmp`, no relevant injection environment options or Gradle user/distribution executable init scripts, exact tracked cleanup guard and Mission 06 observer. `TEMP` and `TMP` were invocation-scoped and restored. The project build declared no KAPT/KSP and the protected task graphs had no such tasks. Lockfile processor configurations were empty and no project KAPT cache consumption was observed. [Official wrapper/distribution hashes](https://gradle.org/release-checksums/).

Structured XML parsed 354 components and 598 artifacts. Every pinned entry matched a cached SHA-256. Parsed five lockfiles and cross-checked their coordinates against metadata (app 104, three math lockfiles 19 each, settings zero). The plugin descriptor for Kotlin JVM was present inside the pinned KGP artifact and resolution was strict offline. One pre-existing alternative `transform-api` archive had a separate SHA-256. Both archives contain only the same manifest bytes and an empty directory; neither contains executable classes. Earlier resolver evidence names the pinned copy. Strict guarded resolution passed. The alternate was excluded from pin-match totals. Its cached bytes were left intact. Gradle native signature verification remains disabled. Mission 04 upstream checks and POM-license figures remain historical. The advisory register has 62 associations across 16 build components and 61 distinct advisory IDs. Runtime/project dependencies and test dependencies remain separate from build-tool components. A complete fresh advisory scan was NOT RUN.

**CVE-2026-53914.** KGP 2.1.0 remains affected. The advisory documents a range before 2.4.20-Beta1 and GHSA/CNA score 6.7 Medium. The upstream fix is specific to KAPT incremental-cache deserialization. The 9.8 Critical NVD score is carried from secondary corroboration in the order. Direct NVD content was unreadable in this audit. The higher figure governs conservative triage. The four guarded invocations qualify for the Director’s time-bounded internal disposition only. No patch or general mitigation claim. Patch/release gate OPEN, and a new mission requires its own build disposition. [Advisory](https://github.com/advisories/GHSA-r937-wjx7-w2jp). [Upstream patch](https://github.com/JetBrains/kotlin/commit/bf51df665b458fda7c3eaf436c4d88dc119d7ec6).

The common invocation prefix used from the workspace was:

~~~powershell
.\gradlew.bat --offline --no-daemon --no-build-cache --no-configuration-cache --dependency-verification=strict --console=plain --info -I gradle/no-cache-cleanup.init.gradle.kts -I tmp/mission06-observe.init.gradle '-Dorg.gradle.caching=false' '-Dorg.gradle.configuration-cache=false' '-Djava.io.tmpdir=D:\Job\calculator\tmp\os-tmp' '-Pkotlin.incremental=false'
~~~

The table gives arguments appended to that prefix. Each invocation observed cleanup disabled, offline/build cache/configuration cache settings as required, and no KAPT/KSP task in the selected graph.

| 2026-12-19 UTC | Arguments | Result and local log SHA-256 |
|---|---|---|
| 22:59:35–23:00:00 | `:help` | Exit 0. `00-help.log` `a1aa31882aa1e665bdc211d40d1f304f785330be093abecd04ee57ea20b0c01d` |
| 23:01:43–23:02:08 | `:math:contracts:test --tests *ContractInvariantTest :math:parser:test --tests *ParserBoundaryTest --tests *SourceSpanTest --tests *ExprJavaContractTest :math:engine-exact:test --tests *EngineLimitTest` | Exit 1 as intended. 21 cases, 1 failure for the negative trace index. Fail-fast prevented downstream tests. `01-red.log` `875755b9fd07bbb3043d27b6a4f78f455b85af5f2bb4c2853a4c7a706b0da0d1` |
| 23:02:43–23:03:16 | `--continue :math:parser:test --tests *ParserBoundaryTest --tests *SourceSpanTest --tests *ExprJavaContractTest :math:engine-exact:test --tests *EngineLimitTest :app:testDebugUnitTest --tests *MergedManifestSecurityContractTest.rejectsBothSdkQualifiedPermissionTags` | Exit 1 as intended. 45 cases, 8 failures: parser 5, engine 2, app 1. Read-back tests passed in the baseline. `02-red-unreached.log` `7adc36268a42f6c6b1e76c1af5f7704cc6988e4c90d8aa5500fba9d93b3f7d76` |
| 23:04:41–23:05:26 | `--rerun-tasks :math:contracts:test :math:parser:test :math:engine-exact:test :app:testDebugUnitTest :app:testReleaseUnitTest` | **Exit 0**, all 63 actionable tasks executed. No APK/AAB packaging task selected. `03-full.log` `480c778e342f877d22d48e66e150c2855318b185dd9e7c044d807019fb0c0bfb` |

Fresh JUnit XML timestamps fall within the full run. The group digest hashes the sorted list of per-file SHA-256 values, with each entry formatted as digest, two spaces, filename and LF. The local JSON contains the per-file identities.

| Task | Tests | Failed / errors / skipped | XML files | XML group SHA-256 |
|---|---:|---|---:|---|
| Contracts JVM | 68 | 0 / 0 / 0 | 4 | `d044c4eabe77779cb87ca4761fadae9dc678f35d13658e4ef24622dfd478a153` |
| Parser JVM | 112 | 0 / 0 / 0 | 8 | `beaa9246bdba0baa7d5b068d5f0ee3712461bfb467c1b99a7def2a6594455584` |
| Engine JVM | 577 | 0 / 0 / 0 | 24 | `0835cba1993473c2dd4c83840b7b28c8002b5fbef166b72c8723a1ff1ec528aa` |
| App debug JVM | 24 | 0 / 0 / 0 | 4 | `47080d6f6fdd00a1b2376a9613c8ec4d2046bf44bfbb43ecdd73e83d06feb092` |
| App release JVM | 24 | 0 / 0 / 0 | 4 | `a10a0e4a5819fd266335bed754f4546bc48137cf5b5c246fb268b4bf48ae83db` |

**757 math / 805 total runner cases.** The 21 category floors were met. In order from the historical category mapping, actual counts were 35, 12, 56, 18, 18, 12, 12, 17, 12, 33, 12, 65, 6, 15, 18, 40, 15, 121, 38, 81, 121. Eight equal-subtraction parameters share a JUnit display label and exercise eight distinct expressions. Even counting that label once leaves 31 metamorphic cases above its 30-case floor. No old test was removed, skipped or weakened. The existing literal cap assertion was strengthened by stage, measurement and amount.

CPython 3.15.2 executed the committed generator’s `vector_rows()` and `property_triples()` in memory. 120 rows, 21 undefined and 99 rational answers matched committed bytes. Dataset SHA-256 `13c4fa479a3d72101fd01da57bc0bca07f398e696212111ef12b342fc3abb170`. Property tuples SHA-256 `497c817b09e25e549e5d840542ad9e67ee99af2aaa2f2ca7772b2c833c5c0aff`. The full runner independently used all 120 rows. The 25,000 seeded inputs are inside two tests and are not added to runner totals.

Local-only evidence is under `tmp/pre-p04-final-audit/`. `full-xml-summary.json` SHA-256 `aa48a1e8b3cca8bfd8674e48047aab706cff65088ea46cfc0686e4104c86cab6`. `red-summary.json` SHA-256 `a66d5dfe8b87ca55d6c69ffd6f3261202e41868642cd45da222deab62d7c4071`. Raw outputs are excluded from Git.

**Storage.** Before work, C: 17,289,220,096 B free, D: 92,380,368,896 B. At guarded build entry, C: 17,284,087,808 B and D: 92,380,196,864 B. After build and source commit, C: 17,282,834,432 B and D: 92,377,460,736 B. Scoped app/math outputs, project Gradle state and local evidence comprised about 14.7 MB of files written or replaced after the preflight start, rather than net disk growth. Four targeted cache coordinates showed zero write-time changes. The whole shared-cache size is NOT MEASURED. Free-space deltas are host observations with no attribution to unrelated processes. Zero dependency/tool downloads, spend, signing, APK/AAB, emulator, device changes or CI execution. Lint NOT RERUN because Android changes were JVM tests only. Historical Mission 06 `lintDebug` passed with `OldTargetApi` and `MissingApplicationIcon` warnings.

## 6. Changed-path allowlist and preservation

The first local commit is the source/test identity listed in §1. It changed these paths only:

- `app/src/test/java/com/superpowercalculator/app/` — `EffectiveManifestSecurityContract.kt`, `ManifestContractTest.kt`, `MergedManifestSecurityContractTest.kt`.
- `math/contracts/src/main/kotlin/com/superpowercalculator/math/contracts/` — `ContractVersions.kt`, `Trace.kt`. In the corresponding test package, `ContractInvariantTest.kt`.
- `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/EngineLimitTest.kt`.
- `math/parser/src/main/kotlin/com/superpowercalculator/math/parser/` — `Expr.kt`, `TreeBuilder.kt`. Kotlin tests `ParserBoundaryTest.kt` and `SourceSpanTest.kt`, plus Java regression `math/parser/src/test/java/com/superpowercalculator/math/parser/ExprJavaContractTest.java`.

The evidence commit contains this report, `README.md` and the following `docs/` paths only: `continuity/CALCULATOR_CONTINUE_CHAT.md`, `dependencies/DEPENDENCY_AND_LICENSE_REGISTER.md`, `features/FEATURE_REGISTRY.md`, `mathematics/ENGINE_CONTRACT.md`, `quality/VERIFICATION_STANDARD.md`, `release/RELEASE_GATES.md`, `roadmap/MASTER_ROADMAP.md`, `security/SECURITY_BASELINE.md`, `security/THREAT_MODEL.md`. Its identity is recorded by Git and in the Director handoff.

| Legacy file | Git blob ID | SHA-256 |
|---|---|---|
| `app.js` | `b46e2b2686b41ab1fe43cc4d67701f3a878b29e6` | `7a548b87cb77e70bb617aadb79e04d46ce479bf02eb06079e808f8885e332d8d` |
| `index.html` | `afdb88f1969cd40ca3cf2ec951b163eef69f9e64` | `cf207967ef0b3bd2c47f5ee02c0038274977ea196d5d5a7d045b3007be24279c` |
| `styles.css` | `baae9812cc176f458670acedc2c305cad096997b` | `29f288f215ee2d484712f608a24c20c69d9e47cfba60869562b3e00e12fcebfa` |
| `Untitled-1.py` | `a4911fb9afef5d5bd417e57e19f69953941d05b2` | `16c6f8075e9b6f426778f2bc912bdb96267826912e10e0d985739f22914a6804` |

Git tree comparisons verified the original four blobs and unchanged Android runtime, app identity, SDK/toolchain, Gradle scripts, pins, locks and prior mission/report files. All roadmap capabilities are retained. Canonical continuity ends in `CURRENT RESUME HERE`.

## 7. Read-only Neon handoff

Neon owns the separately authorized P04 UX and integration work. This local qualification supports review of the first exact-arithmetic slice. The Director’s working-title and design-token approvals, independent kernel acceptance, private repo gate and renewed build disposition precede integration. `SuperPower Calculator` is the working title and `com.superpowercalculator.app` remains provisional.

**First slice.** Bind the actual kernel version triple from `ResultMetadata` and the implemented grammar in Engine Contract §12, with scope visible where needed. Offer expression editing for integer and decimal literals, grouping, signs, `+ − × ÷` and integer powers. Default exact fractions and offer finite decimals only with truthful handling of failure. P03 has no runtime capability discovery registry. No working affordance for percent, square root, trig, function names, constants, variables, implicit multiplication, exponent notation, solving, Tutor or approximate arithmetic may imply current support. Full P04 persistence, memory, history, variables and validated recall remain separate scope gates within their approved roadmap. Preserve later scientific, engineering, units, uncertainty, complex, matrix, calculus, graphing, notebook, Calculation Passport and Tutor plans.

| Result or diagnostic | Consumer behavior |
|---|---|
| `EXACT` | Use the typed Rational and selected exact representation. Show a full-expression verification indicator only for `VERIFIED_EXACT` from the actual engine response. For `NOT_CHECKED` show that the value was not checked. Keep method/scope and the shared BigInteger limitation discoverable. |
| `UNDEFINED` | Report the reason and valid source range for divide by zero, zero to zero and zero to negative power. Preserve the input for editing. |
| `UNSUPPORTED` | Show the function/operator/exponent or nonterminating-decimal limitation. A separate explicit fraction request is available for a nonterminating decimal. |
| `RESOURCE_LIMIT` | Use `LimitKind` plus stage, limit and observed/predicted measurement. Label input, digits/tokens, nesting/nodes/depth, exponent/bit length, operation/iteration, output/trace, deadline, working space and busy conditions distinctly. No value or step display. |
| `CANCELLED` | Cancel the active presentation transition and retire the request. No reusable payload or history write. |
| `INCONCLUSIVE` | Explain that the required independent check could not finish or was incomplete. No value or badge. |
| `ERROR` | Localize lexical, syntax and ambiguous-input diagnostics, highlighting a half-open UTF-16 span against the originating text when supplied. Verification mismatch/internal failure use safe messages. No stale/candidate value or raw exception. |
| `APPROXIMATE`, `CONDITIONALLY_VALID`, `NO_SOLUTION`, `INFINITE_SOLUTIONS` | Future contract variants. Treat their appearance under P03 as an unsupported contract response. Later modes need distinct precision, conditions or solver evidence. |
| Trace/verification diagnostics | `TRACE_UNAVAILABLE` and `TRACE_LIMIT` convey absence or bounded loss. Use actual event sequence, rule ID/version and conditions for any step disclosure. Never make up an alternate solution, confidence score or proof. Declared future/unused codes follow Engine Contract §12.4 and the enum. |

**Execution and editing.** Own one shared `ExactEngine` per calculation session for its two-slot admission policy. Run evaluation, lazy fraction formatting and trace preparation off the UI thread, with a bounded scheduler. Use a cooperative cancellation token together with request identity and latest-wins publication. Edits, rotation and retries cannot republish obsolete results, verification labels or history. Avoid parsing and layout work on every recomposition. Preserve the text buffer, cursor, selection, explicit undo/redo and safe paste. Bound UTF-16 input before dispatch and map only documented operators and explicitly reviewed locale input conversions while preserving source-offset meaning. Reject unsupported or ambiguous input rather than silently rewriting it. Keep math direction independent of Arabic/English UI locale. Keep typed value and trace provenance independent of displayed formatting. Large-result reuse/Ans needs an explicit structured-value contract. User paste of canonical display text is subject to normal grammar and budgets.

**Users and device evidence.** Engineering college students need exact fraction-to-decimal choices, visible domain errors, legible large results and truthful derivation provenance. Teachers need reliable rule references and conditions. Learners benefit from progressive disclosure and deterministic MathSpeak-style semantics. Scientific users need future dimension, measurement precision and assumption support to stay phase-gated. Apply the advisory GPI-01 proposals for 48dp targets, accessible focus and traversal, TalkBack, large fonts, light/dark contrast, Arabic/English and RTL math isolation, meaningful motion and reduced motion. Validate these on physical phones, including the minimum API and a lower-tier target. Measure startup, input latency, parse/eval/format/trace latency, memory and frame timing under realistic edits and large workloads. Targets remain proposals until measured.

**Release separation.** Mission 05 is one P02 device smoke. Android integration, orientation and full device/accessibility gates remain open. API 36.0 requires AGP 8.9.1 or newer and the AGP 8.9 line requires Gradle 8.11.1 or newer. The local wrapper inventory had no 8.11.1 or 8.13 and no newly qualified API 36 stack. The current Play guide requires mobile new apps and updates to target API 36+ from 2026-08-31. The Director must separately authorize and qualify the toolchain upgrade and future signing/release work. [AGP compatibility](https://developer.android.com/build/releases/about-agp). [Play target API policy](https://developer.android.com/google/play/requirements/target-sdk).

## Appendix A. Launch-tree coverage

The directory and names in each row identify every path in that group. Root means the canonical repository root. The inventory describes the approved launch; the added Java regression is listed in §6.

| Coverage disposition | Blobs |
|---|---:|
| Build and repository configuration inspected | 14 |
| Documentation reviewed | 43 |
| Protected non-production legacy | 4 |
| Data and locks reviewed | 7 |
| Runtime source and resources inspected | 39 |
| Tests and oracle inspected | 44 |
| Binary identity verified | 1 |

### Build and repository configuration inspected

- repository root (7) — `.gitattributes`, `.gitignore`, `build.gradle.kts`, `gradle.properties`, `gradlew`, `gradlew.bat`, `settings.gradle.kts`.
- `app/` (1) — `build.gradle.kts`.
- `gradle/` (2) — `libs.versions.toml`, `no-cache-cleanup.init.gradle.kts`.
- `gradle/wrapper/` (1) — `gradle-wrapper.properties`.
- `math/contracts/` (1) — `build.gradle.kts`.
- `math/engine-exact/` (1) — `build.gradle.kts`.
- `math/parser/` (1) — `build.gradle.kts`.

### Documentation reviewed

- repository root (2) — `AGENTS.md`, `README.md`.
- `docs/architecture/` (4) — `ADAPTIVE_EXPERIENCE_ARCHITECTURE.md`, `ARCHITECTURE_DECISIONS.md`, `INTELLIGENT_TUTOR_ARCHITECTURE.md`, `MASTER_ARCHITECTURE.md`.
- `docs/audits/` (1) — `INITIAL_BASELINE_AUDIT.md`.
- `docs/continuity/` (1) — `CALCULATOR_CONTINUE_CHAT.md`.
- `docs/dependencies/` (1) — `DEPENDENCY_AND_LICENSE_REGISTER.md`.
- `docs/features/` (1) — `FEATURE_REGISTRY.md`.
- `docs/governance/` (12) — `ANTI_VIBE_CODING_POLICY.md`, `ARCHITECTURE_INTEGRITY_POLICY.md`, `CI_RESOURCE_GOVERNANCE.md`, `CLEAN_CODE_STANDARD.md`, `ENGINEERING_CONSTITUTION.md`, `GITHUB_ENGINEERING_POLICY.md`, `HUMAN_GRADE_ENGINEERING_STANDARD.md`, `REPOSITORY_SYNCHRONIZATION_POLICY.md`, `STORAGE_AND_TOOLCHAIN_POLICY.md`, `TECHNICAL_DEBT_POLICY.md`, `ZERO_COST_POLICY.md`, `ZERO_FAKE_FEATURES_POLICY.md`.
- `docs/mathematics/` (2) — `ENGINE_CONTRACT.md`, `MATHEMATICAL_CORRECTNESS_STANDARD.md`.
- `docs/missions/` (2) — `CAL-SOVEREIGN-MATHEMATICAL-KERNEL-06.md`, `CAL-SOVEREIGN-PRE-P04-FINAL-AUDIT.md`.
- `docs/quality/` (2) — `PHYSICAL_DEVICE_TESTING_POLICY.md`, `VERIFICATION_STANDARD.md`.
- `docs/release/` (1) — `RELEASE_GATES.md`.
- `docs/reports/` (11) — `CAL-SOVEREIGN-ANDROID-FOUNDATION-03-REPORT.md`, `CAL-SOVEREIGN-ANDROID-FOUNDATION-CLOSURE-04-REPORT.md`, `CAL-SOVEREIGN-ANDROID-FOUNDATION-DEVICE-SMOKE-05-REPORT.md`, `CAL-SOVEREIGN-FOUNDATION-01-REPORT.md`, `CAL-SOVEREIGN-MATHEMATICAL-KERNEL-06-REPORT.md`, `CAL-SOVEREIGN-MATHEMATICAL-KERNEL-CLOSURE-06A-FINAL-REPORT.md`, `CAL-SOVEREIGN-MATHEMATICAL-KERNEL-CLOSURE-06A-REPORT.md`, `CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02-REPORT.md`, `MISSION-06-INDEPENDENT-REVIEW.md`, `MISSION-06-PRELAUNCH-READINESS.md`, `MISSION-06A-INDEPENDENT-REVIEW.md`.
- `docs/roadmap/` (1) — `MASTER_ROADMAP.md`.
- `docs/security/` (2) — `SECURITY_BASELINE.md`, `THREAT_MODEL.md`.

### Protected non-production legacy

- repository root (4) — `Untitled-1.py`, `app.js`, `index.html`, `styles.css`.

### Data and locks reviewed

- `app/` (1) — `gradle.lockfile`.
- `gradle/` (1) — `verification-metadata.xml`.
- `math/contracts/` (1) — `gradle.lockfile`.
- `math/engine-exact/` (1) — `gradle.lockfile`.
- `math/engine-exact/src/test/resources/differential/` (1) — `python-fraction-vectors.tsv`.
- `math/parser/` (1) — `gradle.lockfile`.
- repository root (1) — `settings-gradle.lockfile`.

### Runtime source and resources inspected

- `app/src/main/` (1) — `AndroidManifest.xml`.
- `app/src/main/java/com/superpowercalculator/app/` (1) — `MainActivity.kt`.
- `app/src/main/java/com/superpowercalculator/app/ui/` (1) — `FoundationScreen.kt`.
- `app/src/main/java/com/superpowercalculator/app/ui/theme/` (2) — `FoundationPalette.kt`, `Theme.kt`.
- `app/src/main/res/values-night/` (2) — `colors.xml`, `themes.xml`.
- `app/src/main/res/values/` (3) — `colors.xml`, `strings.xml`, `themes.xml`.
- `app/src/main/res/xml/` (2) — `backup_rules.xml`, `data_extraction_rules.xml`.
- `math/contracts/src/main/kotlin/com/superpowercalculator/math/contracts/` (12) — `Budget.kt`, `ComputationRequest.kt`, `ContractVersions.kt`, `Diagnostics.kt`, `ExactValue.kt`, `Immutability.kt`, `InvocationContext.kt`, `MathResult.kt`, `Rational.kt`, `Trace.kt`, `Verification.kt`, `WorkspaceUnits.kt`.
- `math/engine-exact/src/main/kotlin/com/superpowercalculator/math/engine/exact/` (10) — `Evaluator.kt`, `ExactArithmetic.kt`, `ExactEngine.kt`, `IndependentVerifier.kt`, `Rejections.kt`, `Renderer.kt`, `SourceCorrespondence.kt`, `TraceAssembler.kt`, `Verifier.kt`, `VerifierWork.kt`.
- `math/parser/src/main/kotlin/com/superpowercalculator/math/parser/` (5) — `Expr.kt`, `ExpressionParser.kt`, `Lexer.kt`, `SyntaxRejected.kt`, `TreeBuilder.kt`.

### Tests and oracle inspected

- `app/src/test/java/com/superpowercalculator/app/` (5) — `BuildConfigContractTest.kt`, `EffectiveManifestSecurityContract.kt`, `ManifestContractTest.kt`, `MergedManifestSecurityContractTest.kt`, `ResourceAndThemeContractTest.kt`.
- `math/contracts/src/test/kotlin/com/superpowercalculator/math/contracts/` (4) — `ContractInvariantTest.kt`, `RationalConstructionTest.kt`, `RationalEqualityTest.kt`, `RationalNormalizationTest.kt`.
- `math/engine-exact/src/test/kotlin/com/superpowercalculator/math/engine/exact/` (26) — `AdversarialBoundaryTest.kt`, `AssociativityTest.kt`, `CancellationTest.kt`, `DecimalConversionTest.kt`, `DiagnosticsTest.kt`, `DifferentialOracleTest.kt`, `DivisionByZeroTest.kt`, `EngineLimitTest.kt`, `EngineSupport.kt`, `ExactArithmeticTest.kt`, `MetamorphicTest.kt`, `NegativeExponentTest.kt`, `OperationEnvelopeTest.kt`, `OracleVectorTest.kt`, `ParenthesesTest.kt`, `PreallocationTest.kt`, `PropertyTest.kt`, `PropertyVectorTest.kt`, `PropertyVectors.kt`, `RandomInputRobustnessTest.kt`, `ResourceGovernanceTest.kt`, `SourceCorrespondenceTest.kt`, `TraceIntegrityTest.kt`, `UnarySignTest.kt`, `VerificationFailureTest.kt`, `VerifierBudgetTest.kt`.
- `math/engine-exact/src/test/python/` (1) — `generate_fraction_vectors.py`.
- `math/parser/src/test/kotlin/com/superpowercalculator/math/parser/` (8) — `DeepTreeSafetyTest.kt`, `HostileUnicodeTest.kt`, `InvalidExpressionTest.kt`, `ParseSupport.kt`, `ParserBoundaryTest.kt`, `ParserLimitTest.kt`, `PrecedenceShapeTest.kt`, `SourceSpanTest.kt`.

### Binary identity verified

- `gradle/wrapper/` (1) — `gradle-wrapper.jar`.
