# PHYSICAL DEVICE TESTING POLICY

**Document ID:** QUAL-DEV-001  
**Mission of origin:** CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** BINDING for future Android runtime qualification. Complements `docs/quality/VERIFICATION_STANDARD.md` and `docs/governance/STORAGE_AND_TOOLCHAIN_POLICY.md`.

---

## 1. Policy

Future Android runtime qualification uses **physical Android devices** connected to the development laptop by USB and controlled through ADB. Emulator creation and execution are prohibited. Pure Kotlin/JVM logic (parser, math engines, contracts, formatters, serializers) is verified with local JVM tests; device tests cover framework, Compose UI, storage, accessibility, performance, and platform integration.

## 2. Current Mission Limits

In P01 (and all missions without explicit runtime authorization): do not create/enable developer options, install an APK, clear application data, remove existing applications, change device settings, or run tests on a device. No instrumented test exists yet to run. No emulator binaries, AVDs, or system images may be downloaded or created.

## 3. Future Device Test Procedure

1. Identify connected devices explicitly (`adb devices -l`); confirm the intended device serial and model.
2. Record device identity and environment: manufacturer/model, hardware/ABI, Android release/API level, build fingerprint, locale, font scale, display/RTL state, and whether it is a low/mid/high tier device.
3. Install only the approved test artifact with a recorded build/commit hash; preserve existing user data unless an explicitly approved clean-install test requires otherwise.
4. Execute a documented test script covering assigned scenarios (smoke, functional, storage/corruption, rotation/process death, accessibility TalkBack/keyboard, RTL/Arabic, performance) and record actual outputs, logs (redacted of personal data), and failures.
5. Uninstall only the test app if appropriate; never remove unrelated user applications/data.
6. Record results with pass/fail/not-run statuses, device coverage, and limitations in the mission verification log and continuity. **One device result does not prove universal Android compatibility.**

## 4. Evidence Requirements

Reports must state: device identity/Android version, artifact commit/hash, exact commands/scripts, observed results, failures/triage, locale/font scale, and which device classes remain untested. Claims such as "works on Android" require a documented coverage statement, not a single smoke run. Accessibility checks involving TalkBack are manual device scripts plus automation where available; unavailable tooling is `NOT RUN`.

## 5. Security and Privacy

- Use a test artifact/signing configuration authorized for the phase; no production signing keys are needed for debug/internal device qualification.
- Do not extract personal user data from devices; logs must exclude unrelated apps and sensitive content.
- Device tests must not reset, root, flash, or reconfigure the user's physical device without explicit authorization.

## 6. Storage Discipline

Do not install emulators, system images, or duplicate SDK tooling to enable testing. If a physical device is unavailable, runtime evidence remains `BLOCKED`/`NOT RUN`; the gap is reported rather than simulated as device evidence.
