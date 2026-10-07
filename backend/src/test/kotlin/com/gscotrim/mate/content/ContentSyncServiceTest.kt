package com.gscotrim.mate.content

import com.gscotrim.mate.content.business.ContentSyncService
import com.gscotrim.mate.content.model.ContentManifest
import com.gscotrim.mate.content.model.ContentSubject
import com.gscotrim.mate.content.repository.ContentSyncRepository
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.nio.file.Path

class ContentSyncServiceTest {

    private val parser: ContentParser = mock()
    private val mapper: ContentMapper = mock()
    private val syncRepository: ContentSyncRepository = mock()
    private val mediaReferenceValidator: MediaReferenceValidator = mock()

    @TempDir
    lateinit var tempDir: Path

    private fun service(dir: String) =
        ContentSyncService(parser, mapper, syncRepository, mediaReferenceValidator, dir)

    private fun minimalManifest() = ContentManifest(
        subject = ContentSubject(slug = "test", name = "Test"),
        topics = emptyList(),
        tracks = emptyList()
    )

    @Test
    fun `syncAll parses maps and syncs each yaml file once`() {
        val file = tempDir.resolve("math.yml").toFile()
        file.writeText("subject: {slug: math, name: Math}")
        val manifest = minimalManifest()
        val tree = ContentTree(
            subject = mock(), topics = emptyList(), tracks = emptyList(),
            lessons = emptyList(), blocks = emptyList(), exercises = emptyList(), options = emptyList()
        )
        whenever(parser.parse(any<Path>())).thenReturn(manifest)
        whenever(mapper.map(manifest)).thenReturn(tree)

        service(tempDir.toString()).syncAll()

        verify(parser, times(1)).parse(any<Path>())
        verify(mapper, times(1)).map(manifest)
        verify(syncRepository, times(1)).sync(tree)
    }

    @Test
    fun `syncAll parses files with uppercase extensions`() {
        val file = tempDir.resolve("MATH.YML").toFile()
        file.writeText("subject: {slug: math, name: Math}")
        val manifest = minimalManifest()
        val tree = ContentTree(
            subject = mock(), topics = emptyList(), tracks = emptyList(),
            lessons = emptyList(), blocks = emptyList(), exercises = emptyList(), options = emptyList()
        )
        whenever(parser.parse(any<Path>())).thenReturn(manifest)
        whenever(mapper.map(manifest)).thenReturn(tree)

        service(tempDir.toString()).syncAll()

        verify(parser, times(1)).parse(any<Path>())
        verify(syncRepository, times(1)).sync(tree)
    }

    @Test
    fun `syncAll processes multiple yaml files`() {
        tempDir.resolve("math.yml").toFile().writeText("subject: {slug: math, name: Math}")
        tempDir.resolve("history.yaml").toFile().writeText("subject: {slug: history, name: History}")
        val manifest = minimalManifest()
        val tree = ContentTree(
            subject = mock(), topics = emptyList(), tracks = emptyList(),
            lessons = emptyList(), blocks = emptyList(), exercises = emptyList(), options = emptyList()
        )
        whenever(parser.parse(any<Path>())).thenReturn(manifest)
        whenever(mapper.map(any())).thenReturn(tree)

        service(tempDir.toString()).syncAll()

        verify(parser, times(2)).parse(any<Path>())
        verify(syncRepository, times(2)).sync(tree)
    }

    @Test
    fun `syncAll surfaces ContentValidationException for a bad file`() {
        val file = tempDir.resolve("bad.yml").toFile()
        file.writeText("subject: {slug: bad, name: Bad}")
        whenever(parser.parse(any<Path>())).thenThrow(ContentValidationException("bad content"))

        assertThrows(ContentValidationException::class.java) {
            service(tempDir.toString()).syncAll()
        }
    }

    @Test
    fun `syncAll throws when content directory does not exist`() {
        val missingDir = tempDir.resolve("missing").toString()

        assertThrows(ContentValidationException::class.java) {
            service(missingDir).syncAll()
        }
        verify(syncRepository, never()).sync(any())
    }

    @Test
    fun `syncAll throws when directory is empty`() {
        assertThrows(ContentValidationException::class.java) {
            service(tempDir.toString()).syncAll()
        }
        verify(syncRepository, never()).sync(any())
    }

    @Test
    fun `syncAll throws when directory contains only non-yaml files`() {
        tempDir.resolve("readme.txt").toFile().writeText("not yaml")
        tempDir.resolve("data.json").toFile().writeText("{}")

        assertThrows(ContentValidationException::class.java) {
            service(tempDir.toString()).syncAll()
        }
        verify(syncRepository, never()).sync(any())
    }

    @Test
    fun `syncAll ignores non-yaml files alongside valid yaml`() {
        tempDir.resolve("readme.txt").toFile().writeText("not yaml")
        tempDir.resolve("math.yml").toFile().writeText("subject: {slug: math, name: Math}")
        val manifest = minimalManifest()
        val tree = ContentTree(
            subject = mock(), topics = emptyList(), tracks = emptyList(),
            lessons = emptyList(), blocks = emptyList(), exercises = emptyList(), options = emptyList()
        )
        whenever(parser.parse(any<Path>())).thenReturn(manifest)
        whenever(mapper.map(manifest)).thenReturn(tree)

        service(tempDir.toString()).syncAll()

        verify(parser, times(1)).parse(any<Path>())
        verify(syncRepository, times(1)).sync(tree)
    }
}
