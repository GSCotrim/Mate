package com.gscotrim.mate.content.model

data class ContentTrack(
    val slug: String,
    val title: String,
    val description: String? = null,
    val lessons: List<ContentLesson> = emptyList()
)
