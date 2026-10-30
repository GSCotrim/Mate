package com.gscotrim.mate.lesson.infrastructure

import java.util.UUID

interface LessonBlockKeyRow {
    val lessonId: UUID
    val blockKey: String
    val id: UUID
}
