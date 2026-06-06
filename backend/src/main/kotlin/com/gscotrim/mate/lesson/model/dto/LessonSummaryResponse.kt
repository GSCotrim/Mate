package com.gscotrim.mate.lesson.model.dto

import java.util.UUID

data class LessonSummaryResponse(
    val id: UUID,
    val title: String,
    val description: String?,
    val exerciseCount: Int,
    val estimatedMinutes: Int
)
