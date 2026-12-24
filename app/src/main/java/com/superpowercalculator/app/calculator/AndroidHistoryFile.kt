package com.superpowercalculator.app.calculator

import android.content.Context
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.util.AtomicFile
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream

/**
 * Android transport for one app-private, non-backed-up file. No user-supplied paths.
 * Constructed lazily by the process history IO owner; HistoryStore serializes operations.
 * Actual platform interruption/recovery behavior requires physical qualification.
 */
internal class AndroidHistoryFile(context: Context) : HistoryFile {
    // The name predates schema 2 and stays the same, so there is only ever one history file. The
    // schema number is inside the file.
    private val base = File(context.applicationContext.noBackupFilesDir, "calculation-history.v1")
    private val atomic = AtomicFile(base)
    // Android AtomicFile uses a legacy .bak on older APIs and .new on newer ones.
    private val paths = listOf(base, File(base.path + ".bak"), File(base.path + ".new"))

    override fun openRead(): InputStream? {
        if (paths.none(::existsOrThrow)) return null
        return try {
            atomic.openRead()
        } catch (failure: FileNotFoundException) {
            // An interrupted first write or unreadable recovery file is NOT opt-out.
            throw IOException("History file unavailable", failure)
        }
    }

    override fun replace(bytes: ByteArray) {
        require(bytes.size <= HistorySchema.EXACT_VALUES.maxFileBytes)
        val stream = atomic.startWrite()
        var completed = false
        try {
            stream.write(bytes)
            stream.flush()
            // Observe sync errors explicitly, including on older AtomicFile implementations.
            stream.fd.sync()
            atomic.finishWrite(stream)
            completed = true
        } finally {
            if (!completed) atomic.failWrite(stream)
        }
        // HistoryStore separately requires exact readback before reporting success.
    }

    override fun delete() {
        atomic.delete()
        if (paths.any(::existsOrThrow)) throw IOException("History deletion incomplete")
    }

    private fun existsOrThrow(file: File): Boolean = try {
        Os.lstat(file.path)
        true
    } catch (failure: ErrnoException) {
        if (failure.errno == OsConstants.ENOENT) false
        else throw IOException("History path unavailable", failure)
    }
}
