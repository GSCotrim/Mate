package com.gscotrim.mate.progress.model

import java.time.Instant
import java.util.UUID

data class StoredLessonPosition(
    val blockId: UUID,
    val updatedAt: Instant
)
