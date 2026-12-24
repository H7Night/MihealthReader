package com.jhon.mihealthreader.backup

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal val retentionOptions = listOf(1, 2, 3, 6, 12, 24)

internal class SnapshotRetention(private val context: Context) {
    private val preferences = context.getSharedPreferences("snapshot_retention", Context.MODE_PRIVATE)

    var months: Int
        get() = preferences.getInt("months", 3)
        set(value) {
            require(value in retentionOptions)
            preferences.edit().putInt("months", value).apply()
            SnapshotCleanupWorker.enqueueNow(context)
        }
}

internal fun snapshotArchive(context: Context): LegacySnapshotArchive = LegacySnapshotArchive(
    exports = File(context.filesDir, "exports"),
    receipts = File(context.noBackupFilesDir, "verified-snapshot-backups"),
)

class SnapshotCleanupWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            snapshotArchive(applicationContext)
                .cleanup(LocalDateTime.now()) { SnapshotRetention(applicationContext).months }
            Result.success()
        } catch (_: IOException) {
            Result.retry()
        }
    }

    companion object {
        internal fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "snapshot-cleanup",
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<SnapshotCleanupWorker>(1, TimeUnit.DAYS).build(),
            )
        }

        internal fun enqueueNow(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                "snapshot-cleanup-now",
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                OneTimeWorkRequestBuilder<SnapshotCleanupWorker>().build(),
            )
        }
    }
}
