# STORAGE AND TOOLCHAIN POLICY

**Document ID:** GOV-ST-001  
**Mission of origin:** CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** BINDING. Protects local disk capacity (especially C:) and shared development toolchains.

---

## 1. Local Capacity and Shared Resources

The development laptop is shared with other projects (including StockMind and ShapeShred). C: capacity is limited; D: is the preferred project-artifact drive. Existing toolchains, SDKs, Gradle caches, Android Studio installations, JDKs, and device data may be shared. **Reuse existing compatible tools; do not delete, relocate, reconfigure, or modify shared toolchains or caches.**

## 2. Prohibited Actions

Unless a future mission is explicitly authorized by the Director with a storage/cost assessment:

- Installing or running Android Emulator; creating or modifying AVDs; downloading Android system images.
- Installing duplicate Android Studio, Android SDK, JDK, Gradle distributions, or IDE copies.
- Downloading large AI models or language models into the project/environment.
- Creating additional clones, worktrees, Docker environments, or WSL environments.
- Accumulating large caches, build outputs, temp evidence bundles, or duplicate downloads.
- Downloading additional dependencies/tools not required by the authorized mission.
- Changing system-wide environment/PATH/configuration.
- Unapproved cleanup of shared caches or SDK components.

## 3. Required Reuse and Measurement

- Use the existing Android SDK at `D:\Development\Android\Sdk`, existing Temurin JDK 17.0.18, existing Android Studio `2025.3.4`, and existing cached Gradle wrapper distribution `9.4.1` where technically compatible. Discovery is not compatibility approval; versions are verified in the relevant phase.
- Measure free/used space on C: and D: **before and after each mission** using PowerShell-native filesystem inspection and report actual bytes/GB. If a proposed action would materially reduce free space, stop and report before proceeding.
- Keep new project artifacts on D: where practical; use the approved OS temp directory only for small transient test artifacts and do not create large evidence bundles. No tools or dependency caches are to be placed in the repository.
- Physical Android devices over USB/ADB are the runtime test target instead of emulators (see `docs/quality/PHYSICAL_DEVICE_TESTING_POLICY.md`). Do not enable developer options or modify device state outside an authorized test mission.

## 4. Toolchain Decisions

Tool installation/upgrade is a separate authorized action, not an incidental step inside a feature mission. If an existing tool is incompatible, document the evidence and request Director approval for the smallest compliant change. Prefer JVM tests for Android-independent math logic and reuse already-present tools.

## 5. P01 Baseline Measurement

Actual C:/D: free/used figures before and after this mission are recorded in `docs/reports/CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02-REPORT.md`; no installs, emulator activity, caches, or shared toolchain changes occurred.
