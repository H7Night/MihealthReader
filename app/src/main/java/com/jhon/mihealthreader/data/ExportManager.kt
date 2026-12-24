package com.jhon.mihealthreader.data

import java.io.File
import java.io.FileInputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

class ExportManager(private val exportsDir: File) {
    private val currentExport = File(exportsDir, "normalized.json")

    fun latestNormalized(): File? = synchronized(exportLock) {
        currentExport.takeIf(File::isFile) ?: latestLegacyExport()
    }

    fun openLatestNormalized(): FileInputStream? = synchronized(exportLock) {
        latestNormalized()?.inputStream()
    }

    internal fun publishNormalized(source: File) = synchronized(exportLock) {
        Files.createDirectories(exportsDir.toPath())
        val pending = Files.createTempFile(exportsDir.toPath(), ".normalized-", ".tmp")
        try {
            Files.copy(source.toPath(), pending, REPLACE_EXISTING)
            Files.move(pending, currentExport.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(pending)
        }
        Unit
    }

    internal fun preserveLegacyExport() = synchronized(exportLock) {
        if (!currentExport.isFile) latestLegacyExport()?.let(::publishNormalized)
    }

    private fun latestLegacyExport(): File? = exportsDir.listFiles { file -> file.isDirectory }
        ?.sortedByDescending { it.name }
        ?.firstNotNullOfOrNull { it.resolve("parsed/normalized.json").takeIf(File::isFile) }

    fun defaultExportName(): String = "mihealth-normalized.json"

    private companion object {
        val exportLock = Any()
    }
}
