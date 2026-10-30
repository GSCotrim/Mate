package com.gscotrim.mate.content.ingest

import com.gscotrim.mate.content.ContentValidationException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ArchiveUnpackerTest {

    private val unpacker = ArchiveUnpacker()

    @Test
    fun `unpacks a well-formed archive`(@TempDir dest: Path) {
        val zip = zipOf("a.yml" to "subject: maths", "sub/b.md" to "# hi")

        unpacker.unpack(zip, dest)

        assertEquals("subject: maths", Files.readString(dest.resolve("a.yml")))
        assertEquals("# hi", Files.readString(dest.resolve("sub/b.md")))
    }

    @Test
    fun `rejects a zip-slip entry escaping the destination root`(@TempDir dest: Path) {
        val zip = zipOf("../escape.yml" to "pwned")

        assertThrows(ContentValidationException::class.java) { unpacker.unpack(zip, dest) }
    }

    @Test
    fun `rejects an absolute entry name`(@TempDir dest: Path) {
        val zip = zipOf("/etc/passwd" to "pwned")

        assertThrows(ContentValidationException::class.java) { unpacker.unpack(zip, dest) }
    }

    @Test
    fun `rejects when entry count exceeds the limit`(@TempDir dest: Path) {
        val entries = (0..ArchiveUnpacker.MAX_ENTRIES).associate { "file$it.md" to "x" }
        val zip = zipOf(*entries.toList().toTypedArray())

        val ex = assertThrows(ContentValidationException::class.java) { unpacker.unpack(zip, dest) }
        assertTrue(ex.message!!.contains("entr"))
    }

    @Test
    fun `a symlink-looking entry materializes as an inert regular file`(@TempDir dest: Path) {
        val zip = zipOf("link.md" to "../../../etc/passwd")

        unpacker.unpack(zip, dest)

        val written = dest.resolve("link.md")
        assertFalse(Files.isSymbolicLink(written))
        assertEquals("../../../etc/passwd", Files.readString(written))
    }

    @Test
    fun `rejects when cumulative uncompressed size exceeds the total limit`(@TempDir dest: Path) {
        val entryBytes = ByteArray(ArchiveUnpacker.MAX_FILE_BYTES.toInt())
        val entryCount = (ArchiveUnpacker.MAX_TOTAL_BYTES / ArchiveUnpacker.MAX_FILE_BYTES).toInt() + 1
        val zip = zipOfBytes((0 until entryCount).associate { "zeros$it.md" to entryBytes })

        val ex = assertThrows(ContentValidationException::class.java) { unpacker.unpack(zip, dest) }
        assertTrue(ex.message!!.contains("uncompressed size"))
    }

    private fun zipOfBytes(entries: Map<String, ByteArray>): Path {
        val buffer = ByteArrayOutputStream()
        ZipOutputStream(buffer).use { zip ->
            entries.forEach { (name, content) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(content)
                zip.closeEntry()
            }
        }
        val file = Files.createTempFile("archive", ".zip")
        Files.write(file, buffer.toByteArray())
        return file
    }

    private fun zipOf(vararg entries: Pair<String, String>): Path {
        val buffer = ByteArrayOutputStream()
        ZipOutputStream(buffer).use { zip ->
            entries.forEach { (name, content) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray())
                zip.closeEntry()
            }
        }
        val file = Files.createTempFile("archive", ".zip")
        Files.write(file, buffer.toByteArray())
        return file
    }
}
