package com.gscotrim.mate.lesson.business

import com.gscotrim.mate.lesson.model.ExerciseType
import com.gscotrim.mate.lesson.model.dto.AnswerRequest
import com.gscotrim.mate.lesson.model.dto.AnswerResultResponse
import com.gscotrim.mate.lesson.repository.ExerciseRepository
import com.gscotrim.mate.shared.exceptions.ExerciseNotFoundException
import com.gscotrim.mate.shared.exceptions.InvalidAnswerException
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class AnswerService(private val exerciseRepository: ExerciseRepository) {

    fun check(exerciseId: UUID, request: AnswerRequest): AnswerResultResponse {
        val exercise = exerciseRepository.findById(exerciseId) ?: throw ExerciseNotFoundException(exerciseId)
        return when (exercise.type) {
            ExerciseType.MULTIPLE_CHOICE -> {
                val optionId = request.optionId ?: throw InvalidAnswerException("optionId required")
                val chosen = exercise.options.firstOrNull { it.id == optionId }
                    ?: throw InvalidAnswerException("unknown option")
                AnswerResultResponse(chosen.isCorrect, chosen.feedback, if (chosen.isCorrect) exercise.explanation else null)
            }
            ExerciseType.WRITTEN -> {
                val answer = request.answer ?: throw InvalidAnswerException("answer required")
                val correct = exercise.correctAnswer?.trim().equals(answer.trim(), ignoreCase = true)
                AnswerResultResponse(correct, null, if (correct) exercise.explanation else null)
            }
        }
    }
}
