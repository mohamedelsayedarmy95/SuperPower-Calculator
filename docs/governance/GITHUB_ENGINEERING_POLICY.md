# GITHUB ENGINEERING COLLABORATION POLICY

**Document ID:** GOV-GH-001  
**Mission of origin:** CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** BINDING for repository collaboration. Related: `CI_RESOURCE_GOVERNANCE.md`, `REPOSITORY_SYNCHRONIZATION_POLICY.md`.

---

## 1. Repository Identity

- **Owner:** verified Director GitHub account `mohamedelsayedarmy95`.
- **Repository:** `SuperPower-Calculator` — **PRIVATE**.
- **Canonical branch:** `main`.
- **Local workspace:** `D:\Job\calculator`.
- Only the single approved project repository may be created. Do not create repositories under other accounts/organizations, forks for normal work, webhooks, deploy keys, repository secrets, GitHub Apps, or additional integrations without explicit approval.
- GitHub Pages, public visibility, paid security features, and account-wide settings changes are prohibited.

## 2. Roles and Authority

| Role | Holder | Authority |
|---|---|---|
| Project Director | Director (user) | Final product, scope, spending, publication, and acceptance authority |
| Chief Software Architect / Architecture Authority | GPT-6.2 | Engineering direction; independent repository inspection and authorized corrections |
| Primary implementation agent | DeepSeek (OpenCode) | Executes approved local missions and publishes only authorized changes |
| Supporting agent | Nemotron 3 Ultra | Bounded tasks only when genuinely required/available and assigned; no work attributed otherwise |

No agent accepts its own production-facing work; Director/Architecture Authority review is required for milestones and releases.

## 3. Correction Handoff from Architecture Authority

When GPT-6.2 publishes authorized source corrections, the next implementation mission must receive: previous HEAD, corrected HEAD, exact commit identities, modified file scope, root causes, implemented corrections, actual verification evidence, outstanding risks, and the approved next mission. If any item is missing, stop and request clarification rather than guessing.

## 4. Commit and Branch Discipline

- Commit only intentional, reviewable changes with meaningful messages; keep legacy source preservation commits separate from governance or feature changes where practical.
- Do not commit secrets, tokens, keystores, `local.properties`, device data, generated build caches, or large binaries.
- No force push, no history rewrite, no destructive reset/clean, no automatic stash. Only ordinary fast-forward publication to `main` unless a later approved mission defines another reviewed flow.
- Avoid unnecessary branches/PRs. If a PR is approved for collaboration/review, it must reference the mission ID and include verification evidence.
- Local and remote `main` must point to the same commit after authorized publication; verify before handoff.

## 5. Access and Security

- Use existing authenticated `gh`/Git credential mechanisms; never print, paste, or store tokens in documentation/chat.
- Changes to repository visibility, collaborators, security settings, Actions permissions, or billing require explicit Director authorization. Actions/permission changes in the project repository are allowed only as stated in `CI_RESOURCE_GOVERNANCE.md`; never alter other repositories or account-wide settings.
- Repository-local Actions disabling and verification are part of P01; no workflow files or executions are permitted.
- Preserve historical evidence: never rewrite existing reports or hashes to hide past failures. Corrections append or clearly version.

## 6. Licensing and Ownership

No public/open-source license is added without Director authorization. Third-party material retains its own license and attribution; no ownership of third-party assets is claimed until verified. Legacy prototype contents remain user-owned project material, preserved as-is.
