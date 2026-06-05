package com.gscotrim.mate.content.model

data class ContentExercisePlaceholder(
    val topic: String? = null,
    val difficulty: String? = null,
    val tags: List<String> = emptyList(),
    val skill: String? = null,
    val suggestedSources: List<String> = emptyList()
)
