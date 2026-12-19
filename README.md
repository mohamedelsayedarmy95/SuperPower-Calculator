# SUPERPOWER CALCULATOR

**Status:** P02 native Android foundation and bounded Mission 05 USB smoke accepted by Architecture Authority for internal development only, pending Director ratification. Pre-build security/storage gates remain mandatory; release NO-GO. The P03 exact-arithmetic kernel was added under Mission 06; independent source review = PARTIAL; closure 06A independently reviewed; its two resource-accounting corrections were made in 06A-FINAL and await independent review before P04 integration. **The app exposes no calculator features.**
**Canonical workspace:** `D:\Job\calculator` · **Canonical branch:** `main` · **Repository visibility:** private

> ## Legacy prototype warning
> The four original files in this repository (`index.html`, `styles.css`, `app.js`, `Untitled-1.py`) are a **LEGACY REFERENCE PROTOTYPE — NON-PRODUCTION — NOT RELEASE QUALIFIED**. They are preserved byte-for-byte as historical evidence. They must not be published, deployed, used for trusted scientific work, or treated as the product. The prototype contains confirmed critical arithmetic defects, false keyboard-shortcut claims, a stored DOM-injection sink, unvalidated persistence, and external font network requests. See `docs/features/FEATURE_REGISTRY.md` and `docs/audits/INITIAL_BASELINE_AUDIT.md`.

The project working identity is **SUPERPOWER CALCULATOR**: *Calculate. Understand. Learn. Teach. Discover.* The long-term target is a professional, offline-first Android scientific computing platform with a pure Kotlin/JVM mathematical kernel, an intelligent tutor and adaptive learning experience, scientific notebook, physics/engineering labs, graphing, statistics, and programmer tools. Those are roadmap goals, not implemented features. No trademark availability or unique-worldwide claim is made.

## Current repository state

| Area | State |
|---|---|
| Original prototype | Preserved untouched at repository root; SHA-256 identities recorded in `docs/continuity/CALCULATOR_CONTINUE_CHAT.md` |
| Android app / Gradle build | **Minimal native `:app` module present** — Kotlin, Jetpack Compose, Gradle Kotlin DSL, Gradle 8.9 wrapper, AGP 8.7.3, compileSdk 35, targetSdk 35, minSdk 24; fresh offline clean debug build (`60/60` tasks executed) and `apksigner` v2 debug verification PASS; physical device smoke of rebuilt corrected APK `NOT RUN / BLOCKED` (no USB phone connected during Mission 04; prior pre-correction APK smoke reported on HONOR JSN-L22 API 29) |
| Mathematical kernel | Exact rational arithmetic only, in `:math:contracts`, `:math:parser`, `:math:engine-exact` (`P03-EBNF-1`, `P03-EXACT-3`); JVM-tested, not used by the app. No functions, constants or approximate arithmetic. See `docs/mathematics/ENGINE_CONTRACT.md` §12 |
| Product features | None implemented beyond the unqualified legacy prototype; roadmap capabilities are `PLANNED`/`UNSUPPORTED` |
| Automated test suite | **746 math-kernel cases** (contracts 67, parser 105, engine 574; 06A-FINAL) and **23 app tests in each of the debug and release variants** (closure 06A, not rerun since) passing, 0 failed, 0 skipped. App: BuildConfig (3), Source Manifest (3), Resource/Theme & Backup (7), Merged Manifest allowlist and negative fixtures (10) |
| CI | Local-first; no workflow files; GitHub Actions disabled at repository level (`enabled: false`, 0 workflows, 0 runs — re-verified in Mission 04) |
| Dependencies | **Pinned, locked; 598/598 upstream-verified (354 components)** — 328 upstream SHA-256, 21 cryptographic PGP `VALIDSIG` (including all 8 Kotlin 1.9.20 artifacts), 249 upstream SHA-1 + local SHA-256; 81/81 shipped runtime components declare Apache-2.0 with 0 OSV advisories; 16 build-tool-only OSV advisories tracked for future upgrade; Gradle `<verify-signatures>` remains `false` offline |
| Cost | Zero added developer expenditure; paid services, billing, and cloud infrastructure are prohibited |

## P02 Foundation summary (after Mission 04 closure work)

- **Application identifier (provisional):** `com.superpowercalculator.app` — no domain ownership, trademark, or Play identity claim; Director ratification required.
- **Toolchain (internal development baseline only):** JDK 17.0.18 (Temurin), Gradle 8.9 (pinned wrapper, SHA-256 verified), AGP 8.7.3, Kotlin 2.1.0, Compose compiler plugin 2.1.0, Compose BOM `2024.12.01` (Compose 1.7.6, Material3 1.3.1), `activity-compose` 1.9.3, JUnit 4.13.2.
- **API levels & Play readiness:** `compileSdk 35`, `targetSdk 35` (AGP 8.7 maximum), `minSdk 24`. Official Google Play policy requires `targetSdk >= 36` for new apps/updates from `2026-08-31`; minimum AGP supporting API 36 is `8.9.1` (requiring Gradle `8.11.1+`). Read-only Mission 04 cache audit confirmed no complete API 36-compatible AGP stack is currently cached offline. This foundation is **not release/Play eligible** and requires a separately authorized toolchain upgrade before release.
- **Security baseline (verified against source, merged debug/release, and packaged APK manifests):** Zero `INTERNET` or dangerous permissions; `allowBackup="false"`; `usesCleartextTraffic="false"`; all 9 Android Auto Backup domains (including `device_root`, `device_file`, `device_database`, `device_sharedpref`) excluded and verified compiled inside `app-debug.apk` via `aapt2 dump xmltree`; narrow allowlist enforced automatically on merged debug (`debuggable="true"`) and merged release (`debuggable` absent) manifests covering `MainActivity` (`exported="true"`, `MAIN`/`LAUNCHER`, no deep links), `androidx.core:1.13.1` `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (`signature`) + `CoreComponentFactory`, `androidx.startup.InitializationProvider` (`exported="false"`, 3 allowlisted initializers), and `androidx.profileinstaller.ProfileInstallReceiver` (`exported="true"`, restricted by `android.permission.DUMP`). Explicit `apksigner verify --verbose --print-certs` PASS (exit 0, APK Signature Scheme v2, Android Debug RSA-2048 certificate only — not release signing).
- **UI foundation:** Minimal Compose screen (`FoundationScreen`) rendering application name "SuperPower Calculator" with honest foundation status text; Material3 theming with light/dark palette meeting WCAG AA contrast; `enableEdgeToEdge()` with `WindowInsets.safeDrawing` and vertical scroll; strings in `res/values/strings.xml`.
- **Verification:** Fresh clean offline build (`:app:clean :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` with invocation-scoped `-I` `Cleanup.DISABLED`) — `BUILD SUCCESSFUL` (`60/60` tasks executed); 23/23 JVM tests passed; lint 0 errors, 2 warnings (`OldTargetApi`, `MissingApplicationIcon`). Rebuilt debug APK: `app/build/outputs/apk/debug/app-debug.apk` (`8,709,870` bytes, SHA-256 `00B3D3A41F8CAD877B36D2B74C08B2F7A8991B3588B322F41617BFABE0F5E7DA`).
- **Physical device status:** Prior pre-correction APK (`5D1E197F...`) smoke was reported on HONOR JSN-L22 (API 29) in Mission 03 with out-of-scope rotation setting changes (original values `UNKNOWN`; orientation `NOT QUALIFIED`). During Mission 04, no authorized USB phone was attached (`adb devices -l` empty), so smoke requalification of the rebuilt corrected debug APK (`00B3D3A4...`) is **`BLOCKED` / `NOT RUN`**.

**Next gate:** independent review of 06A-FINAL; Neon leads P04 UI/UX after acceptance and Director authorization. See continuity `CURRENT RESUME HERE`.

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

Every mission records actual commands, results, device/tool context, limitations, and unresolved findings in the canonical continuity file and a report under `docs/reports/`. Current reports: `CAL-SOVEREIGN-FOUNDATION-01-REPORT.md`, `CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02-REPORT.md`, `CAL-SOVEREIGN-ANDROID-FOUNDATION-03-REPORT.md`, and `CAL-SOVEREIGN-ANDROID-FOUNDATION-CLOSURE-04-REPORT.md`. Unimplemented things are labeled `NOT RUN`, `PLANNED`, or `UNSUPPORTED`, never `PASS`.
