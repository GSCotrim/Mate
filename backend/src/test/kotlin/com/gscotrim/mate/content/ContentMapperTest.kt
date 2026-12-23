package com.gscotrim.mate.content

import com.gscotrim.mate.content.model.ContentBlock
import com.gscotrim.mate.content.model.ContentExercise
import com.gscotrim.mate.content.model.ContentExercisePlaceholder
import com.gscotrim.mate.content.model.ContentLesson
import com.gscotrim.mate.content.model.ContentManifest
import com.gscotrim.mate.content.model.ContentOption
import com.gscotrim.mate.content.model.ContentSource
import com.gscotrim.mate.content.model.ContentSubject
import com.gscotrim.mate.content.model.ContentTopic
import com.gscotrim.mate.content.model.ContentTrack
import com.gscotrim.mate.lesson.infrastructure.InteractiveSpecJson
import com.gscotrim.mate.lesson.model.InteractiveSpecSamples
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ContentMapperTest {

    private val mapper = ContentMapper()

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
                        tags = listOf("algebra", "intro"),
                        summary = listOf("Learn the basics", "Practice problems"),
                        blocks = blocks.toList()
                    )
                )
            )
        )
    )

    private fun manifestWithContentBlocks(vararg keys: String): ContentManifest =
        manifestWithBlocks(*keys.map { ContentBlock(key = it, type = "content", markdown = "md-$it") }.toTypedArray())

    private fun manifestWithExerciseBlocks(vararg keys: String): ContentManifest =
        manifestWithBlocks(*keys.map {
            ContentBlock(key = it, type = "exercise", exercise = sampleExercise())
        }.toTypedArray())

    private fun sampleExercise() = ContentExercise(
        type = "multiple_choice",
        prompt = "Pick one",
        difficulty = "easy",
        options = listOf(
            ContentOption(text = "A", correct = true, feedback = "Yes"),
            ContentOption(text = "B", correct = false, feedback = "No")
        )
    )

    private fun mcBlock(topicSlug: String? = "funcao-quadratica") = ContentBlock(
        key = "mc",
        type = "exercise",
        exercise = ContentExercise(
            type = "multiple_choice",
            prompt = "Pick one",
            difficulty = "easy",
            topic = topicSlug,
            options = listOf(
                ContentOption(text = "A", correct = true, feedback = "Yes"),
                ContentOption(text = "B", correct = false, feedback = "No")
            )
        )
    )

    private fun writtenBlock(topicSlug: String? = null) = ContentBlock(
        key = "written",
        type = "exercise",
        exercise = ContentExercise(
            type = "written",
            prompt = "Answer this",
            difficulty = "medium",
            topic = topicSlug,
            correctAnswer = "42"
        )
    )

    private fun contentBlock(markdown: String? = "# Hello") = ContentBlock(
        key = "content",
        type = "content",
        markdown = markdown
    )

    @Test
    fun `map produces subject with deterministic id`() {
        val manifest = manifestWithBlocks(contentBlock())
        val tree = mapper.map(manifest)

        assertEquals(ContentIds.subject("mat"), tree.subject.id)
        assertEquals("Matemática", tree.subject.name)
    }

    @Test
    fun `map produces topics with deterministic ids and parent_id resolved`() {
        val manifest = manifestWithBlocks(contentBlock())
        val tree = mapper.map(manifest)

        assertEquals(2, tree.topics.size)
        val funcoes = tree.topics[0]
        assertEquals(ContentIds.topic("mat", "funcoes"), funcoes.id)
        assertEquals(ContentIds.subject("mat"), funcoes.subjectId)
        assertNull(funcoes.parentId)
        assertEquals(0, funcoes.orderIndex)

        val quadratica = tree.topics[1]
        assertEquals(ContentIds.topic("mat", "funcao-quadratica"), quadratica.id)
        assertEquals(ContentIds.topic("mat", "funcoes"), quadratica.parentId)
        assertEquals(1, quadratica.orderIndex)
    }

    @Test
    fun `map produces track with deterministic id and subject_id`() {
        val manifest = manifestWithBlocks(contentBlock())
        val tree = mapper.map(manifest)

        assertEquals(1, tree.tracks.size)
        val track = tree.tracks[0]
        assertEquals(ContentIds.track("mat", "track1"), track.id)
        assertEquals(ContentIds.subject("mat"), track.subjectId)
        assertEquals("Track 1", track.title)
        assertEquals(0, track.orderIndex)
    }

    @Test
    fun `map produces lesson with deterministic id and track_id`() {
        val manifest = manifestWithBlocks(contentBlock())
        val tree = mapper.map(manifest)

        assertEquals(1, tree.lessons.size)
        val lesson = tree.lessons[0]
        val expectedLessonId = ContentIds.lesson("mat", "track1", "lesson1")
        assertEquals(expectedLessonId, lesson.id)
        assertEquals(ContentIds.track("mat", "track1"), lesson.trackId)
        assertEquals("Lesson 1", lesson.title)
        assertEquals(0, lesson.orderIndex)
    }

    @Test
    fun `map carries lesson tags and summary onto the lesson jpa`() {
        val manifest = manifestWithBlocks(contentBlock())
        val tree = mapper.map(manifest)

        val lesson = tree.lessons[0]
        assertEquals(listOf("algebra", "intro"), lesson.tags)
        assertEquals(listOf("Learn the basics", "Practice problems"), lesson.summary)
    }

    @Test
    fun `map content block sets type CONTENT and markdown, no exerciseId`() {
        val manifest = manifestWithBlocks(contentBlock("# Title"))
        val tree = mapper.map(manifest)

        assertEquals(1, tree.blocks.size)
        val block = tree.blocks[0]
        assertEquals("CONTENT", block.type)
        assertEquals("# Title", block.contentMarkdown)
        assertNull(block.exerciseId)
        assertEquals(0, block.orderIndex)
    }

    @Test
    fun `map exercise block sets type EXERCISE and exerciseId, no markdown`() {
        val manifest = manifestWithBlocks(mcBlock())
        val tree = mapper.map(manifest)

        assertEquals(1, tree.blocks.size)
        val block = tree.blocks[0]
        assertEquals("EXERCISE", block.type)
        assertNull(block.contentMarkdown)
        assertNotNull(block.exerciseId)
    }

    @Test
    fun `map MC exercise resolves topic slug to deterministic topic id`() {
        val manifest = manifestWithBlocks(mcBlock(topicSlug = "funcao-quadratica"))
        val tree = mapper.map(manifest)

        val exercise = tree.exercises[0]
        assertEquals(ContentIds.topic("mat", "funcao-quadratica"), exercise.topicId)
        assertEquals("MULTIPLE_CHOICE", exercise.type)
        assertEquals("EASY", exercise.difficulty)
    }

    @Test
    fun `map exercise with no topic slug sets null topicId`() {
        val manifest = manifestWithBlocks(writtenBlock(topicSlug = null))
        val tree = mapper.map(manifest)

        val exercise = tree.exercises[0]
        assertNull(exercise.topicId)
    }

    @Test
    fun `map exercise with source populates source fields`() {
        val block = ContentBlock(
            key = "src",
            type = "exercise",
            exercise = ContentExercise(
                type = "multiple_choice",
                prompt = "Q",
                difficulty = "hard",
                source = ContentSource(exam = "ENEM", year = 2022, ref = "Q1"),
                options = listOf(
                    ContentOption(text = "A", correct = true),
                    ContentOption(text = "B", correct = false)
                )
            )
        )
        val manifest = manifestWithBlocks(block)
        val tree = mapper.map(manifest)

        val exercise = tree.exercises[0]
        assertEquals("ENEM", exercise.sourceExam)
        assertEquals(2022, exercise.sourceYear)
        assertEquals("Q1", exercise.sourceRef)
        assertEquals("HARD", exercise.difficulty)
    }

    @Test
    fun `map produces options with correct order_index and deterministic ids`() {
        val manifest = manifestWithBlocks(mcBlock())
        val tree = mapper.map(manifest)

        assertEquals(2, tree.options.size)
        val opt0 = tree.options[0]
        assertEquals(0, opt0.orderIndex)
        assertEquals(true, opt0.isCorrect)
        val opt1 = tree.options[1]
        assertEquals(1, opt1.orderIndex)
        assertEquals(false, opt1.isCorrect)
    }

    @Test
    fun `map written exercise has correctAnswer`() {
        val manifest = manifestWithBlocks(writtenBlock())
        val tree = mapper.map(manifest)

        val exercise = tree.exercises[0]
        assertEquals("WRITTEN", exercise.type)
        assertEquals("42", exercise.correctAnswer)
    }

    @Test
    fun `map exercise_placeholder block sets type EXERCISE_PLACEHOLDER with no exercise or options`() {
        val block = ContentBlock(
            key = "ph",
            type = "exercise_placeholder",
            placeholder = ContentExercisePlaceholder(
                topic = "funcao-quadratica",
                difficulty = "medium",
                skill = "Aplicar Bhaskara",
                suggestedSources = listOf("ENEM")
            )
        )
        val manifest = manifestWithBlocks(block)
        val tree = mapper.map(manifest)

        assertEquals(1, tree.blocks.size)
        val mappedBlock = tree.blocks[0]
        assertEquals("EXERCISE_PLACEHOLDER", mappedBlock.type)
        assertNull(mappedBlock.contentMarkdown)
        assertNull(mappedBlock.exerciseId)
        assertEquals(0, mappedBlock.orderIndex)

        assertEquals(0, tree.exercises.size)
        assertEquals(0, tree.options.size)
    }

    @Test
    fun `block id is random and order index is the list position`() {
        val tree = ContentMapper().map(manifestWithContentBlocks("intro", "body"))
        val first = tree.blocks.single { it.blockKey == "intro" }
        val second = tree.blocks.single { it.blockKey == "body" }
        assertEquals(0, first.orderIndex)
        assertEquals(1, second.orderIndex)
        assertNotEquals(first.id, second.id)
    }

    @Test
    fun `child ids are stable when blocks are reordered`() {
        val a = ContentMapper().map(manifestWithExerciseBlocks("q1", "q2"))
        val b = ContentMapper().map(manifestWithExerciseBlocks("q2", "q1"))
        assertEquals(a.exercises.map { it.id }.toSet(), b.exercises.map { it.id }.toSet())
    }

    @Test
    fun `map interactive block sets type INTERACTIVE with the encoded spec and no other payload`() {
        val spec = InteractiveSpecSamples.slopeExplorer()
        val manifest = manifestWithBlocks(ContentBlock(key = "i1", type = "interactive", interactive = spec))

        val tree = mapper.map(manifest)

        assertEquals(1, tree.blocks.size)
        val mappedBlock = tree.blocks[0]
        assertEquals("INTERACTIVE", mappedBlock.type)
        assertEquals("i1", mappedBlock.blockKey)
        assertEquals(InteractiveSpecJson.encode(spec), mappedBlock.interactiveSpec)
        assertNull(mappedBlock.contentMarkdown)
        assertNull(mappedBlock.exerciseId)
        assertEquals(0, tree.exercises.size)
        assertEquals(0, tree.options.size)
    }

    @Test
    fun `map leaves interactiveSpec null on a content block`() {
        val tree = mapper.map(manifestWithContentBlocks("c1"))

        assertNull(tree.blocks[0].interactiveSpec)
    }
}
