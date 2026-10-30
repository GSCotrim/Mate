package com.gscotrim.mate.content.ingest

import org.springframework.stereotype.Component
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import kotlin.io.path.extension
import kotlin.io.path.isRegularFile

@Component
class BundleHasher {

    fun hash(root: Path): String {
        val normalizedRoot = root.normalize()
        val digest = MessageDigest.getInstance(HASH_ALGORITHM)
        Files.walk(normalizedRoot).use { stream ->
            stream
                .filter { it.isRegularFile() && it.extension.lowercase() in HASHED_EXTENSIONS }
                .map { RelativeEntry(forwardSlashRelativePath(normalizedRoot, it), it) }
                .sorted(compareBy { it.relativePath })
                .forEach { entry -> digest.consume(entry) }
        }
        return HASH_PREFIX + digest.digest().toHex()
    }

    private fun MessageDigest.consume(entry: RelativeEntry) {
        val bytes = Files.readAllBytes(entry.path)
        update(entry.relativePath.toByteArray(Charsets.UTF_8))
        update(PATH_TERMINATOR)
        update(ByteBuffer.allocate(Long.SIZE_BYTES).putLong(bytes.size.toLong()).array())
        update(bytes)
    }

    private fun forwardSlashRelativePath(root: Path, file: Path): String =
        root.relativize(file).toString().replace('\\', '/')

    private fun ByteArray.toHex(): String =
        joinToString("") { "%02x".format(it) }

    private data class RelativeEntry(
        val relativePath: String,
        val path: Path
    )

    companion object {
        private const val HASH_ALGORITHM = "SHA-256"
        private const val HASH_PREFIX = "sha256:"
        private const val PATH_TERMINATOR = 0x00.toByte()
        private val HASHED_EXTENSIONS = setOf("yml", "yaml", "md")
    }
}
