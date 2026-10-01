package com.gscotrim.mate.progress.model.dto

data class TrackProgressResponse(
    val completedLessons: Int,
    val totalLessons: Int,
    val lessons: List<LessonProgressEntry>
)
