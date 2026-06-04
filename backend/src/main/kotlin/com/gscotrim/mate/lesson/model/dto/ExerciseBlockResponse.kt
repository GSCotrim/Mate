package com.gscotrim.mate.lesson.model.dto

data class ExerciseBlockResponse(
    val exercise: ExerciseResponse
) : LessonBlockResponse {
    override val type = LessonBlockResponse.EXERCISE_TYPE
}
