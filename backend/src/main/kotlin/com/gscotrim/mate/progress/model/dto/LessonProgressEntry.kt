package com.gscotrim.mate.progress.model.dto

import java.util.UUID

data class LessonProgressEntry(
    val lessonId: UUID,
    val percent: Int,
    val completed: Boolean
)
