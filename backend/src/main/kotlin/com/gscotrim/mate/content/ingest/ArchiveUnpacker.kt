package com.gscotrim.mate.content.ingest

import com.gscotrim.mate.content.ContentValidationException
import org.springframework.stereotype.Component
import java.io.BufferedInputStream
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

@Component
class ArchiveUnpacker {

    fun unpack(archive: Path, destinationRoot: Path) {
        val normalizedRoot = destinationRoot.normalize()
        Files.createDirectories(normalizedRoot)
        val budget = UnpackBudget()
        ZipInputStream(BufferedInputStream(Files.newInputStream(archive))).use { zip ->
            generateSequence { zip.nextEntry }
                .filterNot { it.isDirectory }
                .forEach { entry ->
                    budget.countEntry()
                    val target = resolveWithin(normalizedRoot, entry)
                    Files.createDirectories(target.parent)
                    Files.newOutputStream(target).use { output ->
                        copyEntry(zip, output, entry.name, budget)
                    }
                }
        }
    }

    private fun resolveWithin(root: Path, entry: ZipEntry): Path {
        val name = entry.name
        if (name.startsWith("/") || name.startsWith("\\")) {
            throw ContentValidationException("Archive entry has an absolute path: '$name'")
        }
        val target = root.resolve(name).normalize()
        if (!target.startsWith(root)) {
            throw ContentValidationException("Archive entry escapes the destination root: '$name'")
        }
        return target
    }

    private fun copyEntry(source: ZipInputStream, output: OutputStream, name: String, budget: UnpackBudget) {
        val buffer = ByteArray(BUFFER_SIZE)
        var fileBytes = 0L
        while (true) {
            val read = source.read(buffer)
            if (read == -1) {
                break
            }
            fileBytes += read
            budget.account(name, fileBytes, read)
            output.write(buffer, 0, read)
        }
    }

    private class UnpackBudget {
        private var entries = 0
        private var totalBytes = 0L

        fun countEntry() {
            if (++entries > MAX_ENTRIES) {
                throw ContentValidationException("Archive has too many entries (> $MAX_ENTRIES)")
            }
        }

        fun account(name: String, fileBytes: Long, chunk: Int) {
            if (fileBytes > MAX_FILE_BYTES) {
                throw ContentValidationException("Archive entry '$name' exceeds $MAX_FILE_BYTES bytes")
            }
            totalBytes += chunk
            if (totalBytes > MAX_TOTAL_BYTES) {
                throw ContentValidationException("Archive uncompressed size exceeds $MAX_TOTAL_BYTES bytes")
            }
        }
    }

    companion object {
        const val MAX_ENTRIES = 4000
        const val MAX_FILE_BYTES = 5L * 1024 * 1024
        const val MAX_TOTAL_BYTES = 50L * 1024 * 1024
        private const val BUFFER_SIZE = 8192
    }
}
