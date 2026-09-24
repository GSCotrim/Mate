package com.gscotrim.mate.progress.repository

import java.time.Instant
import java.util.UUID

interface ProgressRepository {
    fun recordCompletion(userId: UUID, lessonId: UUID)

    fun isCompleted(userId: UUID, lessonId: UUID): Boolean

    fun countCompletedInTrack(userId: UUID, trackId: UUID): Int

    fun completionInstants(userId: UUID): List<Instant>

    fun completedLessonsByTrackIds(userId: UUID, trackIds: Collection<UUID>): Map<UUID, Int>

    fun completedLessonIds(userId: UUID, trackId: UUID): Set<UUID>
}
