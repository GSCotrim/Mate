package com.gscotrim.mate.lesson.infrastructure

import com.gscotrim.mate.lesson.model.BlockType
import com.gscotrim.mate.lesson.model.ExerciseType
import com.gscotrim.mate.lesson.model.InteractiveSpecSamples
import com.gscotrim.mate.lesson.model.Lesson
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoMoreInteractions
import org.mockito.kotlin.whenever
import java.util.Optional
import java.util.UUID

class LessonRepositoryImplTest {

    private val lessonJpaRepository = mock<LessonJpaRepository>()
    private val lessonBlockJpaRepository = mock<LessonBlockJpaRepository>()
    private val exerciseJpaRepository = mock<ExerciseJpaRepository>()
    private val exerciseOptionJpaRepository = mock<ExerciseOptionJpaRepository>()
    private val repository = LessonRepositoryImpl(
        lessonJpaRepository,
        lessonBlockJpaRepository,
        exerciseJpaRepository,
        exerciseOptionJpaRepository
    )

    @Test
    fun `findSummariesByTrackOrdered maps lessons and computes exerciseCount and estimatedMinutes from block counts`() {
        val trackId = UUID.randomUUID()
        val id1 = UUID.randomUUID()
        val id2 = UUID.randomUUID()
        val jpa1 = LessonJpa(id = id1, trackId = trackId, title = "Intro", description = "Basics", orderIndex = 1)
        val jpa2 = LessonJpa(id = id2, trackId = trackId, title = "Advanced", description = null, orderIndex = 2)
        whenever(lessonJpaRepository.findAllByTrackIdOrderByOrderIndexAsc(trackId)).thenReturn(listOf(jpa1, jpa2))
        whenever(lessonBlockJpaRepository.countBlocksByTypeForLessons(listOf(id1, id2))).thenReturn(
            listOf(
                blockTypeCount(id1, BlockType.CONTENT, 2),
                blockTypeCount(id1, BlockType.EXERCISE, 5),
                blockTypeCount(id1, BlockType.EXERCISE_PLACEHOLDER, 3),
                blockTypeCount(id2, BlockType.CONTENT, 2),
            )
        )

        val result = repository.findSummariesByTrackOrdered(trackId)

        verify(lessonJpaRepository).findAllByTrackIdOrderByOrderIndexAsc(trackId)
        assertEquals(2, result.size)
        assertEquals(
            Lesson(id = id1, trackId = trackId, title = "Intro", description = "Basics", orderIndex = 1, exerciseCount = 5, estimatedMinutes = 12),
            result[0]
        )
        assertEquals(
            Lesson(id = id2, trackId = trackId, title = "Advanced", description = null, orderIndex = 2, exerciseCount = 0, estimatedMinutes = 4),
            result[1]
        )
    }

    @Test
    fun `findSummariesByTrackOrdered estimates at least one minute when a lesson has no blocks`() {
        val trackId = UUID.randomUUID()
        val id1 = UUID.randomUUID()
        val jpa1 = LessonJpa(id = id1, trackId = trackId, title = "Empty", description = null, orderIndex = 1)
        whenever(lessonJpaRepository.findAllByTrackIdOrderByOrderIndexAsc(trackId)).thenReturn(listOf(jpa1))
        whenever(lessonBlockJpaRepository.countBlocksByTypeForLessons(listOf(id1))).thenReturn(emptyList())

        val result = repository.findSummariesByTrackOrdered(trackId)

        assertEquals(0, result[0].exerciseCount)
        assertEquals(1, result[0].estimatedMinutes)
    }

    @Test
    fun `findSummariesByTrackOrdered returns empty list when track has no lessons`() {
        val trackId = UUID.randomUUID()
        whenever(lessonJpaRepository.findAllByTrackIdOrderByOrderIndexAsc(trackId)).thenReturn(emptyList())

        val result = repository.findSummariesByTrackOrdered(trackId)

        assertEquals(emptyList<Lesson>(), result)
    }

    @Test
    fun `findSummariesByTrackOrdered preserves order returned by JpaRepository`() {
        val trackId = UUID.randomUUID()
        val id1 = UUID.randomUUID()
        val id2 = UUID.randomUUID()
        val id3 = UUID.randomUUID()
        val jpa1 = LessonJpa(id = id1, trackId = trackId, title = "A", description = null, orderIndex = 10)
        val jpa2 = LessonJpa(id = id2, trackId = trackId, title = "B", description = "desc", orderIndex = 20)
        val jpa3 = LessonJpa(id = id3, trackId = trackId, title = "C", description = null, orderIndex = 30)
        whenever(lessonJpaRepository.findAllByTrackIdOrderByOrderIndexAsc(trackId)).thenReturn(listOf(jpa1, jpa2, jpa3))
        whenever(lessonBlockJpaRepository.countBlocksByTypeForLessons(listOf(id1, id2, id3))).thenReturn(emptyList())

        val result = repository.findSummariesByTrackOrdered(trackId)

        assertEquals(listOf(id1, id2, id3), result.map { it.id })
    }

    private fun blockTypeCount(lessonId: UUID, blockType: BlockType, count: Long): LessonBlockTypeCount =
        object : LessonBlockTypeCount {
            override val lessonId: UUID = lessonId
            override val type: String = blockType.name
            override val count: Long = count
        }

    @Test
    fun `findFullLesson returns null when lesson does not exist`() {
        val lessonId = UUID.randomUUID()
        whenever(lessonJpaRepository.findById(lessonId)).thenReturn(Optional.empty())

        val result = repository.findFullLesson(lessonId)

        assertNull(result)
    }

    @Test
    fun `findFullLesson assembles full lesson with content block, MC exercise block, and WRITTEN exercise block in order`() {
        val lessonId = UUID.randomUUID()
        val trackId = UUID.randomUUID()
        val contentBlockId = UUID.randomUUID()
        val mcBlockId = UUID.randomUUID()
        val writtenBlockId = UUID.randomUUID()
        val mcExerciseId = UUID.randomUUID()
        val writtenExerciseId = UUID.randomUUID()
        val option1Id = UUID.randomUUID()
        val option2Id = UUID.randomUUID()

        val lessonJpa = LessonJpa(id = lessonId, trackId = trackId, title = "Test Lesson", description = "A test lesson", orderIndex = 1)
        val contentBlock = LessonBlockJpa(id = contentBlockId, lessonId = lessonId, blockKey = "b1", orderIndex = 1, type = "CONTENT", contentMarkdown = "# Hello", exerciseId = null)
        val mcBlock = LessonBlockJpa(id = mcBlockId, lessonId = lessonId, blockKey = "b2", orderIndex = 2, type = "EXERCISE", contentMarkdown = null, exerciseId = mcExerciseId)
        val writtenBlock = LessonBlockJpa(id = writtenBlockId, lessonId = lessonId, blockKey = "b3", orderIndex = 3, type = "EXERCISE", contentMarkdown = null, exerciseId = writtenExerciseId)

        val mcExercise = ExerciseJpa(id = mcExerciseId, type = "MULTIPLE_CHOICE", prompt = "Pick one", difficulty = "EASY", topicId = null, sourceExam = null, sourceYear = null, sourceRef = null, explanation = "Because A", correctAnswer = null)
        val writtenExercise = ExerciseJpa(id = writtenExerciseId, type = "WRITTEN", prompt = "Explain", difficulty = "MEDIUM", topicId = null, sourceExam = null, sourceYear = null, sourceRef = null, explanation = null, correctAnswer = "Answer text")

        val option1 = ExerciseOptionJpa(id = option1Id, exerciseId = mcExerciseId, orderIndex = 1, text = "Option A", isCorrect = true, feedback = "Well done")
        val option2 = ExerciseOptionJpa(id = option2Id, exerciseId = mcExerciseId, orderIndex = 2, text = "Option B", isCorrect = false, feedback = null)

        whenever(lessonJpaRepository.findById(lessonId)).thenReturn(Optional.of(lessonJpa))
        whenever(lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId))
            .thenReturn(listOf(contentBlock, mcBlock, writtenBlock))
        whenever(exerciseJpaRepository.findByIdIn(listOf(mcExerciseId, writtenExerciseId)))
            .thenReturn(listOf(mcExercise, writtenExercise))
        whenever(exerciseOptionJpaRepository.findByExerciseIdInOrderByOrderIndexAsc(listOf(mcExerciseId, writtenExerciseId)))
            .thenReturn(listOf(option1, option2))

        val result = repository.findFullLesson(lessonId)!!

        assertEquals(lessonId, result.id)
        assertEquals("Test Lesson", result.title)
        assertEquals("A test lesson", result.description)
        assertEquals(3, result.blocks.size)

        val block1 = result.blocks[0]
        assertEquals(contentBlockId, block1.id)
        assertEquals(1, block1.orderIndex)
        assertEquals(BlockType.CONTENT, block1.type)
        assertEquals("# Hello", block1.contentMarkdown)
        assertNull(block1.exercise)

        val block2 = result.blocks[1]
        assertEquals(mcBlockId, block2.id)
        assertEquals(2, block2.orderIndex)
        assertEquals(BlockType.EXERCISE, block2.type)
        assertNull(block2.contentMarkdown)
        val mcExDomain = block2.exercise!!
        assertEquals(mcExerciseId, mcExDomain.id)
        assertEquals(ExerciseType.MULTIPLE_CHOICE, mcExDomain.type)
        assertEquals("Pick one", mcExDomain.prompt)
        assertEquals(2, mcExDomain.options.size)
        assertEquals(option1Id, mcExDomain.options[0].id)
        assertEquals(1, mcExDomain.options[0].orderIndex)
        assertEquals("Option A", mcExDomain.options[0].text)
        assertEquals(true, mcExDomain.options[0].isCorrect)
        assertEquals("Well done", mcExDomain.options[0].feedback)
        assertEquals(option2Id, mcExDomain.options[1].id)
        assertEquals(false, mcExDomain.options[1].isCorrect)
        assertNull(mcExDomain.options[1].feedback)
        assertEquals("Because A", mcExDomain.explanation)

        val block3 = result.blocks[2]
        assertEquals(writtenBlockId, block3.id)
        assertEquals(3, block3.orderIndex)
        assertEquals(BlockType.EXERCISE, block3.type)
        val writtenExDomain = block3.exercise!!
        assertEquals(writtenExerciseId, writtenExDomain.id)
        assertEquals(ExerciseType.WRITTEN, writtenExDomain.type)
        assertEquals("Explain", writtenExDomain.prompt)
        assertEquals(emptyList<Any>(), writtenExDomain.options)
        assertEquals("Answer text", writtenExDomain.correctAnswer)
        assertNull(writtenExDomain.explanation)

        verify(exerciseJpaRepository).findByIdIn(listOf(mcExerciseId, writtenExerciseId))
        verify(exerciseOptionJpaRepository).findByExerciseIdInOrderByOrderIndexAsc(listOf(mcExerciseId, writtenExerciseId))
        verifyNoMoreInteractions(exerciseJpaRepository, exerciseOptionJpaRepository)
    }

    @Test
    fun `findFullLesson returns lesson with no blocks when blocks list is empty`() {
        val lessonId = UUID.randomUUID()
        val trackId = UUID.randomUUID()
        val lessonJpa = LessonJpa(id = lessonId, trackId = trackId, title = "Empty Lesson", description = null, orderIndex = 1)

        whenever(lessonJpaRepository.findById(lessonId)).thenReturn(Optional.of(lessonJpa))
        whenever(lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId)).thenReturn(emptyList())

        val result = repository.findFullLesson(lessonId)!!

        assertEquals(lessonId, result.id)
        assertEquals("Empty Lesson", result.title)
        assertEquals(emptyList<Any>(), result.blocks)
    }

    @Test
    fun `existsById delegates to lessonJpaRepository`() {
        val lessonId = UUID.randomUUID()
        whenever(lessonJpaRepository.existsById(lessonId)).thenReturn(true)

        val result = repository.existsById(lessonId)

        verify(lessonJpaRepository).existsById(lessonId)
        assertEquals(true, result)
    }

    @Test
    fun `countByTrackId delegates to lessonJpaRepository`() {
        val trackId = UUID.randomUUID()
        whenever(lessonJpaRepository.countByTrackId(trackId)).thenReturn(4)

        val result = repository.countByTrackId(trackId)

        verify(lessonJpaRepository).countByTrackId(trackId)
        assertEquals(4, result)
    }

    @Test
    fun `totalLessonsByTrackIds returns empty map and skips query for empty input`() {
        val result = repository.totalLessonsByTrackIds(emptyList())

        assertEquals(emptyMap<UUID, Int>(), result)
        verify(lessonJpaRepository, never()).countLessonsByTrackIds(any())
    }

    @Test
    fun `totalLessonsByTrackIds maps projections to counts keyed by trackId`() {
        val trackId1 = UUID.randomUUID()
        val trackId2 = UUID.randomUUID()
        whenever(lessonJpaRepository.countLessonsByTrackIds(listOf(trackId1, trackId2))).thenReturn(
            listOf(lessonTrackCount(trackId1, 3), lessonTrackCount(trackId2, 1))
        )

        val result = repository.totalLessonsByTrackIds(listOf(trackId1, trackId2))

        verify(lessonJpaRepository).countLessonsByTrackIds(listOf(trackId1, trackId2))
        assertEquals(mapOf(trackId1 to 3, trackId2 to 1), result)
    }

    private fun lessonTrackCount(trackId: UUID, count: Long): LessonTrackCount =
        object : LessonTrackCount {
            override val trackId: UUID = trackId
            override val count: Long = count
        }

    @Test
    fun `findFullLesson decodes the stored interactive spec into the domain block`() {
        val lessonId = UUID.randomUUID()
        val blockId = UUID.randomUUID()
        val spec = InteractiveSpecSamples.slopeExplorer()
        val lessonJpa = LessonJpa(id = lessonId, trackId = UUID.randomUUID(), title = "Afim", description = null, orderIndex = 1)
        val interactiveBlock = LessonBlockJpa(
            id = blockId,
            lessonId = lessonId,
            blockKey = "i1",
            orderIndex = 0,
            type = "INTERACTIVE",
            contentMarkdown = null,
            exerciseId = null,
            interactiveSpec = InteractiveSpecJson.encode(spec)
        )
        whenever(lessonJpaRepository.findById(lessonId)).thenReturn(Optional.of(lessonJpa))
        whenever(lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId))
            .thenReturn(listOf(interactiveBlock))

        val block = repository.findFullLesson(lessonId)!!.blocks.single()

        assertEquals(blockId, block.id)
        assertEquals(BlockType.INTERACTIVE, block.type)
        assertEquals(spec, block.interactive)
        assertNull(block.contentMarkdown)
        assertNull(block.exercise)
    }

    @Test
    fun `toLessonBlock leaves interactive null when the row has no spec`() {
        val contentBlock = LessonBlockJpa(
            id = UUID.randomUUID(),
            lessonId = UUID.randomUUID(),
            blockKey = "c1",
            orderIndex = 0,
            type = "CONTENT",
            contentMarkdown = "# Hello",
            exerciseId = null
        )

        assertNull(contentBlock.toLessonBlock(null).interactive)
    }
}
