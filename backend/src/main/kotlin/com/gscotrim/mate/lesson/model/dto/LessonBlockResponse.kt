package com.gscotrim.mate.lesson.model.dto

import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.EXISTING_PROPERTY, property = "type")
@JsonSubTypes(
    JsonSubTypes.Type(value = ContentBlockResponse::class, name = LessonBlockResponse.CONTENT_TYPE),
    JsonSubTypes.Type(value = ExerciseBlockResponse::class, name = LessonBlockResponse.EXERCISE_TYPE),
    JsonSubTypes.Type(value = ExercisePlaceholderBlockResponse::class, name = LessonBlockResponse.EXERCISE_PLACEHOLDER_TYPE),
    JsonSubTypes.Type(value = InteractiveBlockResponse::class, name = LessonBlockResponse.INTERACTIVE_TYPE)
)
sealed interface LessonBlockResponse {
    val type: String

    companion object {
        const val CONTENT_TYPE = "CONTENT"
        const val EXERCISE_TYPE = "EXERCISE"
        const val EXERCISE_PLACEHOLDER_TYPE = "EXERCISE_PLACEHOLDER"
        const val INTERACTIVE_TYPE = "INTERACTIVE"
    }
}
