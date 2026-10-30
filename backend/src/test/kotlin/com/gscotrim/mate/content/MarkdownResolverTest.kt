package com.gscotrim.mate.content

import com.gscotrim.mate.content.model.ContentBlock
import com.gscotrim.mate.content.model.ContentLesson
import com.gscotrim.mate.content.model.ContentManifest
import com.gscotrim.mate.content.model.ContentSubject
import com.gscotrim.mate.content.model.ContentTrack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.File

class MarkdownResolverTest {

    private val resolver = MarkdownResolver()

    @TempDir
    lateinit var rootDir: File

    private fun manifestWithMarkdownFile(markdownFile: String): ContentManifest = ContentManifest(
        subject = ContentSubject(slug = "mat", name = "Matemática"),
        tracks = listOf(
            ContentTrack(
                slug = "track1",
                title = "Track 1",
                lessons = listOf(
                    ContentLesson(
                        slug = "lesson1",
                        title = "Lesson 1",
                        blocks = listOf(
                            ContentBlock(
                                key = "block1",
                                type = ContentBlock.TYPE_CONTENT,
                                markdownFile = markdownFile
                            )
                        )
                    )
                )
            )
        )
    )

    @Test
    fun `resolve inlines markdown from a file inside the content directory`() {
        val yamlDir = rootDir.resolve("yaml")
        yamlDir.mkdirs()
        File(yamlDir, "intro.md").writeText("# Estrutura Atômica")

        val manifest = manifestWithMarkdownFile("intro.md")
        val resolved = resolver.resolve(manifest, yamlDir.toPath())

        val block = resolved.tracks[0].lessons[0].blocks[0]
        assertEquals("# Estrutura Atômica", block.markdown)
        assertNull(block.markdownFile)
    }

    @Test
    fun `resolve throws ContentValidationException when markdownFile escapes the content directory`() {
        val yamlDir = rootDir.resolve("yaml")
        yamlDir.mkdirs()
        File(rootDir, "outside.md").writeText("# Outside the content directory")

        val manifest = manifestWithMarkdownFile("../outside.md")

        assertThrows<ContentValidationException> { resolver.resolve(manifest, yamlDir.toPath()) }
    }

    @Test
    fun `resolve throws ContentValidationException when markdownFile is an absolute path`() {
        val yamlDir = rootDir.resolve("yaml")
        yamlDir.mkdirs()
        val outside = File(rootDir, "outside.md")
        outside.writeText("# Outside the content directory")

        val manifest = manifestWithMarkdownFile(outside.absolutePath)

        assertThrows<ContentValidationException> { resolver.resolve(manifest, yamlDir.toPath()) }
    }
}
