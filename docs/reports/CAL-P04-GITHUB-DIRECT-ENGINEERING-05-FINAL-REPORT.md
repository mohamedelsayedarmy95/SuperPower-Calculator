# CAL-P04-GITHUB-DIRECT-ENGINEERING-05-FINAL — focused persistence remediation

**Date:** 2026-12-20 Cairo. **Implementer:** GPT-6.2, GitHub source only. **Verdict:** SOURCE CANDIDATE; independent review and execution NOT RUN. Director continuation authorizes H02/H03 only, not P04 promotion or build.

## Identity and evidence boundaries

Private candidate `engineering/p04-direct-batch-01`; reviewed parent `8bc4bcf364ffac402c5681525483c7813a350cc0` / `b147924a264c71fd2586fd6cf32a887148e4522e`; corrected source `7ce0afb9cd7c760a34417e617f68db270727d3e4` / `cd6cb51ac9f4e9d588c0ef7925c5319d71afc261`. Protected main `61ee1ba199c08bfb70926bfa16fdd3ce8e88fda0`. Last locally qualified checkpoint `087f3545ac3cd20250cfe10cbb640cef3cb9b5ca` / `f7c8bf59b8ca86108ae30eab4bf0e9b0ed2bbb3d`: DeepSeek reported 937 runner cases, both lint variants pass; no local raw log inspection by current source author. Nemotron's supplied review on 05 was CHANGES REQUIRED (not independently re-executed). H02 and H03 identifiers are assigned for continuity.

## Root causes and correction

| Finding | Cause | Corrected source |
|---|---|---|
| H02 MEDIUM | Worker caught RuntimeException only; submit and post failures could leave active ticket with no completion. | Atomic settlement mailbox published in finally, checked/nonfatal Error handling, interruption preserved, fatal VM/ThreadDeath/LinkageError propagated. Pre-armed main observer before IO, immediate post and 32 ms delayed observation; stale callbacks identity-bound and removed. Submit failure blocks a late queued task using atomic claim; if it already claimed IO, mark failure and retain ownership until settled. |
| H03 LOW | Trim and prune per event can discard UUID mapping before refresh later in same batch. | Update all batch entries first, then trim once and prune mapping against final retained IDs. At most 100 existing + 100 pending entries staged on worker, 100 committed. |

No main-thread disk work, no worker mutation of controller/UI, no unbounded queue, no new dependency, no automatic retries. If delayed observation is rejected mid-work, admission is revoked, pending cleared, and current IO retains ownership. Immediate completion can settle failure; if both routes fail, a subsequent main entry can settle a completed operation. Android main looper termination/process death or never-returning IO cannot be made recoverable by violating main confinement or starting a second writer. Actual Handler/AtomicFile and lifecycle behavior still requires device evidence. Historical saved values remain untrusted and recall requires fresh evaluation.

## Exact scope

Recursive Git trees (nontruncated) and compare API confirmed precisely three source/test paths changed, all other 200 blobs identical:
- `app/src/main/java/com/superpowercalculator/app/calculator/HistoryPersistenceController.kt`
- `app/src/main/java/com/superpowercalculator/app/calculator/AndroidHistoryOwner.kt`
- `app/src/test/java/com/superpowercalculator/app/calculator/HistoryPersistenceControllerTest.kt`

No changes to math, Instrument design, manifests, backup/permissions, legacy, build files, dependency locks or verification metadata. Candidate tree has no .github/workflows paths; repository Actions runs query returned zero before publication. No workflow-list endpoint access; no claim about account settings beyond observed evidence.

## Tests authored — NOT RUN

Seven new methods cover checked worker failure and reload, nonfatal Error during save and stale admission rejection, throwing submit with late queued task, rejected immediate post and fallback, initial observer rejection before IO, both delivery routes lost while IO runs and safe main-entry settlement, and stable UUID at full retention across [new entry, refresh] pending batch. Original 12 controller tests retained; original 4 added HistoryStore tests untouched. 937 + (16 + 7) × 2 = 983 conditional expected runner cases, not actual. No local compile/lint/tests, no new APK, no physical device, no local filesystem/disk measurements, no CI, no downloads or expenditure.

## Required next gates

Nemotron focused read-only correction review against published HEAD/tree and three-path delta; no repeated full audits. Then DeepSeek fresh guarded offline JVM/lint at the exact candidate, explicit renewed D-45 conditional internal authority and all previous guards; preserve prior test floor and return actual XML/log evidence, no APK, device, source mutation, CI or promotion. Correct only concrete findings. Structured exact reuse (Ans/memory/variables), full editable history and Arabic-Indic source mapping remain gated. P04 PARTIAL, P05–P16 preserved, release NO-GO. Physical deferral remains in force until separately authorized on correct candidate; historic 07B-FINAL APK not suitable for this candidate. Director alone authorizes promotion.
