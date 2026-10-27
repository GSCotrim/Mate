package com.gscotrim.mate.content.model

data class ContentBlock(
    val key: String? = null,
    val type: String,
    val markdown: String? = null,
    val markdownFile: String? = null,
    val exercise: ContentExercise? = null,
    val placeholder: ContentExercisePlaceholder? = null
) {
    companion object {
        const val TYPE_CONTENT = "content"
        const val TYPE_EXERCISE = "exercise"
        const val TYPE_EXERCISE_PLACEHOLDER = "exercise_placeholder"
    }
}
