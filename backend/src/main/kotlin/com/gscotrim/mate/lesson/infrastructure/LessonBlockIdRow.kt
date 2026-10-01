package com.gscotrim.mate.lesson.infrastructure

import java.util.UUID

interface LessonBlockIdRow {
    val lessonId: UUID
    val blockId: UUID
}
