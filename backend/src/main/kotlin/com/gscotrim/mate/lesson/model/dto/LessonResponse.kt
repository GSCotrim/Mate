package com.gscotrim.mate.lesson.model.dto

import java.util.UUID

data class LessonResponse(
    val id: UUID,
    val title: String,
    val description: String?,
    val blocks: List<LessonBlockResponse>,
    val media: List<MediaRef>,
    val summary: List<String>,
    val tags: List<String>
)
