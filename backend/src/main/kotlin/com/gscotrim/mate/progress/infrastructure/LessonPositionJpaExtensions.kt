package com.gscotrim.mate.progress.infrastructure

import com.gscotrim.mate.progress.model.StoredLessonPosition

fun LessonPositionJpa.toDomain(): StoredLessonPosition =
    StoredLessonPosition(blockId = blockId, updatedAt = updatedAt)
