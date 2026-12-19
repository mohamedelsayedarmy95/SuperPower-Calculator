# SUPERPOWER CALCULATOR

**Status:** P02 Android foundation exists; qualification PARTIAL (prior offline build and device smoke reported, corrected checkpoint awaits local retest). **No calculator product features implemented.**  
**Canonical workspace:** `D:\Job\calculator` · **Canonical branch:** `main` · **Repository visibility:** private

> ## Legacy prototype warning
> The four original files in this repository (`index.html`, `styles.css`, `app.js`, `Untitled-1.py`) are a **LEGACY REFERENCE PROTOTYPE — NON-PRODUCTION — NOT RELEASE QUALIFIED**. They are preserved byte-for-byte as historical evidence. They must not be published, deployed, used for trusted scientific work, or treated as the product. The prototype contains confirmed critical arithmetic defects, false keyboard-shortcut claims, a stored DOM-injection sink, unvalidated persistence, and external font network requests. See `docs/features/FEATURE_REGISTRY.md` and `docs/audits/INITIAL_BASELINE_AUDIT.md`.

The project working identity is **SUPERPOWER CALCULATOR**: *Calculate. Understand. Learn. Teach. Discover.* The long-term target is a professional, offline-first Android scientific computing platform with a pure Kotlin/JVM mathematical kernel, an intelligent tutor and adaptive learning experience, scientific notebook, physics/engineering labs, graphing, statistics, and programmer tools. Those are roadmap goals, not implemented features. No trademark availability or unique-worldwide claim is made.

## Current repository state

| Area | State |
|---|---|
| Original prototype | Preserved untouched at repository root; SHA-256 identities recorded in `docs/continuity/CALCULATOR_CONTINUE_CHAT.md` |
| Android app / Gradle build | **Minimal native `:app` module present** — Kotlin, Jetpack Compose, Gradle Kotlin DSL, Gradle 8.9 wrapper, AGP 8.7.3, compileSdk 35, targetSdk 35, minSdk 24, offline build successful, debug APK installed and launched on authorized physical device (HONOR JSN-L22, API 29) |
| Mathematical kernel | Not implemented; contract proposed in `docs/mathematics/ENGINE_CONTRACT.md` |
| Product features | None implemented beyond the unqualified legacy prototype; roadmap capabilities are `PLANNED`/`UNSUPPORTED` |
| Automated test suite | **13 JVM tests reported passing at the pre-review checkpoint; retest pending** — BuildConfig contract, Manifest security contract, Resource/Theme contract (WCAG AA contrast, backup rules, string resources) |
| CI | Local-first; no workflow files; GitHub Actions disabled at repository level (verified in continuity §L) |
| Dependencies | **Pinned, locked; upstream verification PARTIAL** — 354 components, 598 artifacts; 590/598 verified against Google Maven / Maven Central / Gradle Plugin Portal checksums; 8 transitive Kotlin 1.9.20 artifacts lack official checksum endpoints (recorded as limitation) |
| Cost | Zero added developer expenditure; paid services, billing, and cloud infrastructure are prohibited |

## P02 Foundation summary (this mission)

- **Application identifier (provisional):** `com.superpowercalculator.app` — no domain ownership, trademark, or Play identity claim; Director ratification required.
- **Toolchain:** JDK 17.0.18 (Temurin), Gradle 8.9 (pinned wrapper, SHA-256 verified), AGP 8.7.3, Kotlin 2.1.0, Compose compiler plugin 2.1.0, Compose BOM `2024.12.01` (Compose 1.7.6, Material3 1.3.1), `activity-compose` 1.9.3, JUnit 4.13.2.
- **API levels:** `compileSdk 35`, `targetSdk 35` (AGP 8.7 maximum), `minSdk 24`. Official Play target-API guidance (new apps/updates require API 36+ from 2026-08-31) recorded; this foundation is **not release/Play eligible** and requires a separately authorized toolchain upgrade before release.
- **Security baseline:** No `INTERNET` permission; `allowBackup="false"`; backup rules corrected to include device-protected domains; source manifest declares only `MainActivity` (MAIN/LAUNCHER). Effective merged/packaged permissions and components, backup resources and signing need requalification; no intentional network, tracking, ads or account features. Debug signing only via pre-existing `~/.android/debug.keystore`.
- **UI foundation:** Minimal Compose screen (`FoundationScreen`) rendering application name "SuperPower Calculator" with honest foundation status text; Material3 theming with light/dark palette meeting WCAG AA contrast; `enableEdgeToEdge()` with `WindowInsets.safeDrawing` and vertical scroll for portrait/landscape resilience; strings in `res/values/strings.xml`.
- **Verification:** Offline build (`gradlew.bat --offline --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`) — BUILD SUCCESSFUL; 13 JVM tests passed; lint 0 errors, 2 warnings (OldTargetApi for targetSdk 35 — documented debt; MissingApplicationIcon — documented debt). Dependency verification metadata + lockfiles generated. Supply-chain verification: 590/598 reported upstream matches; per-artifact evidence pending.
- **Physical device:** HONOR JSN-L22 (API 29, arm64-v8a, security patch 2020-08-01) — APK installed, MainActivity launched and reached RESUMED state, background/resume verified, orientation setting modified outside scope; orientation NOT QUALIFIED; no crash logs reported.

**Next gate:** P02 closure only; see continuity Q.5. P03 is not authorized by these documents.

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
