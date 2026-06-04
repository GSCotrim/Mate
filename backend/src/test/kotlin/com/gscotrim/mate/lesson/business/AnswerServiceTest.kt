package com.gscotrim.mate.lesson.business

import com.gscotrim.mate.lesson.model.Exercise
import com.gscotrim.mate.lesson.model.ExerciseOption
import com.gscotrim.mate.lesson.model.ExerciseType
import com.gscotrim.mate.lesson.repository.ExerciseRepository
import com.gscotrim.mate.shared.exceptions.ExerciseNotFoundException
import com.gscotrim.mate.shared.exceptions.InvalidAnswerException
import com.gscotrim.mate.lesson.model.dto.AnswerRequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.util.UUID

class AnswerServiceTest {

    private val exerciseRepository = mock<ExerciseRepository>()
    private val service = AnswerService(exerciseRepository)

    private val exerciseId = UUID.randomUUID()
    private val correctOptionId = UUID.randomUUID()
    private val wrongOptionId = UUID.randomUUID()
    private val unknownOptionId = UUID.randomUUID()

    private val correctOption = ExerciseOption(
        id = correctOptionId,
        orderIndex = 1,
        text = "The right answer",
        isCorrect = true,
        feedback = "Excellent!"
    )
    private val wrongOption = ExerciseOption(
        id = wrongOptionId,
        orderIndex = 2,
        text = "The wrong answer",
        isCorrect = false,
        feedback = "Review the concept."
    )

    private val mcExercise = Exercise(
        id = exerciseId,
        type = ExerciseType.MULTIPLE_CHOICE,
        prompt = "What is correct?",
        options = listOf(correctOption, wrongOption),
        correctAnswer = null,
        explanation = "The explanation for why A is right."
    )

    private val writtenExercise = Exercise(
        id = exerciseId,
        type = ExerciseType.WRITTEN,
        prompt = "Explain addition.",
        options = emptyList(),
        correctAnswer = "Adding two numbers together.",
        explanation = "Addition is the fundamental arithmetic operation."
    )

    @Test
    fun `MC correct option returns correct=true, chosen feedback, and explanation`() {
        whenever(exerciseRepository.findById(exerciseId)).thenReturn(mcExercise)

        val result = service.check(exerciseId, AnswerRequest(optionId = correctOptionId, answer = null))

        assertTrue(result.correct)
        assertEquals("Excellent!", result.feedback)
        assertEquals("The explanation for why A is right.", result.explanation)
    }

    @Test
    fun `MC wrong option returns correct=false, chosen feedback, and null explanation`() {
        whenever(exerciseRepository.findById(exerciseId)).thenReturn(mcExercise)

        val result = service.check(exerciseId, AnswerRequest(optionId = wrongOptionId, answer = null))

        assertFalse(result.correct)
        assertEquals("Review the concept.", result.feedback)
        assertNull(result.explanation)
    }

    @Test
    fun `MC missing optionId throws InvalidAnswerException`() {
        whenever(exerciseRepository.findById(exerciseId)).thenReturn(mcExercise)

        assertThrows<InvalidAnswerException> {
            service.check(exerciseId, AnswerRequest(optionId = null, answer = null))
        }
    }

    @Test
    fun `MC unknown optionId throws InvalidAnswerException`() {
        whenever(exerciseRepository.findById(exerciseId)).thenReturn(mcExercise)

        assertThrows<InvalidAnswerException> {
            service.check(exerciseId, AnswerRequest(optionId = unknownOptionId, answer = null))
        }
    }

    @Test
    fun `WRITTEN correct answer (case insensitive) returns correct=true, null feedback, and explanation`() {
        whenever(exerciseRepository.findById(exerciseId)).thenReturn(writtenExercise)

        val result = service.check(exerciseId, AnswerRequest(optionId = null, answer = "Adding Two Numbers Together."))

        assertTrue(result.correct)
        assertNull(result.feedback)
        assertEquals("Addition is the fundamental arithmetic operation.", result.explanation)
    }

    @Test
    fun `WRITTEN correct answer with extra whitespace returns correct=true`() {
        whenever(exerciseRepository.findById(exerciseId)).thenReturn(writtenExercise)

        val result = service.check(exerciseId, AnswerRequest(optionId = null, answer = "  Adding two numbers together.  "))

        assertTrue(result.correct)
        assertNull(result.feedback)
        assertEquals("Addition is the fundamental arithmetic operation.", result.explanation)
    }

    @Test
    fun `WRITTEN wrong answer returns correct=false, null feedback, and null explanation`() {
        whenever(exerciseRepository.findById(exerciseId)).thenReturn(writtenExercise)

        val result = service.check(exerciseId, AnswerRequest(optionId = null, answer = "This is wrong."))

        assertFalse(result.correct)
        assertNull(result.feedback)
        assertNull(result.explanation)
    }

    @Test
    fun `WRITTEN missing answer throws InvalidAnswerException`() {
        whenever(exerciseRepository.findById(exerciseId)).thenReturn(writtenExercise)

        assertThrows<InvalidAnswerException> {
            service.check(exerciseId, AnswerRequest(optionId = null, answer = null))
        }
    }

    @Test
    fun `unknown exercise throws ExerciseNotFoundException`() {
        val unknownId = UUID.randomUUID()
        whenever(exerciseRepository.findById(unknownId)).thenReturn(null)

        assertThrows<ExerciseNotFoundException> {
            service.check(unknownId, AnswerRequest(optionId = null, answer = null))
        }
    }
}
