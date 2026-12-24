package com.jhon.mihealthreader.backup

import androidx.room.Room
import com.jhon.mihealthreader.local.LocalStore
import com.jhon.mihealthreader.local.MiHealthDatabase
import com.jhon.mihealthreader.local.StepSampleEntity
import java.io.File
import java.util.zip.ZipInputStream
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DatabaseBackupTest {
    @get:Rule val temp = TemporaryFolder()

    @Test
    fun backupContainsAccumulatedRoomRecords() {
        val context = RuntimeEnvironment.getApplication()
        val original = temp.newFolder("original")
        val copy = temp.newFolder("copy")
        val sample = StepSampleEntity("sensor", 1000, 0, 40, 20, 1)
        val archive = temp.newFile("backup.zip")

        val database = Room.databaseBuilder(context, MiHealthDatabase::class.java, File(original, "mihealth.db").path)
            .allowMainThreadQueries()
            .build()
        try {
            database.stepSampleDao().insertIgnore(listOf(sample))
            LocalStore(database).writeDatabaseBackup(archive)
        } finally {
            database.close()
        }

        ZipInputStream(archive.inputStream()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                require(entry.name in setOf("mihealth.db", "mihealth.db-wal"))
                File(copy, entry.name).outputStream().use { zip.copyTo(it) }
            }
        }
        val restored = Room.databaseBuilder(context, MiHealthDatabase::class.java, File(copy, "mihealth.db").path)
            .allowMainThreadQueries()
            .build()
        try {
            assertEquals(listOf(sample), restored.stepSampleDao().all())
        } finally {
            restored.close()
        }
    }
}
