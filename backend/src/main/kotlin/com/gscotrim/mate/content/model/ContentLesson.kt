package com.gscotrim.mate.content.model

data class ContentLesson(
    val slug: String,
    val title: String,
    val description: String? = null,
    val blocks: List<ContentBlock> = emptyList()
)
