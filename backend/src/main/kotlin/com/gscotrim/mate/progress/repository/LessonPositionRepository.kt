package com.gscotrim.mate.progress.repository

import com.gscotrim.mate.progress.model.StoredLessonPosition
import java.util.UUID

interface LessonPositionRepository {
    fun find(userId: UUID, lessonId: UUID): StoredLessonPosition?

    fun findMostRecentLessonId(userId: UUID): UUID?

    fun upsert(userId: UUID, lessonId: UUID, blockId: UUID)

    fun findAllInLessons(userId: UUID, lessonIds: Collection<UUID>): Map<UUID, StoredLessonPosition>
}
