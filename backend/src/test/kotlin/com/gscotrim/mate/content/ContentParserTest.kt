package com.gscotrim.mate.content

import com.fasterxml.jackson.core.JsonProcessingException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Path

class ContentParserTest {

    private val parser = ContentParser()

    @TempDir
    lateinit var rootDir: File

    private val yaml = ContentParserTest::class.java
        .getResourceAsStream("/content/matematica.yml")!!
        .readBytes()

    private fun resourcePath(name: String): Path =
        Path.of(ContentParserTest::class.java.getResource("/content/$name")!!.toURI())

    @Test
    fun `parse with Path resolves markdownFile relative to yaml directory`() {
        val yamlPath = resourcePath("quimica.yml")
        val manifest = parser.parse(yamlPath)

        val block = manifest.tracks[0].lessons[0].blocks[0]
        assertEquals("content", block.type)
        assertNotNull(block.markdown)
        assertTrue(block.markdown!!.contains("Estrutura Atômica"))
        assertNull(block.markdownFile)
    }

    @Test
    fun `parse with Path inline markdown still works`() {
        val yamlPath = resourcePath("matematica.yml")
        val manifest = parser.parse(yamlPath)

        val block = manifest.tracks[0].lessons[0].blocks[0]
        assertEquals("content", block.type)
        assertNotNull(block.markdown)
        assertTrue(block.markdown!!.contains("Função Quadrática"))
    }

    @Test
    fun `parse throws ContentValidationException when block has both markdown and markdownFile`() {
        val yaml = """
            subject:
              slug: test
              name: Test
            tracks:
              - slug: t1
                title: T1
                lessons:
                  - slug: l1
                    title: L1
                    blocks:
                      - key: both
                        type: content
                        markdown: "inline"
                        markdownFile: some.md
        """.trimIndent().toByteArray()

        assertThrows<ContentValidationException> { parser.parse(yaml) }
    }

    @Test
    fun `parse throws ContentValidationException when content block has neither markdown nor markdownFile`() {
        val yaml = """
            subject:
              slug: test
              name: Test
            tracks:
              - slug: t1
                title: T1
                lessons:
                  - slug: l1
                    title: L1
                    blocks:
                      - key: neither
                        type: content
        """.trimIndent().toByteArray()

        assertThrows<ContentValidationException> { parser.parse(yaml) }
    }

    @Test
    fun `parse with Path throws ContentValidationException when markdownFile target does not exist`() {
        val yaml = """
            subject:
              slug: test
              name: Test
            tracks:
              - slug: t1
                title: T1
                lessons:
                  - slug: l1
                    title: L1
                    blocks:
                      - key: missing-file
                        type: content
                        markdownFile: nonexistent.md
        """.trimIndent()

        val yamlFile = rootDir.resolve("test.yml")
        yamlFile.writeText(yaml)

        assertThrows<ContentValidationException> { parser.parse(yamlFile.toPath()) }
    }

    @Test
    fun `parse with Path throws ContentValidationException when markdownFile escapes the content directory`() {
        val yaml = """
            subject:
              slug: test
              name: Test
            tracks:
              - slug: t1
                title: T1
                lessons:
                  - slug: l1
                    title: L1
                    blocks:
                      - key: escaping-file
                        type: content
                        markdownFile: ../outside.md
        """.trimIndent()

        val yamlDir = rootDir.resolve("yaml")
        yamlDir.mkdirs()
        rootDir.resolve("outside.md").writeText("# Outside the content directory")
        val yamlFile = yamlDir.resolve("test.yml")
        yamlFile.writeText(yaml)

        assertThrows<ContentValidationException> { parser.parse(yamlFile.toPath()) }
    }

    @Test
    fun `parse returns subject with correct slug and name`() {
        val manifest = parser.parse(yaml)

        assertEquals("matematica", manifest.subject.slug)
        assertEquals("Matemática", manifest.subject.name)
        assertEquals("Matemática para o ENEM", manifest.subject.description)
    }

    @Test
    fun `parse returns two topics with correct slugs and parent reference`() {
        val manifest = parser.parse(yaml)

        assertEquals(2, manifest.topics.size)
        val funcoes = manifest.topics[0]
        assertEquals("funcoes", funcoes.slug)
        assertEquals("Funções", funcoes.name)
        assertNull(funcoes.parent)

        val quadratica = manifest.topics[1]
        assertEquals("funcao-quadratica", quadratica.slug)
        assertEquals("Função quadrática", quadratica.name)
        assertEquals("funcoes", quadratica.parent)
    }

    @Test
    fun `parse returns one track with one lesson with three blocks`() {
        val manifest = parser.parse(yaml)

        assertEquals(1, manifest.tracks.size)
        val track = manifest.tracks[0]
        assertEquals("funcoes-basicas", track.slug)
        assertEquals("Funções Básicas", track.title)
        assertEquals(1, track.lessons.size)

        val lesson = track.lessons[0]
        assertEquals("intro-funcao-quadratica", lesson.slug)
        assertEquals("Introdução à Função Quadrática", lesson.title)
        assertEquals(3, lesson.blocks.size)
    }

    @Test
    fun `parse returns content block with markdown`() {
        val manifest = parser.parse(yaml)
        val block = manifest.tracks[0].lessons[0].blocks[0]

        assertEquals("content", block.type)
        assertNotNull(block.markdown)
        assertTrue(block.markdown!!.contains("Função Quadrática"))
        assertNull(block.exercise)
    }

    @Test
    fun `parse returns MC exercise block with options and source`() {
        val manifest = parser.parse(yaml)
        val block = manifest.tracks[0].lessons[0].blocks[1]

        assertEquals("exercise", block.type)
        assertNull(block.markdown)
        val ex = block.exercise!!
        assertEquals("multiple_choice", ex.type)
        assertEquals("Qual é a forma geral da função quadrática?", ex.prompt)
        assertEquals("easy", ex.difficulty)
        assertEquals("funcao-quadratica", ex.topic)
        assertNotNull(ex.source)
        assertEquals("ENEM", ex.source!!.exam)
        assertEquals(2022, ex.source!!.year)
        assertEquals("Q136", ex.source!!.ref)
        assertNotNull(ex.explanation)
        assertEquals(3, ex.options.size)

        val correctOption = ex.options[0]
        assertEquals("f(x) = ax² + bx + c", correctOption.text)
        assertTrue(correctOption.correct)
        assertEquals("Correto! Essa é a forma geral.", correctOption.feedback)

        val wrongOption = ex.options[1]
        assertEquals("f(x) = ax + b", wrongOption.text)
        assertTrue(!wrongOption.correct)
        assertEquals("Essa é uma função linear, não quadrática.", wrongOption.feedback)
    }

    @Test
    fun `parse reads tags lesson summary and exercise_placeholder block`() {
        val yaml = """
            subject:
              slug: test
              name: Test
            topics:
              - slug: funcoes
                name: Funções
            tracks:
              - slug: t1
                title: T1
                lessons:
                  - slug: l1
                    title: L1
                    tags:
                      - algebra
                      - revisao
                    summary:
                      - Primeiro ponto
                      - Segundo ponto
                    blocks:
                      - key: intro
                        type: content
                        markdown: "intro"
                      - key: placeholder-quadratica
                        type: exercise_placeholder
                        placeholder:
                          topic: funcoes
                          difficulty: medium
                          tags:
                            - vestibular
                          skill: Resolver equação do segundo grau
                          suggestedSources:
                            - ENEM
                            - FUVEST
        """.trimIndent().toByteArray()

        val manifest = parser.parse(yaml)
        val lesson = manifest.tracks[0].lessons[0]

        assertEquals(listOf("algebra", "revisao"), lesson.tags)
        assertEquals(listOf("Primeiro ponto", "Segundo ponto"), lesson.summary)

        val placeholderBlock = lesson.blocks[1]
        assertEquals("exercise_placeholder", placeholderBlock.type)
        assertNull(placeholderBlock.exercise)
        val placeholder = placeholderBlock.placeholder!!
        assertEquals("funcoes", placeholder.topic)
        assertEquals("medium", placeholder.difficulty)
        assertEquals(listOf("vestibular"), placeholder.tags)
        assertEquals("Resolver equação do segundo grau", placeholder.skill)
        assertEquals(listOf("ENEM", "FUVEST"), placeholder.suggestedSources)
    }

    @Test
    fun `parse throws when exercise_placeholder block is missing placeholder`() {
        val yaml = """
            subject:
              slug: test
              name: Test
            tracks:
              - slug: t1
                title: T1
                lessons:
                  - slug: l1
                    title: L1
                    blocks:
                      - key: placeholder-no-config
                        type: exercise_placeholder
        """.trimIndent().toByteArray()

        assertThrows<ContentValidationException> { parser.parse(yaml) }
    }

    @Test
    fun `parse throws ContentValidationException when block key is missing`() {
        val yaml = """
            subject:
              slug: test
              name: Test
            tracks:
              - slug: t1
                title: T1
                lessons:
                  - slug: l1
                    title: L1
                    blocks:
                      - type: content
                        markdown: "intro"
        """.trimIndent().toByteArray()

        val exception = assertThrows<ContentValidationException> { parser.parse(yaml) }
        assertTrue(exception.message!!.contains("l1"))
    }

    @Test
    fun `parse throws ContentValidationException when block key is duplicated within a lesson`() {
        val yaml = """
            subject:
              slug: test
              name: Test
            tracks:
              - slug: t1
                title: T1
                lessons:
                  - slug: l1
                    title: L1
                    blocks:
                      - key: dup
                        type: content
                        markdown: "first"
                      - key: dup
                        type: content
                        markdown: "second"
        """.trimIndent().toByteArray()

        val exception = assertThrows<ContentValidationException> { parser.parse(yaml) }
        assertTrue(exception.message!!.contains("l1"))
        assertTrue(exception.message!!.contains("dup"))
    }

    @Test
    fun `parse throws ContentValidationException when block key contains a slash`() {
        val yaml = """
            subject:
              slug: test
              name: Test
            tracks:
              - slug: t1
                title: T1
                lessons:
                  - slug: l1
                    title: L1
                    blocks:
                      - key: "a/b"
                        type: content
                        markdown: "intro"
        """.trimIndent().toByteArray()

        val exception = assertThrows<ContentValidationException> { parser.parse(yaml) }
        assertTrue(exception.message!!.contains("l1"))
        assertTrue(exception.message!!.contains("a/b"))
    }

    @Test
    fun `parse throws ContentValidationException when block key contains a hash`() {
        val yaml = """
            subject:
              slug: test
              name: Test
            tracks:
              - slug: t1
                title: T1
                lessons:
                  - slug: l1
                    title: L1
                    blocks:
                      - key: "a#0"
                        type: content
                        markdown: "intro"
        """.trimIndent().toByteArray()

        val exception = assertThrows<ContentValidationException> { parser.parse(yaml) }
        assertTrue(exception.message!!.contains("l1"))
        assertTrue(exception.message!!.contains("a#0"))
    }

    @Test
    fun `parse returns WRITTEN exercise block with correctAnswer`() {
        val manifest = parser.parse(yaml)
        val block = manifest.tracks[0].lessons[0].blocks[2]

        assertEquals("exercise", block.type)
        val ex = block.exercise!!
        assertEquals("written", ex.type)
        assertEquals("medium", ex.difficulty)
        assertEquals("2", ex.correctAnswer)
        assertNotNull(ex.explanation)
        assertNull(ex.topic)
        assertTrue(ex.options.isEmpty())
    }

    private fun manifestYaml(blockYaml: String): ByteArray {
        val header = """
            subject:
              slug: test
              name: Test
            tracks:
              - slug: t1
                title: T1
                lessons:
                  - slug: l1
                    title: L1
                    blocks:
        """.trimIndent()
        return (header + "\n" + blockYaml.trimIndent().prependIndent(BLOCK_INDENT) + "\n").toByteArray()
    }

    private fun structuralFailure(blockYaml: String): ContentValidationException {
        val exception = assertThrows<ContentValidationException> { parser.parse(manifestYaml(blockYaml)) }
        assertTrue(exception.message!!.startsWith("Invalid content YAML: "), exception.message)
        assertTrue(exception.cause is JsonProcessingException)
        return exception
    }

    @Test
    fun `a missing required field on an existing block type is a ContentValidationException`() {
        val blockYaml = """
            - key: c1
              markdown: "no type"
        """

        assertTrue(structuralFailure(blockYaml).message!!.contains("type"))
    }

    @Test
    fun `a YAML syntax error is a ContentValidationException from both parse overloads`() {
        val brokenYaml = "subject:\n  slug: test\n  name: Test\ntracks:\n  - slug: t1\n      lessons: ["
        val file = File(rootDir, "broken.yml").apply { writeText(brokenYaml) }

        val fromBytes = assertThrows<ContentValidationException> { parser.parse(brokenYaml.toByteArray()) }
        val fromPath = assertThrows<ContentValidationException> { parser.parse(file.toPath()) }

        assertTrue(fromBytes.message!!.startsWith("Invalid content YAML: "))
        assertTrue(fromBytes.cause is JsonProcessingException)
        assertTrue(fromPath.message!!.startsWith("Invalid content YAML: "))
        assertTrue(fromPath.cause is JsonProcessingException)
    }

    @Test
    fun `a repeated key on an existing block type is a structural error`() {
        val blockYaml = """
            - key: c1
              type: content
              markdown: "first"
              markdown: "second"
        """

        assertTrue(structuralFailure(blockYaml).message!!.contains("Duplicate field 'markdown'"))
    }

    private companion object {
        const val BLOCK_INDENT = "          "
    }
}
