package com.gscotrim.mate.content.model

data class ContentExercise(
    val type: String,
    val prompt: String,
    val difficulty: String,
    val topic: String? = null,
    val source: ContentSource? = null,
    val explanation: String? = null,
    val correctAnswer: String? = null,
    val tags: List<String> = emptyList(),
    val options: List<ContentOption> = emptyList()
)
