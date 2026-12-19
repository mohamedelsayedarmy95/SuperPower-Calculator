# CI RESOURCE GOVERNANCE

**Document ID:** GOV-CI-001  
**Mission of origin:** CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** BINDING. Applies to GitHub Actions/CI and any future automated qualification service.

---

## 1. Resource Constraint

GitHub Actions credits are a scarce shared resource. Verification is **local-first**. No workflow execution is authorized in P01. This policy prevents accidental consumption and requires any future CI to be explicit, bounded, non-metered, and approved.

## 2. Current P01 Rules

- Do not create workflow files under `.github/workflows/` in this mission.
- Do not trigger any GitHub Actions workflow, schedule, or automated CI.
- After creating the private repository, disable GitHub Actions at the **repository level** where permissions allow and verify the effective setting.
- Verify there are no workflow definitions and no workflow runs. Do not claim Actions are disabled without confirmation; if repository-level disabling is unavailable, report the limitation.
- Do not change Actions settings for any other repository, organization, or account, and do not modify account-wide billing settings.
- No push-triggered, pull-request-triggered, or scheduled CI may be enabled.

## 3. Future CI Requirements (Only If Explicitly Approved)

Any later CI architecture must use:

- Explicit manual `workflow_dispatch` (or an equally approved explicit trigger) only; no automatic push/PR/schedule triggers without separate written approval.
- Batched qualification of approved meaningful commit groups — not oversized commits and not per-commit brute-force runs.
- Scoped jobs with least privilege (`permissions: contents: read` where possible), pinned action versions by full commit SHA, and no untrusted third-party actions.
- Execution timeouts, concurrency limits/cancellation, minimal caching, and controlled artifact retention.
- Zero unauthorized spending: no paid runners, larger runners, paid storage, or marketplace actions without prior Director authorization.
- Local JVM tests and static checks as the primary feedback loop; CI is an independent backstop, not a substitute for local evidence.
- A mission/commit is never treated as verified merely because it was pushed or because a workflow was queued.

## 4. Governing Rule

Pushing to GitHub does not authorize CI execution. The Director and Architecture Authority determine CI direction; any future workflow creation requires an approved mission and reviewed cost/resource analysis.

## 5. Verification Checklist

At handoff, confirm: workflow file count (expected zero), repository Actions effective state, Actions run count, and any blockers. Current P01 evidence is recorded in `docs/continuity/CALCULATOR_CONTINUE_CHAT.md` §L and `docs/reports/CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02-REPORT.md`.
