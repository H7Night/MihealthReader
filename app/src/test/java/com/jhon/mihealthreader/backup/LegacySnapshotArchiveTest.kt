package com.jhon.mihealthreader.backup

import java.io.IOException
import java.time.LocalDateTime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LegacySnapshotArchiveTest {
    @get:Rule val temp = TemporaryFolder()

    @Test
    fun onlyVerifiedSnapshotsOlderThanRetentionAreDeleted() = runTest {
        val exports = temp.newFolder("exports")
        val receipts = temp.newFolder("receipts")
        val expired = exports.resolve("2026-09-07T12:00")
        val boundary = exports.resolve("2026-09-08T12:00")
        val failed = exports.resolve("2026-08-08T12:00")
        val unrelated = exports.resolve("other")
        for (dir in listOf(expired, boundary, failed, unrelated)) {
            dir.resolve("raw").mkdirs()
            dir.resolve("raw/database").writeText("test")
        }

        val archive = LegacySnapshotArchive(exports, receipts)
        try {
            archive.backupPending { snapshot ->
                if (snapshot == failed) throw IOException("server rejected archive")
            }
        } catch (_: IOException) {
            // A partially successful batch can still clean up its verified snapshots.
        }

        assertEquals(1, archive.cleanup(LocalDateTime.parse("2026-12-08T12:00")) { 3 })
        assertFalse(expired.exists())
        assertTrue(boundary.exists())
        assertTrue(failed.exists())
        assertTrue(unrelated.exists())
    }
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun queuedCleanupReadsRetentionAfterUploadReleasesLock() = runTest {
        val exports = temp.newFolder("exports")
        val archive = LegacySnapshotArchive(exports, temp.newFolder("receipts"))
        val snapshot = exports.resolve("2026-10-08T12:00")
        snapshot.resolve("raw").mkdirs()
        val canFinishUpload = CompletableDeferred<Unit>()

        val backup = async {
            archive.backupPending { canFinishUpload.await() }
        }
        runCurrent()
        var months = 1
        val cleanup = async {
            archive.cleanup(LocalDateTime.parse("2026-12-08T12:00")) { months }
        }
        runCurrent()
        months = 3
        canFinishUpload.complete(Unit)

        assertEquals(1, backup.await())
        assertEquals(0, cleanup.await())
        assertTrue(snapshot.isDirectory)
    }

}
