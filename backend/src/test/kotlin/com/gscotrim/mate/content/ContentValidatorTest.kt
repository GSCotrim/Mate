package com.gscotrim.mate.content

import com.gscotrim.mate.content.model.ContentBlock
import com.gscotrim.mate.content.model.ContentExercise
import com.gscotrim.mate.content.model.ContentExercisePlaceholder
import com.gscotrim.mate.content.model.ContentLesson
import com.gscotrim.mate.content.model.ContentManifest
import com.gscotrim.mate.content.model.ContentOption
import com.gscotrim.mate.content.model.ContentSubject
import com.gscotrim.mate.content.model.ContentTopic
import com.gscotrim.mate.content.model.ContentTrack
import com.gscotrim.mate.lesson.model.AxisRange
import com.gscotrim.mate.lesson.model.InteractiveSpec
import com.gscotrim.mate.lesson.model.InteractiveSpecSamples
import com.gscotrim.mate.lesson.model.PlotViewport
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ContentValidatorTest {

    private val validator = ContentValidator()

    private fun manifestWithBlocks(vararg blocks: ContentBlock): ContentManifest = ContentManifest(
        subject = ContentSubject(slug = "mat", name = "Matemática"),
        topics = listOf(
            ContentTopic(slug = "funcoes", name = "Funções"),
            ContentTopic(slug = "funcao-quadratica", name = "Função Quadrática", parent = "funcoes")
        ),
        tracks = listOf(
            ContentTrack(
                slug = "track1",
                title = "Track 1",
                lessons = listOf(
                    ContentLesson(
                        slug = "lesson1",
                        title = "Lesson 1",
                        blocks = blocks.toList()
                    )
                )
            )
        )
    )

    @Test
    fun `validate rejects content block with null markdown`() {
        val manifest = manifestWithBlocks(ContentBlock(type = "content", markdown = null))

        assertThrows<ContentValidationException> { validator.validate(manifest) }
    }

    @Test
    fun `validate rejects exercise block with null exercise`() {
        val manifest = manifestWithBlocks(ContentBlock(type = "exercise", exercise = null))

        assertThrows<ContentValidationException> { validator.validate(manifest) }
    }

    @Test
    fun `validate rejects MC exercise with fewer than 2 options`() {
        val block = ContentBlock(
            type = "exercise",
            exercise = ContentExercise(
                type = "multiple_choice",
                prompt = "Q",
                difficulty = "easy",
                options = listOf(ContentOption(text = "A", correct = true))
            )
        )
        val manifest = manifestWithBlocks(block)

        assertThrows<ContentValidationException> { validator.validate(manifest) }
    }

    @Test
    fun `validate rejects MC exercise with no correct option`() {
        val block = ContentBlock(
            type = "exercise",
            exercise = ContentExercise(
                type = "multiple_choice",
                prompt = "Q",
                difficulty = "easy",
                options = listOf(
                    ContentOption(text = "A", correct = false),
                    ContentOption(text = "B", correct = false)
                )
            )
        )
        val manifest = manifestWithBlocks(block)

        assertThrows<ContentValidationException> { validator.validate(manifest) }
    }

    @Test
    fun `validate rejects WRITTEN exercise missing correctAnswer`() {
        val block = ContentBlock(
            type = "exercise",
            exercise = ContentExercise(
                type = "written",
                prompt = "Q",
                difficulty = "easy",
                correctAnswer = null
            )
        )
        val manifest = manifestWithBlocks(block)

        assertThrows<ContentValidationException> { validator.validate(manifest) }
    }

    @Test
    fun `validate rejects unknown exercise type`() {
        val block = ContentBlock(
            type = "exercise",
            exercise = ContentExercise(
                type = "essay",
                prompt = "Q",
                difficulty = "easy"
            )
        )
        val manifest = manifestWithBlocks(block)

        assertThrows<ContentValidationException> { validator.validate(manifest) }
    }

    @Test
    fun `validate rejects unknown block type`() {
        val manifest = manifestWithBlocks(ContentBlock(type = "unknown"))

        assertThrows<ContentValidationException> { validator.validate(manifest) }
    }

    @Test
    fun `validate rejects unknown topic slug on exercise`() {
        val block = ContentBlock(
            type = "exercise",
            exercise = ContentExercise(
                type = "multiple_choice",
                prompt = "Pick one",
                difficulty = "easy",
                topic = "nonexistent-topic",
                options = listOf(
                    ContentOption(text = "A", correct = true),
                    ContentOption(text = "B", correct = false)
                )
            )
        )
        val manifest = manifestWithBlocks(block)

        assertThrows<ContentValidationException> { validator.validate(manifest) }
    }

    @Test
    fun `validate rejects unknown parent topic slug`() {
        val manifest = ContentManifest(
            subject = ContentSubject(slug = "mat", name = "Matemática"),
            topics = listOf(
                ContentTopic(slug = "child", name = "Child", parent = "nonexistent-parent")
            ),
            tracks = emptyList()
        )

        assertThrows<ContentValidationException> { validator.validate(manifest) }
    }

    @Test
    fun `validate rejects exercise_placeholder with undeclared topic`() {
        val block = ContentBlock(
            type = "exercise_placeholder",
            placeholder = ContentExercisePlaceholder(topic = "nonexistent-topic")
        )
        val manifest = manifestWithBlocks(block)

        assertThrows<ContentValidationException> { validator.validate(manifest) }
    }

    @Test
    fun `validate rejects exercise_placeholder block with null placeholder`() {
        val manifest = manifestWithBlocks(ContentBlock(type = "exercise_placeholder", placeholder = null))

        assertThrows<ContentValidationException> { validator.validate(manifest) }
    }

    @Test
    fun `validate accepts valid exercise_placeholder with declared topic`() {
        val block = ContentBlock(
            type = "exercise_placeholder",
            placeholder = ContentExercisePlaceholder(
                topic = "funcoes",
                difficulty = "medium",
                skill = "Resolver função quadrática",
                suggestedSources = listOf("ENEM")
            )
        )
        val manifest = manifestWithBlocks(block)

        validator.validate(manifest)
    }

    @Test
    fun `validate accepts exercise_placeholder with no topic`() {
        val block = ContentBlock(
            type = "exercise_placeholder",
            placeholder = ContentExercisePlaceholder(difficulty = "easy")
        )
        val manifest = manifestWithBlocks(block)

        validator.validate(manifest)
    }

    private fun interactiveBlock(spec: InteractiveSpec? = InteractiveSpecSamples.slopeExplorer()): ContentBlock =
        ContentBlock(key = "i1", type = "interactive", interactive = spec)

    @Test
    fun `validate accepts a valid interactive block in lower and upper case`() {
        validator.validate(manifestWithBlocks(interactiveBlock()))
        validator.validate(manifestWithBlocks(interactiveBlock().copy(type = "INTERACTIVE")))
    }

    @Test
    fun `an interactive block without interactive is rejected`() {
        val manifest = manifestWithBlocks(
            ContentBlock(key = "c1", type = "content", markdown = "# Intro"),
            interactiveBlock(spec = null)
        )

        val exception = assertThrows<ContentValidationException> { validator.validate(manifest) }

        assertEquals("Interactive block at index 1 in lesson 'lesson1' is missing interactive", exception.message)
    }

    @Test
    fun `a block of another type that declares interactive is rejected`() {
        val manifest = manifestWithBlocks(
            ContentBlock(
                key = "c1",
                type = "content",
                markdown = "# Intro",
                interactive = InteractiveSpecSamples.slopeExplorer()
            )
        )

        val exception = assertThrows<ContentValidationException> { validator.validate(manifest) }

        assertEquals(
            "Block of type 'content' at index 0 in lesson 'lesson1' must not declare interactive",
            exception.message
        )
    }

    @Test
    fun `an interactive block that declares another payload is rejected`() {
        val expectedMessage = "Interactive block at index 0 in lesson 'lesson1' must not declare " +
            "markdown, markdownFile, exercise or placeholder"
        val strayPayloads = listOf(
            interactiveBlock().copy(markdown = "# Stray"),
            interactiveBlock().copy(markdownFile = "stray.md"),
            interactiveBlock().copy(exercise = ContentExercise(type = "written", prompt = "Q", difficulty = "easy")),
            interactiveBlock().copy(placeholder = ContentExercisePlaceholder(skill = "practice"))
        )

        strayPayloads.forEach { block ->
            val exception = assertThrows<ContentValidationException> {
                validator.validate(manifestWithBlocks(block))
            }
            assertEquals(expectedMessage, exception.message)
        }
    }

    @Test
    fun `an invalid spec reports lesson slug block index and every violation joined`() {
        val parameters = InteractiveSpecSamples.slopeExplorerParameters()
        val invalidSpec = InteractiveSpec(
            prompt = " ",
            parameters = parameters.copy(viewport = PlotViewport(AxisRange(-6.0, 6.0), AxisRange(6.0, 6.0)))
        )
        val manifest = manifestWithBlocks(
            ContentBlock(key = "c1", type = "content", markdown = "# Intro"),
            interactiveBlock(spec = invalidSpec)
        )

        val exception = assertThrows<ContentValidationException> { validator.validate(manifest) }

        assertEquals(
            "Interactive block at index 1 in lesson 'lesson1' is invalid: " +
                "prompt: must not be blank; parameters.viewport.y: min must be less than max",
            exception.message
        )
    }
}
