package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.BindingOriginKind
import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.ContractVersions
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationRequirement
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.util.UUID
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryStoreTest {
    private class MemoryFile(var bytes: ByteArray? = null) : HistoryFile {
        var writes = 0
        var deletes = 0
        var failRead = false
        var failWrite = false
        var failAfterWrite = false
        var ignoreWrite = false
        var ignoreDelete = false
        var deleteFailure: RuntimeException? = null
        var deleteIoFailure = false

        override fun openRead(): InputStream? {
            if (failRead) throw IOException("synthetic read failure")
            return bytes?.let { ByteArrayInputStream(it) }
        }
        override fun replace(bytes: ByteArray) {
            writes++
            if (failWrite) throw IOException("synthetic write failure")
            if (!ignoreWrite) this.bytes = bytes.copyOf()
            if (failAfterWrite) throw IOException("synthetic uncertain commit")
        }
        override fun delete() {
            deletes++
            if (deleteIoFailure) throw IOException("synthetic delete failure")
            deleteFailure?.let { throw it }
            if (!ignoreDelete) bytes = null
        }
    }

    private fun entry(id: Long = 1) = StoredHistoryRecord(
        UUID(1, id), "2+3", Rational.of(5), ExactRepresentation.FRACTION,
        VerificationRequirement.OPTIONAL, VerificationDisposition.NOT_CHECKED, ContractVersions.CURRENT,
    )

    /** Ans/2 with Ans = 3, which only the newer format can hold. */
    private fun namedEntry(id: Long = 9) = StoredHistoryRecord(
        UUID(1, id), "Ans/2", Rational.of(3, 2), ExactRepresentation.FRACTION,
        VerificationRequirement.OPTIONAL, VerificationDisposition.VERIFIED_EXACT, ContractVersions.BOUND,
        listOf(StoredPremise(
            BindingSlot.ANS, Rational.of(3), BindingOriginKind.ACCEPTED_RESULT,
            VerificationDisposition.VERIFIED_EXACT, ContractVersions.CURRENT,
        )),
    )

    private fun applied(result: HistoryOperationResult) =
        (result as HistoryOperationResult.Applied).snapshot

    private fun rejected(result: HistoryOperationResult, reason: HistoryOperationRejection): HistoryStoreSnapshot {
        val rejected = result as HistoryOperationResult.Rejected
        assertEquals(reason, rejected.reason)
        return rejected.snapshot
    }

    @Test
    fun missingFileDefaultsToOptOutAndExplicitEnablePersistsAcrossNewStore() {
        val file = MemoryFile()
        val store = HistoryStore(file)
        val disabled = store.load()
        assertEquals(HistoryStoreState.Disabled, disabled.state)
        assertEquals(0, file.writes)
        rejected(store.save(disabled, listOf(entry())), HistoryOperationRejection.WRONG_STATE)
        assertNull(file.bytes)
        val enabled = applied(store.enable(disabled))
        assertEquals(HistoryStoreState.Enabled(emptyList()), enabled.state)
        val saved = applied(store.save(enabled, listOf(entry())))
        assertEquals(HistoryStoreState.Enabled(listOf(entry())), saved.state)
        assertEquals(saved.state, HistoryStore(file).load().state)
    }

    @Test
    fun clearAndDisableInvalidateEveryOlderOperationToken() {
        val file = MemoryFile()
        val store = HistoryStore(file)
        val enabled = applied(store.enable(store.load()))
        val saved = applied(store.save(enabled, listOf(entry())))
        val cleared = applied(store.clear(saved))
        assertSame(cleared, rejected(store.save(saved, listOf(entry())), HistoryOperationRejection.STALE))
        assertEquals(HistoryStoreState.Enabled(emptyList()), HistoryStore(file).load().state)
        val disabled = applied(store.disableAndDelete(cleared))
        assertEquals(HistoryStoreState.Disabled, disabled.state)
        rejected(store.save(cleared, listOf(entry())), HistoryOperationRejection.STALE)
        assertNull(file.bytes)
        assertEquals(3, file.writes)
        assertEquals(1, file.deletes)
    }

    @Test
    fun corruptDataIsNotSilentlyErasedOrOverwritten() {
        val corrupt = byteArrayOf(1, 2, 3)
        val file = MemoryFile(corrupt.copyOf())
        val store = HistoryStore(file)
        val blocked = store.load()
        assertEquals(HistoryStoreState.Blocked(HistoryStoreFailure.SIZE), blocked.state)
        rejected(store.enable(blocked), HistoryOperationRejection.WRONG_STATE)
        rejected(store.clear(blocked), HistoryOperationRejection.WRONG_STATE)
        rejected(store.save(blocked, listOf(entry())), HistoryOperationRejection.WRONG_STATE)
        assertArrayEquals(corrupt, file.bytes)
        assertEquals(0, file.writes)
        assertEquals(0, file.deletes)
        assertEquals(HistoryStoreState.Disabled, applied(store.disableAndDelete(blocked)).state)
        assertNull(file.bytes)
    }

    @Test
    fun externalChangeAndStaleReloadTokenCannotOverwriteDisk() {
        val file = MemoryFile(HistoryCodec.encode(listOf(entry())))
        val store = HistoryStore(file)
        val initial = store.load()
        val newer = store.load()
        rejected(store.clear(initial), HistoryOperationRejection.STALE)
        val external = HistoryCodec.encode(listOf(entry(2)))
        file.bytes = external.copyOf()
        val blocked = rejected(store.save(newer, emptyList()), HistoryOperationRejection.FAILED)
        assertEquals(HistoryStoreState.Blocked(HistoryStoreFailure.CHANGED_OUTSIDE_OWNER), blocked.state)
        assertArrayEquals(external, file.bytes)
        assertEquals(0, file.writes)
    }

    @Test
    fun writeFailureAndSilentTransportFailureNeverReportSuccess() {
        val bytes = HistoryCodec.encode(listOf(entry()))
        val file = MemoryFile(bytes.copyOf())
        val store = HistoryStore(file)
        val loaded = store.load()
        file.failWrite = true
        val failed = rejected(store.clear(loaded), HistoryOperationRejection.FAILED)
        assertEquals(HistoryStoreState.Blocked(HistoryStoreFailure.WRITE), failed.state)
        assertArrayEquals(bytes, file.bytes)
        file.failWrite = false
        file.ignoreWrite = true
        val reloaded = store.load()
        val mismatch = rejected(store.clear(reloaded), HistoryOperationRejection.FAILED)
        assertEquals(HistoryStoreState.Blocked(HistoryStoreFailure.WRITE), mismatch.state)
        assertArrayEquals(bytes, file.bytes)
    }

    @Test
    fun readAndDeletionFailuresDoNotMasqueradeAsDisabled() {
        val file = MemoryFile(HistoryCodec.encode(listOf(entry())))
        val store = HistoryStore(file)
        file.failRead = true
        assertEquals(HistoryStoreState.Blocked(HistoryStoreFailure.READ), store.load().state)
        file.failRead = false
        val loaded = store.load()
        file.ignoreDelete = true
        val failed = rejected(store.disableAndDelete(loaded), HistoryOperationRejection.FAILED)
        assertEquals(HistoryStoreState.Blocked(HistoryStoreFailure.DELETE), failed.state)
        assertTrue(file.bytes != null)
    }

    @Test
    fun oversizedStreamingInputStopsAtCapPlusOneAndCloses() {
        var consumed = 0
        var closed = false
        val file = object : HistoryFile {
            override fun openRead(): InputStream = object : InputStream() {
                override fun read(): Int { consumed++; return 0 }
                override fun read(b: ByteArray, off: Int, len: Int): Int {
                    consumed += len
                    b.fill(0, off, off + len)
                    return len
                }
                override fun close() { closed = true }
            }
            override fun replace(bytes: ByteArray) = error("unexpected write")
            override fun delete() = error("unexpected delete")
        }
        val state = HistoryStore(file).load().state
        assertEquals(HistoryStoreState.Blocked(HistoryStoreFailure.SIZE), state)
        assertEquals(HistoryCodec.MAX_FILE_BYTES + 1, consumed)
        assertTrue(closed)
    }

    @Test
    fun invalidCallerRecordsDoNotChangeTokenOrFile() {
        val file = MemoryFile()
        val store = HistoryStore(file)
        val enabled = applied(store.enable(store.load()))
        val before = file.bytes!!.copyOf()
        assertSame(enabled, rejected(store.save(enabled, listOf(entry(), entry())), HistoryOperationRejection.INVALID_RECORDS))
        assertArrayEquals(before, file.bytes)
        assertEquals(1, file.writes)
    }

    @Test
    fun tokensFromAnotherStoreAreRejectedWithoutMutation() {
        val file = MemoryFile()
        val owner = HistoryStore(file)
        val current = owner.load()
        val other = HistoryStore(MemoryFile()).load()
        assertSame(current, rejected(owner.enable(other), HistoryOperationRejection.STALE))
        assertEquals(0, file.writes)
    }

    @Test
    fun preconditionReadFailureIsNotReportedAsAnExternalChange() {
        val original = HistoryCodec.encode(listOf(entry()))
        val file = MemoryFile(original.copyOf())
        val store = HistoryStore(file)
        val loaded = store.load()
        file.failRead = true
        val blocked = rejected(store.clear(loaded), HistoryOperationRejection.FAILED)
        assertEquals(HistoryStoreState.Blocked(HistoryStoreFailure.READ), blocked.state)
        assertArrayEquals(original, file.bytes)
        assertEquals(0, file.writes)
    }

    @Test
    fun thrownDeletionFailuresNeverReportDisabled() {
        for (security in listOf(false, true)) {
            val file = MemoryFile(HistoryCodec.encode(listOf(entry())))
            val store = HistoryStore(file)
            val loaded = store.load()
            if (security) file.deleteFailure = SecurityException("synthetic") else file.deleteIoFailure = true
            val failed = rejected(store.disableAndDelete(loaded), HistoryOperationRejection.FAILED)
            assertEquals(HistoryStoreState.Blocked(HistoryStoreFailure.DELETE), failed.state)
            assertTrue(file.bytes != null)
        }
    }

    @Test
    fun zeroProgressStreamFallsBackToOneByteAndStillDecodes() {
        val bytes = HistoryCodec.encode(listOf(entry()))
        var closed = false
        val transport = object : HistoryFile {
            override fun openRead(): InputStream = object : InputStream() {
                private val delegate = ByteArrayInputStream(bytes)
                override fun read(b: ByteArray, off: Int, len: Int): Int = 0
                override fun read(): Int = delegate.read()
                override fun close() { closed = true }
            }
            override fun replace(bytes: ByteArray) = error("unexpected write")
            override fun delete() = error("unexpected delete")
        }
        assertEquals(HistoryStoreState.Enabled(listOf(entry())), HistoryStore(transport).load().state)
        assertTrue(closed)
    }

    @Test
    fun unsupportedSchemaAndEngineRemainBlockedWithoutWriting() {
        fun reseal(bytes: ByteArray): ByteArray {
            val body = bytes.copyOf(bytes.size - 32)
            return body + java.security.MessageDigest.getInstance("SHA-256").digest(body)
        }
        val encoded = HistoryCodec.encode(listOf(entry()))
        val wrongSchema = encoded.copyOf().apply { this[7] = 2 }
        val wrongEngine = encoded.copyOf().apply {
            // The last body byte is the final engine version digit.
            this[size - 33] = '5'.code.toByte()
        }
        for ((bytes, failure) in listOf(
            reseal(wrongSchema) to HistoryStoreFailure.UNSUPPORTED_SCHEMA,
            reseal(wrongEngine) to HistoryStoreFailure.UNSUPPORTED_ENGINE,
        )) {
            val file = MemoryFile(bytes.copyOf())
            assertEquals(HistoryStoreState.Blocked(failure), HistoryStore(file).load().state)
            assertArrayEquals(bytes, file.bytes)
            assertEquals(0, file.writes)
        }
    }

    // Schema 2

    /** Rejects an opt-in whose file cannot hold the values that its disclosure promises to keep. */
    @Test
    fun aNewExactHistoryKeepsNamedValuesAcrossStores() {
        val file = MemoryFile()
        val store = HistoryStore(file)
        val enabled = applied(store.enable(store.load(), HistorySchema.EXACT_VALUES))
        assertEquals(HistoryStoreState.Enabled(emptyList(), HistorySchema.EXACT_VALUES), enabled.state)
        val saved = applied(store.save(enabled, listOf(namedEntry(), entry())))
        val expected = HistoryStoreState.Enabled(listOf(namedEntry(), entry()), HistorySchema.EXACT_VALUES)
        assertEquals(expected, saved.state)
        assertEquals(expected, HistoryStore(file).load().state)
        val cleared = applied(store.clear(saved))
        assertEquals(HistoryStoreState.Enabled(emptyList(), HistorySchema.EXACT_VALUES), cleared.state)
    }

    /** Rejects a silent migration on load, save or clear, and a named record forced into the older file. */
    @Test
    fun anOlderFileStaysInItsFormatUntilItIsUpgraded() {
        val original = HistoryCodec.encode(listOf(entry()))
        val file = MemoryFile(original.copyOf())
        val store = HistoryStore(file)
        val loaded = store.load()
        assertEquals(HistoryStoreState.Enabled(listOf(entry()), HistorySchema.LITERAL), loaded.state)
        assertSame(loaded, rejected(store.save(loaded, listOf(namedEntry(), entry())), HistoryOperationRejection.INVALID_RECORDS))
        assertArrayEquals(original, file.bytes)
        assertEquals(0, file.writes)
        val saved = applied(store.save(loaded, listOf(entry(2), entry())))
        assertArrayEquals(HistoryCodec.encode(listOf(entry(2), entry())), file.bytes)
        applied(store.clear(saved))
        assertArrayEquals(HistoryCodec.encode(emptyList()), file.bytes)
    }

    /** Rejects an upgrade that loses, reorders or renames a record, or that can run twice. */
    @Test
    fun upgradeKeepsEveryRecordAndRunsOnce() {
        val records = listOf(entry(3), entry(1), entry(2))
        val file = MemoryFile(HistoryCodec.encode(records))
        val store = HistoryStore(file)
        val loaded = store.load()
        val upgraded = applied(store.upgrade(loaded))
        val expected = HistoryStoreState.Enabled(records, HistorySchema.EXACT_VALUES)
        assertEquals(expected, upgraded.state)
        assertEquals(expected, HistoryStore(file).load().state)
        assertEquals(1, file.writes)
        assertEquals(0, file.deletes)
        rejected(store.upgrade(loaded), HistoryOperationRejection.STALE)
        rejected(store.upgrade(upgraded), HistoryOperationRejection.WRONG_STATE)
        applied(store.save(upgraded, listOf(namedEntry()) + records))
        assertEquals(2, file.writes)
    }

    /** Rejects treating history that is off or unreadable as an empty history to upgrade. */
    @Test
    fun upgradeNeedsAReadableOlderHistory() {
        val absent = MemoryFile()
        val off = HistoryStore(absent)
        rejected(off.upgrade(off.load()), HistoryOperationRejection.WRONG_STATE)
        assertNull(absent.bytes)
        val damaged = HistoryCodec.encode(listOf(entry())).apply { this[20] = (this[20].toInt() xor 1).toByte() }
        val file = MemoryFile(damaged.copyOf())
        val store = HistoryStore(file)
        val blocked = store.load()
        assertEquals(HistoryStoreState.Blocked(HistoryStoreFailure.CORRUPT), blocked.state)
        rejected(store.upgrade(blocked), HistoryOperationRejection.WRONG_STATE)
        assertArrayEquals(damaged, file.bytes)
        assertEquals(0, file.writes)
    }

    /** Rejects reporting success, or losing the old file, when the replacement did not happen. */
    @Test
    fun failedUpgradeLeavesTheOlderFileReadable() {
        val original = HistoryCodec.encode(listOf(entry()))
        val external = HistoryCodec.encode(listOf(entry(5)))
        fun assertUpgradeFails(failure: HistoryStoreFailure, remaining: ByteArray, fault: (MemoryFile) -> Unit) {
            val file = MemoryFile(original.copyOf())
            val store = HistoryStore(file)
            val loaded = store.load()
            fault(file)
            val blocked = rejected(store.upgrade(loaded), HistoryOperationRejection.FAILED)
            assertEquals(HistoryStoreState.Blocked(failure), blocked.state)
            assertArrayEquals(remaining, file.bytes)
            val reloaded = store.load().state as HistoryStoreState.Enabled
            assertEquals(HistorySchema.LITERAL, reloaded.schema)
        }
        assertUpgradeFails(HistoryStoreFailure.WRITE, original) { it.failWrite = true }
        assertUpgradeFails(HistoryStoreFailure.WRITE, original) { it.ignoreWrite = true }
        assertUpgradeFails(HistoryStoreFailure.CHANGED_OUTSIDE_OWNER, external) { it.bytes = external.copyOf() }
    }

    /** Rejects guessing the outcome of a write that failed after it may have been committed. */
    @Test
    fun anUncertainUpgradeIsSettledOnlyByReadingTheFileAgain() {
        val file = MemoryFile(HistoryCodec.encode(listOf(entry())))
        val store = HistoryStore(file)
        val loaded = store.load()
        file.failAfterWrite = true
        val blocked = rejected(store.upgrade(loaded), HistoryOperationRejection.FAILED)
        assertEquals(HistoryStoreState.Blocked(HistoryStoreFailure.WRITE), blocked.state)
        rejected(store.save(blocked, listOf(entry(2))), HistoryOperationRejection.WRONG_STATE)
        file.failAfterWrite = false
        assertEquals(HistoryStoreState.Enabled(listOf(entry()), HistorySchema.EXACT_VALUES), store.load().state)
    }

    /** Rejects giving every file the larger limit, or reading a declared schema-2 file without one. */
    @Test
    fun onlyASchemaTwoHeaderEarnsTheLargerReadLimit() {
        fun header(vararg words: Int): ByteArray =
            ByteBuffer.allocate(4 * words.size).apply { words.forEach { putInt(it) } }.array()
        for ((prefix, limit) in listOf(
            header(0x53504348, 2) to 7_210_748,
            header(0x53504348, 1) to 1_745_844,
            header(0x53504348, 3) to 1_745_844,
            header(0x53504349, 2) to 1_745_844,
        )) {
            var consumed = 0
            val endless = object : HistoryFile {
                override fun openRead(): InputStream = object : InputStream() {
                    override fun read(): Int = (prefix.getOrNull(consumed++)?.toInt() ?: 0) and 0xFF
                    override fun read(b: ByteArray, off: Int, len: Int): Int {
                        for (index in off until off + len) b[index] = read().toByte()
                        return len
                    }
                }
                override fun replace(bytes: ByteArray) = error("unexpected write")
                override fun delete() = error("unexpected delete")
            }
            assertEquals(HistoryStoreState.Blocked(HistoryStoreFailure.SIZE), HistoryStore(endless).load().state)
            assertEquals(limit + 1, consumed)
        }
    }

    /** Rejects a header check that assumes the first read returns the whole header. */
    @Test
    fun schemaTwoIsRecognizedFromAStreamThatDeliversOneByteAtATime() {
        val bytes = HistoryCodec.encode(listOf(namedEntry()), HistorySchema.EXACT_VALUES)
        val slow = object : HistoryFile {
            override fun openRead(): InputStream = object : InputStream() {
                private val delegate = ByteArrayInputStream(bytes)
                override fun read(): Int = delegate.read()
                override fun read(b: ByteArray, off: Int, len: Int): Int = delegate.read(b, off, minOf(len, 1))
            }
            override fun replace(bytes: ByteArray) = error("unexpected write")
            override fun delete() = error("unexpected delete")
        }
        assertEquals(
            HistoryStoreState.Enabled(listOf(namedEntry()), HistorySchema.EXACT_VALUES),
            HistoryStore(slow).load().state,
        )
    }
}
