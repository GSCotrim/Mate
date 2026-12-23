package com.gscotrim.mate.content.model

import com.fasterxml.jackson.databind.annotation.JsonDeserialize
import com.gscotrim.mate.lesson.infrastructure.InteractiveSpecDeserializer
import com.gscotrim.mate.lesson.model.InteractiveSpec

data class ContentBlock(
    val key: String? = null,
    val type: String,
    val markdown: String? = null,
    val markdownFile: String? = null,
    val exercise: ContentExercise? = null,
    val placeholder: ContentExercisePlaceholder? = null,
    @JsonDeserialize(using = InteractiveSpecDeserializer::class)
    val interactive: InteractiveSpec? = null
) {
    companion object {
        const val TYPE_CONTENT = "content"
        const val TYPE_EXERCISE = "exercise"
        const val TYPE_EXERCISE_PLACEHOLDER = "exercise_placeholder"
        const val TYPE_INTERACTIVE = "interactive"
    }
}
