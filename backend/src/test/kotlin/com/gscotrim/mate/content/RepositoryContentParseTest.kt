package com.gscotrim.mate.content

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Path
import kotlin.io.path.extension
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name

class RepositoryContentParseTest {

    private val parser = ContentParser()

    @Test
    fun `every content manifest in the repository parses`() {
        val contentDirectory = Path.of(REPOSITORY_CONTENT_DIRECTORY)
        assertTrue(contentDirectory.isDirectory(), "expected the repository content directory at $contentDirectory")

        val manifests = contentDirectory.listDirectoryEntries()
            .filter { it.extension in MANIFEST_EXTENSIONS }
            .sortedBy { it.name }

        assertTrue(manifests.isNotEmpty())
        manifests.forEach { manifest -> parser.parse(manifest) }
    }

    private companion object {
        const val REPOSITORY_CONTENT_DIRECTORY = "../content"
        val MANIFEST_EXTENSIONS = setOf("yml", "yaml")
    }
}
