package com.superpowercalculator.app.calculator

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * Fixed private-file transport. A null read means genuinely absent, not an IO error.
 * Only one repository instance may own a transport; no parallel process writers.
 */
internal interface HistoryFile {
    @Throws(IOException::class)
    fun openRead(): InputStream?

    @Throws(IOException::class)
    fun replace(bytes: ByteArray)

    @Throws(IOException::class)
    fun delete()
}

internal enum class HistoryStoreFailure {
    READ, SIZE, CORRUPT, UNSUPPORTED_SCHEMA, UNSUPPORTED_ENGINE,
    CHANGED_OUTSIDE_OWNER, WRITE, DELETE,
}

internal sealed class HistoryStoreState {
    data object Unloaded : HistoryStoreState()
    data object Disabled : HistoryStoreState()
    data class Enabled(
        val records: List<StoredHistoryRecord>,
        val schema: HistorySchema = HistorySchema.LITERAL,
    ) : HistoryStoreState()
    data class Blocked(val failure: HistoryStoreFailure) : HistoryStoreState()
}

/** Reference identity is an optimistic operation token, not a persisted ID. */
internal class HistoryStoreSnapshot internal constructor(val state: HistoryStoreState)

internal enum class HistoryOperationRejection { STALE, WRONG_STATE, INVALID_RECORDS, FAILED }

internal sealed class HistoryOperationResult {
    data class Applied(val snapshot: HistoryStoreSnapshot) : HistoryOperationResult()
    data class Rejected(
        val reason: HistoryOperationRejection,
        val snapshot: HistoryStoreSnapshot,
    ) : HistoryOperationResult()
}

private class HistorySizeException : IOException("History file exceeds the byte ceiling")

/**
 * Synchronous, serialized persistence boundary. Call ONLY on a single dedicated IO
 * owner, never the UI thread. No queue, automatic retry, or Android lifecycle ownership
 * here. UI integration must provide bounded dispatch and truthful completion.
 *
 * Missing file = opt-out; a valid empty file = explicit opt-in. Blocked data is retained
 * until an explicit user-authorized disable/delete, never overwritten automatically.
 */
internal class HistoryStore(private val file: HistoryFile) {
    private var current = HistoryStoreSnapshot(HistoryStoreState.Unloaded)
    private var committedBytes: ByteArray? = null

    @Synchronized
    fun load(): HistoryStoreSnapshot {
        return try {
            val bytes = readBounded()
            if (bytes == null) {
                publish(HistoryStoreState.Disabled, null)
            } else {
                when (val decoded = HistoryCodec.decode(bytes)) {
                    is HistoryDecodeResult.Loaded ->
                        publish(HistoryStoreState.Enabled(decoded.records, decoded.schema), bytes)
                    is HistoryDecodeResult.Rejected -> publish(HistoryStoreState.Blocked(when (decoded.reason) {
                        HistoryDecodeError.SIZE -> HistoryStoreFailure.SIZE
                        HistoryDecodeError.CORRUPT -> HistoryStoreFailure.CORRUPT
                        HistoryDecodeError.UNSUPPORTED_SCHEMA -> HistoryStoreFailure.UNSUPPORTED_SCHEMA
                        HistoryDecodeError.UNSUPPORTED_ENGINE -> HistoryStoreFailure.UNSUPPORTED_ENGINE
                    }), null)
                }
            }
        } catch (_: HistorySizeException) {
            publish(HistoryStoreState.Blocked(HistoryStoreFailure.SIZE), null)
        } catch (_: IOException) {
            publish(HistoryStoreState.Blocked(HistoryStoreFailure.READ), null)
        } catch (_: SecurityException) {
            publish(HistoryStoreState.Blocked(HistoryStoreFailure.READ), null)
        }
    }

    @Synchronized
    fun enable(
        expected: HistoryStoreSnapshot,
        schema: HistorySchema = HistorySchema.LITERAL,
    ): HistoryOperationResult {
        if (expected !== current) return reject(HistoryOperationRejection.STALE)
        if (current.state != HistoryStoreState.Disabled) return reject(HistoryOperationRejection.WRONG_STATE)
        return replace(emptyList(), schema)
    }

    /**
     * Rewrites a schema-1 history as schema 2, keeping every record. The caller must have the
     * user's explicit confirmation, because older versions of the app cannot read the result.
     *
     * The file is replaced in one atomic step, so the old bytes stay readable until it commits.
     * After a failure the state is blocked, and a reload shows which version is on disk.
     */
    @Synchronized
    fun upgrade(expected: HistoryStoreSnapshot): HistoryOperationResult {
        if (expected !== current) return reject(HistoryOperationRejection.STALE)
        val enabled = current.state as? HistoryStoreState.Enabled
        if (enabled == null || enabled.schema != HistorySchema.LITERAL) {
            return reject(HistoryOperationRejection.WRONG_STATE)
        }
        return replace(enabled.records, HistorySchema.EXACT_VALUES)
    }

    @Synchronized
    fun save(expected: HistoryStoreSnapshot, records: List<StoredHistoryRecord>): HistoryOperationResult {
        if (expected !== current) return reject(HistoryOperationRejection.STALE)
        val enabled = current.state as? HistoryStoreState.Enabled
            ?: return reject(HistoryOperationRejection.WRONG_STATE)
        return replace(records, enabled.schema)
    }

    @Synchronized
    fun clear(expected: HistoryStoreSnapshot): HistoryOperationResult {
        if (expected !== current) return reject(HistoryOperationRejection.STALE)
        val enabled = current.state as? HistoryStoreState.Enabled
            ?: return reject(HistoryOperationRejection.WRONG_STATE)
        return replace(emptyList(), enabled.schema)
    }

    /**
     * Explicit destructive opt-out, including unreadable/unknown files. Caller must
     * require confirmation when blocked; this is not implicit recovery.
     */
    @Synchronized
    fun disableAndDelete(expected: HistoryStoreSnapshot): HistoryOperationResult {
        if (expected !== current) return reject(HistoryOperationRejection.STALE)
        if (current.state !is HistoryStoreState.Enabled && current.state !is HistoryStoreState.Blocked) {
            return reject(HistoryOperationRejection.WRONG_STATE)
        }
        if (current.state is HistoryStoreState.Enabled) {
            verifyUnchanged()?.let { return block(it) }
        }
        return try {
            file.delete()
            // A deletion must be observed, not inferred from the transport returning.
            if (readBounded() != null) return block(HistoryStoreFailure.DELETE)
            HistoryOperationResult.Applied(publish(HistoryStoreState.Disabled, null))
        } catch (_: IOException) {
            block(HistoryStoreFailure.DELETE)
        } catch (_: SecurityException) {
            block(HistoryStoreFailure.DELETE)
        }
    }

    private fun replace(records: List<StoredHistoryRecord>, schema: HistorySchema): HistoryOperationResult {
        val encoded = try {
            HistoryCodec.encode(records, schema)
        } catch (_: IllegalArgumentException) {
            return reject(HistoryOperationRejection.INVALID_RECORDS)
        }
        // Decode our own validated bytes to obtain an immutable detached snapshot.
        val decoded = HistoryCodec.decode(encoded) as? HistoryDecodeResult.Loaded
        if (decoded == null || decoded.schema != schema || decoded.records != records) {
            return reject(HistoryOperationRejection.INVALID_RECORDS)
        }
        verifyUnchanged()?.let { return block(it) }
        return try {
            file.replace(encoded)
            val readback = readBounded()
            if (readback == null || !encoded.contentEquals(readback)) {
                return block(HistoryStoreFailure.WRITE)
            }
            HistoryOperationResult.Applied(publish(HistoryStoreState.Enabled(decoded.records, schema), encoded))
        } catch (_: IOException) {
            block(HistoryStoreFailure.WRITE)
        } catch (_: SecurityException) {
            block(HistoryStoreFailure.WRITE)
        }
    }

    private fun verifyUnchanged(): HistoryStoreFailure? = try {
        val actual = readBounded()
        val expected = committedBytes
        val same = if (expected == null) actual == null else actual != null && expected.contentEquals(actual)
        if (same) null else HistoryStoreFailure.CHANGED_OUTSIDE_OWNER
    } catch (_: HistorySizeException) {
        HistoryStoreFailure.SIZE
    } catch (_: IOException) {
        HistoryStoreFailure.READ
    } catch (_: SecurityException) {
        HistoryStoreFailure.READ
    }

    /**
     * Limit reads before allocating or retaining bytes; do not trust stream.available(). The
     * schema-1 limit applies until the file's own header shows schema 2.
     */
    private fun readBounded(): ByteArray? {
        val stream = file.openRead() ?: return null
        return stream.use { input ->
            val output = ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            var total = 0
            var limit = HistoryCodec.MAX_FILE_BYTES
            var schemaKnown = false
            while (true) {
                if (!schemaKnown && total >= HistoryCodec.SCHEMA_PREFIX_BYTES) {
                    limit = HistoryCodec.byteLimit(output.toByteArray())
                    schemaKnown = true
                }
                val remaining = limit - total
                val count = input.read(chunk, 0, minOf(chunk.size, remaining + 1))
                if (count < 0) break
                if (count == 0) {
                    val next = input.read()
                    if (next < 0) break
                    if (remaining == 0) throw HistorySizeException()
                    output.write(next)
                    total++
                } else {
                    if (count > remaining) throw HistorySizeException()
                    output.write(chunk, 0, count)
                    total += count
                }
            }
            output.toByteArray()
        }
    }

    private fun publish(state: HistoryStoreState, bytes: ByteArray?): HistoryStoreSnapshot {
        committedBytes = bytes
        current = HistoryStoreSnapshot(state)
        return current
    }

    private fun reject(reason: HistoryOperationRejection) = HistoryOperationResult.Rejected(reason, current)

    private fun block(failure: HistoryStoreFailure): HistoryOperationResult.Rejected {
        publish(HistoryStoreState.Blocked(failure), null)
        return reject(HistoryOperationRejection.FAILED)
    }
}
