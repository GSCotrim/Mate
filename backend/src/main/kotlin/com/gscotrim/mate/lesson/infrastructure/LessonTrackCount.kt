package com.gscotrim.mate.lesson.infrastructure

import java.util.UUID

interface LessonTrackCount {
    val trackId: UUID
    val count: Long
}
