package com.jhon.mihealthreader.backup

import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.security.DigestOutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal suspend fun WebDavClient.uploadSnapshot(snapshot: File) {
    val coroutine = currentCoroutineContext()
    val name = backupName("mihealthreader-snapshot-${snapshot.name.replace(':', '-')}", "zip")
    val sha256 = MessageDigest.getInstance("SHA-256")
    upload(name, "application/zip") { output ->
        val digest = DigestOutputStream(output, sha256)
        // Closing the ZIP finishes the archive. The HTTP client owns the request stream.
        val zipTarget = object : OutputStream() {
            override fun write(byte: Int) = digest.write(byte)
            override fun write(buffer: ByteArray, offset: Int, length: Int) = digest.write(buffer, offset, length)
        }
        ZipOutputStream(zipTarget).use { zip ->
            val buffer = ByteArray(64 * 1024)
            for (file in snapshot.walkTopDown().onFail { _, error -> throw error }.filter(File::isFile)) {
                val entry = ZipEntry(file.relativeTo(snapshot).invariantSeparatorsPath)
                entry.time = file.lastModified()
                zip.putNextEntry(entry)
                file.inputStream().use { input ->
                    while (true) {
                        coroutine.ensureActive()
                        val count = input.read(buffer)
                        if (count == -1) break
                        zip.write(buffer, 0, count)
                    }
                }
                zip.closeEntry()
            }
        }
    }
    val expected = sha256.digest()
    val actual = downloadDigest(name) { coroutine.ensureActive() }
    if (!MessageDigest.isEqual(expected, actual)) throw IOException("Snapshot checksum mismatch")
}
