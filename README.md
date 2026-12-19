# SUPERPOWER CALCULATOR

**Status:** P01 repository and governance baseline. **No Android application exists yet.**  
**Canonical workspace:** `D:\Job\calculator` · **Canonical branch:** `main` · **Repository visibility:** private

> ## Legacy prototype warning
> The four original files in this repository (`index.html`, `styles.css`, `app.js`, `Untitled-1.py`) are a **LEGACY REFERENCE PROTOTYPE — NON-PRODUCTION — NOT RELEASE QUALIFIED**. They are preserved byte-for-byte as historical evidence. They must not be published, deployed, used for trusted scientific work, or treated as the product. The prototype contains confirmed critical arithmetic defects, false keyboard-shortcut claims, a stored DOM-injection sink, unvalidated persistence, and external font network requests. See `docs/features/FEATURE_REGISTRY.md` and `docs/audits/INITIAL_BASELINE_AUDIT.md`.

The project working identity is **SUPERPOWER CALCULATOR**: *Calculate. Understand. Learn. Teach. Discover.* The long-term target is a professional, offline-first Android scientific computing platform with a pure Kotlin/JVM mathematical kernel, an intelligent tutor and adaptive learning experience, scientific notebook, physics/engineering labs, graphing, statistics, and programmer tools. Those are roadmap goals, not implemented features. No trademark availability or unique-worldwide claim is made.

## Current repository state

| Area | State |
|---|---|
| Original prototype | Preserved untouched at repository root; SHA-256 identities recorded in `docs/continuity/CALCULATOR_CONTINUE_CHAT.md` |
| Android app / Gradle build | Not created |
| Mathematical kernel | Not implemented; contract proposed in `docs/mathematics/ENGINE_CONTRACT.md` |
| Product features | None implemented beyond the unqualified legacy prototype; roadmap capabilities are `PLANNED`/`UNSUPPORTED` |
| Automated test suite | None yet; P00 Node VM/Python audit evidence is recorded in `docs/quality/VERIFICATION_STANDARD.md` |
| CI | Local-first; no workflow files; GitHub Actions disabled at repository level (verified in continuity §L) |
| Dependencies | No third-party dependency installed or approved; candidates are `PENDING VERIFICATION` in `docs/dependencies/DEPENDENCY_AND_LICENSE_REGISTER.md` |
| Cost | Zero added developer expenditure; paid services, billing, and cloud infrastructure are prohibited |

## Binding governance

Start with `AGENTS.md`. Authoritative policies live under `docs/governance/`:

- `ENGINEERING_CONSTITUTION.md` — overarching rules and authority.
- `ZERO_COST_POLICY.md` — zero additional cost and local execution.
- `ANTI_VIBE_CODING_POLICY.md`, `HUMAN_GRADE_ENGINEERING_STANDARD.md`, `CLEAN_CODE_STANDARD.md`, `ARCHITECTURE_INTEGRITY_POLICY.md`, `TECHNICAL_DEBT_POLICY.md`.
- `ZERO_FAKE_FEATURES_POLICY.md` — user-visible truthfulness and feature statuses.
- `GITHUB_ENGINEERING_POLICY.md`, `CI_RESOURCE_GOVERNANCE.md`, `REPOSITORY_SYNCHRONIZATION_POLICY.md`, `STORAGE_AND_TOOLCHAIN_POLICY.md`.

Architecture, mathematics, security, quality, dependency, feature, roadmap, and release documents are indexed in `docs/architecture/MASTER_ARCHITECTURE.md`, `docs/mathematics/ENGINE_CONTRACT.md`, `docs/security/THREAT_MODEL.md`, and `docs/continuity/CALCULATOR_CONTINUE_CHAT.md`.

## Architecture direction

Approved direction for technical qualification: native Android, Kotlin, Jetpack Compose, modular monolith, pragmatic Clean Architecture, unidirectional data flow, immutable UI state, pure Kotlin/JVM math kernel, explicit domain contracts, local persistence, offline-first computation with no mandatory backend, account, cloud computation, telemetry, or internet permission for core functionality. Exact libraries, toolchain versions, module boundaries, persistence technology, CAS engine, Android API levels, and recognition approach remain pending evidence-based qualification.

The intelligent tutor and adaptive experience are first-class proposed architectures: `docs/architecture/INTELLIGENT_TUTOR_ARCHITECTURE.md` and `docs/architecture/ADAPTIVE_EXPERIENCE_ARCHITECTURE.md`. No AI model is bundled and no paid AI/OCR/math API may be used.

## Legacy files and rights

- `app.js`, `index.html`, `styles.css` — legacy browser calculator prototype (Calcura branding; unqualified).
- `Untitled-1.py` — standalone legacy Python arithmetic CLI (unqualified; crashes on non-numeric input).
- The legacy `Calcura` / "Precision Engine" presentation is historical only; "Precision Engine" is not carried forward as a claim.
- No open-source license is granted by this repository. No public distribution right is asserted. Third-party license statuses remain `PENDING VERIFICATION`; see the dependency register.

## Verification and reporting

Every mission records actual commands, results, device/tool context, limitations, and unresolved findings in the canonical continuity file and a report under `docs/reports/`. Current reports: `CAL-SOVEREIGN-FOUNDATION-01-REPORT.md` and `CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02-REPORT.md`. Unimplemented things are labeled `NOT RUN`, `PLANNED`, or `UNSUPPORTED`, never `PASS`.
