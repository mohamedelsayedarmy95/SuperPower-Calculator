package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.BindingOriginKind
import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.ContractVersions
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationRequirement
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.util.UUID
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryPersistenceControllerTest {
    private class ManualWorker : CalculationDispatcher {
        val tasks = ArrayDeque<Runnable>()
        var admit = true
        var submitFailure: Throwable? = null
        var enqueueBeforeFailure = false
        var running = false
        override fun submit(task: Runnable): Boolean {
            submitFailure?.let { failure ->
                if (enqueueBeforeFailure) tasks.addLast(task)
                throw failure
            }
            if (!admit) return false
            tasks.addLast(task)
            return true
        }
        fun runNext() {
            running = true
            try { tasks.removeFirst().run() } finally { running = false }
        }
        override fun shutdown() = Unit
    }

    private class ManualMain : HistoryCompletionDelivery {
        val tasks = ArrayDeque<Runnable>()
        var postAdmit = true
        var scheduleAdmit = true
        override fun post(action: Runnable): Boolean {
            if (!postAdmit) return false
            tasks.addFirst(action)
            return true
        }
        override fun schedule(action: Runnable): Boolean {
            if (!scheduleAdmit) return false
            tasks.addLast(action)
            return true
        }
        override fun cancel(action: Runnable) { tasks.removeAll { it === action } }
        fun runNext() = tasks.removeFirst().run()
    }

    private class MemoryFile(var bytes: ByteArray? = null) : HistoryFile {
        var writes = 0
        var deletes = 0
        var reads = 0
        var failWrite = false
        var failAfterWrite = false
        var checkWorker: () -> Unit = {}
        override fun openRead(): InputStream? {
            checkWorker()
            reads++
            return bytes?.let { ByteArrayInputStream(it) }
        }
        override fun replace(bytes: ByteArray) {
            checkWorker()
            writes++
            if (failWrite) throw IOException("synthetic failure")
            this.bytes = bytes.copyOf()
            if (failAfterWrite) throw IOException("synthetic uncertain commit")
        }
        override fun delete() {
            checkWorker()
            deletes++
            bytes = null
        }
    }

    private class Fixture(val file: MemoryFile = MemoryFile(), newId: (() -> UUID)? = null) {
        val worker = ManualWorker()
        val main = ManualMain()
        private var nextId = 1000L
        var factoryCalls = 0
        var factoryFailure: Throwable? = null
        val owner = HistoryPersistenceController(
            storeFactory = {
                assertTrue(worker.running)
                factoryCalls++
                factoryFailure?.let { throw it }
                HistoryStore(file)
            },
            dispatcher = worker,
            delivery = main,
            newId = newId ?: { UUID(9L, nextId++) },
        )
        init { file.checkWorker = { assertTrue(worker.running) } }
        fun step() {
            worker.runNext()
            main.runNext()
        }
        fun drain() {
            while (worker.tasks.isNotEmpty()) step()
            assertTrue(main.tasks.isEmpty())
        }
        fun start() { owner.start(); drain() }
        fun action(action: HistoryPersistenceAction) { owner.action(action, owner.ui) }
        fun enable() { start(); action(HistoryPersistenceAction.ENABLE); drain() }
        fun stored(): List<StoredHistoryRecord> =
            (HistoryCodec.decode(requireNotNull(file.bytes)) as HistoryDecodeResult.Loaded).records

        fun calculation(
            worker: ManualWorker = ManualWorker(),
            budgetProvider: () -> Budget = { Budget() },
        ) = CalculationSessionController(
            dispatcher = worker,
            mainPoster = MainThreadPoster { it.run() },
            budgetProvider = budgetProvider,
            persistencePermit = owner::admissionPermit,
            onPersistableHistory = owner::accept,
            extendedPersistencePermit = owner::extendedAdmissionPermit,
        )
        fun schema(): HistorySchema =
            (HistoryCodec.decode(requireNotNull(file.bytes)) as HistoryDecodeResult.Loaded).schema
    }

    private fun entry(id: Long, session: Long = 1L, revision: Long = id) = CalculationHistoryEntry(
        id = id,
        latestIdentity = RequestIdentity.create(session, 0, revision, revision),
        rawExpression = "$id+1",
        value = Rational.of(id + 1),
        displayText = (id + 1).toString(),
        representation = ExactRepresentation.FRACTION,
        verificationRequirement = VerificationRequirement.OPTIONAL,
        historicalVerification = VerificationDisposition.NOT_CHECKED,
        versions = ContractVersions.CURRENT,
    )

    private fun stored(id: UUID, value: Rational = Rational.of(3, 10)) = StoredHistoryRecord(
        id, "0.1+0.2", value, ExactRepresentation.DECIMAL,
        VerificationRequirement.REQUIRED, VerificationDisposition.VERIFIED_EXACT, ContractVersions.CURRENT,
    )

    @Test
    fun loadingAndOptInAreExplicitAsynchronousAndDoNotSaveEarlierCalculations() {
        val f = Fixture()
        f.owner.start()
        assertEquals(HistoryPersistenceWork.LOAD, f.owner.ui.work)
        assertEquals(0, f.factoryCalls)
        assertEquals(0, f.file.reads)
        assertNull(f.owner.admissionPermit())
        f.step()
        assertEquals(HistoryPersistenceMode.DISABLED, f.owner.ui.mode)
        assertNull(f.file.bytes)
        val calcWorker = ManualWorker()
        val calc = f.calculation(calcWorker)
        calc.onInsertText("2+3")
        calc.onCalculate()
        f.action(HistoryPersistenceAction.ENABLE)
        assertNull(f.owner.admissionPermit())
        assertNull(f.file.bytes)
        f.step()
        assertEquals(HistoryPersistenceMode.ENABLED, f.owner.ui.mode)
        calcWorker.runNext()
        assertEquals("5", calc.currentCopyPayload())
        assertTrue(f.stored().isEmpty())
        calc.onCalculate()
        calcWorker.runNext()
        assertEquals(HistoryPersistenceWork.SAVE, f.owner.ui.work)
        assertTrue(f.owner.ui.entries.isEmpty())
        f.step()
        assertEquals(Rational.of(5), f.stored().single().value)
        assertEquals("5", f.owner.ui.entries.single().value)
    }

    @Test
    fun clearInvalidatesOutstandingCalculationPermitAndAllowsOnlyNewDispatches() {
        val f = Fixture()
        f.enable()
        val worker = ManualWorker()
        val calc = f.calculation(worker)
        calc.onInsertText("2+2")
        calc.onCalculate()
        worker.runNext()
        f.drain()
        calc.onCalculate() // outstanding computation began before the clear
        f.action(HistoryPersistenceAction.CLEAR)
        assertNull(f.owner.admissionPermit())
        f.drain()
        worker.runNext()
        assertEquals("4", calc.currentCopyPayload())
        assertEquals(2, calc.currentState.historyEntries.size)
        assertTrue(f.stored().isEmpty())
        assertTrue(f.worker.tasks.isEmpty())
        calc.onCalculate()
        worker.runNext()
        f.drain()
        assertEquals(1, f.stored().size)
    }

    @Test
    fun disableAndReenableNeverAcceptOldEpochEvenAfterCompletion() {
        val f = Fixture()
        f.enable()
        val permit = requireNotNull(f.owner.admissionPermit())
        f.owner.accept(permit, entry(1), DurableHistoryWrite.CREATE)
        f.drain()
        val before = f.owner.ui
        f.action(HistoryPersistenceAction.DISABLE)
        f.drain()
        assertNull(f.file.bytes)
        assertEquals(1, f.file.deletes)
        f.action(HistoryPersistenceAction.ENABLE)
        f.drain()
        f.owner.accept(permit, entry(2), DurableHistoryWrite.CREATE)
        f.owner.action(HistoryPersistenceAction.DISABLE, before)
        assertTrue(f.worker.tasks.isEmpty())
        assertTrue(f.stored().isEmpty())
        f.owner.accept(requireNotNull(f.owner.admissionPermit()), entry(3), DurableHistoryWrite.CREATE)
        f.drain()
        assertEquals("3+1", f.stored().single().expression)
    }

    @Test
    fun pendingEventsCoalesceAndRefreshStableIdsAcrossIndependentSessions() {
        val f = Fixture()
        f.enable()
        val permit = requireNotNull(f.owner.admissionPermit())
        f.owner.accept(permit, entry(1), DurableHistoryWrite.CREATE)
        f.owner.accept(permit, entry(2), DurableHistoryWrite.CREATE)
        f.owner.accept(permit, entry(2, revision = 3), DurableHistoryWrite.UPDATE_EXISTING)
        f.owner.accept(permit, entry(1, session = 2), DurableHistoryWrite.CREATE)
        assertEquals(1, f.worker.tasks.size)
        f.step()
        assertEquals(1, f.worker.tasks.size)
        val firstId = f.stored().single().id
        f.step()
        assertEquals(3, f.stored().size)
        assertEquals(3, f.stored().map { it.id }.toSet().size)
        f.owner.accept(permit, entry(1, revision = 4), DurableHistoryWrite.UPDATE_EXISTING)
        f.drain()
        assertEquals(3, f.stored().size)
        assertEquals(firstId, f.stored().first().id)
    }

    @Test
    fun pendingAndCommittedRetentionAreBoundedAndNewestWins() {
        val f = Fixture()
        f.enable()
        val permit = requireNotNull(f.owner.admissionPermit())
        for (id in 1L..150L) f.owner.accept(permit, entry(id), DurableHistoryWrite.CREATE)
        assertEquals(1, f.worker.tasks.size)
        f.drain()
        assertEquals(100, f.stored().size)
        assertEquals((150L downTo 51L).map { "$it+1" }, f.stored().map { it.expression })
    }

    @Test
    fun busyAndStaleUiConfirmationCannotClearOrRecall() {
        val f = Fixture()
        f.enable()
        val permit = requireNotNull(f.owner.admissionPermit())
        f.owner.accept(permit, entry(1), DurableHistoryWrite.CREATE)
        f.drain()
        val old = f.owner.ui
        val id = old.entries.single().id
        assertNotNull(f.owner.recall(id, old))
        f.owner.accept(permit, entry(2), DurableHistoryWrite.CREATE)
        val busy = f.owner.ui
        f.owner.action(HistoryPersistenceAction.CLEAR, old)
        f.owner.action(HistoryPersistenceAction.DISABLE, busy)
        assertNull(f.owner.recall(id, old))
        assertNull(f.owner.recall(id, busy))
        assertEquals(1, f.worker.tasks.size)
        f.drain()
        assertEquals(2, f.stored().size)
        assertNull(f.owner.recall(id, old))
        assertNotNull(f.owner.recall(id, f.owner.ui))
    }

    @Test
    fun saveFailureDropsPendingWithoutAutomaticRetryAndReloadIsExplicit() {
        val f = Fixture()
        f.enable()
        val original = f.file.bytes!!.copyOf()
        val permit = requireNotNull(f.owner.admissionPermit())
        f.file.failWrite = true
        f.owner.accept(permit, entry(1), DurableHistoryWrite.CREATE)
        f.owner.accept(permit, entry(2), DurableHistoryWrite.CREATE)
        f.step()
        assertTrue(f.owner.ui.operationFailed)
        assertEquals(HistoryStoreFailure.WRITE, f.owner.ui.failure)
        assertNull(f.owner.admissionPermit())
        assertTrue(f.worker.tasks.isEmpty())
        assertArrayEquals(original, f.file.bytes)
        f.file.failWrite = false
        f.action(HistoryPersistenceAction.RELOAD)
        f.drain()
        assertTrue(f.stored().isEmpty())
        f.owner.accept(permit, entry(3), DurableHistoryWrite.CREATE)
        assertTrue(f.worker.tasks.isEmpty())
        f.owner.accept(requireNotNull(f.owner.admissionPermit()), entry(4), DurableHistoryWrite.CREATE)
        f.drain()
        assertEquals("4+1", f.stored().single().expression)
    }

    @Test
    fun identifierCollisionRetriesAreBoundedAndCannotReplaceLoadedRecords() {
        val existing = stored(UUID(9, 1))
        val generated = ArrayDeque(listOf(existing.id, UUID(0, 0), UUID(9, 2)))
        val f = Fixture(MemoryFile(HistoryCodec.encode(listOf(existing)))) { generated.removeFirst() }
        f.start()
        f.owner.accept(requireNotNull(f.owner.admissionPermit()), entry(1), DurableHistoryWrite.CREATE)
        f.drain()
        assertEquals(listOf(UUID(9, 2), existing.id), f.stored().map { it.id })
        var attempts = 0
        val original = HistoryCodec.encode(listOf(existing))
        val blocked = Fixture(MemoryFile(original.copyOf())) { attempts++; existing.id }
        blocked.start()
        blocked.owner.accept(requireNotNull(blocked.owner.admissionPermit()), entry(1), DurableHistoryWrite.CREATE)
        blocked.drain()
        assertEquals(16, attempts)
        assertTrue(blocked.owner.ui.operationFailed)
        assertArrayEquals(original, blocked.file.bytes)
        assertEquals(0, blocked.file.writes)
    }

    @Test
    fun detachedListenersAndDuplicateCompletionsCannotLoseOrReplayCommittedWork() {
        val f = Fixture()
        f.enable()
        var calls = 0
        val listener: (HistoryPersistenceUi) -> Unit = { calls++ }
        f.owner.addListener(listener)
        f.owner.accept(requireNotNull(f.owner.admissionPermit()), entry(1), DurableHistoryWrite.CREATE)
        f.owner.removeListener(listener)
        val detachedCalls = calls
        f.worker.runNext()
        val callback = f.main.tasks.removeFirst()
        callback.run()
        val committed = f.owner.ui
        callback.run()
        assertSame(committed, f.owner.ui)
        assertEquals(detachedCalls, calls)
        var restored: HistoryPersistenceUi? = null
        f.owner.addListener { restored = it }
        assertSame(committed, restored)
        assertEquals(1, f.stored().size)
    }

    @Test
    fun loadedFalseValueNeverRestoresCalculationAuthorityAndKeepsOriginalIntent() {
        val malicious = stored(UUID(3, 4), Rational.of(7, 10))
        val f = Fixture(MemoryFile(HistoryCodec.encode(listOf(malicious))))
        f.start()
        val item = f.owner.ui.entries.single()
        assertEquals("7/10", item.value) // labelled historical preview, not current proof
        val worker = ManualWorker()
        val calc = f.calculation(worker)
        calc.onOpenOverlay(ContextualView.HISTORY)
        assertTrue(calc.onRecallStoredHistory(requireNotNull(f.owner.recall(item.id, f.owner.ui))))
        assertEquals("0.1+0.2", calc.currentState.draft.text)
        assertEquals(CalculationOutcome.Editing, calc.currentState.outcome)
        assertNull(calc.currentCopyPayload())
        calc.onCalculate()
        worker.runNext()
        val result = (calc.currentState.outcome as CalculationOutcome.Exact).result
        assertEquals("0.3", result.display.canonicalText)
        assertEquals(VerificationRequirement.REQUIRED, result.verificationRequirement)
        f.drain()
        assertEquals(listOf(Rational.of(3, 10), Rational.of(7, 10)), f.stored().map { it.value })
    }

    @Test
    fun dispatchRejectionAndCorruptReloadRemainExplicitlyRecoverable() {
        val f = Fixture()
        f.worker.admit = false
        f.owner.start()
        assertTrue(f.owner.ui.operationFailed)
        assertEquals(0, f.factoryCalls)
        f.worker.admit = true
        f.action(HistoryPersistenceAction.RELOAD)
        f.drain()
        assertEquals(HistoryPersistenceMode.DISABLED, f.owner.ui.mode)
        f.file.bytes = byteArrayOf(1, 2, 3)
        f.action(HistoryPersistenceAction.ENABLE)
        f.drain()
        assertEquals(HistoryStoreFailure.CHANGED_OUTSIDE_OWNER, f.owner.ui.failure)
        assertArrayEquals(byteArrayOf(1, 2, 3), f.file.bytes)
        f.action(HistoryPersistenceAction.RELOAD)
        f.drain()
        assertEquals(HistoryPersistenceMode.BLOCKED, f.owner.ui.mode)
        assertFalse(f.owner.ui.canEnable)
        assertTrue(f.owner.ui.canDisable)
        f.action(HistoryPersistenceAction.DISABLE)
        f.drain()
        assertEquals(HistoryPersistenceMode.DISABLED, f.owner.ui.mode)
        assertNull(f.file.bytes)
    }

    @Test
    fun cancellationAndSessionClearDoNotAdmitStaleWorkerResultsToDisk() {
        val f = Fixture()
        f.enable()
        val worker = ManualWorker()
        val calc = f.calculation(worker)
        calc.onInsertText("1+2")
        calc.onCalculate()
        calc.onCancel()
        worker.runNext()
        assertTrue(f.worker.tasks.isEmpty())
        calc.onCalculate()
        calc.onOpenOverlay(ContextualView.HISTORY)
        calc.onClearHistory()
        worker.runNext()
        assertTrue(f.worker.tasks.isEmpty())
        assertTrue(f.stored().isEmpty())
        assertEquals("3", calc.currentCopyPayload())
        calc.onCloseOverlay()
        calc.onCalculate()
        calc.onHostStoppedOrReplaced()
        worker.runNext()
        assertTrue(f.worker.tasks.isEmpty())
        assertTrue(f.stored().isEmpty())
    }

    @Test
    fun checkedWorkerFailureSettlesAndAllowsExplicitReload() {
        val f = Fixture()
        f.factoryFailure = java.security.NoSuchAlgorithmException("synthetic")
        f.owner.start()
        f.step()
        assertTrue(f.owner.ui.operationFailed)
        assertNull(f.owner.ui.work)
        assertNull(f.owner.admissionPermit())
        assertTrue(f.owner.ui.canReload)
        f.factoryFailure = null
        f.action(HistoryPersistenceAction.RELOAD)
        f.drain()
        assertEquals(HistoryPersistenceMode.DISABLED, f.owner.ui.mode)
        assertFalse(f.owner.ui.operationFailed)
    }

    @Test
    fun nonfatalErrorDuringSaveRevokesAdmissionAndDropsPendingWork() {
        val f = Fixture(newId = { throw AssertionError("synthetic") })
        f.enable()
        val permit = requireNotNull(f.owner.admissionPermit())
        f.owner.accept(permit, entry(1), DurableHistoryWrite.CREATE)
        f.owner.accept(permit, entry(2), DurableHistoryWrite.CREATE)
        f.step()
        assertTrue(f.owner.ui.operationFailed)
        assertNull(f.owner.ui.work)
        assertNull(f.owner.admissionPermit())
        assertTrue(f.owner.ui.canReload)
        assertTrue(f.worker.tasks.isEmpty())
        assertTrue(f.stored().isEmpty())
        f.action(HistoryPersistenceAction.RELOAD)
        f.drain()
        assertFalse(f.owner.ui.operationFailed)
        f.owner.accept(permit, entry(3), DurableHistoryWrite.CREATE)
        assertTrue(f.worker.tasks.isEmpty())
    }

    @Test
    fun submitExceptionSettlesAndLateQueuedTaskCannotTouchStore() {
        val f = Fixture()
        f.worker.submitFailure = IllegalStateException("synthetic")
        f.worker.enqueueBeforeFailure = true
        f.owner.start()
        assertTrue(f.owner.ui.operationFailed)
        assertNull(f.owner.ui.work)
        assertTrue(f.owner.ui.canReload)
        f.worker.runNext()
        assertEquals(0, f.factoryCalls)
        assertTrue(f.main.tasks.isEmpty())
        f.worker.submitFailure = null
        f.action(HistoryPersistenceAction.RELOAD)
        f.drain()
        assertEquals(HistoryPersistenceMode.DISABLED, f.owner.ui.mode)
    }

    @Test
    fun rejectedWorkerPostStillSettlesThroughPrearmedObserver() {
        val f = Fixture()
        f.main.postAdmit = false
        f.owner.start()
        // Observer can run before IO; it remains bounded to one delayed callback.
        f.main.runNext()
        assertEquals(1, f.main.tasks.size)
        f.step()
        assertNull(f.owner.ui.work)
        assertFalse(f.owner.ui.operationFailed)
        assertEquals(HistoryPersistenceMode.DISABLED, f.owner.ui.mode)
        assertTrue(f.main.tasks.isEmpty())
    }

    @Test
    fun rejectedInitialObserverPreventsAnyDiskWork() {
        val f = Fixture()
        f.main.scheduleAdmit = false
        f.owner.start()
        assertTrue(f.owner.ui.operationFailed)
        assertTrue(f.owner.ui.canReload)
        assertNull(f.owner.ui.work)
        assertTrue(f.worker.tasks.isEmpty())
        assertEquals(0, f.factoryCalls)
        f.main.scheduleAdmit = true
        f.action(HistoryPersistenceAction.RELOAD)
        f.drain()
        assertEquals(HistoryPersistenceMode.DISABLED, f.owner.ui.mode)
    }

    @Test
    fun losingBothDeliveryRoutesNeverReleasesRunningStoreAndLaterEntrySettlesFailure() {
        val f = Fixture()
        f.enable()
        val permit = requireNotNull(f.owner.admissionPermit())
        f.owner.accept(permit, entry(1), DurableHistoryWrite.CREATE)
        f.main.scheduleAdmit = false
        f.main.postAdmit = false
        f.main.runNext()
        assertTrue(f.owner.ui.operationFailed)
        assertEquals(HistoryPersistenceWork.SAVE, f.owner.ui.work)
        assertNull(f.owner.admissionPermit())
        f.action(HistoryPersistenceAction.RELOAD)
        assertEquals(1, f.worker.tasks.size)
        f.worker.runNext()
        assertTrue(f.main.tasks.isEmpty())
        assertNull(f.owner.admissionPermit()) // main-thread reentry settles, never trusts uncertain state
        assertNull(f.owner.ui.work)
        assertTrue(f.owner.ui.canReload)
        f.main.scheduleAdmit = true
        f.main.postAdmit = true
        f.action(HistoryPersistenceAction.RELOAD)
        f.drain()
        assertFalse(f.owner.ui.operationFailed)
        assertEquals("1+1", f.stored().single().expression)
    }

    @Test
    fun refreshAtRetentionBoundaryKeepsOriginalUuidAcrossEntirePendingBatch() {
        val f = Fixture()
        f.enable()
        val permit = requireNotNull(f.owner.admissionPermit())
        for (id in 1L..100L) f.owner.accept(permit, entry(id), DurableHistoryWrite.CREATE)
        f.drain()
        val originalId = f.stored().last().id
        assertEquals("1+1", f.stored().last().expression)
        f.owner.accept(permit, entry(100, revision = 101), DurableHistoryWrite.UPDATE_EXISTING)
        f.owner.accept(permit, entry(101), DurableHistoryWrite.CREATE)
        f.owner.accept(permit, entry(1, revision = 102), DurableHistoryWrite.UPDATE_EXISTING)
        f.drain()
        val records = f.stored()
        assertEquals(100, records.size)
        assertEquals("1+1", records.first().expression)
        assertEquals(originalId, records.first().id)
        assertEquals("101+1", records[1].expression)
        assertFalse(records.any { it.expression == "2+1" })
        assertEquals(100, records.map { it.id }.toSet().size)
    }

    // Named values, localized digits and the upgrade

    private fun CalculationSessionController.evaluate(worker: ManualWorker, expression: String) {
        onClear()
        onInsertText(expression)
        onCalculate()
        worker.runNext()
    }

    private fun olderHistory() = Fixture(MemoryFile(HistoryCodec.encode(listOf(stored(UUID(3, 4))))))

    /** Rejects saving the answer without its premises, or the whole bank instead of the named values. */
    @Test
    fun aNewOptInSavesNamedAndLocalizedCalculationsWithExactlyTheirValues() {
        val f = Fixture()
        f.enable()
        assertEquals(HistorySchema.EXACT_VALUES, f.schema())
        assertTrue(f.owner.ui.savesExactValues)
        assertFalse(f.owner.ui.canUpgrade)
        val worker = ManualWorker()
        val calc = f.calculation(worker)
        calc.evaluate(worker, "1/3")
        calc.onMemoryStore(requireNotNull(calc.currentState.visibleResultContext))
        calc.evaluate(worker, "Ans\u00D7\u0663")
        f.drain()
        val (named, literal) = f.stored()
        assertEquals("1/3", literal.expression)
        assertTrue(literal.premises.isEmpty())
        assertEquals("Ans\u00D7\u0663", named.expression)
        assertEquals(Rational.ONE, named.value)
        assertEquals(ContractVersions.BOUND_LOCALIZED, named.versions)
        assertEquals(
            listOf(StoredPremise(
                BindingSlot.ANS, Rational.of(1, 3), BindingOriginKind.ACCEPTED_RESULT,
                VerificationDisposition.VERIFIED_EXACT, ContractVersions.CURRENT,
            )),
            named.premises,
        )
        assertEquals(listOf(SavedPremisePreview(BindingSlot.ANS, "1/3")), f.owner.ui.entries.first().premises)
    }

    /** Rejects rewriting an enabled older history without being asked, or dropping its records. */
    @Test
    fun anOlderHistoryKeepsItsFormatAndLeavesNamedCalculationsInTheSession() {
        val f = olderHistory()
        val original = f.file.bytes!!.copyOf()
        f.start()
        assertArrayEquals(original, f.file.bytes)
        assertEquals(0, f.file.writes)
        assertTrue(f.owner.ui.canUpgrade)
        assertFalse(f.owner.ui.savesExactValues)
        assertNull(f.owner.extendedAdmissionPermit())
        val permit = requireNotNull(f.owner.admissionPermit())
        val worker = ManualWorker()
        val calc = f.calculation(worker)
        calc.evaluate(worker, "2+3")
        f.drain()
        assertEquals(HistorySchema.LITERAL, f.schema())
        assertEquals(listOf("2+3", "0.1+0.2"), f.stored().map { it.expression })
        for (expression in listOf("Ans+1", "\u0662+1", "Ans+\u0661")) {
            calc.evaluate(worker, expression)
            assertTrue(f.worker.tasks.isEmpty())
            // The owner refuses such an entry even when a caller holds the older permit.
            f.owner.accept(permit, calc.currentState.historyEntries.first(), DurableHistoryWrite.CREATE)
            assertTrue(f.worker.tasks.isEmpty())
        }
        assertEquals(4, calc.currentState.historyEntries.size)
        assertEquals(2, f.stored().size)
    }

    /** Rejects an upgrade that renumbers records, so that a later refresh would add a duplicate. */
    @Test
    fun aConfirmedUpgradeKeepsIdentitiesAndThenAdmitsNamedCalculations() {
        val f = olderHistory()
        f.start()
        val worker = ManualWorker()
        val calc = f.calculation(worker)
        calc.evaluate(worker, "1/4")
        f.drain()
        val before = f.stored()
        f.action(HistoryPersistenceAction.UPGRADE)
        assertEquals(HistoryPersistenceWork.UPGRADE, f.owner.ui.work)
        assertNull(f.owner.admissionPermit())
        f.drain()
        assertEquals(HistorySchema.EXACT_VALUES, f.schema())
        assertEquals(before, f.stored())
        assertEquals(before.map { it.id }, f.owner.ui.entries.map { it.id })
        assertFalse(f.owner.ui.canUpgrade)
        calc.onRequestRepresentation(ExactRepresentation.DECIMAL)
        worker.runNext()
        f.drain()
        assertEquals(before.map { it.id }, f.stored().map { it.id })
        assertEquals(ExactRepresentation.DECIMAL, f.stored().first().representation)
        calc.evaluate(worker, "Ans+1")
        f.drain()
        assertEquals(listOf(Rational.of(5, 4), Rational.of(1, 4), Rational.of(3, 10)), f.stored().map { it.value })
        assertEquals(Rational.of(1, 4), f.stored().first().premises.single().value)
    }

    /** Rejects a permit that survives the upgrade and stores what its owner was told would not be stored. */
    @Test
    fun calculationsStartedBeforeAnUpgradeStayInTheSession() {
        for (expression in listOf("2+3", "Mem+1")) {
            val f = olderHistory()
            f.start()
            val worker = ManualWorker()
            val calc = f.calculation(worker)
            calc.evaluate(worker, "7")
            f.drain()
            calc.onMemoryStore(requireNotNull(calc.currentState.visibleResultContext))
            calc.onClear()
            calc.onInsertText(expression)
            calc.onCalculate()
            f.action(HistoryPersistenceAction.UPGRADE)
            f.drain()
            val upgraded = f.file.bytes!!.copyOf()
            worker.runNext()
            assertTrue(f.worker.tasks.isEmpty())
            assertArrayEquals(upgraded, f.file.bytes)
            assertEquals(expression, calc.currentState.historyEntries.first().rawExpression)
        }
    }

    /** Rejects hiding a failed upgrade, retrying it alone, or losing the older records. */
    @Test
    fun aFailedUpgradeIsVisibleAndTheOlderHistoryCanBeReloaded() {
        val f = olderHistory()
        val original = f.file.bytes!!.copyOf()
        f.start()
        f.file.failWrite = true
        f.action(HistoryPersistenceAction.UPGRADE)
        f.drain()
        assertTrue(f.owner.ui.operationFailed)
        assertEquals(HistoryStoreFailure.WRITE, f.owner.ui.failure)
        assertTrue(f.owner.ui.entries.isEmpty())
        assertFalse(f.owner.ui.savesExactValues)
        assertNull(f.owner.admissionPermit())
        assertNull(f.owner.extendedAdmissionPermit())
        assertEquals(1, f.file.writes)
        assertArrayEquals(original, f.file.bytes)
        f.file.failWrite = false
        f.action(HistoryPersistenceAction.RELOAD)
        f.drain()
        assertEquals(1, f.owner.ui.entries.size)
        assertTrue(f.owner.ui.canUpgrade)
        f.action(HistoryPersistenceAction.UPGRADE)
        f.drain()
        assertEquals(HistorySchema.EXACT_VALUES, f.schema())
    }

    /** Rejects calling an upgrade done, or undone, when its commit is uncertain. */
    @Test
    fun anUncertainUpgradeIsReportedAsFailedUntilAReloadShowsTheFile() {
        val f = olderHistory()
        f.start()
        f.file.failAfterWrite = true
        f.action(HistoryPersistenceAction.UPGRADE)
        f.drain()
        assertTrue(f.owner.ui.operationFailed)
        assertFalse(f.owner.ui.savesExactValues)
        f.file.failAfterWrite = false
        f.action(HistoryPersistenceAction.RELOAD)
        f.drain()
        assertTrue(f.owner.ui.savesExactValues)
        assertEquals(UUID(3, 4), f.owner.ui.entries.single().id)
    }

    /** Rejects a confirmation that was given for a different state of the file. */
    @Test
    fun anUpgradeNeedsTheIdleOlderHistoryThatWasShown() {
        val f = olderHistory()
        f.start()
        val shown = f.owner.ui
        f.owner.accept(requireNotNull(f.owner.admissionPermit()), entry(1), DurableHistoryWrite.CREATE)
        val busy = f.owner.ui
        f.owner.action(HistoryPersistenceAction.UPGRADE, shown)
        f.owner.action(HistoryPersistenceAction.UPGRADE, busy)
        assertEquals(1, f.worker.tasks.size)
        f.drain()
        f.owner.action(HistoryPersistenceAction.UPGRADE, shown)
        assertTrue(f.worker.tasks.isEmpty())
        assertEquals(HistorySchema.LITERAL, f.schema())

        val off = Fixture()
        off.start()
        off.action(HistoryPersistenceAction.UPGRADE)
        assertTrue(off.worker.tasks.isEmpty())
        off.action(HistoryPersistenceAction.ENABLE)
        off.drain()
        off.action(HistoryPersistenceAction.UPGRADE)
        assertTrue(off.worker.tasks.isEmpty())
        assertEquals(1, off.file.writes)
    }

    /** Rejects a saved value that becomes live after a restart, or gains authority when saved again. */
    @Test
    fun aSavedNamedCalculationReplaysAfterARestartWithoutBecomingLive() {
        val first = Fixture()
        first.enable()
        val firstWorker = ManualWorker()
        val firstCalc = first.calculation(firstWorker)
        firstCalc.evaluate(firstWorker, "1/3")
        firstCalc.evaluate(firstWorker, "Ans*6")
        first.drain()

        val restarted = Fixture(MemoryFile(first.file.bytes!!.copyOf())) { UUID(12, 1) }
        restarted.start()
        val worker = ManualWorker()
        val calc = restarted.calculation(worker)
        assertTrue(calc.currentState.liveValues.isEmpty())
        val saved = restarted.owner.ui.entries.first()
        calc.onOpenOverlay(ContextualView.HISTORY)
        assertTrue(calc.onRecallStoredHistory(requireNotNull(restarted.owner.recall(saved.id, restarted.owner.ui))))
        assertNull(calc.currentCopyPayload())
        calc.onCalculate()
        worker.runNext()
        assertEquals("2", calc.currentCopyPayload())
        assertTrue(calc.currentState.liveValues.isEmpty())
        assertFalse(calc.currentState.ansAvailable)
        restarted.drain()
        val again = restarted.stored().first()
        assertEquals(UUID(12, 1), again.id)
        assertEquals(
            StoredPremise(
                BindingSlot.ANS, Rational.of(1, 3), BindingOriginKind.HISTORICAL_UNTRUSTED,
                VerificationDisposition.NOT_CHECKED, ContractVersions.BOUND,
            ),
            again.premises.single(),
        )
        assertEquals(3, restarted.stored().size)
    }

    /** Rejects a named completion that repopulates history after the user cleared or deleted it. */
    @Test
    fun clearingOrDisablingDuringANamedCalculationSavesNothing() {
        for (control in listOf(HistoryPersistenceAction.CLEAR, HistoryPersistenceAction.DISABLE)) {
            val f = Fixture()
            f.enable()
            val worker = ManualWorker()
            val calc = f.calculation(worker)
            calc.evaluate(worker, "3")
            f.drain()
            calc.onClear()
            calc.onInsertText("Ans+1")
            calc.onCalculate()
            f.action(control)
            assertNull(f.owner.extendedAdmissionPermit())
            f.drain()
            worker.runNext()
            assertEquals("4", calc.currentCopyPayload())
            assertTrue(f.worker.tasks.isEmpty())
            if (control == HistoryPersistenceAction.CLEAR) assertTrue(f.stored().isEmpty())
            else assertNull(f.file.bytes)
        }
    }

    /** Rejects a decimal refresh that inserts the cleared named-value record with another UUID. */
    @Test
    fun clearedSavedRecordCannotBeRecreatedByARepresentationRefresh() {
        val f = Fixture().also { it.enable() }
        val worker = ManualWorker()
        val calc = f.calculation(worker)
        calc.evaluate(worker, "3")
        calc.evaluate(worker, "Ans/2")
        f.drain()
        val original = f.stored().first()
        assertEquals(Rational.of(3), original.premises.single().value)
        val oldPermit = requireNotNull(f.owner.extendedAdmissionPermit())

        f.action(HistoryPersistenceAction.CLEAR)
        f.drain()
        assertTrue(oldPermit !== f.owner.extendedAdmissionPermit())
        calc.onRequestRepresentation(ExactRepresentation.DECIMAL)
        worker.runNext()
        assertEquals("1.5", calc.currentCopyPayload())
        assertTrue(f.worker.tasks.isEmpty())
        assertTrue(f.stored().isEmpty())
        assertEquals(2, calc.currentState.historyEntries.size)

        calc.onCalculate()
        worker.runNext()
        f.drain()
        val fresh = f.stored().single()
        assertTrue(original.id != fresh.id)
        assertEquals(Rational.of(3, 4), fresh.value)
        assertEquals(Rational.of(3, 2), fresh.premises.single().value)
    }

    /** Rejects persisting a cleared observation when its first independent check later succeeds. */
    @Test
    fun checkRefreshAfterSavedClearKeepsTheResultInSessionOnly() {
        val f = Fixture().also { it.enable() }
        val worker = ManualWorker()
        var budget = Budget(maxVerificationOperations = 0)
        val calc = f.calculation(worker) { budget }
        calc.evaluate(worker, "1/4")
        f.drain()
        assertEquals(VerificationDisposition.NOT_CHECKED, f.stored().single().historicalVerification)
        f.action(HistoryPersistenceAction.CLEAR)
        f.drain()

        budget = Budget()
        calc.onRequireCheck()
        worker.runNext()
        val result = (calc.currentState.outcome as CalculationOutcome.Exact).result
        assertTrue(result.display.checkSummary.isChecked)
        assertTrue(f.worker.tasks.isEmpty())
        assertTrue(f.stored().isEmpty())
    }

    /** Rejects obtaining creation authority on the first successful attempt after Clear. */
    @Test
    fun retryAfterSavedClearCannotUseTheNewEpoch() {
        val f = Fixture().also { it.enable() }
        val worker = ManualWorker()
        val calc = f.calculation(worker)
        calc.evaluate(worker, "3")
        f.drain()
        cancelAttempt(calc, worker, "Ans/2")
        f.action(HistoryPersistenceAction.CLEAR)
        f.drain()
        calc.onRetry()
        worker.runNext()
        assertEquals("3/2", calc.currentCopyPayload())
        assertTrue(f.worker.tasks.isEmpty())
        assertTrue(f.stored().isEmpty())
    }

    /** Rejects upgrading a denied schema-1 bound permit while retrying the same intent. */
    @Test
    fun upgradeCannotGrantCreationToAnOriginallyIneligibleBoundIntent() {
        val f = olderHistory().also { it.start() }
        val worker = ManualWorker()
        val calc = f.calculation(worker)
        calc.evaluate(worker, "3")
        f.drain()
        val before = f.stored()
        assertNull(f.owner.extendedAdmissionPermit())
        cancelAttempt(calc, worker, "Ans/2")
        f.action(HistoryPersistenceAction.UPGRADE)
        f.drain()
        assertNotNull(f.owner.extendedAdmissionPermit())

        calc.onRetry()
        worker.runNext()
        assertEquals("3/2", calc.currentCopyPayload())
        calc.onRequestRepresentation(ExactRepresentation.DECIMAL)
        worker.runNext()
        assertEquals("1.5", calc.currentCopyPayload())
        assertTrue(f.worker.tasks.isEmpty())
        assertEquals(before, f.stored())
    }

    /** Rejects fresh creation permits on fraction or optional-check recovery of the original replay. */
    @Test
    fun firstAcceptanceThroughRecoveryAfterClearCannotSaveTheOldIntent() {
        for (fractionRecovery in listOf(true, false)) {
            val record = if (fractionRecovery) {
                stored(UUID(3, 4)).copy(
                    expression = "Ans/3",
                    versions = ContractVersions.BOUND,
                    premises = listOf(StoredPremise(
                        BindingSlot.ANS, Rational.of(2), BindingOriginKind.ACCEPTED_RESULT,
                        VerificationDisposition.VERIFIED_EXACT, ContractVersions.CURRENT,
                    )),
                )
            } else {
                stored(UUID(3, 4))
            }
            val encoded = HistoryCodec.encode(listOf(record), HistorySchema.EXACT_VALUES)
            val f = Fixture(MemoryFile(encoded)).also { it.start() }
            val worker = ManualWorker()
            val calc = f.calculation(worker) {
                if (fractionRecovery) Budget() else Budget(maxVerificationOperations = 0)
            }
            calc.onOpenOverlay(ContextualView.HISTORY)
            assertTrue(calc.onRecallStoredHistory(requireNotNull(f.owner.recall(record.id, f.owner.ui))))
            calc.onCalculate()
            worker.runNext()
            assertTrue(calc.currentState.outcome is CalculationOutcome.Failure)
            f.action(HistoryPersistenceAction.CLEAR)
            f.drain()

            if (fractionRecovery) {
                calc.onRequestRepresentation(ExactRepresentation.FRACTION)
            } else {
                calc.onCalculateWithOptionalCheck()
            }
            worker.runNext()
            assertEquals(if (fractionRecovery) "2/3" else "0.3", calc.currentCopyPayload())
            assertFalse(calc.currentState.ansAvailable)
            assertTrue(f.worker.tasks.isEmpty())
            assertTrue(f.stored().isEmpty())
        }
    }

    private fun cancelAttempt(calc: CalculationSessionController, worker: ManualWorker, expression: String) {
        calc.onClear()
        calc.onInsertText(expression)
        calc.onCalculate()
        calc.onCancel()
        worker.runNext()
        assertTrue(calc.currentState.outcome is CalculationOutcome.Cancelled)
    }

    /** Rejects restoring an old calculation to the new file after disable and explicit re-enable. */
    @Test
    fun refreshAfterDisableAndReenableCannotRecreateTheOldObservation() {
        val f = Fixture().also { it.enable() }
        val worker = ManualWorker()
        val calc = f.calculation(worker)
        calc.evaluate(worker, "1/4")
        f.drain()
        f.action(HistoryPersistenceAction.DISABLE)
        f.drain()
        assertNull(f.file.bytes)
        f.action(HistoryPersistenceAction.ENABLE)
        f.drain()

        calc.onRequestRepresentation(ExactRepresentation.DECIMAL)
        worker.runNext()
        assertEquals("0.25", calc.currentCopyPayload())
        assertTrue(f.worker.tasks.isEmpty())
        assertTrue(f.stored().isEmpty())
    }

    /** Rejects allocating a UUID when the record disappears before an already queued update. */
    @Test
    fun refreshQueuedBehindEvictionCannotAllocateAReplacementUuid() {
        val f = Fixture().also { it.enable() }
        val worker = ManualWorker()
        val calc = f.calculation(worker)
        calc.evaluate(worker, "1/4")
        f.drain()
        val original = f.stored().single().id
        val permit = requireNotNull(f.owner.admissionPermit())
        for (id in 1L..99L) {
            f.owner.accept(permit, entry(id, session = -1), DurableHistoryWrite.CREATE)
        }
        f.drain()
        assertEquals(original, f.stored().last().id)

        val writes = f.file.writes
        f.owner.accept(permit, entry(100, session = -1), DurableHistoryWrite.CREATE)
        calc.onRequestRepresentation(ExactRepresentation.DECIMAL)
        worker.runNext()
        f.drain()
        assertEquals("0.25", calc.currentCopyPayload())
        assertEquals(writes + 1, f.file.writes)
        assertFalse(f.stored().any { it.id == original || it.expression == "1/4" })
        assertEquals(100, f.stored().size)
    }

    /** Rejects dropping a refresh submitted while the original UUID is still being committed. */
    @Test
    fun refreshWhileCreationIsInFlightUpdatesTheSameUuid() {
        val f = Fixture().also { it.enable() }
        val worker = ManualWorker()
        val calc = f.calculation(worker)
        calc.evaluate(worker, "1/4")
        assertEquals(HistoryPersistenceWork.SAVE, f.owner.ui.work)
        calc.onRequestRepresentation(ExactRepresentation.DECIMAL)
        worker.runNext()
        f.step()
        val original = f.stored().single().id
        f.drain()
        assertEquals(original, f.stored().single().id)
        assertEquals(ExactRepresentation.DECIMAL, f.stored().single().representation)
    }

    /** Rejects dispatching a save when synchronous result publication retires ordinary authority. */
    @Test
    fun reentrantHostRetirementOrStorePreventsDurableHandoff() {
        for (retireHost in listOf(true, false)) {
            val f = Fixture().also { it.enable() }
            val worker = ManualWorker()
            val calc = f.calculation(worker)
            var armed = true
            calc.addListener { state ->
                if (armed && state.outcome is CalculationOutcome.Exact) {
                    armed = false
                    if (retireHost) {
                        calc.onHostStoppedOrReplaced()
                        // The retired result is still visible and deliberately reusable under D11.
                        assertNotNull(calc.currentState.visibleResultContext)
                    } else {
                        calc.onVariableStore(BindingSlot.A, requireNotNull(state.visibleResultContext))
                    }
                }
            }
            calc.evaluate(worker, "1/4")
            assertFalse(armed)
            assertEquals("1/4", calc.currentCopyPayload())
            if (retireHost) {
                assertEquals(1L, calc.currentState.hostEpoch)
            } else {
                assertEquals(Rational.of(1, 4), calc.currentState.liveValue(BindingSlot.A)?.binding?.value)
            }
            assertTrue(f.worker.tasks.isEmpty())
            assertTrue(f.stored().isEmpty())

            calc.onCalculate()
            worker.runNext()
            f.drain()
            assertEquals(Rational.of(1, 4), f.stored().single().value)
        }
    }

    /** Rejects handoff by the outer acceptance after a reentrant attempt becomes the current owner. */
    @Test
    fun reentrantRepresentationAttemptSupersedesTheOuterAcceptance() {
        val f = Fixture().also { it.enable() }
        val worker = ManualWorker()
        val calc = f.calculation(worker)
        var armed = true
        calc.addListener { state ->
            if (armed && state.outcome is CalculationOutcome.Exact) {
                armed = false
                calc.onRequestRepresentation(ExactRepresentation.DECIMAL)
            }
        }
        calc.evaluate(worker, "1/4")
        assertFalse(armed)
        assertTrue(calc.currentState.isRunning)
        assertTrue(f.worker.tasks.isEmpty())
        worker.runNext()
        assertEquals("0.25", calc.currentCopyPayload())
        assertTrue(f.worker.tasks.isEmpty())
        assertTrue(f.stored().isEmpty())
    }

    /** Rejects submission after a listener clears the session record or disposes the session. */
    @Test
    fun reentrantSessionClearOrDisposalPreventsDurableHandoff() {
        for (dispose in listOf(true, false)) {
            val f = Fixture().also { it.enable() }
            val worker = ManualWorker()
            val calc = f.calculation(worker)
            var armed = true
            calc.addListener { state ->
                if (armed && state.outcome is CalculationOutcome.Exact) {
                    armed = false
                    if (dispose) {
                        calc.dispose()
                    } else {
                        calc.onOpenOverlay(ContextualView.HISTORY)
                        calc.onClearHistory()
                    }
                }
            }
            calc.evaluate(worker, "1/4")
            assertFalse(armed)
            assertEquals(if (dispose) null else "1/4", calc.currentCopyPayload())
            assertTrue(calc.currentState.historyEntries.isEmpty())
            assertTrue(f.worker.tasks.isEmpty())
            assertTrue(f.stored().isEmpty())
        }
    }

    /** Rejects duplicate or foreign math completions that enqueue further durable writes during publication. */
    @Test
    fun reentrantForeignAndDuplicateCompletionsCannotSubmitHistory() {
        val f = Fixture().also { it.enable() }
        val worker = ManualWorker()
        val retired = f.calculation(worker)
        retired.onInsertText("2/3")
        retired.onCalculate()
        val foreign = worker.tasks.removeFirst()
        retired.onHostStoppedOrReplaced()

        val current = f.calculation(worker)
        current.onInsertText("1/4")
        current.onCalculate()
        val owned = worker.tasks.removeFirst()
        var armed = true
        current.addListener { state ->
            if (armed && state.outcome is CalculationOutcome.Exact) {
                armed = false
                foreign.run()
                owned.run()
            }
        }
        val writes = f.file.writes
        owned.run()
        f.drain()
        assertFalse(armed)
        assertEquals(1, current.currentState.historyEntries.size)
        assertTrue(retired.currentState.historyEntries.isEmpty())
        assertEquals("1/4", f.stored().single().expression)
        assertEquals(writes + 1, f.file.writes)
    }

    /** Rejects reporting schema-2 save eligibility while the owner has closed its admissions. */
    @Test
    fun saveDisclosureTracksTheRealAdmissionGateAcrossControlsAndOrdinaryWrites() {
        val f = Fixture()
        fun verifyGates(literal: Boolean, extended: Boolean) {
            assertEquals(literal, f.owner.admissionPermit() != null)
            assertEquals(extended, f.owner.extendedAdmissionPermit() != null)
            assertEquals(literal, f.owner.ui.admitsCalculations)
            assertEquals(extended, f.owner.ui.savesExactValues)
        }
        f.owner.start()
        verifyGates(literal = false, extended = false)
        f.drain()
        f.action(HistoryPersistenceAction.ENABLE)
        verifyGates(literal = false, extended = false)
        f.drain()
        verifyGates(literal = true, extended = true)
        f.owner.accept(requireNotNull(f.owner.admissionPermit()), entry(1), DurableHistoryWrite.CREATE)
        assertEquals(HistoryPersistenceWork.SAVE, f.owner.ui.work)
        verifyGates(literal = true, extended = true)
        f.drain()
        f.action(HistoryPersistenceAction.CLEAR)
        verifyGates(literal = false, extended = false)
        f.drain()
        verifyGates(literal = true, extended = true)
        f.action(HistoryPersistenceAction.DISABLE)
        verifyGates(literal = false, extended = false)
        f.drain()
        verifyGates(literal = false, extended = false)

        val older = olderHistory().also { it.start() }
        assertNotNull(older.owner.admissionPermit())
        assertNull(older.owner.extendedAdmissionPermit())
        older.action(HistoryPersistenceAction.UPGRADE)
        assertFalse(older.owner.ui.admitsCalculations)
        assertFalse(older.owner.ui.savesExactValues)
        older.drain()
        assertTrue(older.owner.ui.savesExactValues)
    }
}
