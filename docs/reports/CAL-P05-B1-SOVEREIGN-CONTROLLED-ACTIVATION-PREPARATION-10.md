# CAL-P05-B1-SOVEREIGN-CONTROLLED-ACTIVATION-PREPARATION-10 — author report

**Date:** 2026-12-25 Cairo. **Author:** Claude Sonnet 5.6 (`claude-sonnet-5-6`), Claude Code in the desktop app, Windows 11 Pro. **Supervising authority:** GPT-6.2. **Final authority:** Project Director.

**Verdict: CONTROLLED ACTIVATION PREPARATION COMPLETE — DIRECTOR DECISIONS AND INDEPENDENT ACCEPTANCE PENDING.**

"Complete" means every package was carried out. It does not mean a stage may run. Four things still stand between this work and the first Gradle invocation: Director decisions (§23), a non-author review (§24), a certificate that does not exist, and a reviewed activation change. Task graphs are predictions, not observations (§9). Nothing here is self-accepted.

## 1. Model identity and limitations

- The identity above is what the client environment reports. The serving build and reasoning effort are not independently attested. No subagent or other model did any of this work.
- The conversation context was compacted during the mission. Later statements were re-checked against Git and the sealed evidence.
- **Reading order deviated from the brief.** Before the code changes, the continuity document was read only in part (lines 1–218, headings and the closing entries). The rest was read before the document was modified. The governance policies and the Mission 07 and PG-09 adjudications were read in full only after the code was written, before publication. That late reading found one breach, regression tests not named by finding ID, fixed by comment-only changes (`b1d48d01`).
- `MASTER_ARCHITECTURE.md`, `ENGINE_CONTRACT.md` and `MATHEMATICAL_CORRECTNESS_STANDARD.md` were not read. No module or mathematical source changed. The verification standard, release gates, threat model, security baseline and decision log were searched, not read in full.
- Failing test runs seen during test-first work were not saved as files. Only the baseline, frozen and final logs are preserved.

## 2. Starting identities (verified)

| Item | Commit / tree |
|---|---|
| Start (remote engineering head) | `371ff16ae8349c013e897e539c4bb7efb5b04f0f` / `3215ac04c70175f966799e81d8f0091bf8017e5d` |
| PG-08 tested candidate | `4e5fc5fb26d66abc0c61f0b4ef7972be374a616b` / `bd5b279955166e389bc1cd0d86016d194085801b` |
| Reviewed publication | `e3021540f0170b914215c516a2eb51afa9a70e22` / `76b66785fd787feb45526396293c7dbd7488ac1d` |
| Protected `main` | `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0` / `9732cad41ebc09024fc87b28b205dd4346c8e7fe` |
| Canonical checkout (clean, untouched) | `7f991f7331e00ba6c7cfbfb7e9eb45a3aca4be12` / `5a7814221308be898988153e262aed86e141b7fa` |

Work was done in the existing worktree `tmp/p05-b1-dg06-candidate` on local branch `codex/p05-b1-activation-prep-10`. No new worktree or clone was made.

## 3. Context recovered

Continuity record; AGENTS.md; the three mandatory reports (PG-09 adjudication, PG-08 closure, Mission 07 adjudication); the qualification protocol; the dependency register; the governance, physical-device, synchronization and storage policies; the harness sources and tests; preserved Batch 10 logs and task records; the DG-06 and PG-08 evidence manifests; the installed Gradle 8.9 and Kotlin 2.1.0 files. Reading limits are in §1.

## 4. Package dispositions

| Package | Disposition | Evidence class |
|---|---|---|
| AP-01 canonical order | Done | HOST TEST EXECUTED — PASS |
| AP-02 CMS verification | Done, ephemeral fixture signers only | HOST TEST EXECUTED — PASS |
| AP-03 pre-spawn recheck | Done within the limit in §7 | HOST TEST EXECUTED — PASS |
| AP-04 freshness and transition | Done; transition on real output NOT RUN | HOST TEST EXECUTED — PASS; NOT RUN |
| AP-05 task graphs | Prepared: **predicted, not observed** | SOURCE/BYTECODE and preserved logs; UNVERIFIED against a real graph |
| AP-06 advisories | Done; dispositions open | PUBLIC ADVISORY VERIFIED |
| AP-07 distribution provenance | Assessed; limitation stands | PROVENANCE LIMITATION |
| AP-08 trust provisioning | Procedure prepared, not executed; **custody BLOCKED** | SOURCE INSPECTED — NOT RUN |
| AP-09 control package | Done on fixtures; real workspace NOT RUN | HOST TEST EXECUTED — PASS |
| AP-10 qualification and publication | Host runs pass; publication is recorded in the continuity document | HOST TEST EXECUTED — PASS |

## 5. PG09 findings (closed by the author only; INDEPENDENT ACCEPTANCE PENDING)

| Finding | Closure | Regression tests |
|---|---|---|
| NB01 canonical order | Closed | `DirectorAuthorityTest` canonical and type cases |
| NB02 CMS restrictions | Closed | `DirectorAuthorityTest` envelope and signer cases |
| NB03 late recheck | Closed within §7 | `LaunchStateTest` |
| NB04 freshness | Closed within §8 | `ClockTest`, class-tree case, `StageTransitionTest` |
| NB05 task graphs | Lists prepared; observation still open | task-graph digest and composed-package cases |

## 6. Canonical order and CMS changes

- Unchanged from PG-08: the signature is checked over the original bytes before anything is parsed, the order's field set is exact, and duplicate keys are refused. New: the order must equal its canonical encoding (sorted keys, compact ASCII, no byte-order mark, no `NaN`), plan and preflight are held to the same rule, and the validity window is capped at 24 hours.
- The old verifier's detached-content test could not fail, and it accepted a foreign content type, a second certificate, an unsigned attribute and padded or indefinite-length envelopes. Failing tests showed this before the change. The old order check also accepted non-canonical encodings.
- The envelope must now be one definite-length DER element of type data, detached, with one signer, one embedded certificate equal to the signer's, SHA-256, `rsaEncryption` or `sha256WithRSA`, RSA of at least 3072 bits, no unsigned attribute and no counter-signature. Verification uses Windows .NET; the added code checks lengths and structure and implements no cryptography. The exact certificate pin is unchanged.
- New verifier SHA-256 `bf21ead1251349cfa8aa3d5bb4fc49eca58804dc8dcc48e4e228992fd822ab87`, bound in source and protocol.

## 7. Final pre-spawn protections

Immediately before the receipt, the launcher repeats: distribution inventory digest; executable identities; guard, observer, cleanup, wrapper and wrapper-jar digests; tracked and ignored build configuration; implicit init scripts in the user home and the distribution; Git configuration; HEAD, tree and clean state; command and environment hashes; stage files and unused stage folder; control bytes; competing processes; order validity.

**Limit:** a process with the same or higher privilege can still change a file between the check and the spawn. This is mitigation, not a guarantee.

**CAP10-F01 (found here, fixed).** The approved environment copied `PATHEXT` from the launching shell. Windows PowerShell 5.1 appends `.CPL`, so the same order hashed differently from Git Bash and from PowerShell, and one baseline test failed. `PATHEXT` is now a fixed value. It failed closed.

## 8. Freshness and stage transition

- The whole `math/engine-numeric/build/classes` tree must be absent at the start of stages 4 and 5.
- Class-file creation and modification times must fall inside the spawn-to-exit wall-clock window. A monotonic clock measures the same interval, and a difference above one second refuses capture. The window was not widened.
- Measured on this NTFS volume: 490 of 500 new files were stamped earlier than a clock reading taken just before the write (−0.66 to +0.48 ms). A file written in the first millisecond could be refused; that fails closed.
- `stage_transition.py` moves the stage 4 class tree to an archive on the same volume after checking it against the stage 4 capture, re-hashes it, and never deletes or overwrites. Procedure: protocol, "Between stage 4 and stage 5". **NOT RUN on real output.**

## 9. Task graphs (predicted, not observed)

Exact arrays, rationale and evidence: [`gradle/qualification/p05-b1-task-graphs.json`](../../gradle/qualification/p05-b1-task-graphs.json) (SHA-256 `9438fa800c7d21c290f3474a189c1a38987bce696860bc794dcd8ccba8c383d5`). No Gradle, `--dry-run` or IDE synchronization was run.

| Stage | Unique tasks | Digest | Confidence | Unresolved |
|---|---:|---|---|---|
| 3 | 1 | `85bdb8b3e42c8177d65bf4da646f3765127124deab30a626eefd3413f5af3410` | High | none identified |
| 4 | 16 | `c4ae395754f0107e012b2f6e9eb42043f83e8500db0b4ce5089afb802e536b30` | Medium; no compile-only graph was ever recorded | exact equality |
| 5 | 216 = 205 observed + 11 numeric | `2ecd34816c289c725b39473781e8167a8a7f129fa35fc96f0adec592a260193a` | High for the 205; medium-high for the 11 | the 11 numeric tasks |

No list contains a KAPT or KSP task. The observer stops a build whose graph differs before any task runs, and that order is then spent. **Smallest discovery if predictions are not acceptable:** one separately authorized `--dry-run` of a stage's exact argument vector after stage 3. It executes no task but does configure the build.

## 10. Advisory results (2026-12-25T20:42Z)

354 components and 598 pins, `verification-metadata.xml` SHA-256 `cd26d0c1353c86d2b7eee63fb431ae7b8eaa653b7da68b711f78c91083b4177e`. 130 requests, **0 failed**. Exposure: 265 build tool, 82 runtime, 7 test. **16 components affected, all build tool**, 63 associations, 62 distinct IDs (GitHub severity of associations: 3 critical, 25 high, 33 moderate, 2 low). None of the 16 is in any of the six lockfiles; "build tool" is inferred from that. None of the returned records is withdrawn.

| Component | Count |
|---|---:|
| `netty-codec-http` 4.1.93 | 19 |
| `bcprov-jdk18on` 1.77 | 11 |
| `netty-codec-http2` 4.1.93 | 9 |
| `netty-handler` 4.1.93 | 7 |
| `netty-codec` 4.1.93 | 3 |
| `netty-common` 4.1.93, `commons-compress` 1.21, `bcpkix-jdk18on` 1.77 | 2 each |
| `guava` 32.0.1-jre, `protobuf-java` 3.22.3, `commons-io` 2.13.0, `netty-handler-proxy` 4.1.93, `httpclient` 4.5.6, `jose4j` 0.9.5, `jdom2` 2.0.6, `kotlin-gradle-plugin` 2.1.0 | 1 each |

**Gradle 8.9 itself had never been audited.** It is not a verification-metadata component. 14 distinct advisories cover 8.9 (2 critical, 12 high); 8.14.9 is outside all of them. By inspection, ten do not apply to this build and one has a precondition that is not met now. **Three need a hostile local user or process** (`GHSA-pcp8-98xm-c6pr`, `GHSA-xwqc-3h47-hg64`, `GHSA-mvvg-497x-hmj8`), and the harness cannot exclude one. Table: [dependency register, CAP-10 section](../dependencies/DEPENDENCY_AND_LICENSE_REGISTER.md).

## 11. Historical and current

Previous (2026-12-19): 16 components, 62 associations, 61 IDs (list SHA-256 `059bc8f38993a0a013e82f6d71511f46f3ddd88b319872efcbbd6b55cdade638`). Components added or removed: none. Unchanged ID sets: 15 components. Changed: `bcprov-jdk18on` 1.77 gains `GHSA-cggx-vw4r-j93f` / CVE-2026-12860 (GitHub high; NVD 5.3; fixed in 1.85; RSA PKCS#1 verification; proposed not applicable because the planned tasks verify no signature). IDs removed: none. The comparison is by identifier: edits to the text of an existing record are not detected. Mission 06 reachability reasoning stands only as a proposal; its dispositions have expired.

## 12. CVE-2026-53914 decision package (no exception granted)

**Facts.** CWE-502, unsafe deserialization in build cache metadata; `kotlin-gradle-plugin` before 2.4.20 (project: 2.1.0, **not patched**). Kept separate, not averaged: JetBrains/GitHub **6.7 Medium** (`AV:L/AC:H/PR:H/UI:N/S:C/C:H/I:L/A:L`); NVD **9.8 Critical** (`AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H`). CISA SSVC: no known exploitation.

**Exposure at stages 3, 4 and 5.** The linked fix (`bf51df66`, KT-86604) changes only `kapt-base`. No annotation-processing artifact is pinned or cached, and no KAPT base class is in the 187 pinned jars or the distribution jars (STATIC PROOF). With offline, strict verification and unchanged pins the code cannot be loaded. **Configuration time:** the observer checks the task graph only after plugins are applied and projects configured, so it does not protect that phase; the argument there rests on the code being absent. This also rests on the linked commit being the whole fix.

**Controls in the approved argument vector:** `--offline`, `--no-daemon`, `--no-build-cache`, `--no-configuration-cache`, `--dependency-verification=strict`, `-Pkotlin.incremental=false`, both init scripts, exact task graph, KAPT and KSP excluded. `--offline` patches nothing.

**Residuals:** unpatched plugin; the harness does not inventory ignored build state (`.gradle/`, `build/`); Gradle signature verification is off; a local attacker with workspace or cache write access is outside the control.

**Proposed bounded scope, if accepted:** one invocation each for stages 3, 4 and 5 with the exact vectors in `qualification_plan.py`, this host, the ordered launch commit, expiring with the orders. Not for release and not renewable by implication. `D-45/B10` stays consumed.

**Upgrade alternative:** KGP 2.4.20 or 2.4.21 is stable and documented for Gradle 7.6.3–9.7.0 and AGP 8.5.2–9.3.1 (project AGP 8.7.3). No licence fee. It needs authorized downloads, new pins and lockfiles, a new `kotlin-stdlib` identity in the API 24 audit, a matching Compose compiler and requalification of the Batch 10 baseline. New warnings are possible.

## 13. Distribution provenance

| Finding | Class |
|---|---|
| Repository wrapper jar equals the official 8.9 checksum `498495120a03b9a6ab5d155f5de3c8f0d986a449153702fb80fc80e134484f17` | PROVENANCE VERIFIED |
| `distributionSha256Sum` equals the official bin ZIP checksum `d725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab`; URL validation on | PROVENANCE VERIFIED (configuration only) |
| 299 installed files re-hash to the sealed fingerprint `97598c978e06599f5f39a434511f9d32957f1b2206151ce852ccff34b005cac9` | local integrity only |
| The installed distribution and its `.ok` marker (2026-12-03) predate the repository's first commit (2026-12-19); the ZIP is absent | **PROVENANCE LIMITATION** |

The installed files cannot be tied to the vendor archive. No copy of the 8.9 ZIP was found in the searched folders, so option A (compare with a trusted archive already here) is unavailable.

**Recommendation: B** — authorize one download of the official `gradle-8.9-bin.zip` into a new empty folder, verify its SHA-256 and compare both directions with the installed tree, executing nothing. Fallback **C**: bounded acceptance with the limitation recorded. **D**: hold. If an upgrade is chosen for the advisories, verifying the newer archive settles both questions, at the price of changing the frozen baseline and harness. Nothing was downloaded or approved.

## 14. Certificate provisioning procedure

[P05-B1-DIRECTOR-TRUST-PROCEDURE.md](../quality/P05-B1-DIRECTOR-TRUST-PROCEDURE.md) — **PREPARED, NOT EXECUTED.** The agent account is a member of local Administrators, so a key in that account is not independent custody. **BLOCKED** until the Director selects a separate computer (recommended) or a separate standard account. No certificate or key was generated, read or used outside in-memory fixture signers, and no certificate store was written.

## 15. Unsigned control-package mechanism

`control_package.py` measures the host, composes canonical `plan.json`, `preflight.json` and an **unsigned** `director.json`, validates them with the launcher's own checks, writes an approval summary marked unsigned, and refuses placeholders, out-of-range validity and overwriting. It signs, activates and launches nothing. It has run on fixtures only; it was **not** run against the canonical workspace. `p05-b1-director-sign.ps1` is for the Director: tests cover its functions with in-memory keys and its refusal without a console. Its interactive path (typed confirmation, certificate store lookup, file write) is **NOT RUN**.

## 16. Host results

Frozen tested commit `2f3a76137be10569d54fe4a5371bbf6fa649f7b8` / `26451eab55e40d319784ca56a4d45d637c06b0b4`, clean tree:

| Run | Result | Log SHA-256 |
|---|---|---|
| Python host suite, Windows PowerShell | 157/157, 157 distinct, 0 failures, errors or skips | `8297c84a30a3f62a1f72ee969bab7370158722833edf3b2b7c0bed5af165774d` |
| Python host suite, Git Bash | 157/157, same counts | `becd8c6624733aaa2bcaf0abe39dd30b8415abd0d49341ac6088067e5a8e5291` |
| Observer policy, installed Groovy 3.0.21, no Gradle lifecycle | 16/16 | `2547f8c445318c43f55846d7924c2e02d00deba2d0bbecb3ff23670f758e4f1b` |
| SDK source gate | PASS: 19 files, 161 rows, 1,695 uses, 82 members; compiled gate NOT RUN | `bd74f9c6d03b2faf4128942032db3269526ec1cbde4cb2348ac00446e433d69a` |

157 = the 113 PG-08 methods, all kept, plus 44 new. The two shell runs are the same identities and are not added together. No Gradle, project compilation, project JUnit, lint or compiled scan ran.

## 17. Failures and corrections

- Baseline at the start commit: 112/113 from Git Bash (CAP10-F01), 113/113 from PowerShell. The failed log is preserved.
- Test-first failures preceded the CMS, canonical order, pre-spawn, freshness, transition, signing helper, validity cap and control package changes.
- The stage 4 graph was first derived as 25 tasks and corrected to 16 before commit.
- One `javap` call in a removed scratch folder left the shell in the canonical root; nothing was written there.
- Finding IDs were added to the regression tests late (§1).

## 18. Preservation (at the tested commit)

Protected paths changed since start: none. Historical evidence 616/616 rows; DG-06 27/27; PG-08 33/33; APK 9,111,682 bytes, SHA-256 `924f3087f31d34f036b1d4ef2121c10296e4e91d7cec60c8f68dfb267617f654`; four legacy files identical in worktree and canonical checkout; 19 scientific main files; 225 authored JUnit methods (NOT RUN); six lockfiles; 598 pins (plus one excluded cached alternate); canonical checkout clean and unmoved. `math/engine-numeric/src` and `build.gradle.kts` unchanged.

## 19. Storage and cost

| Free bytes | C: | D: |
|---|---:|---:|
| Start | 77,688,377,344 | 61,430,288,384 |
| Before this report | 77,685,669,888 | 61,903,499,264 |

The changes are not attributed to this mission. Its evidence is about 2.7 MB under `tmp/p05-b1-cap10-evidence`. Nothing was installed or purchased, no dependency or toolchain was downloaded, and no GitHub Actions ran. Outbound requests carried only public coordinates, versions and advisory identifiers: advisory queries, two official checksum files and two documentation lookups.

## 20. Commits

From `371ff16a`: `c5afa37`, `63f6365`, `d33402b`, `4412751`, `d7765f6`, `12bbcd1`, `98a1059`, `ca6d494`, `a34f103`, `5bc69c6`, `b1d48d0`, `2f3a761`. The report and continuity commits that follow change documentation only; their identities are in the continuity record and the final handoff. Source trees at the tested commit: audit `6fdd2975fee3819326a07f2102912b9f6c137043`, `gradle/qualification` `ebbebfb1a3d1a3d900b9a5c9fdfcf52b610474e5`, numeric source `5fe82cb34e9dc41bee1e4c8e8f57638944e1d960`.

## 21. Sealed evidence (local, not in Git)

| Manifest in `tmp/p05-b1-cap10-evidence` | Rows | SHA-256 |
|---|---:|---|
| `sealed-evidence-manifest.json` (baseline, frozen runs, advisories, provenance, scans) | 179 | `fd149102f7a605817ff1252d324962c8e67170dda40f1ae4325f5432dceaad44` |
| `sealed-final-manifest.json` (final runs at the tested commit, preservation) | 11 | `56b2bcfc4240164b93477b6015cb8b2fb6dca7908b9daa91cadf80e749866fe9` |

## 22. Continuity

`docs/continuity/CALCULATOR_CONTINUE_CHAT.md` is extended by appending only, ending in `CURRENT RESUME HERE`. Its blob at the start was `b5f5df5f98674f2d2f239837feb586841f15d78c`. Its new identity cannot be stated inside a report that it cites; it is in the final handoff.

## 23. Director decisions

| # | Decision | Recommendation |
|---|---|---|
| D1 | Gradle 8.9 advisories: keep 8.9 with a sole-user, no-untrusted-process condition during each stage, or authorize 8.14.9 or later | Keep 8.9 with the condition for these three internal stages, if it can really be met; upgrade before release |
| D2 | Distribution provenance A/B/C/D | B |
| D3 | CVE-2026-53914: bounded disposition or KGP upgrade | Bounded disposition for stages 3–5; upgrade before release |
| D4 | Key custody: separate computer or separate standard account; then create the certificate and send only its fingerprint | Separate computer |
| D5 | Activation: authorize setting the pin and `PRODUCTION_ENABLED` in a reviewed change | Only after D1–D4 and §24 |
| D6 | Task graphs: accept the predictions, or authorize discovery | Accept; a mismatch costs one order and no task runs |

The signed order names only CVE-2026-53914, so the risk decision record it cites must also list the Gradle advisories. The signing key here is separate from the future release signing key.

## 24. Independent review requirements

A non-author should review the delta from `371ff16a` to the published head, with attention to: canonical parsing and signature-before-parse order; the envelope checks in the verifier and their negative cases; completeness of the pre-spawn list; the transition tool's refusal cases; the signing helper's unexercised interactive path; the control package's measured inputs; the stage 4 graph derivation; the Gradle advisory applicability calls; the CVE absence argument; the trust procedure's custody claims.

## 25. Shortest path to the first real stage

1. Director decides D1–D4 and D6.
2. Non-author review of this delta.
3. Director creates the certificate and sends its fingerprint.
4. Authorized activation change (pin and flag), narrow review, protocol rebinding.
5. Stage 1: guarded fast-forward of the canonical checkout. Stage 2: host suites and source gate there, from Windows PowerShell.
6. Prepare the stage 3 control package, Director signs, one launch.

## Blockers

| Blocker | Cause and evidence | Impact | Smallest resolution |
|---|---|---|---|
| Custody | Agent account is in local Administrators | No independent signature possible | D4 |
| No trust anchor, activation off | Required by this mission | No launch | D5 after review |
| Gradle 8.9 advisories undecided | §10 | Register forbids starting Gradle | D1 |
| CVE disposition expired | §12 | Same | D3 |
| Provenance limitation | §13 | Order requires a distribution decision | D2 |
| No independent acceptance | Author cannot accept own work | Activation must not proceed | §24 |

## Open debt

| ID | Item | Impact | Trigger | Status |
|---|---|---|---|---|
| TD-CAP10-01 | The order schema does not bind the Gradle advisory decision | It depends on the cited record listing it | before a stage 3 order, if 8.9 is kept | OPEN |
| TD-CAP10-02 | Interactive signing path has no executed test | A defect would surface at the ceremony; the verifier still checks the output | first ceremony | OPEN |
| TD-CAP10-03 | Task graphs unobserved | A wrong list spends one order | stages 3–5 | OPEN |
| TD-CAP10-04 | Ignored build state is not inventoried | Unmeasured input to a build | with D3, before release | OPEN |

`DG07-NB04` (lexical source-audit limitation) remains accepted as before.

## Final state

Production activation: DISABLED (`PRODUCTION_ENABLED = False`). Director certificate pin: UNPROVISIONED (`DIRECTOR_CERT_SHA256 = None`). Actual Director private key: NOT CREATED OR ACCESSED. Actual signed production orders: NOT ISSUED. CVE exception: NOT AUTHORIZED. Distribution provenance approval: DIRECTOR DECISION PENDING. Real Gradle: NOT RUN. Actual observer lifecycle: NOT RUN. B1 project compilation: NOT RUN. B1 project JUnit: NOT RUN. Project lint: NOT RUN. Compiled API24 gate: NOT RUN. Seventh lockfile: PENDING. Physical qualification: PENDING (USB physical device only; no emulator; an API 29 phone does not close API 24). `D-45/B10`: CONSUMED. Full P04: PARTIAL. Production release: NO-GO. GitHub Actions: ZERO. Additional expenditure: ZERO.
