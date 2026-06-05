package com.gscotrim.mate.content.model

data class ContentLesson(
    val slug: String,
    val title: String,
    val description: String? = null,
    val tags: List<String> = emptyList(),
    val summary: List<String> = emptyList(),
    val blocks: List<ContentBlock> = emptyList()
)
