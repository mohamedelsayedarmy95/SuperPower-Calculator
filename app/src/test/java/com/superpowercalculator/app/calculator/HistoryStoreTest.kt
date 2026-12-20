package com.superpowercalculator.app.calculator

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
}
