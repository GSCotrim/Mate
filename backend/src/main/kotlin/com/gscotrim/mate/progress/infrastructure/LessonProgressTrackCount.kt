package com.gscotrim.mate.progress.infrastructure

import java.util.UUID

interface LessonProgressTrackCount {
    val trackId: UUID
    val count: Long
}
