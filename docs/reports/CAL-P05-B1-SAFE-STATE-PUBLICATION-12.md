# CAL-P05-B1 safe latest-state publication — recovery report

**Date:** 2026-12-28 Cairo. **Author:** Claude Sonnet 5.6 (`claude-sonnet-5-6`), Claude Code desktop. **Authority:** Director's publication instruction. Recovery, verification and publication only: no remediation, no source change, no acceptance.

## Result

- **Latest legitimate candidate:** the remote engineering head `33b8ea77a6444337543f6335147988cc99c90ff6` / `b88a85ce252643f2db9b7969f31943b9566c7948`, a documentation-only child of `c0c4638` (the CAP11 adjudication). Outside `docs/` it is identical to the tested commit `2f3a76137be10569d54fe4a5371bbf6fa649f7b8`.
- **`CAL-P05-B1-CAP10-FOCUSED-REMEDIATION-12`: NOT STARTED, as far as this machine shows.** No branch, worktree, commit, stash or uncommitted file holds remediation work. The mission name appears in none of the Claude, Codex, OpenCode or Antigravity records searched, apart from the Director's publication request itself. The adjudication proposes a "CAP-10-R1" correction and records that no prompt was issued. **Limit:** work done on another computer or in a web-only tool cannot be seen from here; none of it has reached GitHub.
- **CAP11 findings F01–F09: all OPEN.** No code has changed since the review.

## Searched

Both registered worktrees (clean, no hidden index flags), all local branches (none ahead of the remote head), stashes (none), reflogs, unreachable objects, other clones of the harness files on `D:` and the user profile (only the known worktree), and the agent records above.

## Verification on `33b8ea77`

| Check | Result |
|---|---|
| Python host suite, Windows PowerShell | 157/157, 0 failures, errors or skips |
| Observer policy, Groovy 3.0.21 | 16/16 |
| SDK source gate | PASS; compiled gate NOT RUN |
| CAP10 sealed manifests | 179/179 and 11/11 |
| DG-06 / PG-08 / historical rows | 27/27, 33/33, 616/616 |
| Preservation | protected paths unchanged; four legacy files, APK, 19 main files, 225 authored JUnit methods (NOT RUN), six lockfiles, 598 pins |

New local evidence: `tmp/p05-b1-recovery-12-evidence/sealed-recovery-manifest.json`, 11 rows, SHA-256 `d2367379162a99d40a753deab15c665ba1a815f7b9bdd80e6421b6f42ce17afa`. No Gradle, compilation, download, key operation or GitHub Actions.

## Correction to the CAP-10 record (CAP11-F03, scan scope)

The CAP-10 report and the dependency register say no KAPT base class is in the 187 pinned jars **or the distribution jars**. The sealed script and `kapt-class-scan.json` cover only the 187 pinned jars. A scan of 293 distribution jars was run on 2026-12-25 and found no matching class, but its script and output were not sealed, and it did not open the one nested jar (`gradle-wrapper.jar` inside `gradle-wrapper-main-8.9.jar`). Treat the distribution half of that statement as **not supported by sealed evidence**. The earlier text is kept; this supersedes it. The rest of F03 remains open.

## Not published, and why

| Item | Reason |
|---|---|
| Evidence folders under `tmp/` | Local evidence by design; not tracked |
| Canonical checkout at `7f991f7` (clean, behind) | Holds no unique work; synchronizing it is Stage 1 and needs its own authorization |
| Unreachable Git objects: five automatic `security-guidance turn baseline` snapshots (19–20 December) and the superseded commit `892820d` | Intermediate file versions, not an engineering candidate. Left in place; Git may prune them in time |

The CAP11 reviewer saved no script files, so the eight CMS envelope cases must be rebuilt from the list in the adjudication.

## Remaining work

One bounded CAP-10-R1 correction of F01–F09 by the engineer the Director selects (the adjudication recommends Sol), then a focused non-author review by Neon. Then the toolchain, risk, custody and activation decisions, and the staged qualification. Real Gradle, observer lifecycle, B1 compilation, JUnit, lint and compiled API24 scan: **NOT RUN**. Production activation disabled; release **NO-GO**.
