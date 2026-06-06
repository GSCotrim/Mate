package com.gscotrim.mate.lesson.infrastructure

import java.util.UUID

interface LessonBlockTypeCount {
    val lessonId: UUID
    val type: String
    val count: Long
}
