package com.gscotrim.mate.lesson.model

import java.util.UUID

data class Lesson(
    val id: UUID,
    val trackId: UUID,
    val title: String,
    val description: String?,
    val orderIndex: Int,
    val exerciseCount: Int = 0,
    val estimatedMinutes: Int = 0
)
