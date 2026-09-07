package com.gscotrim.mate.lesson.model.dto

import java.util.UUID

data class ExerciseBlockResponse(
    val id: UUID,
    val exercise: ExerciseResponse
) : LessonBlockResponse {
    override val type = LessonBlockResponse.EXERCISE_TYPE
}
