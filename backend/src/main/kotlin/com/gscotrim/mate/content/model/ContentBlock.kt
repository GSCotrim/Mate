package com.gscotrim.mate.content.model

data class ContentBlock(
    val type: String,
    val markdown: String? = null,
    val markdownFile: String? = null,
    val exercise: ContentExercise? = null
) {
    companion object {
        const val TYPE_CONTENT = "content"
        const val TYPE_EXERCISE = "exercise"
    }
}
