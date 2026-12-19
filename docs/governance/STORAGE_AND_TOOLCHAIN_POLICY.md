# STORAGE AND TOOLCHAIN POLICY

**Document ID:** GOV-ST-001  
**Mission of origin:** CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** BINDING. Protects local disk capacity (especially C:) and shared development toolchains.

---

## 1. Local Capacity and Shared Resources

The development laptop is shared with other projects (including StockMind and ShapeShred). C: capacity is limited; D: is the preferred project-artifact drive. Existing toolchains, SDKs, Gradle caches, Android Studio installations, JDKs, and device data may be shared. **Reuse existing compatible tools; do not delete, relocate, reconfigure, or modify shared toolchains or caches.**

## 2. Prohibited Actions

**Unconditional project prohibition:** installing or running Android Emulator, creating or modifying AVDs, and downloading Android system images. Lack of a physical device is a verification blocker, not an exception. Only an explicit Director amendment of this policy can change this prohibition.

For the remaining items, a future mission requires explicit Director authorization with a storage/cost assessment:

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

## 4. Pre-build storage gate

Before invoking a build, wrapper bootstrap, dependency resolver or IDE sync, inventory compatible installed/cached artifacts, the actual Gradle user home and temporary directories, and free space on both volumes. Prefer a bounded offline probe using the existing compatible cache; never duplicate a cache just to make a build pass. If a download or material additional write is required, report exact missing coordinates/versions, destination, estimated download and installed sizes, and remaining disk headroom; stop before downloading until explicitly authorized. Do not delete or relocate unrelated data to recover space. Normal build-generated cache writes, if authorized, must be measured and distinguished from changing shared cache configuration or deleting shared contents. Attribute unexplained disk deltas only when supported by evidence.

## 5. Toolchain Decisions

Tool installation/upgrade is a separate authorized action, not an incidental step inside a feature mission. If an existing tool is incompatible, document the evidence and request Director approval for the smallest compliant change. Prefer JVM tests for Android-independent math logic and reuse already-present tools.

## 6. P01 Baseline Measurement

Actual C:/D: free/used figures before and after this mission are recorded in `docs/reports/CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02-REPORT.md`; no installs, emulator activity, caches, or shared toolchain changes occurred.

## Shared Gradle cache protection (Mission 04 follow-up)

Mission 04 reported automatic Gradle LRU cleanup during Mission 03, and zero deletions during its protected invocation. Every future authorized Gradle invocation for this project must explicitly pass `-I gradle/no-cache-cleanup.init.gradle.kts` from the repository root (or its verified absolute path), use offline mode unless separately authorized, and check the protection marker. The tracked script replaces the temporary mission script; its exact checked-in version must be locally qualified on the pinned Gradle before relying on it. Do not run unguarded IDE sync, Gradle probes, or wrapper bootstrap. Do not install global init scripts or change shared settings. This does not control unrelated projects, other processes, or project-owned cache cleanup. Continue measuring storage; no blanket retention or download authorization. Reference: https://docs.gradle.org/current/userguide/directory_layout.html .
