package com.gscotrim.mate.home.model.dto

import java.util.UUID

data class ResumeTargetResponse(
    val subjectName: String,
    val trackTitle: String,
    val lessonId: UUID,
    val lessonTitle: String,
    val completedLessons: Int,
    val totalLessons: Int
)
