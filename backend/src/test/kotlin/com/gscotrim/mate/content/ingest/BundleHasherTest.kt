package com.gscotrim.mate.content.ingest

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class BundleHasherTest {

    private val hasher = BundleHasher()

    @Test
    fun `hash is stable across repeated runs and starts with sha256 prefix`(@TempDir dir: Path) {
        writeFile(dir, "a.yml", "subject: maths")
        writeFile(dir, "sub/b.md", "# hello")

        val first = hasher.hash(dir)
        val second = hasher.hash(dir)

        assertEquals(first, second)
        assertTrue(first.startsWith("sha256:"))
    }

    @Test
    fun `hash ignores files outside the allowlist`(@TempDir dir: Path) {
        writeFile(dir, "a.yml", "subject: maths")
        val before = hasher.hash(dir)

        writeFile(dir, "stray.txt", "junk")
        writeFile(dir, "image.png", "binary")

        assertEquals(before, hasher.hash(dir))
    }

    @Test
    fun `length framing defeats the boundary-shift collision`(@TempDir dirA: Path) {
        writeBytes(dirA, FIRST_PATH, "b.md".toByteArray(Charsets.UTF_8) + NULL_BYTE + "Q".toByteArray(Charsets.UTF_8))
        writeBytes(dirA, SECOND_PATH, ByteArray(0))
        val one = hasher.hash(dirA)

        val dirB = Files.createTempDirectory("hash-b")
        writeBytes(dirB, FIRST_PATH, ByteArray(0))
        writeBytes(dirB, SECOND_PATH, "Q".toByteArray(Charsets.UTF_8) + "b.md".toByteArray(Charsets.UTF_8) + NULL_BYTE)

        assertNotEquals(one, hasher.hash(dirB))
    }

    @Test
    fun `hash is independent of discovery order`(@TempDir dir: Path) {
        writeFile(dir, "z.yml", "1")
        writeFile(dir, "a.yml", "2")
        val expected = hasher.hash(dir)

        val other = Files.createTempDirectory("hash-order")
        writeFile(other, "a.yml", "2")
        writeFile(other, "z.yml", "1")

        assertEquals(expected, hasher.hash(other))
    }

    private fun writeFile(root: Path, relative: String, content: String) {
        val target = root.resolve(relative)
        Files.createDirectories(target.parent)
        Files.writeString(target, content)
    }

    private fun writeBytes(root: Path, relative: String, content: ByteArray) {
        val target = root.resolve(relative)
        Files.createDirectories(target.parent)
        Files.write(target, content)
    }

    companion object {
        private const val FIRST_PATH = "a.md"
        private const val SECOND_PATH = "b.md"
        private val NULL_BYTE = byteArrayOf(0x00)
    }
}
