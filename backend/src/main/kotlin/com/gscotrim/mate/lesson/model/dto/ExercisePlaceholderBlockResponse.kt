package com.gscotrim.mate.lesson.model.dto

import java.util.UUID

data class ExercisePlaceholderBlockResponse(
    val id: UUID
) : LessonBlockResponse {
    override val type = LessonBlockResponse.EXERCISE_PLACEHOLDER_TYPE
}
