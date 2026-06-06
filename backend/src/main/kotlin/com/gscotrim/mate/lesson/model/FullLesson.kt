package com.gscotrim.mate.lesson.model

import java.util.UUID

data class FullLesson(
    val id: UUID,
    val title: String,
    val description: String?,
    val blocks: List<LessonBlock>,
    val summary: List<String> = emptyList(),
    val tags: List<String> = emptyList()
)
