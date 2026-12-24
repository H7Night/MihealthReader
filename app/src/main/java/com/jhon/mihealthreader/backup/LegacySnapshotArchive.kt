package com.jhon.mihealthreader.backup

import com.jhon.mihealthreader.data.ExportManager
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class LegacySnapshotArchive(private val exports: File, private val receipts: File) {
    suspend fun backupPending(backup: suspend (File) -> Unit): Int = lock.withLock {
        var count = 0
        var failure: IOException? = null
        for ((snapshot, _) in snapshots()) {
            val receipt = receipts.resolve(snapshot.name)
            if (receipt.isFile || !snapshot.resolve("raw").isDirectory) continue
            currentCoroutineContext().ensureActive()
            try {
                backup(snapshot)
                check(receipts.isDirectory || receipts.mkdirs())
                check(receipt.createNewFile())
                count++
            } catch (e: IOException) {
                if (failure == null) failure = e
            }
        }
        failure?.let { throw it }
        count
    }

    suspend fun cleanup(now: LocalDateTime, retentionMonths: () -> Int): Int = lock.withLock {
        val cutoff = now.minusMonths(retentionMonths().toLong())
        val expired = snapshots().filter { (snapshot, date) ->
            date.isBefore(cutoff) && receipts.resolve(snapshot.name).isFile
        }
        if (expired.isNotEmpty()) ExportManager(exports).preserveLegacyExport()
        var deleted = 0
        for ((snapshot, date) in expired) {
            currentCoroutineContext().ensureActive()
            val currentCutoff = now.minusMonths(retentionMonths().toLong())
            if (!date.isBefore(currentCutoff)) continue
            if (snapshot.deleteRecursively()) {
                receipts.resolve(snapshot.name).delete()
                deleted++
            }
        }
        deleted
    }

    private fun snapshots(): List<Pair<File, LocalDateTime>> = exports.listFiles(File::isDirectory)
        .orEmpty()
        .mapNotNull { snapshot ->
            val date = try {
                LocalDateTime.parse(snapshot.name)
            } catch (_: java.time.format.DateTimeParseException) {
                return@mapNotNull null
            }
            snapshot to date
        }
        .sortedBy { (_, date) -> date }

    private companion object {
        val lock = Mutex()
    }
}
