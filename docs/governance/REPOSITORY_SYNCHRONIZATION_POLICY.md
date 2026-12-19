# REPOSITORY SYNCHRONIZATION POLICY

**Document ID:** GOV-SYNC-001  
**Mission of origin:** CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** BINDING for every local/remote reconciliation, including Architecture Authority corrections.

---

## 1. Pre-Synchronization Verification

Before synchronizing with the remote repository, verify and record:

1. **Repository identity** — local workspace is `D:\Job\calculator` and remote is the verified private `SuperPower-Calculator` repository under the Director account.
2. **Current branch** — `main` (unless an approved mission states otherwise).
3. **Current HEAD** — exact commit SHA.
4. **Working-tree and index status** — clean. If tracked/untracked work exists, preserve it intentionally under an approved commit before syncing; do not destroy or auto-hide it.
5. **Remote state** — fetch/inspect the approved remote namespace and target ref without altering local work first. Record remote HEAD SHA.
6. **Ancestry** — verify local HEAD is an ancestor of (or equal to) the approved remote HEAD using read-only Git commands.
7. **Change scope** — confirm the incoming commits match the handoff (previous HEAD, corrected HEAD, modified files).
8. **Approval** — confirm the mission/next step authorizing synchronization.

## 2. Synchronization Method

- Use **fast-forward-only** integration when local is a clean ancestor of remote: `git merge --ff-only <verified-remote-ref>`.
- After sync, verify the resulting local HEAD equals the approved remote HEAD, working tree is clean, legacy file SHA-256 identities are unchanged, and continuity/report evidence is updated.
- If local and remote histories diverged, **STOP**. Preserve both states and report the discrepancy to the Director/Architecture Authority. Do not improvise a merge.
- If there are unpushed local commits, stop and obtain direction before any integration.

## 3. Prohibited Operations

Force pull; destructive `reset --hard`; uncontrolled merge; rebase; `clean -fd`/`clean -fdx`; automatic `git stash` (including pop); force push (`--force`, `--force-with-lease`); history rewrite; deleting branches/commits to force alignment. Only fast-forward synchronization is allowed unless a new Director-approved mission defines a reviewed alternative.

## 4. Correction Reconciliation Workflow

1. Receive GPT-6.2 correction handoff with exact SHAs, files, root causes, corrections, evidence, risks, and next mission.
2. Verify repository identity, branch, clean status, local HEAD, and fetch remote safely.
3. Verify ancestry and inspect incoming commits/diffs.
4. Confirm legacy hashes and absence of secrets/unapproved files.
5. Fast-forward local `main` to the verified remote HEAD.
6. Run appropriate local verification for the changed scope (do not assume incoming evidence applies to local environment without inspection).
7. Update continuity (§K history, §L Git state, evidence register, `CURRENT RESUME HERE`) and, if required, record a bounded post-verification checkpoint without chasing its own SHA.

## 5. Current State

No remote synchronization has occurred before P01 repository creation. P01 publishes the initial baseline by ordinary non-force push; later synchronization follows this policy.
