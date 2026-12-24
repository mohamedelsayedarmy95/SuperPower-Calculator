package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.ContractVersions
import com.superpowercalculator.math.contracts.ExactBinding
import java.util.Collections
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

internal enum class HistoryPersistenceMode { UNLOADED, DISABLED, ENABLED, BLOCKED }
internal enum class HistoryPersistenceWork { LOAD, ENABLE, SAVE, CLEAR, DISABLE, UPGRADE }
internal enum class HistoryPersistenceAction { RELOAD, ENABLE, CLEAR, DISABLE, UPGRADE }

/** Shortened text for the list only, never an operand. */
internal data class SavedPremisePreview(val slot: BindingSlot, val value: String)
internal data class SavedHistoryPreview(
    val id: UUID,
    val expression: String,
    val value: String,
    val premises: List<SavedPremisePreview> = emptyList(),
)

/** Reference identity binds a click/confirmation to exactly the state displayed. */
internal class HistoryPersistenceUi(
    val mode: HistoryPersistenceMode = HistoryPersistenceMode.UNLOADED,
    val work: HistoryPersistenceWork? = null,
    val failure: HistoryStoreFailure? = null,
    val operationFailed: Boolean = false,
    val entries: List<SavedHistoryPreview> = emptyList(),
    val schema: HistorySchema? = null,
) {
    /** False while history is off, unreadable, or still in the format without named values. */
    val savesExactValues: Boolean get() = !operationFailed && schema == HistorySchema.EXACT_VALUES
    val canUpgrade: Boolean get() = canClear && schema == HistorySchema.LITERAL
    val canReload: Boolean get() = work == null && (mode == HistoryPersistenceMode.UNLOADED ||
        mode == HistoryPersistenceMode.BLOCKED || operationFailed)
    val canEnable: Boolean get() = work == null && !operationFailed && mode == HistoryPersistenceMode.DISABLED
    val canClear: Boolean get() = work == null && !operationFailed && mode == HistoryPersistenceMode.ENABLED
    val canDisable: Boolean get() = work == null &&
        (mode == HistoryPersistenceMode.BLOCKED || (!operationFailed && mode == HistoryPersistenceMode.ENABLED))
    val canRecall: Boolean get() = canClear
}

/**
 * Main-loop transport for history only. Both submissions are asynchronous.
 * A delayed observer is armed before admitting IO, so completion does not depend
 * on a single worker-to-main post. Cancellation removes obsolete observations.
 */
internal interface HistoryCompletionDelivery {
    fun post(action: Runnable): Boolean
    fun schedule(action: Runnable): Boolean
    fun cancel(action: Runnable)
}

/**
 * Main-thread-confined process persistence coordinator, separate from math state.
 * Exactly one logical IO operation plus at most 100 coalesced pending live records.
 * Only successful computations dispatched during the same enabled admission epoch
 * can enter the saved history. A destructive operation or reload rotates that epoch.
 *
 * The IO task captures the exact originating store snapshot. Pending live events are
 * not pre-authorized store writes: after a successful save the same admission epoch
 * may form a new batch using its new committed snapshot. No batch crosses a control
 * operation or failure. Controls are admitted only when idle.
 */
internal class HistoryPersistenceController(
    storeFactory: () -> HistoryStore,
    private val dispatcher: CalculationDispatcher,
    private val delivery: HistoryCompletionDelivery,
    private val newId: () -> UUID = { UUID.randomUUID() },
) {
    private val store by lazy(LazyThreadSafetyMode.NONE, storeFactory)
    private data class LiveKey(val sessionId: Long, val calculationId: Long)
    private data class Completion(
        val snapshot: HistoryStoreSnapshot,
        val mapping: Map<LiveKey, UUID>,
        val previews: List<SavedHistoryPreview>,
        val applied: Boolean,
    )

    private class Settlement(val completion: Completion?)

    private class Operation {
        // A failed submit may race a task that has already been handed off.
        val claimed = AtomicBoolean(false)
        val settlement = AtomicReference<Settlement?>(null)
        lateinit var observer: Runnable
        var deliveryFailed = false // main-thread only
    }

    private var committed: HistoryStoreSnapshot? = null
    private var mapping: Map<LiveKey, UUID> = emptyMap()
    private var previews: List<SavedHistoryPreview> = emptyList()
    private val pending = LinkedHashMap<LiveKey, CalculationHistoryEntry>()
    private var admissionEpoch: Any = Any()
    private var active: Operation? = null
    private var operationFailed = false
    private val listeners = LinkedHashSet<(HistoryPersistenceUi) -> Unit>()
    var ui: HistoryPersistenceUi = HistoryPersistenceUi()
        private set

    fun addListener(listener: (HistoryPersistenceUi) -> Unit) {
        recoverUndeliveredCompletion()
        listeners.add(listener)
        listener(ui)
    }

    fun removeListener(listener: (HistoryPersistenceUi) -> Unit) {
        listeners.remove(listener)
    }

    fun start() {
        recoverUndeliveredCompletion()
        if (committed == null && active == null && !operationFailed) action(HistoryPersistenceAction.RELOAD, ui)
    }

    fun admissionPermit(): Any? {
        recoverUndeliveredCompletion()
        return if (
            !operationFailed && committed?.state is HistoryStoreState.Enabled &&
            (ui.work == null || ui.work == HistoryPersistenceWork.SAVE)
        ) admissionEpoch else null
    }

    /** [admissionPermit] for named values and localized digits, which only schema 2 can hold. */
    fun extendedAdmissionPermit(): Any? = admissionPermit()?.takeIf { committedSchema() == HistorySchema.EXACT_VALUES }

    private fun committedSchema(): HistorySchema? = (committed?.state as? HistoryStoreState.Enabled)?.schema

    fun accept(permit: Any, entry: CalculationHistoryEntry) {
        if (permit !== admissionPermit()) return
        if (entry.versions != ContractVersions.CURRENT && committedSchema() != HistorySchema.EXACT_VALUES) return
        val key = LiveKey(entry.latestIdentity.sessionId, entry.id)
        pending.remove(key)
        pending[key] = entry
        if (pending.size > SessionCalculationHistory.MAX_ENTRIES) {
            pending.remove(pending.keys.first())
        }
        if (active == null) savePending()
    }

    fun action(action: HistoryPersistenceAction, expected: HistoryPersistenceUi) {
        recoverUndeliveredCompletion()
        if (expected !== ui || active != null) return
        val allowed = when (action) {
            HistoryPersistenceAction.RELOAD -> ui.canReload
            HistoryPersistenceAction.ENABLE -> ui.canEnable
            HistoryPersistenceAction.CLEAR -> ui.canClear
            HistoryPersistenceAction.DISABLE -> ui.canDisable
            HistoryPersistenceAction.UPGRADE -> ui.canUpgrade
        }
        if (!allowed) return
        val token = committed
        val work = when (action) {
            HistoryPersistenceAction.RELOAD -> HistoryPersistenceWork.LOAD
            HistoryPersistenceAction.ENABLE -> HistoryPersistenceWork.ENABLE
            HistoryPersistenceAction.CLEAR -> HistoryPersistenceWork.CLEAR
            HistoryPersistenceAction.DISABLE -> HistoryPersistenceWork.DISABLE
            HistoryPersistenceAction.UPGRADE -> HistoryPersistenceWork.UPGRADE
        }
        if (work != HistoryPersistenceWork.LOAD && token == null) return
        admissionEpoch = Any()
        pending.clear()
        // An upgrade keeps every record and its ID; the other controls replace the list.
        val retainedIds = if (work == HistoryPersistenceWork.UPGRADE) mapping else emptyMap()
        begin(work) {
            if (work == HistoryPersistenceWork.LOAD) {
                val loaded = store.load()
                completion(loaded, emptyMap(), loaded.state !is HistoryStoreState.Blocked)
            } else {
                val expectedStore = requireNotNull(token)
                val result = when (work) {
                    HistoryPersistenceWork.ENABLE -> store.enable(expectedStore, HistorySchema.EXACT_VALUES)
                    HistoryPersistenceWork.UPGRADE -> store.upgrade(expectedStore)
                    HistoryPersistenceWork.CLEAR -> store.clear(expectedStore)
                    HistoryPersistenceWork.DISABLE -> store.disableAndDelete(expectedStore)
                    else -> error("not a control operation")
                }
                fromResult(result, retainedIds)
            }
        }
    }

    fun recall(id: UUID, expected: HistoryPersistenceUi): StoredHistoryRecord? {
        recoverUndeliveredCompletion()
        if (expected !== ui || !ui.canRecall) return null
        return (committed?.state as? HistoryStoreState.Enabled)?.records?.firstOrNull { it.id == id }
    }

    private fun savePending() {
        val token = committed ?: return
        val enabled = token.state as? HistoryStoreState.Enabled ?: return
        if (pending.isEmpty() || active != null || operationFailed) return
        val batch = pending.toList()
        pending.clear()
        val priorMapping = mapping
        begin(HistoryPersistenceWork.SAVE) {
            // All BigInteger formatting, UUID generation, codec work and disk IO are on this worker.
            val records = enabled.records.toMutableList()
            val ids = priorMapping.toMutableMap()
            for ((key, entry) in batch) {
                val prior = ids[key]?.takeIf { id -> records.any { it.id == id } }
                val id = prior ?: allocateId(records, ids.values)
                if (prior != null) records.removeAll { it.id == prior }
                records.add(0, StoredHistoryRecord(
                    id, entry.rawExpression, entry.value, entry.representation,
                    entry.verificationRequirement, entry.historicalVerification, entry.versions,
                    entry.capturedValues.map { storedPremise(it.binding) },
                ))
                ids[key] = id
            }
            // Trim once, after every refresh has had access to its original UUID.
            // At most 100 committed plus 100 pending records are staged on the IO worker.
            while (records.size > SessionCalculationHistory.MAX_ENTRIES) records.removeAt(records.lastIndex)
            val retained = records.mapTo(HashSet()) { it.id }
            ids.entries.removeAll { it.value !in retained }
            fromResult(store.save(token, records), ids.toMap())
        }
    }

    /** Drops the origin's session identifier: it means nothing after the process ends. */
    private fun storedPremise(binding: ExactBinding) = StoredPremise(
        binding.slot, binding.value, binding.origin.kind, binding.origin.disposition, binding.origin.versions,
    )

    private fun allocateId(records: List<StoredHistoryRecord>, reserved: Collection<UUID>): UUID {
        repeat(16) {
            val candidate = newId()
            if (candidate != UUID(0, 0) && candidate !in reserved && records.none { it.id == candidate }) return candidate
        }
        throw IllegalStateException("History identifier allocation failed")
    }

    private fun fromResult(result: HistoryOperationResult, ids: Map<LiveKey, UUID>): Completion = when (result) {
        is HistoryOperationResult.Applied -> completion(result.snapshot, ids, true)
        is HistoryOperationResult.Rejected -> completion(result.snapshot, emptyMap(), false)
    }

    private fun completion(snapshot: HistoryStoreSnapshot, ids: Map<LiveKey, UUID>, applied: Boolean): Completion {
        val records = (snapshot.state as? HistoryStoreState.Enabled)?.records.orEmpty()
        val items = records.map { record ->
            SavedHistoryPreview(
                record.id, historyPreview(record.expression), historyPreview(record.value.toString()),
                record.premises.map { SavedPremisePreview(it.slot, historyPreview(it.value.toString())) },
            )
        }
        return Completion(snapshot, ids, Collections.unmodifiableList(items), applied)
    }

    private fun begin(work: HistoryPersistenceWork, run: () -> Completion) {
        check(active == null)
        val operation = Operation()
        operation.observer = Runnable { observe(operation) }
        active = operation
        publish(work)
        // Do not start disk IO unless a main-loop completion observer is armed.
        if (!tryDelivery { delivery.schedule(operation.observer) }) {
            finish(operation, null)
            return
        }
        val admitted = tryDelivery {
            dispatcher.submit {
                if (operation.claimed.compareAndSet(false, true)) {
                    var result: Completion? = null
                    try {
                        result = run()
                    } catch (failure: Throwable) {
                        preserveFatalOrInterrupt(failure)
                    } finally {
                        operation.settlement.set(Settlement(result))
                        // A rejected immediate post is covered by the pre-armed observer.
                        tryDelivery { delivery.post(operation.observer) }
                    }
                }
            }
        }
        if (!admitted && active === operation) {
            if (operation.claimed.compareAndSet(false, true)) {
                // No IO started. A late queued task must not execute.
                finish(operation, null)
            } else {
                // IO may already own the file; never release it until settlement.
                markDeliveryFailure(operation)
                recoverUndeliveredCompletion()
            }
        }
    }

    private fun observe(operation: Operation) {
        if (active !== operation) return
        val settled = operation.settlement.get()
        if (settled != null) {
            finish(operation, if (operation.deliveryFailed) null else settled.completion)
        } else if (!tryDelivery { delivery.schedule(operation.observer) }) {
            markDeliveryFailure(operation)
            recoverUndeliveredCompletion()
        }
    }

    private fun markDeliveryFailure(operation: Operation) {
        operation.deliveryFailed = true
        operationFailed = true
        admissionEpoch = Any()
        pending.clear()
        publish(ui.work)
    }

    // If the main loop rejects both delivery routes, no worker may mutate UI state.
    // A later main-thread entry can settle a finished operation, but never abandon IO.
    private fun recoverUndeliveredCompletion() {
        val operation = active ?: return
        if (operation.deliveryFailed && operation.settlement.get() != null) finish(operation, null)
    }

    private fun tryDelivery(action: () -> Boolean): Boolean = try {
        action()
    } catch (failure: Throwable) {
        preserveFatalOrInterrupt(failure)
        false
    }

    private fun preserveFatalOrInterrupt(failure: Throwable) {
        if (failure is VirtualMachineError || failure is ThreadDeath || failure is LinkageError) throw failure
        if (failure is InterruptedException) Thread.currentThread().interrupt()
    }

    private fun finish(operation: Operation, result: Completion?) {
        if (active !== operation) return
        active = null
        delivery.cancel(operation.observer)
        if (result != null) {
            committed = result.snapshot
            mapping = result.mapping
            previews = result.previews
        }
        operationFailed = result == null || !result.applied
        if (operationFailed) {
            admissionEpoch = Any()
            pending.clear()
        }
        if (!operationFailed && pending.isNotEmpty() && committed?.state is HistoryStoreState.Enabled) {
            savePending()
        } else {
            publish(null)
        }
    }

    private fun publish(work: HistoryPersistenceWork?) {
        val state = committed?.state
        ui = HistoryPersistenceUi(
            mode = when (state) {
                null, HistoryStoreState.Unloaded -> HistoryPersistenceMode.UNLOADED
                HistoryStoreState.Disabled -> HistoryPersistenceMode.DISABLED
                is HistoryStoreState.Enabled -> HistoryPersistenceMode.ENABLED
                is HistoryStoreState.Blocked -> HistoryPersistenceMode.BLOCKED
            },
            work = work,
            failure = (state as? HistoryStoreState.Blocked)?.failure,
            operationFailed = operationFailed,
            entries = if (operationFailed) emptyList() else previews,
            schema = (state as? HistoryStoreState.Enabled)?.schema,
        )
        for (listener in listeners.toList()) listener(ui)
    }
}
