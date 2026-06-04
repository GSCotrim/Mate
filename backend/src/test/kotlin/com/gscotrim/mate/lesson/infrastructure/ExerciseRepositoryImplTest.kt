package com.gscotrim.mate.lesson.infrastructure

import com.gscotrim.mate.lesson.model.ExerciseType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.util.Optional
import java.util.UUID

class ExerciseRepositoryImplTest {

    private val exerciseJpaRepository = mock<ExerciseJpaRepository>()
    private val exerciseOptionJpaRepository = mock<ExerciseOptionJpaRepository>()
    private val repository = ExerciseRepositoryImpl(exerciseJpaRepository, exerciseOptionJpaRepository)

    @Test
    fun `findById returns MC exercise with ordered options including isCorrect and feedback`() {
        val exerciseId = UUID.randomUUID()
        val option1Id = UUID.randomUUID()
        val option2Id = UUID.randomUUID()

        val exerciseJpa = ExerciseJpa(
            id = exerciseId,
            type = "MULTIPLE_CHOICE",
            prompt = "Which is correct?",
            difficulty = "EASY",
            topicId = null,
            sourceExam = null,
            sourceYear = null,
            sourceRef = null,
            explanation = "Because A is right",
            correctAnswer = null
        )
        val option1 = ExerciseOptionJpa(
            id = option1Id,
            exerciseId = exerciseId,
            orderIndex = 1,
            text = "Option A",
            isCorrect = true,
            feedback = "Great choice!"
        )
        val option2 = ExerciseOptionJpa(
            id = option2Id,
            exerciseId = exerciseId,
            orderIndex = 2,
            text = "Option B",
            isCorrect = false,
            feedback = "Not quite."
        )

        whenever(exerciseJpaRepository.findById(exerciseId)).thenReturn(Optional.of(exerciseJpa))
        whenever(exerciseOptionJpaRepository.findByExerciseIdInOrderByOrderIndexAsc(listOf(exerciseId)))
            .thenReturn(listOf(option1, option2))

        val result = repository.findById(exerciseId)!!

        assertEquals(exerciseId, result.id)
        assertEquals(ExerciseType.MULTIPLE_CHOICE, result.type)
        assertEquals("Which is correct?", result.prompt)
        assertNull(result.correctAnswer)
        assertEquals("Because A is right", result.explanation)
        assertEquals(2, result.options.size)

        assertEquals(option1Id, result.options[0].id)
        assertEquals(1, result.options[0].orderIndex)
        assertEquals("Option A", result.options[0].text)
        assertEquals(true, result.options[0].isCorrect)
        assertEquals("Great choice!", result.options[0].feedback)

        assertEquals(option2Id, result.options[1].id)
        assertEquals(2, result.options[1].orderIndex)
        assertEquals("Option B", result.options[1].text)
        assertEquals(false, result.options[1].isCorrect)
        assertEquals("Not quite.", result.options[1].feedback)
    }

    @Test
    fun `findById returns WRITTEN exercise with empty options and correctAnswer set`() {
        val exerciseId = UUID.randomUUID()

        val exerciseJpa = ExerciseJpa(
            id = exerciseId,
            type = "WRITTEN",
            prompt = "Describe gravity.",
            difficulty = "MEDIUM",
            topicId = null,
            sourceExam = null,
            sourceYear = null,
            sourceRef = null,
            explanation = null,
            correctAnswer = "A force pulling objects together."
        )

        whenever(exerciseJpaRepository.findById(exerciseId)).thenReturn(Optional.of(exerciseJpa))
        whenever(exerciseOptionJpaRepository.findByExerciseIdInOrderByOrderIndexAsc(listOf(exerciseId)))
            .thenReturn(emptyList())

        val result = repository.findById(exerciseId)!!

        assertEquals(exerciseId, result.id)
        assertEquals(ExerciseType.WRITTEN, result.type)
        assertEquals("Describe gravity.", result.prompt)
        assertEquals("A force pulling objects together.", result.correctAnswer)
        assertNull(result.explanation)
        assertEquals(emptyList<Any>(), result.options)
    }

    @Test
    fun `findById returns null when exercise does not exist`() {
        val exerciseId = UUID.randomUUID()
        whenever(exerciseJpaRepository.findById(exerciseId)).thenReturn(Optional.empty())

        val result = repository.findById(exerciseId)

        assertNull(result)
    }
}
