# CAL-P05-B1 CAP-12: toolchain recommendation and Director decision package

**Date:** 2026-12-28 Cairo. **Author:** Claude Sonnet 5.6 (`claude-sonnet-5-6`). **Status:** RECOMMENDATION. Nothing here is approved, downloaded, installed or changed.

## ملخص للمدير

**التوصية: الخيار (ب).** الانتقال إلى Gradle 8.14.9 مع Kotlin 2.4.21، مع بقاء AGP 8.7.3 وJDK 17 وminSdk 24 كما هي، وتشغيل التأهيل على حساب أو جهاز لا يستطيع أي حساب محلي آخر الكتابة فيه.

- **ما يعالجه:** الثغرة CVE-2026-53914 في Kotlin، والنشرات الست عشرة المعلنة ضد Gradle 8.9 (لا يظهر أي منها على 8.14.9 حسب بيانات OSV اليوم).
- **ما لا يعالجه:** صلاحية الكتابة المفتوحة على `D:\Development\Caches\Gradle` لأي مستخدم مصادَق عليه، ونشرات بقية أدوات البناء (لا يدخل أي منها في التطبيق)، ونشرات المكتبات المضمّنة داخل توزيعة 8.14.9 (لا يمكن فحصها قبل تنزيلها).
- **تكلفته:** تنزيلات جديدة، وإعادة توليد ملفات التحقق والأقفال بتشغيل Gradle مصرَّح به، وإعادة التأهيل بالكامل. لا توجد رسوم ترخيص.
- **حتى يصدر القرار:** لا يُشغَّل Gradle إطلاقاً.

القرارات المطلوبة في القسم الأخير.

## Verified starting facts

| Fact | Evidence |
|---|---|
| Current pair: Gradle 8.9, KGP 2.1.0, AGP 8.7.3, JDK 17 | repository build files |
| OSV lists 16 advisories for `org.gradle:gradle-core:8.9`; none for 8.14.9 | CAP-12 `advisories-gradle-core`, 2026-12-28 |
| CVE-2026-53914 is fixed from Kotlin 2.4.20; the classes its fix commit changes are in no scanned archive | CAP-10 advisory records; CAP-12 `toolchain-archive-scan.json` |
| KGP 2.4.20–2.4.21 officially supports Gradle 7.6.3–9.7.0 and AGP 8.5.2–9.3.1 | kotlinlang.org "Configure a Gradle project", read 2026-12-28 |
| KGP 2.5.0 needs AGP 8.8.2 or later | same table |
| 8.14.9 is the newest final 8.x release; its published `-bin.zip` SHA-256 is `a74b0d619ee5e00f660528209c00d653b176ff2bdd98f449573c5817c74cb8ff` | services.gradle.org, 2026-12-28 |
| Download sizes | **UNVERIFIED** (the size request failed on certificate revocation checking and was not bypassed) |

No 9.x release is a coherent choice today. The 9.x releases inside the Kotlin 2.4.21 tested range (up to 9.7.0) still carry 12 of the 16 advisories in OSS builds.

## Options

| | A: keep 8.9 / 2.1.0 | B: 8.14.9 / 2.4.21 (recommended) | C: hold |
|---|---|---|---|
| Gradle advisories | 16 remain | 0 known | not exercised |
| Kotlin CVE | present in version; fix-commit classes absent | fixed line | not exercised |
| Downloads | only the 8.9 ZIP for provenance | 8.14.9 ZIP and the Kotlin 2.4.21 artifacts | none |
| Gradle run before qualification | none | one authorized network resolution to write verification metadata and locks | none |
| Rework | written risk, advisory and distribution records | build files, pins, control harness constants, full requalification, new review | none |
| Product progress | B1 can be qualified soonest | B1 qualified after migration | B1 stays unverified |

**Why B.** A needs you to accept in writing 16 build-tool advisories, several of which allow another local account to run code as the builder, on a machine that has four enabled local accounts. B removes them with the smallest version change that stays inside the vendors' published ranges.

**Choose A if** an isolated single-user machine is available now and early qualification matters more than removing the advisories.

## What B does not fix

1. **Shared-cache permissions.** `Authenticated Users` can modify the Gradle user home, the distribution, the dependency cache and `daemon\8.9\registry.bin`. Gradle 8.9 finds a newly started daemon through that registry, so `--no-daemon` does not avoid it (bytecode evidence, CAP-12 `f08-daemon-registry.log`). An account that can write the registry may also defeat newer daemon authentication (**INFERRED**, not tested). Restricting who can write is therefore needed under every option.
2. **Other pinned build tools.** The pinned graph has 16 affected components and 62 advisory IDs, unchanged from 2026-12-25. All are build tools; none is on an app runtime or test classpath. One component is the Kotlin plugin, which B replaces; the other 15 (Netty, Bouncy Castle and others, resolved through AGP) stay until a separate AGP change.
3. **Libraries bundled in the distribution.** 8.9 carries 29 advisory IDs across 11 bundled coordinates. 8.14.9's contents are **UNVERIFIED** until it is downloaded.
4. **Source compatibility.** Kotlin 2.1.0 to 2.4.21 changes the compiler, the standard library and the Compose compiler. Warnings, lint, the API 24 gate and the APK identity are **NOT RUN** on the new pair.

## Sequence if B is approved

1. Author prepares the exact file list and argument vectors; independent reviewer checks them.
2. Download the approved files; verify each checksum before use; execute nothing from them.
3. Migrate on a new commit; rebind `director_records.TOOLCHAIN` and every harness pin.
4. Run the one authorized resolution that writes verification metadata and lockfiles.
5. Audit the new graph and distribution against current advisories.
6. Non-author review, then GPT-6.2 adjudication, then signed stage orders.

## Decisions requested

| # | Decision | Recommendation |
|---|---|---|
| 1 | Toolchain: A, B or C | **B** |
| 2 | If B: authorize downloading `gradle-8.14.9-bin.zip` (services.gradle.org, redirects to GitHub releases) and the Kotlin 2.4.21 artifacts (Maven Central), after the exact list is reviewed | authorize |
| 3 | Where qualification runs: a separate single-user computer you control, or a reviewed permission change on the shared Gradle user home | separate computer (your D4 recommendation) |
| 4 | Certificate and signing | keep disabled until remediation is independently accepted (D5) |
| 5 | Stage 4 graph: record 25 tasks as the prediction; discovery stays a separate order | record as predicted (D6) |

No decision here waives a risk, creates a key or authorizes a Gradle run by itself.

## Amendment — 2026-12-29 (supersedes "keep AGP 8.7.3" above)

Author: Claude Sonnet 5.6. The recommendation above did not check the Google Play target API rule. That was an omission.

**ملخص:** يشترط Google Play منذ 31 أغسطس 2026 أن يستهدف أي تطبيق جديد API 36، وانتهت مهلة التمديد في 1 نوفمبر 2026. التطبيق يستهدف 35، واستهداف 36 يحتاج AGP 8.9.1 أو أحدث. التوصية المعدلة: ترقية واحدة تشمل AGP من خط 8.13 و`compileSdk`/`targetSdk` 36، بدلاً من ترقيتين.

| Fact | Source (read 2026-12-29) |
|---|---|
| New apps and updates must target API 36 from 2026-08-31; extension to 2026-11-01 | developer.android.com/google/play/requirements/target-sdk |
| Minimum AGP for API 36 is 8.9.1; for 36.1 it is 8.13.0 | developer.android.com/build/releases/about-agp |
| AGP 8.10 needs Gradle 8.11.1; AGP 8.12 and 8.13 need Gradle 8.13 | same page |
| KGP 2.4.21 supports AGP 8.5.2–9.3.1 | the compatibility table cited above |
| SDK platform 36 and build tools 36.0.0 are already installed; the shared cache also holds AGP 8.10.1 and 8.12.0 (completeness not checked) | local inventory |

**Amended option B:** Gradle 8.14.9, KGP 2.4.21, **AGP 8.13 line, compileSdk 36, targetSdk 36**, JDK 17, minSdk 24. Exact patch versions and digests are pinned when downloads are authorized.

Added consequences: the API 36 behavior changes (edge-to-edge, large-screen orientation and resizing, back navigation) need source review and device testing; advisories of the new AGP dependency graph are not assessed; the Stage 5 predicted graph may change and stays a prediction.
